package ge.veloair.app.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas as ComposeCanvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path as ComposePath
import androidx.compose.ui.graphics.PathEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ge.veloair.app.alerts.AlertSoundManager
import ge.veloair.app.data.AirInterpolator
import ge.veloair.app.data.AqiLevel
import ge.veloair.app.data.BusStopInfo
import ge.veloair.app.data.BusStopService
import ge.veloair.app.data.ComputedRoute
import ge.veloair.app.data.DeviceLocationHelper
import ge.veloair.app.data.GeoPlaceResult
import ge.veloair.app.data.GeorgianCyclingClimbs
import ge.veloair.app.data.GeorgianWalkingSpots
import ge.veloair.app.data.LegalComplianceInfo
import ge.veloair.app.data.LiveBusArrival
import ge.veloair.app.data.LiveBusVehicle
import ge.veloair.app.data.LiveCrowdRadar
import ge.veloair.app.data.MapObjectsService
import ge.veloair.app.data.NavTravelMode
import ge.veloair.app.data.ParkBusyness
import ge.veloair.app.data.PinnedDwellSpot
import ge.veloair.app.data.PlaceGeocoder
import ge.veloair.app.data.PointAirEstimate
import ge.veloair.app.data.PollutantType
import ge.veloair.app.data.RoadsidePoi
import ge.veloair.app.data.RouteDirectionBundle
import ge.veloair.app.data.RouteNavigator
import ge.veloair.app.data.RouteSearchEtaResult
import ge.veloair.app.data.StationData
import ge.veloair.app.data.StationaryTracker
import ge.veloair.app.data.TrafficSignalPoint
import ge.veloair.app.data.TtcRouteRef
import ge.veloair.app.data.UsAqiCalculator
import ge.veloair.app.data.UserContextMode
import ge.veloair.app.data.WeatherSnapshot
import ge.veloair.app.data.formatGeorgiaTime
import ge.veloair.app.ui.AirUiState
import ge.veloair.app.ui.theme.VeloColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.BackgroundLayer
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterSource
import org.maplibre.android.style.sources.TileSet
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import kotlin.math.roundToInt

private const val SAT_SOURCE_ID = "ihaeri-sat-src"
private const val SAT_LAYER_ID = "ihaeri-sat-layer"

private const val RELIEF_SOURCE_ID = "ihaeri-relief-src"
private const val RELIEF_LAYER_ID = "ihaeri-relief-layer"

private const val HILLSHADE_SOURCE_ID = "ihaeri-hillshade-src"
private const val HILLSHADE_LAYER_ID = "ihaeri-hillshade-layer"

private const val ROUTE_SOURCE_ID = "ihaeri-route-src"
private const val ROUTE_CASING_LAYER_ID = "ihaeri-route-casing"
private const val ROUTE_CORE_LAYER_ID = "ihaeri-route-core"

private const val CLIMBS_SOURCE_ID = "ihaeri-climbs-src"
private const val CLIMBS_LAYER_ID = "ihaeri-climbs-layer"

private const val PARKS_SOURCE_ID = "ihaeri-parks-src"
private const val PARKS_LAYER_ID = "ihaeri-parks-layer"

private const val BUS_STOPS_SOURCE_ID = "ihaeri-bus-src"
private const val BUS_STOPS_LAYER_ID = "ihaeri-bus-layer"

private const val BUS_ROUTE_SOURCE_ID = "ihaeri-bus-route-src"
private const val BUS_ROUTE_GLOW_LAYER_ID = "ihaeri-bus-route-glow"
private const val BUS_ROUTE_CASING_LAYER_ID = "ihaeri-bus-route-casing"
private const val BUS_ROUTE_LAYER_ID = "ihaeri-bus-route-layer"
private const val BUS_ROUTE_ARROWS_LAYER_ID = "ihaeri-bus-route-arrows"

private const val BUS_ROUTE_STOPS_SOURCE_ID = "ihaeri-bus-route-stops-src"
private const val BUS_ROUTE_STOPS_LAYER_ID = "ihaeri-bus-route-stops-layer"

private const val BUS_ROUTE_DEST_SOURCE_ID = "ihaeri-bus-route-dest-src"
private const val BUS_ROUTE_DEST_LAYER_ID = "ihaeri-bus-route-dest-layer"

private const val LIVE_BUS_SOURCE_ID = "ihaeri-live-bus-src"
private const val LIVE_BUS_DIR_SOURCE_ID = "ihaeri-live-bus-dir-src"
private const val LIVE_BUS_DIR_LAYER_ID = "ihaeri-live-bus-dir-layer"
private const val LIVE_BUS_LAYER_ID = "ihaeri-live-bus-layer"

private const val BUS_ROUTE_ARROW_ICON_ID = "ihaeri-route-chevron"
private const val LIVE_BUS_DIR_BUS_ICON_ID = "ihaeri-live-dir-bus"
private const val LIVE_BUS_DIR_MINI_ICON_ID = "ihaeri-live-dir-mini"

private const val STATIONS_SOURCE_ID = "ihaeri-stations-src"
private const val STATIONS_LAYER_ID = "ihaeri-stations-layer"

private const val CUSTOM_SOURCE_ID = "ihaeri-custom-src"
private const val CUSTOM_LAYER_ID = "ihaeri-custom-layer"

private const val DEST_SOURCE_ID = "ihaeri-dest-src"
private const val DEST_LAYER_ID = "ihaeri-dest-layer"

private const val USER_SOURCE_ID = "ihaeri-user-src"
private const val USER_LAYER_ID = "ihaeri-user-layer"

private const val DEST_ICON_ID = "ihaeri-dest-flag"
private const val TTC_BUS_ICON_ID = "ttc-bus-pin"
private const val TTC_BUS_ACTIVE_ICON_ID = "ttc-bus-pin-active"
private const val TTC_METRO_ICON_ID = "ttc-metro-pin"
private const val TTC_METRO_ACTIVE_ICON_ID = "ttc-metro-pin-active"
private const val TRAFFIC_LIGHTS_SOURCE_ID = "ihaeri-traffic-lights-src"
private const val TRAFFIC_LIGHTS_LAYER_ID = "ihaeri-traffic-lights-layer"
private const val TRAFFIC_LIGHT_ICON_ID = "ihaeri-traffic-light-icon"
private const val ROADSIDE_POIS_SOURCE_ID = "ihaeri-roadside-pois-src"
private const val ROADSIDE_POIS_LAYER_ID = "ihaeri-roadside-pois-layer"
private const val PINNED_SPOTS_SOURCE_ID = "ihaeri-pinned-spots-src"
private const val PINNED_SPOTS_LAYER_ID = "ihaeri-pinned-spots-layer"

private fun formatShortSecKa(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    return if (safe < 60L) "$safe წმ" else "${safe / 60L} წთ ${safe % 60L} წმ"
}

private enum class IhaeriMapStyle(
    val labelKa: String,
    val lightUrl: String,
    val darkUrl: String,
    val isSatelliteHybrid: Boolean,
    val isReliefMode: Boolean = false
) {
    RELIEF(
        "რელიეფი",
        "https://tiles.openfreemap.org/styles/liberty",
        "https://tiles.openfreemap.org/styles/liberty",
        isSatelliteHybrid = false,
        isReliefMode = true
    ),
    SAT_VECTOR_HYBRID(
        "სატელიტი + ვექტორი",
        "https://tiles.openfreemap.org/styles/liberty",
        "https://tiles.openfreemap.org/styles/liberty",
        isSatelliteHybrid = true,
        isReliefMode = false
    );

    fun urlFor(isDark: Boolean): String = if (isDark) darkUrl else lightUrl
}

private fun formatDistKa(meters: Double): String {
    return if (meters >= 1000.0) {
        String.format("%.1f კმ", meters / 1000.0)
    } else {
        "${meters.roundToInt().coerceAtLeast(10)} მ"
    }
}

private fun loadIhaeriMapStyle(
    map: MapLibreMap,
    styleMode: IhaeriMapStyle,
    isDark: Boolean,
    onReady: (Style) -> Unit
) {
    map.setStyle(Style.Builder().fromUri(styleMode.urlFor(isDark))) { style ->
        if (styleMode.isSatelliteHybrid) {
            // Pair high-res satellite raster underneath crisp vector roads & white-haloed street labels
            style.layers.forEach { layer ->
                when (layer) {
                    is BackgroundLayer,
                    is FillLayer,
                    is FillExtrusionLayer -> {
                        layer.setProperties(PropertyFactory.visibility(Property.NONE))
                    }
                    is LineLayer -> {
                        layer.setProperties(PropertyFactory.lineOpacity(0.75f))
                    }
                    is SymbolLayer -> {
                        val id = layer.id.lowercase()
                        if (id == "poi_transit" || id.contains("transit") || id.contains("bus")) {
                            layer.setProperties(PropertyFactory.visibility(Property.NONE))
                        } else {
                            layer.setProperties(
                                PropertyFactory.textColor(android.graphics.Color.WHITE),
                                PropertyFactory.textHaloColor(android.graphics.Color.parseColor("#E60F172A")),
                                PropertyFactory.textHaloWidth(2.0f)
                            )
                        }
                    }
                }
            }

            if (style.getSource(SAT_SOURCE_ID) == null) {
                // Legal Esri World Imagery (replaces undocumented Google tile endpoint for Play Store compliance)
                val satTileSet = TileSet(
                    "2.2.0",
                    "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"
                ).apply {
                    minZoom = 0f
                    maxZoom = 19f
                }
                style.addSource(RasterSource(SAT_SOURCE_ID, satTileSet, 256))
            }
            if (style.getLayer(SAT_LAYER_ID) == null) {
                style.addLayerAt(RasterLayer(SAT_LAYER_ID, SAT_SOURCE_ID), 0)
            }
        } else if (styleMode.isReliefMode) {
            // Google Maps-standard Day & Night architecture, roads & POIs (full buildings + shops in both modes!)
            val bgColor = if (isDark) android.graphics.Color.parseColor("#17212E") else android.graphics.Color.parseColor("#F1F3F4")
            val bldgFill = if (isDark) android.graphics.Color.parseColor("#243244") else android.graphics.Color.parseColor("#E2E6EA")
            val bldgOutline = if (isDark) android.graphics.Color.parseColor("#34465E") else android.graphics.Color.parseColor("#CBD2D9")
            val bldg3d = if (isDark) android.graphics.Color.parseColor("#2B3B50") else android.graphics.Color.parseColor("#DDE3EA")
            val waterFill = if (isDark) android.graphics.Color.parseColor("#122D48") else android.graphics.Color.parseColor("#AADAFF")
            val parkFill = if (isDark) android.graphics.Color.parseColor("#17362A") else android.graphics.Color.parseColor("#CEEAD6")
            val labelFg = if (isDark) android.graphics.Color.parseColor("#E8EEF5") else android.graphics.Color.parseColor("#202124")
            val labelHalo = if (isDark) android.graphics.Color.parseColor("#E6131C2B") else android.graphics.Color.parseColor("#F2FFFFFF")
            style.layers.forEach { layer ->
                val id = layer.id.lowercase()
                when (layer) {
                    is BackgroundLayer -> {
                        layer.setProperties(
                            PropertyFactory.visibility(Property.VISIBLE),
                            PropertyFactory.backgroundColor(bgColor)
                        )
                    }
                    is FillLayer -> {
                        when {
                            id.contains("building") -> layer.setProperties(
                                PropertyFactory.fillColor(bldgFill),
                                PropertyFactory.fillOutlineColor(bldgOutline),
                                PropertyFactory.fillOpacity(0.95f)
                            )
                            id.contains("water") -> layer.setProperties(
                                PropertyFactory.fillColor(waterFill),
                                PropertyFactory.fillOpacity(0.96f)
                            )
                            id.contains("park") || id.contains("wood") || id.contains("forest") || id.contains("grass") -> layer.setProperties(
                                PropertyFactory.fillColor(parkFill),
                                PropertyFactory.fillOpacity(if (isDark) 0.78f else 0.72f)
                            )
                            else -> layer.setProperties(PropertyFactory.visibility(Property.NONE))
                        }
                    }
                    is FillExtrusionLayer -> {
                        layer.setProperties(
                            PropertyFactory.fillExtrusionColor(bldg3d),
                            PropertyFactory.fillExtrusionOpacity(0.88f)
                        )
                    }
                    is LineLayer -> {
                        if (isDark && (id.contains("road") || id.contains("bridge") || id.contains("tunnel"))) {
                            when {
                                id.contains("casing") -> layer.setProperties(
                                    PropertyFactory.lineColor(android.graphics.Color.parseColor("#111926"))
                                )
                                id.contains("motorway") -> layer.setProperties(
                                    PropertyFactory.lineColor(android.graphics.Color.parseColor("#546E7A"))
                                )
                                id.contains("trunk") || id.contains("primary") -> layer.setProperties(
                                    PropertyFactory.lineColor(android.graphics.Color.parseColor("#475569"))
                                )
                                id.contains("secondary") || id.contains("tertiary") -> layer.setProperties(
                                    PropertyFactory.lineColor(android.graphics.Color.parseColor("#334155"))
                                )
                                id.contains("minor") || id.contains("street") || id.contains("service") -> layer.setProperties(
                                    PropertyFactory.lineColor(android.graphics.Color.parseColor("#2A3648"))
                                )
                            }
                        } else if (!isDark && (id.contains("road") || id.contains("bridge") || id.contains("tunnel")) && !id.contains("casing")) {
                            when {
                                id.contains("motorway") -> layer.setProperties(
                                    PropertyFactory.lineColor(android.graphics.Color.parseColor("#F59E0B"))
                                )
                                id.contains("trunk") || id.contains("primary") -> layer.setProperties(
                                    PropertyFactory.lineColor(android.graphics.Color.parseColor("#FDE68A"))
                                )
                                id.contains("secondary") || id.contains("tertiary") || id.contains("minor") || id.contains("street") -> layer.setProperties(
                                    PropertyFactory.lineColor(android.graphics.Color.WHITE)
                                )
                            }
                        }
                    }
                    is SymbolLayer -> {
                        // Hide duplicate basemap bus/transit pins — only ihaeri's sleek TTC icons should appear!
                        if (id == "poi_transit" || id.contains("transit") || id.contains("bus")) {
                            layer.setProperties(PropertyFactory.visibility(Property.NONE))
                        } else {
                            layer.setProperties(
                                PropertyFactory.textColor(labelFg),
                                PropertyFactory.textHaloColor(labelHalo),
                                PropertyFactory.textHaloWidth(2.0f)
                            )
                        }
                    }
                }
            }
            if (!isDark) {
                if (style.getSource(RELIEF_SOURCE_ID) == null) {
                    val reliefTiles = TileSet(
                        "2.2.0",
                        "https://services.arcgisonline.com/arcgis/rest/services/World_Shaded_Relief/MapServer/tile/{z}/{y}/{x}"
                    ).apply {
                        minZoom = 0f
                        maxZoom = 13f
                    }
                    style.addSource(RasterSource(RELIEF_SOURCE_ID, reliefTiles, 256))
                }
                if (style.getLayer(RELIEF_LAYER_ID) == null) {
                    style.addLayerAt(
                        RasterLayer(RELIEF_LAYER_ID, RELIEF_SOURCE_ID).withProperties(
                            PropertyFactory.rasterOpacity(0.50f)
                        ).apply { maxZoom = 14.5f },
                        1
                    )
                }
            }
            if (style.getSource(HILLSHADE_SOURCE_ID) == null) {
                val hillTiles = TileSet(
                    "2.2.0",
                    "https://services.arcgisonline.com/arcgis/rest/services/Elevation/World_Hillshade/MapServer/tile/{z}/{y}/{x}"
                ).apply {
                    minZoom = 0f
                    maxZoom = 14f
                }
                style.addSource(RasterSource(HILLSHADE_SOURCE_ID, hillTiles, 256))
            }
            if (style.getLayer(HILLSHADE_LAYER_ID) == null) {
                val targetIndex = if (!isDark && style.getLayer(RELIEF_LAYER_ID) != null) 2 else 1
                style.addLayerAt(
                    RasterLayer(HILLSHADE_LAYER_ID, HILLSHADE_SOURCE_ID).withProperties(
                        PropertyFactory.rasterOpacity(if (isDark) 0.18f else 0.22f)
                    ).apply { maxZoom = 15.5f },
                    targetIndex
                )
            }
        }

        ensureOverlaySourcesAndLayers(style)
        onReady(style)
    }
}

