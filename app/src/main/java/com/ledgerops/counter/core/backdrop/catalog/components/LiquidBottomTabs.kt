package com.ledgerops.counter.core.backdrop.catalog.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

@Immutable
data class GlassNavConfig(
    val enabled: Boolean = true,
    val blurRadiusDp: Float = 5.5f,
    val lensHeightDp: Float = 36f,
    val lensAmountDp: Float = 40f,
    val vibrancy: Float = 2.20f,
    val surfaceOpacity: Float = 0.16f,
    val puckOpacity: Float = 0.10f,
    val highlightOpacity: Float = 1.00f,
    val pressScale: Float = 1.30f,
    val depthEffect: Boolean = true,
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
        if (isDark) Color(0xFF060608).copy(alpha = config.surfaceOpacity.coerceIn(0.01f, 0.90f))
        else Color(0xFFFAF9F7).copy(alpha = (config.surfaceOpacity + 0.38f).coerceIn(0.48f, 0.72f))
    val innerHeight = height - 8.dp
    val islandBackdrop = rememberLayerBackdrop()
    val tabsBackdrop = rememberLayerBackdrop()
    val puckBackdrop = rememberCombinedBackdrop(backdrop, islandBackdrop, tabsBackdrop)

    val selectedTabIndexState by rememberUpdatedState(selectedTabIndex)
    val onTabSelectedState by rememberUpdatedState(onTabSelected)
    val configState by rememberUpdatedState(config)

    var widthPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val animationScope = rememberCoroutineScope()

    val tabWidthPx: () -> Float = remember(density, tabsCount) {
        {
            val padPx = with(density) { 8.dp.toPx() }
            ((widthPx - padPx) / tabsCount.coerceAtLeast(1)).coerceAtLeast(1f)
        }
    }

    val offsetAnimation = remember { Animatable(0f) }
    val panelOffset by remember(density) {
        derivedStateOf {
            val w = widthPx.coerceAtLeast(1f)
            val fraction = (offsetAnimation.value / w).fastCoerceIn(-1f, 1f)
            with(density) {
                4.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
            }
        }
    }

    var currentIndex by remember { mutableIntStateOf(selectedTabIndex().coerceIn(0, (tabsCount - 1).coerceAtLeast(0))) }
    val dampedDragAnimation = remember(animationScope, tabsCount) {
        val maxIdx = (tabsCount - 1).coerceAtLeast(0)
        val safeInit = selectedTabIndex().coerceIn(0, maxIdx).toFloat()
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = safeInit,
            valueRange = 0f..maxIdx.toFloat(),
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScaleProvider = { configState.pressScale },
        )
    }

    // Sync external programmatic tab changes (e.g. "Resume Bill" jumping Bills -> Counter, Back button) smoothly.
    LaunchedEffect(dampedDragAnimation, tabsCount) {
        snapshotFlow { selectedTabIndexState().coerceIn(0, (tabsCount - 1).coerceAtLeast(0)) }
            .distinctUntilChanged()
            .collectLatest { index ->
                currentIndex = index
                if (abs(dampedDragAnimation.targetValue - index.toFloat()) > 0.01f) {
                    dampedDragAnimation.animateToValue(index.toFloat())
                }
            }
    }

    val interactiveHighlight = remember(animationScope, density, isLtr) {
        InteractiveHighlight(
            animationScope = animationScope,
            position = { size, _ ->
                val tw = tabWidthPx()
                Offset(
                    x = if (isLtr) (dampedDragAnimation.value + 0.5f) * tw + panelOffset
                    else size.width - (dampedDragAnimation.value + 0.5f) * tw + panelOffset,
                    y = size.height / 2f,
                )
            },
        )
    }

    Box(
        modifier = modifier
            .onSizeChanged { widthPx = it.width.toFloat() }
            // Single unified gesture detector across all tabs: smooth tap glide + reliable full-bar drag
            .pointerInput(tabsCount, isLtr) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val padPx = 4.dp.toPx()
                    val tw = tabWidthPx()
                    val maxIdx = (tabsCount - 1).coerceAtLeast(0)
                    val downTabFloat = if (isLtr) {
                        ((down.position.x - padPx) / tw - 0.5f).coerceIn(0f, maxIdx.toFloat())
                    } else {
                        ((size.width - down.position.x - padPx) / tw - 0.5f).coerceIn(0f, maxIdx.toFloat())
                    }

                    var isDragging = false
                    var dragStartValue = dampedDragAnimation.value
                    var cumulativeDx = 0f
                    var cumulativeDy = 0f
                    val touchSlop = viewConfiguration.touchSlop

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            interactiveHighlight.onRelease()
                            if (isDragging) {
                                val target = dampedDragAnimation.targetValue.fastRoundToInt().fastCoerceIn(0, maxIdx)
                                currentIndex = target
                                dampedDragAnimation.endDrag(target)
                                onTabSelectedState(target)
                                animationScope.launch { offsetAnimation.animateTo(0f, spring(1f, 320f, 0.5f)) }
                            }
                            break
                        }
                        if (!change.pressed) {
                            interactiveHighlight.onRelease()
                            if (isDragging) {
                                val target = dampedDragAnimation.targetValue.fastRoundToInt().fastCoerceIn(0, maxIdx)
                                currentIndex = target
                                dampedDragAnimation.endDrag(target)
                                onTabSelectedState(target)
                                animationScope.launch {
                                    offsetAnimation.animateTo(0f, spring(1f, 320f, 0.5f))
                                }
                            } else {
                                // Single clean tap on any tab: spring glide puck smoothly to tapped tab
                                val tapTab = if (isLtr) {
                                    ((change.position.x - padPx) / tw).toInt().coerceIn(0, maxIdx)
                                } else {
                                    ((size.width - change.position.x - padPx) / tw).toInt().coerceIn(0, maxIdx)
                                }
                                currentIndex = tapTab
                                dampedDragAnimation.animateToValue(tapTab.toFloat())
                                onTabSelectedState(tapTab)
                            }
                            break
                        }

                        val delta = change.positionChange()
                        cumulativeDx += delta.x
                        cumulativeDy += delta.y
                        if (!isDragging && abs(cumulativeDx) > touchSlop && abs(cumulativeDx) > abs(cumulativeDy) * 1.15f) {
                            isDragging = true
                            // If finger started dragging from another tab, smoothly pick up under finger
                            dragStartValue = if (abs(downTabFloat - dampedDragAnimation.value) > 0.65f) {
                                downTabFloat
                            } else {
                                dampedDragAnimation.value
                            }
                            dampedDragAnimation.beginDrag()
                        }

                        if (isDragging) {
                            change.consume()
                            interactiveHighlight.onMove(change.position)
                            val dir = if (isLtr) 1f else -1f
                            val nextVal = (dragStartValue + (cumulativeDx / tw) * dir).coerceIn(0f, maxIdx.toFloat())
                            dampedDragAnimation.dragTo(nextVal)
                            animationScope.launch {
                                offsetAnimation.snapTo((cumulativeDx * 0.25f).coerceIn(-60f, 60f))
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val capsuleShape = RoundedCornerShape(percent = 50)
        val surfaceBrush = remember(isDark) {
            Brush.verticalGradient(
                colors = if (isDark) {
                    listOf(
                        Color.White.copy(alpha = 0.05f),
                        Color.Black.copy(alpha = 0.16f),
                        Color.Black.copy(alpha = 0.24f),
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = 0.36f),
                        Color.White.copy(alpha = 0.10f),
                    )
                },
            )
        }
        val outerEffects = remember(config, isDark) {
            val block: com.ledgerops.counter.core.backdrop.BackdropEffectScope.() -> Unit = {
                if (config.enabled) {
                    colorControls(
                        brightness = if (isDark) -0.10f else 0.30f,
                        contrast = if (isDark) 0.86f else 0.56f,
                        saturation = if (isDark) config.vibrancy else (config.vibrancy * 0.60f).coerceIn(0.85f, 1.45f),
                    )
                    val clampedBlur = config.blurRadiusDp.coerceIn(0f, 6f)
                    if (clampedBlur > 0.15f) {
                        blur(clampedBlur.dp.toPx())
                    }
                    val maxSafeHeight = minOf(size.width, size.height) * 0.48f
                    val hPx = minOf(config.lensHeightDp.dp.toPx(), maxSafeHeight)
                    val aPx = config.lensAmountDp.dp.toPx()
                    if (hPx > 0.5f && aPx > 0.5f) {
                        lens(
                            refractionHeight = hPx,
                            refractionAmount = aPx,
                            depthEffect = config.depthEffect,
                            chromaticAberration = config.chromaticAberration,
                        )
                    }
                }
            }
            block
        }
        val outerHighlight = remember(config.highlightOpacity, isDark) {
            {
                Highlight(
                    width = 0.85.dp,
                    blurRadius = 1.dp,
                    alpha = config.highlightOpacity.coerceIn(0f, 1f),
                    style = HighlightStyle.Default(
                        color = Color.White.copy(alpha = if (isDark) 0.58f else 0.96f),
                    ),
                )
            }
        }
        val outerShadow = remember(isDark) {
            {
                Shadow(
                    radius = if (isDark) 20.dp else 18.dp,
                    color = if (isDark) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.11f),
                )
            }
        }
        val outerLayerBlock = remember(dampedDragAnimation) {
            val block: androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit = {
                val progress = dampedDragAnimation.pressProgress
                val scale = lerp(1f, 1f + 10f.dp.toPx() / size.width.coerceAtLeast(1f), progress)
                scaleX = scale
                scaleY = scale
            }
            block
        }
        val outerDrawSurface = remember(resolvedContainerColor, surfaceBrush) {
            val block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit = {
                drawRect(resolvedContainerColor)
                drawRect(surfaceBrush)
            }
            block
        }

        // 1) Outer Clear Liquid Glass Shell (refracts scrolling screen backdrop cleanly & exports island surface)
        Box(
            Modifier
                .graphicsLayer { translationX = panelOffset }
                .drawBackdrop(
                    backdrop = backdrop,
                    exportedBackdrop = islandBackdrop,
                    shape = { capsuleShape },
                    effects = outerEffects,
                    highlight = outerHighlight,
                    shadow = outerShadow,
                    layerBlock = outerLayerBlock,
                    onDrawSurface = outerDrawSurface,
                    backdropScale = 0.5f,
                )
                .then(
                    if (!isDark) Modifier.border(0.75.dp, Color(0x1E141413), capsuleShape) else Modifier,
                )
                .then(interactiveHighlight.modifier)
                .height(height)
                .fillMaxWidth(),
        )

        // 2) Base Muted Tabs Row with Razor-Sharp Puck Cutout (BlendMode.Clear) -> ZERO duplicate under-icons!
        Row(
            Modifier
                .graphicsLayer {
                    translationX = panelOffset
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    val tw = tabWidthPx()
                    val padPx = 4.dp.toPx()
                    val velocity = dampedDragAnimation.velocity / 10f
                    val sx = dampedDragAnimation.scaleX / (1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f))
                    val sy = dampedDragAnimation.scaleY * (1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f))
                    val baseW = tw
                    val baseH = (size.height - 8.dp.toPx()).coerceAtLeast(1f)
                    val cutW = baseW * sx
                    val cutH = baseH * sy
                    val centerX = if (isLtr) {
                        padPx + (dampedDragAnimation.value + 0.5f) * tw
                    } else {
                        size.width - padPx - (dampedDragAnimation.value + 0.5f) * tw
                    }
                    val cutLeft = centerX - cutW / 2f
                    val cutTop = size.height / 2f - cutH / 2f
                    drawRoundRect(
                        color = Color.Transparent,
                        topLeft = Offset(cutLeft, cutTop),
                        size = Size(cutW, cutH),
                        cornerRadius = CornerRadius(cutH / 2f, cutH / 2f),
                        blendMode = BlendMode.Clear,
                    )
                }
                .height(height)
                .fillMaxWidth()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )

        // 3) Invisible Tinted Active Tab Buffer recorded strictly into tabsBackdrop (NO background glass baked in)
        CompositionLocalProvider(
            LocalLiquidBottomTabScale provides {
                lerp(1f, 1.15f, dampedDragAnimation.pressProgress)
            },
        ) {
            Row(
                Modifier
                    .clearAndSetSemantics {}
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .graphicsLayer { translationX = panelOffset }
                    .height(innerHeight)
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .graphicsLayer(colorFilter = ColorFilter.tint(activeTint)),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }

        // Shared puck geometry modifiers matching exact cutout coordinates above
        val slotPlacement = Modifier
            .padding(horizontal = 4.dp)
            .graphicsLayer {
                val tw = tabWidthPx()
                translationX =
                    if (isLtr) dampedDragAnimation.value * tw + panelOffset
                    else size.width - (dampedDragAnimation.value + 1f) * tw + panelOffset
            }

        val slotGrowth = Modifier.layout { measurable, constraints ->
            val velocity = dampedDragAnimation.velocity / 10f
            val sx = dampedDragAnimation.scaleX / (1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f))
            val sy = dampedDragAnimation.scaleY * (1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f))
            val width = constraints.maxWidth
            val h = constraints.maxHeight
            val grownW = (width * sx).roundToInt().coerceAtLeast(1)
            val grownH = (h * sy).roundToInt().coerceAtLeast(1)
            val child = measurable.measure(Constraints.fixed(grownW, grownH))
            layout(width, h) {
                child.placeRelative((width - grownW) / 2, (h - grownH) / 2)
            }
        }

        val puckFillColor =
            if (isDark) Color.White.copy(alpha = config.puckOpacity.coerceIn(0.01f, 0.45f))
            else Color.White.copy(alpha = (config.puckOpacity + 0.58f).coerceIn(0.62f, 0.84f))

        val puckEffects = remember(config, dampedDragAnimation) {
            val block: com.ledgerops.counter.core.backdrop.BackdropEffectScope.() -> Unit = {
                if (config.enabled) {
                    val progress = dampedDragAnimation.pressProgress
                    val lensMult = lerp(0.55f, 1.0f, progress)
                    val maxSafeHeight = minOf(size.width, size.height) * 0.46f
                    val hPx = minOf((config.lensHeightDp * lensMult).dp.toPx(), maxSafeHeight)
                    val aPx = (config.lensAmountDp * lensMult).dp.toPx()
                    if (hPx > 0.5f && aPx > 0.5f) {
                        lens(
                            refractionHeight = hPx,
                            refractionAmount = aPx,
                            depthEffect = config.depthEffect,
                            chromaticAberration = config.chromaticAberration,
                        )
                    }
                }
            }
            block
        }
        val puckHighlight = remember(config.highlightOpacity, dampedDragAnimation) {
            {
                val progress = dampedDragAnimation.pressProgress
                Highlight.Default.copy(
                    width = 0.85.dp,
                    alpha = lerp(0.50f, 1.0f, progress) * config.highlightOpacity,
                )
            }
        }
        val puckShadow = remember(isDark, dampedDragAnimation) {
            {
                val progress = dampedDragAnimation.pressProgress
                Shadow(
                    radius = 12.dp,
                    alpha = if (isDark) 0.25f + 0.45f * progress else 0.12f + 0.14f * progress,
                )
            }
        }
        val puckInnerShadow = remember(isDark, dampedDragAnimation) {
            {
                val progress = dampedDragAnimation.pressProgress
                InnerShadow(
                    radius = 6.dp * progress,
                    alpha = progress * if (isDark) 0.45f else 0.10f,
                )
            }
        }
        val puckDrawSurface = remember(puckFillColor) {
            val block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit = {
                drawRect(puckFillColor)
            }
            block
        }

        // 4) Unified Puck Glass Lens over Combined(screen, island, active tabs):
        // refracts the frosted/tinted ISLAND ITSELF + crisp active icon with zero duplicates!
        Box(
            slotPlacement
                .height(innerHeight)
                .fillMaxWidth(1f / tabsCount.coerceAtLeast(1))
                .then(slotGrowth)
                .drawBackdrop(
                    backdrop = puckBackdrop,
                    shape = { capsuleShape },
                    effects = puckEffects,
                    highlight = puckHighlight,
                    shadow = puckShadow,
                    innerShadow = puckInnerShadow,
                    onDrawSurface = puckDrawSurface,
                ),
        )
    }
}
