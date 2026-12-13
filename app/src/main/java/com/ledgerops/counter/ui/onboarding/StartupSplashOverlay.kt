package com.ledgerops.counter.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.ledgerops.counter.R
import com.ledgerops.counter.core.designsystem.AppText
import com.ledgerops.counter.core.designsystem.AppTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private data class SplashDustParticle(
    val startAngle: Float,
    val startDistFactor: Float,
    val targetAngle: Float,
    val targetRadiusFactor: Float,
    val swirlRad: Float,
    val radiusDp: Float,
    val peakAlpha: Float,
    val delayFrac: Float,
)

/**
 * Pure sculptural Chahal launch reveal:
 * - Zero boxes, zero borders, zero badges, zero colored aura blobs.
 * - 210 pure-white micro-particles swirl organically inward across the dark canvas and condense
 *   into the frameless sculptural glass "C" emblem.
 * - A single crisp diagonal white specular sheen glides across the glass curvature as the
 *   Geist Serif "Chahal" wordmark settles effortlessly into place.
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
        progress.animateTo(1f, tween(durationMillis = 1380, easing = FastOutSlowInEasing))
        delay(180L)
        exitScale.animateTo(1.045f, tween(durationMillis = 320, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(1520L)
        exitAlpha.animateTo(0f, tween(durationMillis = 300, easing = LinearEasing))
        onFinished()
    }

    val particles = remember {
        val rng = Random(20261213L)
        List(210) {
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            // Bias target positions around the C-arc silhouette (opening on the right around 0 rad)
            val cArcAngle = lerp(0.55f, (2f * PI.toFloat()) - 0.55f, rng.nextFloat())
            SplashDustParticle(
                startAngle = angle,
                startDistFactor = 0.24f + rng.nextFloat() * 0.44f,
                targetAngle = cArcAngle,
                targetRadiusFactor = 0.65f + rng.nextFloat() * 0.35f,
                swirlRad = (0.75f + rng.nextFloat() * 1.35f) * if (rng.nextBoolean()) 1f else -1f,
                radiusDp = 0.38f + rng.nextFloat() * 0.98f,
                peakAlpha = 0.32f + rng.nextFloat() * 0.62f,
                delayFrac = rng.nextFloat() * 0.16f,
            )
        }
    }

    val p = progress.value
    val logoT = ((p - 0.16f) / 0.44f).coerceIn(0f, 1f)
    val logoEase = 1f - (1f - logoT).pow(3)
    val sheenT = ((p - 0.34f) / 0.46f).coerceIn(0f, 1f)
    val titleT = ((p - 0.38f) / 0.44f).coerceIn(0f, 1f)
    val titleEase = 1f - (1f - titleT).pow(3)
    val letterSpacingSp = lerp(5.5f, -0.4f, titleEase)

    // Always open on pure pitch obsidian in Dark Mode so the black-backed glass "C" blends framelessly.
    val canvasBg = if (colors.isDark) Color.Black else colors.background
    val particleColor = if (colors.isDark) Color.White else Color(0xFF141413)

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
                    if (progress.value > 0.48f) {
                        onFinished()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Full-screen pure-white micro-particle coalescence field
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f - 28.dp.toPx()
            val maxExtent = size.minDimension
            val targetR = 46.dp.toPx()

            particles.forEach { pt ->
                val local = ((p - pt.delayFrac) / 0.56f).coerceIn(0f, 1f)
                if (local > 0f && local < 1f) {
                    val ease = 1f - (1f - local).pow(3)
                    val startR = maxExtent * pt.startDistFactor
                    val curR = lerp(startR, targetR * pt.targetRadiusFactor, ease)
                    val curAngle = lerp(pt.startAngle, pt.targetAngle, ease) + (1f - ease) * pt.swirlRad
                    val x = cx + cos(curAngle) * curR
                    val y = cy + sin(curAngle) * curR

                    val fadeIn = (local / 0.16f).coerceIn(0f, 1f)
                    val fadeOut = if (local > 0.64f) 1f - ((local - 0.64f) / 0.36f).coerceIn(0f, 1f) else 1f
                    val alpha = pt.peakAlpha * fadeIn * fadeOut
                    if (alpha > 0.01f) {
                        drawCircle(
                            color = particleColor.copy(alpha = alpha),
                            radius = pt.radiusDp.dp.toPx() * lerp(1.1f, 0.45f, ease),
                            center = Offset(x, y),
                        )
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Frameless sculptural glass "C" emblem — ZERO box border in Dark Mode!
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .graphicsLayer {
                        alpha = logoEase
                        val sc = lerp(0.84f, 1f, logoEase)
                        scaleX = sc
                        scaleY = sc
                    }
                    .then(
                        if (!colors.isDark) {
                            Modifier
                                .clip(CircleShape)
                                .background(Color.Black)
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.chahal_emblem),
                    contentDescription = strings.storeName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                // Single clean diagonal specular light sweep across the sculptural glass
                if (sheenT > 0.01f && sheenT < 0.99f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val bandW = size.width * 0.34f
                        val x = lerp(-bandW, size.width + bandW, sheenT)
                        val glintAlpha = sin(sheenT * PI.toFloat()) * 0.22f
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = glintAlpha),
                                    Color.Transparent,
                                ),
                                start = Offset(x - bandW, 0f),
                                end = Offset(x + bandW, size.height),
                            ),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            AppText(
                text = strings.storeName,
                style = AppTheme.typography.displayHero.copy(
                    fontSize = 42.sp,
                    lineHeight = 46.sp,
                    letterSpacing = letterSpacingSp.sp,
                ),
                color = colors.ink,
                modifier = Modifier.graphicsLayer {
                    alpha = titleEase
                    translationY = (1f - titleEase) * 18f
                },
            )
        }
    }
}
