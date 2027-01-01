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
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Terrain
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
import ge.veloair.app.data.AqiLevel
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

private enum class HomeSection(val labelKa: String) {
    OVERVIEW("მიმოხილვა"),
    WEATHER_ADVICE("ამინდი და რჩევა"),
    AREAS("უბნები")
}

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
    var activeSection by remember { mutableStateOf(HomeSection.OVERVIEW) }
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact Station Strip (only when city has multiple official stations)
            if (state.filteredStations.size > 1) {
                item(key = "station_strip") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.filteredStations, key = { it.code }) { st ->
                            val isSelected = st.code == station?.code
                            Surface(
                                onClick = { onSelectStation(st) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) VeloColors.SurfaceElevated else VeloColors.Surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) st.overallLevel.color.copy(alpha = 0.8f) else VeloColors.Border
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(st.overallLevel.color)
                                    )
                                    Text(
                                        text = st.displayName(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) VeloColors.TextPrimary else VeloColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(132.dp)
                                    )
                                    Text(
                                        text = "${st.cycling.score}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = st.overallLevel.color
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (station != null) {
                // Unified Flagship Hero Card (Mode Toggle + Score + Inline Weather)
                item(key = "hero_card") {
                    UnifiedHeroCard(
                        station = station,
                        weather = state.weather,
                        mode = state.activityMode,
                        isFavorite = station.code in state.userProfile.favoriteStationCodes,
                        isSensitiveProfile = state.userProfile.sensitivity == SensitivityProfile.SENSITIVE,
                        onSelectMode = onSelectMode,
                        onToggleFavorite = { onToggleFavorite(station.code) },
                        onOpenDetails = { onOpenDetails(station) }
                    )
                }

                // Clean 3-Section Switcher (eliminates vertical clutter!)
                item(key = "section_tabs") {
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
                            HomeSection.entries.forEach { sec ->
                                val selected = activeSection == sec
                                Surface(
                                    onClick = { activeSection = sec },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) VeloColors.AccentTeal.copy(alpha = 0.2f) else Color.Transparent,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = sec.labelKa,
                                            style = MaterialTheme.typography.labelMedium,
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

                when (activeSection) {
                    HomeSection.OVERVIEW -> {
                        // Compact Live Crowd & Activity Bar
                        state.crowdSummary?.let { crowd ->
                            item(key = "crowd_bar") {
                                LiveCrowdRadarCard(
                                    crowd = crowd,
                                    userActivity = state.liveUserActivity,
                                    onSelectActivity = onSetLiveActivity
                                )
                            }
                        }

                        // Pollutants Grid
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

                        // 48-hour Trend Chart
                        item(key = "trend_48h") {
                            Card(
                                shape = RoundedCornerShape(20.dp),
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
                                                style = MaterialTheme.typography.titleSmall,
                                                color = VeloColors.TextPrimary
                                            )
                                            Text(
                                                text = "თბილისის დროით (UTC+4)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VeloColors.TextMuted
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onOpenDetails(station) },
                                            border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.5f)),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Analytics,
                                                contentDescription = null,
                                                tint = VeloColors.AccentTeal,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("30/365 დღე", style = MaterialTheme.typography.labelSmall, color = VeloColors.AccentTeal)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        station.pollutants.keys.forEach { pType ->
                                            val selected = chartPollutant == pType
                                            FilterChip(
                                                selected = selected,
                                                onClick = { chartPollutant = pType },
                                                label = { Text(pType.symbol, style = MaterialTheme.typography.labelSmall) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = VeloColors.AccentTeal.copy(alpha = 0.2f),
                                                    selectedLabelColor = VeloColors.AccentTeal,
                                                    containerColor = VeloColors.SurfaceElevated,
                                                    labelColor = VeloColors.TextSecondary
                                                )
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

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

                    HomeSection.WEATHER_ADVICE -> {
                        state.weather?.let { w ->
                            item(key = "weather_full") {
                                WeatherForecastCard(weather = w, aqiLevel = station.overallLevel)
                            }
                        }
                        item(key = "activity_advice") {
                            CyclingAdviceCard(station = station, mode = state.activityMode)
                        }
                    }

                    HomeSection.AREAS -> {
                        if (state.mostPollutedNow.isNotEmpty()) {
                            item(key = "polluted_areas") {
                                PollutedHotspotsCard(
                                    hotspots = state.mostPollutedNow,
                                    cityScope = state.selectedCity,
                                    onStationClick = onOpenDetails
                                )
                            }
                        }

                        item(key = "lisi_preview") {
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
                                            text = "აღმართები და სასეირნო პარკები",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = VeloColors.TextPrimary
                                        )
                                        Text(
                                            text = if (lisiEst != null) {
                                                "ლისის აღმართი (6.6% • +205 მ): ~${lisiEst.cycling.score}/100"
                                            } else {
                                                "ლისი, კუს ტბა, მთაწმინდა, ვაკის პარკი..."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = VeloColors.TextSecondary
                                        )
                                    }
                                    Text("ყველა →", style = MaterialTheme.typography.labelLarge, color = VeloColors.AccentTeal)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnifiedHeroCard(
    station: StationData,
    weather: WeatherSnapshot?,
    mode: ActivityMode,
    isFavorite: Boolean,
    isSensitiveProfile: Boolean,
    onSelectMode: (ActivityMode) -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenDetails: () -> Unit
) {
    val accent = station.overallLevel.color
    val isWalking = mode == ActivityMode.WALKING
    val displayScore = if (isWalking) station.walking.score else station.cycling.score
    val displayVerdict = if (isWalking) station.walking.verdictKa else station.cycling.verdictKa
    val displaySummary = if (isWalking) station.walking.summaryKa else station.cycling.summaryKa
    val scoreLabel = if (isWalking) "ჰაერის ქულა" else "ჰაერის ქულა"
    val nowRecommendedKa = when {
        displayScore >= 80 -> if (isWalking) {
            "ახლა რეკომენდებულია: 🚶 თავისუფალი სეირნობა (60+ წთ) • 🚲 ველო-გასვლაც იდეალურია"
        } else {
            "ახლა რეკომენდებულია: 🚲 ინტენსიური ველო-გასვლა და აღმართები • 🚶 სეირნობაც იდეალურია"
        }
        displayScore >= 65 -> if (isWalking) {
            "ახლა რეკომენდებულია: 🚶 სასიამოვნო სეირნობა პარკებსა და მშვიდ ქუჩებში"
        } else {
            "ახლა რეკომენდებულია: 🚲 კარგი ველო-გასვლა — უპირატესობა პარკებსა და ველობილიკებს"
        }
        displayScore >= 45 -> if (isWalking) {
            "ახლა რეკომენდებულია: 🌳 მოკლე სეირნობა პარკში (30 წთ) — მოერიდე მთავარ გამზირებს"
        } else {
            "ახლა რეკომენდებულია: 🚲 მშვიდი ტემპი (დაბალი პულსი) — მოერიდე საცობებსა და გამზირებს"
        }
        displayScore >= 25 -> "ახლა რეკომენდებულია: 😷 შეამცირე გარეთ ყოფნა — გადადე ინტენსიური ვარჯიში"
        displayScore > 0 -> "ახლა რეკომენდებულია: 🏠 დარჩი დახურულ სივრცეში — მოერიდე გარეთ აქტივობას"
        else -> "მიმდინარეობს ჰაერის მონაცემების განახლება..."
    }
    val moodEmoji = EmojiHelper.aqiMoodEmoji(station.overallLevel, isWalking)

    var emojiPopped by remember { mutableStateOf(false) }
    var showEmojiReaction by remember(station.code) { mutableStateOf(false) }
    val emojiScale by animateFloatAsState(
        targetValue = if (emojiPopped) 1.25f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        finishedListener = { emojiPopped = false },
        label = "emoji_bounce"
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(accent.copy(alpha = 0.14f), VeloColors.Surface)
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Integrated Mode Switcher + Favorite + AQI Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = VeloColors.Background.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, VeloColors.Border)
                    ) {
                        Row(modifier = Modifier.padding(3.dp)) {
                            ActivityMode.entries.forEach { m ->
                                val sel = mode == m
                                Surface(
                                    onClick = { onSelectMode(m) },
                                    shape = RoundedCornerShape(50),
                                    color = if (sel) VeloColors.AccentTeal.copy(alpha = 0.22f) else Color.Transparent
                                ) {
                                    Text(
                                        text = if (m == ActivityMode.CYCLING) "🚲 ველო" else "🚶 სეირნობა",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (sel) VeloColors.AccentTeal else VeloColors.TextSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (station.code != "EST" && station.code != "GPS") {
                            IconButton(
                                onClick = onToggleFavorite,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = "რჩეული",
                                    tint = if (isFavorite) Color(0xFFF0E641) else VeloColors.TextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Surface(shape = RoundedCornerShape(50), color = accent) {
                            Text(
                                text = station.overallLevel.labelKa,
                                style = MaterialTheme.typography.labelSmall,
                                color = station.overallLevel.onColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Location line
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = station.displayName(),
                        style = MaterialTheme.typography.titleSmall,
                        color = VeloColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Score Ring + Verdict + Bouncy Emoji
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CyclingScoreGauge(
                        score = displayScore,
                        accentColor = accent,
                        size = 110.dp,
                        label = scoreLabel
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = displayVerdict,
                                style = MaterialTheme.typography.titleMedium,
                                color = VeloColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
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
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = displaySummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = VeloColors.TextSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        AnimatedVisibility(visible = showEmojiReaction) {
                            Text(
                                text = EmojiHelper.aqiTapReactionKa(station.overallLevel),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        if (isSensitiveProfile) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "მგრძნობიარე პროფილი: ${station.overallLevel.sensitiveAdviceKa}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF0E641)
                            )
                        }
                    }
                }

                // Prominent "Recommended Right Now" Callout Box (visible immediately on launch!)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = nowRecommendedKa,
                        style = MaterialTheme.typography.labelMedium,
                        color = VeloColors.TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }

                // Compact Inline Weather & Last Updated Footer
                HorizontalDivider(color = VeloColors.Border)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (weather != null) {
                        Text(
                            text = "${EmojiHelper.weatherEmoji(weather.weatherCode)} ${String.format("%.0f", weather.temperatureC)}°C • ქარი ${weather.windKmh.toInt()} კმ/სთ • 💧${weather.humidityPct}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloColors.TextPrimary
                        )
                    } else {
                        Text(
                            text = station.lastUpdated.formatGeorgiaTime(),
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloColors.TextMuted
                        )
                    }
                    Text(
                        text = "სტატისტიკა →",
                        style = MaterialTheme.typography.labelMedium,
                        color = VeloColors.AccentTeal,
                        modifier = Modifier.clickable(onClick = onOpenDetails)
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
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${crowd.level.emoji} ${crowd.descriptionKa}",
                    style = MaterialTheme.typography.labelMedium,
                    color = VeloColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (crowd.isLiveConnected) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = VeloColors.AccentTeal.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "⚡ LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloColors.AccentTeal,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    LiveUserActivity.CYCLING,
                    LiveUserActivity.WALKING,
                    LiveUserActivity.NONE
                ).forEach { act ->
                    val selected = userActivity == act
                    Surface(
                        onClick = { onSelectActivity(act) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) VeloColors.AccentTeal.copy(alpha = 0.2f) else VeloColors.SurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) VeloColors.AccentTeal else VeloColors.Border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (act == LiveUserActivity.NONE) "⏸️ გაჩერება" else "${act.emoji} ${act.labelKa.removeSuffix(" ახლა")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) VeloColors.AccentTeal else VeloColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherForecastCard(
    weather: WeatherSnapshot,
    aqiLevel: AqiLevel
) {
    var show5Day by remember { mutableStateOf(true) }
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
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        Text(
                            text = "${String.format("%.1f", weather.temperatureC)}°C • ${weather.conditionKa}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = VeloColors.TextPrimary
                        )
                        Text(
                            text = "იგრძნობა ${String.format("%.1f", weather.feelsLikeC)}°C • ქარი ${weather.windKmh.toInt()} კმ/სთ",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloColors.TextMuted
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Surface(shape = RoundedCornerShape(8.dp), color = deltaColor.copy(alpha = 0.16f)) {
                        Text(
                            text = deltaText,
                            style = MaterialTheme.typography.labelSmall,
                            color = deltaColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = VeloColors.AccentBlue, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("${weather.humidityPct}%", style = MaterialTheme.typography.labelSmall, color = VeloColors.TextMuted)
                    }
                }
            }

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

            if (weather.hourlyNext12.isNotEmpty()) {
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
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(h.hourLabel, style = MaterialTheme.typography.labelSmall, color = if (h.hourLabel == "ახლა") VeloColors.AccentTeal else VeloColors.TextMuted)
                                Text(EmojiHelper.weatherEmoji(h.weatherCode), style = MaterialTheme.typography.bodyMedium)
                                Text("${String.format("%.0f", h.tempC)}°", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = VeloColors.TextPrimary)
                                Text(
                                    text = if (h.rainProbPct >= 15) "${h.rainProbPct}% წვ." else "${h.windKmh.toInt()} კმ/ს",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (h.rainProbPct >= 15) VeloColors.AccentBlue else VeloColors.TextMuted
                                )
                            }
                        }
                    }
                }
            }

            if (weather.dailyNext5.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { show5Day = !show5Day },
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("5-დღიანი პროგნოზი", style = MaterialTheme.typography.labelMedium, color = VeloColors.TextSecondary)
                    Text(if (show5Day) "დამალვა ▲" else "ნახვა ▼", style = MaterialTheme.typography.labelMedium, color = VeloColors.AccentTeal)
                }
                AnimatedVisibility(visible = show5Day) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    Text(d.dayLabelKa, style = MaterialTheme.typography.labelLarge, color = VeloColors.TextPrimary)
                                    Text("${d.conditionKa} • წვიმა ${d.rainProbPct}% • ქარი ${d.maxWindKmh.toInt()} კმ/სთ", style = MaterialTheme.typography.labelSmall, color = VeloColors.TextMuted)
                                }
                                Text("${String.format("%.0f", d.minTempC)}° / ${String.format("%.0f", d.maxTempC)}°", style = MaterialTheme.typography.labelLarge, color = VeloColors.AccentTeal)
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
        shape = RoundedCornerShape(20.dp),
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
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isWalking) "ფეხით სეირნობის მრჩეველი" else "ველო-მრჩეველი",
                    style = MaterialTheme.typography.titleSmall,
                    color = VeloColors.TextPrimary
                )
            }

            if (isWalking) {
                AdviceRow(Icons.Rounded.AccessTime, "საუკეთესო დრო", station.walking.bestWindowKa, VeloColors.AccentTeal)
                AdviceRow(Icons.Rounded.Speed, "ხანგრძლივობა და ტემპი", station.walking.durationAdviceKa, VeloColors.AccentBlue)
                AdviceRow(Icons.Rounded.Route, "სად ჯობს სეირნობა", station.walking.areaAdviceKa, VeloColors.AccentGreen)
                AdviceRow(Icons.Rounded.HealthAndSafety, "სუნთქვა და სიფრთხილე", station.walking.breathingAdviceKa, Color(0xFFF0E641))
            } else {
                AdviceRow(Icons.Rounded.AccessTime, "საუკეთესო დრო", station.cycling.bestWindowKa, VeloColors.AccentTeal)
                AdviceRow(Icons.Rounded.Speed, "ტემპი და დატვირთვა", station.cycling.intensityAdviceKa, VeloColors.AccentBlue)
                AdviceRow(Icons.Rounded.Route, "მარშრუტი", station.cycling.routeAdviceKa, VeloColors.AccentGreen)
                AdviceRow(Icons.Rounded.HealthAndSafety, "დაცვა და ეკიპირება", station.cycling.protectionAdviceKa, Color(0xFFF0E641))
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
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color(0xFFFA504F), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("ყველაზე დაბინძურებული უბნები ახლა", style = MaterialTheme.typography.titleSmall, color = VeloColors.TextPrimary)
                    Text("დააჭირეთ სადგურს სრული სტატისტიკისთვის", style = MaterialTheme.typography.labelSmall, color = VeloColors.TextSecondary)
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
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(st.overallLevel.color))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(st.displayName(), style = MaterialTheme.typography.labelLarge, color = VeloColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = buildString {
                                    append(st.cityKa)
                                    if (dom != null && domVal != null) {
                                        append(" • ${dom.symbol}: ${String.format("%.1f", domVal)} ${dom.unitKa}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(shape = RoundedCornerShape(50), color = st.overallLevel.color.copy(alpha = 0.2f)) {
                            Text(st.overallLevel.shortKa, style = MaterialTheme.typography.labelSmall, color = st.overallLevel.color, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdviceRow(icon: ImageVector, title: String, text: String, tint: Color) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Surface(shape = RoundedCornerShape(10.dp), color = tint.copy(alpha = 0.14f), modifier = Modifier.size(32.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = VeloColors.TextPrimary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text, style = MaterialTheme.typography.bodySmall, color = VeloColors.TextSecondary)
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
    val level = reading?.level ?: AqiLevel.NO_DATA
    val value = reading?.latestValue
    val progress = if (value != null) (value / type.scaleMax).toFloat().coerceIn(0.03f, 1f) else 0f

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        border = BorderStroke(1.dp, if (isExpanded) level.color else VeloColors.Border),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(type.symbol, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = VeloColors.TextPrimary)
                Surface(shape = RoundedCornerShape(50), color = level.color.copy(alpha = 0.2f)) {
                    Text(level.shortKa, style = MaterialTheme.typography.labelSmall, color = level.color, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(if (value != null) String.format("%.1f", value) else "—", style = MaterialTheme.typography.headlineSmall, color = VeloColors.TextPrimary)
                Spacer(modifier = Modifier.width(4.dp))
                Text(type.unitKa, style = MaterialTheme.typography.labelSmall, color = VeloColors.TextMuted, modifier = Modifier.padding(bottom = 2.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                color = level.color,
                trackColor = Color.White.copy(alpha = 0.08f)
            )
            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    HorizontalDivider(color = VeloColors.Border)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(type.descriptionKa, style = MaterialTheme.typography.bodySmall, color = VeloColors.TextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Air, contentDescription = null, tint = VeloColors.AccentTeal, modifier = Modifier.size(13.dp).padding(top = 2.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(type.cyclingImpactKa, style = MaterialTheme.typography.bodySmall, color = VeloColors.AccentTeal)
                    }
                }
            }
        }
    }
}
