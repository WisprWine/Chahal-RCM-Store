/*
 * Adapted from Kyant0/AndroidLiquidGlass + Convx LiquidBottomTabs.kt
 * Clean clear-glass floating capsule navigation with spring-damped drag physics,
 * interactive finger sheen, and live-tunable optical parameters (no chromatic dispersion by default).
 */
package com.ledgerops.counter.core.backdrop.catalog.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.ledgerops.counter.core.backdrop.Backdrop
import com.ledgerops.counter.core.backdrop.backdrops.layerBackdrop
import com.ledgerops.counter.core.backdrop.backdrops.rememberCombinedBackdrop
import com.ledgerops.counter.core.backdrop.backdrops.rememberLayerBackdrop
import com.ledgerops.counter.core.backdrop.catalog.utils.DampedDragAnimation
import com.ledgerops.counter.core.backdrop.catalog.utils.InteractiveHighlight
import com.ledgerops.counter.core.backdrop.drawBackdrop
import com.ledgerops.counter.core.backdrop.effects.blur
import com.ledgerops.counter.core.backdrop.effects.colorControls
import com.ledgerops.counter.core.backdrop.effects.lens
import com.ledgerops.counter.core.backdrop.highlight.Highlight
import com.ledgerops.counter.core.backdrop.highlight.HighlightStyle
import com.ledgerops.counter.core.backdrop.shadow.InnerShadow
import com.ledgerops.counter.core.backdrop.shadow.Shadow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

@Immutable
data class GlassNavConfig(
    val enabled: Boolean = true,
    val blurRadiusDp: Float = 6f,
    val lensHeightDp: Float = 18f,
    val lensAmountDp: Float = 24f,
    val vibrancy: Float = 1.35f,
    val surfaceOpacity: Float = 0.28f,
    val puckOpacity: Float = 0.20f,
    val highlightOpacity: Float = 0.45f,
    val pressScale: Float = 1.24f,
    val depthEffect: Boolean = false,
    val chromaticAberration: Boolean = false,
)

