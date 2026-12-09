package com.chahal.rcmstore.ui.owner

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.chahal.rcmstore.core.database.ItemWithVariants
import com.chahal.rcmstore.core.database.PaymentMethod
import com.chahal.rcmstore.core.database.StockReturnEntity
import com.chahal.rcmstore.core.designsystem.AppLanguage
import com.chahal.rcmstore.core.designsystem.SuryaIcon
import com.chahal.rcmstore.core.designsystem.SuryaIconCircleButton
import com.chahal.rcmstore.core.designsystem.SuryaIcons
import com.chahal.rcmstore.core.designsystem.SuryaPressScaleBox
import com.chahal.rcmstore.core.designsystem.SuryaPrimaryButton
import com.chahal.rcmstore.core.designsystem.SuryaSheetHeader
import com.chahal.rcmstore.core.designsystem.SuryaSheetOverlay
import com.chahal.rcmstore.core.designsystem.SuryaText
import com.chahal.rcmstore.core.designsystem.SuryaTextField
import com.chahal.rcmstore.core.designsystem.SuryaTheme
import com.chahal.rcmstore.core.designsystem.SuryaTonalPill
import com.chahal.rcmstore.core.designsystem.ThemePreference
import com.chahal.rcmstore.core.designsystem.bottomEdgeFade
import com.chahal.rcmstore.ui.ActiveSheet
import com.chahal.rcmstore.ui.OwnerSubTab
import com.chahal.rcmstore.ui.StoreUiState
import java.io.File
import kotlin.math.roundToInt

