package com.cachesweep.cleaner

import android.app.Application
import com.cachesweep.cleaner.data.CacheRepository
import com.cachesweep.cleaner.data.PreferencesRepository
import com.cachesweep.cleaner.service.CleaningNotificationHelper
import com.cachesweep.cleaner.service.CleaningSessionController
import com.cachesweep.cleaner.shizuku.ShizukuCacheManager

class CacheSweepApp : Application() {
    lateinit var preferencesRepository: PreferencesRepository
        private set

    lateinit var cacheRepository: CacheRepository
        private set

    lateinit var shizukuManager: ShizukuCacheManager
        private set

    lateinit var sessionController: CleaningSessionController
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(this)
        cacheRepository = CacheRepository(this)
        shizukuManager = ShizukuCacheManager(this)
        CleaningNotificationHelper.ensureChannel(this)
        sessionController = CleaningSessionController(this, cacheRepository)
    }
}
