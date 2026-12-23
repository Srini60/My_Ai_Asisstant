package com.cachesweep.cleaner.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cachesweep.cleaner.model.CleanEngineMode
import com.cachesweep.cleaner.model.CleaningSpeed
import com.cachesweep.cleaner.model.OemType
import com.cachesweep.cleaner.model.ShizukuStatus
import com.cachesweep.cleaner.ui.MainUiState

private val THRESHOLD_OPTIONS: List<Pair<String, Long>> = listOf(
    "All (>0)" to 0L,
    "1 MB" to 1024L * 1024L,
    "5 MB" to 5L * 1024L * 1024L,
    "10 MB" to 10L * 1024L * 1024L,
    "50 MB" to 50L * 1024L * 1024L,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: MainUiState,
    onEngineModeChange: (CleanEngineMode) -> Unit,
    onShizukuAction: () -> Unit,
    onOemOverrideChange: (OemType) -> Unit,
    onIncludeSystemAppsChange: (Boolean) -> Unit,
    onThresholdChange: (Long) -> Unit,
    onSpeedChange: (CleaningSpeed) -> Unit,
    onGrantUsageAccess: () -> Unit,
    onEnableAccessibility: () -> Unit,
    onOpenRestrictedGuide: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var oemMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Cleaning engine, OEM compatibility, thresholds, and privacy.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Cleaning Engine & Shizuku Instant Mode card
        item {
            SettingsCard(title = "Cleaning engine (Instant vs Auto)") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    CleanEngineMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.preferences.cleanEngineMode == mode,
                            onClick = { onEngineModeChange(mode) },
                            label = { Text(mode.displayName) },
                        )
                    }
                }
                Text(
                    text = state.preferences.cleanEngineMode.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                HorizontalDivider()

                val shizukuActionLabel = when (state.permissions.shizukuStatus) {
                    ShizukuStatus.NOT_INSTALLED -> "Get"
                    ShizukuStatus.STOPPED -> "Open"
                    ShizukuStatus.NEEDS_PERMISSION -> "Allow"
                    ShizukuStatus.READY -> "Ready"
                }
                PermissionRow(
                    icon = Icons.Rounded.Bolt,
                    title = "Shizuku Instant Mode",
                    status = state.permissions.shizukuStatus.label,
                    isGood = state.permissions.isShizukuReady,
                    actionLabel = shizukuActionLabel,
                    onAction = onShizukuAction,
                )

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "How to enable Shizuku (Android 11+, no PC or root):",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "1. Install Shizuku from Play Store or shizuku.rikka.app.\n2. Open Shizuku → Start via Wireless debugging (one-time pairing).\n3. Come back here and tap Allow — CacheSweep now trims ALL caches silently in one tap.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                        )
                    }
                }
            }
        }

        // OEM Profile card
        item {
            SettingsCard(title = "Device & OEM profile") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Smartphone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Detected: ${state.detectedOem.displayName} (Android ${Build.VERSION.RELEASE})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Box {
                    OutlinedButton(
                        onClick = { oemMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = "Automation profile: ${state.preferences.oemOverride.displayName}",
                            modifier = Modifier.weight(1f),
                        )
                        Icon(Icons.Rounded.ExpandMore, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = oemMenuExpanded,
                        onDismissRequest = { oemMenuExpanded = false },
                    ) {
                        OemType.entries.forEach { oem ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(oem.displayName, fontWeight = FontWeight.Medium)
                                        Text(
                                            oem.navigationHint,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                                onClick = {
                                    onOemOverrideChange(oem)
                                    oemMenuExpanded = false
                                },
                            )
                        }
                    }
                }

                Text(
                    text = "Active path: ${state.effectiveOem.navigationHint}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (state.effectiveOem == OemType.XIAOMI_MIUI) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = "MIUI / HyperOS tip: If \"Clear data\" appears greyed out in App Info, grant Usage Access to the built-in Security app in System Settings → Special permissions.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }

        // Cleaning Rules card
        item {
            SettingsCard(title = "Cleaning rules") {
                Text(
                    text = "Minimum cache size to include",
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    THRESHOLD_OPTIONS.forEach { (label, bytes) ->
                        FilterChip(
                            selected = state.preferences.minCacheThresholdBytes == bytes,
                            onClick = { onThresholdChange(bytes) },
                            label = { Text(label) },
                        )
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Include system apps",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text = "Off by default. Some system apps have no Clear cache button.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.preferences.includeSystemApps,
                        onCheckedChange = onIncludeSystemAppsChange,
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Automation speed",
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CleaningSpeed.entries.forEach { speed ->
                        FilterChip(
                            selected = state.preferences.cleaningSpeed == speed,
                            onClick = { onSpeedChange(speed) },
                            label = { Text(speed.displayName) },
                        )
                    }
                }
                Text(
                    text = state.preferences.cleaningSpeed.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Permissions & Reliability card
        item {
            SettingsCard(title = "Permissions & reliability") {
                PermissionRow(
                    icon = Icons.Rounded.Storage,
                    title = "Usage Access",
                    status = if (state.permissions.hasUsageAccess) "Granted" else "Required",
                    isGood = state.permissions.hasUsageAccess,
                    actionLabel = if (state.permissions.hasUsageAccess) "Open" else "Grant",
                    onAction = onGrantUsageAccess,
                )
                HorizontalDivider()
                PermissionRow(
                    icon = Icons.Rounded.AccessibilityNew,
                    title = "Auto-Clean Accessibility",
                    status = if (state.permissions.hasAccessibilityEnabled) "Active" else "Required for 1-tap",
                    isGood = state.permissions.hasAccessibilityEnabled,
                    actionLabel = if (state.permissions.hasAccessibilityEnabled) "Manage" else "Enable",
                    onAction = onEnableAccessibility,
                )
                HorizontalDivider()
                PermissionRow(
                    icon = Icons.Rounded.BatterySaver,
                    title = "Battery Optimization",
                    status = if (state.permissions.isIgnoringBatteryOptimizations) "Unrestricted" else "Recommended for long cleans",
                    isGood = state.permissions.isIgnoringBatteryOptimizations,
                    actionLabel = if (state.permissions.isIgnoringBatteryOptimizations) "Done" else "Allow",
                    onAction = onRequestBatteryExemption,
                )

                TextButton(
                    onClick = onOpenRestrictedGuide,
                    modifier = Modifier.align(Alignment.Start),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sideloaded APK? Restricted Settings guide")
                }
            }
        }

        // Privacy & Offline Guarantee
        item {
            SettingsCard(title = "Privacy & safety") {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "100% offline · No internet permission",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text = "CacheSweep never requests INTERNET access, contains zero ads or analytics, and never leaves your phone. Your logins, photos, chats, and app data are strictly protected — only System \"Clear cache\" buttons are ever pressed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    status: String,
    isGood: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (isGood) Icons.Rounded.CheckCircle else icon,
            contentDescription = null,
            tint = if (isGood) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.labelLarge)
            Text(
                text = status,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onAction) {
            Text(actionLabel)
        }
    }
}
