package com.cachesweep.cleaner.data

import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.os.storage.StorageManager
import com.cachesweep.cleaner.model.AppCacheInfo
import com.cachesweep.cleaner.model.DeviceStorageInfo
import com.cachesweep.cleaner.model.ScanSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

class CacheRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val storageStatsManager: StorageStatsManager =
        context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager

    suspend fun scanAllApps(includeSystemApps: Boolean): ScanSnapshot = withContext(Dispatchers.IO) {
        val storage = readDeviceStorage()
        val hasUsageStats = PermissionHelper.hasUsageAccess(context)
        val userHandle = Process.myUserHandle()
        val ownPackage = context.packageName

        val installed = runCatching {
            packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
        }.getOrDefault(emptyList())

        val results = ArrayList<AppCacheInfo>(installed.size)

        for (appInfo in installed) {
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
            val isOwn = appInfo.packageName == ownPackage

            if (isSystem && !includeSystemApps && !isOwn) continue
            if (!appInfo.enabled && !isOwn) continue

            val label = runCatching {
                packageManager.getApplicationLabel(appInfo).toString()
            }.getOrDefault(appInfo.packageName)

            val stats = if (hasUsageStats || isOwn) {
                queryPackageStats(appInfo.storageUuid, appInfo.packageName, userHandle)
            } else {
                Triple(0L, 0L, 0L)
            }

            results.add(
                AppCacheInfo(
                    packageName = appInfo.packageName,
                    appName = label,
                    cacheBytes = stats.first,
                    dataBytes = stats.second,
                    appBytes = stats.third,
                    isSystemApp = isSystem,
                    isOwnApp = isOwn,
                ),
            )
        }

        results.sortWith(compareByDescending<AppCacheInfo> { it.cacheBytes }.thenBy { it.appName.lowercase() })

        ScanSnapshot(
            apps = results,
            storage = storage,
            scannedAtMillis = System.currentTimeMillis(),
        )
    }

    suspend fun queryCacheBytes(packageName: String): Long = withContext(Dispatchers.IO) {
        val appInfo = runCatching {
            packageManager.getApplicationInfo(packageName, 0)
        }.getOrNull() ?: return@withContext 0L
        queryPackageStats(appInfo.storageUuid, packageName, Process.myUserHandle()).first
    }

    suspend fun clearOwnCache(): Long = withContext(Dispatchers.IO) {
        val before = folderSize(context.cacheDir) + folderSize(context.externalCacheDir)
        deleteChildren(context.cacheDir)
        deleteChildren(context.externalCacheDir)
        val after = folderSize(context.cacheDir) + folderSize(context.externalCacheDir)
        (before - after).coerceAtLeast(0L)
    }

    fun loadAppIcon(packageName: String): Drawable? = runCatching {
        packageManager.getApplicationIcon(packageName)
    }.getOrNull()

    fun readDeviceStorage(): DeviceStorageInfo {
        return runCatching {
            val total = storageStatsManager.getTotalBytes(StorageManager.UUID_DEFAULT)
            val free = storageStatsManager.getFreeBytes(StorageManager.UUID_DEFAULT)
            DeviceStorageInfo(totalBytes = total, freeBytes = free)
        }.getOrElse {
            runCatching {
                val statFs = StatFs(Environment.getDataDirectory().path)
                DeviceStorageInfo(
                    totalBytes = statFs.totalBytes,
                    freeBytes = statFs.availableBytes,
                )
            }.getOrDefault(DeviceStorageInfo())
        }
    }

    private fun queryPackageStats(
        storageUuid: UUID,
        packageName: String,
        userHandle: android.os.UserHandle,
    ): Triple<Long, Long, Long> {
        return try {
            val stats = storageStatsManager.queryStatsForPackage(storageUuid, packageName, userHandle)
            Triple(stats.cacheBytes, stats.dataBytes, stats.appBytes)
        } catch (_: SecurityException) {
            Triple(0L, 0L, 0L)
        } catch (_: PackageManager.NameNotFoundException) {
            Triple(0L, 0L, 0L)
        } catch (_: IOException) {
            Triple(0L, 0L, 0L)
        } catch (_: RuntimeException) {
            Triple(0L, 0L, 0L)
        }
    }

    private fun folderSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var total = 0L
        val stack = ArrayDeque<File>()
        stack.addLast(dir)
        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            val children = current.listFiles() ?: continue
            for (child in children) {
                if (child.isDirectory) stack.addLast(child) else total += child.length()
            }
        }
        return total
    }

    private fun deleteChildren(dir: File?) {
        if (dir == null || !dir.exists()) return
        val children = dir.listFiles() ?: return
        for (child in children) {
            runCatching { child.deleteRecursively() }
        }
    }
}
