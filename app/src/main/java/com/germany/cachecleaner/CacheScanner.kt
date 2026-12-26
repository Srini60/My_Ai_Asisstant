package com.germany.cachecleaner

import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Process
import android.os.storage.StorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppCacheInfo(
    val packageName: String,
    val appName: String,
    val cacheBytes: Long,
    val isSystemApp: Boolean
)

object CacheScanner {
    suspend fun scanInstalledAppsCache(context: Context): List<AppCacheInfo> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val storageStatsManager =
                context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
            val storageManager =
                context.getSystemService(Context.STORAGE_SERVICE) as StorageManager
            val userHandle = Process.myUserHandle()

            val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            val results = mutableListOf<AppCacheInfo>()

            for (app in apps) {
                try {
                    val uuid = storageManager.getUuidForPath(java.io.File(app.sourceDir))
                    val stats = storageStatsManager.queryStatsForPackage(
                        uuid,
                        app.packageName,
                        userHandle
                    )
                    val cacheBytes = stats.cacheBytes
                    if (cacheBytes > 0L) {
                        val label = pm.getApplicationLabel(app).toString()
                        val isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                        results.add(
                            AppCacheInfo(
                                packageName = app.packageName,
                                appName = label,
                                cacheBytes = cacheBytes,
                                isSystemApp = isSystem
                            )
                        )
                    }
                } catch (_: Exception) {
                    // Skip packages that cannot be queried or have no accessible stats
                }
            }

            results.sortedByDescending { it.cacheBytes }
        }

    fun formatBytes(bytes: Long): String {
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format("%.2f GB", bytes / gb)
            bytes >= mb -> String.format("%.1f MB", bytes / mb)
            bytes >= kb -> String.format("%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }
}
