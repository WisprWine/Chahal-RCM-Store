package com.chahal.rcmstore.ui.tobuy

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.chahal.rcmstore.core.database.ToBuyEntity
import com.chahal.rcmstore.core.designsystem.SuryaIcon
import com.chahal.rcmstore.core.designsystem.SuryaIcons
import com.chahal.rcmstore.core.designsystem.SuryaPressScaleBox
import com.chahal.rcmstore.core.designsystem.SuryaPrimaryButton
import com.chahal.rcmstore.core.designsystem.SuryaSheetHeader
import com.chahal.rcmstore.core.designsystem.SuryaSheetOverlay
import com.chahal.rcmstore.core.designsystem.SuryaText
import com.chahal.rcmstore.core.designsystem.SuryaTextField
import com.chahal.rcmstore.core.designsystem.SuryaTheme
import com.chahal.rcmstore.core.designsystem.SuryaTonalPill
import com.chahal.rcmstore.core.designsystem.bottomEdgeFade
import com.chahal.rcmstore.ui.ActiveSheet
import com.chahal.rcmstore.ui.StoreUiState
import com.chahal.rcmstore.ui.ToBuyFilter
import java.io.File

@Composable
fun ToBuyScreen(
    state: StoreUiState,
    listState: LazyListState,
    onSelectFilter: (ToBuyFilter) -> Unit,
    onOpenSnap: () -> Unit,
    onToggleBought: (ToBuyEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SuryaTheme.colors
    val strings = SuryaTheme.strings
    val pendingCount = state.toBuyNotes.count { !it.bought }
    val boughtCount = state.toBuyNotes.count { it.bought }
    val visible = state.toBuyNotes.filter {
        if (state.toBuyFilter == ToBuyFilter.BOUGHT) it.bought else !it.bought
    }

    val scrollProgress = if (listState.firstVisibleItemIndex > 0) 1f else {
        (listState.firstVisibleItemScrollOffset / 90f).coerceIn(0f, 1f)
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .bottomEdgeFade(80.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.alpha(1f - scrollProgress * 0.85f)) {
                    SuryaText(text = strings.toBuyTitle, style = SuryaTheme.typography.largeTitle)
                    Spacer(Modifier.height(4.dp))
                    SuryaText(text = strings.toBuySub, style = SuryaTheme.typography.body, color = colors.inkMuted)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceSubtle)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        ToBuyFilter.PENDING to "${strings.needToBuy} ($pendingCount)",
                        ToBuyFilter.BOUGHT to "${strings.checkedOff} ($boughtCount)",
                    ).forEach { (filter, label) ->
                        val active = state.toBuyFilter == filter
                        SuryaPressScaleBox(
                            onClick = { onSelectFilter(filter) },
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.surface else Color.Transparent),
                        ) {
                            SuryaText(
                                text = label,
                                style = SuryaTheme.typography.label,
                                color = if (active) colors.primary else colors.inkMuted,
                                modifier = Modifier.align(Alignment.Center),
                                maxLines = 1,
                            )
                        }
                    }
                }

                SuryaPrimaryButton(
                    text = strings.snapToBuy,
                    icon = SuryaIcons.Camera,
                    onClick = onOpenSnap,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        items(visible, key = { it.id }) { item ->
            val shape = RoundedCornerShape(20.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (item.bought) 0.65f else 1f)
                    .shadow(if (colors.isDark) 0.dp else 4.dp, shape, ambientColor = Color.Black.copy(alpha = 0.08f))
                    .clip(shape)
                    .background(colors.surface)
                    .border(1.dp, colors.cardBorder, shape)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceSubtle),
                    contentAlignment = Alignment.Center,
                ) {
                    if (item.photoPath.isNotBlank()) {
                        AsyncImage(
                            model = File(item.photoPath),
                            contentDescription = item.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        SuryaIcon(imageVector = SuryaIcons.Camera, tint = colors.inkMuted, size = 26.dp)
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    SuryaText(text = item.label, style = SuryaTheme.typography.bodyBold, maxLines = 2)
                    SuryaText(
                        text = "${item.tag} · ${item.createdBy}",
                        style = SuryaTheme.typography.label,
                        color = colors.inkMuted,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SuryaText(
                            text = if (item.bought) strings.checkedOff else strings.needToBuy,
                            style = SuryaTheme.typography.label,
                            color = colors.inkMuted,
                        )
                        SuryaTonalPill(
                            text = if (item.bought) strings.checkedOff else strings.markBought,
                            onClick = { onToggleBought(item) },
                            containerColor = if (item.bought) colors.surfaceSubtle else colors.primary,
                            contentColor = if (item.bought) colors.ink else colors.primaryInk,
                        )
                    }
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
    SuryaSheetOverlay(visible = sheet != null, onDismiss = onDismiss) {
        if (sheet == null) return@SuryaSheetOverlay
        val colors = SuryaTheme.colors
        val strings = SuryaTheme.strings

        SuryaSheetHeader(title = strings.addToBuyTitle, closeLabel = strings.close, onClose = onDismiss)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surfaceSubtle)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface),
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
                    SuryaIcon(imageVector = SuryaIcons.Camera, tint = colors.inkMuted, size = 26.dp)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SuryaPrimaryButton(
                    text = strings.takePhoto,
                    icon = SuryaIcons.Camera,
                    onClick = onTakePhoto,
                    height = 44.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
                SuryaTonalPill(
                    text = strings.pickGallery,
                    onClick = onPickGallery,
                    containerColor = colors.surface,
                    contentColor = colors.ink,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(strings.tagLowStock, strings.tagCustomerAsked, strings.tagUrgent).forEach { tag ->
                val active = sheet.tag == tag
                SuryaPressScaleBox(
                    onClick = { onUpdate { it.copy(tag = tag) } },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (active) colors.primary else colors.surfaceSubtle)
                        .padding(horizontal = 13.dp, vertical = 9.dp),
                ) {
                    SuryaText(
                        text = tag,
                        style = SuryaTheme.typography.label,
                        color = if (active) colors.primaryInk else colors.ink,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        SuryaTextField(
            value = sheet.label,
            onValueChange = { txt -> onUpdate { it.copy(label = txt) } },
            placeholder = strings.labelPlaceholder,
        )

        Spacer(Modifier.height(14.dp))
        SuryaPrimaryButton(
            text = strings.saveToBuy,
            onClick = { onSave(sheet.photoPath, sheet.label, sheet.tag) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
