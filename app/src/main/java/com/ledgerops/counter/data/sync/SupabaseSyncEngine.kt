package com.ledgerops.counter.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ledgerops.counter.CounterApplication
import com.ledgerops.counter.core.auth.SupabaseAuthClient
import com.ledgerops.counter.core.database.CreditorEntity
import com.ledgerops.counter.core.database.CreditorTxnEntity
import com.ledgerops.counter.core.database.CustomerEntity
import com.ledgerops.counter.core.database.ItemEntity
import com.ledgerops.counter.core.database.ItemVariantEntity
import com.ledgerops.counter.core.database.PaymentMethod
import com.ledgerops.counter.core.database.PricingType
import com.ledgerops.counter.core.database.SaleEntity
import com.ledgerops.counter.core.database.ShelfEntity
import com.ledgerops.counter.core.database.StockReturnEntity
import com.ledgerops.counter.core.database.SyncStatus
import com.ledgerops.counter.core.database.TabEntryEntity
import com.ledgerops.counter.core.database.ToBuyEntity
import com.ledgerops.counter.core.media.PhotoStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Full 2-Way Offline-First Sync & Cloud Media Engine:
 * 1) Refreshes Supabase JWT automatically when close to expiry.
 * 2) Pushes outbox mutations (`shelves`, `items`, `item_variants`, `sales`, `to_buy_notes`,
 *    `customers`, `tab_entries`, and for Admins: `stock_returns`, `creditors`, `creditor_txns`)
 *    after uploading any local WebP photos into the private `chahal-media` bucket.
 * 3) Pulls latest remote changes for the active `store_code` (strictly role-scoped so STAFF
 *    never pulls owner-only tables or wholesale cost fields) and resolves missing cloud photos locally.
 */
object SupabaseSyncScheduler {
    private const val PERIODIC_NAME = "counter_periodic_sync"
    private const val IMMEDIATE_NAME = "counter_immediate_sync"

    fun schedulePeriodic(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun triggerImmediate(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }
}

class SyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext as? CounterApplication ?: return@withContext Result.success()
        var prefs = app.preferences.state.value
        if (prefs.supabaseUrl.isBlank() || prefs.supabaseAnonKey.isBlank()) {
            return@withContext Result.success()
        }
        // Only perform authenticated multi-phone sync when signed into a real Supabase account
        if (prefs.account.isOfflineLocal || prefs.account.accessToken.isBlank()) {
            return@withContext Result.success()
        }

        val nowSec = System.currentTimeMillis() / 1000L
        if (prefs.account.refreshToken.isNotBlank() &&
            prefs.account.expiresAtEpochSec in 1L..(nowSec + 120L)
        ) {
            val refreshed = SupabaseAuthClient.refreshSession(
                supabaseUrl = prefs.supabaseUrl,
                anonKey = prefs.supabaseAnonKey,
                current = prefs.account,
            )
            if (refreshed != null) {
                app.preferences.saveAccountSession(refreshed)
                prefs = app.preferences.state.value
            }
        }

        val bearerToken = prefs.account.accessToken
        val baseUrl = prefs.supabaseUrl.trimEnd('/')
        val anonKey = prefs.supabaseAnonKey
        val storeCode = prefs.storeCode.trim().uppercase().ifBlank { "CHAHAL-01" }
        val isAdmin = prefs.account.isAdmin
        val photoStorage = app.photoStorage
        val db = app.database
        val outboxDao = db.syncOutboxDao()

        // 1) Push local mutations (with photo upload to private Storage bucket)
        var pushAllOk = true
        val batch = outboxDao.getBatch(60)
        val succeededIds = mutableListOf<String>()

        for (entry in batch) {
            if (!isAdmin && entry.entityType in ADMIN_ONLY_TABLES) {
                succeededIds.add(entry.id)
                continue
            }
            val ok = runCatching {
                val payload = json.parseToJsonElement(entry.payloadJson).jsonObject
                val prepared = preparePayloadForCloud(
                    raw = payload,
                    storeCode = storeCode,
                    baseUrl = baseUrl,
                    anonKey = anonKey,
                    bearerToken = bearerToken,
                    photoStorage = photoStorage,
                )
                postUpsert(
                    tableUrl = "$baseUrl/rest/v1/${entry.entityType}",
                    anonKey = anonKey,
                    bearerToken = bearerToken,
                    body = prepared.toString(),
                )
            }.getOrElse { err ->
                outboxDao.markFailed(entry.id, err.message ?: "Sync upload error")
                false
            }
            if (ok) {
                succeededIds.add(entry.id)
            } else {
                pushAllOk = false
            }
        }

