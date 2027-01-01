package ge.veloair.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ge.veloair.app.BuildConfig
import ge.veloair.app.alerts.VeloNotificationHelper
import ge.veloair.app.data.AlertSettings
import ge.veloair.app.data.AqiLevel
import ge.veloair.app.data.PollutantType
import ge.veloair.app.ui.UpdateUiState
import ge.veloair.app.ui.theme.VeloColors

@Composable
fun GuideAndUpdateScreen(
    updateState: UpdateUiState,
    alertSettings: AlertSettings,
    onUpdateAlertSettings: (AlertSettings) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onTestAlertPopup: () -> Unit,
    onCheckUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hasNotifPerm = VeloNotificationHelper.hasNotificationPermission(context)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Auto-Update Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
                border = BorderStroke(
                    1.dp,
                    if (updateState.availableRelease != null) VeloColors.AccentTeal else VeloColors.Border
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = VeloColors.AccentTeal,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "აპლიკაციის განახლება",
                                style = MaterialTheme.typography.titleMedium,
                                color = VeloColors.TextPrimary
                            )
                            Text(
                                text = "მიმდინარე ვერსია: v${BuildConfig.VERSION_NAME}" +
                                    (updateState.lastCheckedKa?.let { " • შემოწმდა $it (თბილ.)" } ?: ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextSecondary
                            )
                        }
                    }

                    if (!updateState.statusMessageKa.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = updateState.statusMessageKa,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (updateState.availableRelease != null) VeloColors.AccentTeal else VeloColors.TextSecondary
                        )
                    }

                    if (updateState.isDownloading) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { updateState.downloadProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = VeloColors.AccentTeal
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "იტვირთება: ${(updateState.downloadProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloColors.TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onCheckUpdate,
                            enabled = !updateState.isChecking && !updateState.isDownloading,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, VeloColors.Border)
                        ) {
                            Text(
                                text = if (updateState.isChecking) "ვამოწმებ..." else "შემოწმება",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        if (updateState.availableRelease != null) {
                            Button(
                                onClick = onInstallUpdate,
                                enabled = !updateState.isDownloading,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VeloColors.AccentTeal,
                                    contentColor = VeloColors.Background
                                )
                            ) {
                                Text(
                                    text = "განახლება v${updateState.availableRelease.versionName}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }

        // Alerts & Popups Settings Card (Google Android 13+ & Material 3 Compliant)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
                border = BorderStroke(1.dp, VeloColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = VeloColors.AccentTeal,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "ცვლილებების Popup და შეტყობინებები",
                                style = MaterialTheme.typography.titleMedium,
                                color = VeloColors.TextPrimary
                            )
                            Text(
                                text = "ტემპერატურის ვარდნა/მატება, ქარი, წვიმა და ჰაერის ცვლილება",
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextSecondary
                            )
                        }
                    }

                    if (!hasNotifPerm) {
                        Button(
                            onClick = onRequestNotificationPermission,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VeloColors.AccentTeal,
                                contentColor = VeloColors.Background
                            )
                        ) {
                            Text("ჩართე ანდროიდის შეტყობინებების ნებართვა", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    AlertSwitchRow(
                        title = "ცვლილებების Popup შეტყობინებები",
                        checked = alertSettings.popupsEnabled,
                        onCheckedChange = { onUpdateAlertSettings(alertSettings.copy(popupsEnabled = it)) }
                    )
                    AlertSwitchRow(
                        title = "ტემპერატურის ვარდნა / მატება (±2°C)",
                        checked = alertSettings.tempAlertsEnabled,
                        enabled = alertSettings.popupsEnabled,
                        onCheckedChange = { onUpdateAlertSettings(alertSettings.copy(tempAlertsEnabled = it)) }
                    )
                    AlertSwitchRow(
                        title = "ჰაერის ხარისხის ცვლილება",
                        checked = alertSettings.airAlertsEnabled,
                        enabled = alertSettings.popupsEnabled,
                        onCheckedChange = { onUpdateAlertSettings(alertSettings.copy(airAlertsEnabled = it)) }
                    )

                    OutlinedButton(
                        onClick = onTestAlertPopup,
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.5f))
                    ) {
                        Text("ტესტ-Popup შეტყობინების ნახვა", color = VeloColors.AccentTeal)
                    }
                }
            }
        }

        // Official AQI Levels Section
        item {
            Text(
                text = "ჰაერის ხარისხის ინდექსი და რეკომენდაციები (air.gov.ge / NCDC)",
                style = MaterialTheme.typography.titleMedium,
                color = VeloColors.TextPrimary
            )
        }

        items(
            listOf(
                AqiLevel.GOOD,
                AqiLevel.FAIR,
                AqiLevel.MODERATE,
                AqiLevel.POOR,
                AqiLevel.VERY_POOR
            )
        ) { lvl ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
                border = BorderStroke(1.dp, lvl.color.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(lvl.color)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = lvl.labelKa,
                            style = MaterialTheme.typography.titleSmall,
                            color = lvl.color
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = lvl.healthAdviceKa,
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "მგრძნობიარე ჯგუფები: ${lvl.sensitiveAdviceKa}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloColors.TextSecondary
                    )
                }
            }
        }

        // Pollutant Encyclopedia
        item {
            Text(
                text = "დამაბინძურებლები და გავლენა ველოსიპედისტებზე",
                style = MaterialTheme.typography.titleMedium,
                color = VeloColors.TextPrimary
            )
        }

        items(PollutantType.entries) { pType ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
                border = BorderStroke(1.dp, VeloColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = pType.nameKa,
                            style = MaterialTheme.typography.titleSmall,
                            color = VeloColors.TextPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = VeloColors.SurfaceElevated
                        ) {
                            Text(
                                text = pType.unitKa,
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.AccentTeal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = pType.descriptionKa,
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "ველო-გასვლისას: ${pType.cyclingImpactKa}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloColors.AccentTeal
                    )
                }
            }
        }

        // Google Play Privacy & Data Transparency Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
                border = BorderStroke(1.dp, VeloColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.PrivacyTip,
                            contentDescription = null,
                            tint = VeloColors.AccentTeal,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "კონფიდენციალურობა და წყაროები",
                            style = MaterialTheme.typography.titleSmall,
                            color = VeloColors.TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "აპლიკაცია სრულად იცავს Google Android-ის კონფიდენციალურობის წესებს: არ აგროვებს და არ გადასცემს პერსონალურ მონაცემებს, არ შეიცავს რეკლამას და ფონური შემოწმებისთვის იყენებს ბატარეის დამზოგავ WorkManager სისტემას.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "წყაროები: air.gov.ge (გარემოს ეროვნული სააგენტო), Open-Meteo (ამინდი), Google Maps / OpenStreetMap • დროის სარტყელი: საქართველო (UTC+4).",
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloColors.TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertSwitchRow(
    title: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = if (enabled) VeloColors.TextPrimary else VeloColors.TextMuted,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VeloColors.Background,
                checkedTrackColor = VeloColors.AccentTeal
            )
        )
    }
}
