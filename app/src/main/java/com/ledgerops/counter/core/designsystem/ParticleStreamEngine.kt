package com.ledgerops.counter.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val PARTICLES_PER_BURST = 360

internal class MicroParticle(
    val delayNs: Long,
    val travelNs: Long,
    val radiusDp: Float,
    val baseAlpha: Float,
    val seedAngle: Float,
    val seedOffsetX: Float,
    val seedOffsetY: Float,
    val arcLift: Float,
    val swirlCycles: Float,
    val swirlRadius: Float,
    val driftX: Float,
    val driftY: Float,
    val arrivalTimeNs: Long,
    var landed: Boolean = false,
)

internal class ParticleBurst(
    val startNs: Long,
    val reverse: Boolean,
    val anchorKey: String,
    val amountRs: Int,
    val startAnchor: Offset,
    val endAnchor: Offset,
    val particles: List<MicroParticle>,
) {
    var landedCount: Int = 0
    val maxEndNs: Long = startNs + (particles.maxOfOrNull { it.delayNs + it.travelNs } ?: 0L)
}

private data class ParticleAnchorElement(
    val controller: ParticleFlightController,
    val anchorKey: String,
) : ModifierNodeElement<ParticleAnchorNode>() {
    override fun create() = ParticleAnchorNode(controller, anchorKey)
    override fun update(node: ParticleAnchorNode) {
        node.controller = controller
        node.anchorKey = anchorKey
    }
    override fun InspectorInfo.inspectableProperties() {
        name = "particleAnchor"
        properties["anchorKey"] = anchorKey
    }
}

private class ParticleAnchorNode(
    var controller: ParticleFlightController,
    var anchorKey: String,
) : Modifier.Node(), LayoutAwareModifierNode {
    override fun onPlaced(coordinates: LayoutCoordinates) {
        val b = coordinates.boundsInRoot()
        if (!b.isEmpty) {
            controller.updateAnchor(anchorKey, Offset(b.center.x, b.center.y))
        }
    }
}

@Stable
class ParticleFlightController {
    var dockRect = Rect.Zero
    var amountRect = Rect.Zero
    private val anchors = HashMap<String, Offset>(64)
    private val activeBursts = mutableListOf<ParticleBurst>()

    var pendingFlyRs by mutableIntStateOf(0)
        private set
    var pendingDrainRs by mutableIntStateOf(0)
        private set
    var dockSpringY by mutableFloatStateOf(0f)
        private set
    var dockSpringScale by mutableFloatStateOf(1f)
        private set
    var hasActiveReverseBursts by mutableStateOf(false)
        private set
    var hasActiveBursts by mutableStateOf(false)
        private set
    var needsFrameLoop by mutableStateOf(false)
        private set

    var reducedMotion: Boolean = false
    private var lastAnchorKey: String? = null
    private var dockSpringVelY = 0f
    private var dockSpringVelScale = 0f
    private var elapsedClockNs = 0L
    private var frameTick by mutableLongStateOf(0L)
    private var screenExtent = Offset(1080f, 2200f)

    fun updateAnchor(key: String, centerInRoot: Offset) {
        anchors[key] = centerInRoot
    }

    fun updateScreenSize(width: Float, height: Float) {
        if (width > 0f && height > 0f) {
            screenExtent = Offset(width, height)
        }
    }

    fun modifierForAnchor(key: String): Modifier = ParticleAnchorElement(this, key)

    fun modifierForDock(): Modifier = Modifier.onGloballyPositioned { coords ->
        val b = coords.boundsInRoot()
        if (!b.isEmpty) {
            dockRect = b
        }
    }

    fun modifierForAmountTarget(): Modifier = Modifier.onGloballyPositioned { coords ->
        val b = coords.boundsInRoot()
        if (!b.isEmpty) {
            amountRect = b
        }
    }

    fun clearDockGeometry() {
        dockRect = Rect.Zero
        amountRect = Rect.Zero
    }

    internal fun liveAmountTopAnchor(): Offset? =
        if (!amountRect.isEmpty) {
            Offset(amountRect.center.x, amountRect.top + 3f)
        } else {
            null
        }

