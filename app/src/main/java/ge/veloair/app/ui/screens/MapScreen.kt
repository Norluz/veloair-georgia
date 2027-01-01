package ge.veloair.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import ge.veloair.app.data.AqiLevel
import ge.veloair.app.data.PollutantType
import ge.veloair.app.data.StationData
import ge.veloair.app.data.formatGeorgiaTime
import ge.veloair.app.ui.AirUiState
import ge.veloair.app.ui.theme.VeloColors
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@Composable
fun MapScreen(
    state: AirUiState,
    onFilterPollutant: (PollutantType?) -> Unit,
    onSelectStationForHome: (StationData) -> Unit,
    onOpenDetails: (StationData) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var focusedStation by remember { mutableStateOf<StationData?>(null) }

    DisposableEffect(Unit) {
        Configuration.getInstance().userAgentValue = "VeloAirGeorgia/1.0 (Android)"
        onDispose {}
    }

    val initialCenter = remember(state.selectedStation?.code) {
        state.selectedStation?.let { GeoPoint(it.lat, it.lon) } ?: GeoPoint(41.7151, 44.8271)
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    controller.setZoom(11.5)
                    controller.setCenter(initialCenter)
                }
            },
            update = { mapView ->
                mapView.overlays.clear()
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
                            label = if (st.cycling.score > 0) "${st.cycling.score}" else "?"
                        )
                        setOnMarkerClickListener { _, _ ->
                            focusedStation = st
                            mapView.controller.animateTo(GeoPoint(st.lat, st.lon))
                            true
                        }
                    }
                    mapView.overlays.add(marker)
                }
                mapView.invalidate()
            }
        )

        // Top Pollutant Filter Overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 10.dp, start = 12.dp, end = 12.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.mapFilterPollutant == null,
                onClick = { onFilterPollutant(null) },
                label = { Text("ყველა", style = MaterialTheme.typography.labelMedium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = VeloColors.AccentTeal,
                    selectedLabelColor = VeloColors.Background,
                    containerColor = VeloColors.Background.copy(alpha = 0.9f),
                    labelColor = VeloColors.TextPrimary
                )
            )
            PollutantType.entries.forEach { pType ->
                val selected = state.mapFilterPollutant == pType
                FilterChip(
                    selected = selected,
                    onClick = { onFilterPollutant(pType) },
                    label = { Text(pType.symbol, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VeloColors.AccentTeal,
                        selectedLabelColor = VeloColors.Background,
                        containerColor = VeloColors.Background.copy(alpha = 0.9f),
                        labelColor = VeloColors.TextPrimary
                    )
                )
            }
        }

        // Bottom Station Popup OR AQI Legend
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val st = focusedStation
            if (st != null) {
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
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsBike,
                                        contentDescription = null,
                                        tint = st.overallLevel.color,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "ველო-ქულა: ${st.cycling.score}/100",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = st.overallLevel.color
                                    )
                                }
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
                                onClick = { onOpenDetails(st) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VeloColors.AccentTeal,
                                    contentColor = VeloColors.Background
                                )
                            ) {
                                Text("დეტალურად", style = MaterialTheme.typography.labelMedium)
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
    label: String
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (36 * density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = (sizePx / 2f) - (2.5f * density)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#0A101D")
        style = Paint.Style.FILL
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = 11.5f * density
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    canvas.drawCircle(cx, cy, radius + 2f * density, borderPaint)
    canvas.drawCircle(cx, cy, radius, fillPaint)
    val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(label, cx, textY, textPaint)

    return BitmapDrawable(context.resources, bitmap)
}
