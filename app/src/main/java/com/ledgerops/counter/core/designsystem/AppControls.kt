package com.ledgerops.counter.core.designsystem

import android.view.SoundEffectConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Domchat pure-black glass surface in Dark mode; crisp elevated Apple card in Light mode. */
@Composable
fun Modifier.appGlassSurface(
    shape: Shape,
    elevated: Boolean = false,
    fillColor: Color? = null,
    borderWidth: Dp = 0.5.dp,
): Modifier {
    val colors = AppTheme.colors
    val bg = fillColor ?: if (elevated) colors.surfaceElevated else colors.surface
    val resolvedWidth = if (colors.isDark) borderWidth else borderWidth.coerceAtLeast(0.75.dp)
    val borderBrush = if (elevated && colors.isDark) {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.34f),
            0.40f to Color.White.copy(alpha = 0.10f),
            1.0f to Color.Transparent,
        )
    } else if (colors.isDark) {
        Brush.verticalGradient(
            0.0f to colors.specularTop,
            0.45f to colors.specularMid,
            1.0f to colors.specularBottom,
        )
    } else {
        Brush.verticalGradient(
            0.0f to colors.specularTop,
            0.50f to colors.specularMid,
            1.0f to colors.specularBottom,
        )
    }
    return this
        .clip(shape)
        .background(bg)
        .border(width = resolvedWidth, brush = borderBrush, shape = shape)
}

@Composable
fun AppText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = AppTheme.typography.body,
    color: Color = AppTheme.colors.ink,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    textAlign: TextAlign = TextAlign.Unspecified,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color, textAlign = textAlign),
        maxLines = maxLines,
        overflow = overflow,
    )
}

@Composable
fun AppIcon(
    imageVector: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    contentDescription: String? = null,
) {
    androidx.compose.foundation.Image(
        imageVector = imageVector,
        contentDescription = contentDescription,
        colorFilter = ColorFilter.tint(tint),
        modifier = modifier.size(size),
    )
}

@Composable
fun AppPressScaleBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    scaleOnPress: Float = 0.96f,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val view = LocalView.current
    val reducedMotion = AppTheme.reducedMotion
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed && enabled && !reducedMotion) scaleOnPress else 1f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 140, easing = FastOutSlowInEasing),
        label = "pressScale",
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    onClick()
                },
            ),
        contentAlignment = contentAlignment,
        content = content,
    )
}

