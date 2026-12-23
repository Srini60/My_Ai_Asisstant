package com.cachesweep.cleaner.ui

import android.app.Application
import android.graphics.drawable.Drawable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cachesweep.cleaner.CacheSweepApp
import com.cachesweep.cleaner.data.PermissionHelper
import com.cachesweep.cleaner.model.AppCacheInfo
import com.cachesweep.cleaner.model.AppFilterMode
import com.cachesweep.cleaner.model.AppNavTab
import com.cachesweep.cleaner.model.AppSortMode
import com.cachesweep.cleaner.model.CleanEngineMode
import com.cachesweep.cleaner.model.CleaningSessionState
import com.cachesweep.cleaner.model.CleaningSpeed
import com.cachesweep.cleaner.model.DeviceStorageInfo
import com.cachesweep.cleaner.model.OemType
import com.cachesweep.cleaner.model.PermissionStatus
import com.cachesweep.cleaner.model.ShizukuStatus
import com.cachesweep.cleaner.model.UserPreferences
import com.cachesweep.cleaner.service.CleaningSessionController
import com.cachesweep.cleaner.service.OemProfiles
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val selectedTab: AppNavTab = AppNavTab.DASHBOARD,
    val isScanning: Boolean = false,
    val hasScannedOnce: Boolean = false,
    val apps: List<AppCacheInfo> = emptyList(),
    val storage: DeviceStorageInfo = DeviceStorageInfo(),
    val permissions: PermissionStatus = PermissionStatus(),
    val preferences: UserPreferences = UserPreferences(),
    val session: CleaningSessionState = CleaningSessionState(),
    val searchQuery: String = "",
    val sortMode: AppSortMode = AppSortMode.CACHE_DESC,
    val filterMode: AppFilterMode = AppFilterMode.ALL,
    val showAccessibilityDisclosure: Boolean = false,
    val showRestrictedSettingsGuide: Boolean = false,
    val detectedOem: OemType = OemProfiles.detectOem(),
    val lastScanAtMillis: Long = 0L,
) {
    val effectiveOem: OemType
        get() = OemProfiles.resolveOem(preferences.oemOverride)

    val willUseShizukuForCleanAll: Boolean
        get() = when (preferences.cleanEngineMode) {
            CleanEngineMode.AUTO_PREFER_SHIZUKU -> permissions.isShizukuReady
            CleanEngineMode.SHIZUKU_ONLY -> true
            CleanEngineMode.ACCESSIBILITY_ONLY -> false
        }

    val cleanableTargets: List<AppCacheInfo>
        get() = CleaningSessionController.buildCleanQueue(
            apps = apps,
            whitelistedPackages = preferences.whitelistedPackages,
            minCacheThresholdBytes = preferences.minCacheThresholdBytes,
            includeSystemApps = preferences.includeSystemApps,
        )

    val totalCleanableBytes: Long
        get() = cleanableTargets.sumOf { it.cacheBytes }

    val totalRawCacheBytes: Long
        get() = apps.sumOf { it.cacheBytes }

    val topCacheApps: List<AppCacheInfo>
        get() = apps
            .filter { it.cacheBytes > 0L && it.packageName !in preferences.whitelistedPackages }
            .sortedByDescending { it.cacheBytes }
            .take(5)

    val filteredApps: List<AppCacheInfo>
        get() {
            val query = searchQuery.trim().lowercase()
            val filtered = apps.filter { app ->
                val matchesQuery = query.isEmpty() ||
                    app.appName.lowercase().contains(query) ||
                    app.packageName.lowercase().contains(query)
                val isExcluded = app.packageName in preferences.whitelistedPackages
                val matchesFilter = when (filterMode) {
                    AppFilterMode.ALL -> true
                    AppFilterMode.CLEANABLE -> !isExcluded && app.cacheBytes >= preferences.minCacheThresholdBytes && app.cacheBytes > 0L
                    AppFilterMode.EXCLUDED -> isExcluded
                }
                matchesQuery && matchesFilter
            }
            return when (sortMode) {
                AppSortMode.CACHE_DESC -> filtered.sortedWith(
                    compareByDescending<AppCacheInfo> { it.cacheBytes }.thenBy { it.appName.lowercase() },
                )
                AppSortMode.NAME_ASC -> filtered.sortedBy { it.appName.lowercase() }
                AppSortMode.EXCLUDED_FIRST -> filtered.sortedWith(
                    compareByDescending<AppCacheInfo> { it.packageName in preferences.whitelistedPackages }
                        .thenByDescending { it.cacheBytes },
                )
            }
        }
}

