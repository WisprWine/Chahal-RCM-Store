package com.chahal.rcmstore.core.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

@Composable
fun SuryaText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = SuryaTheme.typography.body,
    color: Color = SuryaTheme.colors.ink,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color),
        maxLines = maxLines,
        overflow = overflow,
    )
}

@Composable
fun SuryaIcon(
    imageVector: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Image(
        imageVector = imageVector,
        contentDescription = null,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(tint),
    )
}

@Composable
fun SuryaPressScaleBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = tween(durationMillis = 150, easing = SuryaMotion.IosEase),
        label = "pressScale",
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        content = content,
    )
}

@Composable
fun SuryaPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = SuryaTheme.colors.primary,
    contentColor: Color = SuryaTheme.colors.primaryInk,
    height: Dp = 54.dp,
) {
    val shape = RoundedCornerShape(SuryaTheme.radii.button)
    SuryaPressScaleBox(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(if (enabled) containerColor else containerColor.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                SuryaIcon(imageVector = icon, tint = contentColor, size = 19.dp)
                Spacer(Modifier.width(8.dp))
            }
            SuryaText(
                text = text,
                style = SuryaTheme.typography.bodyBold,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SuryaTonalPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = SuryaTheme.colors.primarySoft,
    contentColor: Color = SuryaTheme.colors.primary,
    icon: ImageVector? = null,
) {
    SuryaPressScaleBox(
        onClick = onClick,
        modifier = modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(containerColor),
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (icon != null) {
                SuryaIcon(imageVector = icon, tint = contentColor, size = 15.dp)
            }
            SuryaText(
                text = text,
                style = SuryaTheme.typography.label,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SuryaIconCircleButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    containerColor: Color = SuryaTheme.colors.surfaceField,
    tint: Color = SuryaTheme.colors.ink,
) {
    SuryaPressScaleBox(
        onClick = onClick,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor),
    ) {
        SuryaIcon(
            imageVector = icon,
            tint = tint,
            size = 18.dp,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

@Composable
fun SuryaSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    clearLabel: String,
    onScanBarcode: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = SuryaTheme.colors
    val shape = RoundedCornerShape(SuryaTheme.radii.control)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(colors.surfaceField)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SuryaIcon(imageVector = SuryaIcons.Search, tint = colors.inkMuted, size = 18.dp)
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                SuryaText(
                    text = placeholder,
                    style = SuryaTheme.typography.body,
                    color = colors.inkMuted,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = SuryaTheme.typography.bodyBold.copy(color = colors.ink),
                cursorBrush = SolidColor(colors.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            SuryaTonalPill(
                text = clearLabel,
                onClick = { onQueryChange("") },
                containerColor = colors.surface,
                contentColor = colors.ink,
            )
        } else if (onScanBarcode != null) {
            SuryaIconCircleButton(
                icon = SuryaIcons.Barcode,
                onClick = onScanBarcode,
                size = 34.dp,
                containerColor = colors.surface,
                tint = colors.primary,
            )
        }
    }
}

@Composable
fun SuryaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
) {
    val colors = SuryaTheme.colors
    val shape = RoundedCornerShape(SuryaTheme.radii.control)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(shape)
            .background(colors.surfaceSubtle)
            .border(1.dp, colors.cardBorder, shape)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            SuryaText(
                text = placeholder,
                style = SuryaTheme.typography.body,
                color = colors.inkMuted,
                maxLines = 1,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = SuryaTheme.typography.bodyBold.copy(color = colors.ink),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun SuryaTopNavChrome(
    title: String,
    isScrolled: Boolean,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit,
) {
    val colors = SuryaTheme.colors
    val titleAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = tween(220, easing = SuryaMotion.IosEase),
        label = "navTitleAlpha",
    )
    val titleOffset by animateDpAsState(
        targetValue = if (isScrolled) 0.dp else 6.dp,
        animationSpec = tween(220, easing = SuryaMotion.IosEase),
        label = "navTitleOffset",
    )
    val borderAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = tween(220, easing = SuryaMotion.OutEase),
        label = "navBorderAlpha",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isScrolled) {
                    Modifier.hazeEffect(
                        state = hazeState,
                        style = HazeStyle(
                            backgroundColor = colors.background,
                            tint = HazeTint(colors.surfaceGlass),
                            blurRadius = 24.dp,
                        ),
                    )
                } else {
                    Modifier
                }
            )
            .statusBarsPadding()
            .height(54.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isScrolled) 0.dp else 8.dp)
                        .alpha(if (isScrolled) 0f else 0.85f)
                        .clip(CircleShape)
                        .background(colors.primary),
                )
                SuryaText(
                    text = title,
                    style = SuryaTheme.typography.bodyBold.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.ink,
                    maxLines = 1,
                    modifier = Modifier
                        .offset(y = titleOffset)
                        .alpha(titleAlpha),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                actions()
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(1.dp)
                .alpha(borderAlpha)
                .background(colors.cardBorder),
        )
    }
}

@Composable
fun SuryaSheetOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val navState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = navState,
        isBackEnabled = visible,
        onBackCompleted = onDismiss,
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(190, easing = SuryaMotion.OutEase)),
        exit = fadeOut(tween(180, easing = SuryaMotion.OutEase)),
    ) {
        val colors = SuryaTheme.colors
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val sheetShape = RoundedCornerShape(
                topStart = SuryaTheme.radii.sheet,
                topEnd = SuryaTheme.radii.sheet,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateEnterExit(
                        enter = slideInVertically(tween(300, easing = SuryaMotion.IosEase)) { it / 2 },
                        exit = slideOutVertically(tween(220, easing = SuryaMotion.IosEase)) { it / 2 },
                    )
                    .shadow(24.dp, sheetShape)
                    .clip(sheetShape)
                    .background(colors.surface)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 14.dp)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.inkMuted.copy(alpha = 0.35f)),
                )
                content()
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
fun SuryaSheetHeader(
    title: String,
    closeLabel: String,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        SuryaText(
            text = title,
            style = SuryaTheme.typography.title,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        Spacer(Modifier.width(10.dp))
        SuryaTonalPill(
            text = closeLabel,
            onClick = onClose,
            containerColor = SuryaTheme.colors.surfaceSubtle,
            contentColor = SuryaTheme.colors.ink,
        )
    }
}

@Composable
fun SuryaRollingPrice(
    amount: Int,
    style: TextStyle,
    color: Color,
    prefix: String = "₹",
) {
    AnimatedContent(
        targetState = amount,
        transitionSpec = {
            (slideInVertically(tween(220, easing = SuryaMotion.IosEase)) { it / 2 } + fadeIn(tween(180)))
                .togetherWith(slideOutVertically(tween(180, easing = SuryaMotion.OutEase)) { -it / 2 } + fadeOut(tween(140)))
        },
        label = "rollingPrice",
    ) { targetAmount ->
        SuryaText(
            text = "$prefix$targetAmount",
            style = style,
            color = color,
            maxLines = 1,
        )
    }
}
