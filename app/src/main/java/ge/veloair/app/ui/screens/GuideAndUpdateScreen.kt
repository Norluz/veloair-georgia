package ge.veloair.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ge.veloair.app.BuildConfig
import ge.veloair.app.alerts.AirMonitorService
import ge.veloair.app.alerts.AlertSoundPreset
import ge.veloair.app.alerts.VeloNotificationHelper
import ge.veloair.app.data.AlertSettings
import ge.veloair.app.data.AqiLevel
import ge.veloair.app.data.LegalComplianceInfo
import ge.veloair.app.data.PollutantType
import ge.veloair.app.data.SafeHttpClient
import ge.veloair.app.data.nowGeorgia
import ge.veloair.app.ui.UpdateUiState
import ge.veloair.app.ui.theme.VeloColors
import java.net.URLEncoder
import java.time.format.DateTimeFormatter

private enum class GuideSection(val labelKa: String) {
    SETTINGS("⚙️ პარამეტრები"),
    REFERENCE("📖 ცნობარი"),
    LEGAL("⚖️ წყაროები")
}

@Composable
fun GuideAndUpdateScreen(
    updateState: UpdateUiState,
    alertSettings: AlertSettings,
    selectedCity: String,
    isDarkTheme: Boolean,
    onSetDarkTheme: (Boolean) -> Unit,
    onUpdateAlertSettings: (AlertSettings) -> Unit,
    onPreviewSound: (AlertSoundPreset) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onTestAlertPopup: () -> Unit,
    onCheckUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onClearAllLocalData: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hasNotifPerm = VeloNotificationHelper.hasNotificationPermission(context)
    var activeSection by remember { mutableStateOf(GuideSection.SETTINGS) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var deletedBanner by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = VeloColors.Surface,
            title = { Text("ლოკალური მონაცემების წაშლა", color = VeloColors.TextPrimary) },
            text = {
                Text(
                    "წაიშლება თქვენი ლოკალური პროფილი, აქტივობის ჟურნალი, ფავორიტი სადგურები, მონიშნული ადგილები და შენახული კეში. გავაგრძელოთ?",
                    color = VeloColors.TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllLocalData()
                        showDeleteConfirm = false
                        deletedBanner = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White)
                ) {
                    Text("წაშლა")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteConfirm = false }) {
                    Text("გაუქმება", color = VeloColors.TextPrimary)
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Clean 2-Tab Switcher: Settings vs Encyclopedia
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = VeloColors.Surface,
                border = BorderStroke(1.dp, VeloColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GuideSection.entries.forEach { sec ->
                        val sel = activeSection == sec
                        Surface(
                            onClick = { activeSection = sec },
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) VeloColors.AccentTeal.copy(alpha = 0.2f) else androidx.compose.ui.graphics.Color.Transparent,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = sec.labelKa,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (sel) VeloColors.AccentTeal else VeloColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (activeSection == GuideSection.SETTINGS) {
        // App Theme Switcher Card (Light / Dark)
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
                    Text(
                        text = "🎨 აპლიკაციის თემა",
                        style = MaterialTheme.typography.titleMedium,
                        color = VeloColors.TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val lightSelected = !isDarkTheme
                        Surface(
                            onClick = { onSetDarkTheme(false) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (lightSelected) VeloColors.AccentTeal.copy(alpha = 0.16f) else VeloColors.SurfaceElevated,
                            border = BorderStroke(
                                1.2.dp,
                                if (lightSelected) VeloColors.AccentTeal else VeloColors.Border
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "☀️ თეთრი (დღე)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (lightSelected) VeloColors.AccentTeal else VeloColors.TextSecondary
                                )
                            }
                        }
                        val darkSelected = isDarkTheme
                        Surface(
                            onClick = { onSetDarkTheme(true) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (darkSelected) VeloColors.AccentTeal.copy(alpha = 0.18f) else VeloColors.SurfaceElevated,
                            border = BorderStroke(
                                1.2.dp,
                                if (darkSelected) VeloColors.AccentTeal else VeloColors.Border
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "🌙 შავი (ღამე)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (darkSelected) VeloColors.AccentTeal else VeloColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Auto-Update Card (shown only on direct GitHub APK builds; Play Store handles updates on playStore builds)
        if (BuildConfig.ALLOW_SELF_UPDATE) {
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
                                text = "მხოლოდ ჰაერის ხარისხის ან ტემპერატურის ცვლილებისას",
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

                    val isUnrestricted = VeloNotificationHelper.isIgnoringBatteryOptimizations(context)
                    val monitorActive = alertSettings.popupsEnabled && hasNotifPerm
                    val bgLastCheckStr = remember(monitorActive, isUnrestricted) {
                        val ts = ge.veloair.app.data.AlertPreferences(context).getLastBackgroundCheckMs()
                        if (ts > 0L) {
                            java.time.Instant.ofEpochMilli(ts)
                                .atZone(java.time.ZoneId.of("Asia/Tbilisi"))
                                .format(DateTimeFormatter.ofPattern("HH:mm"))
                        } else {
                            ""
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            monitorActive && isUnrestricted -> Color(0xFF10B981).copy(alpha = 0.12f)
                            monitorActive -> Color(0xFFF59E0B).copy(alpha = 0.14f)
                            else -> VeloColors.SurfaceElevated
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                monitorActive && isUnrestricted -> Color(0xFF10B981).copy(alpha = 0.4f)
                                monitorActive -> Color(0xFFF59E0B).copy(alpha = 0.5f)
                                else -> VeloColors.Border
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                monitorActive && isUnrestricted -> Color(0xFF10B981)
                                                monitorActive -> Color(0xFFF59E0B)
                                                else -> VeloColors.TextMuted
                                            }
                                        )
                                )
                                Text(
                                    text = when {
                                        monitorActive && isUnrestricted ->
                                            "✅ ფონური შემოწმება შეუზღუდავია (ყოველ 5 წთ • ჩუმი ბანერის გარეშე)" +
                                                if (bgLastCheckStr.isNotBlank()) " • ბოლო: $bgLastCheckStr" else ""
                                        monitorActive ->
                                            "⚠️ OnePlus/Android ბატარეის რეჟიმი ბლოკავს ფონურ შეტყობინებებს — მოხსენით შეზღუდვა 24/7 მიღებისთვის"
                                        else ->
                                            "შეტყობინებები გამორთულია"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        monitorActive && isUnrestricted -> Color(0xFF047857)
                                        monitorActive -> Color(0xFFB45309)
                                        else -> VeloColors.TextSecondary
                                    }
                                )
                            }
                            if (monitorActive && !isUnrestricted && !BuildConfig.IS_PLAY_STORE_BUILD) {
                                Button(
                                    onClick = { VeloNotificationHelper.requestIgnoreBatteryOptimizations(context) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFD97706),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text(
                                        text = "⚡ ჩართე ფონური მუშაობა (შეზღუდვის მოხსნა)",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            } else if (monitorActive && !isUnrestricted && BuildConfig.IS_PLAY_STORE_BUILD) {
                                OutlinedButton(
                                    onClick = { VeloNotificationHelper.requestIgnoreBatteryOptimizations(context) },
                                    modifier = Modifier.fillMaxWidth(),
                                    border = BorderStroke(1.dp, Color(0xFFD97706).copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = "აპის ბატარეის პარამეტრები →",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFB45309)
                                    )
                                }
                            }
                        }
                    }

                    AlertSwitchRow(
                        title = "ცვლილებების Popup შეტყობინებები",
                        checked = alertSettings.popupsEnabled,
                        onCheckedChange = { onUpdateAlertSettings(alertSettings.copy(popupsEnabled = it)) }
                    )
                    AlertSwitchRow(
                        title = "ტემპერატურის და ამინდის ცვლილება (±1.5°C / ნალექი)",
                        checked = alertSettings.tempAlertsEnabled,
                        enabled = alertSettings.popupsEnabled,
                        onCheckedChange = { onUpdateAlertSettings(alertSettings.copy(tempAlertsEnabled = it)) }
                    )
                    AlertSwitchRow(
                        title = "ჰაერის ხარისხის ცვლილება (US AQI / PM2.5)",
                        checked = alertSettings.airAlertsEnabled,
                        enabled = alertSettings.popupsEnabled,
                        onCheckedChange = { onUpdateAlertSettings(alertSettings.copy(airAlertsEnabled = it)) }
                    )

                    OutlinedButton(
                        onClick = { VeloNotificationHelper.openNotificationChannelSettings(context) },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, VeloColors.Border)
                    ) {
                        Text(
                            text = "ტელეფონის Popup / ბანერის პარამეტრები →",
                            style = MaterialTheme.typography.labelMedium,
                            color = VeloColors.TextPrimary
                        )
                    }

                    HorizontalDivider(color = VeloColors.Border)

                    Text(
                        text = "🔊 შეტყობინების ხმა (${AlertSoundPreset.entries.size} ვარიანტი — დააჭირე მოსასმენად):",
                        style = MaterialTheme.typography.labelLarge,
                        color = VeloColors.TextPrimary
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AlertSoundPreset.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { preset ->
                                    val sel = alertSettings.soundPreset == preset
                                    Surface(
                                        onClick = {
                                            onUpdateAlertSettings(alertSettings.copy(soundPreset = preset))
                                            onPreviewSound(preset)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (sel) VeloColors.AccentTeal.copy(alpha = 0.14f) else VeloColors.SurfaceElevated,
                                        border = BorderStroke(
                                            width = if (sel) 1.5.dp else 1.dp,
                                            color = if (sel) VeloColors.AccentTeal else VeloColors.Border
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(text = preset.emoji, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = preset.labelKa,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (sel) VeloColors.AccentTeal else VeloColors.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = if (sel) "✓" else "▶",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (sel) VeloColors.AccentTeal else VeloColors.TextMuted
                                            )
                                        }
                                    }
                                }
                                repeat(2 - pair.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                    }

                    Text(
                        text = alertSettings.soundPreset.descKa,
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloColors.TextMuted
                    )

                    var bgTestScheduled by remember { mutableStateOf(false) }
                    OutlinedButton(
                        onClick = onTestAlertPopup,
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.5f))
                    ) {
                        Text("ტესტ-Popup შეტყობინების ნახვა", color = VeloColors.AccentTeal)
                    }
                    OutlinedButton(
                        onClick = {
                            VeloNotificationHelper.scheduleTestBackgroundPopup(context, 5)
                            bgTestScheduled = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = if (bgTestScheduled) {
                                "✅ გაიშვა! ჩაკეცეთ აპი — 5 წმ-ში მოვა Popup"
                            } else {
                                "⏱️ 5-წამიანი ფონური Popup ტესტი (ჩაკეცეთ აპი)"
                            },
                            color = Color(0xFF059669),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        // Bug / Issue Report Card for Antigravity
        item {
            AntigravityBugReportCard(selectedCity = selectedCity)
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
                        text = "აპლიკაცია სრულად იცავს Google Android-ის კონფიდენციალურობის წესებს: არ აგროვებს პერსონალურ მონაცემებს, არ შეიცავს რეკლამას და იყენებს ბატარეის დამზოგავ WorkManager სისტემას.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "წყაროები: air.gov.ge (NEA), TTC, Open-Meteo, © OpenStreetMap contributors, OpenFreeMap, Esri, OSRM, US EPA AirNow, FiraGO • თბილისის დრო (UTC+4).",
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloColors.TextMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { activeSection = GuideSection.LEGAL },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "⚖️ ყველა წყარო, ლიცენზია და წესი →",
                            style = MaterialTheme.typography.labelMedium,
                            color = VeloColors.AccentTeal
                        )
                    }
                }
            }
        }
        } else if (activeSection == GuideSection.LEGAL) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF59E0B).copy(alpha = 0.11f)),
                    border = BorderStroke(1.dp, Color(0xFFD97706).copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = Color(0xFFB45309),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "არაოფიციალური სტატუსის განაცხადი",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFFB45309)
                            )
                        }
                        Text(
                            text = LegalComplianceInfo.GOVERNMENT_DISCLAIMER_KA,
                            style = MaterialTheme.typography.bodySmall,
                            color = VeloColors.TextPrimary
                        )
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
                    border = BorderStroke(1.dp, VeloColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.HealthAndSafety,
                                contentDescription = null,
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "სამედიცინო პასუხისმგებლობის უარყოფა",
                                style = MaterialTheme.typography.titleSmall,
                                color = VeloColors.TextPrimary
                            )
                        }
                        Text(
                            text = LegalComplianceInfo.MEDICAL_DISCLAIMER_KA,
                            style = MaterialTheme.typography.bodySmall,
                            color = VeloColors.TextSecondary
                        )
                    }
                }
            }

            item {
                Text(
                    text = "მონაცემთა წყაროები და ლიცენზიები (${LegalComplianceInfo.SOURCES.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = VeloColors.TextPrimary
                )
            }

            items(LegalComplianceInfo.SOURCES) { src ->
                Card(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(src.url)))
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
                    border = BorderStroke(1.dp, VeloColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = src.nameKa,
                                style = MaterialTheme.typography.titleSmall,
                                color = VeloColors.TextPrimary
                            )
                            Text(
                                text = "${src.providerKa} • ${src.licenseKa}",
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.AccentTeal
                            )
                            Text(
                                text = src.purposeKa,
                                style = MaterialTheme.typography.bodySmall,
                                color = VeloColors.TextSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = "გახსნა",
                            tint = VeloColors.TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
                    border = BorderStroke(1.dp, VeloColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.PrivacyTip,
                                contentDescription = null,
                                tint = VeloColors.AccentTeal,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "კონფიდენციალურობა და Data Safety",
                                style = MaterialTheme.typography.titleSmall,
                                color = VeloColors.TextPrimary
                            )
                        }
                        Text(
                            text = LegalComplianceInfo.DATA_SAFETY_SUMMARY_KA,
                            style = MaterialTheme.typography.bodySmall,
                            color = VeloColors.TextSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(LegalComplianceInfo.PRIVACY_POLICY_URL))
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.5f))
                            ) {
                                Text("Privacy Policy", style = MaterialTheme.typography.labelSmall, color = VeloColors.AccentTeal)
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(LegalComplianceInfo.TERMS_OF_USE_URL))
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, VeloColors.Border)
                            ) {
                                Text("Terms of Use", style = MaterialTheme.typography.labelSmall, color = VeloColors.TextPrimary)
                            }
                        }
                        if (deletedBanner) {
                            Text(
                                text = "✅ ყველა ლოკალური მონაცემი წაიშალა.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF059669)
                            )
                        }
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = null,
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ყველა ლოკალური მონაცემის წაშლა",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFDC2626)
                            )
                        }
                    }
                }
            }
        } else {
        // Official AQI Levels Section
        item {
            Text(
                text = "ჰაერის ხარისხის ინდექსი და რეკომენდაციები",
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
        }
    }
}

