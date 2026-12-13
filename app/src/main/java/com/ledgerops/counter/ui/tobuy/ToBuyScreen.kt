package com.ledgerops.counter.ui.tobuy

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import coil3.compose.AsyncImage
import com.ledgerops.counter.core.database.ToBuyEntity
import com.ledgerops.counter.core.designsystem.AppBadge
import com.ledgerops.counter.core.designsystem.AppIcon
import com.ledgerops.counter.core.designsystem.AppIcons
import com.ledgerops.counter.core.designsystem.AppPressScaleBox
import com.ledgerops.counter.core.designsystem.AppPrimaryButton
import com.ledgerops.counter.core.designsystem.AppSettingsDivider
import com.ledgerops.counter.core.designsystem.AppSettingsGroup
import com.ledgerops.counter.core.designsystem.AppSheetHeader
import com.ledgerops.counter.core.designsystem.AppSheetOverlay
import com.ledgerops.counter.core.designsystem.AppText
import com.ledgerops.counter.core.designsystem.AppTextField
import com.ledgerops.counter.core.designsystem.AppTheme
import com.ledgerops.counter.core.designsystem.AppTonalPill
import com.ledgerops.counter.core.designsystem.DirectionalTabContent
import com.ledgerops.counter.core.designsystem.GlidingSegmentedTabs
import com.ledgerops.counter.core.designsystem.appGlassSurface
import com.ledgerops.counter.ui.ActiveSheet
import com.ledgerops.counter.ui.StoreUiState
import com.ledgerops.counter.ui.ToBuyFilter
import java.io.File
import java.text.DateFormat
import java.util.Date

