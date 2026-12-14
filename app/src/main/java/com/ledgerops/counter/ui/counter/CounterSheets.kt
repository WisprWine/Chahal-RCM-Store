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
import androidx.compose.ui.graphics.PathEffect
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
import com.ledgerops.counter.core.designsystem.LocalAppFeedback
import com.ledgerops.counter.core.designsystem.RollingCounterText
import com.ledgerops.counter.core.designsystem.appGlassSurface
import com.ledgerops.counter.core.designsystem.directionalSlideTransform
import com.ledgerops.counter.ui.ActiveSheet
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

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
                    customerName = customers.firstOrNull { it.id == sheet.selectedCustomerId }?.let {
                        if (it.notebookPage.isNotBlank()) "${it.name} (${it.notebookPage})" else it.name
                    },
                    onDoneReset = onDoneReset,
                )
            } else {
                val feedback = LocalAppFeedback.current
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
                            onClick = {
                                feedback?.tap()
                                itemsExpanded = !itemsExpanded
                            },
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
                                val changePulse = remember { Animatable(1f) }
                                LaunchedEffect(sheet.cashReceived, basketTotal) {
                                    changePulse.snapTo(1.035f)
                                    changePulse.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 420f))
                                }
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
                                            RollingCounterText(
                                                count = abs(diff),
                                                formatter = { if (diff == 0) "₹0" else "₹$it" },
                                                style = AppTheme.typography.priceLarge.copy(fontSize = 26.sp),
                                                color = if (diff >= 0) colors.price else colors.danger,
                                                modifier = Modifier.graphicsLayer {
                                                    scaleX = changePulse.value
                                                    scaleY = changePulse.value
                                                },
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
                                                    feedback?.tap()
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
                                            onClick = {
                                                feedback?.tap()
                                                customCashOpen = !customCashOpen
                                            },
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
                                                text = "Instant transfer",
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
                                var khataQuery by remember(customers.size) { mutableStateOf("") }
                                val filteredCustomers = remember(customers, khataQuery) {
                                    val kq = khataQuery.trim().lowercase()
                                    if (kq.isBlank()) customers
                                    else customers.filter {
                                        it.name.lowercase().contains(kq) ||
                                            it.notebookPage.lowercase().contains(kq) ||
                                            it.note.lowercase().contains(kq)
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (customers.size > 3) {
                                        AppTextField(
                                            value = khataQuery,
                                            onValueChange = { khataQuery = it },
                                            placeholder = strings.searchLedgerHint,
                                            leadingIcon = AppIcons.Search,
                                        )
                                    }
                                    AppSettingsGroup {
                                        if (filteredCustomers.isEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 20.dp, vertical = 22.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                AppText(
                                                    text = if (customers.isEmpty()) "No khata customers added yet." else strings.emptySearch,
                                                    style = AppTheme.typography.body,
                                                    color = colors.inkMuted,
                                                )
                                            }
                                        } else {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 220.dp)
                                                    .verticalScroll(rememberScrollState()),
                                            ) {
                                                filteredCustomers.forEachIndexed { idx, customer ->
                                                    val chosen = sheet.selectedCustomerId == customer.id
                                                    val checkScale by animateFloatAsState(
                                                        targetValue = if (chosen) 1f else 0.55f,
                                                        animationSpec = spring(dampingRatio = 0.70f, stiffness = 480f),
                                                        label = "khataCheckScale",
                                                    )
                                                    AppPressScaleBox(
                                                        onClick = {
                                                            feedback?.tap()
                                                            onUpdateSheet { it.copy(selectedCustomerId = customer.id) }
                                                        },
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
                                                                    .size(22.dp)
                                                                    .clip(CircleShape)
                                                                    .background(if (chosen) colors.primary else Color.Transparent)
                                                                    .border(
                                                                        width = if (chosen) 0.dp else 1.2.dp,
                                                                        color = if (chosen) Color.Transparent else colors.cardBorder,
                                                                        shape = CircleShape,
                                                                    ),
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                if (chosen) {
                                                                    AppIcon(
                                                                        imageVector = AppIcons.Check,
                                                                        tint = colors.primaryInk,
                                                                        size = 12.dp,
                                                                        modifier = Modifier.graphicsLayer {
                                                                            scaleX = checkScale
                                                                            scaleY = checkScale
                                                                        },
                                                                    )
                                                                }
                                                            }

                                                            Column(
                                                                modifier = Modifier.weight(1f),
                                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                                            ) {
                                                                Row(
                                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                ) {
                                                                    AppText(
                                                                        text = customer.name,
                                                                        style = AppTheme.typography.bodyBold,
                                                                        color = colors.ink,
                                                                        maxLines = 1,
                                                                    )
                                                                    if (customer.notebookPage.isNotBlank()) {
                                                                        AppBadge(
                                                                            text = customer.notebookPage,
                                                                            color = if (colors.isDark) Color.Black else colors.surfaceSubtle,
                                                                            textColor = colors.inkMuted,
                                                                            glassBorder = true,
                                                                        )
                                                                    }
                                                                }
                                                                if (customer.note.isNotBlank()) {
                                                                    AppText(
                                                                        text = customer.note,
                                                                        style = AppTheme.typography.label,
                                                                        color = colors.inkMuted,
                                                                        maxLines = 1,
                                                                    )
                                                                }
                                                            }

                                                            Column(
                                                                horizontalAlignment = Alignment.End,
                                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                                            ) {
                                                                AppText(
                                                                    text = if (customer.balance > 0) "₹${customer.balance}" else strings.settled,
                                                                    style = AppTheme.typography.priceTabular,
                                                                    color = if (customer.balance > 0) colors.secondary else colors.price,
                                                                )
                                                                AnimatedVisibility(
                                                                    visible = chosen && basketTotal > 0,
                                                                    enter = fadeIn(tween(160)) + expandVertically(tween(160)),
                                                                    exit = fadeOut(tween(110)) + shrinkVertically(tween(110)),
                                                                ) {
                                                                    AppText(
                                                                        text = "→ ₹${customer.balance + basketTotal}",
                                                                        style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                                                                        color = colors.inkMuted,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                    if (idx < filteredCustomers.lastIndex) {
                                                        AppSettingsDivider()
                                                    }
                                                }
                                            }
                                        }

                                        AppSettingsDivider(horizontalInset = 0.dp)

                                        AppPressScaleBox(
                                            onClick = onOpenAddCustomer,
                                            scaleOnPress = 0.985f,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 18.dp, vertical = 14.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                AppText(
                                                    text = strings.addCustomer,
                                                    style = AppTheme.typography.bodyBold,
                                                    color = colors.ink,
                                                )
                                                AppIcon(imageVector = AppIcons.Plus, tint = colors.inkMuted, size = 16.dp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    AppPrimaryButton(
                        text = "${strings.completeSale}  ₹$animatedTotal",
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

private data class CompletionParticle(
    val isInward: Boolean,
    val startXFrac: Float,
    val startYFrac: Float,
    val burstAngle: Float,
    val burstSpeedX: Float,
    val burstSpeedY: Float,
    val swirlRad: Float,
    val radiusDp: Float,
    val peakAlpha: Float,
    val delayFrac: Float,
    val driftUpDp: Float,
    val twinkleFreq: Float,
)

/**
 * Pure-white micro-particle Sale Completion choreography:
 * - Zero multi-color rings, zero gold/green rotating lines, zero neon blobs.
 * - Act 1: 110 pure-white micro-particles rise & swirl organically into the center focal point.
 * - Act 2: Crisp monochrome sculptural seal pops cleanly + optically balanced checkmark draws smoothly
 *   as 170 pure-white micro-particles radiate softly across the sheet with slow air-drag float.
 * - Act 3: Thermal counter receipt unfurls with live rolling ₹ total, diagonal crystal sheen,
 *   and unmistakable cash change highlight.
 */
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
    val sealScale = remember { Animatable(0.55f) }
    val ticketUnfurl = remember { Animatable(0f) }
    val sheenSweep = remember { Animatable(-0.4f) }
    val ctaReveal = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        timeline.animateTo(1f, tween(durationMillis = 1650, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(280L)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        sealScale.animateTo(1.08f, spring(dampingRatio = 0.56f, stiffness = 440f))
        sealScale.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 360f))
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(340L)
        ticketUnfurl.animateTo(1f, spring(dampingRatio = 0.84f, stiffness = 300f))
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(560L)
        sheenSweep.animateTo(1.5f, tween(durationMillis = 720, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(440L)
        ctaReveal.animateTo(1f, spring(dampingRatio = 0.84f, stiffness = 320f))
    }

    val rolledTotal by animateIntAsState(
        targetValue = total,
        animationSpec = tween(durationMillis = 640, easing = FastOutSlowInEasing),
        label = "receiptTotalCountUp",
    )

    val particles = remember {
        val rng = Random(System.nanoTime())
        List(280) { idx ->
            val inward = idx < 110
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            CompletionParticle(
                isInward = inward,
                startXFrac = 0.14f + rng.nextFloat() * 0.72f,
                startYFrac = 0.78f + rng.nextFloat() * 0.34f,
                burstAngle = angle,
                burstSpeedX = 0.18f + rng.nextFloat() * 0.36f,
                burstSpeedY = 0.16f + rng.nextFloat() * 0.34f,
                swirlRad = (1.1f + rng.nextFloat() * 1.9f) * if (rng.nextBoolean()) 1f else -1f,
                radiusDp = if (inward) 0.42f + rng.nextFloat() * 0.90f else 0.45f + rng.nextFloat() * 1.15f,
                peakAlpha = 0.38f + rng.nextFloat() * 0.60f,
                delayFrac = if (inward) rng.nextFloat() * 0.10f else rng.nextFloat() * 0.08f,
                driftUpDp = 10f + rng.nextFloat() * 24f,
                twinkleFreq = 7f + rng.nextFloat() * 9f,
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

    val particleTint = if (colors.isDark) Color.White else Color(0xFF141413)
    val sealDiscColor = if (colors.isDark) Color.White else Color(0xFF141413)
    val checkInkColor = if (colors.isDark) Color(0xFF08080A) else Color.White

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Act 1 & 2: Full-width pure-white micro-particle field + crisp monochrome seal
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                val p = timeline.value
                val cx = size.width / 2f
                val cy = size.height / 2f
                val sealR = 37.dp.toPx() * sealScale.value

                // Phase 1 (0.0 -> 0.34): 110 pure-white micro-particles rising & swirling into the center
                if (p < 0.38f) {
                    particles.forEach { pt ->
                        if (!pt.isInward) return@forEach
                        val local = ((p - pt.delayFrac) / 0.28f).coerceIn(0f, 1f)
                        if (local > 0f && local < 1f) {
                            val ease = 1f - (1f - local).pow(3)
                            val sx = size.width * pt.startXFrac
                            val sy = size.height * pt.startYFrac
                            val swirlAmp = (1f - ease) * sin(local * PI.toFloat()) * 32.dp.toPx()
                            val angle = pt.burstAngle + local * pt.swirlRad
                            val x = lerp(sx, cx, ease) + cos(angle) * swirlAmp
                            val y = lerp(sy, cy, ease) + sin(angle) * swirlAmp * 0.55f
                            val fadeIn = (local / 0.16f).coerceIn(0f, 1f)
                            val fadeOut = if (local > 0.72f) 1f - ((local - 0.72f) / 0.28f) else 1f
                            drawCircle(
                                color = particleTint.copy(alpha = pt.peakAlpha * fadeIn * fadeOut),
                                radius = pt.radiusDp.dp.toPx() * lerp(1.1f, 0.55f, ease),
                                center = Offset(x, y),
                            )
                        }
                    }
                }

                // Phase 2 (0.20 -> 1.0): 170 pure-white micro-particles drifting radially outward with silky drag
                if (p > 0.18f) {
                    particles.forEach { pt ->
                        if (pt.isInward) return@forEach
                        val local = ((p - 0.20f - pt.delayFrac) / 0.76f).coerceIn(0f, 1f)
                        if (local > 0f && local < 1f) {
                            val ease = 1f - (1f - local).pow(3)
                            val rx = size.width * pt.burstSpeedX * ease
                            val ry = size.height * pt.burstSpeedY * ease
                            val theta = pt.burstAngle + ease * 0.24f * if (pt.swirlRad > 0f) 1f else -1f
                            val gx = cx + cos(theta) * rx
                            val gy = cy + sin(theta) * ry - pt.driftUpDp.dp.toPx() * local * local
                            val fadeIn = (local / 0.08f).coerceIn(0f, 1f)
                            val fadeOut = if (local > 0.42f) 1f - ((local - 0.42f) / 0.58f).pow(1.4f) else 1f
                            val twinkle = 0.65f + 0.35f * sin(local * pt.twinkleFreq + pt.burstAngle)
                            val a = (pt.peakAlpha * fadeIn * fadeOut * twinkle).coerceIn(0f, 1f)
                            if (a > 0.01f) {
                                drawCircle(
                                    color = particleTint.copy(alpha = a),
                                    radius = pt.radiusDp.dp.toPx() * lerp(1.15f, 0.35f, ease),
                                    center = Offset(gx, gy),
                                )
                            }
                        }
                    }
                }

                // Single whisper-clean pure-white optical ripple expanding once on seal confirmation
                if (p > 0.20f) {
                    val rt = ((p - 0.20f) / 0.44f).coerceIn(0f, 1f)
                    val ease = 1f - (1f - rt).pow(2)
                    val rr = lerp(sealR * 0.96f, size.minDimension * 0.48f, ease)
                    drawCircle(
                        color = particleTint.copy(alpha = (1f - rt) * 0.32f),
                        radius = rr,
                        center = Offset(cx, cy),
                        style = Stroke(width = lerp(1.6.dp.toPx(), 0.4.dp.toPx(), rt)),
                    )
                }

                // Sculptural monochrome confirmation medallion (crisp, zero multi-color clutter)
                val discT = ((p - 0.16f) / 0.18f).coerceIn(0f, 1f)
                if (discT > 0f) {
                    drawCircle(
                        color = sealDiscColor.copy(alpha = discT),
                        radius = sealR,
                        center = Offset(cx, cy),
                    )
                }

                // Optically balanced, rounded checkmark smoothly tracing inside the medallion
                val checkT = ((p - 0.26f) / 0.26f).coerceIn(0f, 1f)
                if (checkT > 0f) {
                    val checkEase = 1f - (1f - checkT).pow(3)
                    val s = sealScale.value
                    checkPath.rewind()
                    checkPath.moveTo(cx - 13.5.dp.toPx() * s, cy + 1.0.dp.toPx() * s)
                    checkPath.lineTo(cx - 4.0.dp.toPx() * s, cy + 10.5.dp.toPx() * s)
                    checkPath.lineTo(cx + 14.5.dp.toPx() * s, cy - 9.5.dp.toPx() * s)
                    pathMeasure.setPath(checkPath, false)
                    segmentPath.rewind()
                    pathMeasure.getSegment(0f, pathMeasure.length * checkEase, segmentPath, true)
                    drawPath(
                        path = segmentPath,
                        color = checkInkColor,
                        style = Stroke(
                            width = 3.4.dp.toPx() * s,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }
        }

        // Act 3: Unfurling Thermal Counter Receipt Ticket with glossy sheen & perforated tear line
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val u = ticketUnfurl.value
                    alpha = u.coerceIn(0f, 1f)
                    scaleX = lerp(0.95f, 1f, u)
                    scaleY = lerp(0.88f, 1f, u)
                    translationY = (1f - u) * -16f
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val badgeLabel = if (paymentMethod == PaymentMethod.TAB && customerName != null) {
                customerName
            } else {
                "$methodLabel Payment"
            }
            AppBadge(
                text = badgeLabel.uppercase(),
                color = if (colors.isDark) Color.Black else colors.surface,
                textColor = colors.price,
                glassBorder = true,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .appGlassSurface(shape = RoundedCornerShape(22.dp), elevated = true),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            AppText(text = strings.saleRecorded, style = AppTheme.typography.title.copy(fontSize = 19.sp))
                            AppText(
                                text = "$itemCount ${if (itemCount == 1) strings.itemSingular else strings.itemPlural} saved to Bills",
                                style = AppTheme.typography.label,
                                color = colors.inkMuted,
                            )
                        }
                        AppText(
                            text = "₹$rolledTotal",
                            style = AppTheme.typography.kpiHero.copy(fontSize = 32.sp),
                            color = colors.price,
                        )
                    }

                    // Perforated receipt tear divider
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .padding(horizontal = 16.dp),
                    ) {
                        drawLine(
                            color = colors.surfaceHairline,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
                        )
                    }

                    if (changeDue > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.priceSoft)
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                AppText(
                                    text = strings.changeToReturn.uppercase(),
                                    style = AppTheme.typography.label.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                                    color = colors.price,
                                )
                                AppText(
                                    text = "Received ₹$cashReceived",
                                    style = AppTheme.typography.label,
                                    color = colors.inkMuted,
                                )
                            }
                            AppText(
                                text = "₹$changeDue",
                                style = AppTheme.typography.kpiHero.copy(fontSize = 28.sp),
                                color = colors.price,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppText(
                                text = strings.saleRecordedSub,
                                style = AppTheme.typography.label,
                                color = colors.inkMuted,
                            )
                            AppText(
                                text = "✓ Saved",
                                style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.price,
                            )
                        }
                    }
                }

                // Subtle pure-white diagonal crystal sheen across the receipt ticket
                val s = sheenSweep.value
                if (s in -0.35f..1.45f) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val bandW = size.width * 0.28f
                        val startX = lerp(-bandW, size.width + bandW, s)
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (colors.isDark) 0.12f else 0.28f),
                                    Color.Transparent,
                                ),
                                start = Offset(startX - bandW, 0f),
                                end = Offset(startX + bandW, size.height),
                            ),
                        )
                    }
                }
            }
        }

        // Act 4: Tactile Next Customer pill gliding up into thumb reach
        val heroFeedback = LocalAppFeedback.current
        AppPrimaryButton(
            text = strings.nextCustomer,
            icon = AppIcons.ArrowRight,
            onClick = {
                heroFeedback?.tap()
                onDoneReset()
            },
            height = 56.dp,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = ctaReveal.value.coerceIn(0f, 1f)
                    translationY = (1f - ctaReveal.value) * 20f
                },
        )
    }
}
