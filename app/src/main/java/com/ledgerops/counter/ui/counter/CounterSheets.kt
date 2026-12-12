package com.ledgerops.counter.ui.counter

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledgerops.counter.core.database.CustomerEntity
import com.ledgerops.counter.core.database.ItemEntity
import com.ledgerops.counter.core.database.PaymentMethod
import com.ledgerops.counter.core.database.SaleLineSnapshot
import com.ledgerops.counter.core.designsystem.DirectionalTabContent
import com.ledgerops.counter.core.designsystem.GlidingSegmentedTabs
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
import com.ledgerops.counter.core.designsystem.directionalSlideTransform
import com.ledgerops.counter.core.designsystem.appGlassSurface
import com.ledgerops.counter.ui.ActiveSheet
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

private enum class LooseModeTab { BY_WEIGHT, BY_RUPEE }

@Composable
fun VariantPickerSheet(
    sheet: ActiveSheet.VariantPicker?,
    onSelectLine: (SaleLineSnapshot) -> Unit,
    onDismiss: () -> Unit,
) {
    val item = sheet?.item
    AppSheetOverlay(visible = item != null, onDismiss = onDismiss) {
        if (item == null) return@AppSheetOverlay
        val colors = AppTheme.colors
        val strings = AppTheme.strings
        AppSheetHeader(
            title = item.item.mainName,
            subtitle = strings.chooseSize,
            closeLabel = strings.close,
            onClose = onDismiss,
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item.variants.forEach { variant ->
                AppPressScaleBox(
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
                        .heightIn(min = 60.dp)
                        .appGlassSurface(shape = RoundedCornerShape(16.dp), fillColor = colors.surfaceSubtle)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppText(text = variant.label, style = AppTheme.typography.bodyBold)
                        AppText(
                            text = "₹${variant.sellingPrice}",
                            style = AppTheme.typography.priceCard,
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
    AppSheetOverlay(visible = item != null, onDismiss = onDismiss) {
        if (item == null) return@AppSheetOverlay
        val colors = AppTheme.colors
        val strings = AppTheme.strings
        var mode by remember(item.id) { mutableStateOf(LooseModeTab.BY_WEIGHT) }
        var cashInput by remember(item.id) { mutableStateOf("50") }

        AppSheetHeader(
            title = item.mainName,
            subtitle = "₹${item.sellingPrice} ${strings.perKgSuffix}",
            closeLabel = strings.close,
            onClose = onDismiss,
        )

        GlidingSegmentedTabs(
            items = listOf(
                LooseModeTab.BY_WEIGHT to strings.byWeightTab,
                LooseModeTab.BY_RUPEE to strings.byRupeeTab,
            ),
            selected = mode,
            onSelect = { mode = it },
            modifier = Modifier.padding(bottom = 16.dp),
        )

        DirectionalTabContent(targetState = mode) { activeMode ->
            when (activeMode) {
                LooseModeTab.BY_WEIGHT -> {
                    val presets = listOf(
                        100 to "100 g",
                        250 to "250 g",
                        500 to "500 g",
                        1000 to "1 kg",
                        2000 to "2 kg",
                        5000 to "5 kg",
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        presets.chunked(2).forEach { pair ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                pair.forEach { (grams, label) ->
                                    val price = (item.sellingPrice * (grams / 1000.0)).roundToInt().coerceAtLeast(1)
                                    val cost = item.wholesaleCost?.let { (it * (grams / 1000.0)).roundToInt() }
                                    AppPressScaleBox(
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
                                            .heightIn(min = 60.dp)
                                            .appGlassSurface(
                                                shape = RoundedCornerShape(16.dp),
                                                fillColor = colors.surfaceSubtle,
                                            )
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            AppText(text = label, style = AppTheme.typography.bodyBold)
                                            AppText(
                                                text = "₹$price",
                                                style = AppTheme.typography.priceTabular,
                                                color = colors.price,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                LooseModeTab.BY_RUPEE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            listOf(10, 20, 50, 100).forEach { rs ->
                                val active = cashInput.toIntOrNull() == rs
                                AppPressScaleBox(
                                    onClick = { cashInput = rs.toString() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .appGlassSurface(
                                            shape = RoundedCornerShape(14.dp),
                                            fillColor = if (active) colors.primary else colors.surfaceSubtle,
                                        ),
                                ) {
                                    AppText(
                                        text = "₹$rs",
                                        style = AppTheme.typography.priceTabular,
                                        color = if (active) colors.primaryInk else colors.ink,
                                    )
                                }
                            }
                        }

                        AppTextField(
                            value = cashInput,
                            onValueChange = { cashInput = it.filter { ch -> ch.isDigit() } },
                            placeholder = strings.orEnterCash,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )

                        val enteredRs = cashInput.toIntOrNull()?.coerceAtLeast(1) ?: 0
                        val approxGrams = if (item.sellingPrice > 0 && enteredRs > 0) {
                            ((enteredRs.toDouble() / item.sellingPrice.toDouble()) * 1000.0).roundToInt()
                        } else {
                            0
                        }
                        if (enteredRs > 0) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .appGlassSurface(shape = RoundedCornerShape(14.dp), fillColor = colors.surface)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AppText(
                                    text = "Give ~${approxGrams} g",
                                    style = AppTheme.typography.bodyBold,
                                    color = colors.inkMuted,
                                )
                                AppText(
                                    text = "₹$enteredRs",
                                    style = AppTheme.typography.priceCard,
                                    color = colors.price,
                                )
                            }
                        }

                        AppPrimaryButton(
                            text = strings.addToBasket,
                            enabled = enteredRs > 0,
                            onClick = {
                                if (enteredRs <= 0) return@AppPrimaryButton
                                val grams = approxGrams.coerceAtLeast(1)
                                onSelectLine(
                                    SaleLineSnapshot(
                                        key = "${item.id}_rs_$enteredRs",
                                        itemId = item.id,
                                        label = "${item.mainName} (~${grams}g)",
                                        unitPrice = enteredRs,
                                        qty = 1,
                                    ),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UnlistedItemSheet(
    visible: Boolean,
    onAddUnlisted: (SaleLineSnapshot) -> Unit,
    onDismiss: () -> Unit,
) {
    AppSheetOverlay(visible = visible, onDismiss = onDismiss) {
        val colors = AppTheme.colors
        val strings = AppTheme.strings
        var priceText by remember(visible) { mutableStateOf("30") }

        AppSheetHeader(
            title = strings.unlistedTitle,
            subtitle = strings.unlistedSub,
            closeLabel = strings.close,
            onClose = onDismiss,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(10, 20, 50, 100).forEach { amt ->
                AppPressScaleBox(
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
                        .height(50.dp)
                        .appGlassSurface(shape = RoundedCornerShape(14.dp), fillColor = colors.surfaceSubtle),
                ) {
                    AppText(
                        text = "₹$amt",
                        style = AppTheme.typography.priceTabular,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            AppTextField(
                value = priceText,
                onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                placeholder = strings.enterPriceHint,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            AppPrimaryButton(
                text = strings.addAmount,
                onClick = {
                    val price = priceText.toIntOrNull()?.coerceAtLeast(1) ?: return@AppPrimaryButton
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
    }
}

@Composable
fun CheckoutSheet(
    sheet: ActiveSheet.Checkout?,
    basket: List<SaleLineSnapshot>,
    basketTotal: Int,
    customers: List<CustomerEntity>,
    onUpdateSheet: ((ActiveSheet.Checkout) -> ActiveSheet.Checkout) -> Unit,
    onAdjustBasketLine: (key: String, delta: Int) -> Unit,
    onOpenAddCustomer: () -> Unit,
    onConfirmSale: () -> Unit,
    onDoneReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppSheetOverlay(visible = sheet != null, onDismiss = {
        if (sheet?.completed == true) onDoneReset() else onDismiss()
    }) {
        if (sheet == null) return@AppSheetOverlay
        val colors = AppTheme.colors
        val strings = AppTheme.strings

        if (sheet.completed) {
            val popScale = remember { Animatable(0.75f) }
            LaunchedEffect(Unit) {
                popScale.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 360f))
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .graphicsLayer {
                            scaleX = popScale.value
                            scaleY = popScale.value
                        }
                        .clip(CircleShape)
                        .background(colors.price),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(imageVector = AppIcons.Check, tint = colors.primaryInk, size = 34.dp)
                }
                AppText(text = strings.saleRecorded, style = AppTheme.typography.title)
                AppText(text = strings.saleRecordedSub, style = AppTheme.typography.body, color = colors.inkMuted)
                Spacer(Modifier.height(6.dp))
                AppPrimaryButton(
                    text = strings.nextCustomer,
                    onClick = onDoneReset,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            return@AppSheetOverlay
        }

        AppSheetHeader(title = strings.checkout, closeLabel = strings.close, onClose = onDismiss)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 170.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            basket.forEach { line ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appGlassSurface(shape = RoundedCornerShape(14.dp), fillColor = colors.surfaceSubtle)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        AppText(
                            text = line.label,
                            style = AppTheme.typography.bodyBold,
                            maxLines = 1,
                        )
                        AppText(
                            text = "₹${line.unitPrice} × ${line.qty}",
                            style = AppTheme.typography.label,
                            color = colors.inkMuted,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppPressScaleBox(
                            onClick = { onAdjustBasketLine(line.key, -1) },
                            modifier = Modifier
                                .size(28.dp)
                                .appGlassSurface(shape = CircleShape, fillColor = colors.surface),
                        ) {
                            AppIcon(imageVector = AppIcons.Minus, tint = colors.ink, size = 13.dp)
                        }
                        AppText(
                            text = "₹${line.unitPrice * line.qty}",
                            style = AppTheme.typography.priceTabular,
                            color = colors.price,
                        )
                        AppPressScaleBox(
                            onClick = { onAdjustBasketLine(line.key, 1) },
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(colors.primary),
                        ) {
                            AppIcon(imageVector = AppIcons.Plus, tint = colors.primaryInk, size = 13.dp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .appGlassSurface(shape = RoundedCornerShape(18.dp), fillColor = colors.surface)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(text = strings.total, style = AppTheme.typography.heading)
            AppText(
                text = "₹$basketTotal",
                style = AppTheme.typography.kpiHero.copy(fontSize = 30.sp),
                color = colors.price,
            )
        }

        Spacer(Modifier.height(14.dp))
        GlidingSegmentedTabs(
            items = listOf(
                PaymentMethod.CASH to strings.payCash,
                PaymentMethod.UPI to strings.payUpi,
                PaymentMethod.TAB to strings.payTab,
            ),
            selected = sheet.paymentMethod,
            onSelect = { method -> onUpdateSheet { it.copy(paymentMethod = method) } },
        )

        Spacer(Modifier.height(14.dp))
        AnimatedContent(
            targetState = sheet.paymentMethod,
            transitionSpec = {
                directionalSlideTransform<PaymentMethod>(
                    isForward = targetState.ordinal >= initialState.ordinal,
                    offsetFraction = 5,
                )
            },
            label = "payMethodSlide",
        ) { method ->
            when (method) {
                PaymentMethod.CASH -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                AppPressScaleBox(
                                    onClick = { onUpdateSheet { it.copy(cashReceived = amt) } },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .appGlassSurface(
                                            shape = RoundedCornerShape(13.dp),
                                            fillColor = if (selected) colors.primary else colors.surfaceSubtle,
                                        ),
                                ) {
                                    AppText(
                                        text = if (idx == 0) strings.exact else "₹$amt",
                                        style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) colors.primaryInk else colors.ink,
                                    )
                                }
                            }
                        }

                        var customCash by remember(sheet.cashReceived) { mutableStateOf(sheet.cashReceived.toString()) }
                        AppTextField(
                            value = customCash,
                            onValueChange = { txt ->
                                val clean = txt.filter { it.isDigit() }
                                customCash = clean
                                onUpdateSheet { it.copy(cashReceived = clean.toIntOrNull() ?: 0) }
                            },
                            placeholder = "Cash received (₹)",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )

                        val diff = sheet.cashReceived - basketTotal
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .appGlassSurface(
                                    shape = RoundedCornerShape(16.dp),
                                    fillColor = if (diff >= 0) colors.priceSoft else colors.dangerSoft,
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppText(
                                text = if (diff >= 0) strings.changeToReturn else strings.stillNeeded,
                                style = AppTheme.typography.bodyBold,
                                color = if (diff >= 0) colors.price else colors.danger,
                            )
                            AppText(
                                text = "₹${abs(diff)}",
                                style = AppTheme.typography.priceLarge,
                                color = if (diff >= 0) colors.price else colors.danger,
                            )
                        }
                    }
                }

                PaymentMethod.UPI -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appGlassSurface(shape = RoundedCornerShape(16.dp), fillColor = colors.surface)
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            AppText(text = "UPI / PhonePe / GPay", style = AppTheme.typography.bodyBold)
                            AppText(
                                text = "Verify confirmation chime before completing.",
                                style = AppTheme.typography.label,
                                color = colors.inkMuted,
                            )
                        }
                        AppText(text = "₹$basketTotal", style = AppTheme.typography.priceCard, color = colors.price)
                    }
                }

                PaymentMethod.TAB -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppText(
                                text = strings.selectCustomer,
                                style = AppTheme.typography.label,
                                color = colors.inkMuted,
                            )
                            AppTonalPill(
                                text = strings.addCustomer,
                                onClick = onOpenAddCustomer,
                            )
                        }
                        customers.forEach { customer ->
                            val chosen = sheet.selectedCustomerId == customer.id
                            AppPressScaleBox(
                                onClick = { onUpdateSheet { it.copy(selectedCustomerId = customer.id) } },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .appGlassSurface(
                                        shape = RoundedCornerShape(14.dp),
                                        fillColor = if (chosen) colors.primarySoft else colors.surfaceSubtle,
                                    )
                                    .then(
                                        if (chosen) {
                                            Modifier.border(1.2.dp, colors.primary, RoundedCornerShape(14.dp))
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        AppText(text = customer.name, style = AppTheme.typography.bodyBold)
                                        if (customer.note.isNotBlank()) {
                                            AppText(
                                                text = customer.note,
                                                style = AppTheme.typography.label,
                                                color = colors.inkMuted,
                                            )
                                        }
                                    }
                                    AppText(
                                        text = "₹${customer.balance}",
                                        style = AppTheme.typography.priceTabular,
                                        color = if (customer.balance > 0) colors.secondary else colors.price,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        AppPrimaryButton(
            text = strings.completeSale,
            icon = AppIcons.ArrowRight,
            onClick = onConfirmSale,
            enabled = basket.isNotEmpty() && (sheet.paymentMethod != PaymentMethod.TAB || sheet.selectedCustomerId != null),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
