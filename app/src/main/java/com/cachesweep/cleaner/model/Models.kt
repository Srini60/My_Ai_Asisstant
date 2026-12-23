package com.cachesweep.cleaner.model

enum class CleanEngineMode(val displayName: String, val description: String) {
    AUTO_PREFER_SHIZUKU(
        "Auto (Prefer Shizuku)",
        "Uses silent instant 1-tap Shizuku whenever ready; falls back to Accessibility Auto-Clean",
    ),
    SHIZUKU_ONLY(
        "Shizuku Instant only",
        "Trims all app caches silently in 1–3 seconds (no Restricted Settings, ignores whitelist)",
    ),
    ACCESSIBILITY_ONLY(
        "Accessibility Auto-Clean",
        "Taps Clear cache per app in Settings (supports per-app whitelist, no Shizuku needed)",
    ),
}

enum class ShizukuStatus(val label: String) {
    NOT_INSTALLED("Not installed"),
    STOPPED("Installed · Not running"),
    NEEDS_PERMISSION("Running · Needs permission"),
    READY("Ready · Instant 1-tap active"),
}

enum class OemType(val displayName: String, val navigationHint: String) {
    AUTO("Auto-detect", "Automatically selects the best rules for your phone"),
    PIXEL_AOSP("Pixel / Stock Android", "Settings → App info → Storage & cache → Clear cache"),
    SAMSUNG_ONE_UI("Samsung One UI", "Settings → Apps → Storage → Clear cache"),
    XIAOMI_MIUI("Xiaomi MIUI / HyperOS", "Security → Clear data → Clear cache → OK"),
    ONEPLUS_OXYGEN("OnePlus OxygenOS", "Settings → App info → Storage usage → Clear cache"),
    OPPO_COLOROS("OPPO / Realme ColorOS", "Settings → App info → Storage usage → Clear cache"),
    VIVO_FUNTOUCH("Vivo / iQOO FuntouchOS", "Settings → App info → Storage & cache → Clear cache"),
    NOTHING_OS("Nothing OS", "Settings → App info → Storage & cache → Clear cache"),
    MOTOROLA("Motorola", "Settings → App info → Storage & cache → Clear cache"),
    HUAWEI_HONOR("Huawei / Honor", "Settings → Apps → Storage → Clear cache"),
}

enum class CleaningSpeed(
    val displayName: String,
    val description: String,
    val stepDelayMs: Long,
    val perAppTimeoutMs: Long,
) {
    FAST("Fast", "Best for newer flagship phones (3s timeout)", 260L, 3200L),
    BALANCED("Balanced", "Recommended for most phones (5s timeout)", 420L, 5000L),
    SAFE("Safe", "Extra time for slower phones or large caches (7.5s timeout)", 680L, 7500L),
}

enum class AppSortMode(val label: String) {
    CACHE_DESC("Largest cache"),
    NAME_ASC("Name (A–Z)"),
    EXCLUDED_FIRST("Excluded first"),
}

enum class AppFilterMode(val label: String) {
    ALL("All"),
    CLEANABLE("Cleanable"),
    EXCLUDED("Excluded"),
}

enum class AppNavTab(val label: String) {
    DASHBOARD("Dashboard"),
    APPS("Apps"),
    SETTINGS("Settings"),
}

data class AppCacheInfo(
    val packageName: String,
    val appName: String,
    val cacheBytes: Long,
    val dataBytes: Long,
    val appBytes: Long,
    val isSystemApp: Boolean,
    val isOwnApp: Boolean = false,
)

data class DeviceStorageInfo(
    val totalBytes: Long = 0L,
    val freeBytes: Long = 0L,
) {
    val usedBytes: Long
        get() = (totalBytes - freeBytes).coerceAtLeast(0L)

    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class ScanSnapshot(
    val apps: List<AppCacheInfo> = emptyList(),
    val storage: DeviceStorageInfo = DeviceStorageInfo(),
    val scannedAtMillis: Long = 0L,
)

data class PermissionStatus(
    val hasUsageAccess: Boolean = false,
    val hasAccessibilityEnabled: Boolean = false,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val shizukuStatus: ShizukuStatus = ShizukuStatus.NOT_INSTALLED,
) {
    val isShizukuReady: Boolean
        get() = shizukuStatus == ShizukuStatus.READY

    val isReadyForOneTapClean: Boolean
        get() = hasUsageAccess && (isShizukuReady || hasAccessibilityEnabled)
}

data class UserPreferences(
    val whitelistedPackages: Set<String> = emptySet(),
    val includeSystemApps: Boolean = false,
    val minCacheThresholdBytes: Long = 1024L * 1024L, // 1 MB default
    val oemOverride: OemType = OemType.AUTO,
    val cleaningSpeed: CleaningSpeed = CleaningSpeed.BALANCED,
    val cleanEngineMode: CleanEngineMode = CleanEngineMode.AUTO_PREFER_SHIZUKU,
    val lastCleanedAtMillis: Long = 0L,
    val lastFreedBytes: Long = 0L,
    val totalFreedAllTimeBytes: Long = 0L,
)

enum class AppCleanOutcome(val label: String) {
    CLEANED("Cleared"),
    SKIPPED_ALREADY_EMPTY("Already empty"),
    SKIPPED_TIMEOUT("Skipped (timeout)"),
    SKIPPED_CANCELLED("Cancelled"),
    FAILED("Couldn't open"),
}

data class AppCleanLogEntry(
    val packageName: String,
    val appName: String,
    val beforeBytes: Long,
    val reclaimedBytes: Long,
    val outcome: AppCleanOutcome,
)

enum class SessionPhase {
    IDLE,
    PREPARING,
    RUNNING,
    COMPLETED,
    CANCELLED,
}

enum class AppStepStage {
    AWAITING_APP_INFO,
    AWAITING_STORAGE_SCREEN,
    AWAITING_MIUI_SHEET,
    AWAITING_MIUI_CONFIRM,
    VERIFYING_CLEARED,
}

data class CleaningSessionState(
    val phase: SessionPhase = SessionPhase.IDLE,
    val currentIndex: Int = 0,
    val totalCount: Int = 0,
    val currentPackageName: String = "",
    val currentAppName: String = "",
    val currentStage: AppStepStage = AppStepStage.AWAITING_APP_INFO,
    val cleanedCount: Int = 0,
    val skippedCount: Int = 0,
    val failedCount: Int = 0,
    val reclaimedBytes: Long = 0L,
    val estimatedTargetBytes: Long = 0L,
    val startedAtMillis: Long = 0L,
    val finishedAtMillis: Long = 0L,
    val results: List<AppCleanLogEntry> = emptyList(),
    val isSilentShizukuRun: Boolean = false,
    val errorMessage: String? = null,
) {
    val isActive: Boolean
        get() = phase == SessionPhase.PREPARING || phase == SessionPhase.RUNNING

    val progressFraction: Float
        get() = if (totalCount > 0) (currentIndex.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f

    val elapsedMillis: Long
        get() = if (startedAtMillis == 0L) 0L else {
            val end = if (finishedAtMillis > 0L) finishedAtMillis else System.currentTimeMillis()
            (end - startedAtMillis).coerceAtLeast(0L)
        }
}