        if (succeededIds.isNotEmpty()) {
            outboxDao.deleteByIds(succeededIds)
        }

        // 2) Pull latest shared + role-permitted updates from Supabase
        val pullOk = runCatching {
            pullRemoteUpdates(
                app = app,
                baseUrl = baseUrl,
                anonKey = anonKey,
                bearerToken = bearerToken,
                storeCode = storeCode,
                isAdmin = isAdmin,
            )
        }.getOrDefault(false)

        if (pushAllOk && pullOk) {
            app.preferences.markSynced(System.currentTimeMillis())
            Result.success()
        } else {
            Result.retry()
        }
    }

    private suspend fun preparePayloadForCloud(
        raw: JsonObject,
        storeCode: String,
        baseUrl: String,
        anonKey: String,
        bearerToken: String,
        photoStorage: PhotoStorage,
    ): JsonObject {
        val localPhoto = raw["photo_path"]?.jsonPrimitive?.content.orEmpty()
        val remotePhotoRef = when {
            localPhoto.isBlank() -> ""
            localPhoto.startsWith("storage://") || localPhoto.startsWith("seed://") -> localPhoto
            else -> {
                val seedAsset = photoStorage.resolveSeedNameIfSeed(localPhoto)
                if (seedAsset != null) {
                    "seed://$seedAsset"
                } else {
                    val file = File(localPhoto)
                    if (file.exists() && file.length() > 0L) {
                        val objectPath = "$storeCode/${file.name}"
                        uploadPhotoBytes(
                            uploadUrl = "$baseUrl/storage/v1/object/$MEDIA_BUCKET/$objectPath",
                            anonKey = anonKey,
                            bearerToken = bearerToken,
                            file = file,
                        )
                        "storage://$objectPath"
                    } else {
                        ""
                    }
                }
            }
        }

        return buildJsonObject {
            for ((k, v) in raw) {
                if (k == "photo_path") {
                    put("photo_path", remotePhotoRef)
                } else {
                    put(k, v)
                }
            }
            if (!raw.containsKey("store_code")) {
                put("store_code", storeCode)
            }
        }
    }

    private suspend fun resolveLocalPhoto(
        remoteRef: String,
        baseUrl: String,
        anonKey: String,
        bearerToken: String,
        photoStorage: PhotoStorage,
    ): String {
        if (remoteRef.isBlank()) return ""
        if (remoteRef.startsWith("seed://")) {
            val asset = remoteRef.removePrefix("seed://")
            val name = asset.substringAfterLast('/')
            val targetName = when (name) {
                "cooking-oil.webp" -> "seed_oil.webp"
                "assam-tea.webp" -> "seed_tea.webp"
                "chakki-atta.webp" -> "seed_atta.webp"
                "toor-dal.webp" -> "seed_dal.webp"
                "jeera-biscuits.webp" -> "seed_biscuit.webp"
                "aloo-bhujia.webp" -> "seed_bhujia.webp"
                "detergent-pack.webp" -> "seed_detergent.webp"
                "neem-soap.webp" -> "seed_soap.webp"
                else -> name
            }
            return runCatching { photoStorage.copyAssetSeed(asset, targetName) }.getOrDefault("")
        }
        if (remoteRef.startsWith("storage://")) {
            val objPath = remoteRef.removePrefix("storage://")
            val localFile = photoStorage.localFileForRemoteObject(objPath)
            if (localFile.exists() && localFile.length() > 0L) {
                return localFile.absolutePath
            }
            val ok = downloadPhotoBytes(
                downloadUrl = "$baseUrl/storage/v1/object/$MEDIA_BUCKET/$objPath",
                anonKey = anonKey,
                bearerToken = bearerToken,
                dest = localFile,
            )
            return if (ok) localFile.absolutePath else ""
        }
        return if (File(remoteRef).exists()) remoteRef else ""
    }

    private suspend fun pullRemoteUpdates(
        app: CounterApplication,
        baseUrl: String,
        anonKey: String,
        bearerToken: String,
        storeCode: String,
        isAdmin: Boolean,
    ): Boolean {
        val db = app.database
        val photoStorage = app.photoStorage
        val encStore = URLEncoder.encode(storeCode, "UTF-8")

        // Shelves
        fetchTable(baseUrl, anonKey, bearerToken, "shelves?store_code=eq.$encStore&order=sort_order.asc")?.let { arr ->
            val existing = db.shelfDao().getAllRaw().associateBy { it.id }
            val merged = arr.mapNotNull { el ->
                val o = el.jsonObject
                val id = o.str("id") ?: return@mapNotNull null
                val remoteUpd = o.long("updated_at")
                val deleted = o.bool("deleted")
                val cur = existing[id]
                if (cur != null && cur.syncStatus == SyncStatus.PENDING && cur.updatedAt > remoteUpd) return@mapNotNull null
                ShelfEntity(
                    id = id,
                    nameEn = o.str("name_en").orEmpty(),
                    namePa = o.str("name_pa").orEmpty().ifBlank { o.str("name_en").orEmpty() },
                    sortOrder = o.int("sort_order"),
                    updatedAt = remoteUpd,
                    syncStatus = if (deleted) SyncStatus.DELETED else SyncStatus.SYNCED,
                )
            }
            if (merged.isNotEmpty()) db.shelfDao().upsertAll(merged)
        }

        // Items
        fetchTable(baseUrl, anonKey, bearerToken, "items?store_code=eq.$encStore")?.let { arr ->
            val existing = db.itemDao().getAllRaw().associateBy { it.id }
            val merged = mutableListOf<ItemEntity>()
            for (el in arr) {
                val o = el.jsonObject
                val id = o.str("id") ?: continue
                val remoteUpd = o.long("updated_at")
                val archived = o.bool("archived")
                val cur = existing[id]
                if (cur != null && cur.syncStatus == SyncStatus.PENDING && cur.updatedAt > remoteUpd) continue
                val localPhoto = resolveLocalPhoto(
                    remoteRef = o.str("photo_path").orEmpty(),
                    baseUrl = baseUrl,
                    anonKey = anonKey,
                    bearerToken = bearerToken,
                    photoStorage = photoStorage,
                ).ifBlank { cur?.photoPath.orEmpty() }
                val pricing = runCatching { PricingType.valueOf(o.str("pricing_type") ?: "SINGLE") }
                    .getOrDefault(PricingType.SINGLE)
                merged.add(
                    ItemEntity(
                        id = id,
                        photoPath = localPhoto,
                        mainName = o.str("main_name").orEmpty(),
                        altNames = o.str("alt_names").orEmpty(),
                        shelfId = o.str("shelf_id") ?: "counter",
                        favorite = o.bool("favorite"),
                        barcode = o.str("barcode"),
                        pricingType = pricing,
                        sellingPrice = o.int("selling_price").coerceAtLeast(1),
                        wholesaleCost = if (isAdmin) o.intOrNull("wholesale_cost") else null,
                        unitLabel = o.str("unit_label").orEmpty(),
                        active = !archived,
                        updatedAt = remoteUpd,
                        syncStatus = if (archived) SyncStatus.DELETED else SyncStatus.SYNCED,
                    ),
                )
            }
            if (merged.isNotEmpty()) db.itemDao().upsertItems(merged)
        }

        // Item Variants
        fetchTable(baseUrl, anonKey, bearerToken, "item_variants?store_code=eq.$encStore&order=sort_order.asc")?.let { arr ->
            val variants = arr.mapNotNull { el ->
                val o = el.jsonObject
                val id = o.str("id") ?: return@mapNotNull null
                val itemId = o.str("item_id") ?: return@mapNotNull null
                ItemVariantEntity(
                    id = id,
                    itemId = itemId,
                    label = o.str("label").orEmpty(),
                    sellingPrice = o.int("selling_price").coerceAtLeast(1),
                    wholesaleCost = if (isAdmin) o.intOrNull("wholesale_cost") else null,
                    barcode = o.str("barcode"),
                    sortOrder = o.int("sort_order"),
                    updatedAt = o.long("updated_at"),
                )
            }
            if (variants.isNotEmpty()) db.itemDao().upsertVariants(variants)
        }

        // Sales
        fetchTable(baseUrl, anonKey, bearerToken, "sales?store_code=eq.$encStore&order=created_at.desc&limit=80")?.let { arr ->
            val existingIds = db.saleDao().getExistingIds().toHashSet()
            val toInsert = arr.mapNotNull { el ->
                val o = el.jsonObject
                val id = o.str("id") ?: return@mapNotNull null
                if (id in existingIds) return@mapNotNull null
                val method = runCatching { PaymentMethod.valueOf(o.str("payment_method") ?: "CASH") }
                    .getOrDefault(PaymentMethod.CASH)
                SaleEntity(
                    id = id,
                    createdAt = o.long("created_at"),
                    deviceLabel = o.str("device_label") ?: "Counter",
                    linesJson = o.str("lines_json") ?: "[]",
                    summaryText = o.str("summary_text").orEmpty(),
                    totalAmount = o.int("total_amount"),
                    estimatedCost = if (isAdmin) o.int("estimated_cost") else 0,
                    paymentMethod = method,
                    cashReceived = o.int("cash_received"),
                    changeReturned = o.int("change_given"),
                    customerId = o.str("customer_id"),
                    syncStatus = SyncStatus.SYNCED,
                )
            }
            if (toInsert.isNotEmpty()) db.saleDao().insertSales(toInsert)
        }

        // To Buy Notes
        fetchTable(baseUrl, anonKey, bearerToken, "to_buy_notes?store_code=eq.$encStore&order=created_at.desc")?.let { arr ->
            val existing = db.toBuyDao().getAllRaw().associateBy { it.id }
            val merged = mutableListOf<ToBuyEntity>()
            for (el in arr) {
                val o = el.jsonObject
                val id = o.str("id") ?: continue
                val remoteUpd = o.long("updated_at").let { if (it > 0L) it else o.long("created_at") }
                val deleted = o.bool("deleted")
                val cur = existing[id]
                if (cur != null && cur.syncStatus == SyncStatus.PENDING && cur.updatedAt > remoteUpd) continue
                val localPhoto = resolveLocalPhoto(
                    remoteRef = o.str("photo_path").orEmpty(),
                    baseUrl = baseUrl,
                    anonKey = anonKey,
                    bearerToken = bearerToken,
                    photoStorage = photoStorage,
                ).ifBlank { cur?.photoPath.orEmpty() }
                merged.add(
                    ToBuyEntity(
                        id = id,
                        photoPath = localPhoto,
                        label = o.str("label").orEmpty(),
                        tag = o.str("tag") ?: "Low Stock",
                        createdBy = o.str("created_by") ?: "Counter",
                        bought = o.bool("bought"),
                        createdAt = o.long("created_at"),
                        updatedAt = remoteUpd,
                        syncStatus = if (deleted) SyncStatus.DELETED else SyncStatus.SYNCED,
                    ),
                )
            }
            if (merged.isNotEmpty()) db.toBuyDao().upsertAll(merged)
        }

        // Customers & Khata Tab Entries (shared so Counter Staff can bill Khata)
        fetchTable(baseUrl, anonKey, bearerToken, "customers?store_code=eq.$encStore")?.let { arr ->
            val existing = db.ledgerDao().getCustomersRaw().associateBy { it.id }
            val merged = arr.mapNotNull { el ->
                val o = el.jsonObject
                val id = o.str("id") ?: return@mapNotNull null
                val remoteUpd = o.long("updated_at")
                val deleted = o.bool("deleted")
                val cur = existing[id]
                if (cur != null && cur.syncStatus == SyncStatus.PENDING && cur.updatedAt > remoteUpd) return@mapNotNull null
                CustomerEntity(
                    id = id,
                    name = o.str("name").orEmpty(),
                    note = o.str("note").orEmpty(),
                    balance = o.int("balance"),
                    updatedAt = remoteUpd,
                    syncStatus = if (deleted) SyncStatus.DELETED else SyncStatus.SYNCED,
                    notebookPage = o.str("notebook_page").orEmpty(),
                )
            }
            if (merged.isNotEmpty()) db.ledgerDao().upsertCustomers(merged)
        }

        fetchTable(baseUrl, anonKey, bearerToken, "tab_entries?store_code=eq.$encStore&order=created_at.desc&limit=300")?.let { arr ->
            val existingIds = db.ledgerDao().getTabEntryIds().toHashSet()
            val toInsert = arr.mapNotNull { el ->
                val o = el.jsonObject
                val id = o.str("id") ?: return@mapNotNull null
                if (id in existingIds) return@mapNotNull null
                TabEntryEntity(
                    id = id,
                    customerId = o.str("customer_id") ?: return@mapNotNull null,
                    amountDelta = o.int("amount_delta"),
                    note = o.str("note").orEmpty(),
                    recordedBy = o.str("recorded_by") ?: "Counter",
                    createdAt = o.long("created_at"),
                    syncStatus = SyncStatus.SYNCED,
                )
            }
            if (toInsert.isNotEmpty()) db.ledgerDao().insertTabEntries(toInsert)
        }

        // Admin-only Owner Vault tables (never requested on STAFF accounts)
        if (isAdmin) {
            fetchTable(baseUrl, anonKey, bearerToken, "stock_returns?store_code=eq.$encStore&order=created_at.desc")?.let { arr ->
                val existing = db.stockReturnDao().getAllRaw().associateBy { it.id }
                val merged = mutableListOf<StockReturnEntity>()
                for (el in arr) {
                    val o = el.jsonObject
                    val id = o.str("id") ?: continue
                    val remoteUpd = o.long("updated_at").let { if (it > 0L) it else o.long("created_at") }
                    val deleted = o.bool("deleted")
                    val cur = existing[id]
                    if (cur != null && cur.syncStatus == SyncStatus.PENDING && cur.updatedAt > remoteUpd) continue
                    val localPhoto = resolveLocalPhoto(
                        remoteRef = o.str("photo_path").orEmpty(),
                        baseUrl = baseUrl,
                        anonKey = anonKey,
                        bearerToken = bearerToken,
                        photoStorage = photoStorage,
                    ).ifBlank { cur?.photoPath.orEmpty() }
                    merged.add(
                        StockReturnEntity(
                            id = id,
                            photoPath = localPhoto,
                            label = o.str("label").orEmpty(),
                            supplierName = o.str("supplier").orEmpty(),
                            reason = o.str("reason") ?: "Damaged",
                            approxValue = o.int("value_amount"),
                            credited = o.bool("credited"),
                            createdAt = o.long("created_at"),
                            updatedAt = remoteUpd,
                            syncStatus = if (deleted) SyncStatus.DELETED else SyncStatus.SYNCED,
                        ),
                    )
                }
                if (merged.isNotEmpty()) db.stockReturnDao().upsertAll(merged)
            }

            fetchTable(baseUrl, anonKey, bearerToken, "creditors?store_code=eq.$encStore")?.let { arr ->
                val existing = db.ledgerDao().getCreditorsRaw().associateBy { it.id }
                val merged = arr.mapNotNull { el ->
                    val o = el.jsonObject
                    val id = o.str("id") ?: return@mapNotNull null
                    val remoteUpd = o.long("updated_at")
                    val deleted = o.bool("deleted")
                    val cur = existing[id]
                    if (cur != null && cur.syncStatus == SyncStatus.PENDING && cur.updatedAt > remoteUpd) return@mapNotNull null
                    CreditorEntity(
                        id = id,
                        name = o.str("name").orEmpty(),
                        note = o.str("note").orEmpty(),
                        balance = o.int("balance"),
                        updatedAt = remoteUpd,
                        syncStatus = if (deleted) SyncStatus.DELETED else SyncStatus.SYNCED,
                        notebookPage = o.str("notebook_page").orEmpty(),
                    )
                }
                if (merged.isNotEmpty()) db.ledgerDao().upsertCreditors(merged)
            }

            fetchTable(baseUrl, anonKey, bearerToken, "creditor_txns?store_code=eq.$encStore&order=created_at.desc&limit=300")?.let { arr ->
                val existingIds = db.ledgerDao().getCreditorTxnIds().toHashSet()
                val toInsert = arr.mapNotNull { el ->
                    val o = el.jsonObject
                    val id = o.str("id") ?: return@mapNotNull null
                    if (id in existingIds) return@mapNotNull null
                    CreditorTxnEntity(
                        id = id,
                        creditorId = o.str("creditor_id") ?: return@mapNotNull null,
                        amountDelta = o.int("amount_delta"),
                        note = o.str("note").orEmpty(),
                        createdAt = o.long("created_at"),
                        syncStatus = SyncStatus.SYNCED,
                    )
                }
                if (toInsert.isNotEmpty()) db.ledgerDao().insertCreditorTxns(toInsert)
            }
        }

        return true
    }

    private fun postUpsert(
        tableUrl: String,
        anonKey: String,
        bearerToken: String,
        body: String,
    ): Boolean {
        val conn = (URL(tableUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 12_000
            doOutput = true
            setRequestProperty("apikey", anonKey)
            setRequestProperty("Authorization", "Bearer $bearerToken")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Prefer", "resolution=merge-duplicates")
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(body)
        }
        val code = conn.responseCode
        conn.disconnect()
        return code in 200..299
    }

    private fun fetchTable(
        baseUrl: String,
        anonKey: String,
        bearerToken: String,
        query: String,
    ): JsonArray? = runCatching {
        val conn = (URL("$baseUrl/rest/v1/$query").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("apikey", anonKey)
            setRequestProperty("Authorization", "Bearer $bearerToken")
            setRequestProperty("Accept", "application/json")
        }
        val code = conn.responseCode
        if (code in 200..299) {
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            json.parseToJsonElement(text).jsonArray
        } else {
            conn.disconnect()
            null
        }
    }.getOrNull()

    private fun uploadPhotoBytes(
        uploadUrl: String,
        anonKey: String,
        bearerToken: String,
        file: File,
    ) {
        val conn = (URL(uploadUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("apikey", anonKey)
            setRequestProperty("Authorization", "Bearer $bearerToken")
            setRequestProperty("Content-Type", "image/webp")
            setRequestProperty("x-upsert", "true")
        }
        file.inputStream().use { input ->
            conn.outputStream.use { output -> input.copyTo(output) }
        }
        val code = conn.responseCode
        conn.disconnect()
        if (code !in 200..299) {
            error("Photo upload failed (HTTP $code)")
        }
    }

    private fun downloadPhotoBytes(
        downloadUrl: String,
        anonKey: String,
        bearerToken: String,
        dest: File,
    ): Boolean = runCatching {
        val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 15_000
            setRequestProperty("apikey", anonKey)
            setRequestProperty("Authorization", "Bearer $bearerToken")
        }
        val code = conn.responseCode
        if (code in 200..299) {
            dest.parentFile?.mkdirs()
            conn.inputStream.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            }
            conn.disconnect()
            true
        } else {
            conn.disconnect()
            false
        }
    }.getOrDefault(false)

    private fun JsonObject.str(key: String): String? =
        this[key]?.jsonPrimitive?.let { if (it.isString) it.content else it.content.takeIf { c -> c != "null" } }

    private fun JsonObject.int(key: String): Int =
        this[key]?.jsonPrimitive?.intOrNull ?: 0

    private fun JsonObject.intOrNull(key: String): Int? =
        this[key]?.jsonPrimitive?.intOrNull

    private fun JsonObject.long(key: String): Long =
        this[key]?.jsonPrimitive?.longOrNull ?: 0L

    private fun JsonObject.bool(key: String): Boolean =
        this[key]?.jsonPrimitive?.booleanOrNull ?: false

    companion object {
        private const val MEDIA_BUCKET = "chahal-media"
        private val ADMIN_ONLY_TABLES = setOf("stock_returns", "creditors", "creditor_txns")
    }
}
