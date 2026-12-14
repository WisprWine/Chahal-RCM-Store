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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.PI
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

private data class MorphWaveEmber(
    val angle: Float,
    val radialJitter: Float,
    val swirlSign: Float,
    val swirlMagnitude: Float,
    val sizeDp: Float,
    val trailFactor: Float,
    val peakAlpha: Float,
    val glowRatio: Float,
    val driftSpeedDp: Float,
    val tintWeight: Float,
    val twinklePhase: Float,
)

private data class MorphCosmicStar(
    val angle: Float,
    val distFrac: Float,
    val driftAngleOffset: Float,
    val startT: Float,
    val spanT: Float,
    val sizeDp: Float,
    val riseDp: Float,
    val driftDp: Float,
    val peakAlpha: Float,
    val isBokeh: Boolean,
    val tintWeight: Float,
    val twinklePhase: Float,
)

/**
 * Full-screen atmospheric cosmic particle wave rendered at the app root whenever
 * the user switches between Light and Dark themes (onboarding or settings):
 * - Expanding portal shockwave from tap origin + 250 velocity-streaked wavefront embers
 * - Peak eclipse swaps the underlying theme cleanly while atmospheric nebula fills the frame
 * - Radial mist parts outward over the newly lit/darkened UI while 220 bokeh & stardust particles linger and dissolve
 */
