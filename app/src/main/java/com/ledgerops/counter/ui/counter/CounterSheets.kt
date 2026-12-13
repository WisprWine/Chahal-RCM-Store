package com.ledgerops.counter.ui.counter

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.ledgerops.counter.core.database.CustomerEntity
import com.ledgerops.counter.core.database.ItemEntity
import com.ledgerops.counter.core.database.PaymentMethod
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
import com.ledgerops.counter.core.designsystem.AppTextField
import com.ledgerops.counter.core.designsystem.AppTheme
import com.ledgerops.counter.core.designsystem.AppTonalPill
import com.ledgerops.counter.core.designsystem.DirectionalTabContent
import com.ledgerops.counter.core.designsystem.GlidingSegmentedTabs
import com.ledgerops.counter.core.designsystem.RollingCounterText
import com.ledgerops.counter.core.designsystem.appGlassSurface
import com.ledgerops.counter.core.designsystem.directionalSlideTransform
import com.ledgerops.counter.ui.ActiveSheet
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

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
        AppSettingsGroup {
            item.variants.forEachIndexed { idx, variant ->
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
                        .padding(horizontal = 18.dp, vertical = 16.dp),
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
                if (idx < item.variants.lastIndex) {
                    AppSettingsDivider()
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
            modifier = Modifier.padding(bottom = 18.dp),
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
                                            .heightIn(min = 58.dp)
                                            .appGlassSurface(shape = RoundedCornerShape(18.dp))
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
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                                            shape = CircleShape,
                                            fillColor = if (active) colors.primary else colors.surface,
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
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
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
                        .appGlassSurface(shape = CircleShape, fillColor = colors.surface),
                ) {
                    AppText(
                        text = "₹$amt",
                        style = AppTheme.typography.priceTabular,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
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
                height = 52.dp,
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
        val totalItemCount = remember(basket) { basket.sumOf { it.qty } }

        AnimatedContent(
            targetState = sheet.completed,
            transitionSpec = {
                (
                    fadeIn(tween(260)) +
                        scaleIn(initialScale = 0.92f, animationSpec = spring(0.78f, 340f)) +
                        slideInVertically(spring(0.84f, 360f)) { it / 14 }
                    ).togetherWith(
                    fadeOut(tween(140)),
                )
            },
            label = "checkoutCompleteMorph",
        ) { completed ->
            if (completed) {
                SaleCompletionHero(
                    total = basketTotal,
                    itemCount = totalItemCount,
                    paymentMethod = sheet.paymentMethod,
                    cashReceived = sheet.cashReceived,
                    customerName = customers.firstOrNull { it.id == sheet.selectedCustomerId }?.name,
                    onDoneReset = onDoneReset,
                )
            } else {
                var itemsExpanded by remember { mutableStateOf(false) }
                var customCashOpen by remember { mutableStateOf(false) }
                val chevronRotation by animateFloatAsState(
                    targetValue = if (itemsExpanded) 180f else 0f,
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = 420f),
                    label = "itemsChevron",
                )
                val animatedTotal by animateIntAsState(
                    targetValue = basketTotal,
                    animationSpec = tween(durationMillis = 240),
                    label = "checkoutTotalAnim",
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    AppSheetHeader(title = strings.checkout, closeLabel = strings.close, onClose = onDismiss)

                    // Calm Hero Total + Collapsible Items Pill (zero crowded +/- clutter by default)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            AppText(
                                text = strings.total.uppercase(),
                                style = AppTheme.typography.label.copy(letterSpacing = 0.9.sp),
                                color = colors.inkMuted,
                            )
                            AppText(
                                text = "₹$animatedTotal",
                                style = AppTheme.typography.kpiHero.copy(fontSize = 36.sp),
                                color = colors.price,
                            )
                        }

                        AppPressScaleBox(
                            onClick = { itemsExpanded = !itemsExpanded },
                            modifier = Modifier
                                .appGlassSurface(shape = CircleShape, fillColor = colors.surface)
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    RollingCounterText(
                                        count = totalItemCount,
                                        style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.ink,
                                    )
                                    AppText(
                                        text = if (totalItemCount == 1) strings.itemSingular else strings.itemPlural,
                                        style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.ink,
                                    )
                                }
                                AppIcon(
                                    imageVector = AppIcons.ChevronDown,
                                    tint = colors.inkMuted,
                                    size = 14.dp,
                                    modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = itemsExpanded,
                        enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 380f)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
                    ) {
                        Column(modifier = Modifier.padding(top = 6.dp, bottom = 12.dp)) {
                            AppSettingsGroup {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 190.dp)
                                        .verticalScroll(rememberScrollState()),
                                ) {
                                    basket.forEachIndexed { idx, line ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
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
                                                        .size(30.dp)
                                                        .appGlassSurface(shape = CircleShape, fillColor = colors.background),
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
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.primary),
                                                ) {
                                                    AppIcon(imageVector = AppIcons.Plus, tint = colors.primaryInk, size = 13.dp)
                                                }
                                            }
                                        }
                                        if (idx < basket.lastIndex) {
                                            AppSettingsDivider()
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    GlidingSegmentedTabs(
                        items = listOf(
                            PaymentMethod.CASH to strings.payCash,
                            PaymentMethod.UPI to strings.payUpi,
                            PaymentMethod.TAB to strings.payTab,
                        ),
                        selected = sheet.paymentMethod,
                        onSelect = { method -> onUpdateSheet { it.copy(paymentMethod = method) } },
                    )

                    Spacer(Modifier.height(16.dp))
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
                                val diff = sheet.cashReceived - basketTotal
                                val animatedDiffAbs by animateIntAsState(
                                    targetValue = abs(diff),
                                    animationSpec = tween(durationMillis = 220),
                                    label = "cashDiffAnim",
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    AppSettingsGroup {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 18.dp, vertical = 16.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                AppText(
                                                    text = when {
                                                        diff == 0 -> strings.exact
                                                        diff > 0 -> strings.changeToReturn
                                                        else -> strings.stillNeeded
                                                    },
                                                    style = AppTheme.typography.bodyBold,
                                                    color = if (diff >= 0) colors.ink else colors.danger,
                                                )
                                                AppText(
                                                    text = "Received ₹${sheet.cashReceived}",
                                                    style = AppTheme.typography.label,
                                                    color = colors.inkMuted,
                                                )
                                            }
                                            AppText(
                                                text = if (diff == 0) "₹0" else "₹$animatedDiffAbs",
                                                style = AppTheme.typography.priceLarge.copy(fontSize = 26.sp),
                                                color = if (diff >= 0) colors.price else colors.danger,
                                            )
                                        }
                                    }

                                    val quickCash = remember(basketTotal) {
                                        val list = mutableListOf(
                                            basketTotal,
                                            (ceil(basketTotal / 50.0) * 50).toInt(),
                                            (ceil(basketTotal / 100.0) * 100).toInt(),
                                            500,
                                        ).filter { it >= basketTotal }.distinct().take(3).toMutableList()
                                        while (list.size < 3) list.add((list.lastOrNull() ?: basketTotal) + 100)
                                        list
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        quickCash.forEachIndexed { idx, amt ->
                                            val selected = !customCashOpen && sheet.cashReceived == amt
                                            AppPressScaleBox(
                                                onClick = {
                                                    customCashOpen = false
                                                    onUpdateSheet { it.copy(cashReceived = amt) }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp)
                                                    .appGlassSurface(
                                                        shape = CircleShape,
                                                        fillColor = if (selected) colors.primary else colors.surface,
                                                    ),
                                            ) {
                                                AppText(
                                                    text = if (idx == 0) strings.exact else "₹$amt",
                                                    style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                                                    color = if (selected) colors.primaryInk else colors.ink,
                                                )
                                            }
                                        }
                                        AppPressScaleBox(
                                            onClick = { customCashOpen = !customCashOpen },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .appGlassSurface(
                                                    shape = CircleShape,
                                                    fillColor = if (customCashOpen) colors.primary else colors.surface,
                                                ),
                                        ) {
                                            AppText(
                                                text = "Custom",
                                                style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (customCashOpen) colors.primaryInk else colors.ink,
                                            )
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = customCashOpen,
                                        enter = expandVertically(spring(0.85f, 400f)) + fadeIn(tween(150)),
                                        exit = shrinkVertically(tween(150)) + fadeOut(tween(110)),
                                    ) {
                                        var customCash by remember(sheet.cashReceived) {
                                            mutableStateOf(if (sheet.cashReceived == 0) "" else sheet.cashReceived.toString())
                                        }
                                        AppTextField(
                                            value = customCash,
                                            onValueChange = { txt ->
                                                val clean = txt.filter { it.isDigit() }
                                                customCash = clean
                                                onUpdateSheet { it.copy(cashReceived = clean.toIntOrNull() ?: 0) }
                                            },
                                            placeholder = "Enter cash received (₹)",
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        )
                                    }
                                }
                            }

                            PaymentMethod.UPI -> {
                                AppSettingsGroup {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 18.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            AppText(text = "UPI / PhonePe / GPay", style = AppTheme.typography.bodyBold)
                                            AppText(
                                                text = "Instant transfer · Exact amount",
                                                style = AppTheme.typography.label,
                                                color = colors.inkMuted,
                                            )
                                        }
                                        AppText(
                                            text = "₹$basketTotal",
                                            style = AppTheme.typography.priceLarge.copy(fontSize = 24.sp),
                                            color = colors.price,
                                        )
                                    }
                                }
                            }

                            PaymentMethod.TAB -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                    AppSettingsGroup {
                                        customers.forEachIndexed { idx, customer ->
                                            val chosen = sheet.selectedCustomerId == customer.id
                                            AppPressScaleBox(
                                                onClick = { onUpdateSheet { it.copy(selectedCustomerId = customer.id) } },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .then(
                                                        if (chosen) Modifier.background(colors.priceSoft) else Modifier,
                                                    )
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                                            if (idx < customers.lastIndex) {
                                                AppSettingsDivider()
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    AppPrimaryButton(
                        text = "${strings.completeSale} · ₹$animatedTotal",
                        icon = AppIcons.ArrowRight,
                        onClick = onConfirmSale,
                        enabled = basket.isNotEmpty() && (sheet.paymentMethod != PaymentMethod.TAB || sheet.selectedCustomerId != null),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private data class SealSpark(
    val baseAngleRad: Float,
    val spinRad: Float,
    val startRadiusFactor: Float,
    val outRadiusFactor: Float,
    val radiusDp: Float,
    val isAccent: Boolean,
    val isBurstLayer: Boolean,
)

@Composable
private fun SaleCompletionHero(
    total: Int,
    itemCount: Int,
    paymentMethod: PaymentMethod,
    cashReceived: Int,
    customerName: String?,
    onDoneReset: () -> Unit,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    val haptics = LocalHapticFeedback.current
    val timeline = remember { Animatable(0f) }
    val sealSpring = remember { Animatable(0.76f) }
    val receiptCardReveal = remember { Animatable(0f) }
    val ctaReveal = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        timeline.animateTo(1f, tween(durationMillis = 980, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(340L)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        sealSpring.animateTo(1.09f, spring(dampingRatio = 0.50f, stiffness = 480f))
        sealSpring.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 360f))
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(160L)
        receiptCardReveal.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = 340f))
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(300L)
        ctaReveal.animateTo(1f, spring(dampingRatio = 0.84f, stiffness = 340f))
    }

    val rolledTotal by animateIntAsState(
        targetValue = total,
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        label = "receiptTotalCountUp",
    )

    val sparks = remember {
        List(72) { i ->
            val burstLayer = i >= 36
            val angle = (i.toFloat() / 36f) * (2f * PI.toFloat()) + (i % 5) * 0.13f
            SealSpark(
                baseAngleRad = angle,
                spinRad = if (i % 2 == 0) 1.65f else -1.15f,
                startRadiusFactor = 0.82f + (i % 6) * 0.045f,
                outRadiusFactor = 0.56f + (i % 7) * 0.068f,
                radiusDp = if (burstLayer) 0.9f + (i % 4) * 0.48f else 1.15f + (i % 4) * 0.42f,
                isAccent = i % 3 == 0,
                isBurstLayer = burstLayer,
            )
        }
    }

    val checkPath = remember { Path() }
    val segmentPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    val changeDue = if (paymentMethod == PaymentMethod.CASH) (cashReceived - total).coerceAtLeast(0) else 0
    val methodLabel = when (paymentMethod) {
        PaymentMethod.CASH -> strings.payCash
        PaymentMethod.UPI -> strings.payUpi
        PaymentMethod.TAB -> customerName ?: strings.payTab
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(
            modifier = Modifier
                .size(164.dp)
                .graphicsLayer {
                    scaleX = sealSpring.value
                    scaleY = sealSpring.value
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(164.dp)) {
                val p = timeline.value
                val cx = size.width / 2f
                val cy = size.height / 2f
                val sealR = 40.dp.toPx()

                val sparkPrimary = if (colors.isDark) Color.White else Color(0xFFF59E0B)
                // Ambient luminous emerald aura behind medallion
                val auraAlpha = ((p - 0.18f) / 0.40f).coerceIn(0f, 1f) * 0.28f
                if (auraAlpha > 0f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to colors.price.copy(alpha = auraAlpha),
                            0.62f to colors.price.copy(alpha = auraAlpha * 0.35f),
                            1.0f to Color.Transparent,
                            center = Offset(cx, cy),
                            radius = size.minDimension * 0.50f,
                        ),
                        radius = size.minDimension * 0.50f,
                        center = Offset(cx, cy),
                    )
                }

                // Layer 1 (0.0 -> 0.54): Inward spiraling energy particles converging into the seal
                if (p < 0.60f) {
                    val swarmT = (p / 0.46f).coerceIn(0f, 1f)
                    val fadeOutT = if (p > 0.38f) 1f - ((p - 0.38f) / 0.22f).coerceIn(0f, 1f) else 1f
                    val enterFade = (p / 0.12f).coerceIn(0f, 1f)
                    val outerMax = size.minDimension * 0.48f
                    sparks.filter { !it.isBurstLayer }.forEach { s ->
                        val eased = 1f - (1f - swarmT) * (1f - swarmT)
                        val r = lerp(outerMax * s.startRadiusFactor, sealR * 0.85f, eased)
                        val theta = s.baseAngleRad + (1f - eased) * s.spinRad
                        val px = cx + cos(theta) * r
                        val py = cy + sin(theta) * r
                        val dotAlpha = enterFade * fadeOutT * if (s.isAccent) 0.92f else 0.82f
                        drawCircle(
                            color = if (s.isAccent) colors.price.copy(alpha = dotAlpha) else sparkPrimary.copy(alpha = dotAlpha),
                            radius = s.radiusDp.dp.toPx() * lerp(1.1f, 0.55f, eased),
                            center = Offset(px, py),
                        )
                    }
                }

                // Layer 2 (0.34 -> 1.0): Celebratory micro-sparkle burst blooming outward when seal locks in
                if (p > 0.34f) {
                    val burstT = ((p - 0.34f) / 0.66f).coerceIn(0f, 1f)
                    val eased = 1f - (1f - burstT) * (1f - burstT) * (1f - burstT)
                    val burstFade = if (burstT > 0.45f) 1f - ((burstT - 0.45f) / 0.55f).coerceIn(0f, 1f) else 1f
                    val maxOrbit = size.minDimension * 0.49f
                    sparks.filter { it.isBurstLayer }.forEach { s ->
                        val r = lerp(sealR * 0.88f, maxOrbit * (0.48f + s.outRadiusFactor * 0.52f), eased)
                        val theta = s.baseAngleRad + eased * 0.25f * if (s.spinRad > 0f) 1f else -1f
                        val px = cx + cos(theta) * r
                        val py = cy + sin(theta) * r + burstT * burstT * 6.dp.toPx()
                        val dotAlpha = burstFade * if (s.isAccent) 0.90f else 0.85f
                        drawCircle(
                            color = if (s.isAccent) colors.price.copy(alpha = dotAlpha) else sparkPrimary.copy(alpha = dotAlpha),
                            radius = s.radiusDp.dp.toPx() * lerp(1.15f, 0.35f, eased),
                            center = Offset(px, py),
                        )
                    }
                }

                // Twin staggered concentric shockwave ripples
                listOf(0.32f to 0.48f, 0.42f to 0.52f).forEach { (startP, spanP) ->
                    if (p > startP) {
                        val rt = ((p - startP) / spanP).coerceIn(0f, 1f)
                        val rRadius = lerp(sealR * 0.92f, size.minDimension * 0.49f, rt)
                        val rAlpha = (1f - rt) * 0.46f
                        drawCircle(
                            color = colors.price.copy(alpha = rAlpha),
                            radius = rRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = lerp(2.6.dp.toPx(), 0.5.dp.toPx(), rt)),
                        )
                    }
                }

                // Rich emerald center seal medallion + crisp bright ring sweep (high contrast in Light & Dark)
                val discT = ((p - 0.28f) / 0.24f).coerceIn(0f, 1f)
                if (discT > 0f) {
                    drawCircle(
                        color = colors.price.copy(alpha = discT * if (colors.isDark) 0.92f else 1f),
                        radius = sealR * lerp(0.65f, 1f, discT),
                        center = Offset(cx, cy),
                    )
                }

                val ringT = ((p - 0.32f) / 0.34f).coerceIn(0f, 1f)
                if (ringT > 0f) {
                    drawArc(
                        color = colors.price,
                        startAngle = -90f,
                        sweepAngle = 360f * ringT,
                        useCenter = false,
                        topLeft = Offset(cx - sealR, cy - sealR),
                        size = Size(sealR * 2f, sealR * 2f),
                        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                // Smooth path-trimmed crisp pure-white checkmark
                val checkT = ((p - 0.48f) / 0.34f).coerceIn(0f, 1f)
                if (checkT > 0f) {
                    checkPath.reset()
                    checkPath.moveTo(cx - 15.dp.toPx(), cy + 1.5.dp.toPx())
                    checkPath.lineTo(cx - 4.dp.toPx(), cy + 12.5.dp.toPx())
                    checkPath.lineTo(cx + 16.5.dp.toPx(), cy - 10.5.dp.toPx())
                    pathMeasure.setPath(checkPath, false)
                    segmentPath.reset()
                    pathMeasure.getSegment(0f, pathMeasure.length * checkT, segmentPath, true)
                    drawPath(
                        path = segmentPath,
                        color = Color.White,
                        style = Stroke(
                            width = 3.4.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }
        }

        Column(
            modifier = Modifier.graphicsLayer {
                alpha = receiptCardReveal.value
                translationY = (1f - receiptCardReveal.value) * 14f
            },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppBadge(
                text = "PAID · $methodLabel".uppercase(),
                color = if (colors.isDark) Color.Black else colors.priceSoft,
                textColor = colors.price,
                glassBorder = colors.isDark,
            )
            AppText(text = strings.saleRecorded, style = AppTheme.typography.title)
        }

        AppSettingsGroup(
            modifier = Modifier.graphicsLayer {
                alpha = receiptCardReveal.value
                scaleX = lerp(0.95f, 1f, receiptCardReveal.value)
                scaleY = lerp(0.95f, 1f, receiptCardReveal.value)
                translationY = (1f - receiptCardReveal.value) * 18f
            },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    AppText(text = strings.total, style = AppTheme.typography.bodyBold)
                    AppText(
                        text = "$itemCount ${if (itemCount == 1) strings.itemSingular else strings.itemPlural}",
                        style = AppTheme.typography.label,
                        color = colors.inkMuted,
                    )
                }
                AppText(
                    text = "₹$rolledTotal",
                    style = AppTheme.typography.kpiHero.copy(fontSize = 30.sp),
                    color = colors.price,
                )
            }
            if (changeDue > 0) {
                AppSettingsDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.priceSoft)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppText(
                        text = strings.changeToReturn,
                        style = AppTheme.typography.bodyBold,
                        color = colors.price,
                    )
                    AppText(
                        text = "₹$changeDue",
                        style = AppTheme.typography.priceLarge.copy(fontSize = 24.sp),
                        color = colors.price,
                    )
                }
            }
        }

        AppPrimaryButton(
            text = strings.nextCustomer,
            icon = AppIcons.ArrowRight,
            onClick = onDoneReset,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = ctaReveal.value
                    translationY = (1f - ctaReveal.value) * 20f
                },
        )
    }
}
