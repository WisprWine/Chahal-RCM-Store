package com.ledgerops.counter.ui.bills

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledgerops.counter.core.database.HeldBasketEntity
import com.ledgerops.counter.core.database.PaymentMethod
import com.ledgerops.counter.core.database.SaleLineSnapshot
import com.ledgerops.counter.core.designsystem.AppBadge
import com.ledgerops.counter.core.designsystem.AppIcon
import com.ledgerops.counter.core.designsystem.AppIcons
import com.ledgerops.counter.core.designsystem.AppPressScaleBox
import com.ledgerops.counter.core.designsystem.AppPrimaryButton
import com.ledgerops.counter.core.designsystem.AppSettingsDivider
import com.ledgerops.counter.core.designsystem.AppSettingsGroup
import com.ledgerops.counter.core.designsystem.AppText
import com.ledgerops.counter.core.designsystem.AppTheme
import com.ledgerops.counter.core.designsystem.RollingCounterText
import com.ledgerops.counter.core.designsystem.appGlassSurface
import com.ledgerops.counter.ui.StoreUiState
import kotlinx.serialization.json.Json
import java.text.DateFormat
import java.util.Date

private val BillJson = Json { ignoreUnknownKeys = true }

@Composable
fun BillsScreen(
    topInsetPadding: Dp,
    bottomInsetPadding: Dp,
    state: StoreUiState,
    onResumeHeld: (HeldBasketEntity) -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        // On Hold Group
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                AppText(
                    text = strings.parkedBaskets,
                    style = AppTheme.typography.title.copy(fontSize = 20.sp),
                )
                AppText(
                    text = "${state.heldBaskets.size}",
                    style = AppTheme.typography.mono,
                    color = colors.inkMuted,
                )
            }

            if (state.heldBaskets.isEmpty()) {
                AppSettingsGroup {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 26.dp),
                    ) {
                        AppText(
                            text = strings.noParkedBaskets,
                            style = AppTheme.typography.body,
                            color = colors.inkMuted,
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    state.heldBaskets.forEach { held ->
                        val parsedLines = remember(held.linesJson) {
                            runCatching {
                                BillJson.decodeFromString<List<SaleLineSnapshot>>(held.linesJson)
                            }.getOrDefault(emptyList())
                        }
                        val timeText = remember(held.createdAt) {
                            DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(held.createdAt))
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .appGlassSurface(shape = RoundedCornerShape(20.dp))
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AppBadge(
                                        text = "${held.itemCount} ${if (held.itemCount == 1) strings.itemSingular else strings.itemPlural}",
                                        color = colors.secondarySoft,
                                        textColor = colors.secondary,
                                    )
                                    AppText(text = timeText, style = AppTheme.typography.label, color = colors.inkMuted)
                                }
                                AppText(
                                    text = "₹${held.totalAmount}",
                                    style = AppTheme.typography.priceLarge.copy(fontSize = 22.sp),
                                    color = colors.price,
                                )
                            }

                            if (parsedLines.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    parsedLines.take(4).forEach { line ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            AppText(
                                                text = "${line.qty} × ${line.label}",
                                                style = AppTheme.typography.label,
                                                color = colors.inkMuted,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                            )
                                            AppText(
                                                text = "₹${line.unitPrice * line.qty}",
                                                style = AppTheme.typography.label,
                                                color = colors.ink,
                                            )
                                        }
                                    }
                                    if (parsedLines.size > 4) {
                                        AppText(
                                            text = "+${parsedLines.size - 4} more items",
                                            style = AppTheme.typography.label,
                                            color = colors.inkSubtle,
                                        )
                                    }
                                }
                            }

                            AppPrimaryButton(
                                text = strings.loadIntoCounter,
                                icon = AppIcons.ArrowRight,
                                onClick = { onResumeHeld(held) },
                                height = 46.dp,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        // Recent Bills Group
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                AppText(
                    text = strings.recentCounterBills,
                    style = AppTheme.typography.title.copy(fontSize = 20.sp),
                )
                RollingCounterText(
                    count = state.recentSales.size,
                    style = AppTheme.typography.mono,
                    color = colors.inkMuted,
                )
            }

            if (state.recentSales.isEmpty()) {
                AppSettingsGroup {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 26.dp),
                    ) {
                        AppText(
                            text = "No completed counter bills yet.",
                            style = AppTheme.typography.body,
                            color = colors.inkMuted,
                        )
                    }
                }
            } else {
                var expandedSaleId by remember { mutableStateOf<String?>(null) }
                AppSettingsGroup {
                    state.recentSales.forEachIndexed { idx, sale ->
                        val expanded = expandedSaleId == sale.id
                        val chevronDeg by animateFloatAsState(
                            targetValue = if (expanded) 180f else 0f,
                            animationSpec = spring(0.82f, 400f),
                            label = "billChevron",
                        )
                        val saleLines = remember(sale.linesJson) {
                            runCatching { BillJson.decodeFromString<List<SaleLineSnapshot>>(sale.linesJson) }
                                .getOrDefault(emptyList())
                        }
                        val timeText = remember(sale.createdAt) {
                            DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(sale.createdAt))
                        }
                        val payLabel = when (sale.paymentMethod) {
                            PaymentMethod.CASH -> strings.payCash
                            PaymentMethod.UPI -> strings.payUpi
                            PaymentMethod.TAB -> strings.payTab
                        }
                        val payColor = when (sale.paymentMethod) {
                            PaymentMethod.CASH -> colors.priceSoft
                            PaymentMethod.UPI -> colors.surface
                            PaymentMethod.TAB -> colors.secondarySoft
                        }
                        val payTextColor = when (sale.paymentMethod) {
                            PaymentMethod.CASH -> colors.price
                            PaymentMethod.UPI -> colors.ink
                            PaymentMethod.TAB -> colors.secondary
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            AppPressScaleBox(
                                onClick = { expandedSaleId = if (expanded) null else sale.id },
                                scaleOnPress = 0.985f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 18.dp),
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
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        AppText(
                                            text = sale.summaryText,
                                            style = AppTheme.typography.bodyBold,
                                            maxLines = 2,
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            AppBadge(text = payLabel, color = payColor, textColor = payTextColor)
                                            AppText(
                                                text = "$timeText · ${sale.deviceLabel}",
                                                style = AppTheme.typography.label,
                                                color = colors.inkMuted,
                                            )
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        AppText(
                                            text = "₹${sale.totalAmount}",
                                            style = AppTheme.typography.priceCard,
                                            color = colors.price,
                                        )
                                        AppIcon(
                                            imageVector = AppIcons.ChevronDown,
                                            tint = colors.inkMuted,
                                            size = 15.dp,
                                            modifier = Modifier.graphicsLayer { rotationZ = chevronDeg },
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = expanded && saleLines.isNotEmpty(),
                                enter = expandVertically(spring(0.84f, 360f)) + fadeIn(tween(180)),
                                exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 18.dp, end = 18.dp, bottom = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    AppSettingsDivider(horizontalInset = 0.dp)
                                    Spacer(Modifier.height(2.dp))
                                    saleLines.forEach { line ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            AppText(
                                                text = "${line.label}  ×${line.qty}",
                                                style = AppTheme.typography.label,
                                                color = colors.inkMuted,
                                                maxLines = 1,
                                                modifier = Modifier.weight(1f).padding(end = 10.dp),
                                            )
                                            AppText(
                                                text = "₹${line.unitPrice * line.qty}",
                                                style = AppTheme.typography.priceTabular,
                                                color = colors.ink,
                                            )
                                        }
                                    }
                                    if (sale.paymentMethod == PaymentMethod.CASH && sale.changeReturned > 0) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            AppText(text = "Change returned", style = AppTheme.typography.label, color = colors.price)
                                            AppText(text = "₹${sale.changeReturned}", style = AppTheme.typography.label, color = colors.price)
                                        }
                                    }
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
