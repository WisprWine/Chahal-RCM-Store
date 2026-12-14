package com.ledgerops.counter.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ShelfDao {
    @Query("SELECT * FROM shelves WHERE syncStatus != 'DELETED' ORDER BY sortOrder ASC")
    fun observeShelves(): Flow<List<ShelfEntity>>

    @Query("SELECT * FROM shelves")
    suspend fun getAllRaw(): List<ShelfEntity>

    @Query("SELECT COUNT(*) FROM shelves WHERE syncStatus != 'DELETED'")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(shelves: List<ShelfEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(shelf: ShelfEntity)

    @Query("UPDATE shelves SET nameEn = :name, namePa = :name, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun rename(id: String, name: String, now: Long)

    @Query("UPDATE shelves SET updatedAt = :now, syncStatus = 'DELETED' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface ItemDao {
    @Transaction
    @Query("SELECT * FROM items WHERE active = 1 AND syncStatus != 'DELETED' ORDER BY favorite DESC, updatedAt DESC")
    fun observeActiveItems(): Flow<List<ItemWithVariants>>

    @Query("SELECT * FROM items")
    suspend fun getAllRaw(): List<ItemEntity>

    @Query("SELECT * FROM items WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): ItemEntity?

    @Query("SELECT * FROM item_variants WHERE itemId = :itemId ORDER BY sortOrder ASC")
    suspend fun findVariants(itemId: String): List<ItemVariantEntity>

    @Query("SELECT COUNT(*) FROM items WHERE active = 1 AND syncStatus != 'DELETED'")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: ItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(items: List<ItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVariants(variants: List<ItemVariantEntity>)

    @Query("DELETE FROM item_variants WHERE itemId = :itemId")
    suspend fun deleteVariantsForItem(itemId: String)

    @Transaction
    suspend fun saveItemWithVariants(item: ItemEntity, variants: List<ItemVariantEntity>) {
        upsertItem(item)
        deleteVariantsForItem(item.id)
        if (variants.isNotEmpty()) {
            upsertVariants(variants)
        }
    }

    @Query("SELECT * FROM items WHERE shelfId = :shelfId AND active = 1 AND syncStatus != 'DELETED'")
    suspend fun getActiveByShelf(shelfId: String): List<ItemEntity>

    @Query("UPDATE items SET shelfId = :newShelfId, updatedAt = :now, syncStatus = 'PENDING' WHERE shelfId = :oldShelfId AND active = 1 AND syncStatus != 'DELETED'")
    suspend fun reassignShelf(oldShelfId: String, newShelfId: String, now: Long)

    @Query("UPDATE items SET wholesaleCost = :cost WHERE id = :itemId")
    suspend fun updateWholesaleCost(itemId: String, cost: Int?)

    @Query("UPDATE item_variants SET wholesaleCost = :cost WHERE id = :variantId")
    suspend fun updateVariantWholesaleCost(variantId: String, cost: Int?)

    @Query("DELETE FROM item_variants WHERE id IN (:ids)")
    suspend fun deleteVariantsByIds(ids: List<String>)

    @Query("UPDATE items SET active = 0, updatedAt = :now, syncStatus = 'DELETED' WHERE id = :itemId")
    suspend fun softDeleteItem(itemId: String, now: Long)
}

@Dao
interface SaleDao {
    @Query("SELECT * FROM sales ORDER BY createdAt DESC LIMIT 60")
    fun observeRecentSales(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales WHERE createdAt >= :dayStartMillis ORDER BY createdAt DESC")
    fun observeSalesSince(dayStartMillis: Long): Flow<List<SaleEntity>>

    @Query("SELECT id FROM sales")
    suspend fun getExistingIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: SaleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSales(sales: List<SaleEntity>)

    @Query("UPDATE sales SET estimatedCost = :estimatedCost WHERE id = :saleId")
    suspend fun updateEstimatedCost(saleId: String, estimatedCost: Int)

    @Query("SELECT * FROM held_baskets ORDER BY createdAt DESC")
    fun observeHeldBaskets(): Flow<List<HeldBasketEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHeldBasket(basket: HeldBasketEntity)

    @Query("DELETE FROM held_baskets WHERE id = :id")
    suspend fun deleteHeldBasket(id: String)
}

@Dao
interface ToBuyDao {
    @Query("SELECT * FROM to_buy_notes WHERE syncStatus != 'DELETED' ORDER BY bought ASC, createdAt DESC")
    fun observeToBuy(): Flow<List<ToBuyEntity>>

    @Query("SELECT * FROM to_buy_notes")
    suspend fun getAllRaw(): List<ToBuyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ToBuyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ToBuyEntity>)

    @Query("UPDATE to_buy_notes SET bought = :bought, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun setBought(id: String, bought: Boolean, now: Long)

    @Query("UPDATE to_buy_notes SET updatedAt = :now, syncStatus = 'DELETED' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface StockReturnDao {
    @Query("SELECT * FROM stock_returns WHERE syncStatus != 'DELETED' ORDER BY credited ASC, createdAt DESC")
    fun observeReturns(): Flow<List<StockReturnEntity>>

    @Query("SELECT * FROM stock_returns")
    suspend fun getAllRaw(): List<StockReturnEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(ret: StockReturnEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rets: List<StockReturnEntity>)

    @Query("UPDATE stock_returns SET credited = :credited, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun setCredited(id: String, credited: Boolean, now: Long)

    @Query("UPDATE stock_returns SET updatedAt = :now, syncStatus = 'DELETED' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface LedgerDao {
    @Query("SELECT * FROM creditors WHERE syncStatus != 'DELETED' ORDER BY balance DESC, name ASC")
    fun observeCreditors(): Flow<List<CreditorEntity>>

    @Query("SELECT * FROM creditors")
    suspend fun getCreditorsRaw(): List<CreditorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCreditor(creditor: CreditorEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCreditors(creditors: List<CreditorEntity>)

    @Query("UPDATE creditors SET name = :name, note = :note, notebookPage = :notebookPage, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun updateCreditorDetails(id: String, name: String, note: String, notebookPage: String, now: Long)

    @Query("UPDATE creditors SET updatedAt = :now, syncStatus = 'DELETED' WHERE id = :id")
    suspend fun softDeleteCreditor(id: String, now: Long)

    @Query("SELECT * FROM creditor_txns ORDER BY createdAt DESC LIMIT 300")
    fun observeAllCreditorTxns(): Flow<List<CreditorTxnEntity>>

    @Query("SELECT id FROM creditor_txns")
    suspend fun getCreditorTxnIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreditorTxn(txn: CreditorTxnEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreditorTxns(txns: List<CreditorTxnEntity>)

    @Query("UPDATE creditors SET balance = MAX(0, balance + :delta), updatedAt = :now, syncStatus = 'PENDING' WHERE id = :creditorId")
    suspend fun adjustCreditorBalance(creditorId: String, delta: Int, now: Long)

    @Query("SELECT * FROM customers WHERE syncStatus != 'DELETED' ORDER BY balance DESC, name ASC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers")
    suspend fun getCustomersRaw(): List<CustomerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(customer: CustomerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomers(customers: List<CustomerEntity>)

    @Query("UPDATE customers SET name = :name, note = :note, notebookPage = :notebookPage, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun updateCustomerDetails(id: String, name: String, note: String, notebookPage: String, now: Long)

    @Query("UPDATE customers SET updatedAt = :now, syncStatus = 'DELETED' WHERE id = :id")
    suspend fun softDeleteCustomer(id: String, now: Long)

    @Query("SELECT * FROM tab_entries ORDER BY createdAt DESC LIMIT 400")
    fun observeAllTabEntries(): Flow<List<TabEntryEntity>>

    @Query("SELECT id FROM tab_entries")
    suspend fun getTabEntryIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTabEntry(entry: TabEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTabEntries(entries: List<TabEntryEntity>)

    @Query("UPDATE customers SET balance = MAX(0, balance + :delta), updatedAt = :now, syncStatus = 'PENDING' WHERE id = :customerId")
    suspend fun adjustCustomerBalance(customerId: String, delta: Int, now: Long)
}

@Dao
interface SyncOutboxDao {
    @Query("SELECT COUNT(*) FROM sync_outbox")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM sync_outbox ORDER BY createdAt ASC, seq ASC LIMIT :limit")
    suspend fun getBatch(limit: Int = 50): List<SyncOutboxEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(entry: SyncOutboxEntity)

    @Query("DELETE FROM sync_outbox WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("UPDATE sync_outbox SET attempts = attempts + 1, lastError = :err WHERE id = :id")
    suspend fun markFailed(id: String, err: String)
}