private fun ensureOverlaySourcesAndLayers(style: Style) {
    // Route casing + core lines
    if (style.getSource(ROUTE_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(ROUTE_SOURCE_ID))
    }
    if (style.getLayer(ROUTE_CASING_LAYER_ID) == null) {
        style.addLayer(
            LineLayer(ROUTE_CASING_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
                PropertyFactory.lineColor(android.graphics.Color.WHITE),
                PropertyFactory.lineWidth(11f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }
    if (style.getLayer(ROUTE_CORE_LAYER_ID) == null) {
        style.addLayer(
            LineLayer(ROUTE_CORE_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
                PropertyFactory.lineColor(android.graphics.Color.parseColor("#0D9488")),
                PropertyFactory.lineWidth(6.5f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }

    // Tracked TTC bus route — bold 4-layer highlighted path with outer glow, crisp white casing & directional chevrons
    if (style.getSource(BUS_ROUTE_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(BUS_ROUTE_SOURCE_ID))
    }
    if (style.getLayer(BUS_ROUTE_GLOW_LAYER_ID) == null) {
        style.addLayer(
            LineLayer(BUS_ROUTE_GLOW_LAYER_ID, BUS_ROUTE_SOURCE_ID).withProperties(
                PropertyFactory.lineColor(Expression.get("color")),
                PropertyFactory.lineWidth(11.5f),
                PropertyFactory.lineOpacity(0.14f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }
    if (style.getLayer(BUS_ROUTE_CASING_LAYER_ID) == null) {
        style.addLayer(
            LineLayer(BUS_ROUTE_CASING_LAYER_ID, BUS_ROUTE_SOURCE_ID).withProperties(
                PropertyFactory.lineColor(android.graphics.Color.WHITE),
                PropertyFactory.lineWidth(10f),
                PropertyFactory.lineOpacity(0.96f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }
    if (style.getLayer(BUS_ROUTE_LAYER_ID) == null) {
        style.addLayer(
            LineLayer(BUS_ROUTE_LAYER_ID, BUS_ROUTE_SOURCE_ID).withProperties(
                PropertyFactory.lineColor(Expression.get("color")),
                PropertyFactory.lineWidth(6.5f),
                PropertyFactory.lineOpacity(1.0f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }
    if (style.getLayer(BUS_ROUTE_ARROWS_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(BUS_ROUTE_ARROWS_LAYER_ID, BUS_ROUTE_SOURCE_ID).withProperties(
                PropertyFactory.symbolPlacement(Property.SYMBOL_PLACEMENT_LINE),
                PropertyFactory.symbolSpacing(64f),
                PropertyFactory.iconImage(BUS_ROUTE_ARROW_ICON_ID),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        )
    }

    // Crisp white-ringed stop circle dots (○ ○ ○) rendered directly along the highlighted bus route
    if (style.getSource(BUS_ROUTE_STOPS_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(BUS_ROUTE_STOPS_SOURCE_ID))
    }
    if (style.getLayer(BUS_ROUTE_STOPS_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(BUS_ROUTE_STOPS_LAYER_ID, BUS_ROUTE_STOPS_SOURCE_ID).withProperties(
                PropertyFactory.circleRadius(5.5f),
                PropertyFactory.circleColor(android.graphics.Color.WHITE),
                PropertyFactory.circleStrokeColor(Expression.get("color")),
                PropertyFactory.circleStrokeWidth(2.8f)
            )
        )
    }

    // Tracked bus route destination pill marker at final polyline point
    if (style.getSource(BUS_ROUTE_DEST_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(BUS_ROUTE_DEST_SOURCE_ID))
    }
    if (style.getLayer(BUS_ROUTE_DEST_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(BUS_ROUTE_DEST_LAYER_ID, BUS_ROUTE_DEST_SOURCE_ID).withProperties(
                PropertyFactory.iconImage(Expression.get("iconId")),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        )
    }

    // Optional Cycling Climbs overlay
    if (style.getSource(CLIMBS_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(CLIMBS_SOURCE_ID))
    }
    if (style.getLayer(CLIMBS_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(CLIMBS_LAYER_ID, CLIMBS_SOURCE_ID).withProperties(
                PropertyFactory.iconImage(Expression.get("iconId")),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        )
    }

    // Green Walking Parks overlay with zoom-aware busyness pills
    if (style.getSource(PARKS_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(PARKS_SOURCE_ID))
    }
    if (style.getLayer(PARKS_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(PARKS_LAYER_ID, PARKS_SOURCE_ID).withProperties(
                PropertyFactory.iconImage(Expression.get("iconId")),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        )
    }

    // Live intersection traffic signals overlay
    if (style.getSource(TRAFFIC_LIGHTS_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(TRAFFIC_LIGHTS_SOURCE_ID))
    }
    if (style.getLayer(TRAFFIC_LIGHTS_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(TRAFFIC_LIGHTS_LAYER_ID, TRAFFIC_LIGHTS_SOURCE_ID).withProperties(
                PropertyFactory.iconImage(TRAFFIC_LIGHT_ICON_ID),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        )
    }

    // Live 2027 roadside shops & commercial POIs overlay
    if (style.getSource(ROADSIDE_POIS_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(ROADSIDE_POIS_SOURCE_ID))
    }
    if (style.getLayer(ROADSIDE_POIS_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(ROADSIDE_POIS_LAYER_ID, ROADSIDE_POIS_SOURCE_ID).withProperties(
                PropertyFactory.iconImage(Expression.get("iconId")),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                PropertyFactory.iconAllowOverlap(false),
                PropertyFactory.iconIgnorePlacement(false)
            )
        )
    }

    // User pinned dwell spots overlay
    if (style.getSource(PINNED_SPOTS_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(PINNED_SPOTS_SOURCE_ID))
    }
    if (style.getLayer(PINNED_SPOTS_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(PINNED_SPOTS_LAYER_ID, PINNED_SPOTS_SOURCE_ID).withProperties(
                PropertyFactory.iconImage(Expression.get("iconId")),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        )
    }

    // Live Bus Stops overlay (TTC precision bottom-anchored teardrop pins)
    if (style.getSource(BUS_STOPS_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(BUS_STOPS_SOURCE_ID))
    }
    if (style.getLayer(BUS_STOPS_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(BUS_STOPS_LAYER_ID, BUS_STOPS_SOURCE_ID).withProperties(
                PropertyFactory.iconImage(Expression.get("iconId")),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        )
    }

    // Official monitoring stations
    if (style.getSource(STATIONS_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(STATIONS_SOURCE_ID))
    }
    if (style.getLayer(STATIONS_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(STATIONS_LAYER_ID, STATIONS_SOURCE_ID).withProperties(
                PropertyFactory.iconImage(Expression.get("iconId")),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        )
    }

    // Custom tapped / searched pin
    if (style.getSource(CUSTOM_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(CUSTOM_SOURCE_ID))
    }
    if (style.getLayer(CUSTOM_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(CUSTOM_LAYER_ID, CUSTOM_SOURCE_ID).withProperties(
                PropertyFactory.iconImage(Expression.get("iconId")),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        )
    }

    // Destination flag pin
    if (style.getSource(DEST_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(DEST_SOURCE_ID))
    }
    if (style.getLayer(DEST_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(DEST_LAYER_ID, DEST_SOURCE_ID).withProperties(
                PropertyFactory.iconImage(Expression.get("iconId")),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        )
    }

    // Live user GPS marker matching selected context mode emoji
    if (style.getSource(USER_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(USER_SOURCE_ID))
    }
    if (style.getLayer(USER_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(USER_LAYER_ID, USER_SOURCE_ID).withProperties(
                PropertyFactory.iconImage(Expression.get("iconId")),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        )
    }

    // Live moving bus/minibus GPS markers (VERY TOP layer; separate dir source so only heading!=null gets arrow!)
    if (style.getSource(LIVE_BUS_DIR_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(LIVE_BUS_DIR_SOURCE_ID))
    }
    if (style.getSource(LIVE_BUS_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(LIVE_BUS_SOURCE_ID))
    }
    if (style.getLayer(LIVE_BUS_DIR_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(LIVE_BUS_DIR_LAYER_ID, LIVE_BUS_DIR_SOURCE_ID).withProperties(
                PropertyFactory.iconImage(Expression.get("dirIconId")),
                PropertyFactory.iconRotate(Expression.get("heading")),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        )
    }
    if (style.getLayer(LIVE_BUS_LAYER_ID) == null) {
        style.addLayer(
            SymbolLayer(LIVE_BUS_LAYER_ID, LIVE_BUS_SOURCE_ID).withProperties(
                PropertyFactory.iconImage(Expression.get("iconId")),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        )
    }
}

private fun syncMapOverlays(
    context: android.content.Context,
    style: Style,
    stations: List<StationData>,
    filterPollutant: PollutantType?,
    showClimbsOverlay: Boolean,
    showParksOverlay: Boolean,
    showBusStopsOverlay: Boolean,
    nearbyBusStops: List<BusStopInfo>,
    liveTrackedVehicles: List<LiveBusVehicle>,
    trackedRoutePolyline: List<Pair<Double, Double>>,
    trackedRouteStops: List<BusStopInfo>,
    trackedRouteColorHex: Long?,
    trackedDestinationKa: String?,
    selectedStopId: String?,
    selectedStopInfo: BusStopInfo?,
    currentZoom: Double,
    weather: WeatherSnapshot?,
    liveUsers: Int,
    tappedPointEstimate: PointAirEstimate?,
    effectiveGps: Pair<Double, Double>?,
    userContextMode: UserContextMode,
    activeRoute: ComputedRoute?,
    isNavigating: Boolean,
    isTrackingBusOnMap: Boolean,
    suppressCustomPin: Boolean = false,
    showTrafficLightsOverlay: Boolean = true,
    trafficSignals: List<TrafficSignalPoint> = emptyList(),
    showShopsOverlay: Boolean = true,
    roadsidePois: List<RoadsidePoi> = emptyList(),
    pinnedSpots: List<PinnedDwellSpot> = emptyList(),
    isDark: Boolean = false
) {
    if (!style.isFullyLoaded) return
    ensureOverlaySourcesAndLayers(style)
    val focusTransit = isTrackingBusOnMap && !isNavigating

    // 1. Route Line + Destination Pin
    val routeFeatures = mutableListOf<Feature>()
    val destFeatures = mutableListOf<Feature>()
    if (activeRoute != null && activeRoute.points.size >= 2) {
        val linePoints = activeRoute.points.map { (lat, lon) -> Point.fromLngLat(lon, lat) }
        routeFeatures.add(Feature.fromGeometry(LineString.fromLngLats(linePoints)))

        if (style.getImage(DEST_ICON_ID) == null) {
            style.addImage(
                DEST_ICON_ID,
                createAqiMarkerBitmap(
                    context = context,
                    fillColor = android.graphics.Color.parseColor("#0F172A"),
                    textColor = android.graphics.Color.WHITE,
                    label = "🏁",
                    isCustomPin = true
                )
            )
        }
        destFeatures.add(
            Feature.fromGeometry(Point.fromLngLat(activeRoute.toLon, activeRoute.toLat)).apply {
                addStringProperty("iconId", DEST_ICON_ID)
            }
        )
    }
    style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(routeFeatures))
    style.getSourceAs<GeoJsonSource>(DEST_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(destFeatures))

    // 2. Optional Cycling Climbs (hidden in transit focus mode for clean bus route view)
    val climbFeatures = mutableListOf<Feature>()
    if (showClimbsOverlay && !isNavigating && !focusTransit) {
        GeorgianCyclingClimbs.all.forEach { climb ->
            val iconId = "climb_${climb.id}"
            if (style.getImage(iconId) == null) {
                style.addImage(
                    iconId,
                    createBadgeMarkerBitmap(
                        context = context,
                        fillColor = android.graphics.Color.parseColor("#0F172A"),
                        borderColor = android.graphics.Color.parseColor("#F59E0B"),
                        textColor = android.graphics.Color.parseColor("#FDE68A"),
                        label = "${climb.avgGradientPct}%"
                    )
                )
            }
            climbFeatures.add(
                Feature.fromGeometry(Point.fromLngLat(climb.lon, climb.lat)).apply {
                    addStringProperty("kind", "climb")
                    addStringProperty("id", climb.id)
                    addStringProperty("iconId", iconId)
                }
            )
        }
    }
    style.getSourceAs<GeoJsonSource>(CLIMBS_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(climbFeatures))

    // 3. Green Walking Parks — hidden in transit focus mode
    val parkFeatures = mutableListOf<Feature>()
    if (showParksOverlay && !isNavigating && !focusTransit) {
        val zoomedIn = currentZoom >= 13.5
        GeorgianWalkingSpots.parksAndZones.forEach { park ->
            val estScore = AirInterpolator.estimateForPoint(
                lat = park.lat,
                lon = park.lon,
                labelKa = park.nameKa,
                stations = stations,
                targetElevationM = park.elevationM
            )?.cycling?.score
            val busy = LiveCrowdRadar.estimateParkBusyness(
                spot = park,
                weather = weather,
                aqiScore = estScore,
                liveUsers = liveUsers
            )
            val shortWord = busy.level.labelKa.substringBefore(" ")
            val badgeLabel = if (zoomedIn) {
                "🌳 ${busy.level.emoji} ~${busy.percent}% $shortWord"
            } else {
                "🌳 ~${busy.percent}%"
            }
            val borderArgb = busy.level.colorHex.toInt()
            val iconId = "park_${park.id}_${if (zoomedIn) "z" else "c"}_${busy.percent}_${busy.level.name}"
            if (style.getImage(iconId) == null) {
                style.addImage(
                    iconId,
                    createBadgeMarkerBitmap(
                        context = context,
                        fillColor = android.graphics.Color.parseColor("#064E3B"),
                        borderColor = borderArgb,
                        textColor = android.graphics.Color.WHITE,
                        label = badgeLabel
                    )
                )
            }
            parkFeatures.add(
                Feature.fromGeometry(Point.fromLngLat(park.lon, park.lat)).apply {
                    addStringProperty("kind", "park")
                    addStringProperty("id", park.id)
                    addStringProperty("iconId", iconId)
                }
            )
        }
    }
    style.getSourceAs<GeoJsonSource>(PARKS_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(parkFeatures))

    // 4. Official TTC Bus & Metro Stops overlay (in transit focus mode, render ONLY selected target stop pin!)
    val busFeatures = mutableListOf<Feature>()
    if (!isNavigating && (focusTransit || (showBusStopsOverlay && currentZoom >= 14.0 && nearbyBusStops.isNotEmpty()))) {
        if (style.getImage(TTC_BUS_ICON_ID) == null) {
            style.addImage(TTC_BUS_ICON_ID, createTtcStopPinBitmap(context, isMetro = false, isSelected = false))
        }
        if (style.getImage(TTC_BUS_ACTIVE_ICON_ID) == null) {
            style.addImage(TTC_BUS_ACTIVE_ICON_ID, createTtcStopPinBitmap(context, isMetro = false, isSelected = true))
        }
        if (style.getImage(TTC_METRO_ICON_ID) == null) {
            style.addImage(TTC_METRO_ICON_ID, createTtcStopPinBitmap(context, isMetro = true, isSelected = false))
        }
        if (style.getImage(TTC_METRO_ACTIVE_ICON_ID) == null) {
            style.addImage(TTC_METRO_ACTIVE_ICON_ID, createTtcStopPinBitmap(context, isMetro = true, isSelected = true))
        }
        val stopsToRender = if (focusTransit) listOfNotNull(selectedStopInfo) else nearbyBusStops
        stopsToRender.forEach { stop ->
            val isMetro = stop.vehicleMode == "SUBWAY"
            val isSel = focusTransit || stop.stopId == selectedStopId
            val iconId = when {
                isMetro && isSel -> TTC_METRO_ACTIVE_ICON_ID
                isMetro -> TTC_METRO_ICON_ID
                isSel -> TTC_BUS_ACTIVE_ICON_ID
                else -> TTC_BUS_ICON_ID
            }
            busFeatures.add(
                Feature.fromGeometry(Point.fromLngLat(stop.lon, stop.lat)).apply {
                    addStringProperty("kind", "bus_stop")
                    addStringProperty("stopId", stop.stopId)
                    addStringProperty("iconId", iconId)
                }
            )
        }
    }
    style.getSourceAs<GeoJsonSource>(BUS_STOPS_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(busFeatures))

    // 5. Official monitoring station markers (hidden in transit focus mode)
    val stationFeatures = mutableListOf<Feature>()
    if (!isNavigating && !focusTransit) {
        stations.forEach { st ->
            val (fillColor, textColor, label) = if (filterPollutant == null) {
                val usAqi = UsAqiCalculator.computeForStation(st)
                Triple(
                    usAqi.category.badgeBgHex.toInt(),
                    usAqi.category.onBannerHex.toInt(),
                    if (usAqi.aqi > 0) "${usAqi.aqi}" else "?"
                )
            } else {
                val reading = st.pollutants[filterPollutant]
                val lvl = reading?.level ?: AqiLevel.NO_DATA
                val subAqi = reading?.latestValue?.let { UsAqiCalculator.pollutantToUsAqi(filterPollutant, it) }
                Triple(
                    lvl.color.toArgb(),
                    android.graphics.Color.WHITE,
                    if (subAqi != null && subAqi > 0) "$subAqi" else "?"
                )
            }
            val iconId = "st_${fillColor}_${textColor}_$label"
            if (style.getImage(iconId) == null) {
                style.addImage(
                    iconId,
                    createAqiMarkerBitmap(
                        context = context,
                        fillColor = fillColor,
                        textColor = textColor,
                        label = label,
                        isCustomPin = false
                    )
                )
            }
            stationFeatures.add(
                Feature.fromGeometry(Point.fromLngLat(st.lon, st.lat)).apply {
                    addStringProperty("kind", "station")
                    addStringProperty("code", st.code)
                    addStringProperty("iconId", iconId)
                }
            )
        }
    }
    style.getSourceAs<GeoJsonSource>(STATIONS_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(stationFeatures))

    // 6. Custom tapped / searched building pin (hidden in transit focus mode or when inspecting a park pill)
    val customFeatures = mutableListOf<Feature>()
    if (tappedPointEstimate != null && !suppressCustomPin && !isNavigating && !focusTransit) {
        val usAqi = UsAqiCalculator.computeForPollutants(tappedPointEstimate.estimatedPollutants)
        val fillColor = usAqi.category.badgeBgHex.toInt()
        val textColor = usAqi.category.onBannerHex.toInt()
        val label = "~${usAqi.aqi}"
        val iconId = "cp_${fillColor}_${textColor}_$label"
        if (style.getImage(iconId) == null) {
            style.addImage(
                iconId,
                createAqiMarkerBitmap(
                    context = context,
                    fillColor = fillColor,
                    textColor = textColor,
                    label = label,
                    isCustomPin = true
                )
            )
        }
        customFeatures.add(
            Feature.fromGeometry(Point.fromLngLat(tappedPointEstimate.lon, tappedPointEstimate.lat)).apply {
                addStringProperty("iconId", iconId)
            }
        )
    }
    style.getSourceAs<GeoJsonSource>(CUSTOM_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(customFeatures))

    // 6b. Tracked TTC bus route highlighted polyline + directional chevrons + destination pill
    if (style.getImage(BUS_ROUTE_ARROW_ICON_ID) == null) {
        style.addImage(BUS_ROUTE_ARROW_ICON_ID, createRouteChevronBitmap(context))
    }
    val busRouteFeatures = mutableListOf<Feature>()
    val busDestFeatures = mutableListOf<Feature>()
    if (!isNavigating && trackedRoutePolyline.size >= 2 && trackedRouteColorHex != null) {
        val pts = trackedRoutePolyline.map { (lat, lon) -> Point.fromLngLat(lon, lat) }
        val hexStr = String.format("#%06X", trackedRouteColorHex and 0xFFFFFFL)
        busRouteFeatures.add(
            Feature.fromGeometry(LineString.fromLngLats(pts)).apply {
                addStringProperty("color", hexStr)
            }
        )
        if (!trackedDestinationKa.isNullOrBlank()) {
            val endPt = trackedRoutePolyline.last()
            val cleanDest = trackedDestinationKa.trim().take(20)
            val destIconId = "bus_dest_${trackedRouteColorHex}_${cleanDest.hashCode()}"
            if (style.getImage(destIconId) == null) {
                style.addImage(
                    destIconId,
                    createBadgeMarkerBitmap(
                        context = context,
                        fillColor = trackedRouteColorHex.toInt(),
                        borderColor = android.graphics.Color.WHITE,
                        textColor = android.graphics.Color.WHITE,
                        label = "🏁 $cleanDest"
                    )
                )
            }
            busDestFeatures.add(
                Feature.fromGeometry(Point.fromLngLat(endPt.second, endPt.first)).apply {
                    addStringProperty("iconId", destIconId)
                }
            )
        }
    }
    style.getSourceAs<GeoJsonSource>(BUS_ROUTE_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(busRouteFeatures))
    style.getSourceAs<GeoJsonSource>(BUS_ROUTE_DEST_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(busDestFeatures))

    // 6b2. Route stop circle dots along highlighted TTC bus/minibus line (tappable!)
    val busRouteStopFeatures = mutableListOf<Feature>()
    if (!isNavigating && trackedRouteStops.isNotEmpty() && trackedRouteColorHex != null) {
        val hexStr = String.format("#%06X", trackedRouteColorHex and 0xFFFFFFL)
        trackedRouteStops.forEach { s ->
            busRouteStopFeatures.add(
                Feature.fromGeometry(Point.fromLngLat(s.lon, s.lat)).apply {
                    addStringProperty("kind", "route_stop")
                    addStringProperty("stopId", s.stopId)
                    addStringProperty("color", hexStr)
                }
            )
        }
    }
    style.getSourceAs<GeoJsonSource>(BUS_ROUTE_STOPS_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(busRouteStopFeatures))

    // 6c. Live moving tracked bus/minibus GPS markers + compass heading radar beacon (ONLY when hasHeading == true)
    if (style.getImage(LIVE_BUS_DIR_BUS_ICON_ID) == null) {
        style.addImage(LIVE_BUS_DIR_BUS_ICON_ID, createHeadingBeaconBitmap(context, android.graphics.Color.parseColor("#00B38B")))
    }
    if (style.getImage(LIVE_BUS_DIR_MINI_ICON_ID) == null) {
        style.addImage(LIVE_BUS_DIR_MINI_ICON_ID, createHeadingBeaconBitmap(context, android.graphics.Color.parseColor("#0033B4")))
    }
    val liveBusFeatures = mutableListOf<Feature>()
    val liveBusDirFeatures = mutableListOf<Feature>()
    if (!isNavigating && liveTrackedVehicles.isNotEmpty()) {
        liveTrackedVehicles.take(12).forEachIndexed { idx, v ->
            val iconId = "livebus_v4_${v.shortName}_${v.colorHex}_${v.isMinibus}_${v.isActiveInTrip}"
            if (style.getImage(iconId) == null) {
                style.addImage(
                    iconId,
                    createLiveVehiclePinBitmap(
                        context = context,
                        shortName = v.shortName,
                        colorArgb = v.colorHex.toInt(),
                        isMinibus = v.isMinibus,
                        isActive = v.isActiveInTrip
                    )
                )
            }
            liveBusFeatures.add(
                Feature.fromGeometry(Point.fromLngLat(v.lon, v.lat)).apply {
                    addStringProperty("kind", "live_bus")
                    addStringProperty("idx", idx.toString())
                    addStringProperty("vehicleId", v.vehicleId)
                    addStringProperty("iconId", iconId)
                }
            )
            if (v.hasHeading) {
                liveBusDirFeatures.add(
                    Feature.fromGeometry(Point.fromLngLat(v.lon, v.lat)).apply {
                        addNumberProperty("heading", v.heading.toDouble())
                        addStringProperty("dirIconId", if (v.isMinibus) LIVE_BUS_DIR_MINI_ICON_ID else LIVE_BUS_DIR_BUS_ICON_ID)
                    }
                )
            }
        }
    }
    style.getSourceAs<GeoJsonSource>(LIVE_BUS_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(liveBusFeatures))
    style.getSourceAs<GeoJsonSource>(LIVE_BUS_DIR_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(liveBusDirFeatures))

    // 7. Live user GPS marker — matches selected startup mode (🏠, 🚴, 🚶, 🚗, 🏃)
    val userFeatures = mutableListOf<Feature>()
    if (effectiveGps != null) {
        val iconId = "usr_${userContextMode.name}"
        if (style.getImage(iconId) == null) {
            style.addImage(
                iconId,
                createAqiMarkerBitmap(
                    context = context,
                    fillColor = android.graphics.Color.parseColor("#0D9488"),
                    textColor = android.graphics.Color.WHITE,
                    label = userContextMode.emoji,
                    isCustomPin = true
                )
            )
        }
        userFeatures.add(
            Feature.fromGeometry(Point.fromLngLat(effectiveGps.second, effectiveGps.first)).apply {
                addStringProperty("iconId", iconId)
            }
        )
    }
    style.getSourceAs<GeoJsonSource>(USER_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(userFeatures))

    // 8. Live intersection traffic lights (shown zoomed in OR along tracked bus route!)
    val signalFeatures = mutableListOf<Feature>()
    val shouldShowSignals = !isNavigating && trafficSignals.isNotEmpty() &&
        ((focusTransit && currentZoom >= 14.2) || (showTrafficLightsOverlay && currentZoom >= 14.8))
    if (shouldShowSignals) {
        if (style.getImage(TRAFFIC_LIGHT_ICON_ID) == null) {
            style.addImage(TRAFFIC_LIGHT_ICON_ID, createTrafficLightIconBitmap(context))
        }
        trafficSignals.forEach { sig ->
            signalFeatures.add(
                Feature.fromGeometry(Point.fromLngLat(sig.lon, sig.lat)).apply {
                    addStringProperty("kind", "signal")
                    addStringProperty("id", sig.id.toString())
                }
            )
        }
    }
    style.getSourceAs<GeoJsonSource>(TRAFFIC_LIGHTS_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(signalFeatures))

    // 9. Live 2027 roadside shops & commercial POIs (Google Maps category colors + Georgian label)
    val poiFeatures = mutableListOf<Feature>()
    if (showShopsOverlay && !isNavigating && !focusTransit && currentZoom >= 15.6 && roadsidePois.isNotEmpty()) {
        roadsidePois.forEach { poi ->
            val iconId = "rpoi_${poi.id}_${if (isDark) "d" else "l"}"
            if (style.getImage(iconId) == null) {
                style.addImage(iconId, createRoadsidePoiBitmap(context, poi, isDark))
            }
            poiFeatures.add(
                Feature.fromGeometry(Point.fromLngLat(poi.lon, poi.lat)).apply {
                    addStringProperty("kind", "poi")
                    addStringProperty("id", poi.id.toString())
                    addStringProperty("iconId", iconId)
                }
            )
        }
    }
    style.getSourceAs<GeoJsonSource>(ROADSIDE_POIS_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(poiFeatures))

    // 10. User pinned dwell spots (📌)
    val pinFeatures = mutableListOf<Feature>()
    if (!isNavigating && !focusTransit && pinnedSpots.isNotEmpty()) {
        pinnedSpots.forEach { pin ->
            val label = "📌 ${StationaryTracker.formatDwellDurationKa(pin.durationMin)}"
            val iconId = "dpin_${pin.id}_${pin.durationMin}"
            if (style.getImage(iconId) == null) {
                style.addImage(iconId, createPinnedSpotBitmap(context, label))
            }
            pinFeatures.add(
                Feature.fromGeometry(Point.fromLngLat(pin.lon, pin.lat)).apply {
                    addStringProperty("kind", "pinned_spot")
                    addStringProperty("id", pin.id)
                    addStringProperty("iconId", iconId)
                }
            )
        }
    }
    style.getSourceAs<GeoJsonSource>(PINNED_SPOTS_SOURCE_ID)
        ?.setGeoJson(FeatureCollection.fromFeatures(pinFeatures))
}

@Composable
fun MapScreen(
    state: AirUiState,
    onFilterPollutant: (PollutantType?) -> Unit,
    onSelectStationForHome: (StationData) -> Unit,
    onOpenDetails: (StationData) -> Unit,
    onClearMapTarget: () -> Unit,
    onRequestMyLocation: () -> Unit,
    autoFocusBusSearch: Boolean = false,
    onConsumedBusSearchFocus: () -> Unit = {},
    onPinDwellSpot: () -> Unit = {},
    onRemovePinnedSpot: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current.density
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = VeloColors.isDark

    var activeStyle by remember { mutableStateOf(IhaeriMapStyle.RELIEF) }
    var showClimbsOverlay by remember { mutableStateOf(false) }
    var showParksOverlay by remember { mutableStateOf(true) }
    var showBusStopsOverlay by remember { mutableStateOf(true) }
    var showTrafficLightsOverlay by remember { mutableStateOf(true) }
    var showShopsOverlay by remember { mutableStateOf(true) }
    var showExtraFilters by remember { mutableStateOf(false) }
    var showMapAttributionDialog by remember { mutableStateOf(false) }
    var currentZoom by remember { mutableDoubleStateOf(13.5) }

    var nearbyTrafficSignals by remember { mutableStateOf<List<TrafficSignalPoint>>(emptyList()) }
    var nearbyRoadsidePois by remember { mutableStateOf<List<RoadsidePoi>>(emptyList()) }
    var focusedRoadsidePoi by remember { mutableStateOf<RoadsidePoi?>(null) }
    var focusedPinnedSpot by remember { mutableStateOf<PinnedDwellSpot?>(null) }
    var trafficSignalsFetchJob by remember { mutableStateOf<Job?>(null) }
    var poisFetchJob by remember { mutableStateOf<Job?>(null) }
    var closestBusStationarySec by remember { mutableLongStateOf(0L) }
    var closestBusAtSignal by remember { mutableStateOf(false) }

    var focusedStation by remember { mutableStateOf<StationData?>(null) }
    var tappedPointEstimate by remember { mutableStateOf<PointAirEstimate?>(state.mapFocusTarget) }
    var focusedParkBusyness by remember { mutableStateOf<ParkBusyness?>(null) }

    var nearbyBusStops by remember { mutableStateOf<List<BusStopInfo>>(emptyList()) }
    var focusedBusStop by remember { mutableStateOf<BusStopInfo?>(null) }
    var isLoadingBusStop by remember { mutableStateOf(false) }
    var busFilterTab by remember { mutableIntStateOf(0) } // 0=ყველა, 1=ავტობუსი, 2=მიკროავტობუსი
    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var arrivalTargets by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var lastArrivalApiMinutes by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var trackedArrival by remember { mutableStateOf<LiveBusArrival?>(null) }
    var liveTrackedVehicles by remember { mutableStateOf<List<LiveBusVehicle>>(emptyList()) }
    var animatedLiveVehicles by remember { mutableStateOf<List<LiveBusVehicle>>(emptyList()) }
    var trackedRoutePolyline by remember { mutableStateOf<List<Pair<Double, Double>>>(emptyList()) }
    var trackedRouteBundle by remember { mutableStateOf<RouteDirectionBundle?>(null) }
    var showRouteStopsTimeline by remember { mutableStateOf(true) }
    var isVehicleApproaching by remember { mutableStateOf(true) }
    var isTrackingBusOnMap by remember { mutableStateOf(false) }
    var autoFollowLiveBus by remember { mutableStateOf(false) }
    var isFlippingDirection by remember { mutableStateOf(false) }
    var pendingDirectionSync by remember { mutableStateOf(false) }
    var isLoadingLiveVehicles by remember { mutableStateOf(false) }
    var busFetchJob by remember { mutableStateOf<Job?>(null) }

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var mapLibreRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleVersion by remember { mutableIntStateOf(0) }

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
    var remainingKm by remember { mutableDoubleStateOf(0.0) }
    var remainingMin by remember { mutableIntStateOf(0) }
    var distToNextStepM by remember { mutableDoubleStateOf(0.0) }
    var arrived by remember { mutableStateOf(false) }

    val liveUsersCount = (state.crowdSummary?.activeWalkers ?: 0) + (state.crowdSummary?.activeCyclists ?: 0)

    // Keep latest state available inside MapLibre listeners registered once
    val latestStations by rememberUpdatedState(state.stations)
    val latestIsNavigating by rememberUpdatedState(isNavigating)
    val latestWeather by rememberUpdatedState(state.weather)
    val latestLiveUsers by rememberUpdatedState(liveUsersCount)
    val latestShowBusStops by rememberUpdatedState(showBusStopsOverlay)
    val latestNearbyBusStops by rememberUpdatedState(nearbyBusStops)
    val latestIsTrackingBus by rememberUpdatedState(isTrackingBusOnMap)
    val latestFocusedBusStop by rememberUpdatedState(focusedBusStop)
    val latestTrackedRouteStops by rememberUpdatedState(trackedRouteBundle?.stops.orEmpty())
    val latestAnimatedVehicles by rememberUpdatedState(animatedLiveVehicles)
    val latestTrackedArrival by rememberUpdatedState(trackedArrival)
    val latestShowTrafficLights by rememberUpdatedState(showTrafficLightsOverlay)
    val latestShowShops by rememberUpdatedState(showShopsOverlay)
    val latestTrafficSignals by rememberUpdatedState(nearbyTrafficSignals)
    val latestRoadsidePois by rememberUpdatedState(nearbyRoadsidePois)
    val latestPinnedSpots by rememberUpdatedState(state.pinnedDwellSpots)

    fun animateCameraTo(
        lat: Double,
        lon: Double,
        zoom: Double? = null,
        bearing: Double? = null,
        durationMs: Int = 550
    ) {
        val map = mapLibreRef ?: return
        val current = map.cameraPosition
        val pos = CameraPosition.Builder()
            .target(LatLng(lat, lon))
            .zoom(zoom ?: current.zoom)
            .tilt(0.0)
            .bearing(bearing ?: current.bearing)
            .build()
        map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), durationMs)
    }

    fun arrivalKey(stopId: String, a: LiveBusArrival): String =
        "$stopId|${a.shortName}|${a.headsignKa}|${a.patternSuffix}"

    fun mergeArrivalTargets(stop: BusStopInfo, nowMs: Long) {
        val next = arrivalTargets.toMutableMap()
        val nextMins = lastArrivalApiMinutes.toMutableMap()
        stop.arrivals.forEach { a ->
            val k = arrivalKey(stop.stopId, a)
            val prevMin = nextMins[k]
            // Bias realtime target 15s early since TTC integer minutes round up (prevents missing fast minibuses!)
            val freshTarget = if (a.realtime && a.arrivalMinutes >= 1) {
                nowMs + (a.arrivalMinutes * 60_000L) - 15_000L
            } else if (a.realtime && a.arrivalMinutes == 0) {
                nowMs + 10_000L
            } else {
                nowMs + a.arrivalMinutes * 60_000L
            }
            val existing = next[k]
            next[k] = when {
                existing == null -> freshTarget
                prevMin != null && a.arrivalMinutes < prevMin -> {
                    // Instant snap down when TTC decrements a minute (fixes 401 lag!)
                    minOf(existing, nowMs + a.arrivalMinutes * 60_000L)
                }
                prevMin != null && a.arrivalMinutes > prevMin -> freshTarget
                else -> {
                    val floorMs = nowMs + ((a.arrivalMinutes - 1).coerceAtLeast(0) * 60_000L)
                    maxOf(existing, floorMs)
                }
            }
            nextMins[k] = a.arrivalMinutes
        }
        arrivalTargets = next
        lastArrivalApiMinutes = nextMins
    }

    fun frameBusAndStop(vehicle: LiveBusVehicle, stop: BusStopInfo) {
        val map = mapLibreRef ?: return
        val distM = AirInterpolator.haversineKm(vehicle.lat, vehicle.lon, stop.lat, stop.lon) * 1000.0
        val bottomPad = (if (showRouteStopsTimeline) 290 else 185) * density
        if (distM > 80.0) {
            val bounds = LatLngBounds.Builder()
                .include(LatLng(vehicle.lat, vehicle.lon))
                .include(LatLng(stop.lat, stop.lon))
                .build()
            map.animateCamera(
                CameraUpdateFactory.newLatLngBounds(
                    bounds,
                    (48 * density).toInt(),
                    (96 * density).toInt(),
                    (48 * density).toInt(),
                    bottomPad.toInt()
                ),
                650
            )
        } else {
            animateCameraTo(vehicle.lat, vehicle.lon, zoom = 16.2)
        }
    }

    fun frameRoutePolyline(points: List<Pair<Double, Double>>) {
        val map = mapLibreRef ?: return
        if (points.size < 2) return
        val builder = LatLngBounds.Builder()
        points.forEach { (lat, lon) -> builder.include(LatLng(lat, lon)) }
        val bottomPad = (if (showRouteStopsTimeline) 290 else 185) * density
        runCatching {
            map.animateCamera(
                CameraUpdateFactory.newLatLngBounds(
                    builder.build(),
                    (44 * density).toInt(),
                    (92 * density).toInt(),
                    (44 * density).toInt(),
                    bottomPad.toInt()
                ),
                700
            )
        }
    }

    fun closeAllBusTracking() {
        focusedBusStop = null
        trackedArrival = null
        liveTrackedVehicles = emptyList()
        animatedLiveVehicles = emptyList()
        trackedRoutePolyline = emptyList()
        trackedRouteBundle = null
        isTrackingBusOnMap = false
        autoFollowLiveBus = false
        isFlippingDirection = false
        pendingDirectionSync = false
        isLoadingBusStop = false
    }

    fun selectAndLoadBusStop(stop: BusStopInfo) {
        focusedStation = null
        tappedPointEstimate = null
        focusedParkBusyness = null
        focusedRoadsidePoi = null
        focusedPinnedSpot = null
        onClearMapTarget()
        busFilterTab = 0
        trackedArrival = null
        liveTrackedVehicles = emptyList()
        animatedLiveVehicles = emptyList()
        trackedRoutePolyline = emptyList()
        trackedRouteBundle = null
        isTrackingBusOnMap = false
        autoFollowLiveBus = false
        isFlippingDirection = false
        pendingDirectionSync = false
        focusedBusStop = stop
        isLoadingBusStop = true
        nowEpochMs = System.currentTimeMillis()
        animateCameraTo(stop.lat, stop.lon)
        scope.launch {
            val detailed = BusStopService.fetchLiveArrivalsForStop(stop)
            if (focusedBusStop?.stopId == stop.stopId) {
                val now = System.currentTimeMillis()
                mergeArrivalTargets(detailed, now)
                focusedBusStop = detailed
                trackedArrival = detailed.arrivals.firstOrNull { it.realtime } ?: detailed.arrivals.firstOrNull()
                nowEpochMs = now
                isLoadingBusStop = false
            }
        }
    }

    // Preload official Tbilisi TTC stops & routes once when entering the Map tab
    LaunchedEffect(Unit) {
        BusStopService.loadAllTtcStops()
        BusStopService.loadAllTtcRoutes()
    }

    // Live 1-second countdown ticker + ultra-fast TTC auto-refresh (5s while tracking, 10s on board)
    LaunchedEffect(focusedBusStop?.stopId, isTrackingBusOnMap) {
        val activeStopId = focusedBusStop?.stopId ?: return@LaunchedEffect
        var tick = 0
        val refreshPeriod = if (isTrackingBusOnMap) 5 else 10
        while (focusedBusStop?.stopId == activeStopId) {
            delay(1000L)
            nowEpochMs = System.currentTimeMillis()
            tick++
            val currentStop = focusedBusStop
            if (tick % refreshPeriod == 0 && currentStop != null && currentStop.isTtcOfficial) {
                val refreshed = BusStopService.fetchLiveArrivalsForStop(currentStop)
                if (focusedBusStop?.stopId == activeStopId) {
                    val now = System.currentTimeMillis()
                    mergeArrivalTargets(refreshed, now)
                    focusedBusStop = refreshed
                    if (trackedArrival == null) {
                        trackedArrival = refreshed.arrivals.firstOrNull { it.realtime } ?: refreshed.arrivals.firstOrNull()
                    }
                    nowEpochMs = now
                }
            }
        }
    }

    // Single-source-of-truth TTC v3 GPS tracking (never fights user zoom, vehicleId-matched smooth animation, safe ⇅ flip!)
    LaunchedEffect(trackedArrival?.shortName, trackedArrival?.isMinibus, trackedArrival?.patternSuffix, isTrackingBusOnMap) {
        val arr = trackedArrival
        val initialStop = latestFocusedBusStop
        if (arr == null || initialStop == null || !initialStop.isTtcOfficial) {
            liveTrackedVehicles = emptyList()
            animatedLiveVehicles = emptyList()
            trackedRoutePolyline = emptyList()
            trackedRouteBundle = null
            isLoadingLiveVehicles = false
            isFlippingDirection = false
            pendingDirectionSync = false
            return@LaunchedEffect
        }

        // Load official ordered route stops + TTC v3 exact-pattern polyline + both directions
        var activeBundle = trackedRouteBundle?.takeIf {
            it.shortName.equals(arr.shortName, ignoreCase = true) &&
                it.isMinibus == arr.isMinibus &&
                (arr.patternSuffix.isBlank() || it.patternSuffix == arr.patternSuffix)
        }
        if (activeBundle == null) {
            activeBundle = BusStopService.fetchRouteDirectionBundle(
                shortName = arr.shortName,
                isMinibus = arr.isMinibus,
                preferredPatternSuffix = arr.patternSuffix
            )
            trackedRouteBundle = activeBundle
            trackedRoutePolyline = activeBundle?.polyline?.takeIf { it.isNotEmpty() }
                ?: BusStopService.fetchRoutePolyline(arr)
        } else if (trackedRoutePolyline.isEmpty()) {
            trackedRoutePolyline = activeBundle.polyline.takeIf { it.isNotEmpty() }
                ?: BusStopService.fetchRoutePolyline(arr)
        }
        isFlippingDirection = false

        var didInitialFrame = false
        if (pendingDirectionSync) {
            pendingDirectionSync = false
            val flipStops = activeBundle?.stops.orEmpty()
            if (flipStops.isNotEmpty()) {
                val refLat = state.userLatLon?.first ?: initialStop.lat
                val refLon = state.userLatLon?.second ?: initialStop.lon
                val nearestFlip = flipStops.minByOrNull {
                    AirInterpolator.haversineKm(refLat, refLon, it.lat, it.lon)
                }
                if (nearestFlip != null) {
                    val distM = (AirInterpolator.haversineKm(refLat, refLon, nearestFlip.lat, nearestFlip.lon) * 1000.0).roundToInt()
                    val refreshedFlipStop = BusStopService.fetchLiveArrivalsForStop(nearestFlip.copy(distanceM = distM))
                    val now = System.currentTimeMillis()
                    mergeArrivalTargets(refreshedFlipStop, now)
                    focusedBusStop = refreshedFlipStop
                    nowEpochMs = now
                }
            }
            if (isTrackingBusOnMap && trackedRoutePolyline.size >= 2) {
                didInitialFrame = true
                frameRoutePolyline(trackedRoutePolyline)
            }
        }

        val routeStopsForMatch = activeBundle?.stops.orEmpty()
        var prevClosestDistM: Int? = null
        val maxProgressById = HashMap<String, Double>()
        val prevProgressById = HashMap<String, Double>()
        val prevAnimById = HashMap<String, Pair<Double, Double>>()
        val vehicleAnchorById = HashMap<String, Triple<Double, Double, Long>>()
        var lastSignalFetchCenter: Pair<Double, Double>? = null

        while (true) {
            val currentStop = latestFocusedBusStop ?: break
            if (!currentStop.isTtcOfficial) break
            isLoadingLiveVehicles = liveTrackedVehicles.isEmpty()
            val fresh = BusStopService.fetchLiveVehiclePositions(arr, currentStop, routeStopsForMatch)
            liveTrackedVehicles = fresh
            isLoadingLiveVehicles = false

            if (fresh.isNotEmpty()) {
                val rawClosest = fresh.firstOrNull { it.isActiveInTrip } ?: fresh.first()
                val rawDistM = rawClosest.routeDistanceToStopM ?: rawClosest.distanceToUserStopM
                isVehicleApproaching = if (prevClosestDistM != null) {
                    (rawClosest.stopsAway?.let { it >= 0 }) ?: (rawDistM <= prevClosestDistM + 25)
                } else {
                    rawClosest.stopsAway?.let { it >= 0 } ?: true
                }
                prevClosestDistM = rawDistM

                val activePoly = trackedRoutePolyline
                val targetProgressList = ArrayList<Double?>(fresh.size)
                val targetVehicles = fresh.mapIndexed { idx, v ->
                    val key = v.vehicleId.ifBlank { "${v.shortName}_$idx" }
                    val prevAnim = prevAnimById[key]

                    if (activePoly.size >= 2 && v.isActiveInTrip) {
                        val proj = BusStopService.projectOntoRoutePolyline(
                            lat = v.lat,
                            lon = v.lon,
                            polyline = activePoly,
                            minProgressMeters = maxProgressById[key],
                            headingDeg = if (v.hasHeading) v.heading.toDouble() else null
                        )
                        if (proj != null && proj.crossTrackMeters <= 75.0) {
                            val monotonicDist = BusStopService.resolveMonotonicProgress(
                                prevMaxMeters = maxProgressById[key],
                                candidateMeters = proj.distanceAlongMeters
                            )
                            maxProgressById[key] = monotonicDist
                            val (snappedLat, snappedLon) = BusStopService.pointAtDistanceAlongPolyline(activePoly, monotonicDist)
                            val snappedDistM = (AirInterpolator.haversineKm(snappedLat, snappedLon, currentStop.lat, currentStop.lon) * 1000.0).roundToInt()
                            targetProgressList.add(monotonicDist)
                            v.copy(
                                lat = snappedLat,
                                lon = snappedLon,
                                distanceToUserStopM = snappedDistM
                            )
                        } else {
                            targetProgressList.add(null)
                            if (prevAnim != null &&
                                AirInterpolator.haversineKm(prevAnim.first, prevAnim.second, v.lat, v.lon) * 1000.0 < 6.0
                            ) {
                                v.copy(lat = prevAnim.first, lon = prevAnim.second)
                            } else {
                                v
                            }
                        }
                    } else {
                        targetProgressList.add(null)
                        if (prevAnim != null &&
                            AirInterpolator.haversineKm(prevAnim.first, prevAnim.second, v.lat, v.lon) * 1000.0 < 6.0
                        ) {
                            v.copy(lat = prevAnim.first, lon = prevAnim.second)
                        } else {
                            v
                        }
                    }
                }

                if (isTrackingBusOnMap && !didInitialFrame) {
                    didInitialFrame = true
                    animatedLiveVehicles = targetVehicles
                    targetVehicles.forEachIndexed { idx, v ->
                        val key = v.vehicleId.ifBlank { "${v.shortName}_$idx" }
                        prevAnimById[key] = v.lat to v.lon
                        targetProgressList[idx]?.let { prevProgressById[key] = it }
                    }
                    val firstActive = targetVehicles.firstOrNull { it.isActiveInTrip }
                    if (firstActive != null) {
                        frameBusAndStop(firstActive, currentStop)
                    } else if (activePoly.size >= 2) {
                        frameRoutePolyline(activePoly)
                    }
                } else {
                    val startCoords = targetVehicles.mapIndexed { idx, v ->
                        val key = v.vehicleId.ifBlank { "${v.shortName}_$idx" }
                        val prev = prevAnimById[key]
                        if (prev != null && AirInterpolator.haversineKm(prev.first, prev.second, v.lat, v.lon) < 1.5) {
                            prev
                        } else {
                            v.lat to v.lon
                        }
                    }
                    val startProgs = targetVehicles.mapIndexed { idx, v ->
                        val key = v.vehicleId.ifBlank { "${v.shortName}_$idx" }
                        prevProgressById[key]
                    }
                    val needsAnim = targetVehicles.indices.any { i ->
                        val sP = startProgs[i]
                        val tP = targetProgressList[i]
                        if (activePoly.size >= 2 && sP != null && tP != null) {
                            tP > sP + 1.5 && (tP - sP) < 900.0
                        } else {
                            val dM = AirInterpolator.haversineKm(
                                startCoords[i].first, startCoords[i].second,
                                targetVehicles[i].lat, targetVehicles[i].lon
                            ) * 1000.0
                            dM > 1.5 && dM < 900.0
                        }
                    }
                    if (needsAnim) {
                        val steps = 16
                        for (s in 1..steps) {
                            val t = s.toDouble() / steps
                            animatedLiveVehicles = targetVehicles.mapIndexed { i, v ->
                                val sP = startProgs[i]
                                val tP = targetProgressList[i]
                                if (activePoly.size >= 2 && sP != null && tP != null && tP > sP + 1.5 && (tP - sP) < 900.0) {
                                    val curDist = sP + (tP - sP) * t
                                    val (cLat, cLon) = BusStopService.pointAtDistanceAlongPolyline(activePoly, curDist)
                                    v.copy(lat = cLat, lon = cLon)
                                } else if (startCoords[i].first != v.lat || startCoords[i].second != v.lon) {
                                    val dM = AirInterpolator.haversineKm(startCoords[i].first, startCoords[i].second, v.lat, v.lon) * 1000.0
                                    if (dM < 900.0) {
                                        v.copy(
                                            lat = startCoords[i].first + (v.lat - startCoords[i].first) * t,
                                            lon = startCoords[i].second + (v.lon - startCoords[i].second) * t
                                        )
                                    } else {
                                        v
                                    }
                                } else {
                                    v
                                }
                            }
                            delay(60L)
                        }
                    } else {
                        animatedLiveVehicles = targetVehicles
                    }
                    targetVehicles.forEachIndexed { idx, v ->
                        val key = v.vehicleId.ifBlank { "${v.shortName}_$idx" }
                        prevAnimById[key] = v.lat to v.lon
                        targetProgressList[idx]?.let { prevProgressById[key] = it }
                    }

                    // Track per-bus stationary time & detect waiting at a traffic signal!
                    val nowMs = System.currentTimeMillis()
                    targetVehicles.forEachIndexed { idx, v ->
                        val key = v.vehicleId.ifBlank { "${v.shortName}_$idx" }
                        val prevA = vehicleAnchorById[key]
                        if (prevA == null || AirInterpolator.haversineKm(prevA.first, prevA.second, v.lat, v.lon) * 1000.0 >= 14.0) {
                            vehicleAnchorById[key] = Triple(v.lat, v.lon, nowMs)
                        }
                    }
                    val activeVeh = targetVehicles.firstOrNull { it.isActiveInTrip }
                    if (activeVeh != null) {
                        val aKey = activeVeh.vehicleId.ifBlank { "${activeVeh.shortName}_0" }
                        val anchor = vehicleAnchorById[aKey]
                        val statSec = if (anchor != null) ((nowMs - anchor.third) / 1000L).coerceAtLeast(0L) else 0L
                        closestBusStationarySec = statSec
                        if (isTrackingBusOnMap) {
                            val prevCenter = lastSignalFetchCenter
                            if (prevCenter == null || AirInterpolator.haversineKm(prevCenter.first, prevCenter.second, activeVeh.lat, activeVeh.lon) * 1000.0 > 350.0) {
                                lastSignalFetchCenter = activeVeh.lat to activeVeh.lon
                                scope.launch {
                                    val sigs = MapObjectsService.fetchTrafficSignals(activeVeh.lat, activeVeh.lon, radiusM = 1600)
                                    if (sigs.isNotEmpty()) nearbyTrafficSignals = sigs
                                }
                            }
                        }
                        val nearSig = MapObjectsService.findNearestTrafficSignal(activeVeh.lat, activeVeh.lon, latestTrafficSignals, maxDistanceM = 55.0)
                        closestBusAtSignal = nearSig != null
                    } else {
                        closestBusStationarySec = 0L
                        closestBusAtSignal = false
                    }

                    if (isTrackingBusOnMap && autoFollowLiveBus) {
                        val followTarget = targetVehicles.firstOrNull { it.isActiveInTrip }
                        if (followTarget != null) {
                            animateCameraTo(followTarget.lat, followTarget.lon, zoom = null, durationMs = 450)
                        }
                    }
                }
            } else {
                animatedLiveVehicles = emptyList()
                if (isTrackingBusOnMap && !didInitialFrame && trackedRoutePolyline.size >= 2) {
                    didInitialFrame = true
                    frameRoutePolyline(trackedRoutePolyline)
                }
            }
            delay(if (isTrackingBusOnMap) 1_600L else 6_000L)
        }
    }

    fun stopInAppNavigation() {
        isNavigating = false
        arrived = false
        currentStepIndex = 0
        mapViewRef?.keepScreenOn = false
        val current = mapLibreRef?.cameraPosition ?: return
        animateCameraTo(
            lat = current.target?.latitude ?: 41.7151,
            lon = current.target?.longitude ?: 44.7871,
            bearing = 0.0,
            durationMs = 500
        )
    }

    fun startInAppNavigation(route: ComputedRoute) {
        isNavigating = true
        arrived = false
        focusedBusStop = null
        currentStepIndex = 0
        remainingKm = route.distanceKm
        remainingMin = route.durationMin
        distToNextStepM = route.steps.firstOrNull()?.distanceM ?: 0.0
        val start = state.userLatLon ?: (route.fromLat to route.fromLon)
        liveNavLatLon = start
        mapViewRef?.keepScreenOn = true
        val initialBearing = route.steps.getOrNull(1)?.let { next ->
            RouteNavigator.bearingDegrees(start.first, start.second, next.lat, next.lon).toDouble()
        } ?: 0.0
        animateCameraTo(
            lat = start.first,
            lon = start.second,
            zoom = 17.5,
            bearing = initialBearing,
            durationMs = 700
        )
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
            focusedBusStop = null
            isNavigating = false
            arrived = false
            currentStepIndex = 0
            isRouting = false
            if (route != null) {
                val mid = route.points[route.points.size / 2]
                animateCameraTo(
                    lat = mid.first,
                    lon = mid.second,
                    zoom = 13.8,
                    bearing = 0.0,
                    durationMs = 600
                )
            }
        }
    }

    // Reload vector / hybrid / dark style when user switches map style OR toggles dark/light theme
    LaunchedEffect(activeStyle, isDark, mapLibreRef) {
        val map = mapLibreRef ?: return@LaunchedEffect
        loadIhaeriMapStyle(map, activeStyle, isDark) {
            styleVersion++
        }
    }

    // Keep all GeoJSON layers & icons synchronized with live app state and zoom level
    val effectiveGps = if (isNavigating) (liveNavLatLon ?: state.userLatLon) else state.userLatLon
    LaunchedEffect(
        styleVersion,
        state.stations,
        state.mapFilterPollutant,
        showClimbsOverlay,
        showParksOverlay,
        showBusStopsOverlay,
        nearbyBusStops,
        animatedLiveVehicles,
        trackedRoutePolyline,
        trackedRouteBundle?.stops,
        trackedArrival?.colorHex,
        trackedArrival?.headsignKa,
        focusedBusStop?.stopId,
        currentZoom,
        state.weather,
        liveUsersCount,
        tappedPointEstimate,
        effectiveGps,
        state.userContextMode,
        activeRoute,
        isNavigating,
        isTrackingBusOnMap,
        focusedBusStop,
        focusedParkBusyness,
        showTrafficLightsOverlay,
        nearbyTrafficSignals,
        showShopsOverlay,
        nearbyRoadsidePois,
        state.pinnedDwellSpots,
        isDark
    ) {
        val map = mapLibreRef ?: return@LaunchedEffect
        map.getStyle { style ->
            syncMapOverlays(
                context = context,
                style = style,
                stations = state.stations,
                filterPollutant = state.mapFilterPollutant,
                showClimbsOverlay = showClimbsOverlay,
                showParksOverlay = showParksOverlay,
                showBusStopsOverlay = showBusStopsOverlay,
                nearbyBusStops = nearbyBusStops,
                liveTrackedVehicles = animatedLiveVehicles,
                trackedRoutePolyline = trackedRoutePolyline,
                trackedRouteStops = if (isTrackingBusOnMap) trackedRouteBundle?.stops.orEmpty() else emptyList(),
                trackedRouteColorHex = trackedArrival?.colorHex,
                trackedDestinationKa = trackedArrival?.headsignKa,
                selectedStopId = focusedBusStop?.stopId,
                selectedStopInfo = focusedBusStop,
                currentZoom = currentZoom,
                weather = state.weather,
                liveUsers = liveUsersCount,
                tappedPointEstimate = tappedPointEstimate,
                effectiveGps = effectiveGps,
                userContextMode = state.userContextMode,
                activeRoute = activeRoute,
                isNavigating = isNavigating,
                isTrackingBusOnMap = isTrackingBusOnMap,
                suppressCustomPin = focusedParkBusyness != null || focusedRoadsidePoi != null || focusedPinnedSpot != null,
                showTrafficLightsOverlay = showTrafficLightsOverlay,
                trafficSignals = nearbyTrafficSignals,
                showShopsOverlay = showShopsOverlay,
                roadsidePois = nearbyRoadsidePois,
                pinnedSpots = state.pinnedDwellSpots,
                isDark = isDark
            )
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

            var targetBearing: Double? = null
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
                targetBearing = RouteNavigator.bearingDegrees(
                    currentPos.first,
                    currentPos.second,
                    targetStep.lat,
                    targetStep.lon
                ).toDouble()
            }

            if (freshLoc != null || targetBearing != null) {
                animateCameraTo(
                    lat = currentPos.first,
                    lon = currentPos.second,
                    zoom = 17.5,
                    bearing = targetBearing,
                    durationMs = 700
                )
            }
            delay(2500L)
        }
    }

    // Search state for TTC bus/minibus numbers + buildings / streets in Georgia
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<GeoPlaceResult>>(emptyList()) }
    var routeSuggestions by remember { mutableStateOf<List<TtcRouteRef>>(emptyList()) }
    var searchedRouteEta by remember { mutableStateOf<RouteSearchEtaResult?>(null) }
    var selectedRouteDirIdx by remember { mutableIntStateOf(0) }
    var isLoadingRouteEta by remember { mutableStateOf(false) }
    var searchedRouteVehicles by remember { mutableStateOf<List<LiveBusVehicle>>(emptyList()) }
    var isSearchedVehicleApproaching by remember { mutableStateOf(true) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(autoFocusBusSearch) {
        if (autoFocusBusSearch) {
            delay(200L)
            runCatching { searchFocusRequester.requestFocus() }
            onConsumedBusSearchFocus()
        }
    }

    // Live 1-second ticker & uniform 5-second zero-cache refresh while searched route ETA card is open
    LaunchedEffect(searchedRouteEta?.route?.id) {
        val activeRouteId = searchedRouteEta?.route?.id ?: return@LaunchedEffect
        var tick = 0
        while (searchedRouteEta?.route?.id == activeRouteId) {
            delay(1000L)
            nowEpochMs = System.currentTimeMillis()
            tick++
            val cur = searchedRouteEta
            if (tick % 5 == 0 && cur != null) {
                val refLat = state.userLatLon?.first ?: state.selectedStation?.lat ?: 41.7151
                val refLon = state.userLatLon?.second ?: state.selectedStation?.lon ?: 44.7871
                val updated = BusStopService.fetchRouteNearestStopEta(cur.route, refLat, refLon)
                if (updated != null && searchedRouteEta?.route?.id == activeRouteId) {
                    val now = System.currentTimeMillis()
                    updated.directions.forEach { d -> mergeArrivalTargets(d.nearestStop.copy(arrivals = d.arrivals), now) }
                    searchedRouteEta = updated
                    nowEpochMs = now
                }
            }
        }
    }

    // Uniform 3-second live GPS tracking for ANY searched bus/minibus number (326, 304, 401, 476, 531, all routes!)
    LaunchedEffect(searchedRouteEta?.route?.id, selectedRouteDirIdx) {
        val cur = searchedRouteEta ?: run {
            searchedRouteVehicles = emptyList()
            return@LaunchedEffect
        }
        val dir = cur.directions.getOrNull(selectedRouteDirIdx) ?: cur.directions.firstOrNull() ?: return@LaunchedEffect
        val probeArrival = dir.arrivals.firstOrNull() ?: LiveBusArrival(
            shortName = cur.route.shortName,
            colorHex = cur.colorHex,
            headsignKa = dir.headsignKa,
            isMinibus = cur.route.isMinibus,
            realtime = true,
            arrivalMinutes = 0,
            scheduledMinutes = null,
            patternSuffix = dir.patternSuffix
        )
        var prevDist: Int? = null
        while (searchedRouteEta?.route?.id == cur.route.id) {
            val vehicles = BusStopService.fetchLiveVehiclePositions(probeArrival, dir.nearestStop, dir.routeStops)
            if (searchedRouteEta?.route?.id == cur.route.id) {
                val closest = vehicles.firstOrNull()
                if (closest != null) {
                    val distM = closest.routeDistanceToStopM ?: closest.distanceToUserStopM
                    isSearchedVehicleApproaching = (closest.stopsAway?.let { it >= 0 }) ?: (prevDist == null || distM <= prevDist + 25)
                    prevDist = distM
                }
                searchedRouteVehicles = vehicles
            }
            delay(3_000L)
        }
    }

    LaunchedEffect(state.mapFocusTarget) {
        val target = state.mapFocusTarget
        if (target != null) {
            focusedStation = null
            focusedBusStop = null
            focusedParkBusyness = null
            tappedPointEstimate = target
            animateCameraTo(
                lat = target.lat,
                lon = target.lon,
                zoom = 15.5
            )
        }
    }

    LaunchedEffect(state.selectedCity) {
        if (state.mapFocusTarget == null && !isNavigating && !isTrackingBusOnMap && focusedBusStop == null) {
            state.selectedStation?.let { st ->
                animateCameraTo(
                    lat = st.lat,
                    lon = st.lon,
                    zoom = 13.5
                )
            }
        }
    }

    // Forward Activity/Fragment lifecycle events to MapLibre MapView safely
    DisposableEffect(lifecycleOwner, mapViewRef) {
        val mv = mapViewRef
        val observer = LifecycleEventObserver { _, event ->
            if (mv == null) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_START -> mv.onStart()
                Lifecycle.Event.ON_RESUME -> mv.onResume()
                Lifecycle.Event.ON_PAUSE -> mv.onPause()
                Lifecycle.Event.ON_STOP -> mv.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val initialLatLon = remember(state.mapFocusTarget, state.selectedStation?.code) {
        state.mapFocusTarget?.let { LatLng(it.lat, it.lon) }
            ?: state.selectedStation?.let { LatLng(it.lat, it.lon) }
            ?: LatLng(41.7151, 44.7871)
    }

    fun selectSearchedRoute(route: TtcRouteRef) {
        routeSuggestions = emptyList()
        searchResults = emptyList()
        searchQuery = "№${route.shortName}"
        focusManager.clearFocus()
        focusedStation = null
        focusedBusStop = null
        tappedPointEstimate = null
        focusedParkBusyness = null
        isTrackingBusOnMap = false
        onClearMapTarget()
        isLoadingRouteEta = true
        val refLat = state.userLatLon?.first ?: state.selectedStation?.lat ?: 41.7151
        val refLon = state.userLatLon?.second ?: state.selectedStation?.lon ?: 44.7871
        scope.launch {
            val res = BusStopService.fetchRouteNearestStopEta(route, refLat, refLon)
            isLoadingRouteEta = false
            if (res != null) {
                val now = System.currentTimeMillis()
                res.directions.forEach { d ->
                    mergeArrivalTargets(d.nearestStop.copy(arrivals = d.arrivals), now)
                }
                selectedRouteDirIdx = 0
                searchedRouteEta = res
                nowEpochMs = now
                val dir = res.directions.firstOrNull()
                if (dir != null) {
                    animateCameraTo(dir.nearestStop.lat, dir.nearestStop.lon, zoom = 15.2)
                }
            }
        }
    }

    fun performSearch() {
        val q = searchQuery.trim()
        if (q.isEmpty()) return
        focusManager.clearFocus()
        // If user entered a bus/minibus number (e.g. "326", "401", "№304"), jump directly to its live ETA!
        val routeMatches = BusStopService.searchCachedRoutes(q)
        val exactOrNumOnly = q.removePrefix("№").removePrefix("#").trim()
        if (exactOrNumOnly.all { it.isDigit() } && routeMatches.isNotEmpty()) {
            selectSearchedRoute(routeMatches.first())
            return
        }
        if (q.length < 2) return
        scope.launch {
            isSearching = true
            searchResults = PlaceGeocoder.searchInGeorgia(q)
            isSearching = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VeloColors.Background)
    ) {
        // Native GPU-rendered MapLibre Vector / Satellite+Vector Hybrid MapView
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapLibre.getInstance(ctx.applicationContext)
                MapView(ctx).apply {
                    onCreate(null)
                    onStart()
                    onResume()
                    mapViewRef = this
                    getMapAsync { map ->
                        mapLibreRef = map
                        map.uiSettings.apply {
                            isTiltGesturesEnabled = false
                            isRotateGesturesEnabled = true
                            isCompassEnabled = true
                            isAttributionEnabled = false
                            isLogoEnabled = false
                        }
                        map.setMinZoomPreference(6.0)
                        map.setMaxZoomPreference(20.0)
                        val startZoom = if (state.mapFocusTarget != null) 15.5 else 13.5
                        currentZoom = startZoom
                        map.cameraPosition = CameraPosition.Builder()
                            .target(initialLatLon)
                            .zoom(startZoom)
                            .tilt(0.0)
                            .build()

                        map.addOnCameraMoveStartedListener { reason ->
                            if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                                autoFollowLiveBus = false
                            }
                        }

                        map.addOnCameraIdleListener {
                            val cam = map.cameraPosition
                            currentZoom = cam.zoom
                            val target = cam.target ?: return@addOnCameraIdleListener
                            if (latestShowBusStops && !latestIsNavigating && !latestIsTrackingBus && cam.zoom >= 14.0) {
                                busFetchJob?.cancel()
                                busFetchJob = scope.launch {
                                    delay(350L)
                                    val stops = BusStopService.fetchNearbyBusStops(
                                        lat = target.latitude,
                                        lon = target.longitude
                                    )
                                    if (stops.isNotEmpty()) {
                                        nearbyBusStops = stops
                                    }
                                }
                            }
                            if (latestShowTrafficLights && !latestIsNavigating && cam.zoom >= 14.8) {
                                trafficSignalsFetchJob?.cancel()
                                trafficSignalsFetchJob = scope.launch {
                                    delay(450L)
                                    val sigs = MapObjectsService.fetchTrafficSignals(
                                        lat = target.latitude,
                                        lon = target.longitude
                                    )
                                    if (sigs.isNotEmpty()) {
                                        nearbyTrafficSignals = sigs
                                    }
                                }
                            }
                            if (latestShowShops && !latestIsNavigating && !latestIsTrackingBus && cam.zoom >= 15.6) {
                                poisFetchJob?.cancel()
                                poisFetchJob = scope.launch {
                                    delay(500L)
                                    val pois = MapObjectsService.fetchRoadsidePois(
                                        lat = target.latitude,
                                        lon = target.longitude
                                    )
                                    if (pois.isNotEmpty()) {
                                        nearbyRoadsidePois = pois
                                    }
                                }
                            }
                        }

                        map.addOnMapClickListener { latLng ->
                            if (latestIsNavigating) return@addOnMapClickListener false
                            val screenPoint = map.projection.toScreenLocation(latLng)
                            val hitPx = 24f * density
                            val rect = RectF(
                                screenPoint.x - hitPx,
                                screenPoint.y - hitPx,
                                screenPoint.x + hitPx,
                                screenPoint.y + hitPx
                            )

                            // In transit focus mode: NEVER exit tracking on stray map taps!
                            // Let users tap a bus pin (center gently) or any route stop dot (set target stop).
                            if (latestIsTrackingBus) {
                                val transitHits = map.queryRenderedFeatures(
                                    rect,
                                    LIVE_BUS_LAYER_ID,
                                    BUS_ROUTE_STOPS_LAYER_ID
                                )
                                if (transitHits.isNotEmpty()) {
                                    val feat = transitHits.first()
                                    when (feat.getStringProperty("kind")) {
                                        "live_bus" -> {
                                            val vId = feat.getStringProperty("vehicleId")
                                            val idx = feat.getStringProperty("idx")?.toIntOrNull()
                                            val veh = latestAnimatedVehicles.firstOrNull {
                                                vId.isNotBlank() && it.vehicleId == vId
                                            } ?: idx?.let { latestAnimatedVehicles.getOrNull(it) }
                                            if (veh != null) {
                                                autoFollowLiveBus = false
                                                val keepZoom = maxOf(map.cameraPosition.zoom, 15.8)
                                                animateCameraTo(veh.lat, veh.lon, zoom = keepZoom, durationMs = 450)
                                                return@addOnMapClickListener true
                                            }
                                        }
                                        "route_stop" -> {
                                            val sid = feat.getStringProperty("stopId")
                                            val rStop = latestTrackedRouteStops.firstOrNull { it.stopId == sid }
                                            if (rStop != null) {
                                                autoFollowLiveBus = false
                                                val keepZoom = maxOf(map.cameraPosition.zoom, 15.2)
                                                animateCameraTo(rStop.lat, rStop.lon, zoom = keepZoom, durationMs = 450)
                                                scope.launch {
                                                    val detailed = BusStopService.fetchLiveArrivalsForStop(rStop)
                                                    if (latestIsTrackingBus) {
                                                        val now = System.currentTimeMillis()
                                                        mergeArrivalTargets(detailed, now)
                                                        focusedBusStop = detailed
                                                        nowEpochMs = now
                                                    }
                                                }
                                                return@addOnMapClickListener true
                                            }
                                        }
                                    }
                                }
                                return@addOnMapClickListener false
                            }

                            val hits = map.queryRenderedFeatures(
                                rect,
                                STATIONS_LAYER_ID,
                                BUS_STOPS_LAYER_ID,
                                PARKS_LAYER_ID,
                                CLIMBS_LAYER_ID,
                                ROADSIDE_POIS_LAYER_ID,
                                PINNED_SPOTS_LAYER_ID
                            )
                            if (hits.isNotEmpty()) {
                                val feat = hits.first()
                                when (feat.getStringProperty("kind")) {
                                    "pinned_spot" -> {
                                        val pid = feat.getStringProperty("id")
                                        val pin = latestPinnedSpots.firstOrNull { it.id == pid }
                                        if (pin != null) {
                                            searchResults = emptyList()
                                            focusedStation = null
                                            focusedBusStop = null
                                            focusedParkBusyness = null
                                            focusedRoadsidePoi = null
                                            focusedPinnedSpot = pin
                                            tappedPointEstimate = AirInterpolator.estimateForPoint(
                                                lat = pin.lat,
                                                lon = pin.lon,
                                                labelKa = "📌 ${pin.labelKa}",
                                                stations = latestStations
                                            )
                                            animateCameraTo(pin.lat, pin.lon)
                                            return@addOnMapClickListener true
                                        }
                                    }
                                    "poi" -> {
                                        val pid = feat.getStringProperty("id")?.toLongOrNull()
                                        val poi = latestRoadsidePois.firstOrNull { it.id == pid }
                                        if (poi != null) {
                                            searchResults = emptyList()
                                            focusedStation = null
                                            focusedBusStop = null
                                            focusedParkBusyness = null
                                            focusedPinnedSpot = null
                                            focusedRoadsidePoi = poi
                                            tappedPointEstimate = AirInterpolator.estimateForPoint(
                                                lat = poi.lat,
                                                lon = poi.lon,
                                                labelKa = "${poi.category.emoji} ${poi.nameKa}",
                                                stations = latestStations
                                            )
                                            animateCameraTo(poi.lat, poi.lon)
                                            return@addOnMapClickListener true
                                        }
                                    }
                                    "station" -> {
                                        val code = feat.getStringProperty("code")
                                        val st = latestStations.firstOrNull { it.code == code }
                                        if (st != null) {
                                            searchResults = emptyList()
                                            tappedPointEstimate = null
                                            focusedParkBusyness = null
                                            focusedRoadsidePoi = null
                                            focusedPinnedSpot = null
                                            focusedBusStop = null
                                            onClearMapTarget()
                                            focusedStation = st
                                            animateCameraTo(st.lat, st.lon)
                                            return@addOnMapClickListener true
                                        }
                                    }
                                    "bus_stop" -> {
                                        val stopId = feat.getStringProperty("stopId")
                                        val stop = latestNearbyBusStops.firstOrNull { it.stopId == stopId }
                                        if (stop != null) {
                                            searchResults = emptyList()
                                            selectAndLoadBusStop(stop)
                                            return@addOnMapClickListener true
                                        }
                                    }
                                    "park" -> {
                                        val id = feat.getStringProperty("id")
                                        val park = GeorgianWalkingSpots.parksAndZones.firstOrNull { it.id == id }
                                        if (park != null) {
                                            searchResults = emptyList()
                                            val est = AirInterpolator.estimateForPoint(
                                                lat = park.lat,
                                                lon = park.lon,
                                                labelKa = park.nameKa,
                                                stations = latestStations,
                                                targetElevationM = park.elevationM
                                            )
                                            focusedStation = null
                                            focusedBusStop = null
                                            focusedRoadsidePoi = null
                                            focusedPinnedSpot = null
                                            focusedParkBusyness = LiveCrowdRadar.estimateParkBusyness(
                                                spot = park,
                                                weather = latestWeather,
                                                aqiScore = est?.cycling?.score,
                                                liveUsers = latestLiveUsers
                                            )
                                            tappedPointEstimate = est
                                            animateCameraTo(park.lat, park.lon)
                                            return@addOnMapClickListener true
                                        }
                                    }
                                    "climb" -> {
                                        val id = feat.getStringProperty("id")
                                        val climb = GeorgianCyclingClimbs.all.firstOrNull { it.id == id }
                                        if (climb != null) {
                                            searchResults = emptyList()
                                            val midElev = (climb.startElevationM + climb.summitElevationM) / 2
                                            val est = AirInterpolator.estimateForPoint(
                                                lat = climb.lat,
                                                lon = climb.lon,
                                                labelKa = "${climb.nameKa} (${climb.avgGradientPct}% • +${climb.elevationGainM} მ)",
                                                stations = latestStations,
                                                targetElevationM = midElev,
                                                climbGradientPct = climb.avgGradientPct
                                            )
                                            focusedStation = null
                                            focusedBusStop = null
                                            focusedParkBusyness = null
                                            focusedRoadsidePoi = null
                                            focusedPinnedSpot = null
                                            tappedPointEstimate = est
                                            animateCameraTo(climb.lat, climb.lon)
                                            return@addOnMapClickListener true
                                        }
                                    }
                                }
                            }

                            // No overlay marker hit — check if user tapped right on a bus stop icon on the base map!
                            searchResults = emptyList()
                            if (map.cameraPosition.zoom >= 14.2) {
                                scope.launch {
                                    val nearbyStop = BusStopService.findClosestStopAtPoint(
                                        lat = latLng.latitude,
                                        lon = latLng.longitude,
                                        maxRadiusM = 45
                                    )
                                    if (nearbyStop != null) {
                                        val now = System.currentTimeMillis()
                                        mergeArrivalTargets(nearbyStop, now)
                                        focusedStation = null
                                        tappedPointEstimate = null
                                        focusedParkBusyness = null
                                        focusedRoadsidePoi = null
                                        focusedPinnedSpot = null
                                        busFilterTab = 0
                                        trackedArrival = nearbyStop.arrivals.firstOrNull { it.realtime } ?: nearbyStop.arrivals.firstOrNull()
                                        liveTrackedVehicles = emptyList()
                                        onClearMapTarget()
                                        focusedBusStop = nearbyStop
                                        nowEpochMs = now
                                        isLoadingBusStop = false
                                    } else {
                                        val est = AirInterpolator.estimateForPoint(
                                            lat = latLng.latitude,
                                            lon = latLng.longitude,
                                            labelKa = "მისამართი იტვირთება...",
                                            stations = latestStations
                                        )
                                        if (est != null) {
                                            focusedStation = null
                                            focusedBusStop = null
                                            focusedParkBusyness = null
                                            focusedRoadsidePoi = null
                                            focusedPinnedSpot = null
                                            tappedPointEstimate = est
                                            onClearMapTarget()
                                            val resolvedName = PlaceGeocoder.reverseGeocodeKa(latLng.latitude, latLng.longitude)
                                            val current = tappedPointEstimate
                                            if (current != null &&
                                                current.lat == latLng.latitude &&
                                                current.lon == latLng.longitude
                                            ) {
                                                tappedPointEstimate = current.copy(
                                                    labelKa = resolvedName ?: "არჩეული წერტილი"
                                                )
                                            }
                                        }
                                    }
                                }
                                true
                            } else {
                                val est = AirInterpolator.estimateForPoint(
                                    lat = latLng.latitude,
                                    lon = latLng.longitude,
                                    labelKa = "მისამართი იტვირთება...",
                                    stations = latestStations
                                )
                                if (est != null) {
                                    focusedStation = null
                                    focusedBusStop = null
                                    focusedParkBusyness = null
                                    focusedRoadsidePoi = null
                                    focusedPinnedSpot = null
                                    tappedPointEstimate = est
                                    onClearMapTarget()
                                    scope.launch {
                                        val resolvedName = PlaceGeocoder.reverseGeocodeKa(latLng.latitude, latLng.longitude)
                                        val current = tappedPointEstimate
                                        if (current != null &&
                                            current.lat == latLng.latitude &&
                                            current.lon == latLng.longitude
                                        ) {
                                            tappedPointEstimate = current.copy(
                                                labelKa = resolvedName ?: "არჩეული წერტილი"
                                            )
                                        }
                                    }
                                    true
                                } else {
                                    false
                                }
                            }
                        }

                        loadIhaeriMapStyle(map, activeStyle, isDark) {
                            styleVersion++
                        }
                    }
                }
            },
            onRelease = { mv ->
                busFetchJob?.cancel()
                mv.keepScreenOn = false
                mv.onPause()
                mv.onStop()
                mv.onDestroy()
                if (mapViewRef === mv) {
                    mapViewRef = null
                    mapLibreRef = null
                }
            }
        )

        // TOP OVERLAY: Live Turn-by-Turn Banner OR Live Bus Tracker Pill OR Search & Layer Controls
        val navRoute = activeRoute
        val trackingStopTop = focusedBusStop
        val trackingArrTop = trackedArrival ?: trackingStopTop?.arrivals?.firstOrNull { it.realtime } ?: trackingStopTop?.arrivals?.firstOrNull()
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
        } else if (isTrackingBusOnMap && trackingStopTop != null && trackingArrTop != null) {
            val tColor = Color(trackingArrTop.colorHex)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = VeloColors.Surface.copy(alpha = 0.97f),
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, tColor.copy(alpha = 0.55f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = 10.dp, start = 12.dp, end = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { isTrackingBusOnMap = false },
                        shape = RoundedCornerShape(10.dp),
                        color = VeloColors.SurfaceElevated
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "ტაბლო",
                                tint = VeloColors.TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "ტაბლო",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = VeloColors.TextPrimary
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = tColor
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (trackingArrTop.isMinibus) {
                                TtcMinibusVectorIcon(tint = Color.White, modifier = Modifier.size(13.dp))
                            } else {
                                TtcBusVectorIcon(tint = Color.White, modifier = Modifier.size(13.dp))
                            }
                            Text(
                                text = "№${trackingArrTop.shortName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    val activeCountTop = liveTrackedVehicles.count { it.isActiveInTrip }
                    val isLoopTop = (trackedRouteBundle?.allPatterns?.size ?: 1) <= 1 && trackedRouteBundle != null
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (activeCountTop > 0) Color(0xFF10B981).copy(alpha = 0.14f) else VeloColors.SurfaceElevated
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (activeCountTop > 0) BlinkingLiveGreenDot(sizeDp = 6)
                            Text(
                                text = when {
                                    activeCountTop > 0 -> "$activeCountTop ხაზზე"
                                    isLoopTop -> "↻ წრიული"
                                    else -> "ცოცხალი"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (activeCountTop > 0) Color(0xFF059669) else VeloColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = { closeAllBusTracking() },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "დახურვა",
                            tint = VeloColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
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
                                if (it.isBlank()) {
                                    searchResults = emptyList()
                                    routeSuggestions = emptyList()
                                } else {
                                    routeSuggestions = BusStopService.searchCachedRoutes(it)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester),
                            placeholder = {
                                Text(
                                    text = "ავტობუსის № (326, 401) ან ქუჩა...",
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
                                            routeSuggestions = emptyList()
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

                        if (routeSuggestions.isNotEmpty()) {
                            HorizontalDivider(color = VeloColors.Border)
                            routeSuggestions.forEach { rt ->
                                val rtColor = if (rt.isMinibus) Color(0xFF0033B4) else Color(0xFF00B38B)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectSearchedRoute(rt) }
                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(shape = RoundedCornerShape(9.dp), color = rtColor) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (rt.isMinibus) {
                                                TtcMinibusVectorIcon(tint = Color.White, modifier = Modifier.size(13.dp))
                                            } else {
                                                TtcBusVectorIcon(tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                            Text(
                                                text = rt.shortName,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rt.longName.ifBlank { if (rt.isMinibus) "მიკროავტობუსი" else "ავტობუსი" },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = VeloColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (rt.isMinibus) "მიკროავტობუსი • უახლოესი გაჩერება" else "ავტობუსი • უახლოესი გაჩერება",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VeloColors.TextMuted
                                        )
                                    }
                                    BlinkingLiveGreenDot(sizeDp = 6)
                                }
                            }
                        }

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
                                            focusedBusStop = null
                                            focusedParkBusyness = null
                                            tappedPointEstimate = est
                                            animateCameraTo(
                                                lat = place.lat,
                                                lon = place.lon,
                                                zoom = 16.5
                                            )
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

                // Clean Single-Row Quick Chips (decluttered for maximum open map space!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IhaeriMapStyle.entries.forEach { mode ->
                        val selected = activeStyle == mode
                        FilterChip(
                            selected = selected,
                            onClick = { activeStyle = mode },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Layers,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = { Text(mode.labelKa, style = MaterialTheme.typography.labelSmall) },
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
                        selected = showBusStopsOverlay,
                        onClick = {
                            val next = !showBusStopsOverlay
                            showBusStopsOverlay = next
                            if (!next) {
                                closeAllBusTracking()
                                nearbyBusStops = emptyList()
                            } else {
                                mapLibreRef?.cameraPosition?.let { cam ->
                                    val t = cam.target
                                    if (t != null && cam.zoom >= 14.0) {
                                        scope.launch {
                                            nearbyBusStops = BusStopService.fetchNearbyBusStops(t.latitude, t.longitude)
                                        }
                                    }
                                }
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsBus,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = { Text("ავტობუსები", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF2563EB),
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White,
                            containerColor = VeloColors.Surface.copy(alpha = 0.96f),
                            labelColor = VeloColors.TextPrimary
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
                            selectedContainerColor = Color(0xFF059669),
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White,
                            containerColor = VeloColors.Surface.copy(alpha = 0.96f),
                            labelColor = VeloColors.TextPrimary
                        )
                    )

                    val hasExtraActive = showClimbsOverlay || state.mapFilterPollutant != null
                    FilterChip(
                        selected = showExtraFilters || hasExtraActive,
                        onClick = { showExtraFilters = !showExtraFilters },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = { Text("ფილტრი", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (isDark) VeloColors.AccentTeal else Color(0xFF0F172A),
                            selectedLabelColor = if (isDark) Color(0xFF042F2E) else Color.White,
                            selectedLeadingIconColor = if (isDark) Color(0xFF042F2E) else Color.White,
                            containerColor = VeloColors.Surface.copy(alpha = 0.96f),
                            labelColor = VeloColors.TextPrimary
                        )
                    )
                }

                // Collapsible extra filters panel (Climbs & Pollutants)
                AnimatedVisibility(visible = showExtraFilters) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VeloColors.Surface.copy(alpha = 0.97f),
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, VeloColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = showClimbsOverlay,
                                    onClick = { showClimbsOverlay = !showClimbsOverlay },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Terrain, contentDescription = null, modifier = Modifier.size(14.dp))
                                    },
                                    label = { Text("აღმართები", style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFD97706),
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White,
                                        containerColor = VeloColors.SurfaceElevated,
                                        labelColor = VeloColors.TextPrimary
                                    )
                                )
                                FilterChip(
                                    selected = showTrafficLightsOverlay,
                                    onClick = { showTrafficLightsOverlay = !showTrafficLightsOverlay },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Traffic, contentDescription = null, modifier = Modifier.size(14.dp))
                                    },
                                    label = { Text("შუქნიშნები", style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFDC2626),
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White,
                                        containerColor = VeloColors.SurfaceElevated,
                                        labelColor = VeloColors.TextPrimary
                                    )
                                )
                                FilterChip(
                                    selected = showShopsOverlay,
                                    onClick = { showShopsOverlay = !showShopsOverlay },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Store, contentDescription = null, modifier = Modifier.size(14.dp))
                                    },
                                    label = { Text("მაღაზიები", style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFF1A73E8),
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White,
                                        containerColor = VeloColors.SurfaceElevated,
                                        labelColor = VeloColors.TextPrimary
                                    )
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val activeFilterBg = if (isDark) VeloColors.AccentTeal else Color(0xFF0F172A)
                                val activeFilterFg = if (isDark) Color(0xFF042F2E) else Color.White
                                FilterChip(
                                    selected = state.mapFilterPollutant == null,
                                    onClick = { onFilterPollutant(null) },
                                    label = { Text("ყველა", style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = activeFilterBg,
                                        selectedLabelColor = activeFilterFg,
                                        containerColor = VeloColors.SurfaceElevated,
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
                                            selectedContainerColor = activeFilterBg,
                                            selectedLabelColor = activeFilterFg,
                                            containerColor = VeloColors.SurfaceElevated,
                                            labelColor = VeloColors.TextPrimary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Always-visible legal Map Attribution pill (OSM ODbL / Esri / OpenFreeMap compliance)
                Surface(
                    onClick = { showMapAttributionDialog = true },
                    shape = RoundedCornerShape(50),
                    color = VeloColors.Surface.copy(alpha = 0.88f),
                    shadowElevation = 2.dp,
                    border = BorderStroke(0.8.dp, VeloColors.Border),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(
                        text = if (activeStyle.isSatelliteHybrid) {
                            "© Esri, Maxar • © OSM • OpenFreeMap"
                        } else {
                            "© OSM • OpenFreeMap • Esri"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        if (showMapAttributionDialog) {
            AlertDialog(
                onDismissRequest = { showMapAttributionDialog = false },
                containerColor = VeloColors.Surface,
                title = { Text("რუკისა და მონაცემების წყაროები", color = VeloColors.TextPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "• © OpenStreetMap contributors (ODbL 1.0)\n" +
                                "• OpenFreeMap / OpenMapTiles\n" +
                                "• Esri World Imagery & World Hillshade\n" +
                                "• air.gov.ge (NEA) • TTC • Open-Meteo • OSRM",
                            style = MaterialTheme.typography.bodySmall,
                            color = VeloColors.TextPrimary
                        )
                        Text(
                            text = LegalComplianceInfo.GOVERNMENT_DISCLAIMER_KA,
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloColors.TextSecondary
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showMapAttributionDialog = false
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(LegalComplianceInfo.PRIVACY_POLICY_URL))
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VeloColors.AccentTeal, contentColor = Color.White)
                    ) {
                        Text("Privacy Policy")
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = { showMapAttributionDialog = false }) {
                        Text("დახურვა", color = VeloColors.TextPrimary)
                    }
                }
            )
        }

        // Right-side My Location + Zoom Controls (clean — no 2D/3D toggle!)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = {
                    onRequestMyLocation()
                    val pos = liveNavLatLon ?: state.userLatLon
                    pos?.let { (lat, lon) ->
                        animateCameraTo(
                            lat = lat,
                            lon = lon,
                            zoom = if (isNavigating) 17.5 else 16.0
                        )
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
                onClick = { mapLibreRef?.animateCamera(CameraUpdateFactory.zoomIn()) },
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
                onClick = { mapLibreRef?.animateCamera(CameraUpdateFactory.zoomOut()) },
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
            val dwellInfo = state.dwellStatus
            if (dwellInfo != null && dwellInfo.dwellMinutes >= 10L && !isNavigating && !isTrackingBusOnMap) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = VeloColors.Surface.copy(alpha = 0.96f),
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.45f)),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "⏱️ ამ ადგილას: ${StationaryTracker.formatDwellDurationKa(dwellInfo.dwellMinutes)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = VeloColors.TextPrimary
                        )
                        Surface(
                            onClick = onPinDwellSpot,
                            shape = RoundedCornerShape(50),
                            color = VeloColors.AccentTeal.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "მონიშვნა",
                                    tint = VeloColors.AccentTeal,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "მონიშვნა",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = VeloColors.AccentTeal
                                )
                            }
                        }
                    }
                }
            }
            val st = focusedStation
            val pt = tappedPointEstimate
            val busStop = focusedBusStop
            val route = activeRoute
            val sRouteEta = searchedRouteEta

            if (isLoadingRouteEta) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = VeloColors.Surface.copy(alpha = 0.98f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = Color(0xFF00B38B)
                        )
                        Text(
                            text = "ვეძებთ უახლოეს გაჩერებას და ზუსტ დროს...",
                            style = MaterialTheme.typography.bodySmall,
                            color = VeloColors.TextPrimary
                        )
                    }
                }
            } else if (sRouteEta != null && !isTrackingBusOnMap && route == null) {
                val rColor = Color(sRouteEta.colorHex)
                val dir = sRouteEta.directions.getOrNull(selectedRouteDirIdx) ?: sRouteEta.directions.firstOrNull()
                val firstArr = dir?.arrivals?.firstOrNull()
                val rawFirstRemSec = if (dir != null && firstArr != null) {
                    val k = arrivalKey(dir.nearestStop.stopId, firstArr)
                    val targetMs = arrivalTargets[k] ?: (dir.fetchedAtMs + firstArr.arrivalMinutes * 60_000L)
                    ((targetMs - nowEpochMs) / 1000L).coerceAtLeast(0L)
                } else {
                    null
                }
                val closestSearchedVehicle = searchedRouteVehicles.firstOrNull()
                val firstRemSec = if (rawFirstRemSec != null && firstArr != null) {
                    BusStopService.computeFusedEtaSeconds(
                        ttcRemainingSec = rawFirstRemSec,
                        vehicleDistanceM = closestSearchedVehicle?.routeDistanceToStopM ?: closestSearchedVehicle?.distanceToUserStopM,
                        isMinibus = sRouteEta.route.isMinibus,
                        isApproaching = (closestSearchedVehicle?.stopsAway?.let { it >= 0 }) ?: isSearchedVehicleApproaching,
                        isRouteDistance = closestSearchedVehicle?.routeDistanceToStopM != null
                    )
                } else {
                    rawFirstRemSec
                }
                val searchedGpsCorrected = rawFirstRemSec != null && firstRemSec != null &&
                    firstRemSec + 20L < rawFirstRemSec
                val walkMin = dir?.let { (it.walkDistanceM / 75.0).roundToInt().coerceAtLeast(1) }
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = VeloColors.Surface.copy(alpha = 0.99f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    border = BorderStroke(1.2.dp, rColor.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        // Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = rColor
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (sRouteEta.route.isMinibus) {
                                        TtcMinibusVectorIcon(tint = Color.White, modifier = Modifier.size(17.dp))
                                    } else {
                                        TtcBusVectorIcon(tint = Color.White, modifier = Modifier.size(17.dp))
                                    }
                                    Text(
                                        text = sRouteEta.route.shortName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (sRouteEta.route.isMinibus) "მიკროავტობუსი" else "ავტობუსი",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = VeloColors.TextPrimary
                                    )
                                    BlinkingLiveGreenDot(sizeDp = 6)
                                }
                                Text(
                                    text = sRouteEta.route.longName.ifBlank { "თბილისის მარშრუტი" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeloColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    val refLat = state.userLatLon?.first ?: state.selectedStation?.lat ?: 41.7151
                                    val refLon = state.userLatLon?.second ?: state.selectedStation?.lon ?: 44.7871
                                    scope.launch {
                                        val updated = BusStopService.fetchRouteNearestStopEta(sRouteEta.route, refLat, refLon)
                                        if (updated != null) {
                                            val now = System.currentTimeMillis()
                                            updated.directions.forEach { d ->
                                                mergeArrivalTargets(d.nearestStop.copy(arrivals = d.arrivals), now)
                                            }
                                            searchedRouteEta = updated
                                            nowEpochMs = now
                                        }
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "განახლება", tint = rColor, modifier = Modifier.size(19.dp))
                            }
                            IconButton(
                                onClick = { searchedRouteEta = null },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "დახურვა", tint = VeloColors.TextSecondary, modifier = Modifier.size(19.dp))
                            }
                        }

                        // Direction Switcher
                        if (sRouteEta.directions.size > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                sRouteEta.directions.forEachIndexed { idx, d ->
                                    val sel = idx == selectedRouteDirIdx
                                    Surface(
                                        onClick = {
                                            selectedRouteDirIdx = idx
                                            animateCameraTo(d.nearestStop.lat, d.nearestStop.lon, zoom = 15.2)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (sel) rColor.copy(alpha = 0.16f) else VeloColors.SurfaceElevated,
                                        border = BorderStroke(1.dp, if (sel) rColor.copy(alpha = 0.65f) else VeloColors.Border),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "→ ${d.headsignKa}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (sel) rColor else VeloColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Nearest Stop & Hero Countdown Panel
                        if (dir != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = rColor.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, rColor.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "უახლოესი გაჩერება",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VeloColors.TextMuted
                                            )
                                            Text(
                                                text = dir.nearestStop.nameKa,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = VeloColors.TextPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${formatDistKa(dir.walkDistanceM.toDouble())} • ფეხით ~$walkMin წთ",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VeloColors.TextSecondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        if (firstArr != null && firstRemSec != null) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (firstArr.realtime) Color(0xFF10B981).copy(alpha = 0.16f) else VeloColors.Surface,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (firstArr.realtime) Color(0xFF10B981).copy(alpha = 0.5f) else VeloColors.Border
                                                )
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        if (firstArr.realtime) BlinkingLiveGreenDot(sizeDp = 7)
                                                        Text(
                                                            text = BusStopService.formatRemainingSecondsKa(firstRemSec, firstArr.realtime),
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (firstArr.realtime) Color(0xFF059669) else VeloColors.TextPrimary
                                                        )
                                                    }
                                                    Text(
                                                        text = if (firstArr.realtime) "GPS ლაივ" else "განრიგი",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = VeloColors.TextMuted
                                                    )
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = "რეისი არაა",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VeloColors.TextMuted
                                            )
                                        }
                                    }

                                    if (closestSearchedVehicle != null) {
                                        Text(
                                            text = "📍 №${sRouteEta.route.shortName} ახლა: ${closestSearchedVehicle.nearestStopNameKa} (${formatDistKa(closestSearchedVehicle.distanceToUserStopM.toDouble())})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = VeloColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // Upcoming next buses
                                    if (dir.arrivals.size > 1) {
                                        val nextTexts = dir.arrivals.drop(1).map { a ->
                                            val k = arrivalKey(dir.nearestStop.stopId, a)
                                            val tMs = arrivalTargets[k] ?: (dir.fetchedAtMs + a.arrivalMinutes * 60_000L)
                                            val rem = ((tMs - nowEpochMs) / 1000L).coerceAtLeast(0L)
                                            BusStopService.formatRemainingSecondsKa(rem, a.realtime)
                                        }
                                        Text(
                                            text = "შემდეგი: ${nextTexts.joinToString(" • ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VeloColors.TextSecondary
                                        )
                                    }

                                    if (firstRemSec != null && dir.walkDistanceM in 10..2500) {
                                        Text(
                                            text = BusStopService.formatHomeDepartureAdviceKa(
                                                remainingSec = firstRemSec,
                                                walkDistanceM = dir.walkDistanceM,
                                                isMinibus = sRouteEta.route.isMinibus,
                                                vehicleDistanceM = closestSearchedVehicle?.distanceToUserStopM
                                            ) + if (searchedGpsCorrected) " • ⚡ GPS" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF059669)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val arrToTrack = firstArr ?: LiveBusArrival(
                                            shortName = sRouteEta.route.shortName,
                                            colorHex = sRouteEta.colorHex,
                                            headsignKa = dir.headsignKa,
                                            isMinibus = sRouteEta.route.isMinibus,
                                            realtime = true,
                                            arrivalMinutes = 0,
                                            scheduledMinutes = null,
                                            patternSuffix = dir.patternSuffix
                                        )
                                        val stopWithArrivals = dir.nearestStop.copy(
                                            arrivals = dir.arrivals,
                                            fetchedAtMs = dir.fetchedAtMs
                                        )
                                        searchedRouteEta = null
                                        focusedBusStop = stopWithArrivals
                                        trackedArrival = arrToTrack
                                        liveTrackedVehicles = emptyList()
                                        animatedLiveVehicles = emptyList()
                                        trackedRoutePolyline = emptyList()
                                        trackedRouteBundle = null
                                        isTrackingBusOnMap = true
                                        autoFollowLiveBus = false
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 9.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = rColor, contentColor = Color.White)
                                ) {
                                    Text("🗺️ რუკაზე თვალთვალი", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        searchedRouteEta = null
                                        buildRouteTo(dir.nearestStop.lat, dir.nearestStop.lon, dir.nearestStop.nameKa, NavTravelMode.WALK)
                                    },
                                    modifier = Modifier.weight(0.9f),
                                    contentPadding = PaddingValues(vertical = 9.dp),
                                    border = BorderStroke(1.dp, rColor.copy(alpha = 0.55f))
                                ) {
                                    Text("🚶 გზა", style = MaterialTheme.typography.labelMedium, color = VeloColors.TextPrimary, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            } else if (isNavigating && route != null) {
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
                                contentColor = if (isDark) Color(0xFF042F2E) else Color.White
                            )
                        ) {
                            Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("აპლიკაციაშივე ნავიგაციის დაწყება", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            } else if (busStop != null) {
                val stopAir = remember(busStop.lat, busStop.lon, state.stations) {
                    AirInterpolator.estimateForPoint(
                        lat = busStop.lat,
                        lon = busStop.lon,
                        labelKa = busStop.nameKa,
                        stations = state.stations
                    )
                }
                val stopUsAqi = remember(stopAir) {
                    stopAir?.let { UsAqiCalculator.computeForPollutants(it.estimatedPollutants) }
                }
                val isMetroStop = busStop.vehicleMode == "SUBWAY"
                val accentColor = if (isMetroStop) Color(0xFFDC2626) else Color(0xFF00B38B)
                val hasBuses = busStop.arrivals.any { !it.isMinibus }
                val hasMinibuses = busStop.arrivals.any { it.isMinibus }
                val filteredArrivals = when (busFilterTab) {
                    1 -> busStop.arrivals.filter { !it.isMinibus }
                    2 -> busStop.arrivals.filter { it.isMinibus }
                    else -> busStop.arrivals
                }
                val activeTracked = trackedArrival ?: busStop.arrivals.firstOrNull { it.realtime } ?: busStop.arrivals.firstOrNull()
                // Match arrival strictly by BOTH shortName AND patternSuffix so reverse direction never displays opposite-direction ETA!
                val matchingStopArrival = activeTracked?.let { arr ->
                    busStop.arrivals.firstOrNull {
                        it.shortName.equals(arr.shortName, ignoreCase = true) &&
                            (arr.patternSuffix.isBlank() || it.patternSuffix.isBlank() || it.patternSuffix == arr.patternSuffix)
                    }
                }
                val trackedRemainingSec = matchingStopArrival?.let { arr ->
                    val k = arrivalKey(busStop.stopId, arr)
                    val targetMs = arrivalTargets[k] ?: ((busStop.fetchedAtMs.takeIf { it > 0L } ?: nowEpochMs) + arr.arrivalMinutes * 60_000L)
                    ((targetMs - nowEpochMs) / 1000L).coerceAtLeast(0L)
                }
                val closestVehicle = liveTrackedVehicles.firstOrNull { it.isActiveInTrip } ?: liveTrackedVehicles.firstOrNull()
                val fusedTrackedRemainingSec = if (activeTracked != null && trackedRemainingSec != null && closestVehicle?.isActiveInTrip == true) {
                    BusStopService.computeFusedEtaSeconds(
                        ttcRemainingSec = trackedRemainingSec,
                        vehicleDistanceM = closestVehicle.routeDistanceToStopM ?: closestVehicle.distanceToUserStopM,
                        isMinibus = activeTracked.isMinibus,
                        isApproaching = (closestVehicle.stopsAway?.let { it >= 0 }) ?: isVehicleApproaching,
                        isRouteDistance = closestVehicle.routeDistanceToStopM != null
                    )
                } else {
                    trackedRemainingSec
                }
                val gpsCorrected = trackedRemainingSec != null && fusedTrackedRemainingSec != null &&
                    fusedTrackedRemainingSec + 20L < trackedRemainingSec
                val walkDistM = state.userLatLon?.let { (uLat, uLon) ->
                    (AirInterpolator.haversineKm(uLat, uLon, busStop.lat, busStop.lon) * 1000.0).roundToInt()
                }
                if (isTrackingBusOnMap && activeTracked != null) {
                    val tColor = Color(activeTracked.colorHex)
                    val countdownText = when {
                        fusedTrackedRemainingSec != null ->
                            BusStopService.formatRemainingSecondsKa(fusedTrackedRemainingSec, matchingStopArrival?.realtime ?: activeTracked.realtime)
                        isFlippingDirection -> "..."
                        else -> "—"
                    }
                    val activeBundle = trackedRouteBundle?.takeIf {
                        it.shortName.equals(activeTracked.shortName, ignoreCase = true)
                    }
                    val routeStopsList = activeBundle?.stops.orEmpty()
                    val canFlipDirection = (activeBundle?.allPatterns?.size ?: 0) >= 2
                    val isLoopRoute = activeBundle != null && activeBundle.allPatterns.size <= 1
                    val liveStopIndices = liveTrackedVehicles.mapNotNull { v ->
                        if (v.isActiveInTrip && v.routeStopIndex >= 0) v.routeStopIndex else null
                    }.toSet()
                    val targetStopIdx = if (routeStopsList.isNotEmpty()) {
                        val exact = routeStopsList.indexOfFirst { it.stopId == busStop.stopId }
                        if (exact >= 0) exact else {
                            val nearest = routeStopsList.withIndex().minByOrNull { (_, s) ->
                                AirInterpolator.haversineKm(busStop.lat, busStop.lon, s.lat, s.lon) * 1000.0
                            }
                            if (nearest != null &&
                                AirInterpolator.haversineKm(busStop.lat, busStop.lon, nearest.value.lat, nearest.value.lon) * 1000.0 <= 120.0
                            ) {
                                nearest.index
                            } else {
                                -1
                            }
                        }
                    } else {
                        -1
                    }
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = VeloColors.Surface.copy(alpha = 0.99f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                        border = BorderStroke(1.2.dp, tColor.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Drag handle pill — tap to expand/collapse live stop timeline
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showRouteStopsTimeline = !showRouteStopsTimeline }
                                    .padding(vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(38.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(VeloColors.TextMuted.copy(alpha = 0.45f))
                                )
                            }

                            // TTC Route Header + Direction Flip (⇅) + Live Countdown
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = tColor
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (activeTracked.isMinibus) {
                                            TtcMinibusVectorIcon(tint = Color.White, modifier = Modifier.size(15.dp))
                                        } else {
                                            TtcBusVectorIcon(tint = Color.White, modifier = Modifier.size(15.dp))
                                        }
                                        Text(
                                            text = activeTracked.shortName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    val routeTitle = if (activeBundle != null && activeBundle.originNameKa.isNotBlank()) {
                                        "${activeBundle.originNameKa} → ${activeBundle.destinationNameKa}"
                                    } else {
                                        activeTracked.headsignKa
                                    }
                                    Text(
                                        text = routeTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = VeloColors.TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val stopsAwayLabel = closestVehicle?.stopsAway?.takeIf { it >= 0 }?.let {
                                        if (it == 0) " • მოდის" else " • $it გაჩერებაში"
                                    }.orEmpty()
                                    val vehicleDist = closestVehicle?.let { it.routeDistanceToStopM ?: it.distanceToUserStopM }
                                    Text(
                                        text = when {
                                            closestVehicle != null && vehicleDist != null ->
                                                "📍 ${closestVehicle.nearestStopNameKa}$stopsAwayLabel (${formatDistKa(vehicleDist.toDouble())})"
                                            isLoadingLiveVehicles ->
                                                "ვეძებთ GPS პოზიციას..."
                                            else ->
                                                "GPS სიგნალი იტვირთება..."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VeloColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (closestVehicle != null && closestBusStationarySec >= 18L && closestBusAtSignal) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFFF59E0B).copy(alpha = 0.16f),
                                            border = BorderStroke(0.8.dp, Color(0xFFD97706).copy(alpha = 0.55f))
                                        ) {
                                            Text(
                                                text = "🚦 შუქნიშანთან დგას (${formatShortSecKa(closestBusStationarySec)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFFB45309),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else if (closestVehicle != null && closestBusStationarySec >= 25L) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = VeloColors.SurfaceElevated,
                                            border = BorderStroke(0.8.dp, VeloColors.Border)
                                        ) {
                                            Text(
                                                text = "⏸️ შეჩერებულია (${formatShortSecKa(closestBusStationarySec)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VeloColors.TextSecondary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF10B981).copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        if (activeTracked.realtime) {
                                            BlinkingLiveGreenDot(sizeDp = 6)
                                        }
                                        Text(
                                            text = countdownText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF059669),
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (canFlipDirection && activeBundle != null) {
                                    Surface(
                                        onClick = {
                                            if (isFlippingDirection) return@Surface
                                            val curSuffix = activeBundle.patternSuffix
                                            val other = activeBundle.allPatterns.firstOrNull { it.first != curSuffix }
                                            if (other != null) {
                                                // Single atomic state flip — LaunchedEffect handles bundle, stop sync & camera framing!
                                                isFlippingDirection = true
                                                pendingDirectionSync = true
                                                autoFollowLiveBus = false
                                                trackedRouteBundle = null
                                                trackedRoutePolyline = emptyList()
                                                liveTrackedVehicles = emptyList()
                                                animatedLiveVehicles = emptyList()
                                                trackedArrival = activeTracked.copy(
                                                    patternSuffix = other.first,
                                                    headsignKa = other.second.ifBlank { activeTracked.headsignKa }
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = tColor.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, tColor.copy(alpha = 0.55f)),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (isFlippingDirection) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = tColor
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.SwapVert,
                                                    contentDescription = "მიმართულების შეცვლა",
                                                    tint = tColor,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    }
                                } else if (isLoopRoute) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = VeloColors.SurfaceElevated,
                                        border = BorderStroke(1.dp, VeloColors.Border)
                                    ) {
                                        Text(
                                            text = "↻ წრიული",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = VeloColors.TextSecondary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            if (walkDistM != null && fusedTrackedRemainingSec != null && walkDistM in 10..2500) {
                                Text(
                                    text = BusStopService.formatHomeDepartureAdviceKa(
                                        remainingSec = fusedTrackedRemainingSec,
                                        walkDistanceM = walkDistM,
                                        isMinibus = activeTracked.isMinibus,
                                        vehicleDistanceM = closestVehicle?.routeDistanceToStopM ?: closestVehicle?.distanceToUserStopM
                                    ) + if (gpsCorrected) " • ⚡ GPS" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF059669)
                                )
                            }

                            // Expandable TTC Vertical Dotted Stop Timeline with live bus stop highlight pill
                            AnimatedVisibility(visible = showRouteStopsTimeline && routeStopsList.isNotEmpty()) {
                                val connectorColor = VeloColors.TextMuted.copy(alpha = 0.55f)
                                val dotColorDefault = VeloColors.TextMuted.copy(alpha = 0.72f)
                                val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(7f, 7f), 0f) }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 215.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(VeloColors.SurfaceElevated.copy(alpha = 0.65f))
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    routeStopsList.forEachIndexed { idx, routeStop ->
                                        val hasLiveBus = idx in liveStopIndices
                                        val isTargetStop = idx == targetStopIdx
                                        val isFirst = idx == 0
                                        val isLast = idx == routeStopsList.lastIndex
                                        val stopLabel = if (!routeStop.stopCode.isNullOrBlank()) {
                                            "${routeStop.nameKa} - [${routeStop.stopCode}]"
                                        } else {
                                            routeStop.nameKa
                                        }

                                        if (hasLiveBus) {
                                            Surface(
                                                onClick = {
                                                    autoFollowLiveBus = false
                                                    animateCameraTo(routeStop.lat, routeStop.lon, zoom = 16.5)
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFFEF4444),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 2.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    if (activeTracked.isMinibus) {
                                                        TtcMinibusVectorIcon(tint = Color.White, modifier = Modifier.size(16.dp))
                                                    } else {
                                                        TtcBusVectorIcon(tint = Color.White, modifier = Modifier.size(16.dp))
                                                    }
                                                    Text(
                                                        text = stopLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (isTargetStop) {
                                                        Text(
                                                            text = "📍",
                                                            fontSize = 12.sp
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        autoFollowLiveBus = false
                                                        animateCameraTo(routeStop.lat, routeStop.lon, zoom = 16.5)
                                                    }
                                                    .padding(end = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                ComposeCanvas(
                                                    modifier = Modifier
                                                        .width(26.dp)
                                                        .height(34.dp)
                                                ) {
                                                    val cx = size.width / 2f
                                                    val cy = size.height / 2f
                                                    if (!isFirst) {
                                                        drawLine(
                                                            color = connectorColor,
                                                            start = Offset(cx, 0f),
                                                            end = Offset(cx, cy - 5.dp.toPx()),
                                                            strokeWidth = 2.dp.toPx(),
                                                            pathEffect = dashEffect
                                                        )
                                                    }
                                                    if (!isLast) {
                                                        drawLine(
                                                            color = connectorColor,
                                                            start = Offset(cx, cy + 5.dp.toPx()),
                                                            end = Offset(cx, size.height),
                                                            strokeWidth = 2.dp.toPx(),
                                                            pathEffect = dashEffect
                                                        )
                                                    }
                                                    drawCircle(
                                                        color = if (isTargetStop) tColor else dotColorDefault,
                                                        radius = if (isTargetStop) 5.5.dp.toPx() else 4.2.dp.toPx(),
                                                        center = Offset(cx, cy)
                                                    )
                                                    if (isTargetStop) {
                                                        drawCircle(
                                                            color = Color.White,
                                                            radius = 2.2.dp.toPx(),
                                                            center = Offset(cx, cy)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = stopLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isTargetStop) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isTargetStop) tColor else VeloColors.TextPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(vertical = 5.dp)
                                                )
                                                if (isTargetStop) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = tColor.copy(alpha = 0.14f)
                                                    ) {
                                                        Text(
                                                            text = "📍 გაჩერება",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = tColor,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (autoFollowLiveBus) {
                                    Button(
                                        onClick = {
                                            autoFollowLiveBus = false
                                        },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 7.dp, horizontal = 6.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = tColor,
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Text("🎯 მიჰყვება", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            val followTarget = liveTrackedVehicles.firstOrNull { it.isActiveInTrip }
                                            if (followTarget != null) {
                                                autoFollowLiveBus = true
                                                animateCameraTo(followTarget.lat, followTarget.lon, zoom = 16.4, durationMs = 550)
                                            }
                                        },
                                        enabled = liveTrackedVehicles.any { it.isActiveInTrip },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 7.dp, horizontal = 6.dp),
                                        border = BorderStroke(1.dp, tColor.copy(alpha = 0.65f))
                                    ) {
                                        Text("🎯 ავტობუსზე", style = MaterialTheme.typography.labelSmall, color = tColor, maxLines = 1)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        autoFollowLiveBus = false
                                        if (trackedRoutePolyline.size >= 2) {
                                            frameRoutePolyline(trackedRoutePolyline)
                                        } else {
                                            closestVehicle?.let { frameBusAndStop(it, busStop) }
                                                ?: animateCameraTo(busStop.lat, busStop.lon, zoom = 15.8)
                                        }
                                    },
                                    modifier = Modifier.weight(0.95f),
                                    contentPadding = PaddingValues(vertical = 7.dp, horizontal = 6.dp),
                                    border = BorderStroke(1.dp, VeloColors.Border)
                                ) {
                                    Text("🗺️ ხაზი", style = MaterialTheme.typography.labelSmall, color = VeloColors.TextPrimary, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { showRouteStopsTimeline = !showRouteStopsTimeline },
                                    modifier = Modifier.weight(1.05f),
                                    contentPadding = PaddingValues(vertical = 7.dp, horizontal = 4.dp),
                                    border = BorderStroke(1.dp, VeloColors.Border)
                                ) {
                                    Text(
                                        text = "გაჩერებები",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VeloColors.TextPrimary,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = if (showRouteStopsTimeline) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = null,
                                        tint = VeloColors.TextPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = VeloColors.Surface.copy(alpha = 0.99f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Authentic TTC Header with crisp custom vector bus icon
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accentColor,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isMetroStop) {
                                        Text(
                                            text = "M",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp
                                        )
                                    } else {
                                        TtcBusVectorIcon(
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = busStop.nameKa,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = VeloColors.TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (!busStop.stopCode.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = VeloColors.SurfaceElevated
                                        ) {
                                            Text(
                                                text = "ID ${busStop.stopCode}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = VeloColors.TextSecondary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (busStop.isTtcOfficial) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Color(0xFF10B981).copy(alpha = 0.14f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                BlinkingLiveGreenDot(sizeDp = 7)
                                                Text(
                                                    text = "LIVE",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF059669)
                                                )
                                            }
                                        }
                                    }
                                    stopUsAqi?.let {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(it.category.pillBgHex)
                                        ) {
                                            Text(
                                                text = "${it.aqi} AQI",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(it.category.pillTextHex),
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (busStop.isTtcOfficial) {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            isLoadingBusStop = true
                                            val updated = BusStopService.fetchLiveArrivalsForStop(busStop)
                                            if (focusedBusStop?.stopId == busStop.stopId) {
                                                val now = System.currentTimeMillis()
                                                mergeArrivalTargets(updated, now)
                                                focusedBusStop = updated
                                                nowEpochMs = now
                                                isLoadingBusStop = false
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "განახლება",
                                        tint = accentColor,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { closeAllBusTracking() },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "დახურვა",
                                    tint = VeloColors.TextSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        // Live Bus GPS Location ("სად არის ამჟამად") + Home Departure Planner Banner
                        if (busStop.isTtcOfficial && activeTracked != null) {
                            val trackColor = Color(activeTracked.colorHex)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = trackColor.copy(alpha = 0.09f),
                                border = BorderStroke(1.dp, trackColor.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            if (activeTracked.isMinibus) {
                                                TtcMinibusVectorIcon(tint = trackColor, modifier = Modifier.size(16.dp))
                                            } else {
                                                TtcBusVectorIcon(tint = trackColor, modifier = Modifier.size(16.dp))
                                            }
                                            Text(
                                                text = when {
                                                    closestVehicle != null ->
                                                        "№${activeTracked.shortName} ახლა: ${closestVehicle.nearestStopNameKa} (${formatDistKa(closestVehicle.distanceToUserStopM.toDouble())})"
                                                    isLoadingLiveVehicles ->
                                                        "ვეძებთ №${activeTracked.shortName}-ის GPS პოზიციას..."
                                                    else ->
                                                        "№${activeTracked.shortName} • GPS პოზიცია მალე განახლდება"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = VeloColors.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (closestVehicle != null) {
                                            Surface(
                                                onClick = {
                                                    isTrackingBusOnMap = true
                                                    autoFollowLiveBus = false
                                                    frameBusAndStop(closestVehicle, busStop)
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                color = trackColor
                                            ) {
                                                Text(
                                                    text = "რუკაზე",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (walkDistM != null && fusedTrackedRemainingSec != null && walkDistM in 10..2500) {
                                        Text(
                                            text = BusStopService.formatHomeDepartureAdviceKa(
                                                remainingSec = fusedTrackedRemainingSec,
                                                walkDistanceM = walkDistM,
                                                isMinibus = activeTracked.isMinibus,
                                                vehicleDistanceM = closestVehicle?.distanceToUserStopM
                                            ) + if (gpsCorrected) " • ⚡ GPS" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (fusedTrackedRemainingSec - ((walkDistM / 75.0).roundToInt().coerceAtLeast(1) * 60L) - 60L <= 60L) {
                                                Color(0xFF059669)
                                            } else {
                                                VeloColors.TextSecondary
                                            },
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }

                        // Filter tabs with crisp custom vector bus/minibus icons
                        if (busStop.isTtcOfficial && hasBuses && hasMinibuses) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    0 to "ყველა (${busStop.arrivals.size})",
                                    1 to "ავტობუსი",
                                    2 to "მიკროავტობუსი"
                                ).forEach { (idx, label) ->
                                    val sel = busFilterTab == idx
                                    val tabTint = when (idx) {
                                        1 -> Color(0xFF00B38B)
                                        2 -> Color(0xFF0033B4)
                                        else -> VeloColors.AccentTeal
                                    }
                                    val fg = if (sel) tabTint else VeloColors.TextSecondary
                                    Surface(
                                        onClick = { busFilterTab = idx },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (sel) tabTint.copy(alpha = 0.16f) else VeloColors.SurfaceElevated,
                                        border = BorderStroke(
                                            1.dp,
                                            if (sel) tabTint.copy(alpha = 0.65f) else VeloColors.Border
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (idx == 1) {
                                                TtcBusVectorIcon(tint = fg, modifier = Modifier.size(13.dp))
                                            } else if (idx == 2) {
                                                TtcMinibusVectorIcon(tint = fg, modifier = Modifier.size(13.dp))
                                            }
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                                color = fg
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isLoadingBusStop && busStop.arrivals.isEmpty() && busStop.routes.isEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = accentColor
                                )
                                Text(
                                    text = "იტვირთება TTC რეალური დროის ტაბლო...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeloColors.TextSecondary
                                )
                            }
                        } else if (busStop.isTtcOfficial) {
                            if (filteredArrivals.isEmpty()) {
                                Text(
                                    text = "ამ წუთას მოახლოებული ტრანსპორტი არ ფიქსირდება",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeloColors.TextMuted,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 210.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    filteredArrivals.forEach { arrival ->
                                        val badgeBg = Color(arrival.colorHex)
                                        val isRowTracked = activeTracked?.shortName == arrival.shortName &&
                                            activeTracked.patternSuffix == arrival.patternSuffix
                                        val k = arrivalKey(busStop.stopId, arrival)
                                        val targetMs = arrivalTargets[k] ?: ((busStop.fetchedAtMs.takeIf { it > 0L } ?: nowEpochMs) + arrival.arrivalMinutes * 60_000L)
                                        val rawRemSec = ((targetMs - nowEpochMs) / 1000L).coerceAtLeast(0L)
                                        val remSec = if (isRowTracked && fusedTrackedRemainingSec != null) fusedTrackedRemainingSec else rawRemSec
                                        val countdownText = BusStopService.formatRemainingSecondsKa(
                                            remainingSec = remSec,
                                            isRealtime = arrival.realtime
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (isRowTracked) badgeBg.copy(alpha = 0.10f)
                                                    else VeloColors.SurfaceElevated
                                                )
                                                .clickable {
                                                    val changedRoute = trackedArrival?.shortName != arrival.shortName ||
                                                        trackedArrival?.patternSuffix != arrival.patternSuffix
                                                    trackedArrival = arrival
                                                    if (changedRoute) {
                                                        liveTrackedVehicles = emptyList()
                                                        animatedLiveVehicles = emptyList()
                                                        trackedRoutePolyline = emptyList()
                                                        trackedRouteBundle = null
                                                    }
                                                    isTrackingBusOnMap = true
                                                    autoFollowLiveBus = false
                                                    liveTrackedVehicles.firstOrNull()?.let {
                                                        frameBusAndStop(it, busStop)
                                                    }
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                                        ) {
                                            // Official TTC Route Badge with crisp custom vector bus/minibus icon
                                            Surface(
                                                shape = RoundedCornerShape(9.dp),
                                                color = badgeBg
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    if (arrival.isMinibus) {
                                                        TtcMinibusVectorIcon(tint = Color.White, modifier = Modifier.size(13.dp))
                                                    } else {
                                                        TtcBusVectorIcon(tint = Color.White, modifier = Modifier.size(13.dp))
                                                    }
                                                    Text(
                                                        text = arrival.shortName,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                            // Destination + Vehicle Type
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = arrival.headsignKa,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Medium,
                                                    color = VeloColors.TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = (if (arrival.isMinibus) "მიკროავტობუსი" else "ავტობუსი") +
                                                        (if (arrival.realtime) " • GPS ლაივ" else " • განრიგი") +
                                                        (if (isRowTracked) " • რუკაზე" else ""),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isRowTracked) badgeBg else VeloColors.TextMuted
                                                )
                                            }
                                            // Live Countdown Pill with Blinking Green Indicator & Ticking Seconds
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (arrival.realtime) {
                                                    Color(0xFF10B981).copy(alpha = 0.14f)
                                                } else {
                                                    VeloColors.Surface
                                                },
                                                border = if (arrival.realtime) {
                                                    BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.45f))
                                                } else {
                                                    BorderStroke(1.dp, VeloColors.Border)
                                                }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    if (arrival.realtime) {
                                                        BlinkingLiveGreenDot(sizeDp = 6)
                                                    }
                                                    Text(
                                                        text = countdownText,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (arrival.realtime) {
                                                            Color(0xFF059669)
                                                        } else {
                                                            VeloColors.TextSecondary
                                                        },
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (busStop.routes.isEmpty()) {
                            Text(
                                text = "ამ გაჩერებაზე მარშრუტების ნომრები ბაზაში არ მოიძებნა",
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextMuted
                            )
                        } else {
                            // Non-Tbilisi OSM fallback route list
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                busStop.routes.forEach { rt ->
                                    val badgeColor = if (rt.isMinibus) Color(0xFF0033B4) else Color(0xFF00B38B)
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = badgeColor
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (rt.isMinibus) {
                                                TtcMinibusVectorIcon(tint = Color.White, modifier = Modifier.size(12.dp))
                                            } else {
                                                TtcBusVectorIcon(tint = Color.White, modifier = Modifier.size(12.dp))
                                            }
                                            Text(
                                                text = "№${rt.ref}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { buildRouteTo(busStop.lat, busStop.lon, busStop.nameKa, NavTravelMode.WALK) },
                            enabled = !isRouting,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = Color.White
                            )
                        ) {
                            Text("🚶 ფეხით გზა გაჩერებამდე", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                }
            } else if (pt != null) {
                val accent = pt.overallLevel.color
                val parkBusy = focusedParkBusyness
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
                                focusedParkBusyness = null
                                focusedRoadsidePoi = null
                                focusedPinnedSpot = null
                                onClearMapTarget()
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "დახურვა",
                                    tint = VeloColors.TextSecondary
                                )
                            }
                        }

                        val activePoi = focusedRoadsidePoi
                        val activePin = focusedPinnedSpot
                        if (activePoi != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(activePoi.category.colorHex).copy(alpha = 0.11f),
                                border = BorderStroke(1.dp, Color(activePoi.category.colorHex).copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "${activePoi.category.emoji} ${activePoi.category.labelKa}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(activePoi.category.colorHex)
                                    )
                                    if (!activePoi.addressKa.isNullOrBlank()) {
                                        Text(
                                            text = "📍 ${activePoi.addressKa}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VeloColors.TextPrimary
                                        )
                                    }
                                    if (!activePoi.openingHours.isNullOrBlank()) {
                                        Text(
                                            text = "🕒 ${activePoi.openingHours}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VeloColors.TextSecondary
                                        )
                                    }
                                }
                            }
                        } else if (activePin != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = VeloColors.AccentTeal.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "📌 დაყოვნება: ${StationaryTracker.formatDwellDurationKa(activePin.durationMin)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = VeloColors.AccentTeal
                                        )
                                        if (activePin.savedAtKa.isNotBlank()) {
                                            Text(
                                                text = "მონიშნულია: ${activePin.savedAtKa}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VeloColors.TextSecondary
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            onRemovePinnedSpot(activePin.id)
                                            focusedPinnedSpot = null
                                            tappedPointEstimate = null
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "წაშლა",
                                            tint = Color(0xFFDC2626),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Prominent Park Crowd Load Bar when viewing a park
                        if (parkBusy != null) {
                            val busyColor = Color(parkBusy.level.colorHex)
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = busyColor.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, busyColor.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "👥 სავარაუდო დატვირთულობა: ~${parkBusy.percent}% • ${parkBusy.level.labelKa}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = busyColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = parkBusy.peakHoursKa,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VeloColors.TextSecondary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { parkBusy.percent / 100f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = busyColor,
                                        trackColor = VeloColors.SurfaceElevated
                                    )
                                    Text(
                                        text = parkBusy.detailKa,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VeloColors.TextSecondary
                                    )
                                }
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
                                        imageVector = Icons.AutoMirrored.Rounded.DirectionsBike,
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
                                    contentColor = if (isDark) Color(0xFF042F2E) else Color.White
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

                        val stUsAqi = remember(st) { UsAqiCalculator.computeForStation(st) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(stUsAqi.category.pillBgHex)
                            ) {
                                Text(
                                    text = "${stUsAqi.aqi} US AQI • ${stUsAqi.category.labelKa}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(stUsAqi.category.pillTextHex),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Text(
                                text = "ველო: ${st.cycling.score}",
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextSecondary,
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
                                    contentColor = if (isDark) Color(0xFF042F2E) else Color.White
                                )
                            ) {
                                Text("🧭 გზა აქამდე", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Legend Bar (hidden whenever ANY card/panel is active for maximum clean open map!)
            if (!isNavigating && !isTrackingBusOnMap && busStop == null && sRouteEta == null && !isLoadingRouteEta && pt == null && st == null && route == null) {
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

private fun createAqiMarkerBitmap(
    context: android.content.Context,
    fillColor: Int,
    textColor: Int,
    label: String,
    isCustomPin: Boolean,
    sizeDp: Int? = null
): Bitmap {
    val density = context.resources.displayMetrics.density
    val finalDp = sizeDp ?: if (isCustomPin) 44 else 38
    val sizePx = (finalDp * density).toInt()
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
        textSize = (if (isEmoji) (if (finalDp <= 32) 14f else 19f) else if (isCustomPin) 11f else 11.5f) * density
        textAlign = Paint.Align.CENTER
        isFakeBoldText = !isEmoji
    }

    canvas.drawCircle(cx, cy, radius + 2.5f * density, borderPaint)
    canvas.drawCircle(cx, cy, radius, fillPaint)
    val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(label, cx, textY, textPaint)

    return bitmap
}
private fun createBadgeMarkerBitmap(
    context: android.content.Context,
    fillColor: Int,
    borderColor: Int,
    textColor: Int,
    label: String
): Bitmap {
    val density = context.resources.displayMetrics.density
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = 10f * density
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    val padX = 8f * density
    val w = (textPaint.measureText(label) + padX * 2).toInt().coerceAtLeast((42 * density).toInt())
    val h = (24 * density).toInt()
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val rect = RectF(1.5f * density, 1.5f * density, w - 1.5f * density, h - 1.5f * density)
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
    return bitmap
}
@Composable
private fun BlinkingLiveGreenDot(sizeDp: Int = 8) {
    val transition = rememberInfiniteTransition(label = "ttc_live_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ttc_dot_alpha"
    )
    Box(
        modifier = Modifier.size((sizeDp + 6).dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size((sizeDp + 5).dp)
                .clip(CircleShape)
                .background(Color(0xFF10B981).copy(alpha = pulseAlpha * 0.42f))
        )
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(Color(0xFF10B981).copy(alpha = 0.45f + pulseAlpha * 0.55f))
        )
    }
}

private fun createTtcStopPinBitmap(
    context: android.content.Context,
    isMetro: Boolean,
    isSelected: Boolean
): Bitmap {
    val density = context.resources.displayMetrics.density
    val w = ((if (isSelected) 38 else 30) * density).toInt()
    val h = ((if (isSelected) 44 else 35) * density).toInt()
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val cx = w / 2f
    val boxSize = w * 0.72f
    val left = cx - boxSize / 2f
    val top = 3f * density
    val bottom = top + boxSize
    val tipY = h - 2f * density
    val corner = boxSize * 0.30f

    val pinFillColor = when {
        isMetro && isSelected -> android.graphics.Color.parseColor("#991B1B")
        isMetro -> android.graphics.Color.parseColor("#DC2626")
        isSelected -> android.graphics.Color.parseColor("#2563EB")
        else -> android.graphics.Color.parseColor("#1E293B")
    }
    val borderColor = if (isSelected) {
        if (isMetro) android.graphics.Color.parseColor("#FCA5A5") else android.graphics.Color.parseColor("#BFDBFE")
    } else {
        android.graphics.Color.WHITE
    }
    val borderPad = 1.9f * density

    val outerTip = Path().apply {
        moveTo(cx - boxSize * 0.22f, bottom - 2f * density)
        lineTo(cx, tipY)
        lineTo(cx + boxSize * 0.22f, bottom - 2f * density)
        close()
    }
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = borderColor
        style = Paint.Style.FILL
        setShadowLayer(2.6f * density, 0f, 1.5f * density, android.graphics.Color.argb(105, 15, 23, 42))
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = pinFillColor
        style = Paint.Style.FILL
    }

    // Modern rounded-squircle badge with soft shadow & crisp white rim
    canvas.drawPath(outerTip, shadowPaint)
    canvas.drawRoundRect(
        RectF(left - borderPad, top - borderPad, left + boxSize + borderPad, bottom + borderPad),
        corner + borderPad * 0.5f,
        corner + borderPad * 0.5f,
        shadowPaint
    )
    val innerTip = Path().apply {
        moveTo(cx - boxSize * 0.16f, bottom - 2.2f * density)
        lineTo(cx, tipY - 2.0f * density)
        lineTo(cx + boxSize * 0.16f, bottom - 2.2f * density)
        close()
    }
    canvas.drawPath(innerTip, fillPaint)
    canvas.drawRoundRect(RectF(left, top, left + boxSize, bottom), corner, corner, fillPaint)

    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    val iconCy = (top + bottom) / 2f

    if (isMetro) {
        val mPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = boxSize * 0.58f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val textY = iconCy - (mPaint.descent() + mPaint.ascent()) / 2f
        canvas.drawText("M", cx, textY, mPaint)
    } else {
        // Refined geometric city bus silhouette
        val bw = boxSize * 0.54f
        val bh = boxSize * 0.52f
        val bl = cx - bw / 2f
        val bt = iconCy - bh / 2f
        val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pinFillColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(bl, bt, bl + bw, bt + bh * 0.85f), 2.2f * density, 2.2f * density, whitePaint)
        canvas.drawRoundRect(RectF(bl + bw * 0.14f, bt + bh * 0.15f, bl + bw * 0.86f, bt + bh * 0.50f), 1.1f * density, 1.1f * density, cutPaint)
        canvas.drawCircle(bl + bw * 0.25f, bt + bh * 0.68f, bw * 0.085f, cutPaint)
        canvas.drawCircle(bl + bw * 0.75f, bt + bh * 0.68f, bw * 0.085f, cutPaint)
        val wheelW = bw * 0.19f
        canvas.drawRoundRect(RectF(bl + bw * 0.13f, bt + bh * 0.81f, bl + bw * 0.13f + wheelW, bt + bh), 0.9f * density, 0.9f * density, whitePaint)
        canvas.drawRoundRect(RectF(bl + bw * 0.87f - wheelW, bt + bh * 0.81f, bl + bw * 0.87f, bt + bh), 0.9f * density, 0.9f * density, whitePaint)

        // Subtle sky-blue transit indicator dot on top-right corner of unselected slate stops
        if (!isSelected) {
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#38BDF8")
                style = Paint.Style.FILL
            }
            canvas.drawCircle(left + boxSize - 3.0f * density, top + 3.0f * density, 2.3f * density, dotPaint)
        }
    }

    return bitmap
}

private fun createTrafficLightIconBitmap(context: android.content.Context): Bitmap {
    val d = context.resources.displayMetrics.density
    val w = (14 * d).toInt()
    val h = (24 * d).toInt()
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val pad = 1.5f * d
    val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        setShadowLayer(2f * d, 0f, 1f * d, android.graphics.Color.argb(90, 0, 0, 0))
    }
    val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#111827") }
    c.drawRoundRect(RectF(pad - 1f * d, pad - 1f * d, w - pad + 1f * d, h - pad + 1f * d), 4.5f * d, 4.5f * d, rim)
    c.drawRoundRect(RectF(pad, pad, w - pad, h - pad), 3.8f * d, 3.8f * d, body)
    val r = 2.0f * d
    val cx = w / 2f
    val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    lightPaint.color = android.graphics.Color.parseColor("#EF4444")
    c.drawCircle(cx, h * 0.25f, r, lightPaint)
    lightPaint.color = android.graphics.Color.parseColor("#F59E0B")
    c.drawCircle(cx, h * 0.50f, r, lightPaint)
    lightPaint.color = android.graphics.Color.parseColor("#22C55E")
    c.drawCircle(cx, h * 0.75f, r, lightPaint)
    return bmp
}

private fun createRoadsidePoiBitmap(
    context: android.content.Context,
    poi: RoadsidePoi,
    isDark: Boolean
): Bitmap {
    val d = context.resources.displayMetrics.density
    val shortName = poi.nameKa.take(16).let { if (poi.nameKa.length > 16) "$it…" else it }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isDark) android.graphics.Color.parseColor("#F1F5F9") else android.graphics.Color.parseColor("#1F2937")
        textSize = 10.5f * d
        isFakeBoldText = true
    }
    val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 10.5f * d
        textAlign = Paint.Align.CENTER
    }
    val circleD = 18f * d
    val textW = textPaint.measureText(shortName)
    val w = (circleD + textW + 14f * d).toInt().coerceAtLeast((24 * d).toInt())
    val h = (24f * d).toInt()
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val pillH = 20f * d
    val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isDark) android.graphics.Color.parseColor("#E61E293B") else android.graphics.Color.parseColor("#F2FFFFFF")
        setShadowLayer(1.8f * d, 0f, 1f * d, android.graphics.Color.argb(70, 15, 23, 42))
    }
    val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = (poi.category.colorHex.toInt() and 0x00FFFFFF) or 0x66000000
        style = Paint.Style.STROKE
        strokeWidth = 1f * d
    }
    val rect = RectF(1.5f * d, 1.5f * d, w - 1.5f * d, 1.5f * d + pillH)
    c.drawRoundRect(rect, pillH / 2f, pillH / 2f, pillBg)
    c.drawRoundRect(rect, pillH / 2f, pillH / 2f, pillBorder)

    val cy = rect.centerY()
    val circleCx = rect.left + circleD / 2f + 1.5f * d
    val catPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = poi.category.colorHex.toInt() }
    c.drawCircle(circleCx, cy, circleD * 0.42f, catPaint)
    c.drawText(poi.category.emoji, circleCx, cy - (emojiPaint.descent() + emojiPaint.ascent()) / 2f, emojiPaint)
    c.drawText(shortName, circleCx + circleD * 0.56f, cy - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint)
    return bmp
}

private fun createPinnedSpotBitmap(
    context: android.content.Context,
    label: String
): Bitmap {
    val d = context.resources.displayMetrics.density
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 11f * d
        isFakeBoldText = true
    }
    val tw = textPaint.measureText(label)
    val w = (tw + 18f * d).toInt().coerceAtLeast((54 * d).toInt())
    val h = (26f * d).toInt()
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#0F766E")
        setShadowLayer(2.2f * d, 0f, 1f * d, android.graphics.Color.argb(95, 15, 23, 42))
    }
    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * d
    }
    val rect = RectF(2f * d, 2f * d, w - 2f * d, h - 2f * d)
    c.drawRoundRect(rect, 11f * d, 11f * d, bg)
    c.drawRoundRect(rect, 11f * d, 11f * d, border)
    c.drawText(label, 9f * d, rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint)
    return bmp
}

/**
 * Polished custom vector city bus front icon (distinct wide profile + destination LED bar).
 */
@Composable
private fun TtcBusVectorIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    ComposeCanvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cr = CornerRadius(w * 0.14f, w * 0.14f)
        // Side mirrors
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.02f, h * 0.28f),
            size = Size(w * 0.09f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.89f, h * 0.28f),
            size = Size(w * 0.09f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        // Bus body
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.13f, h * 0.08f),
            size = Size(w * 0.74f, h * 0.72f),
            cornerRadius = cr
        )
        // Destination LED strip (cutout)
        val cutout = Color.Black.copy(alpha = 0.26f)
        drawRoundRect(
            color = cutout,
            topLeft = Offset(w * 0.28f, h * 0.14f),
            size = Size(w * 0.44f, h * 0.08f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
        // Panoramic windshield
        drawRoundRect(
            color = cutout,
            topLeft = Offset(w * 0.21f, h * 0.26f),
            size = Size(w * 0.58f, h * 0.29f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        // Headlights
        drawCircle(color = cutout, radius = w * 0.055f, center = Offset(w * 0.27f, h * 0.67f))
        drawCircle(color = cutout, radius = w * 0.055f, center = Offset(w * 0.73f, h * 0.67f))
        // Grille bar
        drawRoundRect(
            color = cutout,
            topLeft = Offset(w * 0.39f, h * 0.64f),
            size = Size(w * 0.22f, h * 0.06f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
        )
        // Wheels
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.21f, h * 0.77f),
            size = Size(w * 0.16f, h * 0.15f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.63f, h * 0.77f),
            size = Size(w * 0.16f, h * 0.15f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
    }
}

/**
 * Polished custom vector minibus / Sprinter van icon (sloped compact silhouette).
 */
@Composable
private fun TtcMinibusVectorIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    ComposeCanvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cutout = Color.Black.copy(alpha = 0.28f)
        // Sloped van cab body
        val body = ComposePath().apply {
            moveTo(w * 0.24f, h * 0.12f)
            lineTo(w * 0.76f, h * 0.12f)
            lineTo(w * 0.87f, h * 0.42f)
            lineTo(w * 0.87f, h * 0.78f)
            lineTo(w * 0.13f, h * 0.78f)
            lineTo(w * 0.13f, h * 0.42f)
            close()
        }
        drawPath(body, color = tint)
        // Sloped windshield
        val windshield = ComposePath().apply {
            moveTo(w * 0.28f, h * 0.21f)
            lineTo(w * 0.72f, h * 0.21f)
            lineTo(w * 0.79f, h * 0.46f)
            lineTo(w * 0.21f, h * 0.46f)
            close()
        }
        drawPath(windshield, color = cutout)
        // Side mirrors
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.05f, h * 0.36f),
            size = Size(w * 0.07f, h * 0.14f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.88f, h * 0.36f),
            size = Size(w * 0.07f, h * 0.14f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
        // Headlights + radiator grille
        drawRoundRect(
            color = cutout,
            topLeft = Offset(w * 0.20f, h * 0.56f),
            size = Size(w * 0.14f, h * 0.09f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
        drawRoundRect(
            color = cutout,
            topLeft = Offset(w * 0.66f, h * 0.56f),
            size = Size(w * 0.14f, h * 0.09f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
        drawRoundRect(
            color = cutout,
            topLeft = Offset(w * 0.38f, h * 0.58f),
            size = Size(w * 0.24f, h * 0.10f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
        // Wheels
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.19f, h * 0.77f),
            size = Size(w * 0.15f, h * 0.14f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.66f, h * 0.77f),
            size = Size(w * 0.15f, h * 0.14f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
    }
}

private fun createRouteChevronBitmap(context: android.content.Context): Bitmap {
    val density = context.resources.displayMetrics.density
    val size = (16 * density).toInt()
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(120, 15, 23, 42)
        style = Paint.Style.STROKE
        strokeWidth = 3.6f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2.2f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    // Right-pointing chevron (›) aligns automatically along LineString travel direction
    val p = Path().apply {
        moveTo(size * 0.34f, size * 0.24f)
        lineTo(size * 0.70f, size * 0.50f)
        lineTo(size * 0.34f, size * 0.76f)
    }
    canvas.drawPath(p, shadowPaint)
    canvas.drawPath(p, arrowPaint)
    return bitmap
}

private fun createHeadingBeaconBitmap(
    context: android.content.Context,
    colorArgb: Int
): Bitmap {
    val density = context.resources.displayMetrics.density
    val size = (58 * density).toInt()
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f
    val r = size * 0.44f

    val red = android.graphics.Color.red(colorArgb)
    val green = android.graphics.Color.green(colorArgb)
    val blue = android.graphics.Color.blue(colorArgb)

    // Soft glowing radar ring at live GPS anchor
    val radarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            cx, cy, r,
            intArrayOf(
                android.graphics.Color.argb(125, red, green, blue),
                android.graphics.Color.argb(55, red, green, blue),
                android.graphics.Color.argb(0, red, green, blue)
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(cx, cy, r, radarPaint)

    // Sharp north-pointing directional cone (0° = North; rotated by MapLibre iconRotate(heading))
    val cone = Path().apply {
        moveTo(cx, cy - r * 0.96f)
        lineTo(cx - r * 0.36f, cy - r * 0.30f)
        lineTo(cx, cy - r * 0.48f)
        lineTo(cx + r * 0.36f, cy - r * 0.30f)
        close()
    }
    val coneStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2.0f * density
        strokeJoin = Paint.Join.ROUND
    }
    val coneFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        style = Paint.Style.FILL
    }
    canvas.drawPath(cone, coneStroke)
    canvas.drawPath(cone, coneFill)

    // Anchor core dot
    val coreBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, 5.2f * density, coreBorder)
    canvas.drawCircle(cx, cy, 3.4f * density, coneFill)

    return bitmap
}

private fun createLiveVehiclePinBitmap(
    context: android.content.Context,
    shortName: String,
    colorArgb: Int,
    isMinibus: Boolean,
    isActive: Boolean = true
): Bitmap {
    val effectiveColor = if (isActive) colorArgb else android.graphics.Color.parseColor("#475569")
    val density = context.resources.displayMetrics.density
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 13.5f * density
        textAlign = Paint.Align.LEFT
        isFakeBoldText = true
    }
    val textW = textPaint.measureText(shortName)
    val pillH = 36f * density
    val tipH = 8f * density
    val totalH = (pillH + tipH + 3f * density).toInt()
    val medD = 26f * density // white circular medallion diameter on left
    val extraRight = if (isActive) 36f else 22f
    val w = (textW + medD + extraRight * density).toInt().coerceAtLeast(((if (isActive) 82 else 68) * density).toInt())
    val bitmap = Bitmap.createBitmap(w, totalH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val r = pillH / 2f
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isActive) android.graphics.Color.WHITE else android.graphics.Color.parseColor("#CBD5E1")
        style = Paint.Style.FILL
        setShadowLayer(4.5f * density, 0f, 1.8f * density, android.graphics.Color.argb(150, 15, 23, 42))
    }

    // Subtle glossy vertical gradient for modern premium look
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(effectiveColor, hsv)
    val topHsv = hsv.clone().apply { this[2] = (this[2] * 1.15f).coerceAtMost(1f) }
    val botHsv = hsv.clone().apply { this[2] = (this[2] * 0.80f).coerceAtLeast(0f) }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = LinearGradient(
            0f, 2f * density, 0f, pillH,
            android.graphics.Color.HSVToColor(topHsv),
            android.graphics.Color.HSVToColor(botHsv),
            Shader.TileMode.CLAMP
        )
    }

    // Outer white capsule + sharp pointer tip
    val cx = w / 2f
    val tipY = pillH + tipH
    val outerTip = Path().apply {
        moveTo(cx - 8f * density, pillH - 2f * density)
        lineTo(cx, tipY)
        lineTo(cx + 8f * density, pillH - 2f * density)
        close()
    }
    canvas.drawPath(outerTip, borderPaint)
    canvas.drawRoundRect(RectF(2.5f * density, 2.5f * density, w - 2.5f * density, pillH), r, r, borderPaint)

    val innerTip = Path().apply {
        moveTo(cx - 5.4f * density, pillH - 3.5f * density)
        lineTo(cx, tipY - 2.6f * density)
        lineTo(cx + 5.4f * density, pillH - 3.5f * density)
        close()
    }
    canvas.drawPath(innerTip, fillPaint)
    canvas.drawRoundRect(RectF(4.5f * density, 4.5f * density, w - 4.5f * density, pillH - 2f * density), r - 2f * density, r - 2f * density, fillPaint)

    // White circular medallion on left with detailed brand-colored Bus / Minibus silhouette
    val midY = (pillH + 2.5f * density) / 2f
    val medCx = 4.5f * density + 3f * density + medD / 2f
    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(medCx, midY, medD / 2f, whitePaint)

    val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = effectiveColor
        style = Paint.Style.FILL
    }
    val iconCutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    val iw = medD * 0.62f
    val ih = medD * 0.62f
    val il = medCx - iw / 2f
    val it = midY - ih / 2f - 0.5f * density

    if (isMinibus) {
        // Sleek sloped Sprinter/minibus cab silhouette
        val cab = Path().apply {
            moveTo(il + iw * 0.16f, it + ih * 0.08f)
            lineTo(il + iw * 0.84f, it + ih * 0.08f)
            lineTo(il + iw * 0.96f, it + ih * 0.42f)
            lineTo(il + iw * 0.96f, it + ih * 0.82f)
            lineTo(il + iw * 0.04f, it + ih * 0.82f)
            lineTo(il + iw * 0.04f, it + ih * 0.42f)
            close()
        }
        canvas.drawPath(cab, iconPaint)
        val win = Path().apply {
            moveTo(il + iw * 0.22f, it + ih * 0.18f)
            lineTo(il + iw * 0.78f, it + ih * 0.18f)
            lineTo(il + iw * 0.86f, it + ih * 0.46f)
            lineTo(il + iw * 0.14f, it + ih * 0.46f)
            close()
        }
        canvas.drawPath(win, iconCutPaint)
        canvas.drawCircle(il + iw * 0.24f, it + ih * 0.65f, iw * 0.085f, iconCutPaint)
        canvas.drawCircle(il + iw * 0.76f, it + ih * 0.65f, iw * 0.085f, iconCutPaint)
    } else {
        // Modern wide city bus front silhouette with mirrors, LED strip & panoramic glass
        canvas.drawRoundRect(RectF(il - iw * 0.06f, it + ih * 0.26f, il + iw * 0.04f, it + ih * 0.46f), 1f * density, 1f * density, iconPaint)
        canvas.drawRoundRect(RectF(il + iw * 0.96f, it + ih * 0.26f, il + iw * 1.06f, it + ih * 0.46f), 1f * density, 1f * density, iconPaint)
        canvas.drawRoundRect(RectF(il + iw * 0.06f, it + ih * 0.05f, il + iw * 0.94f, it + ih * 0.83f), 2.8f * density, 2.8f * density, iconPaint)
        canvas.drawRoundRect(RectF(il + iw * 0.26f, it + ih * 0.12f, il + iw * 0.74f, it + ih * 0.21f), 1f * density, 1f * density, iconCutPaint)
        canvas.drawRoundRect(RectF(il + iw * 0.16f, it + ih * 0.26f, il + iw * 0.84f, it + ih * 0.54f), 1.4f * density, 1.4f * density, iconCutPaint)
        canvas.drawCircle(il + iw * 0.26f, it + ih * 0.69f, iw * 0.08f, iconCutPaint)
        canvas.drawCircle(il + iw * 0.74f, it + ih * 0.69f, iw * 0.08f, iconCutPaint)
    }
    // Wheels
    canvas.drawRoundRect(RectF(il + iw * 0.14f, it + ih * 0.80f, il + iw * 0.34f, it + ih * 0.98f), 1.2f * density, 1.2f * density, iconPaint)
    canvas.drawRoundRect(RectF(il + iw * 0.66f, it + ih * 0.80f, il + iw * 0.86f, it + ih * 0.98f), 1.2f * density, 1.2f * density, iconPaint)

    // Bold route number
    val textX = medCx + medD / 2f + 6.5f * density
    val textY = midY - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(shortName, textX, textY, textPaint)

    // Bright green LIVE pulsing halo dot on right (only for active in-trip vehicles!)
    if (isActive) {
        val dotX = w - 12.5f * density
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(135, 52, 211, 153)
            style = Paint.Style.FILL
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#4ADE80")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(dotX, midY, 5.5f * density, haloPaint)
        canvas.drawCircle(dotX, midY, 3.2f * density, dotPaint)
    }

    return bitmap
}
