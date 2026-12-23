package com.cachesweep.cleaner.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.cachesweep.cleaner.model.PermissionStatus
import com.cachesweep.cleaner.model.ShizukuStatus

@Composable
fun SetupChecklistCard(
    permissions: PermissionStatus,
    onGrantUsageAccess: () -> Unit,
    onShizukuAction: () -> Unit,
    onEnableAccessibility: () -> Unit,
    onOpenRestrictedGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (permissions.isReadyForOneTapClean && permissions.isShizukuReady) return

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (permissions.isReadyForOneTapClean) {
                    "Upgrade to true instant 1-tap"
                } else {
                    "One-time setup"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val shizukuActionLabel = when (permissions.shizukuStatus) {
                        ShizukuStatus.NOT_INSTALLED -> "Get"
                        ShizukuStatus.STOPPED -> "Start"
                        ShizukuStatus.NEEDS_PERMISSION -> "Allow"
                        ShizukuStatus.READY -> "Ready"
                    }
                    SetupStepRow(
                        icon = Icons.Rounded.Bolt,
                        title = "Instant Mode: Shizuku (Recommended)",
                        subtitle = "Clears ALL caches silently in 1–3s · No Restricted Settings or flashing screens",
                        isGranted = permissions.isShizukuReady,
                        actionLabel = shizukuActionLabel,
                        onAction = onShizukuAction,
                    )
                }
            }

            if (!permissions.hasUsageAccess) {
                SetupStepRow(
                    icon = Icons.Rounded.Storage,
                    title = "Usage Access",
                    subtitle = "Reads exact per-app cache sizes",
                    isGranted = permissions.hasUsageAccess,
                    actionLabel = "Grant",
                    onAction = onGrantUsageAccess,
                )
            }

            if (!permissions.isShizukuReady && !permissions.hasAccessibilityEnabled) {
                SetupStepRow(
                    icon = Icons.Rounded.AccessibilityNew,
                    title = "Fallback: Accessibility Auto-Clean",
                    subtitle = "Taps Clear cache one app at a time (no Shizuku needed)",
                    isGranted = permissions.hasAccessibilityEnabled,
                    actionLabel = "Enable",
                    onAction = onEnableAccessibility,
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
                    Text(
                        text = "Accessibility greyed out? Allow restricted settings",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupStepRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isGranted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (isGranted) Icons.Rounded.CheckCircle else icon,
            contentDescription = null,
            tint = if (isGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (isGranted) "Enabled" else subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (isGranted) {
            OutlinedButton(
                onClick = onAction,
                enabled = false,
                modifier = Modifier.height(36.dp),
            ) {
                Text("Done")
            }
        } else {
            Button(
                onClick = onAction,
                modifier = Modifier.height(36.dp),
            ) {
                Text(actionLabel)
            }
        }
    }
}
