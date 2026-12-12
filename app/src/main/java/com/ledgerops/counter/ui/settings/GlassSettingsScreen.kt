package com.ledgerops.counter.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledgerops.counter.core.backdrop.catalog.components.GlassNavConfig
import com.ledgerops.counter.core.designsystem.AppIcons
import com.ledgerops.counter.core.designsystem.AppPressScaleBox
import com.ledgerops.counter.core.designsystem.AppPrimaryButton
import com.ledgerops.counter.core.designsystem.AppText
import com.ledgerops.counter.core.designsystem.AppTheme
import com.ledgerops.counter.core.designsystem.AppTonalPill
import com.ledgerops.counter.core.designsystem.ThemePreference
import com.ledgerops.counter.core.designsystem.appGlassSurface
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Full-screen interactive Liquid Glass Playground + Demo Sandbox overlay rendered inside
 * the main backdrop layer so the real floating LiquidBottomTabs bar stays live at the bottom.
 */
@Composable
fun GlassSettingsScreen(
    config: GlassNavConfig,
    themePreference: ThemePreference,
    onUpdateConfig: (GlassNavConfig) -> Unit,
    onResetConfig: () -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    onPopulateMockData: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(top = 12.dp, bottom = 126.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppTonalPill(text = strings.close, onClick = onClose)
            AppText(text = strings.glassTitle, style = AppTheme.typography.title)
            AppTonalPill(text = "Reset", onClick = onResetConfig)
        }

        AppText(
            text = strings.glassSub,
            style = AppTheme.typography.body,
            color = colors.inkMuted,
        )

        // One-tap Rich Mock Data Seeder for instant testing across every tab & flow
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .appGlassSurface(shape = RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                AppText(text = "Test Dataset & Flows", style = AppTheme.typography.bodyBold)
                AppText(
                    text = "Load 14 packaged & loose items, multi-size packs, held baskets, bills, returns, suppliers & khata accounts.",
                    style = AppTheme.typography.label,
                    color = colors.inkMuted,
                )
            }
            AppPrimaryButton(
                text = "Load Rich Mock Store Data",
                icon = AppIcons.Plus,
                onClick = onPopulateMockData,
                height = 46.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Preview Surface Mode
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .appGlassSurface(shape = RoundedCornerShape(20.dp))
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                AppText(text = "Preview Surface Mode", style = AppTheme.typography.bodyBold)
                AppText(
                    text = "Test clear glass over Dark or Light",
                    style = AppTheme.typography.label,
                    color = colors.inkMuted,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(ThemePreference.DARK to "Dark", ThemePreference.LIGHT to "Light").forEach { (pref, lbl) ->
                    val active = (pref == ThemePreference.DARK && colors.isDark) ||
                        (pref == ThemePreference.LIGHT && !colors.isDark)
                    AppPressScaleBox(
                        onClick = { onSetTheme(pref) },
                        modifier = Modifier
                            .appGlassSurface(
                                shape = CircleShape,
                                fillColor = if (active) colors.primary else colors.surfaceSubtle,
                            )
                            .padding(horizontal = 13.dp, vertical = 7.dp),
                    ) {
                        AppText(
                            text = lbl,
                            style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                            color = if (active) colors.primaryInk else colors.ink,
                        )
                    }
                }
            }
        }

        // Readout chip with exact tuning values for reporting back final settings
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .appGlassSurface(shape = RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppText(
                text = "ACTIVE PRESET",
                style = AppTheme.typography.label.copy(letterSpacing = 0.8.sp),
                color = colors.inkMuted,
            )
            AppText(
                text = String.format(
                    Locale.US,
                    "blur=%.1f · lensH=%.1f · lensA=%.1f · opacity=%.2f · vib=%.2f · rim=%.2f · puck=%.2f · scale=%.2f · depth=%s · disp=%s",
                    config.blurRadiusDp,
                    config.lensHeightDp,
                    config.lensAmountDp,
                    config.surfaceOpacity,
                    config.vibrancy,
                    config.highlightOpacity,
                    config.puckOpacity,
                    config.pressScale,
                    config.depthEffect,
                    config.chromaticAberration,
                ),
                style = AppTheme.typography.mono,
                color = colors.price,
            )
        }

        // Toggles & Sliders card (pure black + glassy border)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .appGlassSurface(shape = RoundedCornerShape(24.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            GlassSwitchRow(
                label = "Liquid Glass Nav Shader",
                subtitle = "Real-time RuntimeShader refraction & frosted blur",
                checked = config.enabled,
                onToggle = { onUpdateConfig(config.copy(enabled = it)) },
            )

            GlassSliderRow(
                label = "Surface Tint Opacity",
                value = config.surfaceOpacity,
                range = 0.01f..0.85f,
                valueLabel = String.format(Locale.US, "%.2f", config.surfaceOpacity),
                onValueChange = { onUpdateConfig(config.copy(surfaceOpacity = it)) },
            )

            GlassSliderRow(
                label = "Blur Radius",
                value = config.blurRadiusDp,
                range = 0f..24f,
                valueLabel = "${config.blurRadiusDp.roundToInt()} dp",
                onValueChange = { onUpdateConfig(config.copy(blurRadiusDp = it)) },
            )

            GlassSliderRow(
                label = "Lens Height",
                value = config.lensHeightDp,
                range = 0f..26f,
                valueLabel = "${config.lensHeightDp.roundToInt()} dp",
                onValueChange = { onUpdateConfig(config.copy(lensHeightDp = it)) },
            )

            GlassSliderRow(
                label = "Lens Refraction Amount",
                value = config.lensAmountDp,
                range = 0f..48f,
                valueLabel = "${config.lensAmountDp.roundToInt()} dp",
                onValueChange = { onUpdateConfig(config.copy(lensAmountDp = it)) },
            )

            GlassSliderRow(
                label = "Backdrop Vibrancy",
                value = config.vibrancy,
                range = 0.5f..2.2f,
                valueLabel = String.format(Locale.US, "%.2fx", config.vibrancy),
                onValueChange = { onUpdateConfig(config.copy(vibrancy = it)) },
            )

            GlassSliderRow(
                label = "Highlight Rim Alpha",
                value = config.highlightOpacity,
                range = 0f..1f,
                valueLabel = String.format(Locale.US, "%.2f", config.highlightOpacity),
                onValueChange = { onUpdateConfig(config.copy(highlightOpacity = it)) },
            )

            GlassSliderRow(
                label = "Puck Tint Opacity",
                value = config.puckOpacity,
                range = 0.01f..0.45f,
                valueLabel = String.format(Locale.US, "%.2f", config.puckOpacity),
                onValueChange = { onUpdateConfig(config.copy(puckOpacity = it)) },
            )

            GlassSliderRow(
                label = "Puck Drag Magnification",
                value = config.pressScale,
                range = 1.0f..1.45f,
                valueLabel = String.format(Locale.US, "%.2fx", config.pressScale),
                onValueChange = { onUpdateConfig(config.copy(pressScale = it)) },
            )

            GlassSwitchRow(
                label = "3D Depth Shading",
                subtitle = "Extra edge normal curvature depth",
                checked = config.depthEffect,
                onToggle = { onUpdateConfig(config.copy(depthEffect = it)) },
            )

            GlassSwitchRow(
                label = "Chromatic Dispersion",
                subtitle = "Off by default for pure clear glass",
                checked = config.chromaticAberration,
                onToggle = { onUpdateConfig(config.copy(chromaticAberration = it)) },
            )
        }

        // Refraction test strip below controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .appGlassSurface(shape = RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AppText(text = "Refraction Test Strip (scroll down under bar)", style = AppTheme.typography.bodyBold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    Color(0xFFFFFFFF) to "White",
                    Color(0xFF34D399) to "₹165",
                    Color(0xFFFBBF24) to "Hold",
                    Color(0xFF3B82F6) to "UPI",
                ).forEach { (c, lbl) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.verticalGradient(listOf(c, c.copy(alpha = 0.35f)))),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppText(
                            text = lbl,
                            style = AppTheme.typography.bodyBold,
                            color = Color(0xFF08080A),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.navigationBarsPadding().height(32.dp))
    }
}