@Composable
fun ToBuyScreen(
    topInsetPadding: Dp,
    bottomInsetPadding: Dp,
    state: StoreUiState,
    onSelectFilter: (ToBuyFilter) -> Unit,
    onOpenSnap: () -> Unit,
    onToggleBought: (ToBuyEntity) -> Unit,
    onScrollBackwardChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    val scrollState = rememberScrollState()
    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.canScrollBackward }
            .distinctUntilChanged()
            .collect { onScrollBackwardChange(it) }
    }

    val pendingCount = remember(state.toBuyNotes) { state.toBuyNotes.count { !it.bought } }
    val doneCount = remember(state.toBuyNotes) { state.toBuyNotes.count { it.bought } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(
                start = 20.dp,
                end = 20.dp,
                top = topInsetPadding + 14.dp,
                bottom = bottomInsetPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        AppPrimaryButton(
            text = strings.snapToBuy,
            icon = AppIcons.Camera,
            onClick = onOpenSnap,
            modifier = Modifier.fillMaxWidth(),
        )

        GlidingSegmentedTabs(
            items = listOf(
                ToBuyFilter.PENDING to "${strings.needToBuy} ($pendingCount)",
                ToBuyFilter.BOUGHT to "${strings.checkedOff} ($doneCount)",
            ),
            selected = state.toBuyFilter,
            onSelect = onSelectFilter,
        )

        DirectionalTabContent(targetState = state.toBuyFilter) { filter ->
            val filtered = remember(state.toBuyNotes, filter) {
                state.toBuyNotes.filter { if (filter == ToBuyFilter.PENDING) !it.bought else it.bought }
            }

            if (filtered.isEmpty()) {
                AppSettingsGroup {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppText(
                            text = if (filter == ToBuyFilter.PENDING) {
                                "All restock items are checked off."
                            } else {
                                "No checked-off items yet."
                            },
                            style = AppTheme.typography.body,
                            color = colors.inkMuted,
                        )
                    }
                }
            } else {
                AppSettingsGroup {
                    filtered.forEachIndexed { idx, entry ->
                        ToBuyLedgerRow(
                            entry = entry,
                            actionText = if (entry.bought) strings.checkedOff else strings.markBought,
                            onToggle = { onToggleBought(entry) },
                        )
                        if (idx < filtered.lastIndex) {
                            AppSettingsDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToBuyLedgerRow(
    entry: ToBuyEntity,
    actionText: String,
    onToggle: () -> Unit,
) {
    val colors = AppTheme.colors
    val scope = rememberCoroutineScope()
    val sparkBurst = remember { Animatable(1f) }
    val strikeProgress by animateFloatAsState(
        targetValue = if (entry.bought) 1f else 0f,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "toBuyStrike",
    )
    val timeText = remember(entry.createdAt) {
        DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(entry.createdAt))
    }
    val urgent = entry.tag.equals("Urgent", ignoreCase = true) || entry.tag.contains("ਜ਼ਰੂਰੀ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .appGlassSurface(shape = RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (entry.photoPath.isNotBlank()) {
                AsyncImage(
                    model = File(entry.photoPath),
                    contentDescription = entry.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                AppIcon(imageVector = AppIcons.Camera, tint = colors.inkMuted, size = 20.dp)
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppText(
                text = entry.label.ifBlank { entry.tag },
                style = AppTheme.typography.bodyBold,
                color = if (entry.bought) colors.inkMuted else colors.ink,
                maxLines = 2,
                modifier = Modifier.drawWithContent {
                    drawContent()
                    if (strikeProgress > 0.01f) {
                        val y = size.height * 0.52f
                        drawLine(
                            color = colors.price.copy(alpha = 0.85f),
                            start = Offset(0f, y),
                            end = Offset(size.width * strikeProgress, y),
                            strokeWidth = 1.8.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                },
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppBadge(
                    text = entry.tag,
                    color = if (urgent) colors.secondarySoft else colors.surface,
                    textColor = if (urgent) colors.secondary else colors.inkMuted,
                    glassBorder = !urgent,
                )
                AppText(
                    text = timeText,
                    style = AppTheme.typography.label,
                    color = colors.inkSubtle,
                )
            }
        }

        Box(contentAlignment = Alignment.Center) {
            val sp = sparkBurst.value
            val sparkColor = if (colors.isDark) Color.White else Color(0xFF141413)
            if (sp < 0.99f) {
                Canvas(modifier = Modifier.size(86.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val eased = 1f - (1f - sp) * (1f - sp) * (1f - sp)
                    val fade = 1f - sp
                    repeat(36) { i ->
                        val a = (i.toFloat() / 36f) * (2f * PI.toFloat()) + (i % 5) * 0.08f
                        val distScale = 0.72f + (i % 4) * 0.14f
                        val r = lerp(10.dp.toPx(), 40.dp.toPx() * distScale, eased)
                        val theta = a + eased * 0.22f * if (i % 2 == 0) 1f else -1f
                        drawCircle(
                            color = sparkColor.copy(alpha = fade * (0.55f + (i % 3) * 0.18f)),
                            radius = (0.75f + (i % 4) * 0.32f).dp.toPx() * (1f - sp * 0.45f),
                            center = Offset(cx + cos(theta) * r, cy + sin(theta) * r - sp * 6.dp.toPx()),
                        )
                    }
                }
            }
            AppTonalPill(
                text = actionText,
                icon = if (entry.bought) AppIcons.Check else null,
                onClick = {
                    if (!entry.bought) {
                        scope.launch {
                            sparkBurst.snapTo(0f)
                            sparkBurst.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
                        }
                    }
                    onToggle()
                },
                containerColor = if (entry.bought) colors.priceSoft else colors.primary,
                contentColor = if (entry.bought) colors.price else colors.primaryInk,
            )
        }
    }
}

@Composable
fun SnapToBuySheet(
    sheet: ActiveSheet.SnapToBuy?,
    onUpdate: ((ActiveSheet.SnapToBuy) -> ActiveSheet.SnapToBuy) -> Unit,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onSave: (photoPath: String, label: String, tag: String) -> Unit,
    onDismiss: () -> Unit,
) {
    AppSheetOverlay(visible = sheet != null, onDismiss = onDismiss) {
        if (sheet == null) return@AppSheetOverlay
        val colors = AppTheme.colors
        val strings = AppTheme.strings

        AppSheetHeader(title = strings.addToBuyTitle, closeLabel = strings.close, onClose = onDismiss)

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .appGlassSurface(shape = RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (sheet.photoPath.isNotBlank()) {
                        AsyncImage(
                            model = File(sheet.photoPath),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        AppIcon(imageVector = AppIcons.Camera, tint = colors.inkMuted, size = 26.dp)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppPrimaryButton(
                        text = strings.takePhoto,
                        icon = AppIcons.Camera,
                        onClick = onTakePhoto,
                        height = 42.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AppTonalPill(
                        text = strings.pickGallery,
                        onClick = onPickGallery,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(strings.tagLowStock, strings.tagCustomerAsked, strings.tagUrgent).forEach { tag ->
                    val active = sheet.tag == tag
                    AppPressScaleBox(
                        onClick = { onUpdate { it.copy(tag = tag) } },
                        modifier = Modifier
                            .appGlassSurface(
                                shape = CircleShape,
                                fillColor = if (active) colors.primary else colors.surface,
                            )
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        AppText(
                            text = tag,
                            style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                            color = if (active) colors.primaryInk else colors.ink,
                        )
                    }
                }
            }

            AppTextField(
                value = sheet.label,
                onValueChange = { txt -> onUpdate { it.copy(label = txt) } },
                placeholder = strings.labelPlaceholder,
            )

            Spacer(Modifier.height(2.dp))
            AppPrimaryButton(
                text = strings.saveToBuy,
                onClick = { onSave(sheet.photoPath, sheet.label, sheet.tag) },
                enabled = sheet.label.isNotBlank() || sheet.photoPath.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
