package com.ledgerops.counter.ui.tobuy

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.ledgerops.counter.core.designsystem.LocalAppFeedback
import com.ledgerops.counter.core.designsystem.appGlassSurface
import com.ledgerops.counter.ui.ActiveSheet
import com.ledgerops.counter.ui.StoreUiState
import com.ledgerops.counter.ui.ToBuyFilter
import kotlinx.coroutines.flow.distinctUntilChanged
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
    onOpenDetail: (ToBuyEntity) -> Unit,
    onToggleBought: (ToBuyEntity) -> Unit,
    onScrollBackwardChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    val listState = rememberLazyListState()
    LaunchedEffect(listState) {
        snapshotFlow { listState.canScrollBackward }
            .distinctUntilChanged()
            .collect { onScrollBackwardChange(it) }
    }

    val pendingCount = remember(state.toBuyNotes) { state.toBuyNotes.count { !it.bought } }
    val doneCount = remember(state.toBuyNotes) { state.toBuyNotes.count { it.bought } }
    val filtered = remember(state.toBuyNotes, state.toBuyFilter) {
        state.toBuyNotes.filter { if (state.toBuyFilter == ToBuyFilter.PENDING) !it.bought else it.bought }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = topInsetPadding + 14.dp,
            bottom = bottomInsetPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "snap_cta", contentType = "cta") {
            AppPrimaryButton(
                text = strings.snapToBuy,
                icon = AppIcons.Camera,
                onClick = onOpenSnap,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item(key = "filter_tabs", contentType = "tabs") {
            GlidingSegmentedTabs(
                items = listOf(
                    ToBuyFilter.PENDING to "${strings.needToBuy} ($pendingCount)",
                    ToBuyFilter.BOUGHT to "${strings.checkedOff} ($doneCount)",
                ),
                selected = state.toBuyFilter,
                onSelect = onSelectFilter,
            )
        }

        if (filtered.isEmpty()) {
            item(key = "tobuy_empty", contentType = "empty") {
                AppSettingsGroup {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppText(
                            text = if (state.toBuyFilter == ToBuyFilter.PENDING) {
                                "All restock items are checked off."
                            } else {
                                "No checked-off items yet."
                            },
                            style = AppTheme.typography.body,
                            color = colors.inkMuted,
                        )
                    }
                }
            }
        } else {
            itemsIndexed(filtered, key = { _, e -> e.id }, contentType = { _, _ -> "tobuy_row" }) { _, entry ->
                val urgent = entry.tag.equals("Urgent", ignoreCase = true) || entry.tag.contains("ਜ਼ਰੂਰੀ")
                val photoFile = remember(entry.photoPath) {
                    entry.photoPath.takeIf { it.isNotBlank() }?.let { File(it) }
                }
                AppSettingsGroup {
                    AppPressScaleBox(
                        onClick = { onOpenDetail(entry) },
                        scaleOnPress = 0.985f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .appGlassSurface(shape = RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (photoFile != null) {
                                    AsyncImage(
                                        model = photoFile,
                                        contentDescription = entry.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    AppIcon(imageVector = AppIcons.Camera, tint = colors.inkMuted, size = 18.dp)
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                AppText(
                                    text = entry.label.ifBlank { entry.tag },
                                    style = AppTheme.typography.bodyBold,
                                    color = if (entry.bought) colors.inkMuted else colors.ink,
                                    maxLines = 1,
                                )
                                AppText(
                                    text = entry.tag,
                                    style = AppTheme.typography.label,
                                    color = if (urgent) colors.secondary else colors.inkMuted,
                                    maxLines = 1,
                                )
                            }

                            AppPressScaleBox(
                                onClick = { onToggleBought(entry) },
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (entry.bought) colors.price else Color.Transparent)
                                    .border(
                                        width = if (entry.bought) 0.dp else 1.2.dp,
                                        color = if (entry.bought) Color.Transparent else colors.cardBorder,
                                        shape = CircleShape,
                                    ),
                            ) {
                                if (entry.bought) {
                                    AppIcon(imageVector = AppIcons.Check, tint = Color.White, size = 14.dp)
                                }
                            }

                            AppIcon(imageVector = AppIcons.ChevronRight, tint = colors.inkSubtle, size = 15.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ToBuyDetailSheet(
    sheet: ActiveSheet.ToBuyDetail?,
    onToggleBought: (ToBuyEntity) -> Unit,
    onDeleteNote: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AppSheetOverlay(visible = sheet != null, onDismiss = onDismiss) {
        val entry = sheet?.entry ?: return@AppSheetOverlay
        val colors = AppTheme.colors
        val strings = AppTheme.strings
        val feedback = LocalAppFeedback.current
        var confirmDelete by remember(entry.id) { mutableStateOf(false) }
        val timeText = remember(entry.createdAt) {
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(entry.createdAt))
        }
        val urgent = entry.tag.equals("Urgent", ignoreCase = true) || entry.tag.contains("ਜ਼ਰੂਰੀ")

        AppSheetHeader(
            title = entry.label.ifBlank { entry.tag },
            subtitle = "$timeText, ${entry.createdBy}",
            closeLabel = strings.close,
            onClose = onDismiss,
        )

        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            if (entry.photoPath.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .appGlassSurface(shape = RoundedCornerShape(20.dp), elevated = true),
                ) {
                    AsyncImage(
                        model = File(entry.photoPath),
                        contentDescription = entry.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppBadge(
                    text = entry.tag,
                    color = if (colors.isDark) Color.Black else colors.surfaceSubtle,
                    textColor = if (urgent) colors.secondary else colors.ink,
                    glassBorder = true,
                )
                AppBadge(
                    text = if (entry.bought) strings.checkedOff else strings.needToBuy,
                    color = if (colors.isDark) Color.Black else colors.surfaceSubtle,
                    textColor = if (entry.bought) colors.price else colors.inkMuted,
                    glassBorder = true,
                )
            }

            AppPrimaryButton(
                text = if (entry.bought) strings.moveBackPending else strings.markBought,
                icon = AppIcons.Check,
                onClick = { onToggleBought(entry) },
                height = 54.dp,
                modifier = Modifier.fillMaxWidth(),
            )

            if (!confirmDelete) {
                AppPressScaleBox(
                    onClick = {
                        feedback?.tap()
                        confirmDelete = true
                    },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(vertical = 4.dp),
                ) {
                    AppText(
                        text = strings.deleteNoteLabel,
                        style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.danger,
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppTonalPill(
                        text = strings.cancel,
                        onClick = {
                            feedback?.tap()
                            confirmDelete = false
                        },
                        modifier = Modifier.weight(1f),
                    )
                    AppTonalPill(
                        text = strings.deleteNoteLabel,
                        onClick = { onDeleteNote(entry.id) },
                        containerColor = colors.danger,
                        contentColor = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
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
        val feedback = LocalAppFeedback.current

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
                        onClick = {
                            feedback?.tap()
                            onUpdate { it.copy(tag = tag) }
                        },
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
