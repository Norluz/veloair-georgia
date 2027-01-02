package ge.veloair.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ge.veloair.app.data.AqiLevel
import ge.veloair.app.data.ChangeAlert
import ge.veloair.app.data.EmojiHelper
import ge.veloair.app.data.LiveCrowdSummary
import ge.veloair.app.data.LiveUserActivity
import ge.veloair.app.data.PollutantReading
import ge.veloair.app.data.PollutantType
import ge.veloair.app.data.RecTone
import ge.veloair.app.data.StationData
import ge.veloair.app.data.UsAqiCalculator
import ge.veloair.app.data.UsAqiResult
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
    onOpenBusSearch: () -> Unit = {},
    onOpenContextPicker: () -> Unit,
    onDismissScorePopup: () -> Unit,
    onRefreshMyLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val station = state.selectedStation
    var expandedPollutant by remember { mutableStateOf<PollutantType?>(null) }
    var show7Day by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val pollutantCols = if (maxWidth >= 600.dp) 3 else 2

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (station != null) {
                val usAqi = UsAqiCalculator.computeForStation(
                    station = station,
                    fallbackOpenMeteoAqi = state.weather?.openMeteoUsAqi,
                    fallbackOpenMeteoPm25 = state.weather?.openMeteoPm25
                )

                // 1. IQAIR CENTERED CITY / NEIGHBORHOOD HEADER
                item(key = "iq_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onRefreshMyLocation)
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = station.cityKa,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 26.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = VeloColors.TextPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = station.displayName(),
                            style = MaterialTheme.typography.bodySmall,
                            color = VeloColors.TextSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${state.stations.size} სადგური •",
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextMuted
                            )
                            LiveClockText(
                                liveClockFlow = liveClockFlow,
                                fallbackText = station.lastUpdated.formatGeorgiaTime(),
                                color = VeloColors.TextMuted
                            )
                        }
                    }
                }

                // Compact station pills when multiple official stations exist in selected city
                if (state.filteredStations.size > 1) {
                    item(key = "stations_row") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(state.filteredStations, key = { it.code }) { st ->
                                val selected = st.code == station.code
                                val stAqi = UsAqiCalculator.computeForStation(st)
                                val pillBg = Color(stAqi.category.pillBgHex)
                                Surface(
                                    onClick = { onSelectStation(st) },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) pillBg.copy(alpha = 0.30f) else VeloColors.Surface,
                                    border = BorderStroke(1.dp, if (selected) pillBg else VeloColors.Border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(pillBg))
                                        Text(
                                            text = st.displayName(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VeloColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 128.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. ICONIC IQAIR HERO CARD (Exact 2024 US AQI + Main Pollutant + Weather Strip)
                item(key = "iq_hero") {
                    IqAirHeroCard(
                        station = station,
                        usAqi = usAqi,
                        weather = state.weather,
                        userContextMode = state.userContextMode,
                        recentScorePopup = state.recentScorePopup,
                        isFavorite = station.code in state.userProfile.favoriteStationCodes,
                        onToggleFavorite = { onToggleFavorite(station.code) },
                        onOpenContextPicker = onOpenContextPicker,
                        onDismissScorePopup = onDismissScorePopup
                    )
                }

                // 3. COMPACT STATIONS STRIP (mirrors IQAir "9 stations from 7 contributors >")
                item(key = "iq_stations_strip") {
                    IqAirStationsStripCard(
                        stations = state.stations,
                        activeCityKa = station.cityKa,
                        onClick = { onOpenDetails(station) }
                    )
                }

                // 3b. QUICK BUS / MINIBUS NUMBER SEARCH SHORTCUT
                item(key = "bus_search_shortcut") {
                    Surface(
                        onClick = onOpenBusSearch,
                        shape = RoundedCornerShape(16.dp),
                        color = VeloColors.Surface,
                        border = BorderStroke(1.dp, Color(0xFF00B38B).copy(alpha = 0.35f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = Color(0xFF00B38B),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = "🚌", fontSize = 18.sp)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ავტობუსის ნომრით ძიება",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VeloColors.TextPrimary
                                )
                                Text(
                                    text = "ჩაწერეთ № (326, 401...) — ზუსტი წამები და რუკა",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeloColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "→",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00B38B)
                            )
                        }
                    }
                }

                // 4. ICONIC IQAIR HOURLY FORECAST (with colored US AQI pills, wind dir & humidity!)
                state.weather?.let { w ->
                    if (w.hourlyNext12.isNotEmpty()) {
                        item(key = "iq_hourly") {
                            IqAirHourlyForecastCard(
                                weather = w,
                                currentUsAqi = usAqi.aqi
                            )
                        }
                    }

                    // 5. ICONIC IQAIR DAILY FORECAST (3d | 7d switcher with calibrated AQI pills!)
                    if (w.dailyNext5.isNotEmpty()) {
                        item(key = "iq_daily") {
                            IqAirDailyForecastCard(
                                weather = w,
                                currentUsAqi = usAqi.aqi,
                                show7Day = show7Day,
                                onSelect7Day = { show7Day = it }
                            )
                        }
                    }
                }

                // 6. CONTEXT-AWARE RECOMMENDATIONS CARD
                item(key = "iq_recs") {
                    ContextRecommendationsCard(
                        station = station,
                        weather = state.weather,
                        userContextMode = state.userContextMode,
                        onOpenContextPicker = onOpenContextPicker,
                        onOpenClimbs = onOpenClimbs
                    )
                }

                // 7. LIVE CROWD BAR
                state.crowdSummary?.let { crowd ->
                    item(key = "iq_crowd") {
                        AirVisualCrowdCard(
                            crowd = crowd,
                            userActivity = state.liveUserActivity,
                            onSelectActivity = onSetLiveActivity
                        )
                    }
                }

                // 8. CLEAN POLLUTANTS GRID
                item(key = "iq_pollutants_title") {
                    Text(
                        text = "დამაბინძურებლები",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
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

                // 9. HOTSPOTS
                if (state.mostPollutedNow.isNotEmpty()) {
                    item(key = "iq_hotspots") {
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
private fun IqAirHeroCard(
    station: StationData,
    usAqi: UsAqiResult,
    weather: WeatherSnapshot?,
    userContextMode: UserContextMode,
    recentScorePopup: ChangeAlert?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenContextPicker: () -> Unit,
    onDismissScorePopup: () -> Unit
) {
    val bannerColor = Color(usAqi.category.bannerBgHex)
    val badgeColor = Color(usAqi.category.badgeBgHex)
    val onBanner = Color(usAqi.category.onBannerHex)
    val contextAdvice = remember(
        userContextMode,
        station.code,
        station.overallLevel,
        station.cycling.score,
        weather?.temperatureC,
        weather?.rainNext3hMm,
        weather?.windKmh
    ) {
        UserContextAdvisor.buildAdvice(userContextMode, station, weather)
    }

    var animOverride by remember { mutableStateOf(AtmosphereMode.AUTO) }
    val activeAtmosphere = if (animOverride == AtmosphereMode.AUTO) {
        resolveLiveAtmosphere(weather, station.overallLevel)
    } else {
        animOverride
    }
    val isStorm = (weather?.weatherCode ?: 0) in 95..99

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // TOP IQAIR COLORED BANNER
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bannerColor)
            ) {
                AtmosphericBackdropAnimation(
                    mode = activeAtmosphere,
                    windKmh = weather?.windKmh ?: 6.0,
                    isStorm = isStorm,
                    modifier = Modifier.matchParentSize()
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 14.dp, top = 16.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Iconic IQAir inset square AQI badge
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = badgeColor
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(min = 78.dp)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (usAqi.aqi > 0) "${usAqi.aqi}" else "--",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 34.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = onBanner
                                )
                                Text(
                                    text = "US AQI",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = onBanner.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = usAqi.category.labelKa,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = onBanner,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (station.code != "EST" && station.code != "GPS") {
                                    IconButton(
                                        onClick = onToggleFavorite,
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                            contentDescription = "რჩეული",
                                            tint = onBanner,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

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
                                color = Color.Black.copy(alpha = 0.10f)
                            ) {
                                Text(
                                    text = activeAtmosphere.labelKa,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = onBanner,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Dynamic 3D floating context mascot
                        Animated3DMascotBadge(
                            mode = userContextMode,
                            level = station.overallLevel,
                            mascotEmoji = contextAdvice.mascotEmoji,
                            accentHex = contextAdvice.mascotAccentHex,
                            onClick = onOpenContextPicker
                        )
                    }

                    // Inline score-change recommendation popup bubble (if triggered)
                    AnimatedVisibility(visible = recentScorePopup != null) {
                        val pop = recentScorePopup
                        if (pop != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Black.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(text = pop.emoji, fontSize = 18.sp)
                                    Text(
                                        text = pop.adviceKa,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = onBanner,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = onDismissScorePopup,
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "დახურვა",
                                            tint = onBanner,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = onBanner.copy(alpha = 0.12f))

                    // Signature IQAir Main Pollutant Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "მთავარი დამაბინძურებელი:",
                            style = MaterialTheme.typography.bodySmall,
                            color = onBanner.copy(alpha = 0.88f)
                        )
                        val mainSym = usAqi.mainPollutant?.symbol ?: "PM2.5"
                        val mainValStr = usAqi.mainValue?.let { String.format("%.1f", it) } ?: "—"
                        val mainUnit = usAqi.mainPollutant?.unitKa ?: "მკგ/მ³"
                        Text(
                            text = "$mainSym   $mainValStr $mainUnit",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = onBanner
                        )
                    }
                }
            }

            // BOTTOM CRISP WHITE WEATHER STRIP (exact IQAir 3-column layout!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VeloColors.Surface)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (weather != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(text = EmojiHelper.weatherEmoji(weather.weatherCode), fontSize = 18.sp)
                        Text(
                            text = "${String.format("%.0f", weather.temperatureC)}°",
                            style = MaterialTheme.typography.titleSmall,
                            color = VeloColors.TextPrimary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Navigation,
                            contentDescription = null,
                            tint = Color(0xFF64748B),
                            modifier = Modifier
                                .size(15.dp)
                                .rotate(weather.windDirDeg.toFloat())
                        )
                        Text(
                            text = "${String.format("%.0f", weather.windKmh)} კმ/სთ",
                            style = MaterialTheme.typography.titleSmall,
                            color = VeloColors.TextPrimary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(text = "💧", fontSize = 15.sp)
                        Text(
                            text = "${weather.humidityPct}%",
                            style = MaterialTheme.typography.titleSmall,
                            color = VeloColors.TextPrimary
                        )
                    }
                } else {
                    Text(
                        text = "ამინდი იტვირთება...",
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloColors.TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun IqAirStationsStripCard(
    stations: List<StationData>,
    activeCityKa: String = "თბილისი",
    onClick: () -> Unit
) {
    val cityPool = remember(stations, activeCityKa) {
        val exact = if (activeCityKa != "ჩემი ლოკაცია" && activeCityKa != "ყველა") {
            stations.filter { it.cityKa == activeCityKa }
        } else {
            emptyList()
        }
        exact.ifEmpty { stations.filter { it.cityKa == "თბილისი" } }.ifEmpty { stations }
    }
    val cityAvgAqi = remember(cityPool) {
        cityPool.mapNotNull { UsAqiCalculator.computeForStation(it).aqi.takeIf { v -> v > 0 } }
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.toInt()
    }
    val cityLabel = cityPool.firstOrNull()?.cityKa ?: "ქალაქი"
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = VeloColors.Surface,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Overlapping colored status badges (IQAir contributors look)
            val preview = stations.take(5)
            Box(modifier = Modifier.width((24 + (preview.size - 1).coerceAtLeast(0) * 16).dp).height(26.dp)) {
                preview.forEachIndexed { idx, st ->
                    val stAqi = UsAqiCalculator.computeForStation(st)
                    Box(
                        modifier = Modifier
                            .offset(x = (idx * 16).dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(VeloColors.Surface)
                            .padding(1.5.dp)
                            .clip(CircleShape)
                            .background(Color(stAqi.category.pillBgHex)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = st.code.take(2),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                            color = Color(stAqi.category.pillTextHex),
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${stations.size} მონიტორინგის სადგური",
                    style = MaterialTheme.typography.labelLarge,
                    color = VeloColors.TextPrimary
                )
                Text(
                    text = if (cityAvgAqi != null) {
                        "$cityLabel • საშუალო: $cityAvgAqi US AQI"
                    } else {
                        "30-დღიანი გრაფიკი და წლიური სტატისტიკა"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = VeloColors.TextMuted
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = VeloColors.TextMuted
            )
        }
    }
}

@Composable
private fun IqAirHourlyForecastCard(
    weather: WeatherSnapshot,
    currentUsAqi: Int
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Text(
                text = "საათობრივი პროგნოზი",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = VeloColors.TextSecondary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                weather.hourlyNext12.forEachIndexed { idx, h ->
                    val aqiVal = if (h.hourLabel == "ახლა" && currentUsAqi > 0) {
                        currentUsAqi
                    } else {
                        UsAqiCalculator.calibrateForecastAqi(
                            rawForecastAqi = h.usAqi,
                            liveGroundAqi = currentUsAqi,
                            liveModelAqi = weather.openMeteoUsAqi,
                            hoursAhead = idx
                        )
                    }
                    val cat = UsAqiCalculator.categoryForAqi(aqiVal)
                    Column(
                        modifier = Modifier
                            .width(62.dp)
                            .padding(horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = h.hourLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (h.hourLabel == "ახლა") FontWeight.SemiBold else FontWeight.Normal,
                            color = VeloColors.TextSecondary,
                            maxLines = 1
                        )
                        // Iconic colored US AQI pill
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(cat.pillBgHex),
                            modifier = Modifier.widthIn(min = 42.dp)
                        ) {
                            Text(
                                text = if (aqiVal > 0) "$aqiVal" else "--",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = Color(cat.pillTextHex),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Text(text = EmojiHelper.weatherEmoji(h.weatherCode), fontSize = 20.sp)
                        Text(
                            text = "${String.format("%.0f", h.tempC)}°",
                            style = MaterialTheme.typography.titleSmall,
                            color = VeloColors.TextPrimary
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Navigation,
                                contentDescription = null,
                                tint = Color(0xFF64748B),
                                modifier = Modifier
                                    .size(13.dp)
                                    .rotate(h.windDirDeg.toFloat())
                            )
                            Text(
                                text = "${String.format("%.1f", h.windKmh)}\nკმ/სთ",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                                color = VeloColors.TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "💧", fontSize = 12.sp)
                            Text(
                                text = "${h.humidityPct}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = VeloColors.TextSecondary
                            )
                        }
                    }
                    if (idx < weather.hourlyNext12.lastIndex) {
                        VerticalDivider(
                            modifier = Modifier.height(170.dp),
                            color = VeloColors.Border.copy(alpha = 0.7f),
                            thickness = 1.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IqAirDailyForecastCard(
    weather: WeatherSnapshot,
    currentUsAqi: Int = 0,
    show7Day: Boolean,
    onSelect7Day: (Boolean) -> Unit
) {
    val visibleDays = if (show7Day) weather.dailyNext5.take(7) else weather.dailyNext5.take(3)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "დღიური პროგნოზი",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = VeloColors.TextSecondary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "3 დღ",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (!show7Day) FontWeight.Bold else FontWeight.Normal,
                        color = if (!show7Day) VeloColors.TextPrimary else VeloColors.TextMuted,
                        modifier = Modifier.clickable { onSelect7Day(false) }
                    )
                    Text(text = "|", color = VeloColors.Border)
                    Text(
                        text = "7 დღ",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (show7Day) FontWeight.Bold else FontWeight.Normal,
                        color = if (show7Day) VeloColors.TextPrimary else VeloColors.TextMuted,
                        modifier = Modifier.clickable { onSelect7Day(true) }
                    )
                }
            }

            visibleDays.forEachIndexed { idx, d ->
                val aqiVal = if (idx == 0 && currentUsAqi > 0) {
                    currentUsAqi
                } else {
                    UsAqiCalculator.calibrateForecastAqi(
                        rawForecastAqi = d.usAqi,
                        liveGroundAqi = currentUsAqi,
                        liveModelAqi = weather.openMeteoUsAqi,
                        hoursAhead = idx * 24
                    )
                }
                val cat = UsAqiCalculator.categoryForAqi(aqiVal)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = d.dayLabelKa,
                        style = MaterialTheme.typography.bodyMedium,
                        color = VeloColors.TextPrimary,
                        modifier = Modifier.weight(1.1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = Color(cat.pillBgHex),
                        modifier = Modifier.widthIn(min = 40.dp)
                    ) {
                        Text(
                            text = if (aqiVal > 0) "$aqiVal" else "--",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color(cat.pillTextHex),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(text = EmojiHelper.weatherEmoji(d.weatherCode), fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "${String.format("%.0f", d.maxTempC)}°",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VeloColors.TextPrimary,
                        modifier = Modifier.width(28.dp)
                    )
                    Text(
                        text = "${String.format("%.0f", d.minTempC)}°",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VeloColors.TextMuted,
                        modifier = Modifier.width(28.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${String.format("%.0f", d.maxWindKmh)} კმ/სთ",
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloColors.TextSecondary,
                        modifier = Modifier.widthIn(min = 52.dp)
                    )
                    Text(
                        text = "💧${d.rainProbPct}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloColors.TextSecondary
                    )
                }
                if (idx < visibleDays.lastIndex) {
                    HorizontalDivider(color = VeloColors.Border.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
private fun LiveClockText(
    liveClockFlow: StateFlow<String>,
    fallbackText: String,
    color: Color = Color.White
) {
    val liveClockKa by liveClockFlow.collectAsStateWithLifecycle()
    Text(
        text = if (liveClockKa.isNotBlank()) "LIVE $liveClockKa" else fallbackText,
        style = MaterialTheme.typography.labelSmall,
        color = color
    )
}

@Composable
private fun ContextRecommendationsCard(
    station: StationData,
    weather: WeatherSnapshot?,
    userContextMode: UserContextMode,
    onOpenContextPicker: () -> Unit,
    onOpenClimbs: () -> Unit
) {
    val advice = remember(
        userContextMode,
        station.code,
        station.overallLevel,
        station.cycling.score,
        station.walking.score,
        weather?.temperatureC,
        weather?.rainNext3hMm,
        weather?.windKmh
    ) {
        UserContextAdvisor.buildAdvice(userContextMode, station, weather)
    }

    fun toneColor(tone: RecTone): Color = when (tone) {
        RecTone.GOOD -> Color(0xFF059669)
        RecTone.CAUTION -> Color(0xFFD97706)
        RecTone.WARN -> Color(0xFFDC2626)
        RecTone.INFO -> Color(0xFF0284C7)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                shape = RoundedCornerShape(12.dp),
                color = VeloColors.SurfaceElevated,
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
        shape = RoundedCornerShape(14.dp),
        color = VeloColors.SurfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.labelSmall, color = VeloColors.TextMuted)
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = VeloColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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
    val value = reading?.latestValue
    val subAqi = value?.let { UsAqiCalculator.pollutantToUsAqi(type, it) }
    val c = if (subAqi != null) Color(UsAqiCalculator.categoryForAqi(subAqi).pillBgHex) else level.color
    val textC = if (subAqi != null) Color(UsAqiCalculator.categoryForAqi(subAqi).pillTextHex) else level.onColor
    val progress = if (value != null) (value / type.scaleMax).toFloat().coerceIn(0.04f, 1f) else 0f

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, if (isExpanded) c else VeloColors.Border),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(type.symbol, style = MaterialTheme.typography.titleSmall, color = VeloColors.TextPrimary)
                if (subAqi != null) {
                    Surface(shape = RoundedCornerShape(6.dp), color = c) {
                        Text(
                            text = "AQI $subAqi",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = textC,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    if (value != null) String.format("%.1f", value) else "—",
                    style = MaterialTheme.typography.headlineSmall,
                    color = VeloColors.TextPrimary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    type.unitKa,
                    style = MaterialTheme.typography.labelSmall,
                    color = VeloColors.TextMuted,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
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
                        Icon(
                            Icons.Rounded.Air,
                            contentDescription = null,
                            tint = VeloColors.AccentTeal,
                            modifier = Modifier
                                .size(13.dp)
                                .padding(top = 2.dp)
                        )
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
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, VeloColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("უბნები US AQI-ს მიხედვით", style = MaterialTheme.typography.titleSmall, color = VeloColors.TextPrimary)
            }
            hotspots.forEach { st ->
                val stAqi = UsAqiCalculator.computeForStation(st)
                val pillBg = Color(stAqi.category.pillBgHex)
                val pillText = Color(stAqi.category.pillTextHex)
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
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(pillBg))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                st.displayName(),
                                style = MaterialTheme.typography.labelLarge,
                                color = VeloColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${st.cityKa} • ${stAqi.category.labelKa}",
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextSecondary
                            )
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = pillBg) {
                            Text(
                                text = "${stAqi.aqi} AQI",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = pillText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
