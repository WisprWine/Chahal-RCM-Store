package com.ledgerops.counter.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ledgerops.counter.CounterApplication
import com.ledgerops.counter.core.auth.AccountSession
import com.ledgerops.counter.core.auth.AuthOutcome
import com.ledgerops.counter.core.auth.SupabaseAuthClient
import com.ledgerops.counter.core.auth.UserRole
import com.ledgerops.counter.core.backdrop.catalog.components.GlassNavConfig
import com.ledgerops.counter.core.database.CreditorEntity
import com.ledgerops.counter.core.database.CustomerEntity
import com.ledgerops.counter.core.database.HeldBasketEntity
import com.ledgerops.counter.core.database.ItemEntity
import com.ledgerops.counter.core.database.ItemWithVariants
import com.ledgerops.counter.core.database.PaymentMethod
import com.ledgerops.counter.core.database.PricingType
import com.ledgerops.counter.core.database.SaleEntity
import com.ledgerops.counter.core.database.SaleLineSnapshot
import com.ledgerops.counter.core.database.ShelfEntity
import com.ledgerops.counter.core.database.StockReturnEntity
import com.ledgerops.counter.core.database.ToBuyEntity
import com.ledgerops.counter.core.designsystem.AppLanguage
import com.ledgerops.counter.core.designsystem.ThemePreference
import com.ledgerops.counter.core.prefs.StorePrefsSnapshot
import com.ledgerops.counter.data.BarcodeLookupResult
import com.ledgerops.counter.data.sync.SupabaseSyncScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class MainTab { COUNTER, TO_BUY, BILLS, OWNER }
enum class ToBuyFilter { PENDING, BOUGHT }
enum class OwnerSubTab { RETURNS, CREDITORS, SHOP_DAILY }

sealed interface ActiveSheet {
    data class VariantPicker(val item: ItemWithVariants) : ActiveSheet
    data class LooseWeightPicker(val item: ItemEntity) : ActiveSheet
    data object UnlistedItem : ActiveSheet
    data class Checkout(
        val paymentMethod: PaymentMethod = PaymentMethod.CASH,
        val cashReceived: Int,
        val selectedCustomerId: String? = null,
        val completed: Boolean = false,
    ) : ActiveSheet

    data class BarcodeScanner(val forItemEditor: Boolean = false) : ActiveSheet
    data class SnapToBuy(val photoPath: String = "", val tag: String = "Low Stock", val label: String = "") : ActiveSheet
    data class SnapReturn(
        val photoPath: String = "",
        val reason: String = "Damaged",
        val supplier: String = "Main Depot",
        val label: String = "",
        val valueText: String = "",
    ) : ActiveSheet

    data class AddEditItem(val existing: ItemWithVariants? = null, val overridePhotoPath: String? = null, val scannedBarcode: String? = null) : ActiveSheet
    data object AddCreditor : ActiveSheet
    data object AddCustomer : ActiveSheet
    data class LedgerAdjust(
        val isSupplier: Boolean,
        val id: String,
        val name: String,
        val currentBalance: Int,
    ) : ActiveSheet
    data object GlassSettings : ActiveSheet
}

data class StoreUiState(
    val prefs: StorePrefsSnapshot,
    val activeTab: MainTab = MainTab.COUNTER,
    val searchQuery: String = "",
    val selectedShelfId: String = "all",
    val toBuyFilter: ToBuyFilter = ToBuyFilter.PENDING,
    val displayMenuOpen: Boolean = false,
    val basket: List<SaleLineSnapshot> = emptyList(),
    val canUndo: Boolean = false,
    val ownerUnlocked: Boolean = false,
    val showPinPad: Boolean = false,
    val pinInput: String = "",
    val pinWrongError: Boolean = false,
    val ownerSubTab: OwnerSubTab = OwnerSubTab.RETURNS,
    val activeSheet: ActiveSheet? = null,
    val toastMessage: String? = null,
    val shelves: List<ShelfEntity> = emptyList(),
    val items: List<ItemWithVariants> = emptyList(),
    val heldBaskets: List<HeldBasketEntity> = emptyList(),
    val recentSales: List<SaleEntity> = emptyList(),
    val todaySales: List<SaleEntity> = emptyList(),
    val toBuyNotes: List<ToBuyEntity> = emptyList(),
    val stockReturns: List<StockReturnEntity> = emptyList(),
    val creditors: List<CreditorEntity> = emptyList(),
    val customers: List<CustomerEntity> = emptyList(),
    val pendingSyncCount: Int = 0,
    val authBusy: Boolean = false,
    val authError: String? = null,
    val authNotice: String? = null,
) {
    val basketTotal: Int get() = basket.sumOf { it.unitPrice * it.qty }
    val basketCount: Int get() = basket.sumOf { it.qty }
    val isAdmin: Boolean get() = prefs.account.isAdmin
    val visibleTabs: List<MainTab>
        get() = if (isAdmin) MainTab.entries else listOf(MainTab.COUNTER, MainTab.TO_BUY, MainTab.BILLS)
}

