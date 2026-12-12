package com.ledgerops.counter.ui.tobuy

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ledgerops.counter.core.database.ToBuyEntity
import com.ledgerops.counter.core.designsystem.DirectionalTabContent
import com.ledgerops.counter.core.designsystem.GlidingSegmentedTabs
import com.ledgerops.counter.core.designsystem.AppBadge
import com.ledgerops.counter.core.designsystem.AppIcon
import com.ledgerops.counter.core.designsystem.AppIcons
import com.ledgerops.counter.core.designsystem.AppPressScaleBox
import com.ledgerops.counter.core.designsystem.AppPrimaryButton
import com.ledgerops.counter.core.designsystem.AppSheetHeader
import com.ledgerops.counter.core.designsystem.AppSheetOverlay
import com.ledgerops.counter.core.designsystem.AppText
import com.ledgerops.counter.core.designsystem.AppTextField
import com.ledgerops.counter.core.designsystem.AppTheme
import com.ledgerops.counter.core.designsystem.AppTonalPill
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
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings

    val pendingCount = remember(state.toBuyNotes) { state.toBuyNotes.count { !it.bought } }
    val doneCount = remember(state.toBuyNotes) { state.toBuyNotes.count { it.bought } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 22.dp,
                end = 22.dp,
                top = topInsetPadding + 8.dp,
                bottom = bottomInsetPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(22.dp),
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appGlassSurface(shape = RoundedCornerShape(22.dp), elevated = true)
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
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appGlassSurface(shape = RoundedCornerShape(24.dp), elevated = true),
                ) {
                    filtered.forEachIndexed { idx, entry ->
                        ToBuyLedgerRow(
                            entry = entry,
                            actionText = if (entry.bought) strings.checkedOff else strings.markBought,
                            onToggle = { onToggleBought(entry) },
                        )
                        if (idx < filtered.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp)
                                    .height(0.6.dp)
                                    .background(colors.surfaceHairline),
                            )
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
                .size(58.dp)
                .appGlassSurface(shape = RoundedCornerShape(14.dp), fillColor = colors.surfaceSubtle),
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
                AppIcon(imageVector = AppIcons.Camera, tint = colors.inkMuted, size = 22.dp)
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppText(
                text = entry.label.ifBlank { entry.tag },
                style = AppTheme.typography.bodyBold.copy(
                    textDecoration = if (entry.bought) TextDecoration.LineThrough else TextDecoration.None,
                ),
                color = if (entry.bought) colors.inkMuted else colors.ink,
                maxLines = 2,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppBadge(
                    text = entry.tag,
                    color = if (urgent) colors.secondarySoft else colors.surfaceSubtle,
                    textColor = if (urgent) colors.secondary else colors.inkMuted,
                )
                AppText(
                    text = timeText,
                    style = AppTheme.typography.label,
                    color = colors.inkSubtle,
                )
            }
        }

        AppTonalPill(
            text = actionText,
            icon = if (entry.bought) AppIcons.Check else null,
            onClick = onToggle,
            containerColor = if (entry.bought) colors.priceSoft else colors.primary,
            contentColor = if (entry.bought) colors.price else colors.primaryInk,
        )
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

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .appGlassSurface(shape = RoundedCornerShape(18.dp), fillColor = colors.surfaceSubtle)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .appGlassSurface(shape = RoundedCornerShape(14.dp), fillColor = colors.surface),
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
                        containerColor = colors.surface,
                        contentColor = colors.ink,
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
                                fillColor = if (active) colors.primary else colors.surfaceSubtle,
                            )
                            .padding(horizontal = 13.dp, vertical = 9.dp),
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
