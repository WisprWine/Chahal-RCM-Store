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
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Calendar
import java.util.UUID

sealed interface BarcodeLookupResult {
    data class SingleOrLoose(val item: ItemEntity) : BarcodeLookupResult
    data class SpecificVariant(val item: ItemEntity, val variant: ItemVariantEntity) : BarcodeLookupResult
}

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
    val customers: Flow<List<CustomerEntity>> = db.ledgerDao().observeCustomers()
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

    suspend fun findByBarcode(barcode: String): BarcodeLookupResult? {
        val clean = barcode.trim()
        if (clean.isEmpty()) return null
        val itemMatch = db.itemDao().findByBarcode(clean)
        if (itemMatch != null) return BarcodeLookupResult.SingleOrLoose(itemMatch)
        val variantMatch = db.itemDao().findVariantByBarcode(clean) ?: return null
        val parent = db.itemDao().findById(variantMatch.itemId) ?: return null
        return BarcodeLookupResult.SpecificVariant(parent, variantMatch)
    }

    suspend fun recordSale(
        lines: List<SaleLineSnapshot>,
        paymentMethod: PaymentMethod,
        cashReceived: Int,
        customerId: String?,
    ) {
        val now = System.currentTimeMillis()
        val total = lines.sumOf { it.unitPrice * it.qty }
        val estCost = lines.sumOf { (it.unitCost ?: (it.unitPrice * 84 / 100)) * it.qty }
        val summary = lines.joinToString(", ") {
            if (it.qty > 1) "${it.label} × ${it.qty}" else it.label
        }
        val change = if (paymentMethod == PaymentMethod.CASH) (cashReceived - total).coerceAtLeast(0) else 0
        val saleId = UUID.randomUUID().toString()
        val linesJson = json.encodeToString(lines)

        val sale = SaleEntity(
            id = saleId,
            createdAt = now,
            deviceLabel = Build.MODEL ?: "Counter Phone",
            linesJson = linesJson,
            summaryText = summary,
            totalAmount = total,
            estimatedCost = estCost,
            paymentMethod = paymentMethod,
            cashReceived = if (paymentMethod == PaymentMethod.CASH) cashReceived else total,
            changeReturned = change,
            customerId = customerId,
            syncStatus = SyncStatus.PENDING,
        )
        db.saleDao().insertSale(sale)

        if (paymentMethod == PaymentMethod.TAB && customerId != null) {
            db.ledgerDao().adjustCustomerBalance(customerId, total, now)
            val entry = TabEntryEntity(
                id = UUID.randomUUID().toString(),
                customerId = customerId,
                amountDelta = total,
                note = summary,
                recordedBy = Build.MODEL ?: "Counter",
                createdAt = now,
            )
            db.ledgerDao().insertTabEntry(entry)
            enqueue("tab_entries", entry.id, "UPSERT") {
                put("id", entry.id)
                put("customer_id", customerId)
                put("amount_delta", total)
                put("note", summary)
                put("created_at", now)
            }
        }

        enqueue("sales", saleId, "UPSERT") {
            put("id", saleId)
            put("created_at", now)
            put("device_label", sale.deviceLabel)
            put("total_amount", total)
            put("estimated_cost", estCost)
            put("payment_method", paymentMethod.name)
            put("summary_text", summary)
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
            put("label", note.label)
            put("tag", tag)
            put("bought", false)
            put("updated_at", now)
        }
    }

    suspend fun setToBuyBought(id: String, bought: Boolean) {
        val now = System.currentTimeMillis()
        db.toBuyDao().setBought(id, bought, now)
        enqueue("to_buy_notes", id, "PATCH") {
            put("id", id)
            put("bought", bought)
            put("updated_at", now)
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
            put("label", ret.label)
            put("supplier_name", ret.supplierName)
            put("reason", reason)
            put("approx_value", ret.approxValue)
            put("credited", false)
            put("updated_at", now)
        }
    }

    suspend fun setReturnCredited(id: String, credited: Boolean) {
        val now = System.currentTimeMillis()
        db.stockReturnDao().setCredited(id, credited, now)
        enqueue("stock_returns", id, "PATCH") {
            put("id", id)
            put("credited", credited)
            put("updated_at", now)
        }
    }

    suspend fun addCreditor(name: String, note: String, initialBalance: Int) {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val creditor = CreditorEntity(id, name.trim(), note.trim(), initialBalance.coerceAtLeast(0), now)
        db.ledgerDao().upsertCreditor(creditor)
        enqueue("creditors", id, "UPSERT") {
            put("id", id)
            put("name", creditor.name)
            put("note", creditor.note)
            put("balance", creditor.balance)
            put("updated_at", now)
        }
    }

    suspend fun recordCreditorPayment(creditorId: String, amountPaid: Int, note: String = "Paid") {
        if (amountPaid <= 0) return
        val now = System.currentTimeMillis()
        db.ledgerDao().adjustCreditorBalance(creditorId, -amountPaid, now)
        val txn = CreditorTxnEntity(UUID.randomUUID().toString(), creditorId, -amountPaid, note, now)
        db.ledgerDao().insertCreditorTxn(txn)
        enqueue("creditor_txns", txn.id, "UPSERT") {
            put("id", txn.id)
            put("creditor_id", creditorId)
            put("amount_delta", -amountPaid)
            put("created_at", now)
        }
    }

    suspend fun addCustomer(name: String, note: String, openingBalance: Int = 0) {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val customer = CustomerEntity(id, name.trim(), note.trim(), openingBalance.coerceAtLeast(0), now)
        db.ledgerDao().upsertCustomer(customer)
        enqueue("customers", id, "UPSERT") {
            put("id", id)
            put("name", customer.name)
            put("note", customer.note)
            put("balance", customer.balance)
            put("updated_at", now)
        }
    }

    suspend fun recordCustomerCollection(customerId: String, amountCollected: Int) {
        if (amountCollected <= 0) return
        val now = System.currentTimeMillis()
        db.ledgerDao().adjustCustomerBalance(customerId, -amountCollected, now)
        val entry = TabEntryEntity(
            id = UUID.randomUUID().toString(),
            customerId = customerId,
            amountDelta = -amountCollected,
            note = "Payment received",
            recordedBy = "Owner",
            createdAt = now,
        )
        db.ledgerDao().insertTabEntry(entry)
        enqueue("tab_entries", entry.id, "UPSERT") {
            put("id", entry.id)
            put("customer_id", customerId)
            put("amount_delta", -amountCollected)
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
            put("main_name", item.mainName)
            put("alt_names", item.altNames)
            put("shelf_id", shelfId)
            put("pricing_type", pricingType.name)
            put("selling_price", item.sellingPrice)
            put("updated_at", now)
        }
    }

    suspend fun removeItem(itemId: String) {
        val now = System.currentTimeMillis()
        db.itemDao().softDeleteItem(itemId, now)
        enqueue("items", itemId, "DELETE") {
            put("id", itemId)
            put("active", false)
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
        enqueue("shelves", id, "UPSERT") {
            put("id", id)
            put("name_en", clean)
            put("sort_order", currentCount)
            put("updated_at", now)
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
