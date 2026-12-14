package com.ledgerops.counter.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

data class ThemeMorphBurst(
    val id: Long,
    val origin: Offset?,
    val toDark: Boolean,
    val targetPref: ThemePreference,
    val onCommit: () -> Unit,
)

@Stable
class ThemeMorphController {
    private var nextId = 0L
    var activeBurst by mutableStateOf<ThemeMorphBurst?>(null)
        private set

    fun trigger(
        targetPref: ThemePreference,
        currentIsDark: Boolean,
        systemIsDark: Boolean,
        origin: Offset? = null,
        feedback: AppFeedback? = null,
        onCommit: (ThemePreference) -> Unit,
    ) {
        val targetIsDark = when (targetPref) {
            ThemePreference.DARK -> true
            ThemePreference.LIGHT -> false
            ThemePreference.SYSTEM -> systemIsDark
        }
        if (targetIsDark == currentIsDark) {
            onCommit(targetPref)
            return
        }
        feedback?.confirm()
        nextId += 1L
        activeBurst = ThemeMorphBurst(
            id = nextId,
            origin = origin,
            toDark = targetIsDark,
            targetPref = targetPref,
            onCommit = { onCommit(targetPref) },
        )
    }

    internal fun clear(id: Long) {
        if (activeBurst?.id == id) {
            activeBurst = null
        }
    }
}

val LocalThemeMorph = staticCompositionLocalOf<ThemeMorphController?> { null }

@Composable
fun rememberThemeMorphController(): ThemeMorphController = remember { ThemeMorphController() }

private data class WakeMote(
    val nx: Float,
    val ny: Float,
    val delayOffset: Float,
    val duration: Float,
    val radiusDp: Float,
    val radialPushDp: Float,
    val curlSwirl: Float,
    val liftDp: Float,
    val curveAmpDp: Float,
    val twinkleSpeed: Float,
    val phase: Float,
    val peakAlpha: Float,
    val hasSoftHalo: Boolean,
    val tintMix: Float,
)

private data class TapSeedMote(
    val angle: Float,
    val distDp: Float,
    val swirlRad: Float,
    val radiusDp: Float,
    val duration: Float,
    val peakAlpha: Float,
    val phase: Float,
    val tintMix: Float,
)

/**
 * Full-screen atmospheric theme morph overlay:
 * - Soft radial portal veil sweeps from tap origin, swapping the underlying theme smoothly at peak eclipse
 * - Wave-wake curl swarm: 440 fine varied dust motes awaken across the visible viewport strictly as the wave
 *   passes each point, drifting through organic curl trajectories and twinkling cleanly to rest with zero off-screen waste
 * - Tap-origin seed burst: 90 delicate sparks bloom outward from the finger tap
 */
