package com.chahal.rcmstore.ui.counter

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.chahal.rcmstore.core.database.CustomerEntity
import com.chahal.rcmstore.core.database.ItemEntity
import com.chahal.rcmstore.core.database.ItemWithVariants
import com.chahal.rcmstore.core.database.PaymentMethod
import com.chahal.rcmstore.core.database.SaleLineSnapshot
import com.chahal.rcmstore.core.designsystem.SuryaIcon
import com.chahal.rcmstore.core.designsystem.SuryaIcons
import com.chahal.rcmstore.core.designsystem.SuryaPressScaleBox
import com.chahal.rcmstore.core.designsystem.SuryaPrimaryButton
import com.chahal.rcmstore.core.designsystem.SuryaSheetHeader
import com.chahal.rcmstore.core.designsystem.SuryaSheetOverlay
import com.chahal.rcmstore.core.designsystem.SuryaText
import com.chahal.rcmstore.core.designsystem.SuryaTextField
import com.chahal.rcmstore.core.designsystem.SuryaTheme
import com.chahal.rcmstore.ui.ActiveSheet
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun VariantPickerSheet(
    sheet: ActiveSheet.VariantPicker?,
    onSelectLine: (SaleLineSnapshot) -> Unit,
    onDismiss: () -> Unit,
) {
    val item = sheet?.item
    SuryaSheetOverlay(visible = item != null, onDismiss = onDismiss) {
        if (item == null) return@SuryaSheetOverlay
        val colors = SuryaTheme.colors
        val strings = SuryaTheme.strings
        SuryaSheetHeader(title = item.item.mainName, closeLabel = strings.close, onClose = onDismiss)
        SuryaText(
            text = strings.chooseSize,
            style = SuryaTheme.typography.body,
            color = colors.inkMuted,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item.variants.forEach { variant ->
                SuryaPressScaleBox(
                    onClick = {
                        onSelectLine(
                            SaleLineSnapshot(
                                key = "${item.item.id}_${variant.id}",
                                itemId = item.item.id,
                                label = "${item.item.mainName} (${variant.label})",
                                unitPrice = variant.sellingPrice,
                                qty = 1,
                                unitCost = variant.wholesaleCost ?: item.item.wholesaleCost,
                            ),
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceSubtle)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SuryaText(text = variant.label, style = SuryaTheme.typography.bodyBold)
                        SuryaText(
                            text = "₹${variant.sellingPrice}",
                            style = SuryaTheme.typography.priceCard,
                            color = colors.price,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LooseWeightSheet(
    sheet: ActiveSheet.LooseWeightPicker?,
    onSelectLine: (SaleLineSnapshot) -> Unit,
    onDismiss: () -> Unit,
) {
    val item: ItemEntity? = sheet?.item
    SuryaSheetOverlay(visible = item != null, onDismiss = onDismiss) {
        if (item == null) return@SuryaSheetOverlay
        val colors = SuryaTheme.colors
        val strings = SuryaTheme.strings
        var cashInput by remember(item.id) { mutableStateOf("50") }

        SuryaSheetHeader(title = item.mainName, closeLabel = strings.close, onClose = onDismiss)
        SuryaText(
            text = "${strings.chooseWeight} (₹${item.sellingPrice} ${strings.perKgSuffix})",
            style = SuryaTheme.typography.body,
            color = colors.inkMuted,
            modifier = Modifier.padding(bottom = 12.dp),
        )

        val presets = listOf(
            250 to "250 g",
            500 to "500 g",
            1000 to "1 kg",
            2000 to "2 kg",
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            presets.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { (grams, label) ->
                        val price = (item.sellingPrice * (grams / 1000.0)).roundToInt().coerceAtLeast(1)
                        val cost = item.wholesaleCost?.let { (it * (grams / 1000.0)).roundToInt() }
                        SuryaPressScaleBox(
                            onClick = {
                                onSelectLine(
                                    SaleLineSnapshot(
                                        key = "${item.id}_${grams}g",
                                        itemId = item.id,
                                        label = "${item.mainName} ($label)",
                                        unitPrice = price,
                                        qty = 1,
                                        unitCost = cost,
                                    ),
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 58.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surfaceSubtle)
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SuryaText(text = label, style = SuryaTheme.typography.bodyBold)
                                SuryaText(
                                    text = "₹$price",
                                    style = SuryaTheme.typography.priceTabular,
                                    color = colors.price,
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        SuryaText(
            text = strings.orEnterCash,
            style = SuryaTheme.typography.label,
            color = colors.inkMuted,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SuryaTextField(
                value = cashInput,
                onValueChange = { cashInput = it.filter { ch -> ch.isDigit() } },
                placeholder = strings.enterPriceHint,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            SuryaPrimaryButton(
                text = strings.addAmount,
                onClick = {
                    val amount = cashInput.toIntOrNull()?.coerceAtLeast(1) ?: return@SuryaPrimaryButton
                    val grams = ((amount.toDouble() / item.sellingPrice.coerceAtLeast(1)) * 1000.0).roundToInt()
                    onSelectLine(
                        SaleLineSnapshot(
                            key = "${item.id}_rs_$amount",
                            itemId = item.id,
                            label = "${item.mainName} (~${grams}g)",
                            unitPrice = amount,
                            qty = 1,
                        ),
                    )
                },
                height = 50.dp,
            )
        }
    }
}

@Composable
fun UnlistedItemSheet(
    visible: Boolean,
    onAddUnlisted: (SaleLineSnapshot) -> Unit,
    onDismiss: () -> Unit,
) {
    SuryaSheetOverlay(visible = visible, onDismiss = onDismiss) {
        val colors = SuryaTheme.colors
        val strings = SuryaTheme.strings
        var priceText by remember(visible) { mutableStateOf("30") }

        SuryaSheetHeader(title = strings.unlistedTitle, closeLabel = strings.close, onClose = onDismiss)
        SuryaText(
            text = strings.unlistedSub,
            style = SuryaTheme.typography.body,
            color = colors.inkMuted,
            modifier = Modifier.padding(bottom = 12.dp),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SuryaTextField(
                value = priceText,
                onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                placeholder = strings.enterPriceHint,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            SuryaPrimaryButton(
                text = strings.addToBasket,
                onClick = {
                    val price = priceText.toIntOrNull()?.coerceAtLeast(1) ?: return@SuryaPrimaryButton
                    onAddUnlisted(
                        SaleLineSnapshot(
                            key = "unlisted_${price}_${System.currentTimeMillis()}",
                            itemId = null,
                            label = "Unlisted (₹$price)",
                            unitPrice = price,
                            qty = 1,
                        ),
                    )
                },
                height = 50.dp,
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(10, 20, 50, 100).forEach { amt ->
                SuryaPressScaleBox(
                    onClick = {
                        onAddUnlisted(
                            SaleLineSnapshot(
                                key = "unlisted_${amt}_${System.currentTimeMillis()}",
                                itemId = null,
                                label = "Unlisted (₹$amt)",
                                unitPrice = amt,
                                qty = 1,
                            ),
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(colors.surfaceSubtle),
                ) {
                    SuryaText(
                        text = "₹$amt",
                        style = SuryaTheme.typography.priceTabular,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
    }
}

@Composable
fun CheckoutSheet(
    sheet: ActiveSheet.Checkout?,
    basket: List<SaleLineSnapshot>,
    basketTotal: Int,
    customers: List<CustomerEntity>,
    onUpdateSheet: ((ActiveSheet.Checkout) -> ActiveSheet.Checkout) -> Unit,
    onConfirmSale: () -> Unit,
    onDoneReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    SuryaSheetOverlay(visible = sheet != null, onDismiss = {
        if (sheet?.completed == true) onDoneReset() else onDismiss()
    }) {
        if (sheet == null) return@SuryaSheetOverlay
        val colors = SuryaTheme.colors
        val strings = SuryaTheme.strings

        if (sheet.completed) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .background(colors.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    SuryaIcon(imageVector = SuryaIcons.Check, tint = colors.primaryInk, size = 32.dp)
                }
                SuryaText(text = strings.saleRecorded, style = SuryaTheme.typography.title)
                SuryaText(text = strings.saleRecordedSub, style = SuryaTheme.typography.body, color = colors.inkMuted)
                Spacer(Modifier.height(6.dp))
                SuryaPrimaryButton(
                    text = strings.nextCustomer,
                    onClick = onDoneReset,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            return@SuryaSheetOverlay
        }

        SuryaSheetHeader(title = strings.checkout, closeLabel = strings.close, onClose = onDismiss)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 156.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            basket.forEach { line ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceSubtle)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SuryaText(
                        text = "${line.qty} × ${line.label}",
                        style = SuryaTheme.typography.body,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                    SuryaText(
                        text = "₹${line.unitPrice * line.qty}",
                        style = SuryaTheme.typography.priceTabular,
                        color = colors.price,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surfaceSubtle)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SuryaText(text = strings.total, style = SuryaTheme.typography.heading)
            SuryaText(
                text = "₹$basketTotal",
                style = SuryaTheme.typography.priceLarge,
                color = colors.price,
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                PaymentMethod.CASH to strings.payCash,
                PaymentMethod.UPI to strings.payUpi,
                PaymentMethod.TAB to strings.payTab,
            ).forEach { (method, label) ->
                val selected = sheet.paymentMethod == method
                SuryaPressScaleBox(
                    onClick = { onUpdateSheet { it.copy(paymentMethod = method) } },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (selected) colors.ink else colors.surfaceSubtle),
                ) {
                    SuryaText(
                        text = label,
                        style = SuryaTheme.typography.bodyBold,
                        color = if (selected) colors.background else colors.ink,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (sheet.paymentMethod == PaymentMethod.CASH) {
            val quickCash = remember(basketTotal) {
                val list = mutableListOf(
                    basketTotal,
                    (ceil(basketTotal / 50.0) * 50).toInt(),
                    (ceil(basketTotal / 100.0) * 100).toInt(),
                    500,
                ).filter { it >= basketTotal }.distinct().take(4).toMutableList()
                while (list.size < 4) list.add((list.lastOrNull() ?: basketTotal) + 100)
                list
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                quickCash.forEachIndexed { idx, amt ->
                    val selected = sheet.cashReceived == amt
                    SuryaPressScaleBox(
                        onClick = { onUpdateSheet { it.copy(cashReceived = amt) } },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (selected) colors.primary else colors.surfaceSubtle),
                    ) {
                        SuryaText(
                            text = if (idx == 0) strings.exact else "₹$amt",
                            style = SuryaTheme.typography.label,
                            color = if (selected) colors.primaryInk else colors.ink,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            val diff = sheet.cashReceived - basketTotal
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (diff >= 0) colors.primary else colors.secondary)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SuryaText(
                    text = if (diff >= 0) strings.changeToReturn else strings.stillNeeded,
                    style = SuryaTheme.typography.bodyBold,
                    color = if (diff >= 0) colors.primaryInk else colors.secondaryInk,
                )
                SuryaText(
                    text = "₹${abs(diff)}",
                    style = SuryaTheme.typography.priceLarge,
                    color = if (diff >= 0) colors.primaryInk else colors.secondaryInk,
                )
            }
        } else if (sheet.paymentMethod == PaymentMethod.TAB) {
            SuryaText(
                text = strings.selectCustomer,
                style = SuryaTheme.typography.label,
                color = colors.inkMuted,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                customers.forEach { customer ->
                    val chosen = sheet.selectedCustomerId == customer.id
                    SuryaPressScaleBox(
                        onClick = { onUpdateSheet { it.copy(selectedCustomerId = customer.id) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (chosen) colors.primarySoft else colors.surfaceSubtle)
                            .border(
                                width = if (chosen) 1.5.dp else 1.dp,
                                color = if (chosen) colors.primary else colors.cardBorder,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SuryaText(text = customer.name, style = SuryaTheme.typography.bodyBold)
                            SuryaText(
                                text = customer.note,
                                style = SuryaTheme.typography.label,
                                color = colors.inkMuted,
                            )
                        }
                    }
                }
            }
        }

        SuryaPrimaryButton(
            text = strings.completeSale,
            icon = SuryaIcons.ArrowRight,
            onClick = onConfirmSale,
            enabled = sheet.paymentMethod != PaymentMethod.TAB || sheet.selectedCustomerId != null,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
