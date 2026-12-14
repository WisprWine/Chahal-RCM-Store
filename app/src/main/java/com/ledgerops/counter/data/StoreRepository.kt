package com.ledgerops.counter.data

import android.content.Context
import android.os.Build
import com.ledgerops.counter.core.database.CreditorEntity
import com.ledgerops.counter.core.database.CreditorTxnEntity
import com.ledgerops.counter.core.database.CustomerEntity
import com.ledgerops.counter.core.database.DevSeedData
import com.ledgerops.counter.core.database.HeldBasketEntity
import com.ledgerops.counter.core.database.ItemEntity
import com.ledgerops.counter.core.database.ItemVariantEntity
import com.ledgerops.counter.core.database.ItemWithVariants
import com.ledgerops.counter.core.database.PaymentMethod
import com.ledgerops.counter.core.database.PricingType
import com.ledgerops.counter.core.database.SaleEntity
import com.ledgerops.counter.core.database.SaleLineSnapshot
import com.ledgerops.counter.core.database.ShelfEntity
import com.ledgerops.counter.core.database.StockReturnEntity
import com.ledgerops.counter.core.database.StoreDatabase
import com.ledgerops.counter.core.database.SyncOutboxEntity
import com.ledgerops.counter.core.database.SyncStatus
import com.ledgerops.counter.core.database.TabEntryEntity
import com.ledgerops.counter.core.database.ToBuyEntity
import com.ledgerops.counter.core.media.PhotoStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Calendar
import java.util.UUID

