package com.chahal.rcmstore.ui.bills

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.chahal.rcmstore.core.database.HeldBasketEntity
import com.chahal.rcmstore.core.database.PaymentMethod
import com.chahal.rcmstore.core.designsystem.SuryaPrimaryButton
import com.chahal.rcmstore.core.designsystem.SuryaText
import com.chahal.rcmstore.core.designsystem.SuryaTheme
import com.chahal.rcmstore.core.designsystem.bottomEdgeFade
import com.chahal.rcmstore.ui.StoreUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BillsScreen(
    state: StoreUiState,
    listState: LazyListState,
    onResumeHeld: (HeldBasketEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SuryaTheme.colors
    val strings = SuryaTheme.strings
    val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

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
            Column(modifier = Modifier.alpha(1f - scrollProgress * 0.85f)) {
                SuryaText(text = strings.billsTitle, style = SuryaTheme.typography.largeTitle)
                Spacer(Modifier.height(4.dp))
                SuryaText(text = strings.billsSub, style = SuryaTheme.typography.body, color = colors.inkMuted)
            }
        }

        item(key = "parked_title") {
            SuryaText(
                text = strings.parkedBaskets,
                style = SuryaTheme.typography.heading,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        if (state.heldBaskets.isEmpty()) {
            item(key = "no_parked") {
                val shape = RoundedCornerShape(20.dp)
                BoxRowCard(shape = shape) {
                    SuryaText(
                        text = strings.noParkedBaskets,
                        style = SuryaTheme.typography.body,
                        color = colors.inkMuted,
                    )
                }
            }
        } else {
            items(state.heldBaskets, key = { it.id }) { held ->
                val shape = RoundedCornerShape(20.dp)
                BoxRowCard(shape = shape) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val word = if (held.itemCount == 1) strings.itemSingular else strings.itemPlural
                        SuryaText(
                            text = "${timeFmt.format(Date(held.createdAt))} · ${held.itemCount} $word",
                            style = SuryaTheme.typography.bodyBold,
                        )
                        SuryaText(
                            text = "₹${held.totalAmount}",
                            style = SuryaTheme.typography.priceCard,
                            color = colors.price,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    SuryaPrimaryButton(
                        text = strings.loadIntoCounter,
                        onClick = { onResumeHeld(held) },
                        height = 46.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item(key = "recent_title") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                SuryaText(text = strings.recentCounterBills, style = SuryaTheme.typography.heading)
                SuryaText(
                    text = "${state.recentSales.size}",
                    style = SuryaTheme.typography.label,
                    color = colors.inkMuted,
                )
            }
        }

        items(state.recentSales, key = { it.id }) { sale ->
            val shape = RoundedCornerShape(20.dp)
            val methodLabel = when (sale.paymentMethod) {
                PaymentMethod.CASH -> strings.payCash
                PaymentMethod.UPI -> strings.payUpi
                PaymentMethod.TAB -> strings.payTab
            }
            BoxRowCard(shape = shape) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SuryaText(
                        text = "${timeFmt.format(Date(sale.createdAt))} · $methodLabel",
                        style = SuryaTheme.typography.bodyBold,
                    )
                    SuryaText(
                        text = "₹${sale.totalAmount}",
                        style = SuryaTheme.typography.priceCard,
                        color = colors.price,
                    )
                }
                Spacer(Modifier.height(4.dp))
                SuryaText(
                    text = sale.summaryText,
                    style = SuryaTheme.typography.body,
                    color = colors.inkMuted,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
private fun BoxRowCard(
    shape: RoundedCornerShape,
    content: @Composable () -> Unit,
) {
    val colors = SuryaTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (colors.isDark) 0.dp else 4.dp, shape, ambientColor = Color.Black.copy(alpha = 0.08f))
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.cardBorder, shape)
            .padding(14.dp),
    ) {
        content()
    }
}