private data class LocalScreenState(
    val selectedTab: AppNavTab = AppNavTab.DASHBOARD,
    val isScanning: Boolean = false,
    val hasScannedOnce: Boolean = false,
    val apps: List<AppCacheInfo> = emptyList(),
    val storage: DeviceStorageInfo = DeviceStorageInfo(),
    val permissions: PermissionStatus = PermissionStatus(),
    val searchQuery: String = "",
    val sortMode: AppSortMode = AppSortMode.CACHE_DESC,
    val filterMode: AppFilterMode = AppFilterMode.ALL,
    val showAccessibilityDisclosure: Boolean = false,
    val showRestrictedSettingsGuide: Boolean = false,
    val lastScanAtMillis: Long = 0L,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as CacheSweepApp
    private val cacheRepository = app.cacheRepository
    private val preferencesRepository = app.preferencesRepository
    private val sessionController = app.sessionController
    private val shizukuManager = app.shizukuManager

    private val localState = MutableStateFlow(
        LocalScreenState(permissions = currentPermissionStatus()),
    )

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val uiState: StateFlow<MainUiState> = combine(
        localState,
        preferencesRepository.preferences,
        sessionController.state,
        shizukuManager.status,
    ) { local, prefs, session, shizukuStatus ->
        MainUiState(
            selectedTab = local.selectedTab,
            isScanning = local.isScanning,
            hasScannedOnce = local.hasScannedOnce,
            apps = local.apps,
            storage = local.storage,
            permissions = local.permissions.copy(shizukuStatus = shizukuStatus),
            preferences = prefs,
            session = session,
            searchQuery = local.searchQuery,
            sortMode = local.sortMode,
            filterMode = local.filterMode,
            showAccessibilityDisclosure = local.showAccessibilityDisclosure,
            showRestrictedSettingsGuide = local.showRestrictedSettingsGuide,
            detectedOem = OemProfiles.detectOem(),
            lastScanAtMillis = local.lastScanAtMillis,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(permissions = currentPermissionStatus()),
    )

    init {
        sessionController.setOnSessionCompletedListener { freedBytes ->
            viewModelScope.launch {
                preferencesRepository.recordCleaningRun(freedBytes)
            }
        }
        scanCaches()
    }

    fun selectTab(tab: AppNavTab) {
        localState.update { it.copy(selectedTab = tab) }
    }

    fun updateSearchQuery(query: String) {
        localState.update { it.copy(searchQuery = query) }
    }

    fun setSortMode(mode: AppSortMode) {
        localState.update { it.copy(sortMode = mode) }
    }

    fun setFilterMode(mode: AppFilterMode) {
        localState.update { it.copy(filterMode = mode) }
    }

    private fun currentPermissionStatus(): PermissionStatus =
        PermissionHelper.getStatus(app).copy(shizukuStatus = shizukuManager.refreshStatus())

    fun refreshPermissionsAndMaybeScan() {
        val prevUsage = localState.value.permissions.hasUsageAccess
        val current = currentPermissionStatus()
        localState.update { it.copy(permissions = current) }
        if (!prevUsage && current.hasUsageAccess) {
            scanCaches()
        }
    }

    fun onReturnedFromCleaning() {
        refreshPermissionsAndMaybeScan()
        scanCaches()
    }

    fun scanCaches() {
        if (localState.value.isScanning) return
        viewModelScope.launch {
            val perms = currentPermissionStatus()
            localState.update { it.copy(isScanning = true, permissions = perms) }
            val includeSystem = preferencesRepository.preferences.first().includeSystemApps
            val snapshot = cacheRepository.scanAllApps(includeSystemApps = includeSystem)
            localState.update {
                it.copy(
                    isScanning = false,
                    hasScannedOnce = true,
                    apps = snapshot.apps,
                    storage = snapshot.storage,
                    lastScanAtMillis = snapshot.scannedAtMillis,
                )
            }
        }
    }

    fun onCleanAllClicked() {
        val currentPerms = currentPermissionStatus()
        localState.update { it.copy(permissions = currentPerms) }
        val prefs = uiState.value.preferences

        val shouldUseShizuku = when (prefs.cleanEngineMode) {
            CleanEngineMode.AUTO_PREFER_SHIZUKU -> currentPerms.isShizukuReady
            CleanEngineMode.SHIZUKU_ONLY -> true
            CleanEngineMode.ACCESSIBILITY_ONLY -> false
        }

        if (shouldUseShizuku) {
            if (!currentPerms.isShizukuReady) {
                onShizukuActionClicked()
                return
            }
            val currentState = uiState.value
            if (currentState.apps.isEmpty()) {
                _events.tryEmit("Scan your apps first.")
                return
            }
            sessionController.startShizukuClean(
                shizukuManager = shizukuManager,
                beforeApps = currentState.apps,
                beforeFreeBytes = currentState.storage.freeBytes,
                includeSystemApps = prefs.includeSystemApps,
            )
            return
        }

        if (!currentPerms.hasUsageAccess) {
            _events.tryEmit("Grant Usage Access first so CacheSweep can detect app caches.")
            PermissionHelper.openUsageAccessSettings(app)
            return
        }

        val targets = uiState.value.cleanableTargets
        if (targets.isEmpty()) {
            _events.tryEmit("No apps exceed your cache threshold right now.")
            return
        }

        val onlyOwnApp = targets.size == 1 && targets.first().isOwnApp
        if (!currentPerms.hasAccessibilityEnabled && !onlyOwnApp) {
            localState.update { it.copy(showAccessibilityDisclosure = true) }
            return
        }

        sessionController.startSession(
            targets = targets,
            oemOverride = prefs.oemOverride,
            speed = prefs.cleaningSpeed,
        )
    }

    fun onShizukuActionClicked() {
        when (shizukuManager.refreshStatus()) {
            ShizukuStatus.NOT_INSTALLED, ShizukuStatus.STOPPED -> {
                _events.tryEmit("Open Shizuku and start it via Wireless debugging.")
                shizukuManager.openShizukuOrDownload()
            }
            ShizukuStatus.NEEDS_PERMISSION -> {
                val requested = shizukuManager.requestPermission()
                if (!requested) {
                    _events.tryEmit("Could not request Shizuku permission. Check if Shizuku is running.")
                }
            }
            ShizukuStatus.READY -> {
                _events.tryEmit("Shizuku Instant 1-tap mode is ready!")
            }
        }
    }

    fun setCleanEngineMode(mode: CleanEngineMode) {
        viewModelScope.launch {
            preferencesRepository.setCleanEngineMode(mode)
        }
    }

    fun onCleanSingleApp(target: AppCacheInfo) {
        val currentPerms = PermissionHelper.getStatus(app)
        localState.update { it.copy(permissions = currentPerms) }

        if (target.isOwnApp) {
            sessionController.startSession(
                targets = listOf(target),
                oemOverride = uiState.value.preferences.oemOverride,
                speed = uiState.value.preferences.cleaningSpeed,
            )
            return
        }

        if (!currentPerms.hasAccessibilityEnabled) {
            _events.tryEmit("Opening ${target.appName} settings — enable Auto-Clean for 1-tap mode.")
            PermissionHelper.openAppDetailsSettings(app, target.packageName)
            return
        }

        val prefs = uiState.value.preferences
        sessionController.startSession(
            targets = listOf(target),
            oemOverride = prefs.oemOverride,
            speed = prefs.cleaningSpeed,
        )
    }

    fun stopCleaning() {
        sessionController.cancelSession(returnToApp = true)
    }

    fun dismissSessionSummary() {
        sessionController.dismissSummary()
        scanCaches()
    }

    fun toggleWhitelist(packageName: String) {
        viewModelScope.launch {
            preferencesRepository.toggleWhitelist(packageName)
        }
    }

    fun setIncludeSystemApps(include: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setIncludeSystemApps(include)
            localState.update { it.copy(isScanning = true) }
            val snapshot = cacheRepository.scanAllApps(includeSystemApps = include)
            localState.update {
                it.copy(
                    isScanning = false,
                    hasScannedOnce = true,
                    apps = snapshot.apps,
                    storage = snapshot.storage,
                    lastScanAtMillis = snapshot.scannedAtMillis,
                )
            }
        }
    }

    fun setMinCacheThreshold(bytes: Long) {
        viewModelScope.launch {
            preferencesRepository.setMinCacheThresholdBytes(bytes)
        }
    }

    fun setOemOverride(oemType: OemType) {
        viewModelScope.launch {
            preferencesRepository.setOemOverride(oemType)
        }
    }

    fun setCleaningSpeed(speed: CleaningSpeed) {
        viewModelScope.launch {
            preferencesRepository.setCleaningSpeed(speed)
        }
    }

    fun openUsageAccessSettings() {
        PermissionHelper.openUsageAccessSettings(app)
    }

    fun showAccessibilityDisclosure() {
        localState.update { it.copy(showAccessibilityDisclosure = true) }
    }

    fun dismissAccessibilityDisclosure() {
        localState.update { it.copy(showAccessibilityDisclosure = false) }
    }

    fun acceptAccessibilityDisclosure() {
        localState.update { it.copy(showAccessibilityDisclosure = false) }
        PermissionHelper.openAccessibilitySettings(app)
    }

    fun showRestrictedSettingsGuide() {
        localState.update { it.copy(showRestrictedSettingsGuide = true) }
    }

    fun dismissRestrictedSettingsGuide() {
        localState.update { it.copy(showRestrictedSettingsGuide = false) }
    }

    fun openOwnAppInfo() {
        localState.update { it.copy(showRestrictedSettingsGuide = false) }
        PermissionHelper.openOwnAppInfo(app)
    }

    fun openAccessibilitySettingsFromGuide() {
        localState.update { it.copy(showRestrictedSettingsGuide = false) }
        PermissionHelper.openAccessibilitySettings(app)
    }

    fun requestBatteryExemption() {
        PermissionHelper.requestIgnoreBatteryOptimizations(app)
    }

    fun openAppDetails(packageName: String) {
        PermissionHelper.openAppDetailsSettings(app, packageName)
    }

    fun loadAppIcon(packageName: String): Drawable? = cacheRepository.loadAppIcon(packageName)
}
