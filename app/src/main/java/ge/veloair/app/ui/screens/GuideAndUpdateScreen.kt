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
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ge.veloair.app.BuildConfig
import ge.veloair.app.data.AqiLevel
import ge.veloair.app.data.PollutantType
import ge.veloair.app.ui.UpdateUiState
import ge.veloair.app.ui.theme.VeloColors

@Composable
fun GuideAndUpdateScreen(
    updateState: UpdateUiState,
    onCheckUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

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

        item {
            Text(
                text = "მონაცემების წყარო: გარემოს ეროვნული სააგენტო (air.gov.ge) • დროის სარტყელი: საქართველო (UTC+4)",
                style = MaterialTheme.typography.labelSmall,
                color = VeloColors.TextMuted,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }
}
