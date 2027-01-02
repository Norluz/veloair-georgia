package ge.veloair.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import ge.veloair.app.alerts.AlertSoundManager
import ge.veloair.app.data.AirInterpolator
import ge.veloair.app.data.AqiLevel
import ge.veloair.app.data.ComputedRoute
import ge.veloair.app.data.DeviceLocationHelper
import ge.veloair.app.data.GeoPlaceResult
import ge.veloair.app.data.GeorgianCyclingClimbs
import ge.veloair.app.data.GeorgianWalkingSpots
import ge.veloair.app.data.NavTravelMode
import ge.veloair.app.data.PlaceGeocoder
import ge.veloair.app.data.PointAirEstimate
import ge.veloair.app.data.PollutantType
import ge.veloair.app.data.RouteNavigator
import ge.veloair.app.data.StationData
import ge.veloair.app.data.UserContextMode
import ge.veloair.app.data.formatGeorgiaTime
import ge.veloair.app.ui.AirUiState
import ge.veloair.app.ui.theme.VeloColors
import kotlinx.coroutines.delay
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
import kotlin.math.roundToInt

private enum class GoogleMapLayer(
    val labelKa: String,
    val lyrs: String,
    val maxZoom: Int,
    val tilePx: Int,
    val scaleParam: Int
) {
    CLEAN_MAP("სუფთა რუკა", "m", 20, 512, 2),
    SATELLITE("სატელიტი", "y", 20, 512, 2)
}

