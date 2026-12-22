package com.metrolist.music.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.metrolist.music.utils.UpdateInstallState
import com.metrolist.music.utils.userMessage
import java.util.Locale

@Composable
fun UpdateInstallDialog(
    state: UpdateInstallState,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onInstall: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    when (state) {
        UpdateInstallState.Idle -> Unit
        is UpdateInstallState.Downloading -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Downloading Huni ${state.release.versionName}") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val progress = state.progress
                    if (progress != null) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(12.dp))
                    if (progress != null) {
                        Text(
                            "${(progress * 100).toInt()}% · ${formatBytes(state.downloaded)} of ${formatBytes(state.total)}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        Text(
                            "${formatBytes(state.downloaded)} downloaded",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Keep Huni open until the download finishes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = { TextButton(onClick = onCancel) { Text("Cancel") } },
            dismissButton = {},
        )

        is UpdateInstallState.Verifying -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Checking the update") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    Text("Checking the package name, signing key and version code.")
                }
            },
            confirmButton = {},
            dismissButton = {},
        )

        is UpdateInstallState.NeedsPermission -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Allow app installs") },
            text = {
                Text("Android needs your permission before Huni can install the update. Open the settings screen, allow installs for Huni, then come back.")
            },
            confirmButton = { TextButton(onClick = onOpenSettings) { Text("Open settings") } },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Later") } },
        )

        is UpdateInstallState.Installing -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Installing Huni ${state.release.versionName}") },
            text = {
                Text("Confirm the update on the Android screen. Do not close Huni while the install runs.")
            },
            confirmButton = {},
            dismissButton = {},
        )

        is UpdateInstallState.Installed -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Update installed") },
            text = { Text("Huni ${state.release.versionName} is installed. Open Huni again to use the new version.") },
            confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
            dismissButton = {},
        )

        is UpdateInstallState.Cancelled -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Update cancelled") },
            text = { Text("Huni ${state.release.versionName} was not downloaded. You can start the download again.") },
            confirmButton = { TextButton(onClick = onRetry) { Text("Retry") } },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        )

        is UpdateInstallState.Failed -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Update failed") },
            text = {
                Column {
                    Text(state.kind.userMessage())
                    if (state.detail.isNotBlank() && state.detail != state.kind.userMessage()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            state.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.kind == com.metrolist.music.utils.UpdateErrorKind.PERMISSION) {
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = onOpenSettings) { Text("Open settings") }
                    }
                }
            },
            confirmButton = {
                if (state.release != null && state.kind != com.metrolist.music.utils.UpdateErrorKind.DISABLED) {
                    TextButton(onClick = onRetry) { Text("Retry") }
                }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        )
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}
