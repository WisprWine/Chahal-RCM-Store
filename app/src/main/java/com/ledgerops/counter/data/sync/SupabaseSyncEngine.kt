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
import com.ledgerops.counter.core.auth.RefreshResult
import com.ledgerops.counter.core.auth.SupabaseAuthClient
import com.ledgerops.counter.core.database.CreditorEntity
import com.ledgerops.counter.core.database.CreditorTxnEntity
import com.ledgerops.counter.core.database.CustomerEntity
import com.ledgerops.counter.core.database.ItemEntity
import com.ledgerops.counter.core.database.ItemVariantEntity
import com.ledgerops.counter.core.database.PaymentMethod
import com.ledgerops.counter.core.database.PricingType
import com.ledgerops.counter.core.database.SaleEntity
import com.ledgerops.counter.core.database.SaleLineSnapshot
import com.ledgerops.counter.core.database.ShelfEntity
import com.ledgerops.counter.core.database.StockReturnEntity
import com.ledgerops.counter.core.database.SyncOutboxEntity
import com.ledgerops.counter.core.database.SyncStatus
import com.ledgerops.counter.core.database.TabEntryEntity
import com.ledgerops.counter.core.database.ToBuyEntity
import com.ledgerops.counter.core.media.PhotoStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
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
 * 1) Serializes Supabase JWT refreshes via a shared Mutex and retries once on HTTP 401.
 * 2) Pushes ordered outbox mutations (`shelves`, `items`, `item_variants`, `sales`, `to_buy_notes`,
 *    `customers`, `tab_entries`, and for Admins: `item_costs`, `sale_costs`, `stock_returns`,
 *    `creditors`, `creditor_txns`) with role-partitioned Storage uploads under `chahal-media`.
 * 3) Pulls incremental remote changes for the active `store_code` (strictly role-scoped so STAFF
 *    never fetches owner tables, `item_costs`, `sale_costs`, or `admin/` media) and resolves cloud photos.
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

private sealed interface TokenRefreshOutcome {
    data class Valid(val bearerToken: String) : TokenRefreshOutcome
    data object InvalidSession : TokenRefreshOutcome
    data object TransientFailure : TokenRefreshOutcome
}

