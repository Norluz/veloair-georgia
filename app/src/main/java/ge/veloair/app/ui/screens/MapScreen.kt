package ge.veloair.app.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import ge.veloair.app.data.AirInterpolator
import ge.veloair.app.data.AqiLevel
import ge.veloair.app.data.ComputedRoute
import ge.veloair.app.data.GeoPlaceResult
import ge.veloair.app.data.GeorgianCyclingClimbs
import ge.veloair.app.data.GeorgianWalkingSpots
import ge.veloair.app.data.NavTravelMode
import ge.veloair.app.data.PlaceGeocoder
import ge.veloair.app.data.PointAirEstimate
import ge.veloair.app.data.PollutantType
import ge.veloair.app.data.RouteNavigator
import ge.veloair.app.data.StationData
import ge.veloair.app.data.formatGeorgiaTime
import ge.veloair.app.ui.AirUiState
import ge.veloair.app.ui.theme.VeloColors
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

private enum class GoogleMapLayer(
    val labelKa: String,
    val lyrs: String,
    val maxZoom: Int,
    val tilePx: Int,
    val scaleParam: Int
) {
    ROADMAP("Google რუკა", "m", 20, 256, 1),
    HYBRID("სატელიტი", "y", 20, 256, 1),
    TERRAIN("რელიეფი", "p", 15, 256, 1)
}

private fun createGoogleTileSource(layer: GoogleMapLayer): OnlineTileSourceBase {
    return object : OnlineTileSourceBase(
        "Google_${layer.name}_KA",
        0,
        layer.maxZoom,
        layer.tilePx,
        ".png",
        arrayOf(
            "https://mt0.google.com/vt/",
            "https://mt1.google.com/vt/",
            "https://mt2.google.com/vt/",
            "https://mt3.google.com/vt/"
        )
    ) {
        override fun getTileURLString(pMapTileIndex: Long): String {
            val z = MapTileIndex.getZoom(pMapTileIndex).coerceAtMost(layer.maxZoom)
            val x = MapTileIndex.getX(pMapTileIndex)
            val y = MapTileIndex.getY(pMapTileIndex)
            return "${baseUrl}lyrs=${layer.lyrs}&hl=ka&scale=${layer.scaleParam}&x=$x&y=$y&z=$z"
        }
    }
}

