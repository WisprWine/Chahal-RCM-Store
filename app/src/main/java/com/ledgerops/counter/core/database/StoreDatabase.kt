package com.ledgerops.counter.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class StoreTypeConverters {
    @TypeConverter
    fun fromPricingType(value: PricingType): String = value.name

    @TypeConverter
    fun toPricingType(value: String): PricingType = PricingType.valueOf(value)

    @TypeConverter
    fun fromPaymentMethod(value: PaymentMethod): String = value.name

    @TypeConverter
    fun toPaymentMethod(value: String): PaymentMethod = PaymentMethod.valueOf(value)

    @TypeConverter
    fun fromSyncStatus(value: SyncStatus): String = value.name

    @TypeConverter
    fun toSyncStatus(value: String): SyncStatus = SyncStatus.valueOf(value)
}

@Database(
    entities = [
        ShelfEntity::class,
        ItemEntity::class,
        ItemVariantEntity::class,
        SaleEntity::class,
        HeldBasketEntity::class,
        ToBuyEntity::class,
        StockReturnEntity::class,
        CreditorEntity::class,
        CreditorTxnEntity::class,
        CustomerEntity::class,
        TabEntryEntity::class,
        SyncOutboxEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
@TypeConverters(StoreTypeConverters::class)
abstract class StoreDatabase : RoomDatabase() {
    abstract fun shelfDao(): ShelfDao
    abstract fun itemDao(): ItemDao
    abstract fun saleDao(): SaleDao
    abstract fun toBuyDao(): ToBuyDao
    abstract fun stockReturnDao(): StockReturnDao
    abstract fun ledgerDao(): LedgerDao
    abstract fun syncOutboxDao(): SyncOutboxDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE creditors ADD COLUMN notebookPage TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE customers ADD COLUMN notebookPage TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sync_outbox ADD COLUMN seq INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_creditor_txns_creditorId_createdAt ON creditor_txns (creditorId, createdAt)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_tab_entries_customerId_createdAt ON tab_entries (customerId, createdAt)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_sync_outbox_createdAt_seq ON sync_outbox (createdAt, seq)",
                )
            }
        }

        fun build(context: Context): StoreDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                StoreDatabase::class.java,
                "counter_ledger.db",
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}
