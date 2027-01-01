package ge.veloair.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ge.veloair.app.data.PollutantType
import ge.veloair.app.data.formatGeorgiaTime
import ge.veloair.app.ui.StationDetailsState
import ge.veloair.app.ui.components.Donut365Chart
import ge.veloair.app.ui.components.TrendLineChart
import ge.veloair.app.ui.theme.VeloColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationDetailSheet(
    details: StationDetailsState,
    onDismiss: () -> Unit,
    onSetAsPrimary: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val station = details.station

    var selectedPollutant by remember(station.code, details.chart30d.keys) {
        mutableStateOf(
            details.chart30d.keys.firstOrNull { it == PollutantType.PM25 }
                ?: details.chart30d.keys.firstOrNull()
                ?: station.pollutants.keys.firstOrNull()
                ?: PollutantType.PM25
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VeloColors.Background,
        contentColor = VeloColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${station.cityKa} • კოდი: ${station.code}",
                        style = MaterialTheme.typography.labelMedium,
                        color = station.overallLevel.color
                    )
                    Text(
                        text = station.displayName(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = VeloColors.TextPrimary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "დახურვა",
                        tint = VeloColors.TextSecondary
                    )
                }
            }

            // Metadata chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = VeloColors.Surface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = VeloColors.AccentTeal,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${String.format("%.4f", station.lat)}, ${String.format("%.4f", station.lon)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloColors.TextSecondary
                        )
                    }
                }
                if (station.elevationM != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = VeloColors.Surface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terrain,
                                contentDescription = null,
                                tint = VeloColors.AccentGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${station.elevationM} მ ზღ.დ.",
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextSecondary
                            )
                        }
                    }
                }
            }

            Text(
                text = "ბოლო გაზომვა: ${station.lastUpdated.formatGeorgiaTime()}",
                style = MaterialTheme.typography.labelSmall,
                color = VeloColors.TextMuted
            )

            Button(
                onClick = {
                    onSetAsPrimary()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VeloColors.AccentTeal,
                    contentColor = VeloColors.Background
                )
            ) {
                Text("მთავარ ეკრანზე არჩევა", style = MaterialTheme.typography.labelLarge)
            }

            HorizontalDivider(color = VeloColors.Border)

            if (details.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = VeloColors.AccentTeal)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "იტვირთება 30 და 365 დღის სტატისტიკა...",
                            style = MaterialTheme.typography.bodySmall,
                            color = VeloColors.TextSecondary
                        )
                    }
                }
            } else {
                // 365-Day Donut Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
                    border = BorderStroke(1.dp, VeloColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "ბოლო 365 დღის ჰაერის ხარისხი",
                            style = MaterialTheme.typography.titleMedium,
                            color = VeloColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        val pie = details.pie365
                        if (pie != null && pie.total > 0) {
                            Donut365Chart(summary = pie)
                        } else {
                            Text(
                                text = "წლიური სტატისტიკა ამ სადგურზე მიუწვდომელია.",
                                style = MaterialTheme.typography.bodySmall,
                                color = VeloColors.TextMuted
                            )
                        }
                    }
                }

                // 30-Day Trend Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
                    border = BorderStroke(1.dp, VeloColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "ბოლო 30 დღის დინამიკა",
                            style = MaterialTheme.typography.titleMedium,
                            color = VeloColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        val availableTypes = details.chart30d.keys.ifEmpty { station.pollutants.keys }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableTypes.forEach { pType ->
                                val selected = selectedPollutant == pType
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedPollutant = pType },
                                    label = { Text(pType.symbol, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VeloColors.AccentTeal.copy(alpha = 0.2f),
                                        selectedLabelColor = VeloColors.AccentTeal,
                                        containerColor = VeloColors.SurfaceElevated,
                                        labelColor = VeloColors.TextSecondary
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val series = details.chart30d[selectedPollutant]
                            ?: station.pollutants[selectedPollutant]?.hourlySeries.orEmpty()
                        TrendLineChart(
                            points = series,
                            lineColor = station.pollutants[selectedPollutant]?.level?.color ?: VeloColors.AccentTeal,
                            unitKa = selectedPollutant.unitKa,
                            is30Day = true
                        )
                    }
                }
            }
        }
    }
}
