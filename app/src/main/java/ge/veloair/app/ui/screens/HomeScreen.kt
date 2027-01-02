package ge.veloair.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ge.veloair.app.data.AqiLevel
import ge.veloair.app.data.ChangeAlert
import ge.veloair.app.data.CyclingAdvisor
import ge.veloair.app.data.EmojiHelper
import ge.veloair.app.data.LiveCrowdSummary
import ge.veloair.app.data.LiveUserActivity
import ge.veloair.app.data.PollutantReading
import ge.veloair.app.data.PollutantType
import ge.veloair.app.data.RecTone
import ge.veloair.app.data.StationData
import ge.veloair.app.data.UserContextAdvisor
import ge.veloair.app.data.UserContextMode
import ge.veloair.app.data.WeatherSnapshot
import ge.veloair.app.data.formatGeorgiaTime
import ge.veloair.app.ui.ActivityMode
import ge.veloair.app.ui.AirUiState
import ge.veloair.app.ui.components.Animated3DMascotBadge
import ge.veloair.app.ui.components.AtmosphereMode
import ge.veloair.app.ui.components.AtmosphericBackdropAnimation
import ge.veloair.app.ui.components.resolveLiveAtmosphere
import ge.veloair.app.ui.theme.VeloColors
import kotlinx.coroutines.flow.StateFlow

private fun airVisualBannerColor(level: AqiLevel): Color = when (level) {
    AqiLevel.GOOD -> Color(0xFF10B981)
    AqiLevel.FAIR -> Color(0xFF65A30D)
    AqiLevel.MODERATE -> Color(0xFFF59E0B)
    AqiLevel.POOR -> Color(0xFFF97316)
    AqiLevel.VERY_POOR -> Color(0xFFDC2626)
    AqiLevel.NO_DATA -> Color(0xFF64748B)
}

private fun premiumHeroGradient(level: AqiLevel): Brush = when (level) {
    AqiLevel.GOOD -> Brush.linearGradient(listOf(Color(0xFF047857), Color(0xFF0D9488), Color(0xFF10B981)))
    AqiLevel.FAIR -> Brush.linearGradient(listOf(Color(0xFF15803D), Color(0xFF4D7C0F), Color(0xFF65A30D)))
    AqiLevel.MODERATE -> Brush.linearGradient(listOf(Color(0xFFB45309), Color(0xFFD97706), Color(0xFFF59E0B)))
    AqiLevel.POOR -> Brush.linearGradient(listOf(Color(0xFFC2410C), Color(0xFFEA580C), Color(0xFFF97316)))
    AqiLevel.VERY_POOR -> Brush.linearGradient(listOf(Color(0xFF991B1B), Color(0xFFDC2626), Color(0xFFEF4444)))
    AqiLevel.NO_DATA -> Brush.linearGradient(listOf(Color(0xFF334155), Color(0xFF475569), Color(0xFF64748B)))
}

