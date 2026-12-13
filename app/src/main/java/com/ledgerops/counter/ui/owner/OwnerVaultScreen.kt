package com.ledgerops.counter.ui.owner

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ledgerops.counter.core.database.ItemWithVariants
import com.ledgerops.counter.core.database.PaymentMethod
import com.ledgerops.counter.core.database.PricingType
import com.ledgerops.counter.core.database.StockReturnEntity
import com.ledgerops.counter.core.designsystem.AppBadge
import com.ledgerops.counter.core.designsystem.AppIcon
import com.ledgerops.counter.core.designsystem.AppIcons
import com.ledgerops.counter.core.designsystem.AppLanguage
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
import com.ledgerops.counter.core.designsystem.ThemePreference
import com.ledgerops.counter.core.designsystem.appGlassSurface
import com.ledgerops.counter.ui.ActiveSheet
import com.ledgerops.counter.ui.OwnerSubTab
import com.ledgerops.counter.ui.StoreUiState
import com.ledgerops.counter.ui.counter.ProductFullBleedArt
import java.io.File

private enum class CreditorsGroup { SUPPLIERS, CUSTOMERS }

@Composable
fun OwnerVaultScreen(
    topInsetPadding: Dp,
    bottomInsetPadding: Dp,
    state: StoreUiState,
    onRequestBiometricUnlock: () -> Unit,
    onTogglePinPad: (Boolean) -> Unit,
    onPinKey: (String) -> Unit,
    onSelectSubTab: (OwnerSubTab) -> Unit,
    onOpenSnapReturn: () -> Unit,
    onToggleReturnCredited: (StockReturnEntity) -> Unit,
    onOpenAddCreditor: () -> Unit,
    onOpenAddCustomer: () -> Unit,
    onOpenLedgerAdjust: (isSupplier: Boolean, id: String, name: String, currentBalance: Int) -> Unit,
    onOpenAddEditItem: (ItemWithVariants?) -> Unit,
    onAddShelf: (String) -> Unit,
    onMoveShelf: (index: Int, delta: Int) -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetSound: (Boolean) -> Unit,
    onOpenGlassSettings: () -> Unit,
    onPopulateMockData: () -> Unit,
    onChangePin: (String) -> Unit,
    onSaveSyncConfig: (storeCode: String, url: String, key: String) -> Unit,
    onSyncNow: () -> Unit,
    onScrollBackwardChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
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
        AnimatedContent(
            targetState = state.ownerUnlocked,
            transitionSpec = {
                (fadeIn() + scaleIn(initialScale = 0.96f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.98f))
            },
            label = "ownerLockGate",
        ) { unlocked ->
            if (!unlocked) {
                OwnerVaultLockGate(
                    showPinPad = state.showPinPad,
                    pinInput = state.pinInput,
                    pinWrongError = state.pinWrongError,
                    onRequestBiometricUnlock = onRequestBiometricUnlock,
                    onTogglePinPad = onTogglePinPad,
                    onPinKey = onPinKey,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(26.dp)) {
                    GlidingSegmentedTabs(
                        items = listOf(
                            OwnerSubTab.RETURNS to strings.ownerReturnsTab,
                            OwnerSubTab.CREDITORS to strings.ownerCreditorsTab,
                            OwnerSubTab.SHOP_DAILY to strings.ownerShopTab,
                        ),
                        selected = state.ownerSubTab,
                        onSelect = onSelectSubTab,
                    )

                    DirectionalTabContent(targetState = state.ownerSubTab) { subTab ->
                        when (subTab) {
                            OwnerSubTab.RETURNS -> ReturnsSection(
                                state = state,
                                onOpenSnapReturn = onOpenSnapReturn,
                                onToggleReturnCredited = onToggleReturnCredited,
                            )

                            OwnerSubTab.CREDITORS -> CreditorsSection(
                                state = state,
                                onOpenAddCreditor = onOpenAddCreditor,
                                onOpenAddCustomer = onOpenAddCustomer,
                                onOpenLedgerAdjust = onOpenLedgerAdjust,
                            )

                            OwnerSubTab.SHOP_DAILY -> ShopDailySection(
                                state = state,
                                onOpenAddEditItem = onOpenAddEditItem,
                                onAddShelf = onAddShelf,
                                onMoveShelf = onMoveShelf,
                                onSetTheme = onSetTheme,
                                onSetLanguage = onSetLanguage,
                                onSetSound = onSetSound,
                                onOpenGlassSettings = onOpenGlassSettings,
                                onPopulateMockData = onPopulateMockData,
                                onChangePin = onChangePin,
                                onSaveSyncConfig = onSaveSyncConfig,
                                onSyncNow = onSyncNow,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerVaultLockGate(
    showPinPad: Boolean,
    pinInput: String,
    pinWrongError: Boolean,
    onRequestBiometricUnlock: () -> Unit,
    onTogglePinPad: (Boolean) -> Unit,
    onPinKey: (String) -> Unit,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    val pinShake = remember { Animatable(0f) }
    val pulse = rememberInfiniteTransition(label = "vaultPulse")
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
        label = "vaultGlow",
    )

    LaunchedEffect(pinWrongError) {
        if (pinWrongError) {
            listOf(-16f, 16f, -12f, 12f, -6f, 6f, 0f).forEach { target ->
                pinShake.animateTo(target, tween(42))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .appGlassSurface(shape = RoundedCornerShape(24.dp))
            .animateContentSize(spring(dampingRatio = 0.84f, stiffness = 360f))
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(
            modifier = Modifier.size(96.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to colors.price.copy(alpha = glowAlpha),
                        1.0f to Color.Transparent,
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.minDimension * 0.50f,
                    ),
                )
            }
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .appGlassSurface(shape = CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    imageVector = if (showPinPad) AppIcons.Lock else AppIcons.Fingerprint,
                    tint = colors.ink,
                    size = 28.dp,
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppText(
                text = if (showPinPad) strings.enterOwnerPin else strings.ownerVaultTitle,
                style = AppTheme.typography.title,
                textAlign = TextAlign.Center,
            )
            AppText(
                text = strings.ownerVaultSub,
                style = AppTheme.typography.body,
                color = colors.inkMuted,
                textAlign = TextAlign.Center,
            )
        }

        if (!showPinPad) {
            Spacer(Modifier.height(4.dp))
            AppPrimaryButton(
                text = strings.tapFingerprint,
                icon = AppIcons.Fingerprint,
                onClick = onRequestBiometricUnlock,
                modifier = Modifier.fillMaxWidth(),
            )
            AppTonalPill(
                text = strings.usePin,
                onClick = { onTogglePinPad(true) },
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.graphicsLayer { translationX = pinShake.value },
            ) {
                repeat(4) { idx ->
                    val filled = idx < pinInput.length
                    val dotScale by animateFloatAsState(
                        targetValue = if (filled) 1.20f else 1f,
                        animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
                        label = "pinDotScale",
                    )
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .graphicsLayer {
                                scaleX = dotScale
                                scaleY = dotScale
                            }
                            .clip(CircleShape)
                            .background(if (filled) colors.price else colors.surface)
                            .border(0.75.dp, if (filled) colors.price else colors.cardBorder, CircleShape),
                    )
                }
            }

            if (pinWrongError) {
                AppText(
                    text = strings.wrongPin,
                    style = AppTheme.typography.label,
                    color = colors.danger,
                )
            }

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("C", "0", "⌫"),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { key ->
                            AppPressScaleBox(
                                onClick = { onPinKey(key) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .appGlassSurface(shape = RoundedCornerShape(16.dp)),
                            ) {
                                AppText(
                                    text = key,
                                    style = AppTheme.typography.title.copy(fontSize = 20.sp),
                                    color = if (key == "C" || key == "⌫") colors.inkMuted else colors.ink,
                                )
                            }
                        }
                    }
                }
            }

            AppTonalPill(
                text = strings.tapFingerprint,
                icon = AppIcons.Fingerprint,
                onClick = {
                    onTogglePinPad(false)
                    onRequestBiometricUnlock()
                },
            )
        }
    }
}

@Composable
private fun ReturnsSection(
    state: StoreUiState,
    onOpenSnapReturn: () -> Unit,
    onToggleReturnCredited: (StockReturnEntity) -> Unit,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        AppPrimaryButton(
            text = strings.snapStockReturn,
            icon = AppIcons.Camera,
            onClick = onOpenSnapReturn,
            modifier = Modifier.fillMaxWidth(),
        )

        if (state.stockReturns.isEmpty()) {
            EmptyLedgerBox("No stock returns logged yet.")
        } else {
            AppSettingsGroup(title = strings.returnsTitle.uppercase()) {
                state.stockReturns.forEachIndexed { idx, ret ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .appGlassSurface(shape = RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (ret.photoPath.isNotBlank()) {
                                AsyncImage(
                                    model = File(ret.photoPath),
                                    contentDescription = ret.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                AppIcon(imageVector = AppIcons.Camera, tint = colors.inkMuted, size = 20.dp)
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            AppText(text = ret.label, style = AppTheme.typography.bodyBold, maxLines = 1)
                            AppText(
                                text = "${ret.supplierName} · ${ret.reason}",
                                style = AppTheme.typography.label,
                                color = colors.inkMuted,
                                maxLines = 1,
                            )
                            AppText(
                                text = "₹${ret.approxValue}",
                                style = AppTheme.typography.priceTabular,
                                color = colors.secondary,
                            )
                        }

                        AppTonalPill(
                            text = if (ret.credited) strings.statusCredited else strings.markCredited,
                            icon = if (ret.credited) AppIcons.Check else null,
                            onClick = { onToggleReturnCredited(ret) },
                            containerColor = if (ret.credited) colors.priceSoft else colors.primary,
                            contentColor = if (ret.credited) colors.price else colors.primaryInk,
                        )
                    }
                    if (idx < state.stockReturns.lastIndex) {
                        AppSettingsDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditorsSection(
    state: StoreUiState,
    onOpenAddCreditor: () -> Unit,
    onOpenAddCustomer: () -> Unit,
    onOpenLedgerAdjust: (isSupplier: Boolean, id: String, name: String, currentBalance: Int) -> Unit,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    var group by remember { mutableStateOf(CreditorsGroup.SUPPLIERS) }

    val totalPayable = remember(state.creditors) { state.creditors.sumOf { it.balance } }
    val totalReceivable = remember(state.customers) { state.customers.sumOf { it.balance } }

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        GlidingSegmentedTabs(
            items = listOf(
                CreditorsGroup.SUPPLIERS to "${strings.suppliersWeOwe} (₹$totalPayable)",
                CreditorsGroup.CUSTOMERS to "${strings.customerTabs} (₹$totalReceivable)",
            ),
            selected = group,
            onSelect = { group = it },
        )

        DirectionalTabContent(targetState = group) { activeGroup ->
            when (activeGroup) {
                CreditorsGroup.SUPPLIERS -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppText(text = strings.suppliersWeOwe, style = AppTheme.typography.title.copy(fontSize = 19.sp))
                        AppTonalPill(text = strings.addSupplier, onClick = onOpenAddCreditor)
                    }

                    if (state.creditors.isEmpty()) {
                        EmptyLedgerBox("No suppliers added yet.")
                    } else {
                        AppSettingsGroup {
                            state.creditors.forEachIndexed { idx, creditor ->
                                LedgerPartyRow(
                                    title = creditor.name,
                                    subtitle = creditor.note,
                                    balance = creditor.balance,
                                    balanceColor = if (creditor.balance > 0) colors.danger else colors.price,
                                    actionText = strings.payAmount,
                                    settledText = strings.settled,
                                    onAction = {
                                        onOpenLedgerAdjust(true, creditor.id, creditor.name, creditor.balance)
                                    },
                                )
                                if (idx < state.creditors.lastIndex) {
                                    AppSettingsDivider()
                                }
                            }
                        }
                    }
                }

                CreditorsGroup.CUSTOMERS -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppText(text = strings.customerTabs, style = AppTheme.typography.title.copy(fontSize = 19.sp))
                        AppTonalPill(text = strings.addCustomer, onClick = onOpenAddCustomer)
                    }

                    if (state.customers.isEmpty()) {
                        EmptyLedgerBox("No customer khata accounts yet.")
                    } else {
                        AppSettingsGroup {
                            state.customers.forEachIndexed { idx, customer ->
                                LedgerPartyRow(
                                    title = customer.name,
                                    subtitle = customer.note,
                                    balance = customer.balance,
                                    balanceColor = if (customer.balance > 0) colors.secondary else colors.price,
                                    actionText = strings.collectAmount,
                                    settledText = strings.settled,
                                    onAction = {
                                        onOpenLedgerAdjust(false, customer.id, customer.name, customer.balance)
                                    },
                                )
                                if (idx < state.customers.lastIndex) {
                                    AppSettingsDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopDailySection(
    state: StoreUiState,
    onOpenAddEditItem: (ItemWithVariants?) -> Unit,
    onAddShelf: (String) -> Unit,
    onMoveShelf: (index: Int, delta: Int) -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetSound: (Boolean) -> Unit,
    onOpenGlassSettings: () -> Unit,
    onPopulateMockData: () -> Unit,
    onChangePin: (String) -> Unit,
    onSaveSyncConfig: (storeCode: String, url: String, key: String) -> Unit,
    onSyncNow: () -> Unit,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings

    val cashToday = remember(state.todaySales) {
        state.todaySales.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.totalAmount }
    }
    val upiToday = remember(state.todaySales) {
        state.todaySales.filter { it.paymentMethod == PaymentMethod.UPI }.sumOf { it.totalAmount }
    }
    val profitToday = remember(state.todaySales) {
        state.todaySales.sumOf { (it.totalAmount - it.estimatedCost).coerceAtLeast(0) }
    }
    val totalToday = remember(state.todaySales) {
        state.todaySales.sumOf { it.totalAmount }
    }

    var shelfNameText by remember { mutableStateOf("") }
    var newPinText by remember { mutableStateOf("") }
    var syncCodeText by remember(state.prefs.storeCode) { mutableStateOf(state.prefs.storeCode) }
    var syncUrlText by remember(state.prefs.supabaseUrl) { mutableStateOf(state.prefs.supabaseUrl) }
    var syncKeyText by remember(state.prefs.supabaseAnonKey) { mutableStateOf(state.prefs.supabaseAnonKey) }

    Column(verticalArrangement = Arrangement.spacedBy(26.dp)) {
        // Group 1: Today's Collection Hero Card
        AppSettingsGroup(title = strings.todayTotals.uppercase()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AppText(text = "₹$totalToday", style = AppTheme.typography.kpiHero, color = colors.price)
                AppSettingsDivider(horizontalInset = 0.dp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    KpiFlatStat(label = strings.cashInBox, value = "₹$cashToday")
                    KpiFlatStat(label = strings.upiReceived, value = "₹$upiToday")
                    KpiFlatStat(label = strings.estProfit, value = "₹$profitToday", valueColor = colors.price)
                }
            }
        }

        // Group 2: Shop Catalogue
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppText(
                    text = "${strings.catalogueCountTitle} (${state.items.size})",
                    style = AppTheme.typography.title.copy(fontSize = 20.sp),
                )
            }

            AppPrimaryButton(
                text = strings.addProduct,
                icon = AppIcons.Plus,
                onClick = { onOpenAddEditItem(null) },
                modifier = Modifier.fillMaxWidth(),
            )

            AppSettingsGroup {
                state.items.forEachIndexed { idx, entry ->
                    val item = entry.item
                    val meta = when (item.pricingType) {
                        PricingType.VARIANTS -> "${entry.variants.size} ${strings.sizesTag}"
                        PricingType.LOOSE -> "Loose · ₹${item.sellingPrice}/kg"
                        PricingType.SINGLE -> "₹${item.sellingPrice}"
                    }
                    AppPressScaleBox(
                        onClick = { onOpenAddEditItem(entry) },
                        scaleOnPress = 0.985f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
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
                            ) {
                                ProductFullBleedArt(
                                    photoPath = item.photoPath,
                                    title = item.mainName,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                AppText(text = item.mainName, style = AppTheme.typography.bodyBold, maxLines = 1)
                                if (item.altNames.isNotBlank()) {
                                    AppText(
                                        text = item.altNames,
                                        style = AppTheme.typography.label,
                                        color = colors.inkMuted,
                                        maxLines = 1,
                                    )
                                }
                            }
                            AppText(text = meta, style = AppTheme.typography.priceTabular, color = colors.price)
                        }
                    }
                    if (idx < state.items.lastIndex) {
                        AppSettingsDivider()
                    }
                }
            }
        }

        // Group 3: Shelf Layout
        AppSettingsGroup(title = strings.shelfOrder.uppercase()) {
            state.shelves.forEachIndexed { idx, shelf ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppText(
                        text = if (state.prefs.language == AppLanguage.PA) shelf.namePa else shelf.nameEn,
                        style = AppTheme.typography.bodyBold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppPressScaleBox(
                            onClick = { onMoveShelf(idx, -1) },
                            modifier = Modifier
                                .size(34.dp)
                                .appGlassSurface(shape = CircleShape),
                        ) {
                            AppIcon(imageVector = AppIcons.ChevronUp, tint = colors.ink, size = 16.dp)
                        }
                        AppPressScaleBox(
                            onClick = { onMoveShelf(idx, 1) },
                            modifier = Modifier
                                .size(34.dp)
                                .appGlassSurface(shape = CircleShape),
                        ) {
                            AppIcon(imageVector = AppIcons.ChevronDown, tint = colors.ink, size = 16.dp)
                        }
                    }
                }
                AppSettingsDivider()
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppTextField(
                    value = shelfNameText,
                    onValueChange = { shelfNameText = it },
                    placeholder = strings.shelfNameHint,
                    modifier = Modifier.weight(1f),
                )
                AppTonalPill(
                    text = strings.addShelf,
                    onClick = {
                        if (shelfNameText.isNotBlank()) {
                            onAddShelf(shelfNameText)
                            shelfNameText = ""
                        }
                    },
                )
            }
        }

        // Group 4: Appearance & Utilities
        AppSettingsGroup(title = strings.displayPrefs.uppercase()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlidingSegmentedTabs(
                    items = listOf(
                        ThemePreference.SYSTEM to strings.themeSystem,
                        ThemePreference.LIGHT to strings.themeLight,
                        ThemePreference.DARK to strings.themeDark,
                    ),
                    selected = state.prefs.theme,
                    onSelect = onSetTheme,
                )
                GlidingSegmentedTabs(
                    items = listOf(
                        AppLanguage.EN to strings.langEnglish,
                        AppLanguage.PA to strings.langPunjabi,
                    ),
                    selected = state.prefs.language,
                    onSelect = onSetLanguage,
                )
            }
            AppSettingsDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppText(text = strings.soundFeedback, style = AppTheme.typography.bodyBold)
                AppTonalPill(
                    text = if (state.prefs.soundEnabled) "ON" else "OFF",
                    onClick = { onSetSound(!state.prefs.soundEnabled) },
                    containerColor = if (state.prefs.soundEnabled) colors.primary else colors.surface,
                    contentColor = if (state.prefs.soundEnabled) colors.primaryInk else colors.ink,
                )
            }
            AppSettingsDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppText(text = strings.glassTitle, style = AppTheme.typography.bodyBold)
                AppTonalPill(
                    text = "Tune Bar",
                    icon = AppIcons.Droplet,
                    onClick = onOpenGlassSettings,
                )
            }
            AppSettingsDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppText(text = "Mock Store Data", style = AppTheme.typography.bodyBold)
                AppTonalPill(
                    text = "Load Demo Pack",
                    icon = AppIcons.Plus,
                    onClick = onPopulateMockData,
                )
            }
        }

        // Group 5: Security & Sync
        AppSettingsGroup(title = "SECURITY & CLOUD SYNC") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppText(text = strings.changePin, style = AppTheme.typography.bodyBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    AppTextField(
                        value = newPinText,
                        onValueChange = { if (it.length <= 4) newPinText = it.filter { c -> c.isDigit() } },
                        placeholder = strings.newPinHint,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    AppTonalPill(
                        text = strings.savePin,
                        enabled = newPinText.length == 4,
                        onClick = {
                            onChangePin(newPinText)
                            newPinText = ""
                        },
                    )
                }
            }
            AppSettingsDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppText(text = strings.syncSettingsTitle, style = AppTheme.typography.bodyBold)
                    AppBadge(
                        text = "${state.pendingSyncCount} queued",
                        color = colors.surface,
                        textColor = colors.inkMuted,
                    )
                }
                AppTextField(
                    value = syncCodeText,
                    onValueChange = { syncCodeText = it },
                    placeholder = strings.storeCodeHint,
                )
                AppTextField(
                    value = syncUrlText,
                    onValueChange = { syncUrlText = it },
                    placeholder = "Supabase URL (https://xxx.supabase.co)",
                )
                AppTextField(
                    value = syncKeyText,
                    onValueChange = { syncKeyText = it },
                    placeholder = "Supabase Anon Key",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppPrimaryButton(
                        text = strings.save,
                        onClick = { onSaveSyncConfig(syncCodeText, syncUrlText, syncKeyText) },
                        height = 44.dp,
                        modifier = Modifier.weight(1f),
                    )
                    AppTonalPill(
                        text = strings.syncNow,
                        onClick = onSyncNow,
                        modifier = Modifier.height(44.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiFlatStat(label: String, value: String, valueColor: Color = AppTheme.colors.ink) {
    val colors = AppTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AppText(text = label, style = AppTheme.typography.label, color = colors.inkMuted, maxLines = 1)
        AppText(text = value, style = AppTheme.typography.priceTabular, color = valueColor, maxLines = 1)
    }
}

@Composable
private fun LedgerPartyRow(
    title: String,
    subtitle: String,
    balance: Int,
    balanceColor: Color,
    actionText: String,
    settledText: String,
    onAction: () -> Unit,
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            AppText(text = title, style = AppTheme.typography.bodyBold, maxLines = 1)
            if (subtitle.isNotBlank()) {
                AppText(text = subtitle, style = AppTheme.typography.label, color = colors.inkMuted, maxLines = 1)
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppText(text = "₹$balance", style = AppTheme.typography.priceCard, color = balanceColor)
            if (balance > 0) {
                AppTonalPill(text = actionText, onClick = onAction)
            } else {
                AppText(text = settledText, style = AppTheme.typography.label, color = colors.price)
            }
        }
    }
}

@Composable
private fun EmptyLedgerBox(message: String) {
    val colors = AppTheme.colors
    AppSettingsGroup {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            AppText(text = message, style = AppTheme.typography.body, color = colors.inkMuted)
        }
    }
}

@Composable
fun SnapReturnSheet(
    sheet: ActiveSheet.SnapReturn?,
    onUpdate: ((ActiveSheet.SnapReturn) -> ActiveSheet.SnapReturn) -> Unit,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onSave: (photoPath: String, label: String, supplier: String, reason: String, value: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AppSheetOverlay(visible = sheet != null, onDismiss = onDismiss) {
        if (sheet == null) return@AppSheetOverlay
        val colors = AppTheme.colors
        val strings = AppTheme.strings

        AppSheetHeader(title = strings.logReturnTitle, closeLabel = strings.close, onClose = onDismiss)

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
                listOf(strings.reasonDamaged, strings.reasonExpired, strings.reasonWrongItem).forEach { reason ->
                    val active = sheet.reason == reason
                    AppPressScaleBox(
                        onClick = { onUpdate { it.copy(reason = reason) } },
                        modifier = Modifier
                            .appGlassSurface(
                                shape = CircleShape,
                                fillColor = if (active) colors.primary else colors.surface,
                            )
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        AppText(
                            text = reason,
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
            AppTextField(
                value = sheet.supplier,
                onValueChange = { txt -> onUpdate { it.copy(supplier = txt) } },
                placeholder = strings.supplierPlaceholder,
            )
            AppTextField(
                value = sheet.valueText,
                onValueChange = { txt -> onUpdate { it.copy(valueText = txt.filter { c -> c.isDigit() }) } },
                placeholder = strings.returnValuePlaceholder,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            AppPrimaryButton(
                text = strings.saveReturn,
                onClick = {
                    onSave(
                        sheet.photoPath,
                        sheet.label,
                        sheet.supplier,
                        sheet.reason,
                        sheet.valueText.toIntOrNull() ?: 0,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun AddLedgerPartySheet(
    visible: Boolean,
    title: String,
    nameHint: String,
    onSave: (name: String, note: String, balance: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AppSheetOverlay(visible = visible, onDismiss = onDismiss) {
        val strings = AppTheme.strings
        var name by remember(visible) { mutableStateOf("") }
        var note by remember(visible) { mutableStateOf("") }
        var balText by remember(visible) { mutableStateOf("") }

        AppSheetHeader(title = title, closeLabel = strings.close, onClose = onDismiss)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            AppTextField(value = name, onValueChange = { name = it }, placeholder = nameHint)
            AppTextField(value = note, onValueChange = { note = it }, placeholder = "Note / Phone / Street")
            AppTextField(
                value = balText,
                onValueChange = { balText = it.filter { c -> c.isDigit() } },
                placeholder = "Opening Balance (₹)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            AppPrimaryButton(
                text = strings.save,
                enabled = name.isNotBlank(),
                onClick = { onSave(name, note, balText.toIntOrNull() ?: 0) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun LedgerAdjustSheet(
    sheet: ActiveSheet.LedgerAdjust?,
    onConfirm: (isSupplier: Boolean, id: String, amount: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AppSheetOverlay(visible = sheet != null, onDismiss = onDismiss) {
        if (sheet == null) return@AppSheetOverlay
        val colors = AppTheme.colors
        val strings = AppTheme.strings
        var amountText by remember(sheet.id) { mutableStateOf(sheet.currentBalance.toString()) }

        AppSheetHeader(
            title = sheet.name,
            subtitle = if (sheet.isSupplier) "Pay Supplier Balance (Due ₹${sheet.currentBalance})" else "Collect Customer Khata (Due ₹${sheet.currentBalance})",
            closeLabel = strings.close,
            onClose = onDismiss,
        )

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(100, 500, sheet.currentBalance).distinct().filter { it > 0 }.forEach { preset ->
                    AppPressScaleBox(
                        onClick = { amountText = preset.toString() },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .appGlassSurface(shape = CircleShape),
                    ) {
                        AppText(
                            text = if (preset == sheet.currentBalance) "Full ₹$preset" else "₹$preset",
                            style = AppTheme.typography.priceTabular,
                        )
                    }
                }
            }

            AppTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                placeholder = "Enter amount (₹)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )

            val parsed = amountText.toIntOrNull()?.coerceAtLeast(1) ?: 0
            AppPrimaryButton(
                text = if (sheet.isSupplier) "${strings.payAmount} ₹$parsed" else "${strings.collectAmount} ₹$parsed",
                enabled = parsed > 0,
                onClick = { onConfirm(sheet.isSupplier, sheet.id, parsed) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