@Composable
private fun GlassSwitchRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            AppText(text = label, style = AppTheme.typography.bodyBold)
            AppText(text = subtitle, style = AppTheme.typography.label, color = colors.inkMuted)
        }
        AppPressScaleBox(
            onClick = { onToggle(!checked) },
            modifier = Modifier
                .width(52.dp)
                .height(30.dp)
                .appGlassSurface(
                    shape = CircleShape,
                    fillColor = if (checked) colors.primary else colors.surface,
                )
                .padding(horizontal = 3.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (checked) colors.primaryInk else colors.inkMuted),
            )
        }
    }
}

@Composable
private fun GlassSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit,
) {
    val colors = AppTheme.colors
    val fraction = ((value - range.start) / (range.endInclusive - range.start).coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(text = label, style = AppTheme.typography.bodyBold)
            AppText(text = valueLabel, style = AppTheme.typography.mono, color = colors.price)
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            val density = LocalDensity.current
            val containerWidth = maxWidth
            val trackWidthPx = with(density) { containerWidth.toPx() }.coerceAtLeast(1f)
            val thumbOffsetDp = containerWidth * fraction - 10.dp

            fun updateForX(x: Float) {
                val f = (x / trackWidthPx).coerceIn(0f, 1f)
                onValueChange(range.start + f * (range.endInclusive - range.start))
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(range, trackWidthPx) {
                        detectTapGestures { offset -> updateForX(offset.x) }
                    }
                    .pointerInput(range, trackWidthPx) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            updateForX(change.position.x)
                        }
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(colors.cardBorder),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(colors.primary),
                )
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffsetDp.coerceIn(0.dp, (containerWidth - 20.dp).coerceAtLeast(0.dp)))
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(colors.primary)
                        .border(2.dp, colors.background, CircleShape),
                )
            }
        }
    }
}
