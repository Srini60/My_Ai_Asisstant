package com.cachesweep.cleaner.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cachesweep.cleaner.model.AppNavTab
import com.cachesweep.cleaner.ui.components.AccessibilityDisclosureDialog
import com.cachesweep.cleaner.ui.components.RestrictedSettingsGuideDialog
import com.cachesweep.cleaner.ui.components.SessionStatusDialog
import com.cachesweep.cleaner.ui.screens.AppsScreen
import com.cachesweep.cleaner.ui.screens.DashboardScreen
import com.cachesweep.cleaner.ui.screens.SettingsScreen

@Composable
fun CacheSweepRoot(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var askedNotificationOnce by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        askedNotificationOnce = true
        viewModel.refreshPermissionsAndMaybeScan()
        viewModel.onCleanAllClicked()
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val handleCleanAll = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !askedNotificationOnce &&
            !state.permissions.hasNotificationPermission &&
            state.permissions.isReadyForOneTapClean
        ) {
            askedNotificationOnce = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.onCleanAllClicked()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                AppNavTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        AppNavTab.DASHBOARD -> Icons.Rounded.CleaningServices
                        AppNavTab.APPS -> Icons.Rounded.Apps
                        AppNavTab.SETTINGS -> Icons.Rounded.Settings
                    }
                    NavigationBarItem(
                        selected = state.selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        Crossfade(
            targetState = state.selectedTab,
            modifier = Modifier.padding(innerPadding),
            label = "main_tab_crossfade",
        ) { tab ->
            when (tab) {
                AppNavTab.DASHBOARD -> DashboardScreen(
                    state = state,
                    onCleanAll = handleCleanAll,
                    onRescan = viewModel::scanCaches,
                    onViewAllApps = { viewModel.selectTab(AppNavTab.APPS) },
                    onCleanSingleApp = viewModel::onCleanSingleApp,
                    onOpenAppDetails = viewModel::openAppDetails,
                    onGrantUsageAccess = viewModel::openUsageAccessSettings,
                    onShizukuAction = viewModel::onShizukuActionClicked,
                    onEnableAccessibility = viewModel::showAccessibilityDisclosure,
                    onOpenRestrictedGuide = viewModel::showRestrictedSettingsGuide,
                    loadIcon = viewModel::loadAppIcon,
                )

                AppNavTab.APPS -> AppsScreen(
                    state = state,
                    onSearchChange = viewModel::updateSearchQuery,
                    onFilterChange = viewModel::setFilterMode,
                    onSortChange = viewModel::setSortMode,
                    onToggleWhitelist = viewModel::toggleWhitelist,
                    onCleanSingleApp = viewModel::onCleanSingleApp,
                    onOpenAppDetails = viewModel::openAppDetails,
                    onGrantUsageAccess = viewModel::openUsageAccessSettings,
                    loadIcon = viewModel::loadAppIcon,
                )

                AppNavTab.SETTINGS -> SettingsScreen(
                    state = state,
                    onEngineModeChange = viewModel::setCleanEngineMode,
                    onShizukuAction = viewModel::onShizukuActionClicked,
                    onOemOverrideChange = viewModel::setOemOverride,
                    onIncludeSystemAppsChange = viewModel::setIncludeSystemApps,
                    onThresholdChange = viewModel::setMinCacheThreshold,
                    onSpeedChange = viewModel::setCleaningSpeed,
                    onGrantUsageAccess = viewModel::openUsageAccessSettings,
                    onEnableAccessibility = viewModel::showAccessibilityDisclosure,
                    onOpenRestrictedGuide = viewModel::showRestrictedSettingsGuide,
                    onRequestBatteryExemption = viewModel::requestBatteryExemption,
                )
            }
        }
    }

    if (state.showAccessibilityDisclosure) {
        AccessibilityDisclosureDialog(
            onAccept = viewModel::acceptAccessibilityDisclosure,
            onDismiss = viewModel::dismissAccessibilityDisclosure,
        )
    }

    if (state.showRestrictedSettingsGuide) {
        RestrictedSettingsGuideDialog(
            onOpenAppInfo = viewModel::openOwnAppInfo,
            onOpenAccessibility = viewModel::openAccessibilitySettingsFromGuide,
            onDismiss = viewModel::dismissRestrictedSettingsGuide,
        )
    }

    SessionStatusDialog(
        session = state.session,
        onStop = viewModel::stopCleaning,
        onDismiss = viewModel::dismissSessionSummary,
    )
}
