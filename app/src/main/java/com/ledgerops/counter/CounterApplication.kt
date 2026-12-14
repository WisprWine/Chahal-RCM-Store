package com.ledgerops.counter

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.request.crossfade
import com.ledgerops.counter.core.database.StoreDatabase
import com.ledgerops.counter.core.media.PhotoStorage
import com.ledgerops.counter.core.prefs.StorePreferences
import com.ledgerops.counter.data.StoreRepository
import com.ledgerops.counter.data.sync.SupabaseSyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CounterApplication : Application(), SingletonImageLoader.Factory {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var preferences: StorePreferences
        private set

    lateinit var database: StoreDatabase
        private set

    lateinit var photoStorage: PhotoStorage
        private set

    lateinit var repository: StoreRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = StorePreferences(this)
        database = StoreDatabase.build(this)
        photoStorage = PhotoStorage(this)
        repository = StoreRepository(this, database, photoStorage)

        appScope.launch {
            repository.ensureInitialized()
        }
        SupabaseSyncScheduler.schedulePeriodic(this)
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .crossfade(160)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.18)
                    .build()
            }
            .build()
    }
}