    internal fun liveItemAnchor(key: String): Offset? = anchors[key]

    private fun resolveNumberTopTarget(screen: Offset): Offset = when {
        !amountRect.isEmpty -> Offset(amountRect.center.x, amountRect.top + 3f)
        !dockRect.isEmpty -> Offset(dockRect.left + dockRect.width * 0.30f, dockRect.top + 12f)
        else -> Offset(screen.x * 0.30f, screen.y - 310f)
    }

    fun findAnchorForItem(itemId: String): String = when {
        lastAnchorKey?.endsWith(itemId) == true && anchors.containsKey(lastAnchorKey) -> lastAnchorKey!!
        anchors.containsKey("card_$itemId") -> "card_$itemId"
        anchors.containsKey("fast_$itemId") -> "fast_$itemId"
        else -> itemId
    }

    fun launchForward(anchorKey: String, amountRs: Int) {
        if (amountRs <= 0 || reducedMotion) return
        lastAnchorKey = anchorKey
        val screen = screenExtent
        val start = anchors[anchorKey] ?: Offset(screen.x * 0.5f, screen.y * 0.45f)
        val end = resolveNumberTopTarget(screen)
        enqueueBurst(
            reverse = false,
            anchorKey = anchorKey,
            amountRs = amountRs,
            startAnchor = start,
            endAnchor = end,
        )
    }

    fun launchReverse(anchorKey: String, amountRs: Int) {
        if (amountRs <= 0 || reducedMotion) return
        lastAnchorKey = anchorKey
        val screen = screenExtent
        val end = anchors[anchorKey] ?: Offset(screen.x * 0.5f, screen.y * 0.45f)
        val start = resolveNumberTopTarget(screen)
        enqueueBurst(
            reverse = true,
            anchorKey = anchorKey,
            amountRs = amountRs,
            startAnchor = start,
            endAnchor = end,
        )
        dockSpringVelY += 2.2f
        dockSpringVelScale -= 0.03f
    }

    fun clearImmediate() {
        activeBursts.clear()
        pendingFlyRs = 0
        pendingDrainRs = 0
        dockSpringY = 0f
        dockSpringScale = 1f
        dockSpringVelY = 0f
        dockSpringVelScale = 0f
        hasActiveBursts = false
        hasActiveReverseBursts = false
        needsFrameLoop = false
    }

    private fun enqueueBurst(
        reverse: Boolean,
        anchorKey: String,
        amountRs: Int,
        startAnchor: Offset,
        endAnchor: Offset,
    ) {
        val now = elapsedClockNs
        val rng = Random(System.nanoTime() xor amountRs.toLong())
        val particles = List(PARTICLES_PER_BURST) { idx ->
            val tFrac = idx.toFloat() / PARTICLES_PER_BURST.toFloat()
            val delayMs = (tFrac * 980f + rng.nextFloat() * 140f).toLong()
            val travelMs = (1180f + rng.nextFloat() * 680f).toLong()
            val delayNs = delayMs * 1_000_000L
            val travelNs = travelMs * 1_000_000L
            MicroParticle(
                delayNs = delayNs,
                travelNs = travelNs,
                radiusDp = 0.40f + rng.nextFloat() * 1.05f,
                baseAlpha = 0.42f + rng.nextFloat() * 0.54f,
                seedAngle = rng.nextFloat() * (2f * PI.toFloat()),
                seedOffsetX = (rng.nextFloat() - 0.5f) * 28f,
                seedOffsetY = (rng.nextFloat() - 0.5f) * 18f,
                arcLift = 110f + rng.nextFloat() * 170f,
                swirlCycles = (1.6f + rng.nextFloat() * 2.2f) * if (rng.nextBoolean()) 1f else -1f,
                swirlRadius = 18f + rng.nextFloat() * 44f,
                driftX = (rng.nextFloat() - 0.5f) * 64f,
                driftY = -28f - rng.nextFloat() * 54f,
                arrivalTimeNs = now + delayNs + travelNs,
            )
        }
        activeBursts.add(
            ParticleBurst(
                startNs = now,
                reverse = reverse,
                anchorKey = anchorKey,
                amountRs = amountRs,
                startAnchor = startAnchor,
                endAnchor = endAnchor,
                particles = particles,
            ),
        )
        recomputePendingTotals()
        needsFrameLoop = true
    }

