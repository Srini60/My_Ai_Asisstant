package com.cachesweep.cleaner.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.ContextCompat
import com.cachesweep.cleaner.CacheSweepApp
import com.cachesweep.cleaner.model.AppCleanOutcome
import com.cachesweep.cleaner.model.AppStepStage
import com.cachesweep.cleaner.model.SessionPhase

/**
 * Automated "Clear cache" AccessibilityService.
 *
 * Strict safety guarantees:
 * 1. Does NOTHING unless the user explicitly tapped "Clean All Cache" or cleaned a single app.
 * 2. Scoped in XML config strictly to System Settings / OEM app-details packages.
 * 3. NEVER clicks "Clear storage", "Clear data" (except MIUI's two-step sheet trigger which ONLY
 *    clicks "Clear cache" inside the resulting menu and verifies the confirm dialog mentions cache),
 *    "Manage space", "Uninstall", or "Force stop".
 * 4. Cancels cleanly if the screen turns off or the user taps Stop in the notification.
 */
class CacheCleanerAccessibilityService : AccessibilityService() {

    private lateinit var controller: CleaningSessionController
    private var screenOffReceiver: BroadcastReceiver? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        val app = applicationContext as CacheSweepApp
        controller = app.sessionController

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_SCREEN_OFF && controller.state.value.isActive) {
                    controller.cancelSession(returnToApp = false)
                }
            }
        }
        screenOffReceiver = receiver
        ContextCompat.registerReceiver(
            this,
            receiver,
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!::controller.isInitialized || event == null) return

        val session = controller.state.value
        if (session.phase != SessionPhase.RUNNING) return

        val target = controller.getCurrentTarget() ?: return
        val eventPkg = event.packageName?.toString().orEmpty()
        val oemConfig = controller.getActiveOemConfig()

        if (eventPkg !in oemConfig.settingsPackages && eventPkg !in OemProfiles.ALLOWED_SETTINGS_PACKAGES) {
            return
        }

        if (!controller.canPerformActionNow(minIntervalMs = 200L)) return

        val root = rootInActiveWindow ?: return

        when (session.currentStage) {
            AppStepStage.AWAITING_APP_INFO -> handleAppInfoOrStorage(root, target.packageName, eventPkg, oemConfig)
            AppStepStage.AWAITING_STORAGE_SCREEN -> handleStorageScreen(root, target.packageName, oemConfig)
            AppStepStage.AWAITING_MIUI_SHEET -> handleMiuiSheet(root, target.packageName)
            AppStepStage.AWAITING_MIUI_CONFIRM -> handleMiuiConfirm(root, target.packageName)
            AppStepStage.VERIFYING_CLEARED -> handleVerifyCleared(root, target.packageName, oemConfig)
        }
    }

    override fun onInterrupt() {
        if (::controller.isInitialized && controller.state.value.isActive) {
            controller.cancelSession(returnToApp = false)
        }
    }

    override fun onDestroy() {
        screenOffReceiver?.let { receiver ->
            runCatching { unregisterReceiver(receiver) }
        }
        screenOffReceiver = null
        super.onDestroy()
    }

    private fun handleAppInfoOrStorage(
        root: AccessibilityNodeInfo,
        targetPkg: String,
        eventPkg: String,
        oemConfig: OemProfileConfig,
    ) {
        // 1. Check if "Clear cache" button is already visible directly (some Android versions/skins).
        val clearCacheNode = findSafeClearCacheNode(root, oemConfig)
        if (clearCacheNode != null) {
            clickOrSkipClearCache(clearCacheNode, targetPkg)
            return
        }

        // 2. Xiaomi MIUI / HyperOS uses Security Center bottom bar "Clear data" -> "Clear cache" sheet.
        if (oemConfig.usesMiuiClearDataSheet && eventPkg == "com.miui.securitycenter") {
            val miuiTrigger = findNodeByPredicate(root) { node ->
                val text = nodeText(node)
                OemProfiles.isMiuiClearDataTrigger(text)
            }
            if (miuiTrigger != null) {
                if (!miuiTrigger.isEnabled) {
                    controller.notifySkipCurrentApp(targetPkg, AppCleanOutcome.SKIPPED_ALREADY_EMPTY)
                    return
                }
                if (clickSafeNode(miuiTrigger)) {
                    controller.markActionPerformed()
                    controller.transitionStage(AppStepStage.AWAITING_MIUI_SHEET)
                    return
                }
            }
        }

        // 3. Look for the "Storage" / "Storage & cache" / "Storage usage" row and open it.
        val storageRow = findStorageEntryNode(root, oemConfig)
        if (storageRow != null) {
            if (clickSafeNode(storageRow)) {
                controller.markActionPerformed()
                controller.transitionStage(AppStepStage.AWAITING_STORAGE_SCREEN)
                return
            }
        }

        // 4. Scroll down gently if App Info page pushed Storage row below the fold.
        if (controller.millisInCurrentStage() > 650L && controller.tryConsumeScrollAttempt(maxAttempts = 3)) {
            performScrollForward(root)
        }
    }

    private fun handleStorageScreen(
        root: AccessibilityNodeInfo,
        targetPkg: String,
        oemConfig: OemProfileConfig,
    ) {
        val clearCacheNode = findSafeClearCacheNode(root, oemConfig)
        if (clearCacheNode != null) {
            clickOrSkipClearCache(clearCacheNode, targetPkg)
            return
        }

        if (controller.millisInCurrentStage() > 750L && controller.tryConsumeScrollAttempt(maxAttempts = 2)) {
            performScrollForward(root)
        }
    }

    private fun handleMiuiSheet(root: AccessibilityNodeInfo, targetPkg: String) {
        val cacheOption = findNodeByPredicate(root) { node ->
            OemProfiles.isSafeClearCacheMenuOption(nodeText(node))
        }
        if (cacheOption != null) {
            if (!cacheOption.isEnabled) {
                controller.notifySkipCurrentApp(targetPkg, AppCleanOutcome.SKIPPED_ALREADY_EMPTY)
                return
            }
            if (clickSafeNode(cacheOption)) {
                controller.markActionPerformed()
                controller.transitionStage(AppStepStage.AWAITING_MIUI_CONFIRM)
            }
        }
    }

    private fun handleMiuiConfirm(root: AccessibilityNodeInfo, targetPkg: String) {
        val allText = collectWindowText(root)
        if (!OemProfiles.isSafeCacheConfirmDialogText(allText)) {
            return
        }

        val byId = root.findAccessibilityNodeInfosByViewId("android:id/button1").firstOrNull()
        val confirmButton = if (byId != null && byId.isEnabled && !OemProfiles.isDangerousLabel(nodeText(byId))) {
            byId
        } else {
            findNodeByPredicate(root) { node ->
                node.isEnabled && OemProfiles.isPositiveConfirmLabel(nodeText(node))
            }
        }

        if (confirmButton != null && clickSafeNode(confirmButton)) {
            controller.markActionPerformed()
            controller.notifyClearCacheClicked(targetPkg)
        }
    }

    private fun handleVerifyCleared(
        root: AccessibilityNodeInfo,
        targetPkg: String,
        oemConfig: OemProfileConfig,
    ) {
        val clearCacheNode = findSafeClearCacheNode(root, oemConfig)
        if (clearCacheNode != null && !clearCacheNode.isEnabled) {
            controller.notifyClearCacheClicked(targetPkg)
        }
    }

    private fun clickOrSkipClearCache(node: AccessibilityNodeInfo, targetPkg: String) {
        if (!node.isEnabled) {
            controller.notifySkipCurrentApp(targetPkg, AppCleanOutcome.SKIPPED_ALREADY_EMPTY)
            return
        }
        // Double-check safety immediately before clicking.
        val label = nodeText(node)
        if (OemProfiles.isDangerousLabel(label)) {
            controller.notifySkipCurrentApp(targetPkg, AppCleanOutcome.SKIPPED_TIMEOUT)
            return
        }
        if (clickSafeNode(node)) {
            controller.markActionPerformed()
            controller.notifyClearCacheClicked(targetPkg)
        }
    }

    private fun findSafeClearCacheNode(
        root: AccessibilityNodeInfo,
        oemConfig: OemProfileConfig,
    ): AccessibilityNodeInfo? {
        // Prefer explicit Clear Cache view IDs first, still verifying the label isn't dangerous.
        for (viewId in oemConfig.clearCacheViewIds) {
            val matches = root.findAccessibilityNodeInfosByViewId(viewId).orEmpty()
            for (node in matches) {
                val label = nodeText(node)
                val isSafeById = OemProfiles.isExplicitClearCacheViewId(viewId) && !OemProfiles.isDangerousLabel(label)
                val isSafeByLabel = OemProfiles.isSafeClearCacheLabel(label)
                if (isSafeById || isSafeByLabel) {
                    return node
                }
            }
        }

        // Fall back to exact normalized text matching against safe localized Clear Cache labels.
        return findNodeByPredicate(root) { node ->
            OemProfiles.isSafeClearCacheLabel(nodeText(node)) ||
                OemProfiles.isSafeClearCacheLabel(node.contentDescription?.toString())
        }
    }

    private fun findStorageEntryNode(
        root: AccessibilityNodeInfo,
        oemConfig: OemProfileConfig,
    ): AccessibilityNodeInfo? {
        val preferred = oemConfig.storageEntryLabels
        for (label in preferred) {
            val match = findNodeByPredicate(root) { node ->
                val text = OemProfiles.normalize(nodeText(node))
                text == label && !OemProfiles.isDangerousLabel(text)
            }
            if (match != null) return match
        }
        return findNodeByPredicate(root) { node ->
            OemProfiles.isStorageEntryLabel(nodeText(node))
        }
    }

    private fun clickSafeNode(node: AccessibilityNodeInfo): Boolean {
        if (node.isClickable && node.isEnabled) {
            return node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        }
        var current = node.parent
        var hops = 0
        while (current != null && hops < 3) {
            // Never walk up to a container that holds multiple dangerous actions (e.g. Clear storage + Clear cache row).
            if (containsMultipleActionChildren(current)) return false
            if (current.isClickable && current.isEnabled) {
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            current = current.parent
            hops++
        }
        return false
    }

    private fun containsMultipleActionChildren(container: AccessibilityNodeInfo): Boolean {
        var clickableButtons = 0
        for (i in 0 until container.childCount) {
            val child = container.getChild(i) ?: continue
            val text = nodeText(child)
            if (OemProfiles.isDangerousLabel(text)) return true
            if (child.isClickable && child.className?.toString()?.contains("Button", ignoreCase = true) == true) {
                clickableButtons++
                if (clickableButtons >= 2) return true
            }
        }
        return false
    }

    private fun performScrollForward(root: AccessibilityNodeInfo) {
        val scrollable = findNodeByPredicate(root) { node ->
            node.isScrollable &&
                (node.className?.toString()?.contains("RecyclerView") == true ||
                    node.className?.toString()?.contains("ListView") == true ||
                    node.className?.toString()?.contains("ScrollView") == true)
        } ?: findNodeByPredicate(root) { it.isScrollable }

        scrollable?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
    }

    private fun findNodeByPredicate(
        root: AccessibilityNodeInfo,
        maxNodes: Int = 280,
        predicate: (AccessibilityNodeInfo) -> Boolean,
    ): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.addLast(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < maxNodes) {
            val current = queue.removeFirst()
            visited++
            if (predicate(current)) return current
            for (i in 0 until current.childCount) {
                val child = current.getChild(i) ?: continue
                queue.addLast(child)
            }
        }
        return null
    }

    private fun collectWindowText(root: AccessibilityNodeInfo, maxNodes: Int = 120): String {
        val builder = StringBuilder()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.addLast(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < maxNodes) {
            val current = queue.removeFirst()
            visited++
            val t = nodeText(current)
            if (t.isNotBlank()) {
                builder.append(t).append(' ')
            }
            for (i in 0 until current.childCount) {
                val child = current.getChild(i) ?: continue
                queue.addLast(child)
            }
        }
        return builder.toString()
    }

    private fun nodeText(node: AccessibilityNodeInfo?): String =
        node?.text?.toString()?.trim().orEmpty()
}
