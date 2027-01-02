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
import ge.veloair.app.data.UsAqiCalculator
import ge.veloair.app.ui.theme.VeloColors

@Composable
fun ChangeAlertPopup(
    alert: ChangeAlert?,
    onDismiss: () -> Unit,
    onDisablePopups: () -> Unit
) {
    if (alert == null) return

    val aqiVal = alert.score
    val cat = aqiVal?.let { UsAqiCalculator.categoryForAqi(it) }
    val bannerColor = cat?.let { Color(it.bannerBgHex) } ?: when (alert.severity) {
        AlertSeverity.CRITICAL -> Color(0xFFDC2626)
        AlertSeverity.WARNING -> Color(0xFFD97706)
        else -> VeloColors.AccentTeal
    }
    val badgeColor = cat?.let { Color(it.badgeBgHex) } ?: bannerColor
    val onBannerColor = cat?.let { Color(it.onBannerHex) } ?: Color.White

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
        shape = RoundedCornerShape(24.dp),
        icon = if (aqiVal == null) {
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = bannerColor
                )
            }
        } else {
            null
        },
        title = if (aqiVal == null) {
            {
                Text(
                    text = alert.titleKa,
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        } else {
            null
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (aqiVal != null && cat != null) {
                    // Crisp IQAir US AQI Banner
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = bannerColor,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = badgeColor
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "$aqiVal",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = onBannerColor
                                    )
                                    Text(
                                        text = "US AQI",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = onBannerColor.copy(alpha = 0.88f)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${alert.emoji} ${cat.labelKa}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = onBannerColor
                                )
                                val prev = alert.prevScore
                                if (prev != null && prev > 0 && prev != aqiVal) {
                                    val diff = aqiVal - prev
                                    val diffLabel = if (diff > 0) "↑ +$diff" else "↓ $diff"
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = onBannerColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "$prev → $aqiVal ($diffLabel)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = onBannerColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "2024 US EPA სტანდარტი",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = onBannerColor.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VeloColors.SurfaceElevated,
                        border = BorderStroke(1.dp, VeloColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = alert.adviceKa,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = VeloColors.TextPrimary
                            )
                            Text(
                                text = alert.messageKa,
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextMuted
                            )
                        }
                    }
                } else {
                    Text(
                        text = alert.messageKa,
                        style = MaterialTheme.typography.bodyMedium,
                        color = VeloColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bannerColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "💡 ${alert.adviceKa}",
                            style = MaterialTheme.typography.bodySmall,
                            color = VeloColors.TextPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = badgeColor,
                    contentColor = onBannerColor
                )
            ) {
                Text("გასაგებია", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDisablePopups) {
                Text("გამორთვა", color = VeloColors.TextMuted)
            }
        }
    )
}