    internal fun stepFrame(dtSec: Float) {
        val clampedDt = dtSec.coerceIn(0.001f, 0.05f)
        elapsedClockNs += (clampedDt * 1_000_000_000f).toLong()
        val nowNs = elapsedClockNs
        frameTick = nowNs
        var anyChanged = false

        val iter = activeBursts.iterator()
        while (iter.hasNext()) {
            val burst = iter.next()
            var newlyLanded = 0
            for (p in burst.particles) {
                if (!p.landed && nowNs >= p.arrivalTimeNs) {
                    p.landed = true
                    burst.landedCount++
                    newlyLanded++
                }
            }
            if (newlyLanded > 0) {
                anyChanged = true
                if (!burst.reverse) {
                    val kick = min(newlyLanded, 8)
                    dockSpringVelY += 0.34f * kick
                    dockSpringVelScale += 0.0055f * kick
                } else {
                    val kick = min(newlyLanded, 8)
                    dockSpringVelY -= 0.16f * kick
                }
            }
            if (nowNs >= burst.maxEndNs) {
                iter.remove()
                anyChanged = true
            }
        }

        if (anyChanged) {
            recomputePendingTotals()
        }

        val stiffness = 210f
        val damping = 17.5f
        val accY = -stiffness * dockSpringY - damping * dockSpringVelY
        dockSpringVelY += accY * clampedDt
        dockSpringY = (dockSpringY + dockSpringVelY * clampedDt * 60f * 0.16f).coerceIn(-12f, 12f)

        val accS = -stiffness * (dockSpringScale - 1f) - damping * dockSpringVelScale
        dockSpringVelScale += accS * clampedDt
        dockSpringScale = (dockSpringScale + dockSpringVelScale * clampedDt * 60f * 0.16f).coerceIn(0.95f, 1.07f)

        val active = activeBursts.isNotEmpty()
        val springMoving = abs(dockSpringY) > 0.04f || abs(dockSpringScale - 1f) > 0.001f
        if (!active && !springMoving) {
            dockSpringY = 0f
            dockSpringScale = 1f
            dockSpringVelY = 0f
            dockSpringVelScale = 0f
            needsFrameLoop = false
        }
    }

    private fun recomputePendingTotals() {
        var fly = 0
        var drain = 0
        var anyReverse = false
        for (b in activeBursts) {
            val frac = (b.landedCount.toFloat() / PARTICLES_PER_BURST.toFloat()).coerceIn(0f, 1f)
            val remaining = (b.amountRs * (1f - frac)).roundToInt().coerceAtLeast(0)
            if (b.reverse) {
                drain += remaining
                anyReverse = true
            } else {
                fly += remaining
            }
        }
        pendingFlyRs = fly
        pendingDrainRs = drain
        hasActiveBursts = activeBursts.isNotEmpty()
        hasActiveReverseBursts = anyReverse
    }

    internal fun currentClockNs(): Long {
        @Suppress("UNUSED_VARIABLE")
        val t = frameTick
        return elapsedClockNs
    }

    internal fun currentBursts(): List<ParticleBurst> {
        @Suppress("UNUSED_VARIABLE")
        val t = frameTick
        return activeBursts
    }
}

@Composable
fun rememberParticleFlightController(): ParticleFlightController {
    val controller = remember { ParticleFlightController() }
    val reducedMotion = AppTheme.reducedMotion
    controller.reducedMotion = reducedMotion

    LaunchedEffect(controller) {
        while (true) {
            snapshotFlow { controller.needsFrameLoop }.first { it }
            var lastNs = 0L
            while (controller.needsFrameLoop) {
                withFrameNanos { frameNs ->
                    val dt = if (lastNs == 0L) 0.016f else (frameNs - lastNs) / 1_000_000_000f
                    lastNs = frameNs
                    controller.stepFrame(dt)
                }
            }
        }
    }

    return controller
}

