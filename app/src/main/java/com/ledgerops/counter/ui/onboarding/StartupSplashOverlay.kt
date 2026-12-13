package com.ledgerops.counter.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.ledgerops.counter.core.designsystem.AppText
import com.ledgerops.counter.core.designsystem.AppTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SplashMote(
    val angleRad: Float,
    val orbitScale: Float,
    val spinRad: Float,
    val radiusDp: Float,
    val isEmerald: Boolean,
)

/**
 * Signature Chahal launch reveal:
 * 1) Ambient emerald/white breathing aura + 84 micro-particles spiraling into a sculptural "C" emblem
 * 2) Liquid-glass "C" arc sweeps with an orbital optical glint & concentric refraction ripple
 * 3) Geist Serif "Chahal" wordmark contracts smoothly from wide editorial tracking with soft glow
 * 4) Weightless iris zoom-dissolve unveiling Onboarding or Counter with zero hard cut
 */
@Composable
fun StartupSplashOverlay(
    visible: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return

    val colors = AppTheme.colors
    val strings = AppTheme.strings
    val progress = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = 1320, easing = FastOutSlowInEasing))
        delay(220L)
        exitScale.animateTo(1.07f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(1480L)
        exitAlpha.animateTo(0f, tween(durationMillis = 340, easing = LinearEasing))
        onFinished()
    }

    val motes = remember {
        List(84) { i ->
            val a = (i.toFloat() / 84f) * (2f * PI.toFloat()) + (i % 7) * 0.11f
            SplashMote(
                angleRad = a,
                orbitScale = 0.62f + (i % 8) * 0.06f,
                spinRad = if (i % 2 == 0) 1.85f else -1.35f,
                radiusDp = 0.85f + (i % 5) * 0.36f,
                isEmerald = i % 3 == 0,
            )
        }
    }

    val p = progress.value
    val titleT = ((p - 0.36f) / 0.44f).coerceIn(0f, 1f)
    val subT = ((p - 0.56f) / 0.34f).coerceIn(0f, 1f)
    val letterSpacingSp = lerp(11f, 0f, 1f - (1f - titleT) * (1f - titleT))

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = exitAlpha.value
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
            .background(colors.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (progress.value > 0.42f) {
                        onFinished()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(220.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val arcR = 46.dp.toPx()
                    val baseInk = if (colors.isDark) Color.White else colors.ink

                    // Deep breathing ambient aura
                    val auraIn = (p / 0.45f).coerceIn(0f, 1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to colors.price.copy(alpha = 0.24f * auraIn),
                            0.48f to colors.price.copy(alpha = 0.09f * auraIn),
                            1.0f to Color.Transparent,
                            center = Offset(cx, cy),
                            radius = size.minDimension * 0.50f,
                        ),
                        radius = size.minDimension * 0.50f,
                        center = Offset(cx, cy),
                    )

                    // 84 converging constellation motes pulling into the "C" arc
                    val swarmT = (p / 0.62f).coerceIn(0f, 1f)
                    val swarmEase = 1f - (1f - swarmT) * (1f - swarmT) * (1f - swarmT)
                    val moteAlphaFade = if (p > 0.52f) 1f - ((p - 0.52f) / 0.30f).coerceIn(0f, 1f) else (p / 0.14f).coerceIn(0f, 1f)
                    if (moteAlphaFade > 0.01f) {
                        val maxR = size.minDimension * 0.49f
                        motes.forEach { m ->
                            val r = lerp(maxR * m.orbitScale, arcR * 1.02f, swarmEase)
                            val theta = m.angleRad + (1f - swarmEase) * m.spinRad
                            val x = cx + cos(theta) * r
                            val y = cy + sin(theta) * r
                            val dotColor = if (m.isEmerald) colors.price else baseInk
                            drawCircle(
                                color = dotColor.copy(alpha = moteAlphaFade * if (m.isEmerald) 0.88f else 0.72f),
                                radius = m.radiusDp.dp.toPx() * lerp(1.15f, 0.50f, swarmEase),
                                center = Offset(x, y),
                            )
                        }
                    }

                    // Dual concentric optical refraction shockwave rings
                    listOf(0.36f to 0.54f, 0.48f to 0.50f).forEach { (startP, span) ->
                        if (p > startP) {
                            val rt = ((p - startP) / span).coerceIn(0f, 1f)
                            val rr = lerp(arcR * 0.96f, size.minDimension * 0.49f, rt)
                            val ra = (1f - rt) * 0.36f
                            drawCircle(
                                color = baseInk.copy(alpha = ra),
                                radius = rr,
                                center = Offset(cx, cy),
                                style = Stroke(width = lerp(1.8.dp.toPx(), 0.4.dp.toPx(), rt)),
                            )
                        }
                    }

                    // Sculptural Liquid-Glass "C" Emblem: inner emerald refractive glow + crisp specular outer stroke
                    val arcT = ((p - 0.14f) / 0.46f).coerceIn(0f, 1f)
                    val arcEase = 1f - (1f - arcT) * (1f - arcT)
                    if (arcEase > 0f) {
                        val sweep = -268f * arcEase
                        val topLeft = Offset(cx - arcR, cy - arcR)
                        val arcSize = Size(arcR * 2f, arcR * 2f)

                        // Soft emerald inner bevel glow
                        drawArc(
                            color = colors.price.copy(alpha = 0.42f * arcEase),
                            startAngle = -46f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round),
                        )

                        // Crisp glass "C" primary stroke
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.0f to baseInk.copy(alpha = 0.95f),
                                0.45f to colors.price,
                                0.78f to baseInk.copy(alpha = 0.92f),
                                1.0f to baseInk,
                                center = Offset(cx, cy),
                            ),
                            startAngle = -46f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 5.4.dp.toPx(), cap = StrokeCap.Round),
                        )

                        // Travelling optical sparkle bead at the tip of the drawing "C"
                        if (arcEase < 0.98f) {
                            val tipAngleRad = ((-46f + sweep) * PI / 180.0).toFloat()
                            val tx = cx + cos(tipAngleRad) * arcR
                            val ty = cy + sin(tipAngleRad) * arcR
                            drawCircle(
                                color = Color.White,
                                radius = 4.2.dp.toPx(),
                                center = Offset(tx, ty),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            AppText(
                text = strings.storeName,
                style = AppTheme.typography.displayHero.copy(
                    fontSize = 44.sp,
                    lineHeight = 48.sp,
                    letterSpacing = letterSpacingSp.sp,
                ),
                color = colors.ink,
                modifier = Modifier.graphicsLayer {
                    alpha = titleT
                    translationY = (1f - titleT) * 26f
                },
            )

            Spacer(Modifier.height(10.dp))

            AppText(
                text = "COUNTER · STOCK · LEDGER",
                style = AppTheme.typography.label.copy(letterSpacing = 2.6.sp),
                color = colors.inkMuted,
                modifier = Modifier.graphicsLayer {
                    alpha = subT
                    translationY = (1f - subT) * 14f
                },
            )
        }
    }
}
