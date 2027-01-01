package ge.veloair.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ge.veloair.app.data.AirInterpolator
import ge.veloair.app.data.ClimbDifficulty
import ge.veloair.app.data.CyclingClimb
import ge.veloair.app.data.GeorgianCyclingClimbs
import ge.veloair.app.data.PointAirEstimate
import ge.veloair.app.data.PollutantType
import ge.veloair.app.ui.AirUiState
import ge.veloair.app.ui.theme.VeloColors

private enum class ClimbFilter(val labelKa: String) {
    ALL("ყველა"),
    TBILISI("თბილისი"),
    REGIONS("რეგიონები"),
    EASY_MOD("მსუბუქი/საშუალო"),
    HARD_PLUS("რთული აღმართები")
}

@Composable
fun ClimbsScreen(
    state: AirUiState,
    onShowClimbOnMap: (CyclingClimb, PointAirEstimate?) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ClimbFilter.ALL) }
    var expandedId by remember { mutableStateOf<String?>("lisi_climb") }

    val climbWithAir = remember(state.stations) {
        GeorgianCyclingClimbs.all.map { climb ->
            val midElev = (climb.startElevationM + climb.summitElevationM) / 2
            val est = AirInterpolator.estimateForPoint(
                lat = climb.lat,
                lon = climb.lon,
                labelKa = climb.nameKa,
                stations = state.stations,
                targetElevationM = midElev,
                climbGradientPct = climb.avgGradientPct
            )
            climb to est
        }
    }

    val filtered = remember(climbWithAir, query, filter) {
        climbWithAir.filter { (c, _) ->
            val matchesFilter = when (filter) {
                ClimbFilter.ALL -> true
                ClimbFilter.TBILISI -> c.cityKa == "თბილისი"
                ClimbFilter.REGIONS -> c.cityKa != "თბილისი"
                ClimbFilter.EASY_MOD -> c.difficulty == ClimbDifficulty.EASY || c.difficulty == ClimbDifficulty.MODERATE
                ClimbFilter.HARD_PLUS -> c.difficulty == ClimbDifficulty.HARD || c.difficulty == ClimbDifficulty.EXTREME
            }
            val matchesQuery = query.isBlank() ||
                c.nameKa.lowercase().contains(query.trim().lowercase()) ||
                c.routeSummaryKa.lowercase().contains(query.trim().lowercase()) ||
                c.cityKa.lowercase().contains(query.trim().lowercase())
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "ველო-აღმართები და დახრის პროფილი",
                    style = MaterialTheme.typography.titleMedium,
                    color = VeloColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "ჰაერის ხარისხის შეფასება (~) გამოითვლება უახლოესი air.gov.ge სადგურებისა და სიმაღლის მიხედვით",
                    style = MaterialTheme.typography.labelSmall,
                    color = VeloColors.TextSecondary
                )
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "მოძებნე აღმართი (მაგ: ლისი, კუს ტბა, კოჯორი)...",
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
                ClimbFilter.entries.forEach { f ->
                    val selected = filter == f
                    FilterChip(
                        selected = selected,
                        onClick = { filter = f },
                        label = { Text(f.labelKa, style = MaterialTheme.typography.labelMedium) },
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

        items(filtered, key = { it.first.id }) { (climb, estimate) ->
            ClimbCard(
                climb = climb,
                estimate = estimate,
                isExpanded = expandedId == climb.id,
                onToggleExpand = {
                    expandedId = if (expandedId == climb.id) null else climb.id
                },
                onShowOnMap = { onShowClimbOnMap(climb, estimate) }
            )
        }
    }
}

@Composable
private fun ClimbCard(
    climb: CyclingClimb,
    estimate: PointAirEstimate?,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onShowOnMap: () -> Unit
) {
    val airColor = estimate?.overallLevel?.color ?: VeloColors.AccentTeal
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        border = BorderStroke(1.dp, if (isExpanded) airColor.copy(alpha = 0.55f) else VeloColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = climb.cityKa,
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloColors.AccentTeal
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = climb.difficulty.color.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = climb.difficulty.labelKa,
                                style = MaterialTheme.typography.labelSmall,
                                color = climb.difficulty.color,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = climb.nameKa,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = VeloColors.TextPrimary
                    )
                    Text(
                        text = climb.routeSummaryKa,
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloColors.TextSecondary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    if (estimate != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = airColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, airColor.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "~${estimate.cycling.score}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = airColor
                                )
                                Text(
                                    text = "ჰაერი",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeloColors.TextSecondary
                                )
                            }
                        }
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = VeloColors.TextMuted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4 Gradient & Climb Metric Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClimbMetricBox("მანძილი", "${climb.distanceKm} კმ", VeloColors.TextPrimary, Modifier.weight(1f))
                ClimbMetricBox("აღმართი", "+${climb.elevationGainM} მ", VeloColors.AccentGreen, Modifier.weight(1f))
                ClimbMetricBox("საშ. დახრა", "${climb.avgGradientPct}%", climb.difficulty.color, Modifier.weight(1f))
                ClimbMetricBox("მაქს. დახრა", "${climb.maxGradientPct}%", Color(0xFFFA504F), Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Visual Elevation Gradient Profile
            ElevationProfileChart(
                points = climb.profilePoints,
                startElev = climb.startElevationM,
                summitElev = climb.summitElevationM,
                color = climb.difficulty.color
            )

            // Live Air Summary Strip
            if (estimate != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VeloColors.SurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.DirectionsBike,
                                    contentDescription = null,
                                    tint = airColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = estimate.cycling.verdictKa,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = airColor
                                )
                            }
                            Text(
                                text = estimate.overallLevel.shortKa,
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(PollutantType.PM25, PollutantType.PM10, PollutantType.NO2).forEach { p ->
                                val r = estimate.estimatedPollutants[p]
                                if (r?.latestValue != null) {
                                    Text(
                                        text = "${p.symbol}: ~${String.format("%.1f", r.latestValue)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = r.level.color
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "შეფასება უახლოესი სადგურიდან: ${estimate.nearestStationName} (${String.format("%.1f", estimate.nearestStationDistanceKm)} კმ)",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloColors.TextMuted
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = VeloColors.Border)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Terrain,
                            contentDescription = null,
                            tint = VeloColors.AccentTeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "საფარი: ${climb.surfaceKa} • სიმაღლე: ${climb.startElevationM} მ → ${climb.summitElevationM} მ",
                            style = MaterialTheme.typography.labelMedium,
                            color = VeloColors.TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "ველო-რჩევა: ${climb.gearTipKa}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloColors.TextSecondary
                    )
                    if (estimate != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = estimate.cycling.intensityAdviceKa,
                            style = MaterialTheme.typography.bodySmall,
                            color = airColor
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onShowOnMap,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VeloColors.AccentTeal,
                            contentColor = VeloColors.Background
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Map,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("რუკაზე ნახვა", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun ClimbMetricBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = VeloColors.SurfaceElevated,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = valueColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = VeloColors.TextMuted
            )
        }
    }
}

@Composable
private fun ElevationProfileChart(
    points: List<Float>,
    startElev: Int,
    summitElev: Int,
    color: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            if (points.size < 2) return@Canvas
            val w = size.width
            val h = size.height
            val padY = 4.dp.toPx()
            val chartH = h - padY * 2

            val linePath = Path()
            val fillPath = Path()

            points.forEachIndexed { i, p ->
                val x = (i.toFloat() / (points.size - 1)) * w
                val y = padY + chartH * (1f - p.coerceIn(0f, 1f))
                if (i == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
                if (i == points.lastIndex) {
                    fillPath.lineTo(x, h)
                    fillPath.close()
                }
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(color.copy(alpha = 0.28f), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                color = color,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "სტარტი: $startElev მ",
                style = MaterialTheme.typography.labelSmall,
                color = VeloColors.TextMuted
            )
            Text(
                text = "მწვერვალი: $summitElev მ",
                style = MaterialTheme.typography.labelSmall,
                color = VeloColors.TextSecondary
            )
        }
    }
}
