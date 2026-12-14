package com.ledgerops.counter.core.backdrop.catalog.utils

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlin.time.TimeSource

/**
 * Spring-damped slider/tab puck state machine.
 * Single-flight job cancellation guarantees taps glide smoothly and drags never leave the puck stuck pressed.
 */
class DampedDragAnimation(
    private val animationScope: CoroutineScope,
    val initialValue: Float,
    val valueRange: ClosedRange<Float>,
    val visibilityThreshold: Float,
    val initialScale: Float,
    val pressedScaleProvider: () -> Float,
) {
    private val valueAnimationSpec = spring(0.80f, 340f, visibilityThreshold)
    private val velocityAnimationSpec = spring(0.70f, 300f, visibilityThreshold * 10f)
    private val pressProgressAnimationSpec = spring(0.86f, 520f, 0.001f)
    private val scaleXAnimationSpec = spring(0.68f, 300f, 0.001f)
    private val scaleYAnimationSpec = spring(0.72f, 300f, 0.001f)

    private val valueAnimation = Animatable(initialValue, visibilityThreshold)
    private val velocityAnimation = Animatable(0f, 5f)
    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val scaleXAnimation = Animatable(initialScale, 0.001f)
    private val scaleYAnimation = Animatable(initialScale, 0.001f)

    private var pressJob: Job? = null
    private var releaseJob: Job? = null
    private var settleJob: Job? = null
    private val dragChannel = Channel<Float>(Channel.CONFLATED)
    private val velocityTracker = VelocityTracker()
    private val startMark = TimeSource.Monotonic.markNow()

    init {
        animationScope.launch {
            for (nextVal in dragChannel) {
                valueAnimation.snapTo(nextVal)
                recordVelocity(nextVal)
            }
        }
    }

    private fun nowMillis(): Long = startMark.elapsedNow().inWholeMilliseconds

    val value: Float get() = valueAnimation.value
    val targetValue: Float get() = valueAnimation.targetValue
    val pressProgress: Float get() = pressProgressAnimation.value
    val scaleX: Float get() = scaleXAnimation.value
    val scaleY: Float get() = scaleYAnimation.value
    val velocity: Float get() = velocityAnimation.value

    fun beginDrag() {
        settleJob?.cancel()
        releaseJob?.cancel()
        pressJob?.cancel()
        velocityTracker.resetTracking()
        val pScale = pressedScaleProvider().coerceIn(1.0f, 1.55f)
        pressJob = animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(pScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(pScale, scaleYAnimationSpec) }
        }
    }

    fun dragTo(value: Float) {
        val coerced = if (value.isFinite()) value.coerceIn(valueRange) else valueAnimation.value
        settleJob?.cancel()
        dragChannel.trySend(coerced)
    }

    fun endDrag(targetIndex: Int) {
        pressJob?.cancel()
        releaseJob?.cancel()
        settleJob?.cancel()
        val target = targetIndex.toFloat().coerceIn(valueRange)
        settleJob = animationScope.launch {
            val glide = launch { valueAnimation.animateTo(target, valueAnimationSpec) }
            launch { velocityAnimation.animateTo(0f, velocityAnimationSpec) }
            launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(initialScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(initialScale, scaleYAnimationSpec) }
            glide.join()
        }
    }

    fun cancelDrag(fallbackIndex: Int) {
        endDrag(fallbackIndex)
    }

    /**
     * Smooth tap transition: swells the glass lens slightly as it glides across tabs,
     * then settles cleanly back to resting geometry.
     */
    fun animateToValue(value: Float) {
        val target = if (value.isFinite()) value.coerceIn(valueRange) else valueAnimation.value
        pressJob?.cancel()
        releaseJob?.cancel()
        settleJob?.cancel()
        val pScale = lerpFloat(1f, pressedScaleProvider().coerceIn(1.0f, 1.55f), 0.55f)
        settleJob = animationScope.launch {
            try {
                val upJob = launch {
                    launch { pressProgressAnimation.animateTo(0.85f, pressProgressAnimationSpec) }
                    launch { scaleXAnimation.animateTo(pScale, scaleXAnimationSpec) }
                    launch { scaleYAnimation.animateTo(pScale, scaleYAnimationSpec) }
                }
                val moveJob = launch {
                    valueAnimation.animateTo(target, valueAnimationSpec)
                }
                moveJob.join()
                upJob.cancel()
            } finally {
                launch { velocityAnimation.animateTo(0f, velocityAnimationSpec) }
                launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
                launch { scaleXAnimation.animateTo(initialScale, scaleXAnimationSpec) }
                launch { scaleYAnimation.animateTo(initialScale, scaleYAnimationSpec) }
            }
        }
    }

    private suspend fun recordVelocity(xVal: Float) {
        velocityTracker.addPosition(nowMillis(), Offset(xVal, 0f))
        val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-6f)
        val raw = velocityTracker.calculateVelocity().x / span
        velocityAnimation.snapTo(if (raw.isFinite()) raw else 0f)
    }

    private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