@Composable
fun ThemeMorphOverlay(
    controller: ThemeMorphController,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val burst = controller.activeBurst ?: return
    val progress = remember(burst.id) { Animatable(0f) }
    val waveEase = remember { CubicBezierEasing(0.32f, 0.0f, 0.16f, 1.0f) }
    val mistEase = remember { CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f) }

    val wakeMotes = remember(burst.id) {
        val rng = Random(burst.id * 9973L + 101L)
        List(440) {
            WakeMote(
                nx = 0.02f + rng.nextFloat() * 0.96f,
                ny = 0.02f + rng.nextFloat() * 0.96f,
                delayOffset = rng.nextFloat() * 0.09f,
                duration = 0.42f + rng.nextFloat() * 0.28f,
                radiusDp = 0.38f + rng.nextFloat() * 1.38f,
                radialPushDp = 10f + rng.nextFloat() * 38f,
                curlSwirl = (0.35f + rng.nextFloat() * 0.85f) * if (rng.nextBoolean()) 1f else -1f,
                liftDp = if (burst.toDark) (rng.nextFloat() - 0.5f) * 26f else (14f + rng.nextFloat() * 44f),
                curveAmpDp = 6f + rng.nextFloat() * 20f,
                twinkleSpeed = 9f + rng.nextFloat() * 11f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                peakAlpha = 0.34f + rng.nextFloat() * 0.62f,
                hasSoftHalo = rng.nextFloat() < 0.16f,
                tintMix = rng.nextFloat(),
            )
        }
    }

    val tapSeeds = remember(burst.id) {
        val rng = Random(burst.id * 4999L + 7919L)
        List(90) {
            TapSeedMote(
                angle = rng.nextFloat() * (2f * PI.toFloat()),
                distDp = 28f + rng.nextFloat() * 116f,
                swirlRad = (rng.nextFloat() - 0.5f) * 1.1f,
                radiusDp = 0.45f + rng.nextFloat() * 1.25f,
                duration = 0.30f + rng.nextFloat() * 0.24f,
                peakAlpha = 0.42f + rng.nextFloat() * 0.55f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                tintMix = rng.nextFloat(),
            )
        }
    }

    LaunchedEffect(burst.id, reducedMotion) {
        var committed = false
        if (reducedMotion) {
            progress.animateTo(0.45f, tween(90, easing = LinearEasing))
            committed = true
            burst.onCommit()
            progress.animateTo(1f, tween(110, easing = LinearEasing))
            controller.clear(burst.id)
        } else {
            progress.animateTo(1f, tween(durationMillis = 1280, easing = LinearEasing)) {
                if (!committed && value >= 0.42f) {
                    committed = true
                    burst.onCommit()
                }
            }
            if (!committed) burst.onCommit()
            controller.clear(burst.id)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = progress.value
        val w = size.width
        val h = size.height
        val ox = burst.origin?.x ?: (w * 0.5f)
        val oy = burst.origin?.y ?: (h * 0.45f)
        val origin = Offset(ox, oy)

        val maxDiag = maxOf(
            hypot(ox, oy),
            hypot(w - ox, oy),
            hypot(ox, h - oy),
            hypot(w - ox, h - oy),
        ) * 1.06f

        val veilColor = if (burst.toDark) Color(0xFF030306) else Color(0xFFF6F2EA)
        val sparkWhite = if (burst.toDark) Color(0xFFFFFFFF) else Color(0xFF101114)
        val sparkSecondary = if (burst.toDark) Color(0xFFBFD8FF) else Color(0xFF3E3D3A)

        // Portal veil expansion (0 -> 0.42) and radial mist reveal (0.42 -> 0.78)
        val wavePhase = (t / 0.42f).coerceIn(0f, 1f)
        val waveRadius = maxDiag * waveEase.transform(wavePhase)

        if (t < 0.42f) {
            val feather = 96.dp.toPx()
            val edgeInner = ((waveRadius - feather) / waveRadius.coerceAtLeast(1f)).coerceIn(0f, 0.96f)
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to veilColor.copy(alpha = 0.99f),
                    edgeInner to veilColor.copy(alpha = 0.96f),
                    0.96f to veilColor.copy(alpha = 0.58f),
                    1.0f to Color.Transparent,
                    center = origin,
                    radius = waveRadius.coerceAtLeast(1f),
                ),
                radius = waveRadius.coerceAtLeast(1f),
                center = origin,
            )

            // Fine subtle atmospheric horizon rim
            val rimAlpha = sin(wavePhase * PI.toFloat()).coerceIn(0f, 1f)
            if (rimAlpha > 0.01f && waveRadius > 8f) {
                drawCircle(
                    color = sparkSecondary.copy(alpha = 0.24f * rimAlpha),
                    radius = waveRadius * 0.965f,
                    center = origin,
                    style = Stroke(width = 6.dp.toPx() * (1f - wavePhase * 0.4f)),
                )
                drawCircle(
                    color = sparkWhite.copy(alpha = 0.58f * rimAlpha),
                    radius = waveRadius * 0.965f,
                    center = origin,
                    style = Stroke(width = 1.1.dp.toPx()),
                )
            }
        } else if (t < 0.78f) {
            val partFrac = ((t - 0.42f) / 0.36f).coerceIn(0f, 1f)
            val partEase = mistEase.transform(partFrac)
            val veilAlpha = (1f - partEase).pow(1.2f)
            if (veilAlpha > 0.01f) {
                val holeR = maxDiag * (partEase * 0.88f)
                val innerStop = (holeR / maxDiag).coerceIn(0f, 0.88f)
                drawRect(
                    brush = Brush.radialGradient(
                        0.0f to veilColor.copy(alpha = veilAlpha * 0.10f),
                        innerStop to veilColor.copy(alpha = veilAlpha * 0.72f),
                        (innerStop + 0.14f).coerceAtMost(1f) to veilColor.copy(alpha = veilAlpha * 0.96f),
                        1.0f to veilColor.copy(alpha = veilAlpha),
                        center = origin,
                        radius = maxDiag,
                    ),
                )
            }
        }

        // Layer 1: 90 delicate tap-origin sparks bursting softly from the finger contact
        if (t < 0.62f) {
            tapSeeds.forEach { s ->
                val local = (t / s.duration).coerceIn(0f, 1f)
                if (local > 0.005f && local < 0.995f) {
                    val ease = 1f - (1f - local).pow(3)
                    val curR = s.distDp.dp.toPx() * ease
                    val theta = s.angle + s.swirlRad * ease
                    val px = ox + cos(theta) * curR
                    val py = oy + sin(theta) * curR - (if (!burst.toDark) 14.dp.toPx() * ease else 0f)
                    val inFade = (local / 0.15f).coerceIn(0f, 1f)
                    val outFade = 1f - local.pow(1.5f)
                    val twinkle = 0.72f + 0.28f * sin(t * 15f + s.phase)
                    val a = (s.peakAlpha * inFade * outFade * twinkle).coerceIn(0f, 1f)
                    if (a > 0.01f) {
                        val tint = if (s.tintMix < 0.65f) sparkWhite else sparkSecondary
                        drawCircle(
                            color = tint.copy(alpha = a),
                            radius = s.radiusDp.dp.toPx() * lerp(1.1f, 0.35f, ease),
                            center = Offset(px, py),
                        )
                    }
                }
            }
        }

        // Layer 2: 440 wave-awakened fluid curl dust motes distributed cleanly across the full visible viewport
        wakeMotes.forEach { m ->
            val sx = m.nx * w
            val sy = m.ny * h
            val dist = hypot(sx - ox, sy - oy)
            val normDist = (dist / maxDiag).coerceIn(0f, 1f)
            // Particles awaken right as the expanding wave passes their location
            val spawnT = normDist.pow(0.76f) * 0.34f + m.delayOffset
            val local = ((t - spawnT) / m.duration).coerceIn(0f, 1f)
            if (local > 0.005f && local < 0.995f) {
                val flow = mistEase.transform(local)
                val baseAngle = atan2(sy - oy, sx - ox)
                val curAngle = baseAngle + m.curlSwirl * flow
                val pushPx = m.radialPushDp.dp.toPx() * flow
                val wavePx = sin(local * PI.toFloat() * 1.5f + m.phase) * m.curveAmpDp.dp.toPx()
                val px = sx + cos(curAngle) * pushPx - sin(curAngle) * wavePx
                val py = sy + sin(curAngle) * pushPx + cos(curAngle) * wavePx - m.liftDp.dp.toPx() * flow

                val fadeIn = (local / 0.18f).coerceIn(0f, 1f)
                val fadeOut = 1f - ((local - 0.28f) / 0.72f).coerceIn(0f, 1f).pow(1.45f)
                val twinkle = 0.58f + 0.42f * (0.5f + 0.5f * sin(t * m.twinkleSpeed + m.phase))
                val a = (m.peakAlpha * fadeIn * fadeOut * twinkle).coerceIn(0f, 1f)
                if (a > 0.01f && px in -24f..(w + 24f) && py in -24f..(h + 24f)) {
                    val col = if (m.tintMix < 0.62f) sparkWhite else sparkSecondary
                    val rad = m.radiusDp.dp.toPx() * lerp(1.08f, 0.42f, flow)
                    if (m.hasSoftHalo) {
                        drawCircle(
                            color = col.copy(alpha = a * 0.18f),
                            radius = rad * 2.4f,
                            center = Offset(px, py),
                        )
                    }
                    drawCircle(
                        color = col.copy(alpha = a),
                        radius = rad,
                        center = Offset(px, py),
                    )
                }
            }
        }
    }
}