@Composable
fun OwnerVaultScreen(
    state: StoreUiState,
    listState: LazyListState,
    onRequestBiometricUnlock: () -> Unit,
    onTogglePinPad: (Boolean) -> Unit,
    onPinKey: (String) -> Unit,
    onSelectSubTab: (OwnerSubTab) -> Unit,
    onOpenSnapReturn: () -> Unit,
    onToggleReturnCredited: (StockReturnEntity) -> Unit,
    onOpenAddCreditor: () -> Unit,
    onPayCreditor: (String, Int) -> Unit,
    onOpenAddCustomer: () -> Unit,
    onCollectCustomer: (String, Int) -> Unit,
    onOpenAddEditItem: (ItemWithVariants?) -> Unit,
    onAddShelf: (String) -> Unit,
    onMoveShelf: (Int, Int) -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetSound: (Boolean) -> Unit,
    onChangePin: (String) -> Unit,
    onSaveSyncConfig: (String, String, String) -> Unit,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SuryaTheme.colors
    val strings = SuryaTheme.strings

    val scrollProgress = if (listState.firstVisibleItemIndex > 0) 1f else {
        (listState.firstVisibleItemScrollOffset / 90f).coerceIn(0f, 1f)
    }

    if (!state.ownerUnlocked) {
        val shakeOffset = remember { Animatable(0f) }
        LaunchedEffect(state.pinWrongError) {
            if (state.pinWrongError) {
                for (dx in listOf(-16f, 16f, -12f, 12f, -6f, 0f)) {
                    shakeOffset.animateTo(dx, tween(45))
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(modifier = Modifier.alpha(1f - scrollProgress * 0.85f)) {
                    SuryaText(text = strings.ownerVaultTitle, style = SuryaTheme.typography.largeTitle)
                    Spacer(Modifier.height(4.dp))
                    SuryaText(text = strings.ownerVaultSub, style = SuryaTheme.typography.body, color = colors.inkMuted)
                }
            }

            item {
                val shape = RoundedCornerShape(24.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(if (colors.isDark) 0.dp else 4.dp, shape)
                        .clip(shape)
                        .background(colors.surface)
                        .border(1.dp, colors.cardBorder, shape)
                        .padding(horizontal = 18.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (!state.showPinPad) {
                        SuryaPressScaleBox(
                            onClick = onRequestBiometricUnlock,
                            modifier = Modifier
                                .size(98.dp)
                                .clip(CircleShape)
                                .background(colors.primarySoft)
                                .border(2.dp, colors.primary, CircleShape),
                        ) {
                            SuryaIcon(
                                imageVector = SuryaIcons.Fingerprint,
                                tint = colors.primary,
                                size = 44.dp,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                        SuryaText(text = strings.tapFingerprint, style = SuryaTheme.typography.bodyBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            SuryaPrimaryButton(
                                text = strings.useDeviceLock,
                                onClick = onRequestBiometricUnlock,
                                height = 46.dp,
                                modifier = Modifier.weight(1f),
                            )
                            SuryaPressScaleBox(
                                onClick = { onTogglePinPad(true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surfaceSubtle),
                            ) {
                                SuryaText(
                                    text = strings.usePin,
                                    style = SuryaTheme.typography.label,
                                    modifier = Modifier.align(Alignment.Center),
                                )
                            }
                        }
                    } else {
                        SuryaText(text = strings.enterOwnerPin, style = SuryaTheme.typography.bodyBold)
                        if (state.pinWrongError) {
                            SuryaText(text = strings.wrongPin, style = SuryaTheme.typography.label, color = colors.danger)
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                        ) {
                            repeat(4) { i ->
                                val filled = state.pinInput.length > i
                                Box(
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clip(CircleShape)
                                        .background(if (filled) colors.primary else Color.Transparent)
                                        .border(2.dp, if (filled) colors.primary else colors.inkMuted, CircleShape),
                                )
                            }
                        }
                        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "⌫")
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.width(248.dp),
                        ) {
                            keys.chunked(3).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    row.forEach { k ->
                                        SuryaPressScaleBox(
                                            onClick = { onPinKey(k) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(52.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(colors.surfaceSubtle),
                                        ) {
                                            SuryaText(
                                                text = k,
                                                style = SuryaTheme.typography.heading,
                                                modifier = Modifier.align(Alignment.Center),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        SuryaTonalPill(
                            text = strings.tapFingerprint,
                            onClick = {
                                onTogglePinPad(false)
                                onRequestBiometricUnlock()
                            },
                        )
                    }
                }
            }
        }
        return
    }

    // --- UNLOCKED OWNER VAULT ---
    var newShelfText by remember { mutableStateOf("") }
    var newPinText by remember { mutableStateOf("") }
    var syncCodeText by remember(state.prefs.storeCode) { mutableStateOf(state.prefs.storeCode) }
    var syncUrlText by remember(state.prefs.supabaseUrl) { mutableStateOf(state.prefs.supabaseUrl) }
    var syncKeyText by remember(state.prefs.supabaseAnonKey) { mutableStateOf(state.prefs.supabaseAnonKey) }

    val cashToday = state.todaySales.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.totalAmount }
    val upiToday = state.todaySales.filter { it.paymentMethod == PaymentMethod.UPI }.sumOf { it.totalAmount }
    val estProfitToday = state.todaySales.sumOf { (it.totalAmount - it.estimatedCost).coerceAtLeast(0) }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .bottomEdgeFade(80.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "vault_header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SuryaText(
                    text = strings.ownerVaultTitle,
                    style = SuryaTheme.typography.largeTitle,
                    modifier = Modifier.alpha(1f - scrollProgress * 0.85f),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceSubtle)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        OwnerSubTab.RETURNS to strings.ownerReturnsTab,
                        OwnerSubTab.CREDITORS to strings.ownerCreditorsTab,
                        OwnerSubTab.SHOP_DAILY to strings.ownerShopTab,
                    ).forEach { (tab, label) ->
                        val active = state.ownerSubTab == tab
                        SuryaPressScaleBox(
                            onClick = { onSelectSubTab(tab) },
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.surface else Color.Transparent),
                        ) {
                            SuryaText(
                                text = label,
                                style = SuryaTheme.typography.label,
                                color = if (active) colors.primary else colors.inkMuted,
                                modifier = Modifier.align(Alignment.Center),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        when (state.ownerSubTab) {
            OwnerSubTab.RETURNS -> {
                item(key = "ret_top") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SuryaText(text = strings.returnsSub, style = SuryaTheme.typography.body, color = colors.inkMuted)
                        SuryaPrimaryButton(
                            text = strings.snapStockReturn,
                            icon = SuryaIcons.Camera,
                            onClick = onOpenSnapReturn,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                items(state.stockReturns, key = { it.id }) { ret ->
                    val shape = RoundedCornerShape(20.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (ret.credited) 0.65f else 1f)
                            .shadow(if (colors.isDark) 0.dp else 4.dp, shape)
                            .clip(shape)
                            .background(colors.surface)
                            .border(1.dp, colors.cardBorder, shape)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceSubtle),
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
                                SuryaIcon(imageVector = SuryaIcons.Camera, tint = colors.inkMuted, size = 26.dp)
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            SuryaText(text = ret.label, style = SuryaTheme.typography.bodyBold, maxLines = 2)
                            SuryaText(
                                text = "${ret.reason} · ${ret.supplierName} · ₹${ret.approxValue}",
                                style = SuryaTheme.typography.label,
                                color = colors.inkMuted,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SuryaText(
                                    text = if (ret.credited) strings.statusCredited else strings.statusWaiting,
                                    style = SuryaTheme.typography.label,
                                    color = colors.inkMuted,
                                )
                                SuryaTonalPill(
                                    text = if (ret.credited) strings.statusCredited else strings.markCredited,
                                    onClick = { onToggleReturnCredited(ret) },
                                    containerColor = if (ret.credited) colors.surfaceSubtle else colors.primary,
                                    contentColor = if (ret.credited) colors.ink else colors.primaryInk,
                                )
                            }
                        }
                    }
                }
            }

            OwnerSubTab.CREDITORS -> {
                item(key = "cred_hdr") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SuryaText(text = strings.creditorsSub, style = SuryaTheme.typography.body, color = colors.inkMuted)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SuryaText(text = strings.suppliersWeOwe, style = SuryaTheme.typography.heading)
                            SuryaTonalPill(text = strings.addSupplier, onClick = onOpenAddCreditor)
                        }
                    }
                }
                items(state.creditors, key = { "sup_${it.id}" }) { sup ->
                    LedgerCardRow(
                        title = sup.name,
                        subtitle = sup.note,
                        balance = sup.balance,
                        actionText = "${strings.payAmount} ₹500",
                        settledText = strings.settled,
                        onAction = { onPayCreditor(sup.id, sup.balance.coerceAtMost(500)) },
                    )
                }
                item(key = "cust_hdr") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SuryaText(text = strings.customerTabs, style = SuryaTheme.typography.heading)
                        SuryaTonalPill(text = strings.addCustomer, onClick = onOpenAddCustomer)
                    }
                }
                items(state.customers, key = { "cust_${it.id}" }) { cust ->
                    LedgerCardRow(
                        title = cust.name,
                        subtitle = cust.note,
                        balance = cust.balance,
                        actionText = "${strings.collectAmount} ₹100",
                        settledText = strings.settled,
                        onAction = { onCollectCustomer(cust.id, cust.balance.coerceAtMost(100)) },
                    )
                }
            }

            OwnerSubTab.SHOP_DAILY -> {
                item(key = "daily_kpis") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SuryaText(text = strings.todayTotals, style = SuryaTheme.typography.heading)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiTile(label = strings.cashInBox, value = "₹$cashToday", modifier = Modifier.weight(1f))
                            KpiTile(label = strings.upiReceived, value = "₹$upiToday", modifier = Modifier.weight(1f))
                            KpiTile(label = strings.estProfit, value = "₹$estProfitToday", modifier = Modifier.weight(1f))
                        }
                        SuryaPrimaryButton(
                            text = strings.addProduct,
                            icon = SuryaIcons.Plus,
                            onClick = { onOpenAddEditItem(null) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                item(key = "cat_hdr") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        SuryaText(text = strings.catalogueCountTitle, style = SuryaTheme.typography.heading)
                        SuryaText(text = "${state.items.size}", style = SuryaTheme.typography.label, color = colors.inkMuted)
                    }
                }

                items(state.items, key = { "edit_${it.item.id}" }) { iw ->
                    val shape = RoundedCornerShape(18.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(colors.surface)
                            .border(1.dp, colors.cardBorder, shape)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceSubtle),
                        ) {
                            if (iw.item.photoPath.isNotBlank()) {
                                AsyncImage(
                                    model = File(iw.item.photoPath),
                                    contentDescription = iw.item.mainName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            SuryaText(text = iw.item.mainName, style = SuryaTheme.typography.bodyBold, maxLines = 1)
                            SuryaText(
                                text = "₹${iw.item.sellingPrice} · ${iw.item.altNames.take(32)}",
                                style = SuryaTheme.typography.label,
                                color = colors.inkMuted,
                                maxLines = 1,
                            )
                        }
                        SuryaTonalPill(
                            text = "Edit",
                            onClick = { onOpenAddEditItem(iw) },
                        )
                    }
                }

                item(key = "shelf_mgr_hdr") {
                    SuryaText(
                        text = strings.shelfOrder,
                        style = SuryaTheme.typography.heading,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }

                itemsIndexed(state.shelves, key = { _, s -> "shelf_${s.id}" }) { idx, shelf ->
                    val shape = RoundedCornerShape(16.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(colors.surface)
                            .border(1.dp, colors.cardBorder, shape)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SuryaText(
                            text = if (state.prefs.language == AppLanguage.PA) shelf.namePa else shelf.nameEn,
                            style = SuryaTheme.typography.bodyBold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SuryaIconCircleButton(
                                icon = SuryaIcons.ChevronUp,
                                onClick = { if (idx > 0) onMoveShelf(idx, -1) },
                            )
                            SuryaIconCircleButton(
                                icon = SuryaIcons.ChevronDown,
                                onClick = { if (idx < state.shelves.lastIndex) onMoveShelf(idx, 1) },
                            )
                        }
                    }
                }

                item(key = "add_shelf_row") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        SuryaTextField(
                            value = newShelfText,
                            onValueChange = { newShelfText = it },
                            placeholder = strings.shelfNameHint,
                            modifier = Modifier.weight(1f),
                        )
                        SuryaTonalPill(
                            text = strings.addShelf,
                            onClick = {
                                if (newShelfText.isNotBlank()) {
                                    onAddShelf(newShelfText)
                                    newShelfText = ""
                                }
                            },
                        )
                    }
                }

                item(key = "prefs_and_sync") {
                    val shape = RoundedCornerShape(20.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(colors.surface)
                            .border(1.dp, colors.cardBorder, shape)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SuryaText(text = strings.displayPrefs, style = SuryaTheme.typography.heading)

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(
                                ThemePreference.SYSTEM to strings.themeSystem,
                                ThemePreference.LIGHT to strings.themeLight,
                                ThemePreference.DARK to strings.themeDark,
                            ).forEach { (pref, lbl) ->
                                val active = state.prefs.theme == pref
                                SuryaPressScaleBox(
                                    onClick = { onSetTheme(pref) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) colors.primary else colors.surfaceSubtle),
                                ) {
                                    SuryaText(
                                        text = lbl,
                                        style = SuryaTheme.typography.label,
                                        color = if (active) colors.primaryInk else colors.ink,
                                        modifier = Modifier.align(Alignment.Center),
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(
                                AppLanguage.EN to strings.langEnglish,
                                AppLanguage.PA to strings.langPunjabi,
                            ).forEach { (lang, lbl) ->
                                val active = state.prefs.language == lang
                                SuryaPressScaleBox(
                                    onClick = { onSetLanguage(lang) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) colors.primary else colors.surfaceSubtle),
                                ) {
                                    SuryaText(
                                        text = lbl,
                                        style = SuryaTheme.typography.label,
                                        color = if (active) colors.primaryInk else colors.ink,
                                        modifier = Modifier.align(Alignment.Center),
                                    )
                                }
                            }
                        }

                        SuryaPressScaleBox(
                            onClick = { onSetSound(!state.prefs.soundEnabled) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceSubtle)
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                SuryaText(text = strings.soundFeedback, style = SuryaTheme.typography.bodyBold)
                                SuryaText(
                                    text = if (state.prefs.soundEnabled) "ON" else "OFF",
                                    style = SuryaTheme.typography.label,
                                    color = colors.primary,
                                )
                            }
                        }

                        SuryaText(text = strings.changePin, style = SuryaTheme.typography.bodyBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            SuryaTextField(
                                value = newPinText,
                                onValueChange = { if (it.length <= 4) newPinText = it.filter { c -> c.isDigit() } },
                                placeholder = strings.newPinHint,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                            SuryaTonalPill(
                                text = strings.savePin,
                                onClick = {
                                    if (newPinText.length == 4) {
                                        onChangePin(newPinText)
                                        newPinText = ""
                                    }
                                },
                            )
                        }

                        SuryaText(
                            text = "${strings.syncSettingsTitle} (${state.pendingSyncCount} queued)",
                            style = SuryaTheme.typography.bodyBold,
                        )
                        SuryaTextField(
                            value = syncCodeText,
                            onValueChange = { syncCodeText = it },
                            placeholder = strings.storeCodeHint,
                        )
                        SuryaTextField(
                            value = syncUrlText,
                            onValueChange = { syncUrlText = it },
                            placeholder = "Supabase URL (https://xxx.supabase.co)",
                        )
                        SuryaTextField(
                            value = syncKeyText,
                            onValueChange = { syncKeyText = it },
                            placeholder = "Supabase Anon Key",
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SuryaTonalPill(
                                text = strings.save,
                                onClick = { onSaveSyncConfig(syncCodeText, syncUrlText, syncKeyText) },
                            )
                            SuryaTonalPill(
                                text = strings.syncNow,
                                onClick = onSyncNow,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiTile(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = SuryaTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .shadow(if (colors.isDark) 0.dp else 4.dp, shape)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.cardBorder, shape)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SuryaText(text = label, style = SuryaTheme.typography.label, color = colors.inkMuted, maxLines = 1)
        SuryaText(text = value, style = SuryaTheme.typography.heading, color = colors.price, maxLines = 1)
    }
}

@Composable
private fun LedgerCardRow(
    title: String,
    subtitle: String,
    balance: Int,
    actionText: String,
    settledText: String,
    onAction: () -> Unit,
) {
    val colors = SuryaTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (colors.isDark) 0.dp else 4.dp, shape)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.cardBorder, shape)
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            SuryaText(text = title, style = SuryaTheme.typography.bodyBold)
            if (subtitle.isNotBlank()) {
                SuryaText(text = subtitle, style = SuryaTheme.typography.label, color = colors.inkMuted)
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            SuryaText(text = "₹$balance", style = SuryaTheme.typography.priceCard, color = colors.secondary)
            if (balance > 0) {
                SuryaTonalPill(text = actionText, onClick = onAction)
            } else {
                SuryaText(text = settledText, style = SuryaTheme.typography.label, color = colors.price)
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
    SuryaSheetOverlay(visible = sheet != null, onDismiss = onDismiss) {
        if (sheet == null) return@SuryaSheetOverlay
        val colors = SuryaTheme.colors
        val strings = SuryaTheme.strings

        SuryaSheetHeader(title = strings.logReturnTitle, closeLabel = strings.close, onClose = onDismiss)

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceSubtle)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface),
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
                        SuryaIcon(imageVector = SuryaIcons.Camera, tint = colors.inkMuted, size = 26.dp)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SuryaPrimaryButton(
                        text = strings.takePhoto,
                        icon = SuryaIcons.Camera,
                        onClick = onTakePhoto,
                        height = 42.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SuryaTonalPill(
                        text = strings.pickGallery,
                        onClick = onPickGallery,
                        containerColor = colors.surface,
                        contentColor = colors.ink,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(strings.reasonDamaged, strings.reasonExpired, strings.reasonWrongItem).forEach { reason ->
                    val active = sheet.reason == reason
                    SuryaPressScaleBox(
                        onClick = { onUpdate { it.copy(reason = reason) } },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) colors.primary else colors.surfaceSubtle)
                            .padding(horizontal = 13.dp, vertical = 9.dp),
                    ) {
                        SuryaText(
                            text = reason,
                            style = SuryaTheme.typography.label,
                            color = if (active) colors.primaryInk else colors.ink,
                        )
                    }
                }
            }

            SuryaTextField(
                value = sheet.label,
                onValueChange = { txt -> onUpdate { it.copy(label = txt) } },
                placeholder = strings.labelPlaceholder,
            )
            SuryaTextField(
                value = sheet.supplier,
                onValueChange = { txt -> onUpdate { it.copy(supplier = txt) } },
                placeholder = strings.supplierPlaceholder,
            )
            SuryaTextField(
                value = sheet.valueText,
                onValueChange = { txt -> onUpdate { it.copy(valueText = txt.filter { c -> c.isDigit() }) } },
                placeholder = strings.returnValuePlaceholder,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            SuryaPrimaryButton(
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
    SuryaSheetOverlay(visible = visible, onDismiss = onDismiss) {
        val strings = SuryaTheme.strings
        var name by remember(visible) { mutableStateOf("") }
        var note by remember(visible) { mutableStateOf("") }
        var balText by remember(visible) { mutableStateOf("") }

        SuryaSheetHeader(title = title, closeLabel = strings.close, onClose = onDismiss)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SuryaTextField(value = name, onValueChange = { name = it }, placeholder = nameHint)
            SuryaTextField(value = note, onValueChange = { note = it }, placeholder = "Note / Phone / Street")
            SuryaTextField(
                value = balText,
                onValueChange = { balText = it.filter { c -> c.isDigit() } },
                placeholder = "Opening Balance (₹)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            SuryaPrimaryButton(
                text = strings.save,
                enabled = name.isNotBlank(),
                onClick = { onSave(name, note, balText.toIntOrNull() ?: 0) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
