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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * Offline-first background sync engine (Phase 4).
 * Drains the local Room sync_outbox to Supabase PostgREST when a family Store Code,
 * Supabase Project URL, and Anon Key are configured in Owner Vault.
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

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext as? CounterApplication ?: return@withContext Result.success()
        var prefs = app.preferences.state.value
        if (prefs.supabaseUrl.isBlank() || prefs.supabaseAnonKey.isBlank()) {
            return@withContext Result.success()
        }

        val nowSec = System.currentTimeMillis() / 1000L
        if (!prefs.account.isOfflineLocal &&
            prefs.account.refreshToken.isNotBlank() &&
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
        val bearerToken = prefs.account.accessToken.ifBlank { prefs.supabaseAnonKey }

        val outboxDao = app.database.syncOutboxDao()
        val batch = outboxDao.getBatch(50)
        if (batch.isEmpty()) {
            app.preferences.markSynced(System.currentTimeMillis())
            return@withContext Result.success()
        }

        val baseUrl = prefs.supabaseUrl.trimEnd('/')
        val succeededIds = mutableListOf<String>()

        for (entry in batch) {
            val tableUrl = "$baseUrl/rest/v1/${entry.entityType}"
            val ok = runCatching {
                val conn = (URL(tableUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    doOutput = true
                    setRequestProperty("apikey", prefs.supabaseAnonKey)
                    setRequestProperty("Authorization", "Bearer $bearerToken")
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Prefer", "resolution=merge-duplicates")
                    setRequestProperty("X-Store-Code", prefs.storeCode)
                }
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(entry.payloadJson)
                }
                val code = conn.responseCode
                conn.disconnect()
                code in 200..299
            }.getOrElse { err ->
                outboxDao.markFailed(entry.id, err.message ?: "Network error")
                false
            }
            if (ok) succeededIds.add(entry.id)
        }

        if (succeededIds.isNotEmpty()) {
            outboxDao.deleteByIds(succeededIds)
            app.preferences.markSynced(System.currentTimeMillis())
        }
        if (succeededIds.size == batch.size) Result.success() else Result.retry()
    }
}
