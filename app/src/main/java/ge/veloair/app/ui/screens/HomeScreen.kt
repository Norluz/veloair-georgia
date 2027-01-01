package ge.veloair.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ge.veloair.app.data.AirInterpolator
import ge.veloair.app.data.EmojiHelper
import ge.veloair.app.data.GeorgianCyclingClimbs
import ge.veloair.app.data.LiveCrowdSummary
import ge.veloair.app.data.LiveUserActivity
import ge.veloair.app.data.PollutantReading
import ge.veloair.app.data.PollutantType
import ge.veloair.app.data.SensitivityProfile
import ge.veloair.app.data.StationData
import ge.veloair.app.data.WeatherSnapshot
import ge.veloair.app.data.formatGeorgiaTime
import ge.veloair.app.ui.ActivityMode
import ge.veloair.app.ui.AirUiState
import ge.veloair.app.ui.components.CyclingScoreGauge
import ge.veloair.app.ui.components.TrendLineChart
import ge.veloair.app.ui.theme.VeloColors

@Composable
fun HomeScreen(
    state: AirUiState,
    onSelectCity: (String) -> Unit,
    onSelectStation: (StationData) -> Unit,
    onSelectMode: (ActivityMode) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSetLiveActivity: (LiveUserActivity) -> Unit,
    onOpenDetails: (StationData) -> Unit,
    onOpenClimbs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val station = state.selectedStation
    var expandedPollutant by remember { mutableStateOf<PollutantType?>(null) }
    var chartPollutant by remember(station?.code) {
        mutableStateOf(
            station?.pollutants?.keys?.firstOrNull { it == PollutantType.PM25 }
                ?: station?.pollutants?.keys?.firstOrNull()
                ?: PollutantType.PM25
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val pollutantColumns = if (maxWidth >= 600.dp) 3 else 2

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        // City Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.cities) { city ->
                    val selected = city == state.selectedCity
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCity(city) },
                        label = { Text(city, style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VeloColors.AccentTeal.copy(alpha = 0.2f),
                            selectedLabelColor = VeloColors.AccentTeal,
                            containerColor = VeloColors.Surface,
                            labelColor = VeloColors.TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = VeloColors.Border,
                            selectedBorderColor = VeloColors.AccentTeal.copy(alpha = 0.6f)
                        )
                    )
                }
            }
        }

        // Station selector strip for current city
        if (state.filteredStations.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.filteredStations, key = { it.code }) { st ->
                        val isSelected = st.code == station?.code
                        Surface(
                            onClick = { onSelectStation(st) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) VeloColors.SurfaceElevated else VeloColors.Surface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) st.overallLevel.color.copy(alpha = 0.8f) else VeloColors.Border
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(st.overallLevel.color)
                                )
                                Text(
                                    text = st.displayName(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) VeloColors.TextPrimary else VeloColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.width(150.dp)
                                )
                                Text(
                                    text = "${st.cycling.score}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = st.overallLevel.color
                                )
                            }
                        }
                    }
                }
            }
        }

        if (station != null) {
            // Activity Mode Switcher: Cycling vs Walking
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ActivityMode.entries.forEach { mode ->
                        val selected = state.activityMode == mode
                        Surface(
                            onClick = { onSelectMode(mode) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) VeloColors.AccentTeal.copy(alpha = 0.2f) else VeloColors.Surface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) VeloColors.AccentTeal else VeloColors.Border
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (mode == ActivityMode.CYCLING) Icons.Rounded.DirectionsBike else Icons.Rounded.DirectionsWalk,
                                    contentDescription = null,
                                    tint = if (selected) VeloColors.AccentTeal else VeloColors.TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (mode == ActivityMode.CYCLING) "🚲 ${mode.labelKa}" else "🚶 ${mode.labelKa}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) VeloColors.AccentTeal else VeloColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Hero Suitability Card (Cycling or Walking)
            item {
                CyclingHeroCard(
                    station = station,
                    mode = state.activityMode,
                    isFavorite = station.code in state.userProfile.favoriteStationCodes,
                    isSensitiveProfile = state.userProfile.sensitivity == SensitivityProfile.SENSITIVE,
                    onToggleFavorite = { onToggleFavorite(station.code) },
                    onOpenDetails = { onOpenDetails(station) }
                )
            }

            // Live Crowd Radar & Activity Check-In Card (v2.0)
            state.crowdSummary?.let { crowd ->
                item {
                    LiveCrowdRadarCard(
                        crowd = crowd,
                        userActivity = state.liveUserActivity,
                        onSelectActivity = onSetLiveActivity
                    )
                }
            }

            // Live Weather & Synchronized 12h / 5-Day Forecast Card
            state.weather?.let { w ->
                item {
                    WeatherStripCard(weather = w, aqiLevel = station.overallLevel)
                }
            }

            // Cleanest station recommendation banner (if another station in city is cleaner)
            val cleanest = state.cleanestInCity
            if (cleanest != null && cleanest.code != station.code && cleanest.cycling.score > station.cycling.score + 4) {
                item {
                    Surface(
                        onClick = { onSelectStation(cleanest) },
                        shape = RoundedCornerShape(18.dp),
                        color = VeloColors.AccentGreen.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, VeloColors.AccentGreen.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Eco,
                                contentDescription = null,
                                tint = VeloColors.AccentTeal,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ყველაზე სუფთა ლოკაცია ველოსთვის ახლა",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VeloColors.AccentTeal
                                )
                                Text(
                                    text = "${cleanest.displayName()} — ველო-ქულა ${cleanest.cycling.score}/100",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VeloColors.TextPrimary
                                )
                            }
                            Text(
                                text = "ნახვა",
                                style = MaterialTheme.typography.labelLarge,
                                color = VeloColors.AccentTeal
                            )
                        }
                    }
                }
            }

            // Detailed Activity Advice Card
            item {
                CyclingAdviceCard(station = station, mode = state.activityMode)
            }

            // Most Polluted Neighborhoods Radar Card
            if (state.mostPollutedNow.isNotEmpty()) {
                item {
                    PollutedHotspotsCard(
                        hotspots = state.mostPollutedNow,
                        cityScope = state.selectedCity,
                        onStationClick = onOpenDetails
                    )
                }
            }

            // Quick Climbs Preview Card (Lisi Climb & popular routes)
            item {
                val lisi = GeorgianCyclingClimbs.all.first()
                val lisiEst = remember(state.stations) {
                    AirInterpolator.estimateForPoint(
                        lat = lisi.lat,
                        lon = lisi.lon,
                        labelKa = lisi.nameKa,
                        stations = state.stations,
                        targetElevationM = (lisi.startElevationM + lisi.summitElevationM) / 2,
                        climbGradientPct = lisi.avgGradientPct
                    )
                }
                Surface(
                    onClick = onOpenClimbs,
                    shape = RoundedCornerShape(20.dp),
                    color = VeloColors.Surface,
                    border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VeloColors.AccentTeal.copy(alpha = 0.14f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Terrain,
                                    contentDescription = null,
                                    tint = VeloColors.AccentTeal,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "აღმართების დახრა და ჰაერი",
                                style = MaterialTheme.typography.titleSmall,
                                color = VeloColors.TextPrimary
                            )
                            Text(
                                text = if (lisiEst != null) {
                                    "ლისის აღმართი (6.6% • +205 მ): ჰაერი ~${lisiEst.cycling.score}/100 (${lisiEst.overallLevel.shortKa})"
                                } else {
                                    "ლისის აღმართი, კუს ტბა, მთაწმინდა, წყნეთი, კოჯორი..."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = VeloColors.TextSecondary
                            )
                        }
                        Text(
                            text = "ყველა →",
                            style = MaterialTheme.typography.labelLarge,
                            color = VeloColors.AccentTeal
                        )
                    }
                }
            }

            // Pollutants Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "დამაბინძურებლები (air.gov.ge)",
                        style = MaterialTheme.typography.titleMedium,
                        color = VeloColors.TextPrimary
                    )
                    Text(
                        text = "დააჭირე დეტალებისთვის",
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloColors.TextMuted
                    )
                }
            }

            // Pollutants Grid (2 columns on phone, 3 columns on tablet)
            val orderedTypes = PollutantType.entries.filter { station.pollutants.containsKey(it) }
                .ifEmpty { PollutantType.entries }
            val rows = orderedTypes.chunked(pollutantColumns)
            items(rows) { chunk ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    chunk.forEach { pType ->
                        val reading = station.pollutants[pType]
                        PollutantMetricCard(
                            type = pType,
                            reading = reading,
                            isExpanded = expandedPollutant == pType,
                            onClick = {
                                expandedPollutant = if (expandedPollutant == pType) null else pType
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(pollutantColumns - chunk.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // 48-hour Trend Chart Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
                    border = BorderStroke(1.dp, VeloColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "48-საათიანი ტრენდი",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = VeloColors.TextPrimary
                                )
                                Text(
                                    text = "საქართველოს დროით (UTC+4)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeloColors.TextMuted
                                )
                            }
                            OutlinedButton(
                                onClick = { onOpenDetails(station) },
                                border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Analytics,
                                    contentDescription = null,
                                    tint = VeloColors.AccentTeal,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "30/365 დღე",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VeloColors.AccentTeal
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            station.pollutants.keys.forEach { pType ->
                                val selected = chartPollutant == pType
                                FilterChip(
                                    selected = selected,
                                    onClick = { chartPollutant = pType },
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

                        val selectedReading = station.pollutants[chartPollutant]
                        TrendLineChart(
                            points = selectedReading?.hourlySeries.orEmpty(),
                            lineColor = selectedReading?.level?.color ?: VeloColors.AccentTeal,
                            unitKa = chartPollutant.unitKa,
                            is30Day = false
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun CyclingHeroCard(
    station: StationData,
    mode: ActivityMode,
    isFavorite: Boolean,
    isSensitiveProfile: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenDetails: () -> Unit
) {
    val accent = station.overallLevel.color
    val isWalking = mode == ActivityMode.WALKING
    val displayScore = if (isWalking) station.walking.score else station.cycling.score
    val displayVerdict = if (isWalking) station.walking.verdictKa else station.cycling.verdictKa
    val displaySummary = if (isWalking) station.walking.summaryKa else station.cycling.summaryKa
    val scoreLabel = if (isWalking) "სეირნობა" else "ველო-ქულა"
    val modeTitle = if (isWalking) "სეირნობის შეფასება" else "ველო-შეფასება"
    val modeIcon = if (isWalking) Icons.Rounded.DirectionsWalk else Icons.Rounded.DirectionsBike
    val moodEmoji = EmojiHelper.aqiMoodEmoji(station.overallLevel, isWalking)
    var emojiPopped by remember { mutableStateOf(false) }
    var showEmojiReaction by remember(station.code) { mutableStateOf(false) }
    val emojiScale by animateFloatAsState(
        targetValue = if (emojiPopped) 1.28f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        finishedListener = { emojiPopped = false },
        label = "emoji_bounce"
    )
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.16f),
                            VeloColors.Surface
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = station.cityKa,
                                style = MaterialTheme.typography.labelMedium,
                                color = accent
                            )
                            Text(
                                text = station.displayName(),
                                style = MaterialTheme.typography.titleSmall,
                                color = VeloColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    if (station.code != "EST") {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "რჩეულებში დამატება",
                                tint = if (isFavorite) Color(0xFFF0E641) else VeloColors.TextMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accent
                    ) {
                        Text(
                            text = station.overallLevel.labelKa,
                            style = MaterialTheme.typography.labelMedium,
                            color = station.overallLevel.onColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CyclingScoreGauge(
                        score = displayScore,
                        accentColor = accent,
                        size = 118.dp,
                        label = scoreLabel
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = modeIcon,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = modeTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VeloColors.TextSecondary
                                )
                            }
                            Surface(
                                onClick = {
                                    emojiPopped = true
                                    showEmojiReaction = !showEmojiReaction
                                },
                                shape = RoundedCornerShape(50),
                                color = accent.copy(alpha = 0.16f),
                                modifier = Modifier.scale(emojiScale)
                            ) {
                                Text(
                                    text = moodEmoji,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                        AnimatedVisibility(visible = showEmojiReaction) {
                            Text(
                                text = EmojiHelper.aqiTapReactionKa(station.overallLevel),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = displayVerdict,
                            style = MaterialTheme.typography.headlineSmall,
                            color = VeloColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = displaySummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = VeloColors.TextSecondary
                        )
                        if (isSensitiveProfile) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "მგრძნობიარე პროფილი: ${station.overallLevel.sensitiveAdviceKa}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF0E641)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = VeloColors.Border)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AccessTime,
                            contentDescription = null,
                            tint = VeloColors.TextMuted,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "განახლდა: ${station.lastUpdated.formatGeorgiaTime()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloColors.TextMuted
                        )
                    }
                    Text(
                        text = "სადგური: ${station.code}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloColors.TextMuted
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onOpenDetails,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VeloColors.SurfaceElevated,
                        contentColor = VeloColors.AccentTeal
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Analytics,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "სადგურის სრული სტატისტიკა (30 და 365 დღე)",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveCrowdRadarCard(
    crowd: LiveCrowdSummary,
    userActivity: LiveUserActivity,
    onSelectActivity: (LiveUserActivity) -> Unit
) {
    val badgeColor = Color(crowd.level.colorHex)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${crowd.level.emoji} ლაივ ხალხმრავლობა და დატვირთვა",
                    style = MaterialTheme.typography.titleSmall,
                    color = VeloColors.TextPrimary
                )
                if (crowd.isLiveConnected) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = VeloColors.AccentTeal.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "⚡ LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloColors.AccentTeal,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = crowd.descriptionKa,
                style = MaterialTheme.typography.bodySmall,
                color = VeloColors.TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val options = listOf(
                    LiveUserActivity.CYCLING,
                    LiveUserActivity.WALKING,
                    LiveUserActivity.NONE
                )
                options.forEach { act ->
                    val selected = userActivity == act
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1.03f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "act_btn_scale"
                    )
                    Surface(
                        onClick = { onSelectActivity(act) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) VeloColors.AccentTeal.copy(alpha = 0.22f) else VeloColors.SurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (selected) VeloColors.AccentTeal else VeloColors.Border
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .scale(scale)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (act == LiveUserActivity.NONE) "⏸️ გაჩერება" else "${act.emoji} ${act.labelKa.removeSuffix(" ახლა")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) VeloColors.AccentTeal else VeloColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherStripCard(
    weather: WeatherSnapshot,
    aqiLevel: ge.veloair.app.data.AqiLevel
) {
    var show5Day by remember { mutableStateOf(false) }
    val delta = weather.tempDeltaNext3h
    val deltaColor = when {
        delta <= -2.5 -> Color(0xFF38BDF8)
        delta >= 2.5 -> Color(0xFFFA504F)
        else -> VeloColors.TextSecondary
    }
    val deltaText = when {
        delta <= -0.5 -> "↓ ${String.format("%.1f", delta)}°C (3 სთ)"
        delta >= 0.5 -> "↑ +${String.format("%.1f", delta)}°C (3 სთ)"
        else -> "სტაბილური (3 სთ)"
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = EmojiHelper.weatherEmoji(weather.weatherCode),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${String.format("%.1f", weather.temperatureC)}°C",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = VeloColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = weather.conditionKa,
                                style = MaterialTheme.typography.bodySmall,
                                color = VeloColors.TextSecondary
                            )
                        }
                        Text(
                            text = "იგრძნობა ${String.format("%.1f", weather.feelsLikeC)}°C • ქარი ${weather.windKmh.toInt()} კმ/სთ",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloColors.TextMuted
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = deltaColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = deltaText,
                            style = MaterialTheme.typography.labelSmall,
                            color = deltaColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = VeloColors.AccentBlue,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${weather.humidityPct}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloColors.TextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Synchronized Weather + Air Quality Advisory
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VeloColors.SurfaceElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = weather.syncedWeatherAirAdviceKa(aqiLevel),
                    style = MaterialTheme.typography.bodySmall,
                    color = VeloColors.AccentTeal,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }

            // 12-Hour Forecast Strip
            if (weather.hourlyNext12.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    weather.hourlyNext12.forEach { h ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VeloColors.SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (h.hourLabel == "ახლა") VeloColors.AccentTeal.copy(alpha = 0.5f) else VeloColors.Border
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = h.hourLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (h.hourLabel == "ახლა") VeloColors.AccentTeal else VeloColors.TextMuted
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = EmojiHelper.weatherEmoji(h.weatherCode),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "${String.format("%.0f", h.tempC)}°",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = VeloColors.TextPrimary
                                )
                                if (h.rainProbPct >= 15) {
                                    Text(
                                        text = "${h.rainProbPct}% წვ.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VeloColors.AccentBlue
                                    )
                                } else {
                                    Text(
                                        text = "${h.windKmh.toInt()} კმ/ს",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VeloColors.TextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Expandable 5-Day Forecast
            if (weather.dailyNext5.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { show5Day = !show5Day }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "5-დღიანი ამინდის პროგნოზი (თბილისის დროით)",
                        style = MaterialTheme.typography.labelMedium,
                        color = VeloColors.TextSecondary
                    )
                    Text(
                        text = if (show5Day) "დამალვა ▲" else "ნახვა ▼",
                        style = MaterialTheme.typography.labelMedium,
                        color = VeloColors.AccentTeal
                    )
                }

                AnimatedVisibility(visible = show5Day) {
                    Column(
                        modifier = Modifier.padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        weather.dailyNext5.forEach { d ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VeloColors.SurfaceElevated)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = d.dayLabelKa,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = VeloColors.TextPrimary
                                    )
                                    Text(
                                        text = "${d.conditionKa} • წვიმა ${d.rainProbPct}% • ქარი ${d.maxWindKmh.toInt()} კმ/სთ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VeloColors.TextMuted
                                    )
                                }
                                Text(
                                    text = "${String.format("%.0f", d.minTempC)}° / ${String.format("%.0f", d.maxTempC)}°",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = VeloColors.AccentTeal
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CyclingAdviceCard(station: StationData, mode: ActivityMode) {
    val isWalking = mode == ActivityMode.WALKING
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isWalking) Icons.Rounded.DirectionsWalk else Icons.Rounded.DirectionsBike,
                    contentDescription = null,
                    tint = VeloColors.AccentTeal,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isWalking) "ფეხით სეირნობის მრჩეველი" else "ველო-მრჩეველი გასვლისთვის",
                    style = MaterialTheme.typography.titleMedium,
                    color = VeloColors.TextPrimary
                )
            }

            if (isWalking) {
                AdviceRow(
                    icon = Icons.Rounded.AccessTime,
                    title = "საუკეთესო დრო სეირნობისთვის",
                    text = station.walking.bestWindowKa,
                    tint = VeloColors.AccentTeal
                )
                AdviceRow(
                    icon = Icons.Rounded.Speed,
                    title = "ხანგრძლივობა და ტემპი",
                    text = station.walking.durationAdviceKa,
                    tint = VeloColors.AccentBlue
                )
                AdviceRow(
                    icon = Icons.Rounded.Route,
                    title = "სად ჯობს სეირნობა",
                    text = station.walking.areaAdviceKa,
                    tint = VeloColors.AccentGreen
                )
                AdviceRow(
                    icon = Icons.Rounded.HealthAndSafety,
                    title = "სუნთქვა და სიფრთხილე",
                    text = station.walking.breathingAdviceKa,
                    tint = Color(0xFFF0E641)
                )
            } else {
                AdviceRow(
                    icon = Icons.Rounded.AccessTime,
                    title = "საუკეთესო დრო გასვლისთვის",
                    text = station.cycling.bestWindowKa,
                    tint = VeloColors.AccentTeal
                )
                AdviceRow(
                    icon = Icons.Rounded.Speed,
                    title = "ტემპი და დატვირთვა",
                    text = station.cycling.intensityAdviceKa,
                    tint = VeloColors.AccentBlue
                )
                AdviceRow(
                    icon = Icons.Rounded.Route,
                    title = "მარშრუტის რეკომენდაცია",
                    text = station.cycling.routeAdviceKa,
                    tint = VeloColors.AccentGreen
                )
                AdviceRow(
                    icon = Icons.Rounded.HealthAndSafety,
                    title = "დაცვა და ეკიპირება",
                    text = station.cycling.protectionAdviceKa,
                    tint = Color(0xFFF0E641)
                )
            }
        }
    }
}

@Composable
private fun PollutedHotspotsCard(
    hotspots: List<StationData>,
    cityScope: String,
    onStationClick: (StationData) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        border = BorderStroke(1.dp, Color(0xFFFA504F).copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = Color(0xFFFA504F),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "ყველაზე დაბინძურებული უბნები ახლა",
                        style = MaterialTheme.typography.titleSmall,
                        color = VeloColors.TextPrimary
                    )
                    Text(
                        text = if (cityScope == "ყველა") "საქართველოს მასშტაბით — მოერიდეთ ხანგრძლივ სეირნობას"
                        else "$cityScope — მოერიდეთ ამ ქუჩებზე ხანგრძლივ სეირნობას",
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloColors.TextSecondary
                    )
                }
            }

            hotspots.forEach { st ->
                val dom = st.cycling.dominantPollutant
                val domVal = dom?.let { st.pollutants[it]?.latestValue }
                Surface(
                    onClick = { onStationClick(st) },
                    shape = RoundedCornerShape(12.dp),
                    color = VeloColors.SurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(st.overallLevel.color)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = st.displayName(),
                                style = MaterialTheme.typography.labelLarge,
                                color = VeloColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(st.cityKa)
                                    if (dom != null && domVal != null) {
                                        append(" • მთავარი: ${dom.symbol} (${String.format("%.1f", domVal)} ${dom.unitKa})")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = st.overallLevel.color.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = st.overallLevel.shortKa,
                                style = MaterialTheme.typography.labelSmall,
                                color = st.overallLevel.color,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdviceRow(
    icon: ImageVector,
    title: String,
    text: String,
    tint: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = tint.copy(alpha = 0.14f),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = VeloColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = VeloColors.TextSecondary
            )
        }
    }
}

@Composable
private fun PollutantMetricCard(
    type: PollutantType,
    reading: PollutantReading?,
    isExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val level = reading?.level ?: ge.veloair.app.data.AqiLevel.NO_DATA
    val value = reading?.latestValue
    val progress = if (value != null) (value / type.scaleMax).toFloat().coerceIn(0.03f, 1f) else 0f

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        border = BorderStroke(1.dp, if (isExpanded) level.color else VeloColors.Border),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = type.symbol,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = VeloColors.TextPrimary
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = level.color.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = level.shortKa,
                        style = MaterialTheme.typography.labelSmall,
                        color = level.color,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = if (value != null) String.format("%.1f", value) else "—",
                    style = MaterialTheme.typography.headlineMedium,
                    color = VeloColors.TextPrimary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = type.unitKa,
                    style = MaterialTheme.typography.labelSmall,
                    color = VeloColors.TextMuted,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = level.color,
                trackColor = Color.White.copy(alpha = 0.08f)
            )

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    HorizontalDivider(color = VeloColors.Border)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = type.nameKa,
                        style = MaterialTheme.typography.labelMedium,
                        color = VeloColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = type.descriptionKa,
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.Air,
                            contentDescription = null,
                            tint = VeloColors.AccentTeal,
                            modifier = Modifier.size(14.dp).padding(top = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = type.cyclingImpactKa,
                            style = MaterialTheme.typography.bodySmall,
                            color = VeloColors.AccentTeal
                        )
                    }
                }
            }
        }
    }
}
