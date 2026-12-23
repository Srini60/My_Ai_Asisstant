package com.cachesweep.cleaner.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cachesweep.cleaner.model.AppCleanOutcome
import com.cachesweep.cleaner.model.CleaningSessionState
import com.cachesweep.cleaner.model.SessionPhase
import com.cachesweep.cleaner.util.FormatUtils

@Composable
fun AccessibilityDisclosureDialog(
    onAccept: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.AccessibilityNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
            )
        },
        title = { Text("Enable Auto-Clean Service") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Because Android restricts apps from silently deleting other apps' caches, CacheSweep uses Android's Accessibility API to automate the system \"Clear cache\" button for you.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SafetyBullet("Runs ONLY while an active cleaning session you started is in progress")
                        SafetyBullet("Scoped strictly to System Settings screens — never reads chats, banking apps, or passwords")
                        SafetyBullet("Blocks \"Clear storage\", \"Clear data\", \"Uninstall\", and \"Force stop\" actions")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onAccept) {
                Text("Open Accessibility Settings")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not now")
            }
        },
    )
}

@Composable
private fun SafetyBullet(text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Security,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun RestrictedSettingsGuideDialog(
    onOpenAppInfo: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
            )
        },
        title = { Text("Android 13+ Restricted Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "If you installed CacheSweep as a direct APK (outside Google Play), Android disables the Accessibility switch by default. Unlock it in 3 quick steps:",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text("1. Tap \"Open App Info\" below.", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text("2. Tap the ⋮ menu in the top-right corner and choose \"Allow restricted settings\".", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text("3. Return to Accessibility Settings and enable \"CacheSweep Auto-Cleaner\".", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            }
        },
        confirmButton = {
            Button(onClick = onOpenAppInfo) {
                Text("Open App Info")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onOpenAccessibility) {
                Text("Accessibility")
            }
        },
    )
}

@Composable
fun SessionStatusDialog(
    session: CleaningSessionState,
    onStop: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (session.phase == SessionPhase.IDLE) return

    if (session.isActive) {
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text(
                    when {
                        session.isSilentShizukuRun -> "Trimming all caches…"
                        session.phase == SessionPhase.PREPARING -> "Preparing queue…"
                        else -> "Cleaning caches…"
                    },
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (session.isSilentShizukuRun) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = "Running Android's built-in pm trim-caches silently via Shizuku. No Settings screens will open.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        LinearProgressIndicator(
                            progress = { session.progressFraction },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = if (session.currentAppName.isNotBlank()) {
                                "App ${(session.currentIndex + 1).coerceAtMost(session.totalCount)} of ${session.totalCount}: ${session.currentAppName}"
                            } else {
                                "Clearing app cache safely…"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "Freed so far: ${FormatUtils.formatBytes(session.reclaimedBytes)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "You can tap Stop here or in the notification bar anytime.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            confirmButton = {
                if (!session.isSilentShizukuRun) {
                    OutlinedButton(onClick = onStop) {
                        Text("Stop Cleaning")
                    }
                }
            },
        )
        return
    }

    val wasCancelled = session.phase == SessionPhase.CANCELLED
    val hasError = !session.errorMessage.isNullOrBlank()
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (wasCancelled || hasError) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (wasCancelled || hasError) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
        },
        title = {
            Text(
                when {
                    hasError -> "Could not trim caches"
                    wasCancelled -> "Cleaning stopped"
                    else -> "All done!"
                },
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hasError) {
                    Text(
                        text = session.errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = FormatUtils.formatBytes(session.reclaimedBytes),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "reclaimed in ${FormatUtils.formatDuration(session.elapsedMillis)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    SummaryStat("Cleared", session.cleanedCount.toString())
                    SummaryStat("Skipped", session.skippedCount.toString())
                    SummaryStat("Failed", session.failedCount.toString())
                }

                if (session.results.isNotEmpty()) {
                    HorizontalDivider()
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(session.results, key = { it.packageName }) { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = entry.appName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when (entry.outcome) {
                                        AppCleanOutcome.CLEANED -> {
                                            if (entry.reclaimedBytes > 0L) "-${FormatUtils.formatBytes(entry.reclaimedBytes)}"
                                            else "Cleared"
                                        }
                                        else -> entry.outcome.label
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (entry.outcome == AppCleanOutcome.CLEANED) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}

@Composable
private fun SummaryStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