@Composable
fun LiquidBottomTabs(
    selectedTabIndex: () -> Int,
    onTabSelected: (index: Int) -> Unit,
    backdrop: Backdrop,
    tabsCount: Int,
    isDark: Boolean,
    activeTint: Color,
    config: GlassNavConfig = GlassNavConfig(),
    modifier: Modifier = Modifier,
    height: Dp = 62.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val resolvedContainerColor =
        if (isDark) Color(0xFF0A0A0D).copy(alpha = config.surfaceOpacity.coerceIn(0f, 0.92f))
        else Color(0xFFFAFAFC).copy(alpha = config.surfaceOpacity.coerceIn(0f, 0.92f))
    val innerHeight = height * 0.86f
    val tabsBackdrop = rememberLayerBackdrop()

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart,
    ) {
        val density = LocalDensity.current
        val tabWidth = with(density) {
            (constraints.maxWidth.toFloat() - 8f.dp.toPx()).coerceAtLeast(1f) / tabsCount.coerceAtLeast(1)
        }

        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density) {
            derivedStateOf {
                val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val fraction = (offsetAnimation.value / maxW).fastCoerceIn(-1f, 1f)
                with(density) {
                    4f.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                }
            }
        }

        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        var currentIndex by remember {
            mutableIntStateOf(selectedTabIndex())
        }
        val dampedDragAnimation = remember(animationScope, tabsCount, tabWidth, config.pressScale) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = selectedTabIndex().toFloat(),
                valueRange = 0f..(tabsCount - 1).coerceAtLeast(0).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = config.pressScale.coerceIn(1.0f, 1.55f),
                onDragStarted = {},
                onDragStopped = {
                    val targetIndex = targetValue.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                    currentIndex = targetIndex
                    animateToValue(targetIndex.toFloat())
                    onTabSelected(targetIndex)
                    animationScope.launch {
                        offsetAnimation.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(1f, 300f, 0.5f),
                        )
                    }
                },
                onDrag = { _, dragAmount ->
                    updateValue(
                        (targetValue + dragAmount.x / tabWidth * if (isLtr) 1f else -1f)
                            .fastCoerceIn(0f, (tabsCount - 1).coerceAtLeast(0).toFloat()),
                    )
                    animationScope.launch {
                        offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                    }
                },
            )
        }

        LaunchedEffect(selectedTabIndex) {
            snapshotFlow { selectedTabIndex() }
                .collectLatest { index ->
                    if (index != currentIndex || abs(dampedDragAnimation.targetValue - index) > 0.01f) {
                        currentIndex = index
                        dampedDragAnimation.animateToValue(index.toFloat())
                    }
                }
        }

        val interactiveHighlight = remember(animationScope, tabWidth, isLtr) {
            InteractiveHighlight(
                animationScope = animationScope,
                position = { size, _ ->
                    Offset(
                        x = if (isLtr) (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset
                        else size.width - (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset,
                        y = size.height / 2f,
                    )
                },
            )
        }

        Row(
            Modifier
                .graphicsLayer {
                    translationX = panelOffset
                }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { RoundedCornerShape(percent = 50) },
                    effects = {
                        if (config.enabled) {
                            colorControls(saturation = config.vibrancy)
                            if (config.blurRadiusDp > 0.2f) {
                                blur(config.blurRadiusDp.dp.toPx())
                            }
                            if (config.lensHeightDp > 0.2f && config.lensAmountDp > 0.2f) {
                                lens(
                                    refractionHeight = config.lensHeightDp.dp.toPx(),
                                    refractionAmount = config.lensAmountDp.dp.toPx(),
                                    depthEffect = config.depthEffect,
                                    chromaticAberration = config.chromaticAberration,
                                )
                            }
                        }
                    },
                    highlight = {
                        Highlight(
                            width = 0.75.dp,
                            blurRadius = 1.dp,
                            alpha = config.highlightOpacity.coerceIn(0f, 1f),
                            style = HighlightStyle.Default(),
                        )
                    },
                    shadow = {
                        Shadow(
                            radius = 18.dp,
                            color = if (isDark) Color.Black.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.14f),
                        )
                    },
                    layerBlock = {
                        val progress = dampedDragAnimation.pressProgress
                        val scale = lerp(1f, 1f + 14f.dp.toPx() / size.width.coerceAtLeast(1f), progress)
                        scaleX = scale
                        scaleY = scale
                    },
                    onDrawSurface = { drawRect(resolvedContainerColor) },
                )
                .then(interactiveHighlight.modifier)
                .height(height)
                .fillMaxWidth()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )

        CompositionLocalProvider(
            LocalLiquidBottomTabScale provides {
                lerp(1f, 1.16f, dampedDragAnimation.pressProgress)
            },
        ) {
            Row(
                Modifier
                    .clearAndSetSemantics {}
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .graphicsLayer {
                        translationX = panelOffset
                    }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { RoundedCornerShape(percent = 50) },
                        effects = {
                            if (config.enabled) {
                                val progress = dampedDragAnimation.pressProgress
                                colorControls(saturation = config.vibrancy)
                                if (config.blurRadiusDp > 0.2f) {
                                    blur(config.blurRadiusDp.dp.toPx())
                                }
                                if (config.lensHeightDp > 0.2f && config.lensAmountDp > 0.2f && progress > 0.01f) {
                                    lens(
                                        refractionHeight = config.lensHeightDp.dp.toPx() * progress,
                                        refractionAmount = config.lensAmountDp.dp.toPx() * progress,
                                        depthEffect = config.depthEffect,
                                        chromaticAberration = config.chromaticAberration,
                                    )
                                }
                            }
                        },
                        highlight = {
                            val progress = dampedDragAnimation.pressProgress
                            Highlight.Default.copy(alpha = progress * config.highlightOpacity)
                        },
                        onDrawSurface = { drawRect(resolvedContainerColor) },
                    )
                    .then(interactiveHighlight.modifier)
                    .height(innerHeight)
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .graphicsLayer(colorFilter = ColorFilter.tint(activeTint)),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }

        val puckFillColor =
            if (isDark) Color.White.copy(alpha = config.puckOpacity.coerceIn(0.02f, 0.45f))
            else Color.Black.copy(alpha = config.puckOpacity.coerceIn(0.02f, 0.35f) * 0.55f)

        Box(
            Modifier
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    translationX =
                        if (isLtr) dampedDragAnimation.value * tabWidth + panelOffset
                        else size.width - (dampedDragAnimation.value + 1f) * tabWidth + panelOffset
                }
                .then(interactiveHighlight.gestureModifier)
                .then(dampedDragAnimation.modifier)
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                    shape = { RoundedCornerShape(percent = 50) },
                    effects = {
                        if (config.enabled) {
                            val progress = dampedDragAnimation.pressProgress
                            if (progress > 0.01f && config.lensAmountDp > 0.2f) {
                                lens(
                                    refractionHeight = (config.lensHeightDp * 0.65f).dp.toPx() * progress,
                                    refractionAmount = (config.lensAmountDp * 0.72f).dp.toPx() * progress,
                                    depthEffect = config.depthEffect,
                                    chromaticAberration = config.chromaticAberration,
                                )
                            }
                        }
                    },
                    highlight = {
                        val progress = dampedDragAnimation.pressProgress
                        Highlight.Default.copy(
                            width = 0.75.dp,
                            alpha = (0.35f + 0.65f * progress) * config.highlightOpacity,
                        )
                    },
                    shadow = {
                        val progress = dampedDragAnimation.pressProgress
                        Shadow(alpha = progress * 0.5f)
                    },
                    innerShadow = {
                        val progress = dampedDragAnimation.pressProgress
                        InnerShadow(
                            radius = 8.dp * progress,
                            alpha = progress * 0.5f,
                        )
                    },
                    layerBlock = {
                        scaleX = dampedDragAnimation.scaleX
                        scaleY = dampedDragAnimation.scaleY
                        val velocity = dampedDragAnimation.velocity / 10f
                        scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                        scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                    },
                    onDrawSurface = {
                        val progress = dampedDragAnimation.pressProgress
                        drawRect(puckFillColor, alpha = 1f - progress * 0.65f)
                        drawRect(
                            (if (isDark) Color.White else Color.Black).copy(alpha = 0.04f * progress),
                        )
                    },
                )
                .height(innerHeight)
                .fillMaxWidth(1f / tabsCount.coerceAtLeast(1)),
        )
    }
}
