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
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.LocationOn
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ge.veloair.app.data.AqiLevel
import ge.veloair.app.data.EmojiHelper
import ge.veloair.app.data.LiveCrowdSummary
import ge.veloair.app.data.LiveUserActivity
import ge.veloair.app.data.PollutantReading
import ge.veloair.app.data.PollutantType
import ge.veloair.app.data.StationData
import ge.veloair.app.data.WeatherSnapshot
import ge.veloair.app.data.formatGeorgiaTime
import ge.veloair.app.ui.ActivityMode
import ge.veloair.app.ui.AirUiState
import ge.veloair.app.ui.theme.VeloColors

private fun airVisualBannerColor(level: AqiLevel): Color = when (level) {
    AqiLevel.GOOD -> Color(0xFF4CAF50)
    AqiLevel.FAIR -> Color(0xFF8BC34A)
    AqiLevel.MODERATE -> Color(0xFFF5B700)
    AqiLevel.POOR -> Color(0xFFF97316)
    AqiLevel.VERY_POOR -> Color(0xFFDC2626)
    AqiLevel.NO_DATA -> Color(0xFF64748B)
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
                // 1. ICONIC AIRVISUAL HERO CARD (Bold AQI Header + White Weather Footer)
                item(key = "av_hero") {
                    AirVisualHeroCard(
                        station = station,
                        weather = state.weather,
                        liveClockKa = state.liveClockKa,
                        isFavorite = station.code in state.userProfile.favoriteStationCodes,
                        onToggleFavorite = { onToggleFavorite(station.code) },
                        onOpenDetails = { onOpenDetails(station) }
                    )
                }

                // 2. AIRVISUAL 2x2 RECOMMENDATIONS GRID (Instant clarity!)
                item(key = "av_recs") {
                    AirVisualRecommendationsCard(
                        station = station,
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
    liveClockKa: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenDetails: () -> Unit
) {
    val bannerColor = airVisualBannerColor(station.overallLevel)
    val score = station.cycling.score
    val pm25 = station.pollutants[PollutantType.PM25]?.latestValue
    val mainPollutantText = if (pm25 != null) {
        "PM2.5 • ${String.format("%.1f", pm25)} მკგ/მ³"
    } else {
        val dom = station.cycling.dominantPollutant
        val v = dom?.let { station.pollutants[it]?.latestValue }
        if (dom != null && v != null) "${dom.symbol} • ${String.format("%.1f", v)} ${dom.unitKa}" else "ცოცხალი მონაცემები"
    }

    var emojiPop by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (emojiPop) 1.25f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        finishedListener = { emojiPop = false },
        label = "av_emoji"
    )

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // TOP COLORED BANNER (Iconic IQAir AirVisual header!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bannerColor)
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = station.displayName(),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (station.code != "EST" && station.code != "GPS") {
                            IconButton(
                                onClick = onToggleFavorite,
                                modifier = Modifier.size(28.dp)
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
                        // Big Score Box (just like AirVisual's AQI badge!)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Black.copy(alpha = 0.16f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (score > 0) "$score" else "--",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )
                                Text(
                                    text = "ჰაერის ქულა",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = station.overallLevel.labelKa,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = mainPollutantText,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                            Text(
                                text = if (liveClockKa.isNotBlank()) "● LIVE $liveClockKa (თბილისი)" else station.lastUpdated.formatGeorgiaTime(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }

                        Text(
                            text = EmojiHelper.aqiMoodEmoji(station.overallLevel, isWalking = false),
                            style = MaterialTheme.typography.displaySmall,
                            modifier = Modifier
                                .scale(scale)
                                .clickable { emojiPop = true }
                        )
                    }
                }
            }

            // BOTTOM WHITE WEATHER BAR (Iconic AirVisual 3-metric strip!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VeloColors.Surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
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

                Row(
                    modifier = Modifier.clickable(onClick = onOpenDetails),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Analytics,
                        contentDescription = null,
                        tint = VeloColors.AccentTeal,
                        modifier = Modifier.size(16.dp)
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

@Composable
private fun AirVisualRecommendationsCard(
    station: StationData,
    onOpenClimbs: () -> Unit
) {
    val score = station.cycling.score
    val bikeStatus = when {
        score >= 80 -> "იდეალურია"
        score >= 65 -> "კარგია"
        score >= 45 -> "მშვიდი ტემპი"
        else -> "მოერიდეთ"
    }
    val walkStatus = when {
        station.walking.score >= 80 -> "თავისუფლად"
        station.walking.score >= 65 -> "სასიამოვნოა"
        station.walking.score >= 48 -> "პარკებში"
        else -> "შეზღუდეთ"
    }
    val windowStatus = if (score >= 65) "გააღეთ 🪟" else "დახურეთ 🪟"
    val maskStatus = if (score >= 55) "არ სჭირდება" else "FFP2 ნიღაბი"

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "რეკომენდაციები ახლა",
                    style = MaterialTheme.typography.titleMedium,
                    color = VeloColors.TextPrimary
                )
                Text(
                    text = "აღმართები →",
                    style = MaterialTheme.typography.labelMedium,
                    color = VeloColors.AccentTeal,
                    modifier = Modifier.clickable(onClick = onOpenClimbs)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                RecMiniTile("🚲", "ველო-გასვლა", bikeStatus, Modifier.weight(1f))
                RecMiniTile("🚶", "ფეხით სეირნობა", walkStatus, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                RecMiniTile("🪟", "განიავება", windowStatus, Modifier.weight(1f))
                RecMiniTile("😷", "ნიღაბი", maskStatus, Modifier.weight(1f))
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VeloColors.SurfaceElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "🕒 საუკეთესო დრო: ${station.cycling.bestWindowKa}",
                    style = MaterialTheme.typography.bodySmall,
                    color = VeloColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun RecMiniTile(emoji: String, title: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VeloColors.SurfaceElevated,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = emoji, style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.width(8.dp))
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
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        border = BorderStroke(1.dp, if (isExpanded) c else VeloColors.Border),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(type.symbol, style = MaterialTheme.typography.titleSmall, color = VeloColors.TextPrimary)
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(c))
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
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