private data class HttpOutcome(
    val code: Int,
    val body: String,
)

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
        if (prefs.account.isOfflineLocal || prefs.account.accessToken.isBlank() || prefs.reAuthRequired) {
            return@withContext Result.success()
        }

        val initialToken = ensureFreshToken(app, forceRefresh = false)
        when (initialToken) {
            is TokenRefreshOutcome.InvalidSession -> {
                app.preferences.markReAuthRequired(true)
                return@withContext Result.failure()
            }
            is TokenRefreshOutcome.TransientFailure -> {
                return@withContext Result.retry()
            }
            is TokenRefreshOutcome.Valid -> Unit
        }

        prefs = app.preferences.state.value
        var bearerToken = prefs.account.accessToken
        val baseUrl = prefs.supabaseUrl.trimEnd('/')
        val anonKey = prefs.supabaseAnonKey
        val storeCode = prefs.storeCode.trim().uppercase().ifBlank { "CHAHAL-01" }
        val isAdmin = prefs.account.isAdmin
        val photoStorage = app.photoStorage
        val db = app.database
        val outboxDao = db.syncOutboxDao()

        // 1) Push local outbox cleanly in causal order without letting a bad row poison the queue
        var pushAllOk = true
        val batch = outboxDao.getBatch(60)
        val completedOrQuarantinedIds = mutableListOf<String>()
        val blockedEntityKeys = HashSet<String>()

        for (entry in batch) {
            if (!isAdmin && entry.entityType in ADMIN_ONLY_TABLES) {
                completedOrQuarantinedIds.add(entry.id)
                continue
            }
            val blockKey = "${entry.entityType}:${entry.entityId}"
            if (blockKey in blockedEntityKeys) {
                pushAllOk = false
                continue
            }
            if ((entry.entityType == "item_variants" || entry.entityType == "item_costs") &&
                entry.itemParentKey()?.let { "items:$it" in blockedEntityKeys } == true
            ) {
                pushAllOk = false
                continue
            }

            val result = pushSingleOutboxEntry(
                entry = entry,
                app = app,
                storeCode = storeCode,
                baseUrl = baseUrl,
                anonKey = anonKey,
                currentBearer = bearerToken,
                photoStorage = photoStorage,
                onBearerUpdated = { updated -> bearerToken = updated },
            )
            when (result) {
                PushOutcome.SUCCESS -> completedOrQuarantinedIds.add(entry.id)
                PushOutcome.REAUTH_REQUIRED -> {
                    app.preferences.markReAuthRequired(true)
                    if (completedOrQuarantinedIds.isNotEmpty()) {
                        outboxDao.deleteByIds(completedOrQuarantinedIds)
                    }
                    return@withContext Result.failure()
                }
                PushOutcome.QUARANTINE -> {
                    completedOrQuarantinedIds.add(entry.id)
                    blockedEntityKeys.add(blockKey)
                }
                PushOutcome.RETRYABLE_FAILURE -> {
                    pushAllOk = false
                    blockedEntityKeys.add(blockKey)
                }
            }
        }

        if (completedOrQuarantinedIds.isNotEmpty()) {
            outboxDao.deleteByIds(completedOrQuarantinedIds)
        }

        // 2) Pull incremental + role-permitted updates from Supabase
        val syncNowMillis = System.currentTimeMillis()
        val pullOk = runCatching {
            pullRemoteUpdates(
                app = app,
                baseUrl = baseUrl,
                anonKey = anonKey,
                initialBearer = bearerToken,
                storeCode = storeCode,
                isAdmin = isAdmin,
                lastSyncEpochMillis = prefs.lastSyncEpochMillis,
            )
        }.getOrElse { err ->
            if (err is ReAuthException) {
                app.preferences.markReAuthRequired(true)
                return@withContext Result.failure()
            }
            false
        }

        if (pushAllOk && pullOk) {
            app.preferences.markSynced(syncNowMillis)
            Result.success()
        } else {
            Result.retry()
        }
    }

    private enum class PushOutcome { SUCCESS, RETRYABLE_FAILURE, QUARANTINE, REAUTH_REQUIRED }
    private class ReAuthException : Exception("Session expired")

    private fun SyncOutboxEntity.itemParentKey(): String? = runCatching {
        json.parseToJsonElement(payloadJson).jsonObject["item_id"]?.jsonPrimitive?.content
    }.getOrNull()

    private suspend fun ensureFreshToken(app: CounterApplication, forceRefresh: Boolean): TokenRefreshOutcome {
        return refreshMutex.withLock {
            val current = app.preferences.state.value
            val account = current.account
            if (account.accessToken.isBlank() || account.isOfflineLocal) {
                return@withLock TokenRefreshOutcome.InvalidSession
            }
            val nowSec = System.currentTimeMillis() / 1000L
            val needsRefresh = forceRefresh ||
                (account.expiresAtEpochSec in 1L..(nowSec + 120L)) ||
                account.expiresAtEpochSec == 0L
            if (!needsRefresh) {
                return@withLock TokenRefreshOutcome.Valid(account.accessToken)
            }
            when (
                val res = SupabaseAuthClient.refreshSessionDetailed(
                    supabaseUrl = current.supabaseUrl,
                    anonKey = current.supabaseAnonKey,
                    current = account,
                )
            ) {
                is RefreshResult.Success -> {
                    app.preferences.saveAccountSession(res.session)
                    TokenRefreshOutcome.Valid(res.session.accessToken)
                }
                RefreshResult.InvalidGrant -> TokenRefreshOutcome.InvalidSession
                RefreshResult.TransientError -> TokenRefreshOutcome.TransientFailure
            }
        }
    }

    private suspend fun pushSingleOutboxEntry(
        entry: SyncOutboxEntity,
        app: CounterApplication,
        storeCode: String,
        baseUrl: String,
        anonKey: String,
        currentBearer: String,
        photoStorage: PhotoStorage,
        onBearerUpdated: (String) -> Unit,
    ): PushOutcome {
        var bearer = currentBearer
        val rawPayload = runCatching { json.parseToJsonElement(entry.payloadJson).jsonObject }.getOrNull()
        if (rawPayload == null) {
            app.database.syncOutboxDao().markFailed(entry.id, "Malformed local payload JSON")
            return PushOutcome.QUARANTINE
        }

        val prepared = runCatching {
            preparePayloadForCloud(
                entityType = entry.entityType,
                raw = rawPayload,
                storeCode = storeCode,
                baseUrl = baseUrl,
                anonKey = anonKey,
                bearerToken = bearer,
                photoStorage = photoStorage,
            )
        }.getOrElse { err ->
            app.database.syncOutboxDao().markFailed(entry.id, err.message ?: "Media upload error")
            return PushOutcome.RETRYABLE_FAILURE
        }

        val preferResolution = if (entry.entityType in IMMUTABLE_APPEND_TABLES) {
            "resolution=ignore-duplicates"
        } else {
            "resolution=merge-duplicates"
        }
        val tableUrl = "$baseUrl/rest/v1/${entry.entityType}"
        var outcome = postUpsert(tableUrl, anonKey, bearer, prepared.toString(), preferResolution)

        if (outcome.code == 401) {
            when (val refreshed = ensureFreshToken(app, forceRefresh = true)) {
                is TokenRefreshOutcome.Valid -> {
                    bearer = refreshed.bearerToken
                    onBearerUpdated(bearer)
                    outcome = postUpsert(tableUrl, anonKey, bearer, prepared.toString(), preferResolution)
                }
                TokenRefreshOutcome.InvalidSession -> return PushOutcome.REAUTH_REQUIRED
                TokenRefreshOutcome.TransientFailure -> {
                    app.database.syncOutboxDao().markFailed(entry.id, "Auth refresh temporary failure")
                    return PushOutcome.RETRYABLE_FAILURE
                }
            }
        }

        if (outcome.code in 200..299) {
            return PushOutcome.SUCCESS
        }

        val errSummary = "HTTP ${outcome.code}: ${outcome.body.take(180)}"
        app.database.syncOutboxDao().markFailed(entry.id, errSummary)
        val updatedAttempts = entry.attempts + 1
        // Quarantine non-retryable permanent 4xx errors (except 401/408/429) or poisoned rows
        if ((outcome.code in setOf(400, 403, 404, 409, 422)) || updatedAttempts >= MAX_OUTBOX_ATTEMPTS) {
            return PushOutcome.QUARANTINE
        }
        return PushOutcome.RETRYABLE_FAILURE
    }

    private fun preparePayloadForCloud(
        entityType: String,
        raw: JsonObject,
        storeCode: String,
        baseUrl: String,
        anonKey: String,
        bearerToken: String,
        photoStorage: PhotoStorage,
    ): JsonObject {
        val folder = when (entityType) {
            "items" -> "items"
            "stock_returns" -> "admin"
            else -> "to_buy"
        }
        val localPhoto = raw["photo_path"]?.jsonPrimitive?.content.orEmpty()
        var omitMissingPhoto = false
        val remotePhotoRef = when {
            !raw.containsKey("photo_path") -> ""
            localPhoto.isBlank() -> ""
            localPhoto.startsWith("storage://") || localPhoto.startsWith("seed://") -> localPhoto
            else -> {
                val seedAsset = photoStorage.resolveSeedNameIfSeed(localPhoto)
                if (seedAsset != null) {
                    "seed://$seedAsset"
                } else {
                    val file = File(localPhoto)
                    if (file.exists() && file.length() > 0L) {
                        val safeStore = encodeSegment(storeCode)
                        val safeName = encodeSegment(file.name)
                        val objectPath = "$storeCode/$folder/${file.name}"
                        uploadPhotoBytes(
                            uploadUrl = "$baseUrl/storage/v1/object/$MEDIA_BUCKET/$safeStore/$folder/$safeName",
                            anonKey = anonKey,
                            bearerToken = bearerToken,
                            file = file,
                        )
                        "storage://$objectPath"
                    } else {
                        // Local file missing: avoid wiping a photo another phone may have uploaded
                        omitMissingPhoto = true
                        ""
                    }
                }
            }
        }

        return buildJsonObject {
            for ((k, v) in raw) {
                if (k == "photo_path") {
                    if (!omitMissingPhoto) put("photo_path", remotePhotoRef)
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
            val objPath = remoteRef.removePrefix("storage://").trimStart('/')
            val localFile = photoStorage.localFileForRemoteObject(objPath) ?: return ""
            if (localFile.exists() && localFile.length() > 0L) {
                return localFile.absolutePath
            }
            val encodedPath = objPath.split('/').filter { it.isNotBlank() }.joinToString("/") { encodeSegment(it) }
            val ok = downloadPhotoBytes(
                downloadUrl = "$baseUrl/storage/v1/object/$MEDIA_BUCKET/$encodedPath",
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
        initialBearer: String,
        storeCode: String,
        isAdmin: Boolean,
        lastSyncEpochMillis: Long,
    ): Boolean {
        val db = app.database
        val photoStorage = app.photoStorage
        val encStore = URLEncoder.encode(storeCode, "UTF-8")
        var bearer = initialBearer
        val sinceCursor = if (lastSyncEpochMillis > SYNC_OVERLAP_MS) lastSyncEpochMillis - SYNC_OVERLAP_MS else 0L
        val updatedFilter = if (sinceCursor > 0L) "&updated_at=gte.$sinceCursor" else ""
        val createdFilter = if (sinceCursor > 0L) "&created_at=gte.$sinceCursor" else ""

        suspend fun fetchRequired(query: String): JsonArray? {
            var outcome = fetchTableHttp(baseUrl, anonKey, bearer, query)
            if (outcome.code == 401) {
                when (val refreshed = ensureFreshToken(app, forceRefresh = true)) {
                    is TokenRefreshOutcome.Valid -> {
                        bearer = refreshed.bearerToken
                        outcome = fetchTableHttp(baseUrl, anonKey, bearer, query)
                    }
                    TokenRefreshOutcome.InvalidSession -> throw ReAuthException()
                    TokenRefreshOutcome.TransientFailure -> return null
                }
            }
            if (outcome.code !in 200..299) return null
            return runCatching { json.parseToJsonElement(outcome.body).jsonArray }.getOrNull()
        }

        // Shelves
        val shelvesArr = fetchRequired("shelves?store_code=eq.$encStore$updatedFilter&order=sort_order.asc&limit=200")
            ?: return false
        run {
            val existing = db.shelfDao().getAllRaw().associateBy { it.id }
            val merged = shelvesArr.mapNotNull { el ->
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

        // Items with embedded item_variants (avoids FK race & prunes deleted variants)
        val itemsArr = fetchRequired(
            "items?store_code=eq.$encStore$updatedFilter&select=*,item_variants(*)&limit=500",
        ) ?: return false
        run {
            val existing = db.itemDao().getAllRaw().associateBy { it.id }
            val mergedItems = mutableListOf<ItemEntity>()
            val variantsToUpsert = mutableListOf<ItemVariantEntity>()
            val deletedVariantIds = mutableListOf<String>()

            for (el in itemsArr) {
                val o = el.jsonObject
                val id = o.str("id") ?: continue
                val remoteUpd = o.long("updated_at")
                val archived = o.bool("archived")
                val cur = existing[id]
                if (cur != null && cur.syncStatus == SyncStatus.PENDING && cur.updatedAt > remoteUpd) continue
                val rawRemotePhoto = o.str("photo_path").orEmpty()
                val localPhoto = resolveLocalPhoto(
                    remoteRef = rawRemotePhoto,
                    baseUrl = baseUrl,
                    anonKey = anonKey,
                    bearerToken = bearer,
                    photoStorage = photoStorage,
                ).let { resolved ->
                    when {
                        resolved.isNotBlank() -> resolved
                        rawRemotePhoto.isBlank() -> "" // explicit clear synced cleanly
                        else -> cur?.photoPath.orEmpty() // offline download retry preserves existing local file
                    }
                }
                val pricing = runCatching { PricingType.valueOf(o.str("pricing_type") ?: "SINGLE") }
                    .getOrDefault(PricingType.SINGLE)
                mergedItems.add(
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
                        wholesaleCost = if (isAdmin) (o.intOrNull("wholesale_cost") ?: cur?.wholesaleCost) else null,
                        unitLabel = o.str("unit_label").orEmpty(),
                        active = !archived,
                        updatedAt = remoteUpd,
                        syncStatus = if (archived) SyncStatus.DELETED else SyncStatus.SYNCED,
                    ),
                )

                val embeddedVariants = o["item_variants"] as? JsonArray
                embeddedVariants?.forEach { vEl ->
                    val vo = vEl.jsonObject
                    val vid = vo.str("id") ?: return@forEach
                    if (vo.bool("deleted")) {
                        deletedVariantIds.add(vid)
                    } else {
                        variantsToUpsert.add(
                            ItemVariantEntity(
                                id = vid,
                                itemId = id,
                                label = vo.str("label").orEmpty(),
                                sellingPrice = vo.int("selling_price").coerceAtLeast(1),
                                wholesaleCost = null,
                                barcode = vo.str("barcode"),
                                sortOrder = vo.int("sort_order"),
                                updatedAt = vo.long("updated_at"),
                            ),
                        )
                    }
                }
            }
            if (mergedItems.isNotEmpty()) db.itemDao().upsertItems(mergedItems)
            if (variantsToUpsert.isNotEmpty()) db.itemDao().upsertVariants(variantsToUpsert)
            if (deletedVariantIds.isNotEmpty()) db.itemDao().deleteVariantsByIds(deletedVariantIds)
        }

        // Sales
        val salesArr = fetchRequired(
            "sales?store_code=eq.$encStore$createdFilter&order=created_at.desc&limit=250",
        ) ?: return false
        run {
            val existingIds = db.saleDao().getExistingIds().toHashSet()
            val toInsert = salesArr.mapNotNull { el ->
                val o = el.jsonObject
                val id = o.str("id") ?: return@mapNotNull null
                if (id in existingIds) return@mapNotNull null
                val method = runCatching { PaymentMethod.valueOf(o.str("payment_method") ?: "CASH") }
                    .getOrDefault(PaymentMethod.CASH)
                val rawLinesJson = o.str("lines_json") ?: "[]"
                val safeLinesJson = if (isAdmin) rawLinesJson else scrubLineCosts(rawLinesJson)
                SaleEntity(
                    id = id,
                    createdAt = o.long("created_at"),
                    deviceLabel = o.str("device_label") ?: "Counter",
                    linesJson = safeLinesJson,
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
        val toBuyArr = fetchRequired(
            "to_buy_notes?store_code=eq.$encStore$updatedFilter&order=created_at.desc&limit=300",
        ) ?: return false
        run {
            val existing = db.toBuyDao().getAllRaw().associateBy { it.id }
            val merged = mutableListOf<ToBuyEntity>()
            for (el in toBuyArr) {
                val o = el.jsonObject
                val id = o.str("id") ?: continue
                val remoteUpd = o.long("updated_at").let { if (it > 0L) it else o.long("created_at") }
                val deleted = o.bool("deleted")
                val cur = existing[id]
                if (cur != null && cur.syncStatus == SyncStatus.PENDING && cur.updatedAt > remoteUpd) continue
                val rawRemotePhoto = o.str("photo_path").orEmpty()
                val localPhoto = resolveLocalPhoto(
                    remoteRef = rawRemotePhoto,
                    baseUrl = baseUrl,
                    anonKey = anonKey,
                    bearerToken = bearer,
                    photoStorage = photoStorage,
                ).let { resolved ->
                    when {
                        resolved.isNotBlank() -> resolved
                        rawRemotePhoto.isBlank() -> ""
                        else -> cur?.photoPath.orEmpty()
                    }
                }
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

        // Customers & Khata Tab Entries
        val customersArr = fetchRequired("customers?store_code=eq.$encStore$updatedFilter&limit=500") ?: return false
        run {
            val existing = db.ledgerDao().getCustomersRaw().associateBy { it.id }
            val merged = customersArr.mapNotNull { el ->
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

        val tabsArr = fetchRequired(
            "tab_entries?store_code=eq.$encStore$createdFilter&order=created_at.desc&limit=500",
        ) ?: return false
        run {
            val existingIds = db.ledgerDao().getTabEntryIds().toHashSet()
            val toInsert = tabsArr.mapNotNull { el ->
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

        // Admin-only Owner Vault tables & wholesale costs (never requested on STAFF accounts)
        if (isAdmin) {
            val itemCostsArr = fetchRequired("item_costs?store_code=eq.$encStore$updatedFilter&limit=500") ?: return false
            for (el in itemCostsArr) {
                val o = el.jsonObject
                val itemId = o.str("item_id") ?: continue
                db.itemDao().updateWholesaleCost(itemId, o.intOrNull("wholesale_cost"))
            }

            val saleCostsArr = fetchRequired("sale_costs?store_code=eq.$encStore$updatedFilter&limit=250") ?: return false
            for (el in saleCostsArr) {
                val o = el.jsonObject
                val saleId = o.str("sale_id") ?: continue
                db.saleDao().updateEstimatedCost(saleId, o.int("estimated_cost"))
            }

            val returnsArr = fetchRequired(
                "stock_returns?store_code=eq.$encStore$updatedFilter&order=created_at.desc&limit=300",
            ) ?: return false
            run {
                val existing = db.stockReturnDao().getAllRaw().associateBy { it.id }
                val merged = mutableListOf<StockReturnEntity>()
                for (el in returnsArr) {
                    val o = el.jsonObject
                    val id = o.str("id") ?: continue
                    val remoteUpd = o.long("updated_at").let { if (it > 0L) it else o.long("created_at") }
                    val deleted = o.bool("deleted")
                    val cur = existing[id]
                    if (cur != null && cur.syncStatus == SyncStatus.PENDING && cur.updatedAt > remoteUpd) continue
                    val rawRemotePhoto = o.str("photo_path").orEmpty()
                    val localPhoto = resolveLocalPhoto(
                        remoteRef = rawRemotePhoto,
                        baseUrl = baseUrl,
                        anonKey = anonKey,
                        bearerToken = bearer,
                        photoStorage = photoStorage,
                    ).let { resolved ->
                        when {
                            resolved.isNotBlank() -> resolved
                            rawRemotePhoto.isBlank() -> ""
                            else -> cur?.photoPath.orEmpty()
                        }
                    }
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

            val creditorsArr = fetchRequired("creditors?store_code=eq.$encStore$updatedFilter&limit=500") ?: return false
            run {
                val existing = db.ledgerDao().getCreditorsRaw().associateBy { it.id }
                val merged = creditorsArr.mapNotNull { el ->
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

            val credTxnsArr = fetchRequired(
                "creditor_txns?store_code=eq.$encStore$createdFilter&order=created_at.desc&limit=500",
            ) ?: return false
            run {
                val existingIds = db.ledgerDao().getCreditorTxnIds().toHashSet()
                val toInsert = credTxnsArr.mapNotNull { el ->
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

    private fun scrubLineCosts(linesJson: String): String = runCatching {
        val parsed = json.decodeFromString<List<SaleLineSnapshot>>(linesJson)
        json.encodeToString(parsed.map { it.copy(unitCost = null) })
    }.getOrDefault(linesJson)

    private fun postUpsert(
        tableUrl: String,
        anonKey: String,
        bearerToken: String,
        body: String,
        preferResolution: String,
    ): HttpOutcome = runCatching {
        val conn = (URL(tableUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 12_000
            doOutput = true
            setRequestProperty("apikey", anonKey)
            setRequestProperty("Authorization", "Bearer $bearerToken")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Prefer", preferResolution)
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(body)
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()
        HttpOutcome(code, text)
    }.getOrElse { err ->
        HttpOutcome(0, err.message ?: "Network error")
    }

    private fun fetchTableHttp(
        baseUrl: String,
        anonKey: String,
        bearerToken: String,
        query: String,
    ): HttpOutcome = runCatching {
        val conn = (URL("$baseUrl/rest/v1/$query").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("apikey", anonKey)
            setRequestProperty("Authorization", "Bearer $bearerToken")
            setRequestProperty("Accept", "application/json")
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()
        HttpOutcome(code, text)
    }.getOrElse { err ->
        HttpOutcome(0, err.message ?: "Network error")
    }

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

    private fun encodeSegment(segment: String): String =
        URLEncoder.encode(segment, "UTF-8").replace("+", "%20")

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
        private const val SYNC_OVERLAP_MS = 300_000L // 5 min overlap for clock skew safety
        private const val MAX_OUTBOX_ATTEMPTS = 4
        private val refreshMutex = Mutex()
        private val ADMIN_ONLY_TABLES = setOf(
            "stock_returns",
            "creditors",
            "creditor_txns",
            "item_costs",
            "item_variant_costs",
            "sale_costs",
        )
        private val IMMUTABLE_APPEND_TABLES = setOf(
            "sales",
            "sale_costs",
            "tab_entries",
            "creditor_txns",
        )
    }
}
