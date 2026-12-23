package com.cachesweep.cleaner.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.cachesweep.cleaner.MainActivity
import com.cachesweep.cleaner.data.CacheRepository
import com.cachesweep.cleaner.model.AppCacheInfo
import com.cachesweep.cleaner.model.AppCleanLogEntry
import com.cachesweep.cleaner.model.AppCleanOutcome
import com.cachesweep.cleaner.model.AppStepStage
import com.cachesweep.cleaner.model.CleaningSessionState
import com.cachesweep.cleaner.model.CleaningSpeed
import com.cachesweep.cleaner.model.OemType
import com.cachesweep.cleaner.model.SessionPhase
import com.cachesweep.cleaner.shizuku.ShizukuCacheManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Coordinates the sequential single-click cache cleaning queue between the UI
 * and [CacheCleanerAccessibilityService].
 *
 * The accessibility service checks [state] before performing ANY action, so outside
 * of an explicit user-started session it stays completely dormant.
 */
class CleaningSessionController(
    private val context: Context,
    private val cacheRepository: CacheRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(CleaningSessionState())
    val state: StateFlow<CleaningSessionState> = _state.asStateFlow()

    private val queue = ArrayList<AppCacheInfo>()
    private var activeIndex = 0
    private var activeOem: OemType = OemType.AUTO
    private var activeSpeed: CleaningSpeed = CleaningSpeed.BALANCED
    private var watchdogJob: Job? = null
    private var advanceJob: Job? = null
    private var stageEnteredAtMillis: Long = 0L
    private var scrollAttemptsForCurrentApp: Int = 0
    private var lastActionTimestamp: Long = 0L
    private var onSessionPersisted: ((Long) -> Unit)? = null

    fun setOnSessionCompletedListener(listener: (freedBytes: Long) -> Unit) {
        onSessionPersisted = listener
    }

    fun getActiveOemConfig(): OemProfileConfig = OemProfiles.configFor(activeOem)

    fun getActiveSpeed(): CleaningSpeed = activeSpeed

    fun getCurrentTarget(): AppCacheInfo? {
        if (!_state.value.isActive) return null
        return queue.getOrNull(activeIndex)
    }

    fun canPerformActionNow(minIntervalMs: Long = activeSpeed.stepDelayMs): Boolean {
        val now = System.currentTimeMillis()
        return (now - lastActionTimestamp) >= minIntervalMs
    }

    fun markActionPerformed() {
        lastActionTimestamp = System.currentTimeMillis()
    }

    fun tryConsumeScrollAttempt(maxAttempts: Int = 3): Boolean {
        if (scrollAttemptsForCurrentApp >= maxAttempts) return false
        scrollAttemptsForCurrentApp++
        markActionPerformed()
        return true
    }

    fun startSession(
        targets: List<AppCacheInfo>,
        oemOverride: OemType,
        speed: CleaningSpeed,
    ) {
        if (_state.value.isActive) return

        activeOem = OemProfiles.resolveOem(oemOverride)
        activeSpeed = speed
        queue.clear()
        val remoteTargets = targets.filter { !it.isOwnApp }
        val ownTarget = targets.firstOrNull { it.isOwnApp }

        _state.value = CleaningSessionState(
            phase = SessionPhase.PREPARING,
            totalCount = remoteTargets.size + if (ownTarget != null) 1 else 0,
            estimatedTargetBytes = targets.sumOf { it.cacheBytes },
            startedAtMillis = System.currentTimeMillis(),
        )

        scope.launch {
            var ownFreed = 0L
            val initialLogs = mutableListOf<AppCleanLogEntry>()
            var initialCleaned = 0
            var initialIndex = 0

            if (ownTarget != null) {
                ownFreed = cacheRepository.clearOwnCache()
                val outcome = if (ownFreed > 0L) AppCleanOutcome.CLEANED else AppCleanOutcome.SKIPPED_ALREADY_EMPTY
                if (outcome == AppCleanOutcome.CLEANED) initialCleaned++
                initialLogs.add(
                    AppCleanLogEntry(
                        packageName = ownTarget.packageName,
                        appName = ownTarget.appName,
                        beforeBytes = ownTarget.cacheBytes,
                        reclaimedBytes = ownFreed,
                        outcome = outcome,
                    ),
                )
                initialIndex = 1
            }

            if (remoteTargets.isEmpty()) {
                val finished = _state.value.copy(
                    phase = SessionPhase.COMPLETED,
                    currentIndex = initialIndex,
                    cleanedCount = initialCleaned,
                    skippedCount = if (ownTarget != null && initialCleaned == 0) 1 else 0,
                    reclaimedBytes = ownFreed,
                    finishedAtMillis = System.currentTimeMillis(),
                    results = initialLogs,
                )
                _state.value = finished
                CleaningNotificationHelper.showCompleted(context, ownFreed, initialCleaned, cancelled = false)
                onSessionPersisted?.invoke(ownFreed)
                return@launch
            }

            queue.addAll(remoteTargets)
            activeIndex = 0

            _state.update {
                it.copy(
                    phase = SessionPhase.RUNNING,
                    currentIndex = initialIndex,
                    cleanedCount = initialCleaned,
                    skippedCount = if (ownTarget != null && initialCleaned == 0) 1 else 0,
                    reclaimedBytes = ownFreed,
                    results = initialLogs,
                )
            }

            launchCurrentTarget()
        }
    }

    fun transitionStage(newStage: AppStepStage) {
        if (!_state.value.isActive) return
        if (_state.value.currentStage == newStage) return
        stageEnteredAtMillis = System.currentTimeMillis()
        scrollAttemptsForCurrentApp = 0
        _state.update { it.copy(currentStage = newStage) }
    }

    fun millisInCurrentStage(): Long =
        (System.currentTimeMillis() - stageEnteredAtMillis).coerceAtLeast(0L)

    fun notifyClearCacheClicked(packageName: String) {
        val target = getCurrentTarget() ?: return
        if (target.packageName != packageName) return
        if (advanceJob?.isActive == true) return

        transitionStage(AppStepStage.VERIFYING_CLEARED)
        watchdogJob?.cancel()

        advanceJob = scope.launch {
            delay(activeSpeed.stepDelayMs + 280L)
            if (!_state.value.isActive || getCurrentTarget()?.packageName != packageName) return@launch
            var afterBytes = cacheRepository.queryCacheBytes(packageName)
            if (afterBytes >= target.cacheBytes && target.cacheBytes > 0L) {
                // StorageStatsManager can lag briefly on some flash controllers; poll once more.
                delay(420L)
                if (!_state.value.isActive || getCurrentTarget()?.packageName != packageName) return@launch
                afterBytes = cacheRepository.queryCacheBytes(packageName)
            }
            val measuredReclaimed = (target.cacheBytes - afterBytes).coerceAtLeast(0L)
            recordAndAdvance(
                target = target,
                outcome = AppCleanOutcome.CLEANED,
                reclaimedBytes = measuredReclaimed,
            )
        }
    }

    fun notifySkipCurrentApp(packageName: String, outcome: AppCleanOutcome) {
        val target = getCurrentTarget() ?: return
        if (target.packageName != packageName) return
        if (advanceJob?.isActive == true) return
        advanceJob = scope.launch {
            delay(180L)
            if (!_state.value.isActive || getCurrentTarget()?.packageName != packageName) return@launch
            recordAndAdvance(target = target, outcome = outcome, reclaimedBytes = 0L)
        }
    }

    fun cancelSession(returnToApp: Boolean = false) {
        if (!_state.value.isActive) return
        watchdogJob?.cancel()
        advanceJob?.cancel()

        val remaining = queue.drop(activeIndex).map { app ->
            AppCleanLogEntry(
                packageName = app.packageName,
                appName = app.appName,
                beforeBytes = app.cacheBytes,
                reclaimedBytes = 0L,
                outcome = AppCleanOutcome.SKIPPED_CANCELLED,
            )
        }

        val snapshot = _state.value.let { current ->
            current.copy(
                phase = SessionPhase.CANCELLED,
                skippedCount = current.skippedCount + remaining.size,
                finishedAtMillis = System.currentTimeMillis(),
                results = current.results + remaining,
            )
        }
        queue.clear()
        _state.value = snapshot
        CleaningNotificationHelper.showCompleted(
            context = context,
            freedBytes = snapshot.reclaimedBytes,
            cleanedCount = snapshot.cleanedCount,
            cancelled = true,
        )
        onSessionPersisted?.invoke(snapshot.reclaimedBytes)
        if (returnToApp) {
            bringMainAppToFront()
        }
    }

    fun dismissSummary() {
        if (!_state.value.isActive) {
            _state.value = CleaningSessionState()
        }
    }

    /**
     * Silent single-click cache trimming using Shizuku (`pm trim-caches`).
     * Never opens Settings screens and never requires Accessibility or Restricted Settings.
     */
    fun startShizukuClean(
        shizukuManager: ShizukuCacheManager,
        beforeApps: List<AppCacheInfo>,
        beforeFreeBytes: Long,
        includeSystemApps: Boolean,
    ) {
        if (_state.value.isActive) return

        val beforeByPkg = beforeApps.associateBy { it.packageName }
        val beforeTotalCache = beforeApps.sumOf { it.cacheBytes }

        _state.value = CleaningSessionState(
            phase = SessionPhase.RUNNING,
            totalCount = 1,
            currentIndex = 0,
            currentAppName = "All apps (silent Shizuku mode)",
            estimatedTargetBytes = beforeTotalCache,
            startedAtMillis = System.currentTimeMillis(),
            isSilentShizukuRun = true,
        )

        scope.launch {
            val ownFreed = cacheRepository.clearOwnCache()
            val trimResult = shizukuManager.trimAllCaches()

            if (trimResult.isFailure) {
                val message = trimResult.exceptionOrNull()?.message
                    ?: "Could not trim caches through Shizuku."
                _state.value = _state.value.copy(
                    phase = SessionPhase.CANCELLED,
                    failedCount = 1,
                    reclaimedBytes = ownFreed,
                    finishedAtMillis = System.currentTimeMillis(),
                    errorMessage = message,
                )
                return@launch
            }

            // Allow StorageStatsManager a brief window to reflect newly trimmed caches.
            delay(900L)
            val afterSnapshot = cacheRepository.scanAllApps(includeSystemApps = includeSystemApps)
            val afterTotalCache = afterSnapshot.apps.sumOf { it.cacheBytes }

            val logs = ArrayList<AppCleanLogEntry>()
            var cleanedCount = 0
            for (afterApp in afterSnapshot.apps) {
                val beforeBytes = beforeByPkg[afterApp.packageName]?.cacheBytes ?: 0L
                val diff = (beforeBytes - afterApp.cacheBytes).coerceAtLeast(0L)
                if (diff > 0L) {
                    cleanedCount++
                    logs.add(
                        AppCleanLogEntry(
                            packageName = afterApp.packageName,
                            appName = afterApp.appName,
                            beforeBytes = beforeBytes,
                            reclaimedBytes = diff,
                            outcome = AppCleanOutcome.CLEANED,
                        ),
                    )
                }
            }
            logs.sortByDescending { it.reclaimedBytes }

            val cacheDelta = (beforeTotalCache - afterTotalCache).coerceAtLeast(0L)
            val freeDelta = (afterSnapshot.storage.freeBytes - beforeFreeBytes).coerceAtLeast(0L)
            val totalReclaimed = maxOf(cacheDelta, freeDelta, ownFreed)

            val finished = _state.value.copy(
                phase = SessionPhase.COMPLETED,
                currentIndex = 1,
                cleanedCount = cleanedCount.coerceAtLeast(if (totalReclaimed > 0L) 1 else 0),
                reclaimedBytes = totalReclaimed,
                finishedAtMillis = System.currentTimeMillis(),
                results = logs,
                isSilentShizukuRun = true,
            )
            _state.value = finished
            CleaningNotificationHelper.showCompleted(
                context = context,
                freedBytes = totalReclaimed,
                cleanedCount = finished.cleanedCount,
                cancelled = false,
            )
            onSessionPersisted?.invoke(totalReclaimed)
        }
    }

    private fun launchCurrentTarget() {
        val target = queue.getOrNull(activeIndex) ?: run {
            finishSession()
            return
        }

        advanceJob?.cancel()
        watchdogJob?.cancel()
        stageEnteredAtMillis = System.currentTimeMillis()
        scrollAttemptsForCurrentApp = 0
        lastActionTimestamp = 0L

        val offset = if (_state.value.results.any { it.packageName == context.packageName }) 1 else 0
        val updatedState = _state.value.copy(
            phase = SessionPhase.RUNNING,
            currentIndex = activeIndex + offset,
            currentPackageName = target.packageName,
            currentAppName = target.appName,
            currentStage = AppStepStage.AWAITING_APP_INFO,
        )
        _state.value = updatedState
        CleaningNotificationHelper.updateProgress(context, updatedState)

        val opened = openAppSettings(target.packageName)
        if (!opened) {
            recordAndAdvance(target, AppCleanOutcome.FAILED, 0L)
            return
        }

        watchdogJob = scope.launch {
            delay(activeSpeed.perAppTimeoutMs)
            if (_state.value.isActive && getCurrentTarget()?.packageName == target.packageName) {
                if (_state.value.currentStage == AppStepStage.VERIFYING_CLEARED) {
                    val afterBytes = cacheRepository.queryCacheBytes(target.packageName)
                    val reclaimed = (target.cacheBytes - afterBytes).coerceAtLeast(0L)
                    recordAndAdvance(target, AppCleanOutcome.CLEANED, reclaimed)
                } else {
                    recordAndAdvance(target, AppCleanOutcome.SKIPPED_TIMEOUT, 0L)
                }
            }
        }
    }

    private fun recordAndAdvance(
        target: AppCacheInfo,
        outcome: AppCleanOutcome,
        reclaimedBytes: Long,
    ) {
        watchdogJob?.cancel()
        val entry = AppCleanLogEntry(
            packageName = target.packageName,
            appName = target.appName,
            beforeBytes = target.cacheBytes,
            reclaimedBytes = reclaimedBytes.coerceAtLeast(0L),
            outcome = outcome,
        )

        _state.update { current ->
            current.copy(
                cleanedCount = current.cleanedCount + if (outcome == AppCleanOutcome.CLEANED) 1 else 0,
                skippedCount = current.skippedCount + if (
                    outcome == AppCleanOutcome.SKIPPED_ALREADY_EMPTY ||
                    outcome == AppCleanOutcome.SKIPPED_TIMEOUT ||
                    outcome == AppCleanOutcome.SKIPPED_CANCELLED
                ) 1 else 0,
                failedCount = current.failedCount + if (outcome == AppCleanOutcome.FAILED) 1 else 0,
                reclaimedBytes = current.reclaimedBytes + entry.reclaimedBytes,
                results = current.results + entry,
            )
        }

        activeIndex++
        if (activeIndex < queue.size) {
            launchCurrentTarget()
        } else {
            finishSession()
        }
    }

    private fun finishSession() {
        watchdogJob?.cancel()
        advanceJob?.cancel()
        queue.clear()

        val finished = _state.value.copy(
            phase = SessionPhase.COMPLETED,
            currentIndex = _state.value.totalCount,
            currentPackageName = "",
            currentAppName = "",
            finishedAtMillis = System.currentTimeMillis(),
        )
        _state.value = finished
        CleaningNotificationHelper.showCompleted(
            context = context,
            freedBytes = finished.reclaimedBytes,
            cleanedCount = finished.cleanedCount,
            cancelled = false,
        )
        onSessionPersisted?.invoke(finished.reclaimedBytes)
        bringMainAppToFront()
    }

    private fun openAppSettings(packageName: String): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS,
            )
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            runCatching {
                context.startActivity(fallback)
                true
            }.getOrDefault(false)
        }
    }

    private fun bringMainAppToFront() {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_SESSION_FINISHED, true)
        }
        runCatching { context.startActivity(intent) }
    }

    companion object {
        /**
         * Pure helper for selecting which apps belong in a single-click cleaning queue.
         * Extracted so it can be thoroughly unit tested.
         */
        fun buildCleanQueue(
            apps: List<AppCacheInfo>,
            whitelistedPackages: Set<String>,
            minCacheThresholdBytes: Long,
            includeSystemApps: Boolean,
        ): List<AppCacheInfo> {
            return apps
                .filter { app ->
                    (includeSystemApps || !app.isSystemApp || app.isOwnApp) &&
                        app.packageName !in whitelistedPackages &&
                        app.cacheBytes > 0L &&
                        app.cacheBytes >= minCacheThresholdBytes
                }
                .sortedByDescending { it.cacheBytes }
        }
    }
}
