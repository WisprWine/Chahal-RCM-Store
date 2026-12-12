package com.ledgerops.counter.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ShelfDao {
    @Query("SELECT * FROM shelves WHERE syncStatus != 'DELETED' ORDER BY sortOrder ASC")
    fun observeShelves(): Flow<List<ShelfEntity>>

    @Query("SELECT COUNT(*) FROM shelves")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(shelves: List<ShelfEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(shelf: ShelfEntity)
}

@Dao
interface ItemDao {
    @Transaction
    @Query("SELECT * FROM items WHERE active = 1 AND syncStatus != 'DELETED' ORDER BY favorite DESC, updatedAt DESC")
    fun observeActiveItems(): Flow<List<ItemWithVariants>>

    @Query("SELECT * FROM items WHERE barcode = :barcode AND active = 1 LIMIT 1")
    suspend fun findByBarcode(barcode: String): ItemEntity?

    @Query("SELECT * FROM item_variants WHERE barcode = :barcode LIMIT 1")
    suspend fun findVariantByBarcode(barcode: String): ItemVariantEntity?

    @Query("SELECT * FROM items WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): ItemEntity?

    @Query("SELECT COUNT(*) FROM items")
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

    @Query("UPDATE items SET active = 0, updatedAt = :now, syncStatus = 'DELETED' WHERE id = :itemId")
    suspend fun softDeleteItem(itemId: String, now: Long)
}

@Dao
interface SaleDao {
    @Query("SELECT * FROM sales ORDER BY createdAt DESC LIMIT 40")
    fun observeRecentSales(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales WHERE createdAt >= :dayStartMillis ORDER BY createdAt DESC")
    fun observeSalesSince(dayStartMillis: Long): Flow<List<SaleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: SaleEntity)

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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ToBuyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ToBuyEntity>)

    @Query("UPDATE to_buy_notes SET bought = :bought, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun setBought(id: String, bought: Boolean, now: Long)
}

@Dao
interface StockReturnDao {
    @Query("SELECT * FROM stock_returns WHERE syncStatus != 'DELETED' ORDER BY credited ASC, createdAt DESC")
    fun observeReturns(): Flow<List<StockReturnEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(ret: StockReturnEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rets: List<StockReturnEntity>)

    @Query("UPDATE stock_returns SET credited = :credited, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun setCredited(id: String, credited: Boolean, now: Long)
}

@Dao
interface LedgerDao {
    @Query("SELECT * FROM creditors WHERE syncStatus != 'DELETED' ORDER BY balance DESC, name ASC")
    fun observeCreditors(): Flow<List<CreditorEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCreditor(creditor: CreditorEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCreditors(creditors: List<CreditorEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreditorTxn(txn: CreditorTxnEntity)

    @Query("UPDATE creditors SET balance = MAX(0, balance + :delta), updatedAt = :now, syncStatus = 'PENDING' WHERE id = :creditorId")
    suspend fun adjustCreditorBalance(creditorId: String, delta: Int, now: Long)

    @Query("SELECT * FROM customers WHERE syncStatus != 'DELETED' ORDER BY balance DESC, name ASC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(customer: CustomerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomers(customers: List<CustomerEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTabEntry(entry: TabEntryEntity)

    @Query("UPDATE customers SET balance = MAX(0, balance + :delta), updatedAt = :now, syncStatus = 'PENDING' WHERE id = :customerId")
    suspend fun adjustCustomerBalance(customerId: String, delta: Int, now: Long)
}

@Dao
interface SyncOutboxDao {
    @Query("SELECT COUNT(*) FROM sync_outbox")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM sync_outbox ORDER BY createdAt ASC LIMIT :limit")
    suspend fun getBatch(limit: Int = 50): List<SyncOutboxEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(entry: SyncOutboxEntity)

    @Query("DELETE FROM sync_outbox WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("UPDATE sync_outbox SET attempts = attempts + 1, lastError = :err WHERE id = :id")
    suspend fun markFailed(id: String, err: String)
}
