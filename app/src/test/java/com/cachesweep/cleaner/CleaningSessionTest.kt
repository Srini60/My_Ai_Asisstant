package com.cachesweep.cleaner

import com.cachesweep.cleaner.model.AppCacheInfo
import com.cachesweep.cleaner.service.CleaningSessionController
import org.junit.Assert.assertEquals
import org.junit.Test

class CleaningSessionTest {

    private fun app(
        pkg: String,
        cacheMb: Long,
        isSystem: Boolean = false,
        isOwn: Boolean = false,
    ) = AppCacheInfo(
        packageName = pkg,
        appName = pkg,
        cacheBytes = cacheMb * 1024L * 1024L,
        dataBytes = 100L * 1024L * 1024L,
        appBytes = 50L * 1024L * 1024L,
        isSystemApp = isSystem,
        isOwnApp = isOwn,
    )

    @Test
    fun buildCleanQueue_filtersWhitelistThresholdAndSystemAppsAndSortsDesc() {
        val apps = listOf(
            app("com.small", cacheMb = 1),
            app("com.big", cacheMb = 350),
            app("com.whitelisted", cacheMb = 500),
            app("com.system", cacheMb = 200, isSystem = true),
            app("com.medium", cacheMb = 45),
            app("com.zero", cacheMb = 0),
        )

        val queue = CleaningSessionController.buildCleanQueue(
            apps = apps,
            whitelistedPackages = setOf("com.whitelisted"),
            minCacheThresholdBytes = 5L * 1024L * 1024L,
            includeSystemApps = false,
        )

        assertEquals(listOf("com.big", "com.medium"), queue.map { it.packageName })
    }

    @Test
    fun buildCleanQueue_includesSystemAppsWhenEnabledAndRespectsZeroThreshold() {
        val apps = listOf(
            app("com.small", cacheMb = 1),
            app("com.system", cacheMb = 200, isSystem = true),
            app("com.zero", cacheMb = 0),
        )

        val queue = CleaningSessionController.buildCleanQueue(
            apps = apps,
            whitelistedPackages = emptySet(),
            minCacheThresholdBytes = 0L,
            includeSystemApps = true,
        )

        assertEquals(listOf("com.system", "com.small"), queue.map { it.packageName })
    }
}
