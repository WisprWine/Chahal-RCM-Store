package com.ledgerops.counter.ui.bills

import androidx.compose.foundation.background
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledgerops.counter.core.database.HeldBasketEntity
import com.ledgerops.counter.core.database.PaymentMethod
import com.ledgerops.counter.core.database.SaleLineSnapshot
import com.ledgerops.counter.core.designsystem.AppBadge
import com.ledgerops.counter.core.designsystem.AppIcons
import com.ledgerops.counter.core.designsystem.AppPrimaryButton
import com.ledgerops.counter.core.designsystem.AppText
import com.ledgerops.counter.core.designsystem.AppTheme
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
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings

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
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        // On Hold Section
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appGlassSurface(shape = RoundedCornerShape(22.dp), elevated = true)
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                ) {
                    AppText(
                        text = strings.noParkedBaskets,
                        style = AppTheme.typography.body,
                        color = colors.inkMuted,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                .appGlassSurface(shape = RoundedCornerShape(22.dp), elevated = true)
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
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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

        // Recent Bills Section
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                AppText(
                    text = strings.recentCounterBills,
                    style = AppTheme.typography.title.copy(fontSize = 20.sp),
                )
                AppText(
                    text = "${state.recentSales.size}",
                    style = AppTheme.typography.mono,
                    color = colors.inkMuted,
                )
            }

            if (state.recentSales.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appGlassSurface(shape = RoundedCornerShape(22.dp), elevated = true)
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                ) {
                    AppText(
                        text = "No completed counter bills yet.",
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
                    state.recentSales.forEachIndexed { idx, sale ->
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
                            PaymentMethod.UPI -> colors.surfaceSubtle
                            PaymentMethod.TAB -> colors.secondarySoft
                        }
                        val payTextColor = when (sale.paymentMethod) {
                            PaymentMethod.CASH -> colors.price
                            PaymentMethod.UPI -> colors.ink
                            PaymentMethod.TAB -> colors.secondary
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 18.dp),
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
                            AppText(
                                text = "₹${sale.totalAmount}",
                                style = AppTheme.typography.priceCard,
                                color = colors.price,
                            )
                        }
                        if (idx < state.recentSales.lastIndex) {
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

        Spacer(Modifier.height(8.dp))
    }
}
