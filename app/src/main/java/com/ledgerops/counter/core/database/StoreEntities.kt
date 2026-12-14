package com.ledgerops.counter.core.database

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import kotlinx.serialization.Serializable

enum class PricingType { SINGLE, VARIANTS, LOOSE }
enum class PaymentMethod { CASH, UPI, TAB }
enum class SyncStatus { PENDING, SYNCED, DELETED }

@Entity(tableName = "shelves")
data class ShelfEntity(
    @PrimaryKey val id: String,
    val nameEn: String,
    val namePa: String,
    val sortOrder: Int,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)

@Entity(
    tableName = "items",
    indices = [Index("shelfId"), Index("barcode")],
)
data class ItemEntity(
    @PrimaryKey val id: String,
    val photoPath: String,
    val mainName: String,
    val altNames: String, // comma-separated searchable tags/local names
    val shelfId: String,
    val favorite: Boolean = false,
    val barcode: String? = null,
    val pricingType: PricingType = PricingType.SINGLE,
    val sellingPrice: Int = 0, // Single price OR per-kg rate for LOOSE
    val wholesaleCost: Int? = null,
    val unitLabel: String = "",
    val active: Boolean = true,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)

@Entity(
    tableName = "item_variants",
    foreignKeys = [
        ForeignKey(
            entity = ItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("itemId")],
)
data class ItemVariantEntity(
    @PrimaryKey val id: String,
    val itemId: String,
    val label: String,
    val sellingPrice: Int,
    val wholesaleCost: Int? = null,
    val barcode: String? = null,
    val sortOrder: Int = 0,
    val updatedAt: Long,
)

data class ItemWithVariants(
    @Embedded val item: ItemEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "itemId",
    )
    val variants: List<ItemVariantEntity>,
)

@Serializable
data class SaleLineSnapshot(
    val key: String,
    val itemId: String?,
    val label: String,
    val unitPrice: Int,
    val qty: Int,
    val unitCost: Int? = null,
)

@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey val id: String,
    val createdAt: Long,
    val deviceLabel: String,
    val linesJson: String,
    val summaryText: String,
    val totalAmount: Int,
    val estimatedCost: Int,
    val paymentMethod: PaymentMethod,
    val cashReceived: Int,
    val changeReturned: Int,
    val customerId: String? = null,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)

@Entity(tableName = "held_baskets")
data class HeldBasketEntity(
    @PrimaryKey val id: String,
    val createdAt: Long,
    val linesJson: String,
    val totalAmount: Int,
    val itemCount: Int,
)

@Entity(tableName = "to_buy_notes")
data class ToBuyEntity(
    @PrimaryKey val id: String,
    val photoPath: String,
    val label: String,
    val tag: String,
    val createdBy: String,
    val bought: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)

@Entity(tableName = "stock_returns")
data class StockReturnEntity(
    @PrimaryKey val id: String,
    val photoPath: String,
    val label: String,
    val supplierName: String,
    val reason: String,
    val approxValue: Int,
    val credited: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)

@Entity(tableName = "creditors")
data class CreditorEntity(
    @PrimaryKey val id: String,
    val name: String,
    val note: String,
    val balance: Int,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    @ColumnInfo(defaultValue = "''") val notebookPage: String = "",
)

@Entity(
    tableName = "creditor_txns",
    indices = [Index("creditorId", "createdAt")],
)
data class CreditorTxnEntity(
    @PrimaryKey val id: String,
    val creditorId: String,
    val amountDelta: Int, // positive = bill owed, negative = payment made
    val note: String,
    val createdAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val note: String,
    val balance: Int,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    @ColumnInfo(defaultValue = "''") val notebookPage: String = "",
)

@Entity(
    tableName = "tab_entries",
    indices = [Index("customerId", "createdAt")],
)
data class TabEntryEntity(
    @PrimaryKey val id: String,
    val customerId: String,
    val amountDelta: Int, // positive = credit added, negative = payment collected
    val note: String,
    val recordedBy: String,
    val createdAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)

@Entity(
    tableName = "sync_outbox",
    indices = [Index("createdAt", "seq")],
)
data class SyncOutboxEntity(
    @PrimaryKey val id: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val payloadJson: String,
    val createdAt: Long,
    val attempts: Int = 0,
    val lastError: String? = null,
    @ColumnInfo(defaultValue = "0") val seq: Long = 0L,
)