@Composable
fun ThemeMorphOverlay(
    controller: ThemeMorphController,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val burst = controller.activeBurst ?: return
    val progress = remember(burst.id) { Animatable(0f) }
    val waveEase = remember { CubicBezierEasing(0.28f, 0.0f, 0.14f, 1.0f) }
    val mistEase = remember { CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f) }

    val waveEmbers = remember(burst.id) {
        val rng = Random(burst.id * 9973L + 31L)
        List(250) {
            MorphWaveEmber(
                angle = rng.nextFloat() * (2f * PI.toFloat()),
                radialJitter = (rng.nextFloat() - 0.35f) * 34f,
                swirlSign = if (rng.nextBoolean()) 1f else -1f,
                swirlMagnitude = 0.25f + rng.nextFloat() * 0.95f,
                sizeDp = 0.75f + rng.nextFloat() * 2.4f,
                trailFactor = 0.6f + rng.nextFloat() * 1.4f,
                peakAlpha = 0.45f + rng.nextFloat() * 0.55f,
                glowRatio = if (rng.nextFloat() < 0.32f) 2.6f else 0f,
                driftSpeedDp = 18f + rng.nextFloat() * 68f,
                tintWeight = rng.nextFloat(),
                twinklePhase = rng.nextFloat() * (2f * PI.toFloat()),
            )
        }
    }

    val cosmicStars = remember(burst.id) {
        val rng = Random(burst.id * 4999L + 7919L)
        List(220) { idx ->
            val bokeh = idx < 76
            MorphCosmicStar(
                angle = rng.nextFloat() * (2f * PI.toFloat()),
                distFrac = 0.06f + rng.nextFloat() * 1.02f,
                driftAngleOffset = (rng.nextFloat() - 0.5f) * 0.9f,
                startT = 0.14f + rng.nextFloat() * 0.30f,
                spanT = 0.46f + rng.nextFloat() * 0.40f,
                sizeDp = if (bokeh) (2.4f + rng.nextFloat() * 4.4f) else (0.55f + rng.nextFloat() * 1.35f),
                riseDp = (14f + rng.nextFloat() * 44f) * if (burst.toDark) -0.4f else 1f,
                driftDp = 16f + rng.nextFloat() * 52f,
                peakAlpha = if (bokeh) (0.16f + rng.nextFloat() * 0.28f) else (0.35f + rng.nextFloat() * 0.55f),
                isBokeh = bokeh,
                tintWeight = rng.nextFloat(),
                twinklePhase = rng.nextFloat() * (2f * PI.toFloat()),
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
            progress.animateTo(1f, tween(durationMillis = 1220, easing = LinearEasing)) {
                if (!committed && value >= 0.41f) {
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

        // Furthest distance from tap origin to any screen corner
        val maxDiag = maxOf(
            hypot(ox, oy),
            hypot(w - ox, oy),
            hypot(ox, h - oy),
            hypot(w - ox, h - oy),
        ) * 1.12f

        val veilColor = if (burst.toDark) Color(0xFF030306) else Color(0xFFF6F2EA)
        val primarySpark = if (burst.toDark) Color(0xFFFFFFFF) else Color(0xFFFFFBF2)
        val accentSpark = if (burst.toDark) Color(0xFFA9C9FF) else Color(0xFFF5B747)
        val emberCore = if (burst.toDark) Color(0xFFE3EDFF) else Color(0xFFFFDF96)

        // Act 1 (0 -> 0.42): Expanding portal veil
        // Act 2 (0.42 -> 0.78): Veil parts cleanly to unveil the swapped Light/Dark UI
        val wavePhase = (t / 0.42f).coerceIn(0f, 1f)
        val waveRadius = maxDiag * waveEase.transform(wavePhase)

        if (t < 0.42f) {
            val feather = 90.dp.toPx()
            val edgeInner = ((waveRadius - feather) / waveRadius.coerceAtLeast(1f)).coerceIn(0f, 0.96f)
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to veilColor.copy(alpha = 0.98f),
                    edgeInner to veilColor.copy(alpha = 0.96f),
                    0.96f to veilColor.copy(alpha = 0.65f),
                    1.0f to Color.Transparent,
                    center = origin,
                    radius = waveRadius.coerceAtLeast(1f),
                ),
                radius = waveRadius.coerceAtLeast(1f),
                center = origin,
            )

            // Luminous leading rim + outer shockwave halo
            val rimAlpha = sin(wavePhase * PI.toFloat()).coerceIn(0f, 1f)
            if (rimAlpha > 0.01f && waveRadius > 8f) {
                drawCircle(
                    color = accentSpark.copy(alpha = 0.42f * rimAlpha),
                    radius = waveRadius * 0.97f,
                    center = origin,
                    style = Stroke(width = 16.dp.toPx() * (1f - wavePhase * 0.5f)),
                )
                drawCircle(
                    color = primarySpark.copy(alpha = 0.85f * rimAlpha),
                    radius = waveRadius * 0.97f,
                    center = origin,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        } else if (t < 0.78f) {
            val partFrac = ((t - 0.42f) / 0.36f).coerceIn(0f, 1f)
            val partEase = mistEase.transform(partFrac)
            val overallFade = (1f - partEase).pow(1.25f)
            if (overallFade > 0.01f) {
                // Soft clearing radial aperture from the origin outward
                val holeR = maxDiag * (partEase * 0.85f)
                val innerStop = (holeR / maxDiag).coerceIn(0f, 0.88f)
                drawRect(
                    brush = Brush.radialGradient(
                        0.0f to veilColor.copy(alpha = overallFade * 0.15f),
                        innerStop to veilColor.copy(alpha = overallFade * 0.72f),
                        (innerStop + 0.12f).coerceAtMost(1f) to veilColor.copy(alpha = overallFade * 0.96f),
                        1.0f to veilColor.copy(alpha = overallFade),
                        center = origin,
                        radius = maxDiag,
                    ),
                )
            }
        }

        // Expanding secondary atmospheric shockwave ring
        val ringPhase = ((t - 0.04f) / 0.54f).coerceIn(0f, 1f)
        if (ringPhase > 0.01f && ringPhase < 0.99f) {
            val ringE = 1f - (1f - ringPhase).pow(2.4f)
            val ringR = maxDiag * 1.16f * ringE
            val ringAlpha = (1f - ringPhase).pow(1.6f) * 0.48f
            drawCircle(
                color = emberCore.copy(alpha = ringAlpha),
                radius = ringR,
                center = origin,
                style = Stroke(width = lerp(4.dp.toPx(), 0.5.dp.toPx(), ringPhase)),
            )
        }

        // Layer 1: 250 Wavefront Embers (ride the expanding ring, break into trailing galaxy drift across t = 0..0.95)
        if (t < 0.95f) {
            val globalFade = if (t > 0.65f) 1f - ((t - 0.65f) / 0.30f).coerceIn(0f, 1f) else 1f
            waveEmbers.forEach { m ->
                val releaseT = (t - 0.40f).coerceAtLeast(0f) / 0.55f
                val swell = if (t < 0.42f) {
                    waveRadius + m.radialJitter.dp.toPx() * wavePhase
                } else {
                    maxDiag * (0.88f + 0.12f * m.tintWeight) + m.driftSpeedDp.dp.toPx() * releaseT
                }
                val swirlRad = m.swirlSign * m.swirlMagnitude * (wavePhase * 0.45f + releaseT * 1.05f)
                val theta = m.angle + swirlRad
                val px = ox + cos(theta) * swell
                val py = oy + sin(theta) * swell - (if (!burst.toDark) 26.dp.toPx() * releaseT else 0f)

                if (px in -80f..(w + 80f) && py in -80f..(h + 80f)) {
                    val twinkle = 0.72f + 0.28f * sin(t * 14f + m.twinklePhase)
                    val a = (m.peakAlpha * twinkle * globalFade).coerceIn(0f, 1f)
                    if (a > 0.01f) {
                        val sparkColor = when {
                            m.tintWeight < 0.45f -> primarySpark
                            m.tintWeight < 0.80f -> accentSpark
                            else -> emberCore
                        }
                        val radPx = m.sizeDp.dp.toPx() * lerp(1.1f, 0.38f, (t / 0.95f).coerceIn(0f, 1f))
                        if (m.glowRatio > 0f) {
                            drawCircle(
                                color = sparkColor.copy(alpha = a * 0.22f),
                                radius = radPx * m.glowRatio,
                                center = Offset(px, py),
                            )
                        }
                        // Tangential streak trail
                        val trailLen = (if (t < 0.55f) 14.dp.toPx() else 6.dp.toPx()) * m.trailFactor
                        val tx = -sin(theta) * m.swirlSign * 0.7f + cos(theta) * 0.7f
                        val ty = cos(theta) * m.swirlSign * 0.7f + sin(theta) * 0.7f
                        drawLine(
                            color = sparkColor.copy(alpha = a * 0.55f),
                            start = Offset(px - tx * trailLen, py - ty * trailLen),
                            end = Offset(px, py),
                            strokeWidth = radPx * 1.1f,
                            cap = StrokeCap.Round,
                        )
                        drawCircle(
                            color = sparkColor.copy(alpha = a),
                            radius = radPx,
                            center = Offset(px, py),
                        )
                    }
                }
            }
        }

        // Layer 2: 220 Full-Screen Suspended Cosmic Stardust & Bokeh Orbs across the revealed UI
        cosmicStars.forEach { s ->
            val local = ((t - s.startT) / s.spanT).coerceIn(0f, 1f)
            if (local > 0.005f && local < 0.995f) {
                val driftEase = mistEase.transform(local)
                val baseR = maxDiag * s.distFrac
                val theta = s.angle + s.driftAngleOffset * driftEase
                val r = baseR + s.driftDp.dp.toPx() * driftEase
                val px = ox + cos(theta) * r
                val py = oy + sin(theta) * r - s.riseDp.dp.toPx() * driftEase
                val inAlpha = (local / 0.18f).coerceIn(0f, 1f)
                val outAlpha = 1f - ((local - 0.35f) / 0.65f).coerceIn(0f, 1f).pow(1.4f)
                val twinkle = if (s.isBokeh) 1f else 0.7f + 0.3f * sin(t * 16f + s.twinklePhase)
                val a = (s.peakAlpha * inAlpha * outAlpha * twinkle).coerceIn(0f, 1f)
                if (a > 0.01f && px in -60f..(w + 60f) && py in -60f..(h + 60f)) {
                    val col = when {
                        s.tintWeight < 0.4f -> primarySpark
                        s.tintWeight < 0.78f -> accentSpark
                        else -> emberCore
                    }
                    val rad = s.sizeDp.dp.toPx() * (if (s.isBokeh) lerp(0.85f, 1.25f, driftEase) else lerp(1.1f, 0.55f, driftEase))
                    if (s.isBokeh) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                0.0f to col.copy(alpha = a),
                                0.55f to col.copy(alpha = a * 0.42f),
                                1.0f to Color.Transparent,
                                center = Offset(px, py),
                                radius = rad * 2.2f,
                            ),
                            radius = rad * 2.2f,
                            center = Offset(px, py),
                        )
                    } else {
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
}
