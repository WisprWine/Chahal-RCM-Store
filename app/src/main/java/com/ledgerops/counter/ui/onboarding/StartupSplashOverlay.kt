package com.ledgerops.counter.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import coil3.compose.AsyncImage
import com.ledgerops.counter.R
import com.ledgerops.counter.core.designsystem.AppText
import com.ledgerops.counter.core.designsystem.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private data class SplashInwardMote(
    val startAngle: Float,
    val startDistFactor: Float,
    val targetAngle: Float,
    val targetRadiusFactor: Float,
    val swirlRad: Float,
    val radiusDp: Float,
    val peakAlpha: Float,
    val delayFrac: Float,
    val durationFrac: Float,
    val driftNoise: Float,
)

private data class SplashExhaleMote(
    val angle: Float,
    val startRadiusFactor: Float,
    val endDistDp: Float,
    val radiusDp: Float,
    val peakAlpha: Float,
    val delayFrac: Float,
    val liftUpDp: Float,
)

/**
 * Unhurried, sculptural Chahal launch & resume choreography:
 * - Defers all animation progress reads to Draw (`Canvas`, `drawWithCache`) and `graphicsLayer`
 *   so 0 full-tree recompositions happen during playback.
 * - Uses async Coil image decoding (`AsyncImage`) for zero main-thread PNG decode stalls.
 * - Respects `AppTheme.reducedMotion` (instant calm opacity fade).
 */
