package com.cachesweep.cleaner.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cachesweep.cleaner.model.AppCacheInfo
import com.cachesweep.cleaner.ui.MainUiState
import com.cachesweep.cleaner.ui.components.AppCacheRow
import com.cachesweep.cleaner.ui.components.SetupChecklistCard
import com.cachesweep.cleaner.ui.components.StorageGauge
import com.cachesweep.cleaner.util.FormatUtils

@Composable
fun DashboardScreen(
    state: MainUiState,
    onCleanAll: () -> Unit,
    onRescan: () -> Unit,
    onViewAllApps: () -> Unit,
    onCleanSingleApp: (AppCacheInfo) -> Unit,
    onOpenAppDetails: (String) -> Unit,
    onGrantUsageAccess: () -> Unit,
    onShizukuAction: () -> Unit,
    onEnableAccessibility: () -> Unit,
    onOpenRestrictedGuide: () -> Unit,
    loadIcon: (String) -> android.graphics.drawable.Drawable?,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "CacheSweep",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (state.willUseShizukuForCleanAll && state.permissions.isShizukuReady) {
                                Icons.Rounded.Bolt
                            } else {
                                Icons.Rounded.Shield
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = when {
                                state.willUseShizukuForCleanAll && state.permissions.isShizukuReady ->
                                    "Instant 1-tap · Shizuku active (silent)"
                                state.permissions.isReadyForOneTapClean ->
                                    "Auto-Clean ready · ${state.effectiveOem.displayName}"
                                else ->
                                    "Setup needed for 1-tap clean"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = onRescan,
                    enabled = !state.isScanning && !state.session.isActive,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Scan again",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Hero gauge + single-click Clean All button
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    StorageGauge(
                        cleanableBytes = state.totalCleanableBytes,
                        totalStorageBytes = state.storage.totalBytes,
                        appCount = state.cleanableTargets.size,
                        isScanning = state.isScanning,
                        needsUsageAccess = !state.permissions.hasUsageAccess,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    val ctaEnabled = !state.isScanning && !state.session.isActive
                    val useShizukuReady = state.willUseShizukuForCleanAll && state.permissions.isShizukuReady
                    val needsShizukuSetup = state.preferences.cleanEngineMode == com.cachesweep.cleaner.model.CleanEngineMode.SHIZUKU_ONLY &&
                        !state.permissions.isShizukuReady
                    val ctaLabel = when {
                        useShizukuReady && state.permissions.hasUsageAccess && state.totalRawCacheBytes > 0L ->
                            "Clean All Instantly (${FormatUtils.formatBytes(state.totalRawCacheBytes)})"
                        useShizukuReady ->
                            "Clean All Cache Instantly"
                        needsShizukuSetup ->
                            "Set Up Shizuku Mode"
                        !state.permissions.hasUsageAccess -> "Grant Usage Access"
                        !state.permissions.hasAccessibilityEnabled -> "Setup 1-Tap Clean"
                        state.cleanableTargets.isEmpty() -> "Cache is Clean"
                        else -> "Clean All Cache (${FormatUtils.formatBytes(state.totalCleanableBytes)})"
                    }

                    Button(
                        onClick = if (!useShizukuReady && state.cleanableTargets.isEmpty() && state.permissions.isReadyForOneTapClean) {
                            onRescan
                        } else {
                            onCleanAll
                        },
                        enabled = ctaEnabled,
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                    ) {
                        Icon(
                            imageVector = if (useShizukuReady) Icons.Rounded.Bolt else Icons.Rounded.CleaningServices,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = ctaLabel,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (useShizukuReady) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Silent single-click trim via Shizuku · Trims all apps (no Settings flashing)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (state.preferences.minCacheThresholdBytes > 0L && state.permissions.hasUsageAccess) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Skipping apps below ${FormatUtils.formatBytes(state.preferences.minCacheThresholdBytes)} · ${state.preferences.whitelistedPackages.size} excluded",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Setup / Shizuku upgrade checklist
        if (!state.permissions.isReadyForOneTapClean || !state.permissions.isShizukuReady) {
            item {
                SetupChecklistCard(
                    permissions = state.permissions,
                    onGrantUsageAccess = onGrantUsageAccess,
                    onShizukuAction = onShizukuAction,
                    onEnableAccessibility = onEnableAccessibility,
                    onOpenRestrictedGuide = onOpenRestrictedGuide,
                )
            }
        }

        // Summary metrics strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricTile(
                    label = "Device Free",
                    value = FormatUtils.formatBytes(state.storage.freeBytes),
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "All-time Freed",
                    value = FormatUtils.formatBytes(state.preferences.totalFreedAllTimeBytes),
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "Last Cleaned",
                    value = if (state.preferences.lastCleanedAtMillis > 0L) {
                        DateUtils.getRelativeTimeSpanString(
                            state.preferences.lastCleanedAtMillis,
                            System.currentTimeMillis(),
                            DateUtils.MINUTE_IN_MILLIS,
                        ).toString()
                    } else {
                        "Never"
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Storage bar card
        if (state.storage.totalBytes > 0L) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Internal storage",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "${FormatUtils.formatBytes(state.storage.usedBytes)} / ${FormatUtils.formatBytes(state.storage.totalBytes)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { state.storage.usedFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )
                    }
                }
            }
        }

        // Top cache apps preview
        if (state.topCacheApps.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Largest caches",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    TextButton(onClick = onViewAllApps) {
                        Text("View all")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            items(state.topCacheApps, key = { it.packageName }) { app ->
                AppCacheRow(
                    app = app,
                    isWhitelisted = false,
                    loadIcon = loadIcon,
                    onCleanSingle = { onCleanSingleApp(app) },
                    onRowClick = { onOpenAppDetails(app.packageName) },
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