/** Primary CTA button: pure White (#FFFFFF) in Dark mode, obsidian (#090A0D) in Light mode. */
@Composable
fun AppPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 52.dp,
    containerColor: Color? = null,
    contentColor: Color? = null,
) {
    val colors = AppTheme.colors
    val bg = containerColor ?: colors.primary
    val fg = contentColor ?: colors.primaryInk
    val shape = CircleShape
    if (enabled) {
        AppPressScaleBox(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier
                .height(height)
                .clip(shape)
                .background(bg)
                .padding(horizontal = 20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (icon != null) {
                    AppIcon(imageVector = icon, tint = fg, size = 18.dp)
                }
                AppText(
                    text = text,
                    style = AppTheme.typography.button,
                    color = fg,
                    maxLines = 1,
                )
            }
        }
    } else {
        AppPressScaleBox(
            onClick = onClick,
            enabled = false,
            modifier = modifier
                .height(height)
                .clip(shape)
                .background(colors.surfaceSubtle)
                .border(0.6.dp, colors.cardBorder, shape)
                .padding(horizontal = 20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (icon != null) {
                    AppIcon(imageVector = icon, tint = colors.inkMuted, size = 18.dp)
                }
                AppText(
                    text = text,
                    style = AppTheme.typography.button,
                    color = colors.inkMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Tactile pill button for destructive actions (Delete / Remove / Sign Out) — never bare floating text. */
@Composable
fun AppDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = AppIcons.Trash,
    filled: Boolean = false,
    height: Dp = 48.dp,
) {
    val colors = AppTheme.colors
    val shape = CircleShape
    val bg = if (filled) colors.danger else colors.dangerSoft
    val fg = if (filled) Color.White else colors.danger
    val borderColor = if (filled) colors.danger else colors.danger.copy(alpha = if (colors.isDark) 0.34f else 0.24f)
    AppPressScaleBox(
        onClick = onClick,
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(bg)
            .border(0.75.dp, borderColor, shape)
            .padding(horizontal = 18.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                AppIcon(imageVector = icon, tint = fg, size = 16.dp)
            }
            AppText(
                text = text,
                style = AppTheme.typography.button.copy(fontSize = 14.5.sp),
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun AppTonalPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color? = null,
    contentColor: Color? = null,
    badgeCount: Int = 0,
    enabled: Boolean = true,
) {
    val colors = AppTheme.colors
    val shape = CircleShape
    val bg = containerColor ?: colors.surfaceSubtle
    val fg = contentColor ?: colors.ink
    AppPressScaleBox(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(40.dp)
            .appGlassSurface(shape = shape, fillColor = bg)
            .padding(horizontal = 14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                AppIcon(imageVector = icon, tint = fg, size = 16.dp)
            }
            AppText(
                text = text,
                style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 1,
            )
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(colors.secondary),
                    contentAlignment = Alignment.Center,
                ) {
                    AppText(
                        text = badgeCount.toString(),
                        style = AppTheme.typography.label.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = colors.secondaryInk,
                    )
                }
            }
        }
    }
}

@Composable
fun AppIconCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    active: Boolean = false,
) {
    val colors = AppTheme.colors
    Box(modifier = modifier) {
        AppPressScaleBox(
            onClick = onClick,
            modifier = Modifier
                .size(40.dp)
                .appGlassSurface(
                    shape = CircleShape,
                    fillColor = if (active) colors.primary else colors.surface,
                    borderWidth = if (active) 0.dp else 0.5.dp,
                ),
        ) {
            AppIcon(
                imageVector = icon,
                tint = if (active) colors.primaryInk else colors.ink,
                size = 18.dp,
                contentDescription = contentDescription,
            )
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(17.dp)
                    .clip(CircleShape)
                    .background(colors.secondary),
                contentAlignment = Alignment.Center,
            ) {
                AppText(
                    text = badgeCount.toString(),
                    style = AppTheme.typography.label.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = colors.secondaryInk,
                )
            }
        }
    }
}

@Composable
fun AppBadge(
    text: String,
    color: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    glassBorder: Boolean = true,
) {
    val colors = AppTheme.colors
    val resolvedFill = if (colors.isDark) Color.Black else color
    Box(
        modifier = modifier
            .then(
                if (colors.isDark || glassBorder) {
                    Modifier.appGlassSurface(shape = CircleShape, fillColor = resolvedFill)
                } else {
                    Modifier
                        .clip(CircleShape)
                        .background(resolvedFill)
                },
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        AppText(
            text = text,
            style = AppTheme.typography.label.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
            color = textColor,
            maxLines = 1,
        )
    }
}

/** Vertical odometer roll for animated item counts, totals, and card quantity badges. */
@Composable
fun RollingCounterText(
    count: Int,
    modifier: Modifier = Modifier,
    formatter: (Int) -> String = { it.toString() },
    style: TextStyle = AppTheme.typography.priceTabular,
    color: Color = AppTheme.colors.ink,
) {
    AnimatedContent(
        targetState = count,
        transitionSpec = {
            val increasing = targetState >= initialState
            (
                slideInVertically(spring(dampingRatio = 0.84f, stiffness = 260f)) {
                    if (increasing) it / 2 else -it / 2
                } + fadeIn(tween(220))
                ) togetherWith (
                slideOutVertically(spring(dampingRatio = 0.88f, stiffness = 280f)) {
                    if (increasing) -it / 2 else it / 2
                } + fadeOut(tween(180))
                )
        },
        label = "rollingCounter",
        modifier = modifier,
    ) { target ->
        AppText(
            text = formatter(target),
            style = style,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .appGlassSurface(shape = shape, fillColor = colors.surface)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (leadingIcon != null) {
            AppIcon(imageVector = leadingIcon, tint = colors.inkMuted, size = 18.dp)
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                AppText(
                    text = placeholder,
                    style = AppTheme.typography.body,
                    color = colors.inkMuted,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                visualTransformation = visualTransformation,
                textStyle = AppTheme.typography.body.copy(color = colors.ink),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

/** Smooth spring-sliding segmented pill control for Weight/Rupee, Packaged/Loose, Single/Sizes, Owner tabs, etc. */
@Composable
fun <T> GlidingSegmentedTabs(
    items: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    onSelectWithOrigin: ((T, Offset) -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val view = LocalView.current
    val reducedMotion = AppTheme.reducedMotion
    val selectedIndex = items.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val count = items.size.coerceAtLeast(1)
    val animatedIndexState = animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = if (reducedMotion) tween(120) else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f),
        label = "segPill",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .appGlassSurface(
                shape = CircleShape,
                fillColor = if (colors.isDark) colors.surface else colors.surfaceSubtle,
            )
            .padding(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(1f / count)
                .height(36.dp)
                .graphicsLayer {
                    translationX = size.width * animatedIndexState.value
                }
                .then(
                    if (colors.isDark) {
                        Modifier
                            .clip(CircleShape)
                            .background(colors.primary)
                    } else {
                        Modifier.appGlassSurface(
                            shape = CircleShape,
                            fillColor = colors.surface,
                            borderWidth = 0.8.dp,
                        )
                    },
                ),
        )
        Row(modifier = Modifier.fillMaxSize()) {
            val feedback = LocalAppFeedback.current
            items.forEach { (key, label) ->
                val active = key == selected
                val activeInk = if (colors.isDark) colors.primaryInk else colors.ink
                var centerOffset by remember(key) { mutableStateOf<Offset?>(null) }
                AppPressScaleBox(
                    onClick = {
                        val origin = centerOffset
                        if (onSelectWithOrigin != null && origin != null) {
                            onSelectWithOrigin(key, origin)
                        } else {
                            if (!active) feedback?.tap()
                            onSelect(key)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .onGloballyPositioned { coords ->
                            centerOffset = coords.boundsInRoot().center
                        },
                ) {
                    AppText(
                        text = label,
                        style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                        color = if (active) activeInk else colors.inkMuted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Directional Apple-style horizontal slide transition for switching pages, categories, and inner tabs. */
fun <T> directionalSlideTransform(
    isForward: Boolean,
    offsetFraction: Int = 5,
    reducedMotion: Boolean = false,
): ContentTransform {
    if (reducedMotion) {
        return fadeIn(tween(150)) togetherWith fadeOut(tween(120))
    }
    val dir = if (isForward) 1 else -1
    val enterSlide = spring<IntOffset>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 400f)
    val exitSlide = spring<IntOffset>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f)
    return (
        slideInHorizontally(animationSpec = enterSlide) { w -> (w / offsetFraction) * dir } +
            fadeIn(animationSpec = tween(210))
        ).togetherWith(
        slideOutHorizontally(animationSpec = exitSlide) { w -> -(w / offsetFraction) * dir } +
            fadeOut(animationSpec = tween(150)),
    )
}

@Composable
fun <T : Enum<T>> DirectionalTabContent(
    targetState: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val view = LocalView.current
    val reducedMotion = AppTheme.reducedMotion
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            directionalSlideTransform<T>(
                isForward = targetState.ordinal >= initialState.ordinal,
                offsetFraction = 4,
                reducedMotion = reducedMotion,
            )
        },
        label = "tabSlide",
    ) { state ->
        content(state)
    }
}

@Stable
class OneUiScrollCollapseState(
    private val maxCollapsePx: Float,
) {
    var offsetPx by mutableFloatStateOf(0f)
        internal set

    val fraction: Float
        get() = if (maxCollapsePx <= 0f) 0f else (offsetPx / maxCollapsePx).coerceIn(0f, 1f)

    fun reset() {
        offsetPx = 0f
    }

    val nestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val delta = available.y
            // Dragging finger UP (delta < 0) collapses header first
            if (delta < 0f && offsetPx < maxCollapsePx) {
                val old = offsetPx
                offsetPx = (offsetPx - delta).coerceIn(0f, maxCollapsePx)
                val consumed = -(offsetPx - old)
                return Offset(0f, consumed)
            }
            return Offset.Zero
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            val delta = available.y
            // Dragging finger DOWN after child reached top expands header smoothly back
            if (delta > 0f && offsetPx > 0f) {
                val old = offsetPx
                offsetPx = (offsetPx - delta).coerceIn(0f, maxCollapsePx)
                val used = old - offsetPx
                return Offset(0f, used)
            }
            return Offset.Zero
        }
    }
}

/**
 * Domchat OneUI Collapsing Centered Header:
 * - Spacious 27% screen height expanded area matching Domchat Character/JAI Hub
 * - Centered Geist Serif title with generous open breathing room above first content
 * - Zero bottom fade at rest so unscrolled items/tabs stay 100% crisp
 */
@Composable
fun rememberOneUiCollapseState(compactHeightDp: Dp = 56.dp): OneUiScrollCollapseState {
    val density = LocalDensity.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
    val expandedHeightDp = maxOf(screenHeightDp * 0.27f, compactHeightDp + 128.dp)
    val rangePx = with(density) { (expandedHeightDp - compactHeightDp).coerceAtLeast(1.dp).toPx() }
    return remember(rangePx) { OneUiScrollCollapseState(rangePx) }
}

@Composable
fun OneUiCollapsingScaffold(
    title: String,
    subtitle: String = "",
    collapseState: OneUiScrollCollapseState,
    forceTopFade: Boolean = false,
    navigationIcon: @Composable RowScope.() -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable (topInsetPadding: Dp) -> Unit,
) {
    val colors = AppTheme.colors
    val reducedMotion = AppTheme.reducedMotion
    val density = LocalDensity.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
    val statusTopDp = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
    val compactHeightDp = 56.dp
    val expandedHeightDp = maxOf(screenHeightDp * 0.27f, compactHeightDp + 128.dp)
    val totalTravelDp = (expandedHeightDp - compactHeightDp).coerceAtLeast(1.dp)
    val totalTravelPx = with(density) { totalTravelDp.toPx() }

    // Scrollable body translates 1:1 with header collapse via graphicsLayer (zero staggered header jump or grid relayout)
    val fixedExpandedTopInset = statusTopDp + expandedHeightDp + 18.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(collapseState.nestedScrollConnection),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layout { measurable, constraints ->
                    val extraPx = totalTravelPx.roundToInt().coerceAtLeast(0)
                    val tallConstraints = constraints.copy(
                        minHeight = constraints.minHeight + extraPx,
                        maxHeight = if (constraints.maxHeight == Constraints.Infinity) {
                            Constraints.Infinity
                        } else {
                            constraints.maxHeight + extraPx
                        },
                    )
                    val placeable = measurable.measure(tallConstraints)
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.place(0, 0)
                    }
                }
                .graphicsLayer {
                    translationY = -totalTravelPx * collapseState.fraction
                },
        ) {
            content(fixedExpandedTopInset)
        }

        // Header optical backdrop with continuous soft feathered gradient (Layout/Draw phase only)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val f = collapseState.fraction
                    val fadeGradientAlpha = maxOf((f / 0.14f).coerceIn(0f, 1f), if (forceTopFade) 1f else 0f)
                    val curHeightDp = expandedHeightDp - totalTravelDp * f
                    val featherTailDp = 16.dp + 40.dp * fadeGradientAlpha
                    val targetH = (statusTopDp + curHeightDp + featherTailDp).roundToPx().coerceAtLeast(1)
                    val p = measurable.measure(constraints.copy(minHeight = targetH, maxHeight = targetH))
                    layout(p.width, targetH) { p.place(0, 0) }
                }
                .drawBehind {
                    val f = collapseState.fraction
                    val curHeightDp = expandedHeightDp - totalTravelDp * f
                    val fadeGradientAlpha = maxOf((f / 0.14f).coerceIn(0f, 1f), if (forceTopFade) 1f else 0f)
                    val headerPx = (statusTopDp + curHeightDp).toPx()
                    val stop = (headerPx / size.height).coerceIn(0.1f, 0.92f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to colors.background,
                            (stop * 0.94f) to colors.background.copy(alpha = 0.98f),
                            (stop + (1f - stop) * 0.45f) to colors.background.copy(
                                alpha = if (fadeGradientAlpha > 0.01f) 0.68f * fadeGradientAlpha else 0.42f,
                            ),
                            1.0f to Color.Transparent,
                        ),
                    )
                },
        )

        // Expanded OneUI centered display block + pinned top actions bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .layout { measurable, constraints ->
                    val curH = (expandedHeightDp - totalTravelDp * collapseState.fraction)
                        .roundToPx()
                        .coerceAtLeast(compactHeightDp.roundToPx())
                    val p = measurable.measure(constraints.copy(minHeight = curH, maxHeight = curH))
                    layout(p.width, curH) { p.place(0, 0) }
                }
                .padding(horizontal = 22.dp),
        ) {
            AnimatedContent(
                targetState = title to subtitle,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(140)) togetherWith fadeOut(tween(110))
                    } else {
                        (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 5 }) togetherWith
                            (fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 5 })
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = compactHeightDp)
                    .layout { measurable, constraints ->
                        val curH = expandedHeightDp - totalTravelDp * collapseState.fraction
                        val titleH = (curH - compactHeightDp).roundToPx().coerceAtLeast(0)
                        val p = measurable.measure(constraints.copy(minHeight = titleH, maxHeight = titleH))
                        layout(p.width, titleH) { p.place(0, 0) }
                    }
                    .graphicsLayer {
                        val f = collapseState.fraction
                        alpha = (1f - (f / 0.50f)).coerceIn(0f, 1f)
                        translationY = if (reducedMotion) 0f else -16.dp.toPx() * f
                    },
                label = "expandedHeaderTitle",
            ) { (curTitle, curSub) ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppText(
                            text = curTitle,
                            style = AppTheme.typography.displayHero.copy(fontSize = 38.sp, lineHeight = 42.sp),
                            color = colors.ink,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                        if (curSub.isNotBlank()) {
                            AppText(
                                text = curSub,
                                style = AppTheme.typography.body.copy(fontSize = 14.5.sp),
                                color = colors.inkMuted,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Pinned compact toolbar row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(compactHeightDp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    navigationIcon()
                    Box(modifier = Modifier.weight(1f)) {
                        AnimatedContent(
                            targetState = title,
                            transitionSpec = {
                                if (reducedMotion) {
                                    fadeIn(tween(140)) togetherWith fadeOut(tween(110))
                                } else {
                                    (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 3 }) togetherWith
                                        (fadeOut(tween(140)) + slideOutVertically(tween(140)) { -it / 3 })
                                }
                            },
                            modifier = Modifier.graphicsLayer {
                                val ca = ((collapseState.fraction - 0.66f) / 0.34f).coerceIn(0f, 1f)
                                alpha = ca
                                translationY = if (reducedMotion) 0f else 6.dp.toPx() * (1f - ca)
                            },
                            label = "collapsedHeaderTitle",
                        ) { curTitle ->
                            AppText(
                                text = curTitle,
                                style = AppTheme.typography.title.copy(fontSize = 21.sp),
                                color = colors.ink,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
        }
    }
}

/** Domchat-inspired black-glass drag-to-dismiss bottom sheet overlay. */
@Composable
fun AppSheetOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AppTheme.colors
    val feedback = LocalAppFeedback.current
    val scope = rememberCoroutineScope()
    val dragY = remember { Animatable(0f) }
    val sheetScrollState = rememberScrollState()
    val topFadeAlpha by animateFloatAsState(
        targetValue = if (scrollable && sheetScrollState.canScrollBackward) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "sheetTopFade",
    )
    val bottomFadeAlpha by animateFloatAsState(
        targetValue = if (scrollable && sheetScrollState.canScrollForward) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "sheetBottomFade",
    )

    if (visible) {
        BackHandler(enabled = true) {
            feedback?.tap()
            onDismiss()
        }
    }

    LaunchedEffect(visible) {
        if (!visible) {
            dragY.snapTo(0f)
            sheetScrollState.scrollTo(0)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(160)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            feedback?.tap()
                            onDismiss()
                        },
                    ),
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f),
                initialOffsetY = { it },
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                animationSpec = tween(200),
                targetOffsetY = { it },
            ) + fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = dragY.value.coerceAtLeast(0f)
                    }
                    .appGlassSurface(shape = shape, elevated = true)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 22.dp)
                    .padding(top = 10.dp, bottom = 24.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (dragY.value > 150f) {
                                        onDismiss()
                                    } else {
                                        scope.launch {
                                            dragY.animateTo(0f, spring(0.8f, 450f))
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { dragY.animateTo(0f, spring(0.8f, 450f)) }
                                },
                                onVerticalDrag = { _, dy ->
                                    scope.launch {
                                        dragY.snapTo((dragY.value + dy).coerceAtLeast(0f))
                                    }
                                },
                            )
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(colors.inkSubtle),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 590.dp)
                        .then(
                            if (scrollable) {
                                Modifier
                                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                    .drawWithContent {
                                        drawContent()
                                        val h = size.height
                                        if (h > 1f) {
                                            val topPx = (28.dp.toPx() * topFadeAlpha).coerceAtMost(h * 0.25f)
                                            val botPx = (18.dp.toPx() * bottomFadeAlpha).coerceAtMost(h * 0.20f)
                                            val topFrac = (topPx / h).coerceIn(0f, 0.25f)
                                            val botFrac = (botPx / h).coerceIn(0f, 0.20f)
                                            if (topFrac > 0.002f || botFrac > 0.002f) {
                                                drawRect(
                                                    brush = Brush.verticalGradient(
                                                        0.0f to if (topFrac > 0.002f) Color.Transparent else Color.Black,
                                                        topFrac.coerceAtLeast(0.001f) to Color.Black,
                                                        (1f - botFrac).coerceAtLeast(topFrac + 0.01f).coerceAtMost(0.999f) to Color.Black,
                                                        1.0f to if (botFrac > 0.002f) Color.Transparent else Color.Black,
                                                    ),
                                                    blendMode = BlendMode.DstIn,
                                                )
                                            }
                                        }
                                    }
                                    .verticalScroll(sheetScrollState)
                            } else {
                                Modifier
                            },
                        ),
                    content = content,
                )
            }
        }
    }
}