@Composable
fun ParticleStreamOverlay(
    controller: ParticleFlightController,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    Canvas(modifier = modifier.fillMaxSize()) {
        controller.updateScreenSize(size.width, size.height)
        val bursts = controller.currentBursts()
        if (bursts.isEmpty()) return@Canvas
        val nowNs = controller.currentClockNs()
        val pxPerDp = with(density) { 1.dp.toPx() }

        val liveTopAmount = controller.liveAmountTopAnchor()

        for (burst in bursts) {
            val p0 = if (burst.reverse) {
                liveTopAmount ?: burst.startAnchor
            } else {
                controller.liveItemAnchor(burst.anchorKey) ?: burst.startAnchor
            }
            val p2 = if (burst.reverse) {
                controller.liveItemAnchor(burst.anchorKey) ?: burst.endAnchor
            } else {
                liveTopAmount ?: burst.endAnchor
            }
            val midX = (p0.x + p2.x) * 0.5f

            for (p in burst.particles) {
                val localNs = nowNs - burst.startNs - p.delayNs
                if (localNs <= 0L) continue
                val u = (localNs.toFloat() / p.travelNs.toFloat()).coerceIn(0f, 1f)
                if (u >= 1f) continue

                val easeU = u * u * (3f - 2f * u)
                val riseEnv = sin(u * PI.toFloat()).pow(0.78f)
                val topMargin = if (burst.reverse) p0.y else p2.y
                val apexY = min(min(p0.y, p2.y), topMargin) - p.arcLift * pxPerDp * 0.52f + p.driftY * pxPerDp * riseEnv
                val ctrlX = midX + p.driftX * pxPerDp * 0.72f
                val ctrl = Offset(ctrlX, apexY)

                val inv = 1f - easeU
                val bx = inv * inv * p0.x + 2f * inv * easeU * ctrl.x + easeU * easeU * p2.x
                val by = inv * inv * p0.y + 2f * inv * easeU * ctrl.y + easeU * easeU * p2.y

                val angle = p.seedAngle + u * p.swirlCycles * (2f * PI.toFloat())
                val swirl = p.swirlRadius * pxPerDp * riseEnv * riseEnv
                val px = bx + p.seedOffsetX * pxPerDp * riseEnv + cos(angle) * swirl
                var py = by + p.seedOffsetY * pxPerDp * riseEnv + sin(angle) * swirl * 0.50f
                if (!burst.reverse && u > 0.65f) {
                    val clampFactor = ((u - 0.65f) / 0.35f).coerceIn(0f, 1f)
                    val maxAllowedY = p2.y + (1f - clampFactor) * 10f * pxPerDp
                    if (py > maxAllowedY) py = maxAllowedY
                } else if (burst.reverse && u < 0.35f) {
                    val clampFactor = (1f - u / 0.35f).coerceIn(0f, 1f)
                    val maxAllowedY = p0.y + (1f - clampFactor) * 8f * pxPerDp
                    if (py > maxAllowedY) py = maxAllowedY
                }

                val fadeIn = min(1f, u / 0.14f)
                val fadeOut = max(0f, min(1f, (1f - u) / 0.12f))
                val alpha = (p.baseAlpha * fadeIn * fadeOut).coerceIn(0f, 1f)
                if (alpha <= 0.02f) continue

                val radius = p.radiusDp * pxPerDp
                if (!isDark) {
                    drawCircle(
                        color = Color(0xFF08080A).copy(alpha = alpha * 0.24f),
                        radius = radius * 1.95f,
                        center = Offset(px, py),
                    )
                } else if (radius > 1.05f * pxPerDp) {
                    drawCircle(
                        color = Color.White.copy(alpha = alpha * 0.22f),
                        radius = radius * 2.15f,
                        center = Offset(px, py),
                    )
                }
                drawCircle(
                    color = Color.White.copy(alpha = alpha),
                    radius = radius,
                    center = Offset(px, py),
                )
            }
        }
    }
}
