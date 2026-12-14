package com.ledgerops.counter.core.designsystem

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin

fun Modifier.fullBleedHorizontal(horizontalPadding: Dp = 16.dp): Modifier =
    layout { measurable, constraints ->
        val extraPx = (horizontalPadding * 2).roundToPx()
        val placeable = measurable.measure(constraints.offset(horizontal = extraPx))
        layout(placeable.width, placeable.height) {
            placeable.place(0, 0)
        }
    }

fun Modifier.horizontalEdgeFade(
    leftWidth: Dp = 14.dp,
    rightWidth: Dp = 32.dp,
    backgroundColor: Color = Color.Transparent,
): Modifier = if (backgroundColor != Color.Transparent) {
    drawWithContent {
        drawContent()
        val lw = leftWidth.toPx().coerceAtMost(size.width * 0.25f)
        val rw = rightWidth.toPx().coerceAtMost(size.width * 0.35f)
        if (lw > 1f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to backgroundColor,
                    1f to Color.Transparent,
                    startX = 0f,
                    endX = lw,
                ),
                topLeft = Offset.Zero,
                size = Size(lw, size.height),
            )
        }
        if (rw > 1f) {
            val startX = size.width - rw
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    1f to backgroundColor,
                    startX = startX,
                    endX = size.width,
                ),
                topLeft = Offset(startX, 0f),
                size = Size(rw, size.height),
            )
        }
    }
} else {
    this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val w = size.width
            if (w <= 1f) return@drawWithContent
            val leftFrac = (leftWidth.toPx() / w).coerceIn(0f, 0.25f)
            val rightFrac = (rightWidth.toPx() / w).coerceIn(0f, 0.35f)
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    leftFrac to Color.Black,
                    (1f - rightFrac).coerceAtLeast(leftFrac) to Color.Black,
                    1f to Color.Transparent,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
}

fun Modifier.bottomEdgeFade(fadeHeight: Dp = 76.dp): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val h = size.height
        if (h <= 1f) return@drawWithContent
        val fadeFrac = (fadeHeight.toPx() / h).coerceIn(0f, 0.35f)
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Black,
                (1f - fadeFrac) to Color.Black,
                (1f - fadeFrac * 0.35f) to Color.Black.copy(alpha = 0.4f),
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }

class AppFeedback(
    private val view: View,
    context: Context,
) {
    var soundEnabled: Boolean = true
    private val sampleRate = 22050
    private val tapSamples: ShortArray = buildTone(startHz = 540.0, endHz = 760.0, durationMs = 24, gain = 0.14)
    private val doneSamples: ShortArray = buildTone(startHz = 587.0, endHz = 880.0, durationMs = 75, gain = 0.18)
    private val undoSamples: ShortArray = buildTone(startHz = 360.0, endHz = 230.0, durationMs = 36, gain = 0.15)

    @Suppress("UNUSED_PARAMETER")
    private val appContext = context.applicationContext

    fun tap() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        if (soundEnabled) playPcm(tapSamples)
    }

    fun confirm() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
        if (soundEnabled) playPcm(doneSamples)
    }

    fun undo() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        if (soundEnabled) playPcm(undoSamples)
    }

    fun error() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.REJECT)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    private fun playPcm(pcm: ShortArray) {
        audioExecutor.execute {
            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setNotificationMarkerPosition(pcm.size)
                track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                    override fun onMarkerReached(t: AudioTrack) {
                        runCatching { t.release() }
                    }
                    override fun onPeriodicNotification(t: AudioTrack) = Unit
                })
                track.play()
            }
        }
    }

    private companion object {
        val audioExecutor = Executors.newSingleThreadExecutor { r ->
            Thread(r, "ChahalAudio").apply { isDaemon = true }
        }
    }

    private fun buildTone(startHz: Double, endHz: Double, durationMs: Int, gain: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - t) * (1.0 - t)
            out[i] = (sin(phase) * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}

val LocalAppFeedback = androidx.compose.runtime.staticCompositionLocalOf<AppFeedback?> { null }

@Composable
fun rememberAppFeedback(soundEnabled: Boolean): AppFeedback {
    val view = LocalView.current
    val context = LocalContext.current
    val feedback = remember(view, context) { AppFeedback(view, context) }
    SideEffect {
        feedback.soundEnabled = soundEnabled
    }
    return feedback
}