@Composable
fun AppSettingsGroup(
    title: String = "",
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (title.isNotBlank()) {
            AppText(
                text = title,
                style = AppTheme.typography.label.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                ),
                color = colors.ink.copy(alpha = 0.86f),
                modifier = Modifier.padding(start = 16.dp, bottom = 2.dp),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .appGlassSurface(shape = RoundedCornerShape(20.dp), fillColor = colors.surface)
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            content = content,
        )
    }
}

@Composable
fun AppSettingsDivider(horizontalInset: Dp = 18.dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalInset)
            .height(0.5.dp)
            .background(AppTheme.colors.surfaceHairline),
    )
}

@Composable
fun AppSheetHeader(
    title: String,
    closeLabel: String,
    onClose: () -> Unit,
    subtitle: String = "",
) {
    val colors = AppTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                AppText(text = title, style = AppTheme.typography.title)
                if (subtitle.isNotBlank()) {
                    AppText(text = subtitle, style = AppTheme.typography.label, color = colors.inkMuted)
                }
            }
            Spacer(Modifier.width(12.dp))
            val feedback = LocalAppFeedback.current
            AppIconCircleButton(
                icon = AppIcons.Close,
                contentDescription = closeLabel,
                onClick = {
                    feedback?.tap()
                    onClose()
                },
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .height(0.5.dp)
                .background(colors.surfaceHairline),
        )
    }
}

