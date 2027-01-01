package ge.veloair.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import ge.veloair.app.BuildConfig
import ge.veloair.app.ui.UpdateUiState
import ge.veloair.app.ui.theme.VeloColors

@Composable
fun UpdateAvailableDialog(
    updateState: UpdateUiState,
    onDismiss: () -> Unit,
    onUpdateClick: () -> Unit
) {
    val release = updateState.availableRelease ?: return
    if (!updateState.showDialog) return

    val sizeMb = if (release.apkSizeBytes > 0) {
        String.format("%.1f მბ", release.apkSizeBytes / (1024.0 * 1024.0))
    } else {
        ""
    }

    AlertDialog(
        onDismissRequest = { if (!updateState.isDownloading) onDismiss() },
        containerColor = VeloColors.Surface,
        titleContentColor = VeloColors.TextPrimary,
        textContentColor = VeloColors.TextSecondary,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = VeloColors.AccentTeal
            )
        },
        title = {
            Text(
                text = "გამოვიდა ახალი ვერსია v${release.versionName}!",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "თქვენი ვერსია: v${BuildConfig.VERSION_NAME} → ახალი: v${release.versionName}" +
                        if (sizeMb.isNotBlank()) " ($sizeMb)" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = VeloColors.AccentTeal
                )
                if (release.publishedAtKa.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "გამოშვების დრო: ${release.publishedAtKa} (თბილისი)",
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloColors.TextMuted
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = release.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = VeloColors.TextPrimary
                )

                if (updateState.isDownloading) {
                    Spacer(modifier = Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { updateState.downloadProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = VeloColors.AccentTeal
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "იტვირთება ახალი APK: ${(updateState.downloadProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloColors.AccentTeal
                    )
                } else if (!updateState.statusMessageKa.isNullOrBlank() && updateState.needsInstallPermissionHint) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = updateState.statusMessageKa,
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloColors.AccentTeal
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdateClick,
                enabled = !updateState.isDownloading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VeloColors.AccentTeal,
                    contentColor = VeloColors.Background
                )
            ) {
                Text(
                    text = when {
                        updateState.isDownloading -> "იტვირთება..."
                        updateState.downloadedApk != null -> "ინსტალაცია"
                        else -> "განახლება"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            if (!updateState.isDownloading) {
                TextButton(onClick = onDismiss) {
                    Text("მოგვიანებით", color = VeloColors.TextSecondary)
                }
            }
        }
    )
}
