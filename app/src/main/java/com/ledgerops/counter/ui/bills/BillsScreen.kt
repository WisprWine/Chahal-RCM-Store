package com.ledgerops.counter.ui.bills

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledgerops.counter.core.database.HeldBasketEntity
import com.ledgerops.counter.core.database.PaymentMethod
import com.ledgerops.counter.core.database.SaleEntity
import com.ledgerops.counter.core.database.SaleLineSnapshot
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
import com.ledgerops.counter.core.designsystem.AppTheme
import com.ledgerops.counter.ui.ActiveSheet
import com.ledgerops.counter.ui.StoreUiState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.serialization.json.Json
import java.text.DateFormat
import java.util.Date

private val BillJson = Json { ignoreUnknownKeys = true }

@Composable
fun BillsScreen(
    topInsetPadding: Dp,
    bottomInsetPadding: Dp,
    state: StoreUiState,
    onOpenHeldDetail: (HeldBasketEntity) -> Unit,
    onOpenSaleDetail: (SaleEntity) -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        // On Hold (compact calm summary rows -> tap for detail + Resume)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                AppText(text = strings.parkedBaskets, style = AppTheme.typography.title.copy(fontSize = 19.sp))
                AppText(text = "${state.heldBaskets.size}", style = AppTheme.typography.mono, color = colors.inkMuted)
            }

            if (state.heldBaskets.isEmpty()) {
                AppSettingsGroup {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                    ) {
                        AppText(text = strings.noParkedBaskets, style = AppTheme.typography.body, color = colors.inkMuted)
                    }
                }
            } else {
                AppSettingsGroup {
                    state.heldBaskets.forEachIndexed { idx, held ->
                        val timeText = remember(held.createdAt) {
                            DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(held.createdAt))
                        }
                        AppPressScaleBox(
                            onClick = { onOpenHeldDetail(held) },
                            scaleOnPress = 0.985f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    AppText(
                                        text = "${held.itemCount} ${if (held.itemCount == 1) strings.itemSingular else strings.itemPlural}",
                                        style = AppTheme.typography.bodyBold,
                                    )
                                    AppText(text = "Parked · $timeText", style = AppTheme.typography.label, color = colors.inkMuted)
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AppText(
                                        text = "₹${held.totalAmount}",
                                        style = AppTheme.typography.priceCard,
                                        color = colors.price,
                                    )
                                    AppIcon(imageVector = AppIcons.ChevronRight, tint = colors.inkSubtle, size = 15.dp)
                                }
                            }
                        }
                        if (idx < state.heldBaskets.lastIndex) {
                            AppSettingsDivider()
                        }
                    }
                }
            }
        }

        // Recent Bills (compact clean ledger rows -> tap to open full Receipt popover)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                AppText(text = strings.recentCounterBills, style = AppTheme.typography.title.copy(fontSize = 19.sp))
                AppText(text = "${state.recentSales.size}", style = AppTheme.typography.mono, color = colors.inkMuted)
            }

            if (state.recentSales.isEmpty()) {
                AppSettingsGroup {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                    ) {
                        AppText(text = "No completed counter bills yet.", style = AppTheme.typography.body, color = colors.inkMuted)
                    }
                }
            } else {
                AppSettingsGroup {
                    state.recentSales.forEachIndexed { idx, sale ->
                        val timeText = remember(sale.createdAt) {
                            DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(sale.createdAt))
                        }
                        val payLabel = when (sale.paymentMethod) {
                            PaymentMethod.CASH -> strings.payCash
                            PaymentMethod.UPI -> strings.payUpi
                            PaymentMethod.TAB -> strings.payTab
                        }
                        AppPressScaleBox(
                            onClick = { onOpenSaleDetail(sale) },
                            scaleOnPress = 0.985f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    AppText(
                                        text = sale.summaryText,
                                        style = AppTheme.typography.bodyBold,
                                        maxLines = 1,
                                    )
                                    AppText(
                                        text = "$payLabel · $timeText",
                                        style = AppTheme.typography.label,
                                        color = colors.inkMuted,
                                        maxLines = 1,
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AppText(
                                        text = "₹${sale.totalAmount}",
                                        style = AppTheme.typography.priceCard,
                                        color = colors.price,
                                    )
                                    AppIcon(imageVector = AppIcons.ChevronRight, tint = colors.inkSubtle, size = 15.dp)
                                }
                            }
                        }
                        if (idx < state.recentSales.lastIndex) {
                            AppSettingsDivider()
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun HeldBasketDetailSheet(
    sheet: ActiveSheet.HeldBasketDetail?,
    onResumeHeld: (HeldBasketEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    AppSheetOverlay(visible = sheet != null, onDismiss = onDismiss) {
        val held = sheet?.held ?: return@AppSheetOverlay
        val colors = AppTheme.colors
        val strings = AppTheme.strings
        val lines = remember(held.linesJson) {
            runCatching { BillJson.decodeFromString<List<SaleLineSnapshot>>(held.linesJson) }
                .getOrDefault(emptyList())
        }
        val timeText = remember(held.createdAt) {
            DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(held.createdAt))
        }

        AppSheetHeader(
            title = "${held.itemCount} ${if (held.itemCount == 1) strings.itemSingular else strings.itemPlural}",
            subtitle = "Parked at $timeText",
            closeLabel = strings.close,
            onClose = onDismiss,
        )

        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            if (lines.isNotEmpty()) {
                AppSettingsGroup {
                    lines.forEachIndexed { idx, line ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppText(
                                text = "${line.label} × ${line.qty}",
                                style = AppTheme.typography.bodyBold,
                                modifier = Modifier.weight(1f).padding(end = 12.dp),
                                maxLines = 1,
                            )
                            AppText(
                                text = "₹${line.unitPrice * line.qty}",
                                style = AppTheme.typography.priceTabular,
                                color = colors.price,
                            )
                        }
                        if (idx < lines.lastIndex) {
                            AppSettingsDivider()
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppText(text = strings.total, style = AppTheme.typography.body, color = colors.inkMuted)
                AppText(
                    text = "₹${held.totalAmount}",
                    style = AppTheme.typography.kpiHero.copy(fontSize = 30.sp),
                    color = colors.price,
                )
            }

            AppPrimaryButton(
                text = strings.loadIntoCounter,
                icon = AppIcons.ArrowRight,
                onClick = { onResumeHeld(held) },
                height = 54.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun SaleDetailSheet(
    sheet: ActiveSheet.SaleDetail?,
    onDismiss: () -> Unit,
) {
    AppSheetOverlay(visible = sheet != null, onDismiss = onDismiss) {
        val sale = sheet?.sale ?: return@AppSheetOverlay
        val colors = AppTheme.colors
        val strings = AppTheme.strings
        val lines = remember(sale.linesJson) {
            runCatching { BillJson.decodeFromString<List<SaleLineSnapshot>>(sale.linesJson) }
                .getOrDefault(emptyList())
        }
        val timeText = remember(sale.createdAt) {
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(sale.createdAt))
        }
        val payLabel = when (sale.paymentMethod) {
            PaymentMethod.CASH -> strings.payCash
            PaymentMethod.UPI -> strings.payUpi
            PaymentMethod.TAB -> strings.payTab
        }

        AppSheetHeader(
            title = "Receipt · ₹${sale.totalAmount}",
            subtitle = "$timeText · ${sale.deviceLabel}",
            closeLabel = strings.close,
            onClose = onDismiss,
        )

        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppBadge(
                    text = payLabel.uppercase(),
                    color = if (colors.isDark) Color.Black else colors.surfaceSubtle,
                    textColor = colors.price,
                    glassBorder = true,
                )
            }

            if (lines.isNotEmpty()) {
                AppSettingsGroup {
                    lines.forEachIndexed { idx, line ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                AppText(text = line.label, style = AppTheme.typography.bodyBold, maxLines = 1)
                                AppText(
                                    text = "₹${line.unitPrice} × ${line.qty}",
                                    style = AppTheme.typography.label,
                                    color = colors.inkMuted,
                                )
                            }
                            AppText(
                                text = "₹${line.unitPrice * line.qty}",
                                style = AppTheme.typography.priceTabular,
                                color = colors.ink,
                            )
                        }
                        if (idx < lines.lastIndex) {
                            AppSettingsDivider()
                        }
                    }
                }
            }

            if (sale.paymentMethod == PaymentMethod.CASH && sale.cashReceived > 0) {
                AppSettingsGroup {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        AppText(text = "Cash received", style = AppTheme.typography.body, color = colors.inkMuted)
                        AppText(text = "₹${sale.cashReceived}", style = AppTheme.typography.priceTabular)
                    }
                    if (sale.changeReturned > 0) {
                        AppSettingsDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            AppText(text = strings.changeToReturn, style = AppTheme.typography.body, color = colors.price)
                            AppText(text = "₹${sale.changeReturned}", style = AppTheme.typography.priceTabular, color = colors.price)
                        }
                    }
                }
            }
        }
    }
}