@Composable
fun StartupSplashOverlay(
    visible: Boolean,
    onboardingPending: Boolean = false,
    isResumeReplay: Boolean = false,
    onRevealChrome: () -> Unit = {},
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return

    val colors = AppTheme.colors
    val strings = AppTheme.strings
    val reducedMotion = AppTheme.reducedMotion
    val scope = rememberCoroutineScope()

    val timeline = remember(isResumeReplay) { Animatable(if (reducedMotion || isResumeReplay) 0.55f else 0f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }
    var dismissing by remember { mutableStateOf(false) }

    val silkyEase = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

    fun triggerSmoothDismiss() {
        if (dismissing) return
        dismissing = true
        if (onboardingPending) {
            onRevealChrome()
            onFinished()
            return
        }
        scope.launch {
            if (!reducedMotion) {
                launch { exitScale.animateTo(1.015f, tween(220, easing = FastOutSlowInEasing)) }
            }
            exitAlpha.animateTo(0f, tween(200, easing = LinearEasing))
            onFinished()
        }
    }

    LaunchedEffect(reducedMotion, isResumeReplay, onboardingPending) {
        if (reducedMotion) {
            timeline.snapTo(1f)
            delay(140L)
            if (onboardingPending) {
                onRevealChrome()
                onFinished()
            } else {
                exitAlpha.animateTo(0f, tween(150, easing = LinearEasing))
                onFinished()
            }
        } else if (isResumeReplay) {
            timeline.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
            if (!dismissing) {
                dismissing = true
                if (onboardingPending) {
                    onRevealChrome()
                    onFinished()
                } else {
                    exitAlpha.animateTo(0f, tween(200, easing = LinearEasing))
                    onFinished()
                }
            }
        } else {
            timeline.animateTo(1f, tween(durationMillis = 2200, easing = LinearEasing))
            if (!dismissing) {
                dismissing = true
                if (onboardingPending) {
                    // Hand off seamlessly at zero alpha flash: emblem & title match WelcomeStep 1:1
                    onRevealChrome()
                    onFinished()
                } else {
                    delay(60L)
                    launch { exitScale.animateTo(1.02f, tween(420, easing = silkyEase)) }
                    exitAlpha.animateTo(0f, tween(380, easing = FastOutSlowInEasing))
                    onFinished()
                }
            }
        }
    }

    val inwardMotes = remember {
        val rng = Random(20261214L)
        List(260) {
            val cArc = lerp(0.58f, (2f * PI.toFloat()) - 0.58f, rng.nextFloat())
            SplashInwardMote(
                startAngle = rng.nextFloat() * (2f * PI.toFloat()),
                startDistFactor = 0.20f + rng.nextFloat() * 0.48f,
                targetAngle = cArc,
                targetRadiusFactor = 0.62f + rng.nextFloat() * 0.42f,
                swirlRad = (0.95f + rng.nextFloat() * 1.65f) * if (rng.nextBoolean()) 1f else -1f,
                radiusDp = 0.34f + rng.nextFloat() * 0.95f,
                peakAlpha = 0.28f + rng.nextFloat() * 0.66f,
                delayFrac = rng.nextFloat() * 0.14f,
                durationFrac = 0.36f + rng.nextFloat() * 0.16f,
                driftNoise = (rng.nextFloat() - 0.5f) * 18f,
            )
        }
    }

    val exhaleMotes = remember {
        val rng = Random(987654321L)
        List(90) {
            SplashExhaleMote(
                angle = rng.nextFloat() * (2f * PI.toFloat()),
                startRadiusFactor = 0.72f + rng.nextFloat() * 0.30f,
                endDistDp = 96f + rng.nextFloat() * 110f,
                radiusDp = 0.35f + rng.nextFloat() * 0.85f,
                peakAlpha = 0.24f + rng.nextFloat() * 0.52f,
                delayFrac = 0.42f + rng.nextFloat() * 0.16f,
                liftUpDp = 8f + rng.nextFloat() * 24f,
            )
        }
    }

    val canvasBg = if (colors.isDark) Color.Black else colors.background
    val particleTint = if (colors.isDark) Color.White else Color(0xFF141413)
    val glowBase = if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.40f)
    var emblemCenter by remember { mutableStateOf<Offset?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = exitAlpha.value
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
            .background(canvasBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (timeline.value > 0.20f) {
                        triggerSmoothDismiss()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (!reducedMotion && !isResumeReplay) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = timeline.value
                val cx = emblemCenter?.x ?: (size.width / 2f)
                val cy = emblemCenter?.y ?: (size.height / 2f - 30.dp.toPx())
                val maxSpan = size.minDimension
                val baseC = 54.dp.toPx()
                val ripplePhase = ((t - 0.40f) / 0.44f).coerceIn(0f, 1f)

                inwardMotes.forEach { m ->
                    val local = ((t - m.delayFrac) / m.durationFrac).coerceIn(0f, 1f)
                    if (local > 0f && local < 1f) {
                        val ease = 1f - (1f - local).pow(3)
                        val curR = lerp(maxSpan * m.startDistFactor, baseC * m.targetRadiusFactor, ease)
                        val theta = lerp(m.startAngle, m.targetAngle, ease) + (1f - ease) * m.swirlRad
                        val x = cx + cos(theta) * curR + sin(local * PI.toFloat()) * m.driftNoise.dp.toPx()
                        val y = cy + sin(theta) * curR
                        val fadeIn = (local / 0.22f).coerceIn(0f, 1f)
                        val fadeOut = if (local > 0.62f) 1f - ((local - 0.62f) / 0.38f) else 1f
                        val a = (m.peakAlpha * fadeIn * fadeOut).coerceIn(0f, 1f)
                        if (a > 0.01f) {
                            drawCircle(
                                color = particleTint.copy(alpha = a),
                                radius = m.radiusDp.dp.toPx() * lerp(1.15f, 0.45f, ease),
                                center = Offset(x, y),
                            )
                        }
                    }
                }

                if (ripplePhase > 0.01f && ripplePhase < 0.99f) {
                    val rEase = 1f - (1f - ripplePhase).pow(2)
                    val r = lerp(52.dp.toPx(), 168.dp.toPx(), rEase)
                    val rippleAlpha = (1f - ripplePhase).pow(1.4f) * (if (colors.isDark) 0.24f else 0.16f)
                    drawCircle(
                        color = particleTint.copy(alpha = rippleAlpha),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = lerp(1.3.dp.toPx(), 0.35.dp.toPx(), ripplePhase)),
                    )
                }

                if (t > 0.40f) {
                    exhaleMotes.forEach { m ->
                        val local = ((t - m.delayFrac) / 0.42f).coerceIn(0f, 1f)
                        if (local > 0f && local < 1f) {
                            val ease = 1f - (1f - local).pow(2.4f)
                            val curR = lerp(baseC * m.startRadiusFactor, m.endDistDp.dp.toPx(), ease)
                            val x = cx + cos(m.angle) * curR
                            val y = cy + sin(m.angle) * curR - m.liftUpDp.dp.toPx() * ease
                            val fadeIn = (local / 0.16f).coerceIn(0f, 1f)
                            val fadeOut = 1f - local.pow(1.6f)
                            val a = (m.peakAlpha * fadeIn * fadeOut).coerceIn(0f, 1f)
                            if (a > 0.01f) {
                                drawCircle(
                                    color = particleTint.copy(alpha = a),
                                    radius = m.radiusDp.dp.toPx() * (1f - ease * 0.45f),
                                    center = Offset(x, y),
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (onboardingPending) {
                        Modifier
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 24.dp)
                    } else {
                        Modifier
                    },
                )
                .graphicsLayer {
                    if (!onboardingPending) {
                        translationY = lerp(0f, -14.dp.toPx(), (1f - exitAlpha.value).coerceIn(0f, 1f))
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (onboardingPending) {
                Spacer(Modifier.height(64.dp))
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = if (onboardingPending) {
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                } else {
                    Modifier.fillMaxWidth()
                },
            ) {
                Box(
                    modifier = Modifier
                        .size(if (onboardingPending) 228.dp else 152.dp)
                        .onGloballyPositioned { coords ->
                            emblemCenter = coords.boundsInRoot().center
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (onboardingPending) 228.dp else 152.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val logoPhase = ((timeline.value - 0.18f) / 0.44f).coerceIn(0f, 1f)
                            val logoEase = if (reducedMotion) 1f else silkyEase.transform(logoPhase)
                            if (logoEase > 0.01f) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        0.0f to glowBase,
                                        1.0f to Color.Transparent,
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        radius = size.minDimension * 0.50f,
                                    ),
                                    alpha = logoEase,
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(152.dp)
                            .graphicsLayer {
                                val logoPhase = ((timeline.value - 0.18f) / 0.44f).coerceIn(0f, 1f)
                                val logoEase = if (reducedMotion) 1f else silkyEase.transform(logoPhase)
                                alpha = logoEase
                                val sc = if (reducedMotion) 1f else lerp(0.84f, 1f, logoEase)
                                scaleX = sc
                                scaleY = sc
                                compositingStrategy = CompositingStrategy.Offscreen
                            }
                            .drawWithContent {
                                drawContent()
                                if (!reducedMotion) {
                                    val sheenPhase = ((timeline.value - 0.42f) / 0.38f).coerceIn(0f, 1f)
                                    if (sheenPhase > 0.01f && sheenPhase < 0.99f) {
                                        val bandW = size.width * 0.36f
                                        val sweepX = lerp(-bandW, size.width + bandW, sheenPhase)
                                        val glintAlpha = sin(sheenPhase * PI.toFloat()) * (if (colors.isDark) 0.42f else 0.50f)
                                        drawRect(
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = glintAlpha),
                                                    Color.Transparent,
                                                ),
                                                start = Offset(sweepX - bandW, 0f),
                                                end = Offset(sweepX + bandW, size.height),
                                            ),
                                            blendMode = BlendMode.SrcAtop,
                                        )
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        AsyncImage(
                            model = R.drawable.chahal_emblem,
                            contentDescription = strings.storeName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .clipToBounds()
                        .padding(vertical = 2.dp),
                ) {
                    AppText(
                        text = strings.storeName,
                        style = AppTheme.typography.displayHero.copy(
                            fontSize = 44.sp,
                            lineHeight = 48.sp,
                            letterSpacing = (-0.3).sp,
                        ),
                        color = colors.ink,
                        modifier = Modifier.graphicsLayer {
                            val titlePhase = ((timeline.value - 0.46f) / 0.36f).coerceIn(0f, 1f)
                            val titleEase = if (reducedMotion) 1f else silkyEase.transform(titlePhase)
                            alpha = titleEase
                            if (!reducedMotion) {
                                translationY = lerp(34.dp.toPx(), 0f, titleEase)
                                scaleX = lerp(1.06f, 1f, titleEase)
                            }
                        },
                    )
                }

                if (onboardingPending) {
                    Spacer(Modifier.height(12.dp))
                    AppText(
                        text = "Fast counter billing, stock notes, and khata — built for every hand in the shop.",
                        style = AppTheme.typography.body.copy(fontSize = 15.5.sp, lineHeight = 23.sp),
                        color = colors.inkMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 14.dp)
                            .alpha(0f),
                    )
                }
            }

            if (onboardingPending) {
                Spacer(Modifier.height(128.dp))
            }
        }
    }
}
