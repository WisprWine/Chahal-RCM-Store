package com.ledgerops.counter.ui.owner

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.ledgerops.counter.core.database.CreditorEntity
import com.ledgerops.counter.core.database.CreditorTxnEntity
import com.ledgerops.counter.core.database.CustomerEntity
import com.ledgerops.counter.core.database.ItemWithVariants
import com.ledgerops.counter.core.database.PaymentMethod
import com.ledgerops.counter.core.database.PricingType
import com.ledgerops.counter.core.database.ShelfEntity
import com.ledgerops.counter.core.database.StockReturnEntity
import com.ledgerops.counter.core.database.TabEntryEntity
import com.ledgerops.counter.core.designsystem.AppBadge
import com.ledgerops.counter.core.designsystem.AppIcon
import com.ledgerops.counter.core.designsystem.AppIconCircleButton
import com.ledgerops.counter.core.designsystem.AppIcons
import com.ledgerops.counter.core.designsystem.AppLanguage
import com.ledgerops.counter.core.designsystem.AppPressScaleBox
import com.ledgerops.counter.core.designsystem.AppPrimaryButton
import com.ledgerops.counter.core.designsystem.AppSettingsDivider
import com.ledgerops.counter.core.designsystem.AppSettingsGroup
import com.ledgerops.counter.core.designsystem.AppSettingsNavRow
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
import com.ledgerops.counter.ui.ActiveSheet
import com.ledgerops.counter.ui.OwnerSubTab
import com.ledgerops.counter.ui.StoreUiState
import com.ledgerops.counter.ui.counter.ProductFullBleedArt
import kotlinx.coroutines.flow.distinctUntilChanged
import java.io.File
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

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
    onOpenReturnDetail: (StockReturnEntity) -> Unit,
    onOpenAddCreditor: () -> Unit,
    onOpenAddCustomer: () -> Unit,
    onOpenLedgerAdjust: (isSupplier: Boolean, id: String, name: String, note: String, notebookPage: String, currentBalance: Int) -> Unit,
    onOpenAddEditItem: (ItemWithVariants?) -> Unit,
    onOpenManageShelves: () -> Unit,
    onScrollBackwardChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val strings = AppTheme.strings
    val listState = rememberLazyListState()
    LaunchedEffect(listState) {
        snapshotFlow { listState.canScrollBackward }
            .distinctUntilChanged()
            .collect { onScrollBackwardChange(it) }
    }

    var creditorGroup by remember { mutableStateOf(CreditorsGroup.SUPPLIERS) }
    var ledgerSearch by remember { mutableStateOf("") }
    val dayStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val totalPayable = remember(state.creditors) { state.creditors.sumOf { it.balance } }
    val totalReceivable = remember(state.customers) { state.customers.sumOf { it.balance } }
    val ledgerQuery = ledgerSearch.trim().lowercase()
    val filteredCreditors = remember(state.creditors, ledgerQuery) {
        if (ledgerQuery.isBlank()) state.creditors
        else state.creditors.filter {
            it.name.lowercase().contains(ledgerQuery) ||
                it.notebookPage.lowercase().contains(ledgerQuery) ||
                it.note.lowercase().contains(ledgerQuery)
        }
    }
    val filteredCustomers = remember(state.customers, ledgerQuery) {
        if (ledgerQuery.isBlank()) state.customers
        else state.customers.filter {
            it.name.lowercase().contains(ledgerQuery) ||
                it.notebookPage.lowercase().contains(ledgerQuery) ||
                it.note.lowercase().contains(ledgerQuery)
        }
    }

    val cashToday = remember(state.todaySales) {
        state.todaySales.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.totalAmount }
    }
    val upiToday = remember(state.todaySales) {
        state.todaySales.filter { it.paymentMethod == PaymentMethod.UPI }.sumOf { it.totalAmount }
    }
    val khataGivenToday = remember(state.todaySales) {
        state.todaySales.filter { it.paymentMethod == PaymentMethod.TAB }.sumOf { it.totalAmount }
    }
    val khataCollectedToday = remember(state.tabEntries, dayStart) {
        state.tabEntries.filter { it.createdAt >= dayStart && it.amountDelta < 0 }.sumOf { -it.amountDelta }
    }
    val profitToday = remember(state.todaySales) {
        state.todaySales.sumOf { (it.totalAmount - it.estimatedCost).coerceAtLeast(0) }
    }
    val totalToday = remember(state.todaySales) {
        state.todaySales.sumOf { it.totalAmount }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = topInsetPadding + 14.dp,
            bottom = bottomInsetPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (!state.ownerUnlocked) {
            item(key = "owner_lock_gate", contentType = "lock_gate") {
                OwnerVaultLockGate(
                    showPinPad = state.showPinPad,
                    pinInput = state.pinInput,
                    pinWrongError = state.pinWrongError,
                    onRequestBiometricUnlock = onRequestBiometricUnlock,
                    onTogglePinPad = onTogglePinPad,
                    onPinKey = onPinKey,
                )
            }
        } else {
            item(key = "owner_sub_tabs", contentType = "tabs") {
                GlidingSegmentedTabs(
                    items = listOf(
                        OwnerSubTab.RETURNS to strings.ownerReturnsTab,
                        OwnerSubTab.CREDITORS to strings.ownerCreditorsTab,
                        OwnerSubTab.SHOP_DAILY to strings.ownerShopTab,
                    ),
                    selected = state.ownerSubTab,
                    onSelect = onSelectSubTab,
                )
            }

            when (state.ownerSubTab) {
                OwnerSubTab.RETURNS -> returnsSectionItems(
                    stockReturns = state.stockReturns,
                    onOpenSnapReturn = onOpenSnapReturn,
                    onOpenReturnDetail = onOpenReturnDetail,
                )

                OwnerSubTab.CREDITORS -> creditorsSectionItems(
                    group = creditorGroup,
                    onSelectGroup = {
                        creditorGroup = it
                        ledgerSearch = ""
                    },
                    search = ledgerSearch,
                    onSearchChange = { ledgerSearch = it },
                    totalPayable = totalPayable,
                    totalReceivable = totalReceivable,
                    hasEnoughPartiesForSearch = state.creditors.size > 3 || state.customers.size > 3,
                    creditors = filteredCreditors,
                    allCreditorsEmpty = state.creditors.isEmpty(),
                    customers = filteredCustomers,
                    allCustomersEmpty = state.customers.isEmpty(),
                    onOpenAddCreditor = onOpenAddCreditor,
                    onOpenAddCustomer = onOpenAddCustomer,
                    onOpenLedgerAdjust = onOpenLedgerAdjust,
                )

                OwnerSubTab.SHOP_DAILY -> shopDailySectionItems(
                    todayBillsCount = state.todaySales.size,
                    totalToday = totalToday,
                    cashToday = cashToday,
                    upiToday = upiToday,
                    khataGivenToday = khataGivenToday,
                    khataCollectedToday = khataCollectedToday,
                    profitToday = profitToday,
                    shelvesCount = state.shelves.size,
                    items = state.items,
                    onOpenAddEditItem = onOpenAddEditItem,
                    onOpenManageShelves = onOpenManageShelves,
                )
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
            modifier = Modifier
                .size(66.dp)
                .appGlassSurface(shape = CircleShape, elevated = true),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                imageVector = if (showPinPad) AppIcons.Lock else AppIcons.Fingerprint,
                tint = colors.ink,
                size = 28.dp,
            )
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
                AppText(text = strings.wrongPin, style = AppTheme.typography.label, color = colors.danger)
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

private fun LazyListScope.returnsSectionItems(
    stockReturns: List<StockReturnEntity>,
    onOpenSnapReturn: () -> Unit,
    onOpenReturnDetail: (StockReturnEntity) -> Unit,
) {
    item(key = "ret_snap", contentType = "cta") {
        val strings = AppTheme.strings
        AppPrimaryButton(
            text = strings.snapStockReturn,
            icon = AppIcons.Camera,
            onClick = onOpenSnapReturn,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (stockReturns.isEmpty()) {
        item(key = "ret_empty", contentType = "empty") {
            EmptyLedgerBox("No stock returns logged yet.")
        }
    } else {
        item(key = "ret_hdr", contentType = "header") {
            val colors = AppTheme.colors
            val strings = AppTheme.strings
            AppText(
                text = strings.returnsTitle.uppercase(),
                style = AppTheme.typography.label.copy(letterSpacing = 0.8.sp, fontWeight = FontWeight.SemiBold),
                color = colors.inkMuted,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        items(stockReturns, key = { "ret_${it.id}" }, contentType = { "return_row" }) { ret ->
            val colors = AppTheme.colors
            val strings = AppTheme.strings
            val photoFile = remember(ret.photoPath) {
                ret.photoPath.takeIf { it.isNotBlank() }?.let { File(it) }
            }
            AppSettingsGroup {
                AppPressScaleBox(
                    onClick = { onOpenReturnDetail(ret) },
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
                                .size(48.dp)
                                .appGlassSurface(shape = RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (photoFile != null) {
                                AsyncImage(
                                    model = photoFile,
                                    contentDescription = ret.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                AppIcon(imageVector = AppIcons.Camera, tint = colors.inkMuted, size = 18.dp)
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            AppText(text = ret.label, style = AppTheme.typography.bodyBold, maxLines = 1)
                            AppText(
                                text = "${ret.supplierName}, ${if (ret.credited) strings.statusCredited else strings.statusWaiting}",
                                style = AppTheme.typography.label,
                                color = if (ret.credited) colors.price else colors.inkMuted,
                                maxLines = 1,
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppText(
                                text = "₹${ret.approxValue}",
                                style = AppTheme.typography.priceTabular,
                                color = if (ret.credited) colors.price else colors.secondary,
                            )
                            AppIcon(imageVector = AppIcons.ChevronRight, tint = colors.inkSubtle, size = 15.dp)
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.creditorsSectionItems(
    group: CreditorsGroup,
    onSelectGroup: (CreditorsGroup) -> Unit,
    search: String,
    onSearchChange: (String) -> Unit,
    totalPayable: Int,
    totalReceivable: Int,
    hasEnoughPartiesForSearch: Boolean,
    creditors: List<CreditorEntity>,
    allCreditorsEmpty: Boolean,
    customers: List<CustomerEntity>,
    allCustomersEmpty: Boolean,
    onOpenAddCreditor: () -> Unit,
    onOpenAddCustomer: () -> Unit,
    onOpenLedgerAdjust: (isSupplier: Boolean, id: String, name: String, note: String, notebookPage: String, currentBalance: Int) -> Unit,
) {
    item(key = "cred_tabs", contentType = "tabs") {
        val strings = AppTheme.strings
        GlidingSegmentedTabs(
            items = listOf(
                CreditorsGroup.SUPPLIERS to "${strings.suppliersWeOwe} (₹$totalPayable)",
                CreditorsGroup.CUSTOMERS to "${strings.customerTabs} (₹$totalReceivable)",
            ),
            selected = group,
            onSelect = onSelectGroup,
        )
    }

    if (hasEnoughPartiesForSearch) {
        item(key = "cred_search", contentType = "search") {
            val strings = AppTheme.strings
            AppTextField(
                value = search,
                onValueChange = onSearchChange,
                placeholder = strings.searchLedgerHint,
                leadingIcon = AppIcons.Search,
            )
        }
    }

    when (group) {
        CreditorsGroup.SUPPLIERS -> {
            item(key = "sup_hdr", contentType = "header") {
                val strings = AppTheme.strings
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
            }

            if (creditors.isEmpty()) {
                item(key = "sup_empty", contentType = "empty") {
                    val strings = AppTheme.strings
                    EmptyLedgerBox(if (allCreditorsEmpty) "No suppliers added yet." else strings.emptySearch)
                }
            } else {
                items(creditors, key = { "sup_${it.id}" }, contentType = { "ledger_row" }) { creditor ->
                    val colors = AppTheme.colors
                    val strings = AppTheme.strings
                    AppSettingsGroup {
                        LedgerPartyRow(
                            title = creditor.name,
                            notebookPage = creditor.notebookPage,
                            subtitle = creditor.note,
                            balance = creditor.balance,
                            balanceColor = if (creditor.balance > 0) colors.danger else colors.price,
                            settledText = strings.settled,
                            onClick = {
                                onOpenLedgerAdjust(true, creditor.id, creditor.name, creditor.note, creditor.notebookPage, creditor.balance)
                            },
                        )
                    }
                }
            }
        }

        CreditorsGroup.CUSTOMERS -> {
            item(key = "cust_hdr", contentType = "header") {
                val strings = AppTheme.strings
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
            }

            if (customers.isEmpty()) {
                item(key = "cust_empty", contentType = "empty") {
                    val strings = AppTheme.strings
                    EmptyLedgerBox(if (allCustomersEmpty) "No customer khata accounts yet." else strings.emptySearch)
                }
            } else {
                items(customers, key = { "cust_${it.id}" }, contentType = { "ledger_row" }) { customer ->
                    val colors = AppTheme.colors
                    val strings = AppTheme.strings
                    AppSettingsGroup {
                        LedgerPartyRow(
                            title = customer.name,
                            notebookPage = customer.notebookPage,
                            subtitle = customer.note,
                            balance = customer.balance,
                            balanceColor = if (customer.balance > 0) colors.secondary else colors.price,
                            settledText = strings.settled,
                            onClick = {
                                onOpenLedgerAdjust(false, customer.id, customer.name, customer.note, customer.notebookPage, customer.balance)
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun LazyListScope.shopDailySectionItems(
    todayBillsCount: Int,
    totalToday: Int,
    cashToday: Int,
    upiToday: Int,
    khataGivenToday: Int,
    khataCollectedToday: Int,
    profitToday: Int,
    shelvesCount: Int,
    items: List<ItemWithVariants>,
    onOpenAddEditItem: (ItemWithVariants?) -> Unit,
    onOpenManageShelves: () -> Unit,
) {
    item(key = "today_totals", contentType = "kpi") {
        val colors = AppTheme.colors
        val strings = AppTheme.strings
        AppSettingsGroup(title = strings.todayTotals.uppercase()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    RollingCounterText(
                        count = totalToday,
                        formatter = { "₹$it" },
                        style = AppTheme.typography.kpiHero,
                        color = colors.price,
                    )
                    AppText(
                        text = "$todayBillsCount ${strings.billsCountToday}",
                        style = AppTheme.typography.label.copy(fontWeight = FontWeight.Medium),
                        color = colors.inkMuted,
                    )
                }
                AppSettingsDivider(horizontalInset = 0.dp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    KpiFlatStat(label = strings.cashInBox, value = "₹$cashToday")
                    KpiFlatStat(label = strings.upiReceived, value = "₹$upiToday")
                    KpiFlatStat(label = strings.estProfit, value = "₹$profitToday", valueColor = colors.price)
                }
                AppSettingsDivider(horizontalInset = 0.dp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    KpiFlatStat(
                        label = strings.khataGivenToday,
                        value = "₹$khataGivenToday",
                        valueColor = if (khataGivenToday > 0) colors.secondary else colors.inkMuted,
                    )
                    KpiFlatStat(
                        label = strings.khataCollectedToday,
                        value = "₹$khataCollectedToday",
                        valueColor = if (khataCollectedToday > 0) colors.price else colors.inkMuted,
                    )
                }
            }
        }
    }

    item(key = "shelves_row", contentType = "shelves") {
        val strings = AppTheme.strings
        AppSettingsGroup {
            AppSettingsNavRow(
                title = strings.shelfOrder,
                subtitle = "Arrange, rename or remove sections",
                value = "$shelvesCount",
                onClick = onOpenManageShelves,
            )
        }
    }

    item(key = "cat_hdr", contentType = "header") {
        val strings = AppTheme.strings
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppText(
                    text = "${strings.catalogueCountTitle} (${items.size})",
                    style = AppTheme.typography.title.copy(fontSize = 19.sp),
                )
            }
            AppPrimaryButton(
                text = strings.addProduct,
                icon = AppIcons.Plus,
                onClick = { onOpenAddEditItem(null) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    items(items, key = { "cat_${it.item.id}" }, contentType = { "catalog_row" }) { entry ->
        val colors = AppTheme.colors
        val strings = AppTheme.strings
        val item = entry.item
        val meta = when (item.pricingType) {
            PricingType.VARIANTS -> "${entry.variants.size} ${strings.sizesTag}"
            PricingType.LOOSE -> "₹${item.sellingPrice}/kg"
            PricingType.SINGLE -> "₹${item.sellingPrice}"
        }
        AppSettingsGroup {
            AppPressScaleBox(
                onClick = { onOpenAddEditItem(entry) },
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
                            .size(46.dp)
                            .appGlassSurface(shape = RoundedCornerShape(12.dp)),
                    ) {
                        ProductFullBleedArt(
                            photoPath = item.photoPath,
                            title = item.mainName,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    AppText(
                        text = item.mainName,
                        style = AppTheme.typography.bodyBold,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppText(text = meta, style = AppTheme.typography.priceTabular, color = colors.price)
                        AppIcon(imageVector = AppIcons.ChevronRight, tint = colors.inkSubtle, size = 15.dp)
                    }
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
    notebookPage: String,
    subtitle: String,
    balance: Int,
    balanceColor: Color,
    settledText: String,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    AppPressScaleBox(
        onClick = onClick,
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
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppText(text = title, style = AppTheme.typography.bodyBold, maxLines = 1)
                if (subtitle.isNotBlank()) {
                    AppText(text = subtitle, style = AppTheme.typography.label, color = colors.inkMuted, maxLines = 1)
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AppText(
                        text = if (balance > 0) "₹$balance" else settledText,
                        style = AppTheme.typography.priceTabular,
                        color = balanceColor,
                    )
                    if (notebookPage.isNotBlank()) {
                        AppBadge(
                            text = notebookPage,
                            color = if (colors.isDark) Color.Black else colors.surfaceSubtle,
                            textColor = colors.inkMuted,
                            glassBorder = true,
                        )
                    }
                }
                AppIcon(imageVector = AppIcons.ChevronRight, tint = colors.inkSubtle, size = 15.dp)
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
fun ReturnDetailSheet(
    sheet: ActiveSheet.ReturnDetail?,
    onToggleCredited: (StockReturnEntity) -> Unit,
    onDeleteReturn: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AppSheetOverlay(visible = sheet != null, onDismiss = onDismiss) {
        val ret = sheet?.entry ?: return@AppSheetOverlay
        val colors = AppTheme.colors
        val strings = AppTheme.strings
        val feedback = LocalAppFeedback.current
        var confirmDelete by remember(ret.id) { mutableStateOf(false) }
        val timeText = remember(ret.createdAt) {
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(ret.createdAt))
        }

        AppSheetHeader(
            title = ret.label,
            subtitle = timeText,
            closeLabel = strings.close,
            onClose = onDismiss,
        )

        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            if (ret.photoPath.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .appGlassSurface(shape = RoundedCornerShape(20.dp), elevated = true),
                ) {
                    AsyncImage(
                        model = File(ret.photoPath),
                        contentDescription = ret.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            AppSettingsGroup {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    AppText(text = "Supplier / Depot", style = AppTheme.typography.body, color = colors.inkMuted)
                    AppText(text = ret.supplierName, style = AppTheme.typography.bodyBold)
                }
                AppSettingsDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    AppText(text = "Reason", style = AppTheme.typography.body, color = colors.inkMuted)
                    AppText(text = ret.reason, style = AppTheme.typography.bodyBold)
                }
                AppSettingsDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    AppText(text = "Approx. Value", style = AppTheme.typography.body, color = colors.inkMuted)
                    AppText(text = "₹${ret.approxValue}", style = AppTheme.typography.priceTabular, color = colors.secondary)
                }
                AppSettingsDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    AppText(text = "Status", style = AppTheme.typography.body, color = colors.inkMuted)
                    AppText(
                        text = if (ret.credited) strings.statusCredited else strings.statusWaiting,
                        style = AppTheme.typography.bodyBold,
                        color = if (ret.credited) colors.price else colors.secondary,
                    )
                }
            }

            AppPrimaryButton(
                text = if (ret.credited) strings.markPendingPickup else strings.markCredited,
                icon = AppIcons.Check,
                onClick = { onToggleCredited(ret) },
                height = 54.dp,
                modifier = Modifier.fillMaxWidth(),
            )

            if (!confirmDelete) {
                AppPressScaleBox(
                    onClick = {
                        feedback?.tap()
                        confirmDelete = true
                    },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(vertical = 4.dp),
                ) {
                    AppText(
                        text = strings.deleteReturnLabel,
                        style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.danger,
                    )
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppTonalPill(
                        text = strings.cancel,
                        onClick = {
                            feedback?.tap()
                            confirmDelete = false
                        },
                        modifier = Modifier.weight(1f),
                    )
                    AppTonalPill(
                        text = strings.deleteReturnLabel,
                        onClick = { onDeleteReturn(ret.id) },
                        containerColor = colors.danger,
                        contentColor = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
fun ManageShelvesSheet(
    visible: Boolean,
    shelves: List<ShelfEntity>,
    language: AppLanguage,
    onAddShelf: (String) -> Unit,
    onRenameShelf: (id: String, newName: String) -> Unit,
    onDeleteShelf: (id: String) -> Unit,
    onMoveShelf: (index: Int, delta: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AppSheetOverlay(visible = visible, onDismiss = onDismiss) {
        val colors = AppTheme.colors
        val strings = AppTheme.strings
        val feedback = LocalAppFeedback.current
        var shelfNameText by remember(visible) { mutableStateOf("") }
        var editingId by remember(visible) { mutableStateOf<String?>(null) }
        var editingName by remember(visible) { mutableStateOf("") }

        AppSheetHeader(
            title = strings.shelfOrder,
            closeLabel = strings.close,
            onClose = onDismiss,
        )

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AppSettingsGroup {
                shelves.forEachIndexed { idx, shelf ->
                    val curLabel = if (language == AppLanguage.PA) shelf.namePa else shelf.nameEn
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppPressScaleBox(
                                onClick = {
                                    feedback?.tap()
                                    if (editingId == shelf.id) {
                                        editingId = null
                                    } else {
                                        editingId = shelf.id
                                        editingName = shelf.nameEn
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                AppText(text = curLabel, style = AppTheme.typography.bodyBold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppIconCircleButton(
                                    icon = AppIcons.ChevronUp,
                                    contentDescription = "Move Up",
                                    onClick = { onMoveShelf(idx, -1) },
                                )
                                AppIconCircleButton(
                                    icon = AppIcons.ChevronDown,
                                    contentDescription = "Move Down",
                                    onClick = { onMoveShelf(idx, 1) },
                                )
                            }
                        }

                        AnimatedVisibility(visible = editingId == shelf.id) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AppTextField(
                                        value = editingName,
                                        onValueChange = { editingName = it },
                                        placeholder = strings.shelfNameHint,
                                        modifier = Modifier.weight(1f),
                                    )
                                    AppTonalPill(
                                        text = strings.save,
                                        enabled = editingName.isNotBlank(),
                                        onClick = {
                                            onRenameShelf(shelf.id, editingName)
                                            editingId = null
                                        },
                                    )
                                }
                                if (shelves.size > 1) {
                                    AppTonalPill(
                                        text = "Remove Shelf",
                                        onClick = {
                                            onDeleteShelf(shelf.id)
                                            editingId = null
                                        },
                                        containerColor = colors.dangerSoft,
                                        contentColor = colors.danger,
                                    )
                                }
                            }
                        }
                    }
                    if (idx < shelves.lastIndex) {
                        AppSettingsDivider()
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    enabled = shelfNameText.isNotBlank(),
                    onClick = {
                        if (shelfNameText.isNotBlank()) {
                            onAddShelf(shelfNameText)
                            shelfNameText = ""
                        }
                    },
                )
            }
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
        val feedback = LocalAppFeedback.current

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
                        onClick = {
                            feedback?.tap()
                            onUpdate { it.copy(reason = reason) }
                        },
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
    onSave: (name: String, note: String, notebookPage: String, balance: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AppSheetOverlay(visible = visible, onDismiss = onDismiss) {
        val strings = AppTheme.strings
        var name by remember(visible) { mutableStateOf("") }
        var notebookPage by remember(visible) { mutableStateOf("") }
        var note by remember(visible) { mutableStateOf("") }
        var balText by remember(visible) { mutableStateOf("") }

        AppSheetHeader(title = title, closeLabel = strings.close, onClose = onDismiss)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            AppTextField(value = name, onValueChange = { name = it }, placeholder = nameHint)
            AppTextField(value = notebookPage, onValueChange = { notebookPage = it }, placeholder = strings.notebookPageHint)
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
                onClick = { onSave(name, note, notebookPage, balText.toIntOrNull() ?: 0) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun LedgerAdjustSheet(
    sheet: ActiveSheet.LedgerAdjust?,
    creditorTxns: List<CreditorTxnEntity>,
    tabEntries: List<TabEntryEntity>,
    onConfirm: (isSupplier: Boolean, id: String, amount: Int) -> Unit,
    onUpdateDetails: (isSupplier: Boolean, id: String, name: String, note: String, notebookPage: String) -> Unit,
    onDeleteParty: (isSupplier: Boolean, id: String) -> Unit,
    onDismiss: () -> Unit,
) {
    AppSheetOverlay(visible = sheet != null, onDismiss = onDismiss) {
        if (sheet == null) return@AppSheetOverlay
        val colors = AppTheme.colors
        val strings = AppTheme.strings
        var amountText by remember(sheet.id) { mutableStateOf(sheet.currentBalance.toString()) }
        var editOpen by remember(sheet.id) { mutableStateOf(false) }
        var editName by remember(sheet.id) { mutableStateOf(sheet.name) }
        var editPage by remember(sheet.id) { mutableStateOf(sheet.notebookPage) }
        var editNote by remember(sheet.id) { mutableStateOf(sheet.note) }
        var confirmDelete by remember(sheet.id) { mutableStateOf(false) }

        val historyItems = remember(sheet.id, sheet.isSupplier, creditorTxns, tabEntries) {
            if (sheet.isSupplier) {
                creditorTxns.filter { it.creditorId == sheet.id }.map {
                    Triple(it.note.ifBlank { "Payment" }, it.createdAt, it.amountDelta)
                }
            } else {
                tabEntries.filter { it.customerId == sheet.id }.map {
                    Triple(it.note.ifBlank { if (it.amountDelta < 0) "Payment received" else "Khata" }, it.createdAt, it.amountDelta)
                }
            }
        }

        val pagePrefix = if (sheet.notebookPage.isNotBlank()) "${sheet.notebookPage}, " else ""
        val subtitleText = pagePrefix + if (sheet.isSupplier) "Due ₹${sheet.currentBalance}" else "Khata Due ₹${sheet.currentBalance}"
        val feedback = LocalAppFeedback.current

        AppSheetHeader(
            title = sheet.name,
            subtitle = subtitleText,
            closeLabel = strings.close,
            onClose = onDismiss,
        )

        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            // Pay / Collect Section
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (sheet.currentBalance > 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(100, 500, sheet.currentBalance).distinct().filter { it > 0 }.forEach { preset ->
                            AppPressScaleBox(
                                onClick = {
                                    feedback?.tap()
                                    amountText = preset.toString()
                                },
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

            // Transaction History
            AppSettingsGroup(title = strings.txnHistoryTitle.uppercase()) {
                if (historyItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                    ) {
                        AppText(text = strings.noHistoryYet, style = AppTheme.typography.label, color = colors.inkMuted)
                    }
                } else {
                    historyItems.take(8).forEachIndexed { idx, (label, ts, delta) ->
                        val dateText = remember(ts) {
                            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(ts))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                AppText(text = label, style = AppTheme.typography.bodyBold, maxLines = 1)
                                AppText(text = dateText, style = AppTheme.typography.label, color = colors.inkMuted)
                            }
                            AppText(
                                text = if (delta < 0) "-₹${-delta}" else "+₹$delta",
                                style = AppTheme.typography.priceTabular,
                                color = if (delta < 0) colors.price else colors.secondary,
                            )
                        }
                        if (idx < historyItems.take(8).lastIndex) {
                            AppSettingsDivider()
                        }
                    }
                }
            }

            // Edit Name / Notebook Page # / Delete
            AppSettingsGroup {
                AppPressScaleBox(
                    onClick = {
                        feedback?.tap()
                        editOpen = !editOpen
                    },
                    scaleOnPress = 0.99f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppText(text = strings.editDetailsLabel, style = AppTheme.typography.bodyBold)
                        AppIcon(
                            imageVector = if (editOpen) AppIcons.ChevronUp else AppIcons.ChevronDown,
                            tint = colors.inkMuted,
                            size = 16.dp,
                        )
                    }
                }

                AnimatedVisibility(
                    visible = editOpen,
                    enter = expandVertically(spring(0.86f, 380f)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(160)) + fadeOut(tween(110)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AppSettingsDivider(horizontalInset = 0.dp)
                        AppTextField(value = editName, onValueChange = { editName = it }, placeholder = "Name")
                        AppTextField(value = editPage, onValueChange = { editPage = it }, placeholder = strings.notebookPageHint)
                        AppTextField(value = editNote, onValueChange = { editNote = it }, placeholder = "Note / Phone")
                        AppPrimaryButton(
                            text = strings.save,
                            enabled = editName.isNotBlank(),
                            onClick = { onUpdateDetails(sheet.isSupplier, sheet.id, editName, editNote, editPage) },
                            height = 46.dp,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (!confirmDelete) {
                            AppPressScaleBox(
                                onClick = {
                                    feedback?.tap()
                                    confirmDelete = true
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .padding(top = 4.dp),
                            ) {
                                AppText(
                                    text = "Remove Account",
                                    style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.danger,
                                )
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppTonalPill(
                                    text = strings.cancel,
                                    onClick = {
                                        feedback?.tap()
                                        confirmDelete = false
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                AppTonalPill(
                                    text = "Remove",
                                    onClick = { onDeleteParty(sheet.isSupplier, sheet.id) },
                                    containerColor = colors.danger,
                                    contentColor = Color.White,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