@Composable
fun MapScreen(
    state: AirUiState,
    onFilterPollutant: (PollutantType?) -> Unit,
    onSelectStationForHome: (StationData) -> Unit,
    onOpenDetails: (StationData) -> Unit,
    onClearMapTarget: () -> Unit,
    onRequestMyLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var activeLayer by remember { mutableStateOf(GoogleMapLayer.ROADMAP) }
    var showClimbsOverlay by remember { mutableStateOf(true) }
    var showParksOverlay by remember { mutableStateOf(true) }

    var focusedStation by remember { mutableStateOf<StationData?>(null) }
    var tappedPointEstimate by remember { mutableStateOf<PointAirEstimate?>(state.mapFocusTarget) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var lastOverlayKey by remember { mutableStateOf<String?>(null) }

    // Point-to-point route navigation state
    var navMode by remember { mutableStateOf(NavTravelMode.BIKE) }
    var activeRoute by remember { mutableStateOf<ComputedRoute?>(null) }
    var isRouting by remember { mutableStateOf(false) }

    fun buildRouteTo(destLat: Double, destLon: Double, destName: String, mode: NavTravelMode = navMode) {
        val startLat = state.userLatLon?.first ?: state.selectedStation?.lat ?: 41.7151
        val startLon = state.userLatLon?.second ?: state.selectedStation?.lon ?: 44.7871
        scope.launch {
            isRouting = true
            val route = RouteNavigator.computeRoute(
                fromLat = startLat,
                fromLon = startLon,
                toLat = destLat,
                toLon = destLon,
                destinationNameKa = destName,
                mode = mode,
                stations = state.stations
            )
            activeRoute = route
            isRouting = false
            if (route != null) {
                val mid = route.points[route.points.size / 2]
                mapViewRef?.controller?.animateTo(GeoPoint(mid.first, mid.second))
                mapViewRef?.controller?.setZoom(13.5)
            }
        }
    }

    fun launchTurnByTurn(lat: Double, lon: Double, mode: NavTravelMode) {
        val uri = Uri.parse("google.navigation:q=$lat,$lon&mode=${mode.googleMode}")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
        }
        runCatching { context.startActivity(intent) }.onFailure {
            val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lon&travelmode=${if (mode == NavTravelMode.BIKE) "bicycling" else "walking"}")
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, webUri)) }
        }
    }

    // Search state for buildings / streets / objects in Georgia
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<GeoPlaceResult>>(emptyList()) }

    val tileSources = remember {
        GoogleMapLayer.entries.associateWith { createGoogleTileSource(it) }
    }

    LaunchedEffect(state.mapFocusTarget) {
        val target = state.mapFocusTarget
        if (target != null) {
            focusedStation = null
            tappedPointEstimate = target
            mapViewRef?.controller?.animateTo(GeoPoint(target.lat, target.lon))
            mapViewRef?.controller?.setZoom(14.5)
        }
    }

    LaunchedEffect(state.selectedCity) {
        if (state.mapFocusTarget == null) {
            state.selectedStation?.let { st ->
                mapViewRef?.controller?.animateTo(GeoPoint(st.lat, st.lon))
                mapViewRef?.controller?.setZoom(12.5)
            }
        }
    }

    DisposableEffect(Unit) {
        Configuration.getInstance().apply {
            userAgentValue = "Mozilla/5.0 (Linux; Android 14) ihaeri/2.1"
            cacheMapTileCount = 32
            tileDownloadThreads = 4
            tileFileSystemThreads = 4
        }
        onDispose {}
    }

    DisposableEffect(mapViewRef) {
        val mv = mapViewRef
        mv?.onResume()
        onDispose {
            mv?.onPause()
        }
    }

    val initialCenter = remember(state.mapFocusTarget, state.selectedStation?.code) {
        state.mapFocusTarget?.let { GeoPoint(it.lat, it.lon) }
            ?: state.selectedStation?.let { GeoPoint(it.lat, it.lon) }
            ?: GeoPoint(41.7151, 44.7871)
    }

    fun performSearch() {
        val q = searchQuery.trim()
        if (q.length < 2) return
        focusManager.clearFocus()
        scope.launch {
            isSearching = true
            searchResults = PlaceGeocoder.searchInGeorgia(q)
            isSearching = false
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapView(ctx).apply {
                    setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                    setTileSource(tileSources[activeLayer])
                    setMultiTouchControls(true)
                    isTilesScaledToDpi = true
                    isFlingEnabled = true
                    minZoomLevel = 6.5
                    maxZoomLevel = activeLayer.maxZoom.toDouble()
                    controller.setZoom(if (state.mapFocusTarget != null) 14.5 else 12.5)
                    controller.setCenter(initialCenter)
                    mapViewRef = this
                }
            },
            update = { mapView ->
                mapViewRef = mapView
                val desiredSource = tileSources[activeLayer]
                if (desiredSource != null && mapView.tileProvider.tileSource.name() != desiredSource.name()) {
                    mapView.tileProvider.clearTileCache()
                    mapView.setTileSource(desiredSource)
                    mapView.maxZoomLevel = activeLayer.maxZoom.toDouble()
                    if (mapView.zoomLevelDouble > activeLayer.maxZoom.toDouble()) {
                        mapView.controller.setZoom(activeLayer.maxZoom.toDouble())
                    }
                    mapView.invalidate()
                }

                val overlayKey = "${state.stations.size}|${state.mapFilterPollutant?.name}|$showClimbsOverlay|$showParksOverlay|${tappedPointEstimate?.lat}|${tappedPointEstimate?.lon}|${tappedPointEstimate?.labelKa}|${state.userLatLon}|${state.activityMode.name}|${activeRoute?.toLat}|${activeRoute?.toLon}|${activeRoute?.mode?.name}"
                if (overlayKey == lastOverlayKey) return@AndroidView
                lastOverlayKey = overlayKey

                mapView.overlays.clear()

                // Draw active point-to-point route polyline on Google Maps
                val route = activeRoute
                if (route != null && route.points.size >= 2) {
                    val polyline = Polyline(mapView).apply {
                        setPoints(route.points.map { GeoPoint(it.first, it.second) })
                        outlinePaint.color = android.graphics.Color.parseColor("#35EEE6")
                        outlinePaint.strokeWidth = 11f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                    }
                    mapView.overlays.add(polyline)
                }

                // Tap ANY building, street, or point on Google Maps
                val tapOverlay = MapEventsOverlay(object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                        if (p == null) return false
                        searchResults = emptyList()
                        val est = AirInterpolator.estimateForPoint(
                            lat = p.latitude,
                            lon = p.longitude,
                            labelKa = "მისამართი იტვირთება...",
                            stations = state.stations
                        )
                        if (est != null) {
                            focusedStation = null
                            tappedPointEstimate = est
                            onClearMapTarget()
                            scope.launch {
                                val resolvedName = PlaceGeocoder.reverseGeocodeKa(p.latitude, p.longitude)
                                val current = tappedPointEstimate
                                if (current != null &&
                                    current.lat == p.latitude &&
                                    current.lon == p.longitude
                                ) {
                                    tappedPointEstimate = current.copy(
                                        labelKa = resolvedName ?: "არჩეული წერტილი"
                                    )
                                }
                            }
                        }
                        return true
                    }

                    override fun longPressHelper(p: GeoPoint?): Boolean = false
                })
                mapView.overlays.add(tapOverlay)

                // Optional: Cycling Climbs markers
                if (showClimbsOverlay) {
                    GeorgianCyclingClimbs.all.forEach { climb ->
                        val marker = Marker(mapView).apply {
                            position = GeoPoint(climb.lat, climb.lon)
                            title = climb.nameKa
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = createBadgeMarkerDrawable(
                                context = context,
                                fillColor = android.graphics.Color.parseColor("#1E293B"),
                                borderColor = android.graphics.Color.parseColor("#F0E641"),
                                textColor = android.graphics.Color.parseColor("#F0E641"),
                                label = "${climb.avgGradientPct}%"
                            )
                            setOnMarkerClickListener { _, _ ->
                                val midElev = (climb.startElevationM + climb.summitElevationM) / 2
                                val est = AirInterpolator.estimateForPoint(
                                    lat = climb.lat,
                                    lon = climb.lon,
                                    labelKa = "${climb.nameKa} (${climb.avgGradientPct}% • +${climb.elevationGainM} მ)",
                                    stations = state.stations,
                                    targetElevationM = midElev,
                                    climbGradientPct = climb.avgGradientPct
                                )
                                focusedStation = null
                                tappedPointEstimate = est
                                mapView.controller.animateTo(GeoPoint(climb.lat, climb.lon))
                                true
                            }
                        }
                        mapView.overlays.add(marker)
                    }
                }

                // Optional: Green Walking Parks markers
                if (showParksOverlay) {
                    GeorgianWalkingSpots.parksAndZones.forEach { park ->
                        val marker = Marker(mapView).apply {
                            position = GeoPoint(park.lat, park.lon)
                            title = park.nameKa
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = createBadgeMarkerDrawable(
                                context = context,
                                fillColor = android.graphics.Color.parseColor("#064E3B"),
                                borderColor = android.graphics.Color.parseColor("#35EEE6"),
                                textColor = android.graphics.Color.parseColor("#35EEE6"),
                                label = "პარკი"
                            )
                            setOnMarkerClickListener { _, _ ->
                                val est = AirInterpolator.estimateForPoint(
                                    lat = park.lat,
                                    lon = park.lon,
                                    labelKa = park.nameKa,
                                    stations = state.stations,
                                    targetElevationM = park.elevationM
                                )
                                focusedStation = null
                                tappedPointEstimate = est
                                mapView.controller.animateTo(GeoPoint(park.lat, park.lon))
                                true
                            }
                        }
                        mapView.overlays.add(marker)
                    }
                }

                // Official air.gov.ge monitoring station markers
                state.stations.forEach { st ->
                    val level = if (state.mapFilterPollutant == null) {
                        st.overallLevel
                    } else {
                        st.pollutants[state.mapFilterPollutant]?.level ?: AqiLevel.NO_DATA
                    }
                    val marker = Marker(mapView).apply {
                        position = GeoPoint(st.lat, st.lon)
                        title = st.displayName()
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = createAqiMarkerDrawable(
                            context = context,
                            fillColor = level.color.toArgb(),
                            textColor = level.onColor.toArgb(),
                            label = if (st.cycling.score > 0) "${st.cycling.score}" else "?",
                            isCustomPin = false
                        )
                        setOnMarkerClickListener { _, _ ->
                            tappedPointEstimate = null
                            onClearMapTarget()
                            focusedStation = st
                            mapView.controller.animateTo(GeoPoint(st.lat, st.lon))
                            true
                        }
                    }
                    mapView.overlays.add(marker)
                }

                // User's live GPS emoji marker
                val gps = state.userLatLon
                if (gps != null) {
                    val myEmoji = if (state.activityMode == ge.veloair.app.ui.ActivityMode.WALKING) "🚶" else "🚴"
                    val gpsMarker = Marker(mapView).apply {
                        position = GeoPoint(gps.first, gps.second)
                        title = "ჩემი ლოკაცია"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = createAqiMarkerDrawable(
                            context = context,
                            fillColor = android.graphics.Color.parseColor("#0F172A"),
                            textColor = android.graphics.Color.WHITE,
                            label = myEmoji,
                            isCustomPin = true
                        )
                    }
                    mapView.overlays.add(gpsMarker)
                }

                // Selected custom point / searched building pin
                val customPt = tappedPointEstimate
                if (customPt != null) {
                    val customMarker = Marker(mapView).apply {
                        position = GeoPoint(customPt.lat, customPt.lon)
                        title = customPt.labelKa
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = createAqiMarkerDrawable(
                            context = context,
                            fillColor = customPt.overallLevel.color.toArgb(),
                            textColor = customPt.overallLevel.onColor.toArgb(),
                            label = "~${customPt.cycling.score}",
                            isCustomPin = true
                        )
                    }
                    mapView.overlays.add(customMarker)
                }

                mapView.invalidate()
            }
        )

        // Top Search Bar + Google Map Layer Switcher + Pollutant Filters
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 8.dp, start = 12.dp, end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Building / Street / Address Search Box
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = VeloColors.Background.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, VeloColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            if (it.isBlank()) searchResults = emptyList()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = "მოძებნე შენობა, ქუჩა, ობიექტი (Google Maps)...",
                                style = MaterialTheme.typography.bodySmall,
                                color = VeloColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "ძიება",
                                tint = VeloColors.AccentTeal
                            )
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isSearching) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = VeloColors.AccentTeal
                                    )
                                } else if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = {
                                        searchQuery = ""
                                        searchResults = emptyList()
                                    }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "გასუფთავება",
                                            tint = VeloColors.TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { performSearch() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = VeloColors.TextPrimary,
                            unfocusedTextColor = VeloColors.TextPrimary
                        )
                    )

                    if (searchResults.isNotEmpty()) {
                        HorizontalDivider(color = VeloColors.Border)
                        searchResults.forEach { place ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        searchResults = emptyList()
                                        searchQuery = place.displayNameKa
                                        focusManager.clearFocus()
                                        val est = AirInterpolator.estimateForPoint(
                                            lat = place.lat,
                                            lon = place.lon,
                                            labelKa = place.displayNameKa,
                                            stations = state.stations
                                        )
                                        focusedStation = null
                                        tappedPointEstimate = est
                                        mapViewRef?.controller?.animateTo(GeoPoint(place.lat, place.lon))
                                        mapViewRef?.controller?.setZoom(16.5)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = VeloColors.AccentTeal,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = place.displayNameKa,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = VeloColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (place.subtitleKa.isNotBlank()) {
                                        Text(
                                            text = place.subtitleKa,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VeloColors.TextMuted,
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

            // Google Map Layer & Overlay Toggle Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GoogleMapLayer.entries.forEach { layer ->
                    val selected = activeLayer == layer
                    FilterChip(
                        selected = selected,
                        onClick = { activeLayer = layer },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = { Text(layer.labelKa, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VeloColors.AccentTeal,
                            selectedLabelColor = VeloColors.Background,
                            selectedLeadingIconColor = VeloColors.Background,
                            containerColor = VeloColors.Background.copy(alpha = 0.9f),
                            labelColor = VeloColors.TextPrimary
                        )
                    )
                }

                FilterChip(
                    selected = showClimbsOverlay,
                    onClick = { showClimbsOverlay = !showClimbsOverlay },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Terrain,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = { Text("აღმართები", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFF0E641).copy(alpha = 0.25f),
                        selectedLabelColor = Color(0xFFF0E641),
                        selectedLeadingIconColor = Color(0xFFF0E641),
                        containerColor = VeloColors.Background.copy(alpha = 0.9f),
                        labelColor = VeloColors.TextSecondary
                    )
                )

                FilterChip(
                    selected = showParksOverlay,
                    onClick = { showParksOverlay = !showParksOverlay },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Park,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = { Text("პარკები", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VeloColors.AccentGreen.copy(alpha = 0.3f),
                        selectedLabelColor = VeloColors.AccentTeal,
                        selectedLeadingIconColor = VeloColors.AccentTeal,
                        containerColor = VeloColors.Background.copy(alpha = 0.9f),
                        labelColor = VeloColors.TextSecondary
                    )
                )
            }

            // Pollutant Filter Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = state.mapFilterPollutant == null,
                    onClick = { onFilterPollutant(null) },
                    label = { Text("ყველა", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VeloColors.SurfaceElevated,
                        selectedLabelColor = VeloColors.AccentTeal,
                        containerColor = VeloColors.Background.copy(alpha = 0.85f),
                        labelColor = VeloColors.TextSecondary
                    )
                )
                PollutantType.entries.forEach { pType ->
                    val selected = state.mapFilterPollutant == pType
                    FilterChip(
                        selected = selected,
                        onClick = { onFilterPollutant(pType) },
                        label = { Text(pType.symbol, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VeloColors.SurfaceElevated,
                            selectedLabelColor = VeloColors.AccentTeal,
                            containerColor = VeloColors.Background.copy(alpha = 0.85f),
                            labelColor = VeloColors.TextSecondary
                        )
                    )
                }
            }
        }

        // Right-side My Location + Zoom Controls (+ / -)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = {
                    onRequestMyLocation()
                    state.userLatLon?.let { (lat, lon) ->
                        mapViewRef?.controller?.animateTo(GeoPoint(lat, lon))
                        mapViewRef?.controller?.setZoom(15.5)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                color = VeloColors.Background.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.6f)),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = "ჩემი ლოკაცია", tint = VeloColors.AccentTeal)
                }
            }
            Surface(
                onClick = { mapViewRef?.controller?.zoomIn() },
                shape = RoundedCornerShape(12.dp),
                color = VeloColors.Background.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, VeloColors.Border),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, contentDescription = "გადიდება", tint = VeloColors.TextPrimary)
                }
            }
            Surface(
                onClick = { mapViewRef?.controller?.zoomOut() },
                shape = RoundedCornerShape(12.dp),
                color = VeloColors.Background.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, VeloColors.Border),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Remove, contentDescription = "დაპატარავება", tint = VeloColors.TextPrimary)
                }
            }
        }

        // Bottom Popups & Legend
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val st = focusedStation
            val pt = tappedPointEstimate
            val route = activeRoute

            if (route != null) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = VeloColors.Surface.copy(alpha = 0.97f)),
                    border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.75f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "🧭 მარშრუტი: ${route.destinationNameKa}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VeloColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${route.mode.emoji} ${String.format("%.1f", route.distanceKm)} კმ • ~${route.durationMin} წთ" +
                                        (route.avgAirScore?.let { " • ჰაერი: ~$it/100" } ?: ""),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VeloColors.AccentTeal
                                )
                            }
                            IconButton(onClick = { activeRoute = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "გასუფთავება", tint = VeloColors.TextSecondary)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NavTravelMode.entries.forEach { m ->
                                val sel = route.mode == m
                                FilterChip(
                                    selected = sel,
                                    onClick = {
                                        navMode = m
                                        buildRouteTo(route.toLat, route.toLon, route.destinationNameKa, m)
                                    },
                                    label = { Text("${m.emoji} ${m.labelKa}", style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VeloColors.AccentTeal.copy(alpha = 0.2f),
                                        selectedLabelColor = VeloColors.AccentTeal,
                                        containerColor = VeloColors.SurfaceElevated,
                                        labelColor = VeloColors.TextSecondary
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Button(
                                onClick = { launchTurnByTurn(route.toLat, route.toLon, route.mode) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VeloColors.AccentTeal,
                                    contentColor = VeloColors.Background
                                )
                            ) {
                                Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ნავიგაცია", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            } else if (pt != null) {
                val accent = pt.overallLevel.color
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = VeloColors.Surface.copy(alpha = 0.97f)),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pt.labelKa,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VeloColors.TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${String.format("%.5f", pt.lat)}, ${String.format("%.5f", pt.lon)}" +
                                        (pt.elevationM?.let { " • ~$it მ" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeloColors.TextMuted
                                )
                            }
                            IconButton(onClick = {
                                tappedPointEstimate = null
                                onClearMapTarget()
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "დახურვა",
                                    tint = VeloColors.TextSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accent.copy(alpha = 0.18f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsBike,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "ველო: ~${pt.cycling.score}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accent
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = VeloColors.AccentGreen.copy(alpha = 0.18f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsWalk,
                                        contentDescription = null,
                                        tint = VeloColors.AccentTeal,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "სეირნობა: ~${pt.walking.score}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VeloColors.AccentTeal
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accent
                            ) {
                                Text(
                                    text = pt.overallLevel.shortKa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = pt.overallLevel.onColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(PollutantType.PM25, PollutantType.PM10, PollutantType.NO2).forEach { pType ->
                                val r = pt.estimatedPollutants[pType]
                                if (r?.latestValue != null) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = VeloColors.SurfaceElevated
                                    ) {
                                        Text(
                                            text = "${pType.symbol}: ~${String.format("%.1f", r.latestValue)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = r.level.color,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "უახლოესი სადგური: ${pt.nearestStationName} (${String.format("%.1f", pt.nearestStationDistanceKm)} კმ)",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloColors.TextMuted
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { buildRouteTo(pt.lat, pt.lon, pt.labelKa, NavTravelMode.BIKE) },
                                enabled = !isRouting,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 7.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VeloColors.AccentTeal,
                                    contentColor = VeloColors.Background
                                )
                            ) {
                                Text(if (isRouting) "ითვლება..." else "🚲 ველო-გზა", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { buildRouteTo(pt.lat, pt.lon, pt.labelKa, NavTravelMode.WALK) },
                                enabled = !isRouting,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 7.dp),
                                border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.5f))
                            ) {
                                Text("🚶 ფეხით გზა", style = MaterialTheme.typography.labelMedium, color = VeloColors.AccentTeal)
                            }
                        }
                    }
                }
            } else if (st != null) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = VeloColors.Surface.copy(alpha = 0.97f)),
                    border = BorderStroke(1.dp, st.overallLevel.color.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${st.cityKa} • ${st.code}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = st.overallLevel.color
                                )
                                Text(
                                    text = st.displayName(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VeloColors.TextPrimary
                                )
                                Text(
                                    text = st.lastUpdated.formatGeorgiaTime(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeloColors.TextMuted
                                )
                            }
                            IconButton(onClick = { focusedStation = null }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "დახურვა",
                                    tint = VeloColors.TextSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = st.overallLevel.color.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "ველო: ${st.cycling.score} • სეირნობა: ${st.walking.score}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = st.overallLevel.color,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Text(
                                text = st.cycling.verdictKa,
                                style = MaterialTheme.typography.bodySmall,
                                color = VeloColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSelectStationForHome(st) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 8.dp),
                                border = BorderStroke(1.dp, VeloColors.Border)
                            ) {
                                Text("მთავარზე არჩევა", style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = { buildRouteTo(st.lat, st.lon, st.displayName(), navMode) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VeloColors.AccentTeal,
                                    contentColor = VeloColors.Background
                                )
                            ) {
                                Text("🧭 გზა აქამდე", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Legend Bar
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VeloColors.Background.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, VeloColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        AqiLevel.GOOD,
                        AqiLevel.FAIR,
                        AqiLevel.MODERATE,
                        AqiLevel.POOR,
                        AqiLevel.VERY_POOR
                    ).forEach { lvl ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(lvl.color)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = lvl.shortKa,
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun createAqiMarkerDrawable(
    context: android.content.Context,
    fillColor: Int,
    textColor: Int,
    label: String,
    isCustomPin: Boolean
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = ((if (isCustomPin) 42 else 36) * density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = (sizePx / 2f) - (3f * density)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isCustomPin) android.graphics.Color.WHITE else android.graphics.Color.parseColor("#0A101D")
        style = Paint.Style.FILL
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    val isEmoji = label.any { Character.getType(it) == Character.SURROGATE.toInt() || it.code > 0x2600 }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = (if (isEmoji) 18f else if (isCustomPin) 11f else 11.5f) * density
        textAlign = Paint.Align.CENTER
        isFakeBoldText = !isEmoji
    }

    canvas.drawCircle(cx, cy, radius + 2.5f * density, borderPaint)
    canvas.drawCircle(cx, cy, radius, fillPaint)
    val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(label, cx, textY, textPaint)

    return BitmapDrawable(context.resources, bitmap)
}

private fun createBadgeMarkerDrawable(
    context: android.content.Context,
    fillColor: Int,
    borderColor: Int,
    textColor: Int,
    label: String
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = 10f * density
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    val padX = 8f * density
    val w = (textPaint.measureText(label) + padX * 2).toInt().coerceAtLeast((36 * density).toInt())
    val h = (24 * density).toInt()
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val rect = android.graphics.RectF(1.5f * density, 1.5f * density, w - 1.5f * density, h - 1.5f * density)
    val r = h / 2f

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = borderColor
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * density
    }

    canvas.drawRoundRect(rect, r, r, fillPaint)
    canvas.drawRoundRect(rect, r, r, strokePaint)
    val textY = h / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(label, w / 2f, textY, textPaint)
    return BitmapDrawable(context.resources, bitmap)
}