private fun createGoogleTileSource(layer: GoogleMapLayer): OnlineTileSourceBase {
    return object : OnlineTileSourceBase(
        "GoogleHiDPI_${layer.name}_KA",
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

private fun formatDistKa(meters: Double): String {
    return if (meters >= 1000.0) {
        String.format("%.1f კმ", meters / 1000.0)
    } else {
        "${meters.roundToInt().coerceAtLeast(10)} მ"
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
    val density = LocalDensity.current.density

    var activeLayer by remember { mutableStateOf(GoogleMapLayer.CLEAN_MAP) }
    var showClimbsOverlay by remember { mutableStateOf(false) }
    var showParksOverlay by remember { mutableStateOf(false) }
    var is3DMode by remember { mutableStateOf(true) }

    var focusedStation by remember { mutableStateOf<StationData?>(null) }
    var tappedPointEstimate by remember { mutableStateOf<PointAirEstimate?>(state.mapFocusTarget) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var lastOverlayKey by remember { mutableStateOf<String?>(null) }

    // Travel mode mirrors user's selected startup context by default
    var navMode by remember(state.userContextMode) {
        mutableStateOf(
            when (state.userContextMode) {
                UserContextMode.TRANSPORT -> NavTravelMode.CAR
                UserContextMode.WALKING -> NavTravelMode.WALK
                else -> NavTravelMode.BIKE
            }
        )
    }
    var activeRoute by remember { mutableStateOf<ComputedRoute?>(null) }
    var isRouting by remember { mutableStateOf(false) }

    // Full In-App Turn-by-Turn Navigation state (no external app redirect!)
    var isNavigating by remember { mutableStateOf(false) }
    var currentStepIndex by remember { mutableIntStateOf(0) }
    var liveNavLatLon by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var remainingKm by remember { mutableStateOf(0.0) }
    var remainingMin by remember { mutableIntStateOf(0) }
    var distToNextStepM by remember { mutableStateOf(0.0) }
    var arrived by remember { mutableStateOf(false) }

    val mapTilt by animateFloatAsState(
        targetValue = if (is3DMode) 22f else 0f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "map_tilt_3d"
    )
    val mapScale by animateFloatAsState(
        targetValue = if (is3DMode) 1.09f else 1f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "map_scale_3d"
    )

    fun stopInAppNavigation() {
        isNavigating = false
        arrived = false
        currentStepIndex = 0
        mapViewRef?.mapOrientation = 0f
        mapViewRef?.keepScreenOn = false
    }

    fun startInAppNavigation(route: ComputedRoute) {
        isNavigating = true
        is3DMode = true
        arrived = false
        currentStepIndex = 0
        remainingKm = route.distanceKm
        remainingMin = route.durationMin
        distToNextStepM = route.steps.firstOrNull()?.distanceM ?: 0.0
        val start = state.userLatLon ?: (route.fromLat to route.fromLon)
        liveNavLatLon = start
        mapViewRef?.keepScreenOn = true
        mapViewRef?.controller?.animateTo(GeoPoint(start.first, start.second))
        mapViewRef?.controller?.setZoom(17.5)
    }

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
            isNavigating = false
            arrived = false
            currentStepIndex = 0
            isRouting = false
            if (route != null) {
                val mid = route.points[route.points.size / 2]
                mapViewRef?.mapOrientation = 0f
                mapViewRef?.controller?.animateTo(GeoPoint(mid.first, mid.second))
                mapViewRef?.controller?.setZoom(13.8)
            }
        }
    }

    // Continuous live GPS tracking loop during in-app navigation
    LaunchedEffect(isNavigating, activeRoute) {
        val route = activeRoute
        if (!isNavigating || route == null) {
            mapViewRef?.keepScreenOn = false
            return@LaunchedEffect
        }
        mapViewRef?.keepScreenOn = true
        while (isNavigating) {
            val freshLoc = DeviceLocationHelper.getCurrentLocation(context)
            val currentPos = freshLoc ?: liveNavLatLon ?: state.userLatLon ?: (route.fromLat to route.fromLon)
            liveNavLatLon = currentPos

            val destDistKm = AirInterpolator.haversineKm(currentPos.first, currentPos.second, route.toLat, route.toLon)
            remainingKm = destDistKm.coerceAtLeast(0.0)
            remainingMin = when (route.mode) {
                NavTravelMode.BIKE -> (destDistKm / 16.0 * 60.0).roundToInt().coerceAtLeast(1)
                NavTravelMode.WALK -> (destDistKm / 4.8 * 60.0).roundToInt().coerceAtLeast(1)
                NavTravelMode.CAR -> (destDistKm / 32.0 * 60.0).roundToInt().coerceAtLeast(1)
            }

            if (destDistKm * 1000.0 <= 40.0 && !arrived) {
                arrived = true
                currentStepIndex = (route.steps.size - 1).coerceAtLeast(0)
                AlertSoundManager.play(context, state.alertSettings.soundPreset)
            } else if (route.steps.isNotEmpty() && currentStepIndex < route.steps.lastIndex) {
                val targetStep = route.steps[currentStepIndex + 1]
                val dM = AirInterpolator.haversineKm(currentPos.first, currentPos.second, targetStep.lat, targetStep.lon) * 1000.0
                distToNextStepM = dM
                if (dM <= 35.0) {
                    currentStepIndex++
                    AlertSoundManager.play(context, state.alertSettings.soundPreset)
                }
                val bearing = RouteNavigator.bearingDegrees(currentPos.first, currentPos.second, targetStep.lat, targetStep.lon)
                mapViewRef?.mapOrientation = -bearing
            }

            if (freshLoc != null) {
                mapViewRef?.controller?.animateTo(GeoPoint(currentPos.first, currentPos.second))
            }
            delay(2500L)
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
            mapViewRef?.controller?.setZoom(15.0)
        }
    }

    LaunchedEffect(state.selectedCity) {
        if (state.mapFocusTarget == null && !isNavigating) {
            state.selectedStation?.let { st ->
                mapViewRef?.controller?.animateTo(GeoPoint(st.lat, st.lon))
                mapViewRef?.controller?.setZoom(13.0)
            }
        }
    }

    DisposableEffect(Unit) {
        Configuration.getInstance().apply {
            userAgentValue = "Mozilla/5.0 (Linux; Android 14) ihaeri/3.8"
            cacheMapTileCount = 48
            tileDownloadThreads = 4
            tileFileSystemThreads = 4
        }
        onDispose {
            mapViewRef?.keepScreenOn = false
        }
    }

    DisposableEffect(mapViewRef) {
        val mv = mapViewRef
        mv?.onResume()
        onDispose {
            mv?.keepScreenOn = false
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFE8EEF5))
    ) {
        // Crisp HiDPI 3D-tilted MapView container
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationX = mapTilt
                    scaleX = mapScale
                    scaleY = mapScale
                    cameraDistance = 28f * density
                },
            factory = { ctx ->
                MapView(ctx).apply {
                    setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                    setTileSource(tileSources[activeLayer])
                    setMultiTouchControls(true)
                    isTilesScaledToDpi = false
                    isFlingEnabled = true
                    minZoomLevel = 6.5
                    maxZoomLevel = activeLayer.maxZoom.toDouble()
                    controller.setZoom(if (state.mapFocusTarget != null) 15.0 else 13.0)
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

                val effectiveGps = if (isNavigating) (liveNavLatLon ?: state.userLatLon) else state.userLatLon
                val overlayKey = "${state.stations.size}|${state.mapFilterPollutant?.name}|$showClimbsOverlay|$showParksOverlay|${tappedPointEstimate?.lat}|${tappedPointEstimate?.lon}|${tappedPointEstimate?.labelKa}|$effectiveGps|${state.userContextMode.name}|${activeRoute?.toLat}|${activeRoute?.toLon}|${activeRoute?.mode?.name}|$isNavigating"
                if (overlayKey == lastOverlayKey) return@AndroidView
                lastOverlayKey = overlayKey

                mapView.overlays.clear()

                // Draw active route polyline with crisp white casing + rich teal core
                val route = activeRoute
                if (route != null && route.points.size >= 2) {
                    val geoPts = route.points.map { GeoPoint(it.first, it.second) }
                    val casing = Polyline(mapView).apply {
                        setPoints(geoPts)
                        outlinePaint.color = android.graphics.Color.WHITE
                        outlinePaint.strokeWidth = 15f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                    }
                    val core = Polyline(mapView).apply {
                        setPoints(geoPts)
                        outlinePaint.color = android.graphics.Color.parseColor("#0D9488")
                        outlinePaint.strokeWidth = 10f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                    }
                    mapView.overlays.add(casing)
                    mapView.overlays.add(core)

                    // Destination flag pin
                    val destMarker = Marker(mapView).apply {
                        position = GeoPoint(route.toLat, route.toLon)
                        title = route.destinationNameKa
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = createAqiMarkerDrawable(
                            context = context,
                            fillColor = android.graphics.Color.parseColor("#0F172A"),
                            textColor = android.graphics.Color.WHITE,
                            label = "🏁",
                            isCustomPin = true
                        )
                    }
                    mapView.overlays.add(destMarker)
                }

                // Tap ANY building, street, or point on the map
                val tapOverlay = MapEventsOverlay(object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                        if (p == null || isNavigating) return false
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

                // Optional: Cycling Climbs markers (OFF by default for cleaner map)
                if (showClimbsOverlay && !isNavigating) {
                    GeorgianCyclingClimbs.all.forEach { climb ->
                        val marker = Marker(mapView).apply {
                            position = GeoPoint(climb.lat, climb.lon)
                            title = climb.nameKa
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = createBadgeMarkerDrawable(
                                context = context,
                                fillColor = android.graphics.Color.parseColor("#0F172A"),
                                borderColor = android.graphics.Color.parseColor("#F59E0B"),
                                textColor = android.graphics.Color.parseColor("#FDE68A"),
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

                // Optional: Green Walking Parks markers (OFF by default for cleaner map)
                if (showParksOverlay && !isNavigating) {
                    GeorgianWalkingSpots.parksAndZones.forEach { park ->
                        val marker = Marker(mapView).apply {
                            position = GeoPoint(park.lat, park.lon)
                            title = park.nameKa
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = createBadgeMarkerDrawable(
                                context = context,
                                fillColor = android.graphics.Color.parseColor("#065F46"),
                                borderColor = android.graphics.Color.parseColor("#6EE7B7"),
                                textColor = android.graphics.Color.WHITE,
                                label = "🌳 პარკი"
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

                // Official monitoring station markers
                if (!isNavigating) {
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
                                textColor = Color.White.toArgb(),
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
                }

                // User's live GPS marker — matches selected startup mode (🏠, 🚴, 🚶, 🚗, 🏃)
                if (effectiveGps != null) {
                    val myEmoji = state.userContextMode.emoji
                    val gpsMarker = Marker(mapView).apply {
                        position = GeoPoint(effectiveGps.first, effectiveGps.second)
                        title = "ჩემი ლოკაცია (${state.userContextMode.shortKa})"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = createAqiMarkerDrawable(
                            context = context,
                            fillColor = android.graphics.Color.parseColor("#0D9488"),
                            textColor = android.graphics.Color.WHITE,
                            label = myEmoji,
                            isCustomPin = true
                        )
                    }
                    mapView.overlays.add(gpsMarker)
                }

                // Selected custom point / searched building pin
                val customPt = tappedPointEstimate
                if (customPt != null && !isNavigating) {
                    val customMarker = Marker(mapView).apply {
                        position = GeoPoint(customPt.lat, customPt.lon)
                        title = customPt.labelKa
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = createAqiMarkerDrawable(
                            context = context,
                            fillColor = customPt.overallLevel.color.toArgb(),
                            textColor = Color.White.toArgb(),
                            label = "~${customPt.cycling.score}",
                            isCustomPin = true
                        )
                    }
                    mapView.overlays.add(customMarker)
                }

                mapView.invalidate()
            }
        )

        // TOP OVERLAY: Either Live Turn-by-Turn Banner OR Clean Search & Layer Controls
        val navRoute = activeRoute
        if (isNavigating && navRoute != null) {
            val step = navRoute.steps.getOrNull(currentStepIndex)
            val nextStep = navRoute.steps.getOrNull(currentStepIndex + 1)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF0F172A).copy(alpha = 0.96f),
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = 10.dp, start = 12.dp, end = 12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF10B981),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = if (arrived) "🏁" else (step?.arrowEmoji ?: "⬆️"), fontSize = 26.sp)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (arrived) {
                                    "მიხვედით ადგილზე!"
                                } else {
                                    val d = if (distToNextStepM > 0) distToNextStepM else (step?.distanceM ?: 0.0)
                                    "${formatDistKa(d)} • ${step?.instructionKa ?: "იმოძრავეთ პირდაპირ"}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val street = step?.streetKa.orEmpty()
                            if (street.isNotBlank()) {
                                Text(
                                    text = street,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFA7F3D0),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (navRoute.steps.size > 1) {
                            Row {
                                IconButton(
                                    onClick = { if (currentStepIndex > 0) currentStepIndex-- },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "წინა", tint = Color.White)
                                }
                                IconButton(
                                    onClick = { if (currentStepIndex < navRoute.steps.lastIndex) currentStepIndex++ },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = "შემდეგი", tint = Color.White)
                                }
                            }
                        }
                    }

                    if (!arrived && nextStep != null) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                        Text(
                            text = "შემდეგ: ${nextStep.arrowEmoji} ${nextStep.instructionKa}" +
                                if (nextStep.streetKa.isNotBlank()) " — ${nextStep.streetKa}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp, start = 12.dp, end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // High-contrast Building / Street / Address Search Box
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VeloColors.Surface.copy(alpha = 0.96f),
                    shadowElevation = 4.dp,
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
                                    text = "მოძებნე შენობა, ქუჩა, ობიექტი...",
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
                                                color = VeloColors.TextSecondary,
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

                // Clean High-Contrast Map Layer & Overlay Chips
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
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White,
                                containerColor = VeloColors.Surface.copy(alpha = 0.96f),
                                labelColor = VeloColors.TextPrimary
                            )
                        )
                    }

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
                            selectedContainerColor = Color(0xFF059669),
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White,
                            containerColor = VeloColors.Surface.copy(alpha = 0.96f),
                            labelColor = VeloColors.TextPrimary
                        )
                    )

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
                            selectedContainerColor = Color(0xFFD97706),
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White,
                            containerColor = VeloColors.Surface.copy(alpha = 0.96f),
                            labelColor = VeloColors.TextPrimary
                        )
                    )
                }

                // High-contrast Pollutant Filter Strip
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
                            selectedContainerColor = Color(0xFF0F172A),
                            selectedLabelColor = Color.White,
                            containerColor = VeloColors.Surface.copy(alpha = 0.95f),
                            labelColor = VeloColors.TextPrimary
                        )
                    )
                    PollutantType.entries.forEach { pType ->
                        val selected = state.mapFilterPollutant == pType
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterPollutant(pType) },
                            label = { Text(pType.symbol, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF0F172A),
                                selectedLabelColor = Color.White,
                                containerColor = VeloColors.Surface.copy(alpha = 0.95f),
                                labelColor = VeloColors.TextPrimary
                            )
                        )
                    }
                }
            }
        }

        // Right-side 3D/2D Toggle + My Location + Zoom Controls
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = { is3DMode = !is3DMode },
                shape = RoundedCornerShape(12.dp),
                color = if (is3DMode) Color(0xFF0F172A) else VeloColors.Surface.copy(alpha = 0.96f),
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, if (is3DMode) Color(0xFF10B981) else VeloColors.Border),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (is3DMode) "3D" else "2D",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (is3DMode) Color(0xFF6EE7B7) else VeloColors.TextPrimary
                    )
                }
            }
            Surface(
                onClick = {
                    onRequestMyLocation()
                    val pos = liveNavLatLon ?: state.userLatLon
                    pos?.let { (lat, lon) ->
                        mapViewRef?.controller?.animateTo(GeoPoint(lat, lon))
                        mapViewRef?.controller?.setZoom(if (isNavigating) 17.5 else 15.8)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                color = VeloColors.Surface.copy(alpha = 0.96f),
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.65f)),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = "ჩემი ლოკაცია", tint = VeloColors.AccentTeal)
                }
            }
            Surface(
                onClick = { mapViewRef?.controller?.zoomIn() },
                shape = RoundedCornerShape(12.dp),
                color = VeloColors.Surface.copy(alpha = 0.96f),
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, VeloColors.Border),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, contentDescription = "გადიდება", tint = VeloColors.TextPrimary)
                }
            }
            Surface(
                onClick = { mapViewRef?.controller?.zoomOut() },
                shape = RoundedCornerShape(12.dp),
                color = VeloColors.Surface.copy(alpha = 0.96f),
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, VeloColors.Border),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Remove, contentDescription = "დაპატარავება", tint = VeloColors.TextPrimary)
                }
            }
        }

        // Bottom Popups & Live Navigation HUD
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

            if (isNavigating && route != null) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = VeloColors.Surface.copy(alpha = 0.98f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    border = BorderStroke(1.dp, VeloColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (arrived) "ჩამოხვედით! 🎉" else "~$remainingMin წთ • ${String.format("%.1f", remainingKm)} კმ",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = VeloColors.TextPrimary
                            )
                            Text(
                                text = "${route.mode.emoji} ${route.destinationNameKa}" +
                                    (route.avgAirScore?.let { " • 🌿 $it/100" } ?: ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = { stopInAppNavigation() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFDC2626),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("დასრულება", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            } else if (route != null) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = VeloColors.Surface.copy(alpha = 0.98f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
                    border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.65f)),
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
                                    fontWeight = FontWeight.SemiBold,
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
                            IconButton(onClick = {
                                stopInAppNavigation()
                                activeRoute = null
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = "გასუფთავება", tint = VeloColors.TextSecondary)
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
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
                                        selectedContainerColor = VeloColors.AccentTeal.copy(alpha = 0.16f),
                                        selectedLabelColor = VeloColors.AccentTeal,
                                        containerColor = VeloColors.SurfaceElevated,
                                        labelColor = VeloColors.TextPrimary
                                    )
                                )
                            }
                        }

                        Button(
                            onClick = { startInAppNavigation(route) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VeloColors.AccentTeal,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("აპლიკაციაშივე ნავიგაციის დაწყება", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            } else if (pt != null) {
                val accent = pt.overallLevel.color
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = VeloColors.Surface.copy(alpha = 0.98f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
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
                                    fontWeight = FontWeight.SemiBold,
                                    color = VeloColors.TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${String.format("%.5f", pt.lat)}, ${String.format("%.5f", pt.lon)}" +
                                        (pt.elevationM?.let { " • ~$it მ" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeloColors.TextSecondary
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
                                color = accent.copy(alpha = 0.14f)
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
                                color = Color(0xFF059669).copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsWalk,
                                        contentDescription = null,
                                        tint = Color(0xFF059669),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "სეირნობა: ~${pt.walking.score}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF059669)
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
                                    color = Color.White,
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
                            color = VeloColors.TextSecondary
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { buildRouteTo(pt.lat, pt.lon, pt.labelKa, navMode) },
                                enabled = !isRouting,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VeloColors.AccentTeal,
                                    contentColor = Color.White
                                )
                            ) {
                                Text(
                                    if (isRouting) "ითვლება..." else "${navMode.emoji} გზის აგება",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            OutlinedButton(
                                onClick = { buildRouteTo(pt.lat, pt.lon, pt.labelKa, NavTravelMode.WALK) },
                                enabled = !isRouting,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 8.dp),
                                border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.55f))
                            ) {
                                Text("🚶 ფეხით გზა", style = MaterialTheme.typography.labelMedium, color = VeloColors.AccentTeal)
                            }
                        }
                    }
                }
            } else if (st != null) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = VeloColors.Surface.copy(alpha = 0.98f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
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
                                    fontWeight = FontWeight.SemiBold,
                                    color = VeloColors.TextPrimary
                                )
                                Text(
                                    text = st.lastUpdated.formatGeorgiaTime(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeloColors.TextSecondary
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
                                color = st.overallLevel.color.copy(alpha = 0.14f)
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
                                Text("მთავარზე არჩევა", style = MaterialTheme.typography.labelMedium, color = VeloColors.TextPrimary)
                            }
                            Button(
                                onClick = { buildRouteTo(st.lat, st.lon, st.displayName(), navMode) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VeloColors.AccentTeal,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("🧭 გზა აქამდე", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Legend Bar (hidden during active turn-by-turn navigation for unobstructed 3D view)
            if (!isNavigating) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VeloColors.Surface.copy(alpha = 0.96f),
                    shadowElevation = 3.dp,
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
}

private fun createAqiMarkerDrawable(
    context: android.content.Context,
    fillColor: Int,
    textColor: Int,
    label: String,
    isCustomPin: Boolean
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = ((if (isCustomPin) 44 else 38) * density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = (sizePx / 2f) - (3.5f * density)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
        setShadowLayer(4f * density, 0f, 1.5f * density, android.graphics.Color.argb(65, 15, 23, 42))
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    val isEmoji = label.any { Character.getType(it) == Character.SURROGATE.toInt() || it.code > 0x2600 }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = (if (isEmoji) 19f else if (isCustomPin) 11f else 11.5f) * density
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
    val w = (textPaint.measureText(label) + padX * 2).toInt().coerceAtLeast((40 * density).toInt())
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
