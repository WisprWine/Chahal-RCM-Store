package com.chahal.rcmstore

import android.app.Application
import com.chahal.rcmstore.core.database.StoreDatabase
import com.chahal.rcmstore.core.media.PhotoStorage
import com.chahal.rcmstore.core.prefs.StorePreferences
import com.chahal.rcmstore.data.StoreRepository
import com.chahal.rcmstore.data.sync.SupabaseSyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ChahalStoreApp : Application() {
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
