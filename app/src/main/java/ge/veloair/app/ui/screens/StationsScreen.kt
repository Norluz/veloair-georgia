package ge.veloair.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ge.veloair.app.data.PollutantType
import ge.veloair.app.data.StationData
import ge.veloair.app.data.formatGeorgiaTime
import ge.veloair.app.ui.AirUiState
import ge.veloair.app.ui.theme.VeloColors

private enum class StationSort(val labelKa: String) {
    BEST_FOR_CYCLING("საუკეთესო ველოსთვის"),
    MOST_POLLUTED("ყველაზე დაბინძურებული"),
    ALPHABETICAL("ქალაქების მიხედვით")
}

@Composable
fun StationsScreen(
    state: AirUiState,
    onOpenDetails: (StationData) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(StationSort.BEST_FOR_CYCLING) }

    val displayed = remember(state.stations, query, sortMode) {
        val filtered = if (query.isBlank()) {
            state.stations
        } else {
            val q = query.trim().lowercase()
            state.stations.filter {
                it.cityKa.lowercase().contains(q) ||
                    it.addressKa.lowercase().contains(q) ||
                    it.code.lowercase().contains(q)
            }
        }
        when (sortMode) {
            StationSort.BEST_FOR_CYCLING -> filtered.sortedByDescending { it.cycling.score }
            StationSort.MOST_POLLUTED -> filtered.sortedWith(
                compareBy<StationData> { if (it.cycling.score == 0) 999 else it.cycling.score }
            )
            StationSort.ALPHABETICAL -> filtered.sortedBy { it.cityKa }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "მოძებნე ქალაქი, ქუჩა ან სადგურის კოდი...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VeloColors.TextMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = VeloColors.TextSecondary
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = VeloColors.Surface,
                    unfocusedContainerColor = VeloColors.Surface,
                    focusedBorderColor = VeloColors.AccentTeal,
                    unfocusedBorderColor = VeloColors.Border,
                    focusedTextColor = VeloColors.TextPrimary,
                    unfocusedTextColor = VeloColors.TextPrimary
                )
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StationSort.entries.forEach { mode ->
                    val selected = sortMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { sortMode = mode },
                        label = {
                            Text(
                                text = mode.labelKa,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VeloColors.AccentTeal.copy(alpha = 0.2f),
                            selectedLabelColor = VeloColors.AccentTeal,
                            containerColor = VeloColors.Surface,
                            labelColor = VeloColors.TextSecondary
                        )
                    )
                }
            }
        }

        itemsIndexed(displayed, key = { _, s -> s.code }) { index, station ->
            StationRankCard(
                rank = index + 1,
                station = station,
                onClick = { onOpenDetails(station) }
            )
        }
    }
}

@Composable
private fun StationRankCard(
    rank: Int,
    station: StationData,
    onClick: () -> Unit
) {
    val accent = station.overallLevel.color
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (station.cycling.score > 0) "${station.cycling.score}" else "—",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "#$rank  ${station.cityKa}",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                        if (station.elevationM != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.Terrain,
                                contentDescription = null,
                                tint = VeloColors.TextMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "${station.elevationM} მ",
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextMuted
                            )
                        }
                    }
                    Text(
                        text = station.displayName(),
                        style = MaterialTheme.typography.titleSmall,
                        color = VeloColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent
                ) {
                    Text(
                        text = station.overallLevel.shortKa,
                        style = MaterialTheme.typography.labelSmall,
                        color = station.overallLevel.onColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(PollutantType.PM25, PollutantType.PM10, PollutantType.NO2).forEach { pType ->
                    val r = station.pollutants[pType]
                    if (r?.latestValue != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = VeloColors.SurfaceElevated
                        ) {
                            Text(
                                text = "${pType.symbol}: ${String.format("%.1f", r.latestValue)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = r.level.color,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.DirectionsBike,
                        contentDescription = null,
                        tint = VeloColors.TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = station.cycling.verdictKa,
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloColors.TextSecondary
                    )
                }
                Text(
                    text = station.lastUpdated.formatGeorgiaTime(),
                    style = MaterialTheme.typography.labelSmall,
                    color = VeloColors.TextMuted
                )
            }
        }
    }
}
