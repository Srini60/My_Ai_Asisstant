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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.cachesweep.cleaner.model.PermissionStatus

@Composable
fun SetupChecklistCard(
    permissions: PermissionStatus,
    onGrantUsageAccess: () -> Unit,
    onEnableAccessibility: () -> Unit,
    onOpenRestrictedGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (permissions.isReadyForOneTapClean) return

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
                text = "One-time setup",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Modern Android requires these two permissions so CacheSweep can read real cache sizes and tap \"Clear cache\" for you.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SetupStepRow(
                icon = Icons.Rounded.Storage,
                title = "1. Usage Access",
                subtitle = "Reads exact per-app cache sizes",
                isGranted = permissions.hasUsageAccess,
                actionLabel = "Grant",
                onAction = onGrantUsageAccess,
            )

            SetupStepRow(
                icon = Icons.Rounded.AccessibilityNew,
                title = "2. Auto-Clean Service",
                subtitle = "Taps only \"Clear cache\" automatically",
                isGranted = permissions.hasAccessibilityEnabled,
                actionLabel = "Enable",
                onAction = onEnableAccessibility,
            )

            if (!permissions.hasAccessibilityEnabled) {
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
                        text = "Button greyed out? Allow restricted settings",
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
