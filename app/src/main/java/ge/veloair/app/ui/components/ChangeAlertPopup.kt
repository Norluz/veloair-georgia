package ge.veloair.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ge.veloair.app.data.AlertSeverity
import ge.veloair.app.data.ChangeAlert
import ge.veloair.app.ui.theme.VeloColors

@Composable
fun ChangeAlertPopup(
    alert: ChangeAlert?,
    onDismiss: () -> Unit,
    onDisablePopups: () -> Unit
) {
    if (alert == null) return

    val accent = when (alert.severity) {
        AlertSeverity.CRITICAL -> Color(0xFFFA504F)
        AlertSeverity.WARNING -> Color(0xFFF0E641)
        AlertSeverity.INFO -> VeloColors.AccentTeal
    }

    val icon = when {
        alert.id.startsWith("temp") -> Icons.Rounded.Thermostat
        alert.severity == AlertSeverity.CRITICAL -> Icons.Rounded.Warning
        else -> Icons.Rounded.NotificationsActive
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VeloColors.Surface,
        titleContentColor = VeloColors.TextPrimary,
        textContentColor = VeloColors.TextSecondary,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent
            )
        },
        title = {
            Text(
                text = alert.titleKa,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = alert.messageKa,
                    style = MaterialTheme.typography.bodyMedium,
                    color = VeloColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "რეკომენდაცია: ${alert.adviceKa}",
                    style = MaterialTheme.typography.bodySmall,
                    color = accent
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = if (alert.severity == AlertSeverity.CRITICAL) Color.White else VeloColors.Background
                )
            ) {
                Text("გასაგებია", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDisablePopups) {
                Text("გამორთვა", color = VeloColors.TextMuted)
            }
        }
    )
}
