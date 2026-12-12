package com.ledgerops.counter

import android.app.Application
import com.ledgerops.counter.core.database.StoreDatabase
import com.ledgerops.counter.core.media.PhotoStorage
import com.ledgerops.counter.core.prefs.StorePreferences
import com.ledgerops.counter.data.StoreRepository
import com.ledgerops.counter.data.sync.SupabaseSyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CounterApplication : Application() {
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
}