@Composable
private fun AntigravityBugReportCard(selectedCity: String) {
    val context = LocalContext.current
    val categories = listOf("ბაგი / შეცდომა", "რუკა / GPS", "დიზაინი / ეკრანი", "ახალი იდეა")
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var titleInput by remember { mutableStateOf("") }
    var detailsInput by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    fun buildReportBody(): String {
        val nowStr = nowGeorgia().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
        val safeDetails = SafeHttpClient.sanitizeInput(detailsInput, 1500)
        return buildString {
            appendLine("### კატეგორია: $selectedCategory")
            appendLine()
            appendLine(safeDetails.ifBlank { "აღწერა არ არის მითითებული" })
            appendLine()
            appendLine("---")
            appendLine("**ავტომატური დიაგნოსტიკა (Antigravity Fix):**")
            appendLine("- აპლიკაცია: `ihaeri v${BuildConfig.VERSION_NAME}` (code ${BuildConfig.VERSION_CODE})")
            appendLine("- მოწყობილობა: `${Build.MANUFACTURER} ${Build.MODEL}`")
            appendLine("- Android: `Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})`")
            appendLine("- არჩეული ქალაქი: `$selectedCity`")
            appendLine("- დრო (თბილისი): `$nowStr`")
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.BugReport,
                    contentDescription = null,
                    tint = VeloColors.AccentTeal,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "ბაგის გაგზავნა Antigravity-სთვის",
                        style = MaterialTheme.typography.titleMedium,
                        color = VeloColors.TextPrimary
                    )
                    Text(
                        text = "გაიგზავნება GitHub Issues-ში მოწყობილობის დიაგნოსტიკით — Antigravity წაიკითხავს და დაფიქსავს",
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloColors.TextSecondary
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    val sel = selectedCategory == cat
                    FilterChip(
                        selected = sel,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VeloColors.AccentTeal.copy(alpha = 0.2f),
                            selectedLabelColor = VeloColors.AccentTeal,
                            containerColor = VeloColors.SurfaceElevated,
                            labelColor = VeloColors.TextSecondary
                        )
                    )
                }
            }

            OutlinedTextField(
                value = titleInput,
                onValueChange = { titleInput = it; statusMsg = null },
                label = { Text("მოკლე სათაური") },
                placeholder = { Text("მაგ: რუკაზე ზუმი ნელა მუშაობს", style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VeloColors.AccentTeal,
                    unfocusedBorderColor = VeloColors.Border,
                    focusedTextColor = VeloColors.TextPrimary,
                    unfocusedTextColor = VeloColors.TextPrimary
                )
            )

            OutlinedTextField(
                value = detailsInput,
                onValueChange = { detailsInput = it; statusMsg = null },
                label = { Text("აღწერეთ პრობლემა ან სურვილი") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VeloColors.AccentTeal,
                    unfocusedBorderColor = VeloColors.Border,
                    focusedTextColor = VeloColors.TextPrimary,
                    unfocusedTextColor = VeloColors.TextPrimary
                )
            )

            if (statusMsg != null) {
                Text(
                    text = statusMsg!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = VeloColors.AccentTeal
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val safeTitle = SafeHttpClient.sanitizeInput(titleInput, 120)
                        val issueTitle = "[${selectedCategory}] " + safeTitle.ifBlank { "მომხმარებლის რეპორტი" }
                        val issueBody = buildReportBody()
                        val url = "https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/issues/new" +
                            "?title=${URLEncoder.encode(issueTitle, "UTF-8")}" +
                            "&body=${URLEncoder.encode(issueBody, "UTF-8")}" +
                            "&labels=bug"
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            statusMsg = "გაიხსნა GitHub Issue — დააჭირეთ Submit და Antigravity მაშინვე ნახავს!"
                        }.onFailure {
                            statusMsg = "ბრაუზერის გახსნა ვერ მოხერხდა — გამოიყენეთ კოპირება."
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VeloColors.AccentTeal,
                        contentColor = VeloColors.Background
                    )
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("გაგზავნა", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = {
                        val safeTitle = SafeHttpClient.sanitizeInput(titleInput, 120)
                        val fullText = "[$selectedCategory] $safeTitle\n\n${buildReportBody()}"
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("ihaeri_bug_report", fullText))
                        statusMsg = "დაკოპირდა! შეგიძლიათ პირდაპირ ჩასვათ Antigravity-ში."
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VeloColors.Border)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("კოპირება", style = MaterialTheme.typography.labelMedium)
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