@Composable
fun HomeScreen(
    state: AirUiState,
    liveClockFlow: StateFlow<String>,
    onSelectCity: (String) -> Unit,
    onSelectStation: (StationData) -> Unit,
    onSelectMode: (ActivityMode) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSetLiveActivity: (LiveUserActivity) -> Unit,
    onOpenDetails: (StationData) -> Unit,
    onOpenClimbs: () -> Unit,
    onOpenContextPicker: () -> Unit,
    onDismissScorePopup: () -> Unit,
    onRefreshMyLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val station = state.selectedStation
    var expandedPollutant by remember { mutableStateOf<PollutantType?>(null) }
    var show5Day by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val pollutantCols = if (maxWidth >= 600.dp) 3 else 2

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Compact station pills (only when city has multiple official stations)
            if (state.filteredStations.size > 1) {
                item(key = "stations_row") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.filteredStations, key = { it.code }) { st ->
                            val selected = st.code == station?.code
                            val c = airVisualBannerColor(st.overallLevel)
                            Surface(
                                onClick = { onSelectStation(st) },
                                shape = RoundedCornerShape(50),
                                color = if (selected) c.copy(alpha = 0.14f) else VeloColors.Surface,
                                border = BorderStroke(1.dp, if (selected) c else VeloColors.Border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(c))
                                    Text(
                                        text = st.displayName(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VeloColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(120.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (station != null) {
                // 1. ICONIC AIRVISUAL HERO CARD (Bold AQI Header + 3D Mascot + 24h Scores + Weather Footer)
                item(key = "av_hero") {
                    AirVisualHeroCard(
                        station = station,
                        weather = state.weather,
                        userContextMode = state.userContextMode,
                        recentScorePopup = state.recentScorePopup,
                        liveClockFlow = liveClockFlow,
                        isFavorite = station.code in state.userProfile.favoriteStationCodes,
                        onToggleFavorite = { onToggleFavorite(station.code) },
                        onOpenDetails = { onOpenDetails(station) },
                        onOpenContextPicker = onOpenContextPicker,
                        onDismissScorePopup = onDismissScorePopup,
                        onRefreshMyLocation = onRefreshMyLocation
                    )
                }

                // 2. CONTEXT-AWARE 2x2 RECOMMENDATIONS GRID (Instant clarity!)
                item(key = "av_recs") {
                    AirVisualRecommendationsCard(
                        station = station,
                        weather = state.weather,
                        userContextMode = state.userContextMode,
                        onOpenContextPicker = onOpenContextPicker,
                        onOpenClimbs = onOpenClimbs
                    )
                }

                // 3. HOURLY + 5-DAY WEATHER FORECAST CARD
                state.weather?.let { w ->
                    item(key = "av_weather") {
                        AirVisualForecastCard(
                            weather = w,
                            aqiLevel = station.overallLevel,
                            show5Day = show5Day,
                            onToggle5Day = { show5Day = !show5Day }
                        )
                    }
                }

                // 4. COMPACT LIVE CROWD BAR
                state.crowdSummary?.let { crowd ->
                    item(key = "av_crowd") {
                        AirVisualCrowdCard(
                            crowd = crowd,
                            userActivity = state.liveUserActivity,
                            onSelectActivity = onSetLiveActivity
                        )
                    }
                }

                // 5. CLEAN POLLUTANTS CARD
                item(key = "av_pollutants_title") {
                    Text(
                        text = "დამაბინძურებლები",
                        style = MaterialTheme.typography.titleMedium,
                        color = VeloColors.TextPrimary
                    )
                }

                val orderedTypes = PollutantType.entries.filter { station.pollutants.containsKey(it) }
                    .ifEmpty { PollutantType.entries }
                val rows = orderedTypes.chunked(pollutantCols)
                items(rows) { chunk ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        chunk.forEach { pType ->
                            PollutantTile(
                                type = pType,
                                reading = station.pollutants[pType],
                                isExpanded = expandedPollutant == pType,
                                onClick = {
                                    expandedPollutant = if (expandedPollutant == pType) null else pType
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(pollutantCols - chunk.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }

                // 6. POLLUTED NEIGHBORHOODS RIGHT NOW
                if (state.mostPollutedNow.isNotEmpty()) {
                    item(key = "av_hotspots") {
                        AirVisualHotspotsCard(
                            hotspots = state.mostPollutedNow,
                            onStationClick = onOpenDetails
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AirVisualHeroCard(
    station: StationData,
    weather: WeatherSnapshot?,
    userContextMode: UserContextMode,
    recentScorePopup: ChangeAlert?,
    liveClockFlow: StateFlow<String>,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenDetails: () -> Unit,
    onOpenContextPicker: () -> Unit,
    onDismissScorePopup: () -> Unit,
    onRefreshMyLocation: () -> Unit
) {
    val heroBrush = premiumHeroGradient(station.overallLevel)
    val score = station.cycling.score
    val contextAdvice = remember(userContextMode, station.code, station.overallLevel, station.cycling.score, weather?.temperatureC, weather?.rainNext3hMm, weather?.windKmh) {
        UserContextAdvisor.buildAdvice(userContextMode, station, weather)
    }
    val pm25 = station.pollutants[PollutantType.PM25]?.latestValue
    val mainPollutantText = if (pm25 != null) {
        "PM2.5 • ${String.format("%.1f", pm25)} მკგ/მ³"
    } else {
        val dom = station.cycling.dominantPollutant
        val v = dom?.let { station.pollutants[it]?.latestValue }
        if (dom != null && v != null) "${dom.symbol} • ${String.format("%.1f", v)} ${dom.unitKa}" else "ცოცხალი მონაცემები"
    }
    val livePulse = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by livePulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    var animOverride by remember { mutableStateOf(AtmosphereMode.AUTO) }
    val activeAtmosphere = if (animOverride == AtmosphereMode.AUTO) {
        resolveLiveAtmosphere(weather, station.overallLevel)
    } else {
        animOverride
    }
    val isStorm = (weather?.weatherCode ?: 0) in 95..99

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(1.dp, VeloColors.Border.copy(alpha = 0.9f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // PREMIUM LUMINOUS GRADIENT HERO BANNER WITH LIVE WEATHER & AIR ANIMATIONS
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(heroBrush)
            ) {
                AtmosphericBackdropAnimation(
                    mode = activeAtmosphere,
                    windKmh = weather?.windKmh ?: 12.0,
                    isStorm = isStorm,
                    modifier = Modifier.matchParentSize()
                )

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onRefreshMyLocation,
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (station.code == "GPS") Icons.Rounded.MyLocation else Icons.Rounded.LocationOn,
                                    contentDescription = "ჩემი ლოკაცია",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = station.displayName(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.20f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .alpha(pulseAlpha)
                                        .clip(CircleShape)
                                        .background(Color(0xFFA7F3D0))
                                )
                                LiveClockText(
                                    liveClockFlow = liveClockFlow,
                                    fallbackText = station.lastUpdated.formatGeorgiaTime()
                                )
                            }
                        }

                        if (station.code != "EST" && station.code != "GPS") {
                            IconButton(
                                onClick = onToggleFavorite,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = "რჩეული",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (score > 0) "$score" else "--",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 40.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )
                                Text(
                                    text = "ჰაერის ქულა",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = station.overallLevel.labelKa,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = mainPollutantText,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Surface(
                                onClick = {
                                    val cycle = listOf(
                                        AtmosphereMode.AUTO,
                                        AtmosphereMode.RAIN,
                                        AtmosphereMode.WIND,
                                        AtmosphereMode.BAD_AIR,
                                        AtmosphereMode.SNOW,
                                        AtmosphereMode.CLEAR_FRESH
                                    )
                                    val nextIdx = (cycle.indexOf(animOverride) + 1) % cycle.size
                                    animOverride = cycle[nextIdx]
                                },
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.18f),
                                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.28f))
                            ) {
                                Text(
                                    text = activeAtmosphere.labelKa + if (animOverride == AtmosphereMode.AUTO) " • ავტო" else " • ეფექტი",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Animated3DMascotBadge(
                            mode = userContextMode,
                            level = station.overallLevel,
                            mascotEmoji = contextAdvice.mascotEmoji,
                            accentHex = contextAdvice.mascotAccentHex,
                            onClick = onOpenContextPicker
                        )
                    }

                    AnimatedVisibility(visible = recentScorePopup != null) {
                        val pop = recentScorePopup
                        if (pop != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.48f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(text = pop.emoji, fontSize = 20.sp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        val prev = pop.prevScore
                                        val cur = pop.score ?: score
                                        val badge = if (prev != null && prev > 0 && prev != cur) "$prev → $cur ქულა" else "$cur/100 ქულა"
                                        Text(
                                            text = "ახალი რეკომენდაცია • $badge",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = pop.adviceKa,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.95f)
                                        )
                                    }
                                    IconButton(
                                        onClick = onDismissScorePopup,
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "დახურვა",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HeroHourlyScoresAndGuide(station = station)
                }
            }

            // PREMIUM WEATHER & ANALYTICS FOOTER STRIP
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VeloColors.Surface)
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (weather != null) {
                    Text(
                        text = "${EmojiHelper.weatherEmoji(weather.weatherCode)} ${String.format("%.0f", weather.temperatureC)}°C",
                        style = MaterialTheme.typography.titleSmall,
                        color = VeloColors.TextPrimary
                    )
                    Text(
                        text = "💨 ${weather.windKmh.toInt()} კმ/სთ",
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloColors.TextSecondary
                    )
                    Text(
                        text = "💧 ${weather.humidityPct}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloColors.TextSecondary
                    )
                } else {
                    Text(
                        text = "ამინდი იტვირთება...",
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloColors.TextMuted
                    )
                }

                Surface(
                    onClick = onOpenDetails,
                    shape = RoundedCornerShape(50),
                    color = VeloColors.AccentTeal.copy(alpha = 0.10f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Analytics,
                            contentDescription = null,
                            tint = VeloColors.AccentTeal,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "გრაფიკი",
                            style = MaterialTheme.typography.labelMedium,
                            color = VeloColors.AccentTeal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroHourlyScoresAndGuide(station: StationData) {
    val hourlyScores = remember(station.code, station.lastUpdated, station.cycling.score) {
        CyclingAdvisor.computeHourlyScores24h(station.pollutants, station.cycling.score)
    }
    val scrollState = rememberScrollState()
    LaunchedEffect(hourlyScores.size, station.code) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    fun dotColor(score: Int): Color = when {
        score >= 80 -> Color(0xFF6EE7B7)
        score >= 65 -> Color(0xFFBEF264)
        score >= 45 -> Color(0xFFFDE047)
        else -> Color(0xFFFCA5A5)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Black.copy(alpha = 0.18f),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "24 სთ-ის ქულები",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.92f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF6EE7B7))
                        )
                        Text(
                            text = "✓ სეირნობა: 65+",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White
                        )
                    }
                }
            }

            if (hourlyScores.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    hourlyScores.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = if (item.isNow) Color.White.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.10f),
                            border = if (item.isNow) BorderStroke(0.9.dp, Color.White.copy(alpha = 0.72f)) else null
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(min = 42.dp)
                                    .padding(horizontal = 7.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = item.hourLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1
                                )
                                Text(
                                    text = "${item.score}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(dotColor(item.score))
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScoreScaleLegendItem(color = Color(0xFF6EE7B7), label = "80+ იდეალ.")
                ScoreScaleLegendItem(color = Color(0xFFBEF264), label = "65+ კარგი")
                ScoreScaleLegendItem(color = Color(0xFFFDE047), label = "45–64 მშვიდი")
                ScoreScaleLegendItem(color = Color(0xFFFCA5A5), label = "<45 მოერიდ.")
            }
        }
    }
}

@Composable
private fun ScoreScaleLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = Color.White.copy(alpha = 0.90f),
            maxLines = 1
        )
    }
}

@Composable
private fun LiveClockText(
    liveClockFlow: StateFlow<String>,
    fallbackText: String
) {
    val liveClockKa by liveClockFlow.collectAsStateWithLifecycle()
    Text(
        text = if (liveClockKa.isNotBlank()) "LIVE $liveClockKa" else fallbackText,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White
    )
}

@Composable
private fun AirVisualRecommendationsCard(
    station: StationData,
    weather: WeatherSnapshot?,
    userContextMode: UserContextMode,
    onOpenContextPicker: () -> Unit,
    onOpenClimbs: () -> Unit
) {
    val advice = remember(userContextMode, station.code, station.overallLevel, station.cycling.score, station.walking.score, weather?.temperatureC, weather?.rainNext3hMm, weather?.windKmh) {
        UserContextAdvisor.buildAdvice(userContextMode, station, weather)
    }

    fun toneColor(tone: RecTone): Color = when (tone) {
        RecTone.GOOD -> Color(0xFF10B981)
        RecTone.CAUTION -> Color(0xFFF59E0B)
        RecTone.WARN -> Color(0xFFEF4444)
        RecTone.INFO -> Color(0xFF0EA5E9)
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onOpenContextPicker,
                    shape = RoundedCornerShape(50),
                    color = Color(advice.mascotAccentHex).copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color(advice.mascotAccentHex).copy(alpha = 0.30f))
                ) {
                    Text(
                        text = "${userContextMode.emoji} ${userContextMode.shortKa} ▾",
                        style = MaterialTheme.typography.labelLarge,
                        color = VeloColors.TextPrimary,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    onClick = onOpenClimbs,
                    shape = RoundedCornerShape(50),
                    color = VeloColors.AccentTeal.copy(alpha = 0.10f)
                ) {
                    Text(
                        text = "აღმართები →",
                        style = MaterialTheme.typography.labelMedium,
                        color = VeloColors.AccentTeal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = advice.headlineKa,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = VeloColors.TextPrimary
                )
                Text(
                    text = advice.summaryKa,
                    style = MaterialTheme.typography.bodySmall,
                    color = VeloColors.TextSecondary
                )
            }

            val firstRow = advice.tiles.take(2)
            val secondRow = advice.tiles.drop(2).take(2)
            if (firstRow.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    firstRow.forEach { t ->
                        RecMiniTile(t.emoji, t.title, t.value, toneColor(t.tone), Modifier.weight(1f))
                    }
                    repeat(2 - firstRow.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
            if (secondRow.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    secondRow.forEach { t ->
                        RecMiniTile(t.emoji, t.title, t.value, toneColor(t.tone), Modifier.weight(1f))
                    }
                    repeat(2 - secondRow.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VeloColors.AccentTeal.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.18f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "🕒 საუკეთესო დრო: ${station.cycling.bestWindowKa}",
                    style = MaterialTheme.typography.bodySmall,
                    color = VeloColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
private fun RecMiniTile(
    emoji: String,
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = VeloColors.SurfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.width(9.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.labelSmall, color = VeloColors.TextMuted)
                Text(text = value, style = MaterialTheme.typography.labelLarge, color = VeloColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun AirVisualForecastCard(
    weather: WeatherSnapshot,
    aqiLevel: AqiLevel,
    show5Day: Boolean,
    onToggle5Day: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("საათობრივი პროგნოზი", style = MaterialTheme.typography.titleMedium, color = VeloColors.TextPrimary)
                Text(
                    text = if (show5Day) "5 დღე ▲" else "5 დღე ▼",
                    style = MaterialTheme.typography.labelMedium,
                    color = VeloColors.AccentTeal,
                    modifier = Modifier.clickable(onClick = onToggle5Day)
                )
            }

            Text(
                text = weather.syncedWeatherAirAdviceKa(aqiLevel),
                style = MaterialTheme.typography.bodySmall,
                color = VeloColors.TextSecondary
            )

            if (weather.hourlyNext12.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    weather.hourlyNext12.forEach { h ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (h.hourLabel == "ახლა") VeloColors.AccentTeal.copy(alpha = 0.12f) else VeloColors.SurfaceElevated,
                            border = BorderStroke(1.dp, if (h.hourLabel == "ახლა") VeloColors.AccentTeal else VeloColors.Border)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(h.hourLabel, style = MaterialTheme.typography.labelSmall, color = VeloColors.TextSecondary)
                                Text(EmojiHelper.weatherEmoji(h.weatherCode), style = MaterialTheme.typography.titleMedium)
                                Text("${String.format("%.0f", h.tempC)}°", style = MaterialTheme.typography.titleSmall, color = VeloColors.TextPrimary)
                                Text(
                                    text = if (h.rainProbPct >= 15) "${h.rainProbPct}%💧" else "${h.windKmh.toInt()}კმ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeloColors.TextMuted
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = show5Day) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = VeloColors.Border)
                    weather.dailyNext5.forEach { d ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(d.dayLabelKa, style = MaterialTheme.typography.labelLarge, color = VeloColors.TextPrimary, modifier = Modifier.weight(1f))
                            Text(d.conditionKa, style = MaterialTheme.typography.bodySmall, color = VeloColors.TextSecondary, modifier = Modifier.weight(1f))
                            Text("${String.format("%.0f", d.minTempC)}° / ${String.format("%.0f", d.maxTempC)}°", style = MaterialTheme.typography.labelLarge, color = VeloColors.AccentTeal)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AirVisualCrowdCard(
    crowd: LiveCrowdSummary,
    userActivity: LiveUserActivity,
    onSelectActivity: (LiveUserActivity) -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "${crowd.level.emoji} ${crowd.descriptionKa}",
                style = MaterialTheme.typography.labelMedium,
                color = VeloColors.TextPrimary
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(LiveUserActivity.CYCLING, LiveUserActivity.WALKING, LiveUserActivity.NONE).forEach { act ->
                    val sel = userActivity == act
                    Surface(
                        onClick = { onSelectActivity(act) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) VeloColors.AccentTeal else VeloColors.SurfaceElevated,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (act == LiveUserActivity.NONE) "⏸️ გაჩერება" else "${act.emoji} ${act.labelKa.removeSuffix(" ახლა")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) Color.White else VeloColors.TextPrimary,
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
private fun PollutantTile(
    type: PollutantType,
    reading: PollutantReading?,
    isExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val level = reading?.level ?: AqiLevel.NO_DATA
    val c = airVisualBannerColor(level)
    val value = reading?.latestValue
    val progress = if (value != null) (value / type.scaleMax).toFloat().coerceIn(0.04f, 1f) else 0f

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, if (isExpanded) c else VeloColors.Border),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(type.symbol, style = MaterialTheme.typography.titleSmall, color = VeloColors.TextPrimary)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = c.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = level.shortKa,
                        style = MaterialTheme.typography.labelSmall,
                        color = c,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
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
                color = c,
                trackColor = VeloColors.SurfaceElevated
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

@Composable
private fun AirVisualHotspotsCard(
    hotspots: List<StationData>,
    onStationClick: (StationData) -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color(0xFFF97316), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("უბნები დაბინძურების მიხედვით", style = MaterialTheme.typography.titleSmall, color = VeloColors.TextPrimary)
            }
            hotspots.forEach { st ->
                val c = airVisualBannerColor(st.overallLevel)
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
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(c))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(st.displayName(), style = MaterialTheme.typography.labelLarge, color = VeloColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${st.cityKa} • ქულა ${st.cycling.score}/100", style = MaterialTheme.typography.labelSmall, color = VeloColors.TextSecondary)
                        }
                        Surface(shape = RoundedCornerShape(50), color = c) {
                            Text(st.overallLevel.shortKa, style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                }
            }
        }
    }
}
