package ge.veloair.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    val scoreVal = alert.score
    val accent = when {
        scoreVal != null && scoreVal >= 65 -> Color(0xFF10B981)
        scoreVal != null && scoreVal >= 45 -> Color(0xFFD97706)
        scoreVal != null && scoreVal >= 25 -> Color(0xFFEA580C)
        scoreVal != null -> Color(0xFFDC2626)
        alert.severity == AlertSeverity.CRITICAL -> Color(0xFFDC2626)
        alert.severity == AlertSeverity.WARNING -> Color(0xFFD97706)
        else -> VeloColors.AccentTeal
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
            if (scoreVal != null) {
                Text(text = alert.emoji, fontSize = 30.sp)
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent
                )
            }
        },
        title = {
            Text(
                text = alert.titleKa,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (scoreVal != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = accent.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accent
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "$scoreVal",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    val prev = alert.prevScore
                                    Text(
                                        text = if (prev != null && prev > 0 && prev != scoreVal) "$prev→$scoreVal" else "/100",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                            Text(
                                text = alert.adviceKa,
                                style = MaterialTheme.typography.bodySmall,
                                color = VeloColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = alert.messageKa,
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloColors.TextSecondary
                    )
                } else {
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
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = Color.White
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
