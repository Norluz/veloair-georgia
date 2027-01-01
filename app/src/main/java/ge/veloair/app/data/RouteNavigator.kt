package ge.veloair.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.math.roundToInt

enum class NavTravelMode(val osrmProfile: String, val googleMode: String, val emoji: String, val labelKa: String) {
    BIKE("cycling", "b", "🚲", "ველო"),
    WALK("foot", "w", "🚶", "ფეხით")
}

data class ComputedRoute(
    val fromLat: Double,
    val fromLon: Double,
    val toLat: Double,
    val toLon: Double,
    val destinationNameKa: String,
    val mode: NavTravelMode,
    val distanceKm: Double,
    val durationMin: Int,
    val points: List<Pair<Double, Double>>,
    val avgAirScore: Int?
)

object RouteNavigator {

    suspend fun computeRoute(
        fromLat: Double,
        fromLon: Double,
        toLat: Double,
        toLon: Double,
        destinationNameKa: String,
        mode: NavTravelMode,
        stations: List<StationData>
    ): ComputedRoute? = withContext(Dispatchers.IO) {
        if (!SafeHttpClient.isValidGeoCoord(fromLat, fromLon) ||
            !SafeHttpClient.isValidGeoCoord(toLat, toLon)
        ) {
            return@withContext null
        }

        val url = "https://router.project-osrm.org/route/v1/${mode.osrmProfile}/" +
            "$fromLon,$fromLat;$toLon,$toLat" +
            "?overview=full&geometries=geojson"

        val osrmRoute = runCatching {
            val body = SafeHttpClient.executeBoundedGet(url, "ihaeri/2.0 (Android)")
            val json = JSONObject(body)
            val routes = json.optJSONArray("routes") ?: return@runCatching null
            if (routes.length() == 0) return@runCatching null
            val first = routes.getJSONObject(0)
            val distM = first.optDouble("distance", 0.0)
            val durS = first.optDouble("duration", 0.0)
            val geom = first.optJSONObject("geometry") ?: return@runCatching null
            val coords = geom.optJSONArray("coordinates") ?: return@runCatching null
            val pts = mutableListOf<Pair<Double, Double>>()
            val maxPts = minOf(coords.length(), 1500)
            for (i in 0 until maxPts) {
                val pair = coords.optJSONArray(i) ?: continue
                val lon = pair.optDouble(0, Double.NaN)
                val lat = pair.optDouble(1, Double.NaN)
                if (SafeHttpClient.isValidGeoCoord(lat, lon)) {
                    pts.add(lat to lon)
                }
            }
            if (pts.size < 2) return@runCatching null

            val speedAdjustMin = when (mode) {
                NavTravelMode.BIKE -> ((distM / 1000.0) / 16.0 * 60.0).roundToInt().coerceAtLeast(1)
                NavTravelMode.WALK -> ((distM / 1000.0) / 4.8 * 60.0).roundToInt().coerceAtLeast(1)
            }
            val finalMin = if (durS > 30) (durS / 60.0).roundToInt().coerceAtLeast(1) else speedAdjustMin

            Triple(distM / 1000.0, finalMin, pts)
        }.getOrNull()

        val (distKm, durMin, pts) = osrmRoute ?: run {
            val straightKm = AirInterpolator.haversineKm(fromLat, fromLon, toLat, toLon).coerceAtLeast(0.1)
            val estKm = straightKm * 1.25
            val estMin = if (mode == NavTravelMode.BIKE) {
                (estKm / 15.0 * 60.0).roundToInt().coerceAtLeast(1)
            } else {
                (estKm / 4.5 * 60.0).roundToInt().coerceAtLeast(1)
            }
            Triple(estKm, estMin, listOf(fromLat to fromLon, toLat to toLon))
        }

        // Sample air quality along start, midpoint, and destination
        val midPt = pts[pts.size / 2]
        val samples = listOf(fromLat to fromLon, midPt, toLat to toLon).mapNotNull { (la, lo) ->
            val est = AirInterpolator.estimateForPoint(la, lo, "", stations)
            if (mode == NavTravelMode.BIKE) est?.cycling?.score else est?.walking?.score
        }
        val avgAir = if (samples.isNotEmpty()) samples.average().roundToInt() else null

        ComputedRoute(
            fromLat = fromLat,
            fromLon = fromLon,
            toLat = toLat,
            toLon = toLon,
            destinationNameKa = destinationNameKa,
            mode = mode,
            distanceKm = distKm,
            durationMin = durMin,
            points = pts,
            avgAirScore = avgAir
        )
    }
}