@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val feedback = LocalAppFeedback.current
    val reducedMotion = AppTheme.reducedMotion
    val density = LocalDensity.current
    val maxPx = with(density) { 22.dp.toPx() }
    val thumbOffsetState = animateFloatAsState(
        targetValue = if (checked) maxPx else 0f,
        animationSpec = if (reducedMotion) tween(100) else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 500f),
        label = "appSwitchThumb",
    )
    AppPressScaleBox(
        onClick = {
            feedback?.tap()
            onCheckedChange(!checked)
        },
        modifier = modifier
            .width(52.dp)
            .height(30.dp)
            .appGlassSurface(
                shape = CircleShape,
                fillColor = if (checked) colors.primary else colors.surfaceSubtle,
            )
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffsetState.value.roundToInt(), 0) }
                .size(22.dp)
                .clip(CircleShape)
                .background(if (checked) colors.primaryInk else colors.inkMuted),
        )
    }
}

@Composable
fun AppSettingsNavRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    value: String = "",
    leadingIcon: ImageVector? = null,
) {
    val colors = AppTheme.colors
    AppPressScaleBox(
        onClick = onClick,
        scaleOnPress = 0.985f,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .appGlassSurface(shape = RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(imageVector = leadingIcon, tint = colors.ink, size = 17.dp)
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                AppText(text = title, style = AppTheme.typography.bodyBold, color = colors.ink, maxLines = 1)
                if (subtitle.isNotBlank()) {
                    AppText(text = subtitle, style = AppTheme.typography.label, color = colors.inkMuted, maxLines = 1)
                }
            }
            if (value.isNotBlank()) {
                AppText(
                    text = value,
                    style = AppTheme.typography.label.copy(fontWeight = FontWeight.Medium),
                    color = colors.inkMuted,
                    maxLines = 1,
                )
            }
            AppIcon(imageVector = AppIcons.ChevronRight, tint = colors.inkSubtle, size = 16.dp)
        }
    }
}