class StoreRepository(
    private val context: Context,
    private val db: StoreDatabase,
    val photoStorage: PhotoStorage,
) {
    private val json = Json { ignoreUnknownKeys = true }

    val shelves: Flow<List<ShelfEntity>> = db.shelfDao().observeShelves()
    val activeItems: Flow<List<ItemWithVariants>> = db.itemDao().observeActiveItems()
    val recentSales: Flow<List<SaleEntity>> = db.saleDao().observeRecentSales()
    val heldBaskets: Flow<List<HeldBasketEntity>> = db.saleDao().observeHeldBaskets()
    val toBuyNotes: Flow<List<ToBuyEntity>> = db.toBuyDao().observeToBuy()
    val stockReturns: Flow<List<StockReturnEntity>> = db.stockReturnDao().observeReturns()
    val creditors: Flow<List<CreditorEntity>> = db.ledgerDao().observeCreditors()
    val creditorTxns: Flow<List<CreditorTxnEntity>> = db.ledgerDao().observeAllCreditorTxns()
    val customers: Flow<List<CustomerEntity>> = db.ledgerDao().observeCustomers()
    val tabEntries: Flow<List<TabEntryEntity>> = db.ledgerDao().observeAllTabEntries()
    val pendingSyncCount: Flow<Int> = db.syncOutboxDao().observePendingCount()

    fun observeTodaySales(): Flow<List<SaleEntity>> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return db.saleDao().observeSalesSince(cal.timeInMillis)
    }

    suspend fun ensureInitialized() {
        DevSeedData.ensureSeeded(context, db, photoStorage)
    }

    suspend fun populateMockData() {
        DevSeedData.populateMockPack(db, photoStorage)
    }

    suspend fun recordSale(
        lines: List<SaleLineSnapshot>,
        paymentMethod: PaymentMethod,
        cashReceived: Int,
        customerId: String?,
        recordedBy: String = Build.MODEL ?: "Counter",
    ) {
        val now = System.currentTimeMillis()
        val total = lines.sumOf { it.unitPrice * it.qty }
        val estCost = lines.sumOf { (it.unitCost ?: it.unitPrice) * it.qty }
        val summary = lines.joinToString(", ") {
            if (it.qty > 1) "${it.qty}× ${it.label}" else it.label
        }
        val change = if (paymentMethod == PaymentMethod.CASH) (cashReceived - total).coerceAtLeast(0) else 0
        val resolvedCashReceived = if (paymentMethod == PaymentMethod.CASH) cashReceived else total
        val saleId = UUID.randomUUID().toString()
        val linesJson = json.encodeToString(lines)
        val deviceLabel = recordedBy.ifBlank { Build.MODEL ?: "Counter Phone" }

        val sale = SaleEntity(
            id = saleId,
            createdAt = now,
            deviceLabel = deviceLabel,
            linesJson = linesJson,
            summaryText = summary,
            totalAmount = total,
            estimatedCost = estCost,
            paymentMethod = paymentMethod,
            cashReceived = resolvedCashReceived,
            changeReturned = change,
            customerId = customerId,
            syncStatus = SyncStatus.PENDING,
        )
        db.saleDao().insertSale(sale)

        if (paymentMethod == PaymentMethod.TAB && customerId != null) {
            db.ledgerDao().adjustCustomerBalance(customerId, total, now)
            val customer = db.ledgerDao().getCustomersRaw().firstOrNull { it.id == customerId }
            if (customer != null) {
                enqueueCustomer(customer)
            }
            val entry = TabEntryEntity(
                id = UUID.randomUUID().toString(),
                customerId = customerId,
                amountDelta = total,
                note = summary,
                recordedBy = deviceLabel,
                createdAt = now,
            )
            db.ledgerDao().insertTabEntry(entry)
            enqueue("tab_entries", entry.id, "UPSERT") {
                put("id", entry.id)
                put("customer_id", customerId)
                put("amount_delta", total)
                put("note", summary)
                put("recorded_by", entry.recordedBy)
                put("created_at", now)
            }
        }

        enqueue("sales", saleId, "UPSERT") {
            put("id", saleId)
            put("created_at", now)
            put("total_amount", total)
            put("estimated_cost", estCost)
            put("payment_method", paymentMethod.name)
            put("cash_received", resolvedCashReceived)
            put("change_given", change)
            if (customerId != null) put("customer_id", customerId) else put("customer_id", JsonNull)
            put("lines_json", linesJson)
            put("summary_text", summary)
            put("device_label", deviceLabel)
        }
    }

    suspend fun parkBasket(lines: List<SaleLineSnapshot>) {
        if (lines.isEmpty()) return
        val now = System.currentTimeMillis()
        val held = HeldBasketEntity(
            id = UUID.randomUUID().toString(),
            createdAt = now,
            linesJson = json.encodeToString(lines),
            totalAmount = lines.sumOf { it.unitPrice * it.qty },
            itemCount = lines.sumOf { it.qty },
        )
        db.saleDao().insertHeldBasket(held)
    }

    suspend fun popHeldBasket(id: String, linesJson: String): List<SaleLineSnapshot> {
        db.saleDao().deleteHeldBasket(id)
        return runCatching { json.decodeFromString<List<SaleLineSnapshot>>(linesJson) }
            .getOrDefault(emptyList())
    }

    suspend fun addToBuyNote(photoPath: String, label: String, tag: String, createdBy: String = "Counter") {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val note = ToBuyEntity(
            id = id,
            photoPath = photoPath,
            label = label.trim().ifEmpty { tag },
            tag = tag,
            createdBy = createdBy,
            bought = false,
            createdAt = now,
            updatedAt = now,
        )
        db.toBuyDao().upsert(note)
        enqueue("to_buy_notes", id, "UPSERT") {
            put("id", id)
            put("created_at", now)
            put("updated_at", now)
            put("photo_path", note.photoPath)
            put("label", note.label)
            put("tag", tag)
            put("created_by", note.createdBy)
            put("bought", false)
            put("deleted", false)
        }
    }

    suspend fun setToBuyBought(id: String, bought: Boolean) {
        val now = System.currentTimeMillis()
        db.toBuyDao().setBought(id, bought, now)
        val note = db.toBuyDao().getAllRaw().firstOrNull { it.id == id } ?: return
        enqueue("to_buy_notes", id, "UPSERT") {
            put("id", id)
            put("created_at", note.createdAt)
            put("updated_at", now)
            put("photo_path", note.photoPath)
            put("label", note.label)
            put("tag", note.tag)
            put("created_by", note.createdBy)
            put("bought", bought)
            put("deleted", false)
        }
    }

    suspend fun deleteToBuyNote(id: String) {
        val now = System.currentTimeMillis()
        db.toBuyDao().softDelete(id, now)
        val note = db.toBuyDao().getAllRaw().firstOrNull { it.id == id }
        enqueue("to_buy_notes", id, "DELETE") {
            put("id", id)
            put("created_at", note?.createdAt ?: now)
            put("updated_at", now)
            put("label", note?.label ?: "")
            put("deleted", true)
        }
    }

    suspend fun addStockReturn(
        photoPath: String,
        label: String,
        supplierName: String,
        reason: String,
        approxValue: Int,
    ) {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val ret = StockReturnEntity(
            id = id,
            photoPath = photoPath,
            label = label.trim().ifEmpty { reason },
            supplierName = supplierName.trim().ifEmpty { "Main Depot" },
            reason = reason,
            approxValue = approxValue.coerceAtLeast(0),
            credited = false,
            createdAt = now,
            updatedAt = now,
        )
        db.stockReturnDao().upsert(ret)
        enqueue("stock_returns", id, "UPSERT") {
            put("id", id)
            put("created_at", now)
            put("updated_at", now)
            put("photo_path", ret.photoPath)
            put("label", ret.label)
            put("reason", reason)
            put("supplier", ret.supplierName)
            put("value_amount", ret.approxValue)
            put("credited", false)
            put("deleted", false)
        }
    }

    suspend fun setReturnCredited(id: String, credited: Boolean) {
        val now = System.currentTimeMillis()
        db.stockReturnDao().setCredited(id, credited, now)
        val ret = db.stockReturnDao().getAllRaw().firstOrNull { it.id == id } ?: return
        enqueue("stock_returns", id, "UPSERT") {
            put("id", id)
            put("created_at", ret.createdAt)
            put("updated_at", now)
            put("photo_path", ret.photoPath)
            put("label", ret.label)
            put("reason", ret.reason)
            put("supplier", ret.supplierName)
            put("value_amount", ret.approxValue)
            put("credited", credited)
            put("deleted", false)
        }
    }

    suspend fun deleteStockReturn(id: String) {
        val now = System.currentTimeMillis()
        db.stockReturnDao().softDelete(id, now)
        val ret = db.stockReturnDao().getAllRaw().firstOrNull { it.id == id }
        enqueue("stock_returns", id, "DELETE") {
            put("id", id)
            put("created_at", ret?.createdAt ?: now)
            put("updated_at", now)
            put("label", ret?.label ?: "")
            put("deleted", true)
        }
    }

    suspend fun addCreditor(name: String, note: String, notebookPage: String, initialBalance: Int) {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val creditor = CreditorEntity(
            id = id,
            name = name.trim(),
            note = note.trim(),
            balance = initialBalance.coerceAtLeast(0),
            updatedAt = now,
            notebookPage = notebookPage.trim(),
        )
        db.ledgerDao().upsertCreditor(creditor)
        enqueueCreditor(creditor)
        if (creditor.balance > 0) {
            val txn = CreditorTxnEntity(UUID.randomUUID().toString(), id, creditor.balance, "Opening balance", now)
            db.ledgerDao().insertCreditorTxn(txn)
            enqueue("creditor_txns", txn.id, "UPSERT") {
                put("id", txn.id)
                put("creditor_id", id)
                put("amount_delta", txn.amountDelta)
                put("note", txn.note)
                put("created_at", now)
            }
        }
    }

    suspend fun updateCreditorDetails(id: String, name: String, note: String, notebookPage: String) {
        val now = System.currentTimeMillis()
        db.ledgerDao().updateCreditorDetails(id, name.trim(), note.trim(), notebookPage.trim(), now)
        db.ledgerDao().getCreditorsRaw().firstOrNull { it.id == id }?.let { enqueueCreditor(it) }
    }

    suspend fun deleteCreditor(id: String) {
        val now = System.currentTimeMillis()
        db.ledgerDao().softDeleteCreditor(id, now)
        db.ledgerDao().getCreditorsRaw().firstOrNull { it.id == id }?.let {
            enqueueCreditor(it, deleted = true)
        }
    }

    suspend fun recordCreditorPayment(creditorId: String, amountPaid: Int, note: String = "Paid") {
        if (amountPaid <= 0) return
        val now = System.currentTimeMillis()
        db.ledgerDao().adjustCreditorBalance(creditorId, -amountPaid, now)
        db.ledgerDao().getCreditorsRaw().firstOrNull { it.id == creditorId }?.let { enqueueCreditor(it) }
        val txn = CreditorTxnEntity(UUID.randomUUID().toString(), creditorId, -amountPaid, note, now)
        db.ledgerDao().insertCreditorTxn(txn)
        enqueue("creditor_txns", txn.id, "UPSERT") {
            put("id", txn.id)
            put("creditor_id", creditorId)
            put("amount_delta", -amountPaid)
            put("note", note)
            put("created_at", now)
        }
    }

    suspend fun addCustomer(name: String, note: String, notebookPage: String, openingBalance: Int = 0) {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val customer = CustomerEntity(
            id = id,
            name = name.trim(),
            note = note.trim(),
            balance = openingBalance.coerceAtLeast(0),
            updatedAt = now,
            notebookPage = notebookPage.trim(),
        )
        db.ledgerDao().upsertCustomer(customer)
        enqueueCustomer(customer)
        if (customer.balance > 0) {
            val entry = TabEntryEntity(
                id = UUID.randomUUID().toString(),
                customerId = id,
                amountDelta = customer.balance,
                note = "Opening khata",
                recordedBy = "Owner",
                createdAt = now,
            )
            db.ledgerDao().insertTabEntry(entry)
            enqueue("tab_entries", entry.id, "UPSERT") {
                put("id", entry.id)
                put("customer_id", id)
                put("amount_delta", entry.amountDelta)
                put("note", entry.note)
                put("recorded_by", entry.recordedBy)
                put("created_at", now)
            }
        }
    }

    suspend fun updateCustomerDetails(id: String, name: String, note: String, notebookPage: String) {
        val now = System.currentTimeMillis()
        db.ledgerDao().updateCustomerDetails(id, name.trim(), note.trim(), notebookPage.trim(), now)
        db.ledgerDao().getCustomersRaw().firstOrNull { it.id == id }?.let { enqueueCustomer(it) }
    }

    suspend fun deleteCustomer(id: String) {
        val now = System.currentTimeMillis()
        db.ledgerDao().softDeleteCustomer(id, now)
        db.ledgerDao().getCustomersRaw().firstOrNull { it.id == id }?.let {
            enqueueCustomer(it, deleted = true)
        }
    }

    suspend fun recordCustomerCollection(customerId: String, amountCollected: Int, recordedBy: String = "Owner") {
        if (amountCollected <= 0) return
        val now = System.currentTimeMillis()
        db.ledgerDao().adjustCustomerBalance(customerId, -amountCollected, now)
        db.ledgerDao().getCustomersRaw().firstOrNull { it.id == customerId }?.let { enqueueCustomer(it) }
        val entry = TabEntryEntity(
            id = UUID.randomUUID().toString(),
            customerId = customerId,
            amountDelta = -amountCollected,
            note = "Payment received",
            recordedBy = recordedBy,
            createdAt = now,
        )
        db.ledgerDao().insertTabEntry(entry)
        enqueue("tab_entries", entry.id, "UPSERT") {
            put("id", entry.id)
            put("customer_id", customerId)
            put("amount_delta", -amountCollected)
            put("note", entry.note)
            put("recorded_by", recordedBy)
            put("created_at", now)
        }
    }

    suspend fun saveItem(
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
        val now = System.currentTimeMillis()
        val itemId = existingId ?: UUID.randomUUID().toString()
        val resolvedPrice = when (pricingType) {
            PricingType.VARIANTS -> variants.firstOrNull()?.second ?: sellingPrice
            else -> sellingPrice
        }
        val item = ItemEntity(
            id = itemId,
            photoPath = photoPath,
            mainName = mainName.trim(),
            altNames = altNames.trim(),
            shelfId = shelfId,
            favorite = favorite,
            barcode = barcode?.trim()?.takeIf { it.isNotEmpty() },
            pricingType = pricingType,
            sellingPrice = resolvedPrice.coerceAtLeast(1),
            wholesaleCost = wholesaleCost,
            unitLabel = unitLabel.trim(),
            active = true,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING,
        )
        val variantEntities = if (pricingType == PricingType.VARIANTS) {
            variants.mapIndexed { idx, (label, price) ->
                ItemVariantEntity(
                    id = "${itemId}_v_$idx",
                    itemId = itemId,
                    label = label.trim(),
                    sellingPrice = price.coerceAtLeast(1),
                    wholesaleCost = null,
                    barcode = null,
                    sortOrder = idx,
                    updatedAt = now,
                )
            }
        } else {
            emptyList()
        }
        db.itemDao().saveItemWithVariants(item, variantEntities)
        enqueue("items", itemId, "UPSERT") {
            put("id", itemId)
            put("shelf_id", shelfId)
            put("main_name", item.mainName)
            put("alt_names", item.altNames)
            put("pricing_type", pricingType.name)
            put("selling_price", item.sellingPrice)
            if (item.wholesaleCost != null) put("wholesale_cost", item.wholesaleCost) else put("wholesale_cost", JsonNull)
            put("unit_label", item.unitLabel)
            put("photo_path", item.photoPath)
            put("favorite", item.favorite)
            put("archived", false)
            put("updated_at", now)
        }
        variantEntities.forEach { v ->
            enqueue("item_variants", v.id, "UPSERT") {
                put("id", v.id)
                put("item_id", itemId)
                put("label", v.label)
                put("selling_price", v.sellingPrice)
                put("sort_order", v.sortOrder)
                put("updated_at", now)
            }
        }
    }

    suspend fun removeItem(itemId: String) {
        val now = System.currentTimeMillis()
        db.itemDao().softDeleteItem(itemId, now)
        val item = db.itemDao().findById(itemId)
        enqueue("items", itemId, "DELETE") {
            put("id", itemId)
            put("shelf_id", item?.shelfId ?: "counter")
            put("main_name", item?.mainName ?: "")
            put("pricing_type", (item?.pricingType ?: PricingType.SINGLE).name)
            put("archived", true)
            put("updated_at", now)
        }
    }

    suspend fun addShelf(nameEn: String, currentCount: Int) {
        val now = System.currentTimeMillis()
        val clean = nameEn.trim()
        if (clean.isEmpty()) return
        val id = UUID.randomUUID().toString()
        val shelf = ShelfEntity(id, clean, clean, currentCount, now)
        db.shelfDao().upsert(shelf)
        enqueueShelf(shelf)
    }

    suspend fun renameShelf(id: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        val now = System.currentTimeMillis()
        db.shelfDao().rename(id, clean, now)
        db.shelfDao().getAllRaw().firstOrNull { it.id == id }?.let { enqueueShelf(it) }
    }

    suspend fun deleteShelf(id: String) {
        val now = System.currentTimeMillis()
        db.shelfDao().softDelete(id, now)
        db.shelfDao().getAllRaw().firstOrNull { it.id == id }?.let {
            enqueueShelf(it, deleted = true)
        }
    }

    suspend fun moveShelf(shelves: List<ShelfEntity>, index: Int, delta: Int) {
        val target = index + delta
        if (index !in shelves.indices || target !in shelves.indices) return
        val mutable = shelves.toMutableList()
        val moved = mutable.removeAt(index)
        mutable.add(target, moved)
        val now = System.currentTimeMillis()
        val updated = mutable.mapIndexed { i, s -> s.copy(sortOrder = i, updatedAt = now, syncStatus = SyncStatus.PENDING) }
        db.shelfDao().upsertAll(updated)
        updated.forEach { enqueueShelf(it) }
    }

    private suspend fun enqueueShelf(shelf: ShelfEntity, deleted: Boolean = false) {
        enqueue("shelves", shelf.id, if (deleted) "DELETE" else "UPSERT") {
            put("id", shelf.id)
            put("name_en", shelf.nameEn)
            put("name_pa", shelf.namePa)
            put("sort_order", shelf.sortOrder)
            put("deleted", deleted)
            put("updated_at", shelf.updatedAt)
        }
    }

    private suspend fun enqueueCreditor(creditor: CreditorEntity, deleted: Boolean = false) {
        enqueue("creditors", creditor.id, if (deleted) "DELETE" else "UPSERT") {
            put("id", creditor.id)
            put("name", creditor.name)
            put("note", creditor.note)
            put("notebook_page", creditor.notebookPage)
            put("balance", creditor.balance)
            put("deleted", deleted)
            put("updated_at", creditor.updatedAt)
        }
    }

    private suspend fun enqueueCustomer(customer: CustomerEntity, deleted: Boolean = false) {
        enqueue("customers", customer.id, if (deleted) "DELETE" else "UPSERT") {
            put("id", customer.id)
            put("name", customer.name)
            put("note", customer.note)
            put("notebook_page", customer.notebookPage)
            put("balance", customer.balance)
            put("deleted", deleted)
            put("updated_at", customer.updatedAt)
        }
    }

    private suspend fun enqueue(
        entityType: String,
        entityId: String,
        operation: String,
        payloadBuilder: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit,
    ) {
        val obj = buildJsonObject(payloadBuilder)
        db.syncOutboxDao().enqueue(
            SyncOutboxEntity(
                id = UUID.randomUUID().toString(),
                entityType = entityType,
                entityId = entityId,
                operation = operation,
                payloadJson = obj.toString(),
                createdAt = System.currentTimeMillis(),
            ),
        )
    }
}