private data class TransientUiState(
    val activeTab: MainTab = MainTab.COUNTER,
    val searchQuery: String = "",
    val selectedShelfId: String = "all",
    val toBuyFilter: ToBuyFilter = ToBuyFilter.PENDING,
    val displayMenuOpen: Boolean = false,
    val basket: List<SaleLineSnapshot> = emptyList(),
    val undoStack: List<List<SaleLineSnapshot>> = emptyList(),
    val ownerUnlocked: Boolean = false,
    val showPinPad: Boolean = false,
    val pinInput: String = "",
    val pinWrongError: Boolean = false,
    val ownerSubTab: OwnerSubTab = OwnerSubTab.RETURNS,
    val activeSheet: ActiveSheet? = null,
    val toastMessage: String? = null,
    val authBusy: Boolean = false,
    val authError: String? = null,
    val authNotice: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as CounterApplication
    private val repo = app.repository
    private val prefs = app.preferences
    val photoStorage = app.photoStorage

    private val transient = MutableStateFlow(TransientUiState())

    private val dbStream1 = combine(
        repo.shelves,
        repo.activeItems,
        repo.heldBaskets,
        repo.recentSales,
        repo.observeTodaySales(),
    ) { shelves, items, held, recent, today ->
        DbPart1(shelves, items, held, recent, today)
    }

    private val dbStream2 = combine(
        repo.toBuyNotes,
        repo.stockReturns,
        repo.creditors,
        repo.customers,
        repo.pendingSyncCount,
    ) { toBuy, returns, creditors, customers, pending ->
        DbPart2(toBuy, returns, creditors, customers, pending)
    }

    val uiState: StateFlow<StoreUiState> = combine(
        prefs.state,
        transient,
        dbStream1,
        dbStream2,
    ) { p, ui, d1, d2 ->
        val effectiveTab = if (!p.account.isAdmin && ui.activeTab == MainTab.OWNER) {
            MainTab.COUNTER
        } else {
            ui.activeTab
        }
        StoreUiState(
            prefs = p,
            activeTab = effectiveTab,
            searchQuery = ui.searchQuery,
            selectedShelfId = ui.selectedShelfId,
            toBuyFilter = ui.toBuyFilter,
            displayMenuOpen = ui.displayMenuOpen,
            basket = ui.basket,
            canUndo = ui.undoStack.isNotEmpty(),
            ownerUnlocked = if (p.account.isAdmin) ui.ownerUnlocked else false,
            showPinPad = ui.showPinPad,
            pinInput = ui.pinInput,
            pinWrongError = ui.pinWrongError,
            ownerSubTab = ui.ownerSubTab,
            activeSheet = ui.activeSheet,
            toastMessage = ui.toastMessage,
            shelves = d1.shelves,
            items = d1.items,
            heldBaskets = d1.held,
            recentSales = d1.recent,
            todaySales = d1.today,
            toBuyNotes = d2.toBuy,
            stockReturns = d2.returns,
            creditors = d2.creditors,
            customers = d2.customers,
            pendingSyncCount = d2.pendingSyncCount,
            authBusy = ui.authBusy,
            authError = ui.authError,
            authNotice = ui.authNotice,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StoreUiState(prefs = prefs.state.value),
    )

    fun selectTab(tab: MainTab) {
        if (tab == MainTab.OWNER && !prefs.state.value.account.isAdmin) {
            transient.update { it.copy(activeTab = MainTab.COUNTER, displayMenuOpen = false, activeSheet = null) }
            return
        }
        transient.update { it.copy(activeTab = tab, displayMenuOpen = false, activeSheet = null) }
    }

    fun toggleDisplayMenu(open: Boolean? = null) {
        transient.update { it.copy(displayMenuOpen = open ?: !it.displayMenuOpen) }
    }

    fun setTheme(theme: ThemePreference) {
        prefs.setTheme(theme)
        transient.update { it.copy(displayMenuOpen = false) }
    }

    fun setLanguage(lang: AppLanguage) {
        prefs.setLanguage(lang)
        transient.update { it.copy(displayMenuOpen = false) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        prefs.setSoundEnabled(enabled)
    }

    fun openGlassSettings() {
        transient.update { it.copy(activeSheet = ActiveSheet.GlassSettings, displayMenuOpen = false) }
    }

    fun updateGlassConfig(config: GlassNavConfig) {
        prefs.setGlassConfig(config)
    }

    fun resetGlassConfig() {
        prefs.resetGlassConfig()
    }

    fun populateMockData() {
        viewModelScope.launch {
            repo.populateMockData()
            showToast("Rich mock store data loaded")
        }
    }

    fun setSearchQuery(query: String) {
        transient.update { it.copy(searchQuery = query) }
    }

    fun selectShelf(shelfId: String) {
        transient.update { it.copy(selectedShelfId = shelfId) }
    }

    fun setToBuyFilter(filter: ToBuyFilter) {
        transient.update { it.copy(toBuyFilter = filter) }
    }

    fun dismissSheet() {
        transient.update { it.copy(activeSheet = null) }
    }

    fun clearToast() {
        transient.update { it.copy(toastMessage = null) }
    }

    fun showToast(message: String) {
        transient.update { it.copy(toastMessage = message) }
    }

    fun onItemTapped(itemWithVariants: ItemWithVariants) {
        val item = itemWithVariants.item
        when (item.pricingType) {
            PricingType.VARIANTS -> {
                if (itemWithVariants.variants.isNotEmpty()) {
                    transient.update { it.copy(activeSheet = ActiveSheet.VariantPicker(itemWithVariants)) }
                } else {
                    addLine(
                        SaleLineSnapshot(
                            key = item.id,
                            itemId = item.id,
                            label = item.mainName,
                            unitPrice = item.sellingPrice,
                            qty = 1,
                            unitCost = item.wholesaleCost,
                        ),
                    )
                }
            }
            PricingType.LOOSE -> {
                transient.update { it.copy(activeSheet = ActiveSheet.LooseWeightPicker(item)) }
            }
            PricingType.SINGLE -> {
                addLine(
                    SaleLineSnapshot(
                        key = item.id,
                        itemId = item.id,
                        label = item.mainName,
                        unitPrice = item.sellingPrice,
                        qty = 1,
                        unitCost = item.wholesaleCost,
                    ),
                )
            }
        }
    }

    fun addLine(line: SaleLineSnapshot, closeSheet: Boolean = true) {
        transient.update { state ->
            val newUndo = (state.undoStack + listOf(state.basket)).takeLast(25)
            val updated = state.basket.toMutableList()
            val idx = updated.indexOfFirst { it.key == line.key }
            if (idx >= 0) {
                val existing = updated[idx]
                updated[idx] = existing.copy(qty = existing.qty + line.qty)
            } else {
                updated.add(line)
            }
            state.copy(
                basket = updated,
                undoStack = newUndo,
                activeSheet = if (closeSheet) null else state.activeSheet,
            )
        }
    }

    fun decrementItem(itemId: String) {
        transient.update { state ->
            val idx = state.basket.indexOfLast { it.itemId == itemId }
            if (idx < 0) return@update state
            val newUndo = (state.undoStack + listOf(state.basket)).takeLast(25)
            val updated = state.basket.toMutableList()
            val target = updated[idx]
            if (target.qty > 1) {
                updated[idx] = target.copy(qty = target.qty - 1)
            } else {
                updated.removeAt(idx)
            }
            state.copy(basket = updated, undoStack = newUndo)
        }
    }

    fun adjustBasketLine(key: String, delta: Int) {
        transient.update { state ->
            val idx = state.basket.indexOfFirst { it.key == key }
            if (idx < 0) return@update state
            val newUndo = (state.undoStack + listOf(state.basket)).takeLast(25)
            val updated = state.basket.toMutableList()
            val target = updated[idx]
            val nextQty = target.qty + delta
            if (nextQty > 0) {
                updated[idx] = target.copy(qty = nextQty)
            } else {
                updated.removeAt(idx)
            }
            state.copy(basket = updated, undoStack = newUndo)
        }
    }

    data class BasketUndoDelta(
        val itemId: String?,
        val deltaRs: Int,
    )

    fun undoBasket(): BasketUndoDelta? {
        var result: BasketUndoDelta? = null
        transient.update { state ->
            val prev = state.undoStack.lastOrNull() ?: run {
                result = null
                return@update state
            }
            val curByItem = state.basket.groupBy { it.itemId }
                .mapValues { (_, lines) -> lines.sumOf { it.unitPrice * it.qty } }
            val prevByItem = prev.groupBy { it.itemId }
                .mapValues { (_, lines) -> lines.sumOf { it.unitPrice * it.qty } }
            val allIds = curByItem.keys + prevByItem.keys
            val changedItemId = allIds.maxByOrNull { id ->
                kotlin.math.abs((prevByItem[id] ?: 0) - (curByItem[id] ?: 0))
            }
            val diffRs = prev.sumOf { it.unitPrice * it.qty } - state.basket.sumOf { it.unitPrice * it.qty }
            result = BasketUndoDelta(itemId = changedItemId, deltaRs = diffRs)
            state.copy(basket = prev, undoStack = state.undoStack.dropLast(1))
        }
        return result
    }

    fun openUnlistedSheet() {
        transient.update { it.copy(activeSheet = ActiveSheet.UnlistedItem, displayMenuOpen = false) }
    }

    fun openBarcodeScanner(forItemEditor: Boolean = false) {
        transient.update { it.copy(activeSheet = ActiveSheet.BarcodeScanner(forItemEditor), displayMenuOpen = false) }
    }

    fun onBarcodeDetected(code: String, forItemEditor: Boolean) {
        if (forItemEditor) {
            val current = transient.value.activeSheet as? ActiveSheet.AddEditItem
            transient.update {
                it.copy(
                    activeSheet = current?.copy(scannedBarcode = code)
                        ?: ActiveSheet.AddEditItem(scannedBarcode = code),
                )
            }
            return
        }
        viewModelScope.launch {
            when (val match = repo.findByBarcode(code)) {
                is BarcodeLookupResult.SingleOrLoose -> {
                    val item = match.item
                    if (item.pricingType == PricingType.LOOSE) {
                        transient.update { it.copy(activeSheet = ActiveSheet.LooseWeightPicker(item)) }
                    } else {
                        addLine(
                            SaleLineSnapshot(
                                key = item.id,
                                itemId = item.id,
                                label = item.mainName,
                                unitPrice = item.sellingPrice,
                                qty = 1,
                                unitCost = item.wholesaleCost,
                            ),
                        )
                        showToast("${item.mainName} added")
                    }
                }
                is BarcodeLookupResult.SpecificVariant -> {
                    val v = match.variant
                    addLine(
                        SaleLineSnapshot(
                            key = "${match.item.id}_${v.id}",
                            itemId = match.item.id,
                            label = "${match.item.mainName} (${v.label})",
                            unitPrice = v.sellingPrice,
                            qty = 1,
                            unitCost = v.wholesaleCost ?: match.item.wholesaleCost,
                        ),
                    )
                    showToast("${match.item.mainName} (${v.label}) added")
                }
                null -> {
                    dismissSheet()
                    showToast("Barcode $code not in catalogue")
                }
            }
        }
    }

    fun parkCurrentBasket() {
        val current = transient.value.basket
        if (current.isEmpty()) return
        viewModelScope.launch {
            repo.parkBasket(current)
            transient.update { it.copy(basket = emptyList(), undoStack = emptyList(), toastMessage = "Basket parked in Bills") }
        }
    }

    fun resumeHeldBasket(held: HeldBasketEntity) {
        viewModelScope.launch {
            val existing = transient.value.basket
            if (existing.isNotEmpty()) {
                repo.parkBasket(existing)
            }
            val restored = repo.popHeldBasket(held.id, held.linesJson)
            transient.update {
                it.copy(
                    basket = restored,
                    undoStack = emptyList(),
                    activeTab = MainTab.COUNTER,
                    toastMessage = "Basket loaded",
                )
            }
        }
    }

    fun openCheckout() {
        val current = uiState.value
        if (current.basket.isEmpty()) return
        transient.update {
            it.copy(
                activeSheet = ActiveSheet.Checkout(
                    paymentMethod = PaymentMethod.CASH,
                    cashReceived = current.basketTotal,
                    selectedCustomerId = current.customers.firstOrNull()?.id,
                    completed = false,
                ),
            )
        }
    }

    fun updateCheckoutSheet(transform: (ActiveSheet.Checkout) -> ActiveSheet.Checkout) {
        transient.update { state ->
            val current = state.activeSheet as? ActiveSheet.Checkout ?: return@update state
            state.copy(activeSheet = transform(current))
        }
    }

    fun completeSale() {
        val state = uiState.value
        val checkout = state.activeSheet as? ActiveSheet.Checkout ?: return
        if (state.basket.isEmpty()) return
        viewModelScope.launch {
            repo.recordSale(
                lines = state.basket,
                paymentMethod = checkout.paymentMethod,
                cashReceived = checkout.cashReceived,
                customerId = if (checkout.paymentMethod == PaymentMethod.TAB) checkout.selectedCustomerId else null,
            )
            transient.update {
                it.copy(activeSheet = checkout.copy(completed = true))
            }
            SupabaseSyncScheduler.triggerImmediate(app)
        }
    }

    fun finishSaleAndClearBasket() {
        transient.update { it.copy(basket = emptyList(), undoStack = emptyList(), activeSheet = null) }
    }

    // --- TO BUY ---
    fun openSnapToBuy() {
        transient.update { it.copy(activeSheet = ActiveSheet.SnapToBuy()) }
    }

    fun updateSnapToBuy(transform: (ActiveSheet.SnapToBuy) -> ActiveSheet.SnapToBuy) {
        transient.update { state ->
            val current = state.activeSheet as? ActiveSheet.SnapToBuy ?: return@update state
            state.copy(activeSheet = transform(current))
        }
    }

    fun saveToBuyNote(photoPath: String, label: String, tag: String) {
        viewModelScope.launch {
            repo.addToBuyNote(photoPath, label, tag)
            transient.update { it.copy(activeSheet = null, toastMessage = "Saved to To Buy") }
            SupabaseSyncScheduler.triggerImmediate(app)
        }
    }

    fun toggleToBuyBought(item: ToBuyEntity) {
        viewModelScope.launch {
            repo.setToBuyBought(item.id, !item.bought)
            SupabaseSyncScheduler.triggerImmediate(app)
        }
    }

    // --- OWNER VAULT LOCK ---
    fun unlockOwnerBiometric() {
        transient.update { it.copy(ownerUnlocked = true, showPinPad = false, pinInput = "", pinWrongError = false) }
    }

    fun togglePinPad(show: Boolean) {
        transient.update { it.copy(showPinPad = show, pinInput = "", pinWrongError = false) }
    }

    fun onPinKey(key: String): Boolean {
        val current = transient.value.pinInput
        val next = when (key) {
            "C" -> ""
            "⌫" -> current.dropLast(1)
            else -> if (current.length < 4) current + key else current
        }
        if (next.length == 4) {
            return if (prefs.verifyOwnerPin(next)) {
                transient.update { it.copy(ownerUnlocked = true, showPinPad = false, pinInput = "", pinWrongError = false) }
                true
            } else {
                transient.update { it.copy(pinInput = "", pinWrongError = true) }
                false
            }
        } else {
            transient.update { it.copy(pinInput = next, pinWrongError = false) }
            return false
        }
    }

    fun lockOwnerVault() {
        transient.update {
            it.copy(
                ownerUnlocked = false,
                showPinPad = false,
                pinInput = "",
                activeTab = MainTab.COUNTER,
                activeSheet = null,
            )
        }
    }

    fun selectOwnerSubTab(subTab: OwnerSubTab) {
        transient.update { it.copy(ownerSubTab = subTab) }
    }

    fun updateOwnerPin(newPin: String) {
        if (newPin.length == 4 && newPin.all { it.isDigit() }) {
            prefs.setOwnerPin(newPin)
            showToast("Owner PIN updated")
        }
    }

    // --- OWNER RETURNS ---
    fun openSnapReturn() {
        transient.update { it.copy(activeSheet = ActiveSheet.SnapReturn()) }
    }

    fun updateSnapReturn(transform: (ActiveSheet.SnapReturn) -> ActiveSheet.SnapReturn) {
        transient.update { state ->
            val current = state.activeSheet as? ActiveSheet.SnapReturn ?: return@update state
            state.copy(activeSheet = transform(current))
        }
    }

    fun saveStockReturn(photoPath: String, label: String, supplier: String, reason: String, value: Int) {
        viewModelScope.launch {
            repo.addStockReturn(photoPath, label, supplier, reason, value)
            transient.update { it.copy(activeSheet = null, toastMessage = "Stock return saved") }
            SupabaseSyncScheduler.triggerImmediate(app)
        }
    }

    fun toggleReturnCredited(ret: StockReturnEntity) {
        viewModelScope.launch {
            repo.setReturnCredited(ret.id, !ret.credited)
            SupabaseSyncScheduler.triggerImmediate(app)
        }
    }

    // --- OWNER CREDITORS & CUSTOMERS ---
    fun openAddCreditor() {
        transient.update { it.copy(activeSheet = ActiveSheet.AddCreditor) }
    }

    fun saveCreditor(name: String, note: String, balance: Int) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.addCreditor(name, note, balance)
            transient.update { it.copy(activeSheet = null, toastMessage = "Supplier added") }
            SupabaseSyncScheduler.triggerImmediate(app)
        }
    }

    fun payCreditor(creditorId: String, amount: Int) {
        if (amount <= 0) return
        viewModelScope.launch {
            repo.recordCreditorPayment(creditorId, amount)
            transient.update { it.copy(activeSheet = null, toastMessage = "Payment recorded") }
            SupabaseSyncScheduler.triggerImmediate(app)
        }
    }

    fun openLedgerAdjust(isSupplier: Boolean, id: String, name: String, currentBalance: Int) {
        transient.update {
            it.copy(
                activeSheet = ActiveSheet.LedgerAdjust(
                    isSupplier = isSupplier,
                    id = id,
                    name = name,
                    currentBalance = currentBalance,
                ),
            )
        }
    }

    fun openAddCustomer() {
        transient.update { it.copy(activeSheet = ActiveSheet.AddCustomer) }
    }

    fun saveCustomer(name: String, note: String, openingBalance: Int) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.addCustomer(name, note, openingBalance)
            transient.update { it.copy(activeSheet = null, toastMessage = "Customer added") }
            SupabaseSyncScheduler.triggerImmediate(app)
        }
    }

    fun collectFromCustomer(customerId: String, amount: Int) {
        if (amount <= 0) return
        viewModelScope.launch {
            repo.recordCustomerCollection(customerId, amount)
            transient.update { it.copy(activeSheet = null, toastMessage = "Collection recorded") }
            SupabaseSyncScheduler.triggerImmediate(app)
        }
    }

    // --- OWNER CATALOGUE & SHELVES ---
    fun openAddEditItem(existing: ItemWithVariants? = null) {
        transient.update { it.copy(activeSheet = ActiveSheet.AddEditItem(existing = existing)) }
    }

    fun updateAddEditItemPhoto(photoPath: String) {
        transient.update { state ->
            val current = state.activeSheet as? ActiveSheet.AddEditItem ?: return@update state
            state.copy(activeSheet = current.copy(overridePhotoPath = photoPath))
        }
    }

    fun saveItem(
        existingId: String?,
        photoPath: String,
        mainName: String,
        altNames: String,
        shelfId: String,
        favorite: Boolean,
        barcode: String?,
        pricingType: PricingType,
        sellingPrice: Int,
        wholesaleCost: Int?,
        unitLabel: String,
        variants: List<Pair<String, Int>>,
    ) {
        viewModelScope.launch {
            repo.saveItem(
                existingId = existingId,
                photoPath = photoPath,
                mainName = mainName,
                altNames = altNames,
                shelfId = shelfId,
                favorite = favorite,
                barcode = barcode,
                pricingType = pricingType,
                sellingPrice = sellingPrice,
                wholesaleCost = wholesaleCost,
                unitLabel = unitLabel,
                variants = variants,
            )
            transient.update { it.copy(activeSheet = null, toastMessage = "$mainName saved") }
            SupabaseSyncScheduler.triggerImmediate(app)
        }
    }

    fun removeItem(itemId: String) {
        viewModelScope.launch {
            repo.removeItem(itemId)
            transient.update { it.copy(activeSheet = null, toastMessage = "Item removed") }
            SupabaseSyncScheduler.triggerImmediate(app)
        }
    }

    fun addShelf(name: String) {
        val current = uiState.value.shelves
        viewModelScope.launch {
            repo.addShelf(name, current.size)
            showToast("Shelf added")
        }
    }

    fun moveShelf(index: Int, delta: Int) {
        val current = uiState.value.shelves
        viewModelScope.launch {
            repo.moveShelf(current, index, delta)
        }
    }

    // --- MEDIA COMPRESSION HELPERS ---
    suspend fun importUriAsWebp(uri: Uri): String = photoStorage.saveSquareWebpFromUri(uri)
    suspend fun importCameraFileAsWebp(file: File): String = photoStorage.saveSquareWebpFromFile(file)

    // --- ACCOUNTS, ROLES & ONBOARDING ---
    fun clearAuthFeedback() {
        transient.update { it.copy(authError = null, authNotice = null) }
    }

    fun continueOfflineOnboarding(
        role: UserRole,
        displayName: String,
        storeCode: String,
        preloadSampleCatalog: Boolean,
    ) {
        val cleanCode = storeCode.trim().uppercase().ifBlank { "CHAHAL-01" }
        val cleanName = displayName.trim().ifBlank {
            if (role == UserRole.ADMIN) "Store Admin" else "Counter Staff"
        }
        prefs.saveAccountSession(
            AccountSession(
                displayName = cleanName,
                role = role,
                storeCode = cleanCode,
                isSignedIn = true,
                isOfflineLocal = true,
            ),
        )
        prefs.setOnboardingCompleted(true)
        transient.update {
            it.copy(
                activeTab = MainTab.COUNTER,
                ownerUnlocked = false,
                authError = null,
                authNotice = null,
                toastMessage = if (role == UserRole.ADMIN) "Signed in as Admin · $cleanName" else "Counter Mode · $cleanName",
            )
        }
        if (preloadSampleCatalog) {
            viewModelScope.launch {
                repo.populateMockData()
            }
        }
    }

    fun signInWithSupabase(
        email: String,
        password: String,
        overrideUrl: String = "",
        overrideAnonKey: String = "",
        storeCode: String = "",
    ) {
        val currentPrefs = prefs.state.value
        val url = overrideUrl.trim().ifBlank { currentPrefs.supabaseUrl }
        val key = overrideAnonKey.trim().ifBlank { currentPrefs.supabaseAnonKey }
        val code = storeCode.trim().uppercase().ifBlank { currentPrefs.storeCode }
        if (overrideUrl.isNotBlank() || overrideAnonKey.isNotBlank()) {
            prefs.updateSyncConfig(code, url, key)
        }
        viewModelScope.launch {
            transient.update { it.copy(authBusy = true, authError = null, authNotice = null) }
            when (val res = SupabaseAuthClient.signInWithPassword(url, key, email, password, code)) {
                is AuthOutcome.Success -> {
                    prefs.saveAccountSession(res.session)
                    prefs.setOnboardingCompleted(true)
                    transient.update {
                        it.copy(
                            authBusy = false,
                            activeTab = MainTab.COUNTER,
                            ownerUnlocked = false,
                            toastMessage = res.message,
                        )
                    }
                    SupabaseSyncScheduler.triggerImmediate(app)
                }
                is AuthOutcome.PendingEmailVerification -> {
                    transient.update {
                        it.copy(
                            authBusy = false,
                            authNotice = "Check ${res.email} to confirm your account, then sign in.",
                        )
                    }
                }
                is AuthOutcome.Error -> {
                    transient.update { it.copy(authBusy = false, authError = res.message) }
                }
            }
        }
    }

    fun signUpWithSupabase(
        email: String,
        password: String,
        displayName: String,
        storeCode: String,
        overrideUrl: String = "",
        overrideAnonKey: String = "",
    ) {
        val currentPrefs = prefs.state.value
        val url = overrideUrl.trim().ifBlank { currentPrefs.supabaseUrl }
        val key = overrideAnonKey.trim().ifBlank { currentPrefs.supabaseAnonKey }
        val code = storeCode.trim().uppercase().ifBlank { currentPrefs.storeCode }
        if (overrideUrl.isNotBlank() || overrideAnonKey.isNotBlank()) {
            prefs.updateSyncConfig(code, url, key)
        }
        viewModelScope.launch {
            transient.update { it.copy(authBusy = true, authError = null, authNotice = null) }
            when (val res = SupabaseAuthClient.signUp(url, key, email, password, displayName, code)) {
                is AuthOutcome.Success -> {
                    prefs.saveAccountSession(res.session)
                    prefs.setOnboardingCompleted(true)
                    transient.update {
                        it.copy(
                            authBusy = false,
                            activeTab = MainTab.COUNTER,
                            ownerUnlocked = false,
                            toastMessage = res.message,
                        )
                    }
                    SupabaseSyncScheduler.triggerImmediate(app)
                }
                is AuthOutcome.PendingEmailVerification -> {
                    transient.update {
                        it.copy(
                            authBusy = false,
                            authNotice = "Confirmation link sent to ${res.email}. Confirm email, then sign in.",
                        )
                    }
                }
                is AuthOutcome.Error -> {
                    transient.update { it.copy(authBusy = false, authError = res.message) }
                }
            }
        }
    }

    fun switchLocalRole(role: UserRole) {
        prefs.switchLocalRole(role)
        transient.update {
            it.copy(
                activeTab = if (role == UserRole.STAFF && it.activeTab == MainTab.OWNER) MainTab.COUNTER else it.activeTab,
                ownerUnlocked = if (role == UserRole.STAFF) false else it.ownerUnlocked,
                displayMenuOpen = false,
                toastMessage = if (role == UserRole.ADMIN) "Switched to Admin (Owner tab visible)" else "Switched to Staff (Owner tab hidden)",
            )
        }
    }

    fun openOnboarding() {
        prefs.setOnboardingCompleted(false)
        transient.update { it.copy(displayMenuOpen = false, activeSheet = null, authError = null, authNotice = null) }
    }

    fun signOut() {
        prefs.signOut()
        prefs.setOnboardingCompleted(false)
        transient.update {
            it.copy(
                activeTab = MainTab.COUNTER,
                ownerUnlocked = false,
                displayMenuOpen = false,
                activeSheet = null,
                toastMessage = "Signed out",
            )
        }
    }

    // --- SYNC CONFIG ---
    fun updateSyncConfig(storeCode: String, url: String, key: String) {
        prefs.updateSyncConfig(storeCode, url, key)
        showToast("Sync config saved")
    }

    fun syncNow() {
        SupabaseSyncScheduler.triggerImmediate(app)
        showToast("Sync queued")
    }
}

private data class DbPart1(
    val shelves: List<ShelfEntity>,
    val items: List<ItemWithVariants>,
    val held: List<HeldBasketEntity>,
    val recent: List<SaleEntity>,
    val today: List<SaleEntity>,
)

private data class DbPart2(
    val toBuy: List<ToBuyEntity>,
    val returns: List<StockReturnEntity>,
    val creditors: List<CreditorEntity>,
    val customers: List<CustomerEntity>,
    val pendingSyncCount: Int,
)
