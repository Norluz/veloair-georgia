package ge.veloair.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class NavTravelMode(val osrmProfile: String, val googleMode: String, val emoji: String, val labelKa: String) {
    BIKE("cycling", "b", "🚲", "ველო"),
    WALK("foot", "w", "🚶", "ფეხით"),
    CAR("driving", "d", "🚗", "მანქანა")
}

data class RouteStep(
    val arrowEmoji: String,
    val instructionKa: String,
    val streetKa: String,
    val distanceM: Double,
    val lat: Double,
    val lon: Double
)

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
    val avgAirScore: Int?,
    val steps: List<RouteStep> = emptyList()
)

object RouteNavigator {

    fun formatManeuverKa(type: String, modifier: String): Pair<String, String> {
        val t = type.lowercase()
        val m = modifier.lowercase()
        return when (t) {
            "depart" -> "🚀" to "დაიწყეთ მოძრაობა"
            "arrive" -> "🏁" to "მიხვედით დანიშნულების ადგილზე"
            "roundabout", "rotary" -> "🔄" to "შედით წრიულ მოძრაობაზე"
            "merge" -> "🔀" to "შეუერთდით გზას"
            "fork" -> when {
                m.contains("left") -> "↖️" to "გაჰყევით მარცხენა გზას"
                m.contains("right") -> "↗️" to "გაჰყევით მარჯვენა გზას"
                else -> "⬆️" to "გააგრძელეთ პირდაპირ"
            }
            "turn", "end of road", "ramp", "on ramp", "off ramp" -> when {
                m.contains("uturn") -> "↩️" to "მოაბრუნეთ უკან"
                m.contains("sharp left") -> "↙️" to "მკვეთრად მოუხვიეთ მარცხნივ"
                m.contains("sharp right") -> "↘️" to "მკვეთრად მოუხვიეთ მარჯვნივ"
                m.contains("slight left") -> "↖️" to "ოდნავ მოუხვიეთ მარცხნივ"
                m.contains("slight right") -> "↗️" to "ოდნავ მოუხვიეთ მარჯვნივ"
                m.contains("left") -> "⬅️" to "მოუხვიეთ მარცხნივ"
                m.contains("right") -> "➡️" to "მოუხვიეთ მარჯვნივ"
                else -> "⬆️" to "გააგრძელეთ პირდაპირ"
            }
            "continue", "new name" -> "⬆️" to "გააგრძელეთ პირდაპირ"
            else -> when {
                m.contains("left") -> "⬅️" to "მოუხვიეთ მარცხნივ"
                m.contains("right") -> "➡️" to "მოუხვიეთ მარჯვნივ"
                else -> "⬆️" to "გააგრძელეთ პირდაპირ"
            }
        }
    }

    fun bearingDegrees(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double): Float {
        val lat1 = Math.toRadians(fromLat)
        val lat2 = Math.toRadians(toLat)
        val dLon = Math.toRadians(toLon - fromLon)
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val deg = Math.toDegrees(atan2(y, x))
        return ((deg + 360.0) % 360.0).toFloat()
    }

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
            "?overview=full&geometries=geojson&steps=true"

        val osrmRoute = runCatching {
            val body = SafeHttpClient.executeBoundedGet(url, "ihaeri/3.8 (Android)")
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

            val parsedSteps = mutableListOf<RouteStep>()
            val legs = first.optJSONArray("legs")
            val firstLeg = legs?.optJSONObject(0)
            val stepsArr = firstLeg?.optJSONArray("steps")
            if (stepsArr != null) {
                val maxSteps = minOf(stepsArr.length(), 120)
                for (i in 0 until maxSteps) {
                    val s = stepsArr.optJSONObject(i) ?: continue
                    val man = s.optJSONObject("maneuver") ?: continue
                    val loc = man.optJSONArray("location") ?: continue
                    val sLon = loc.optDouble(0, Double.NaN)
                    val sLat = loc.optDouble(1, Double.NaN)
                    if (!SafeHttpClient.isValidGeoCoord(sLat, sLon)) continue
                    val mType = man.optString("type", "")
                    val mMod = man.optString("modifier", "")
                    val (arrow, instr) = formatManeuverKa(mType, mMod)
                    val street = s.optString("name", "").trim()
                    val sDist = s.optDouble("distance", 0.0).coerceAtLeast(0.0)
                    parsedSteps.add(RouteStep(arrow, instr, street, sDist, sLat, sLon))
                }
            }

            val speedAdjustMin = when (mode) {
                NavTravelMode.BIKE -> ((distM / 1000.0) / 16.0 * 60.0).roundToInt().coerceAtLeast(1)
                NavTravelMode.WALK -> ((distM / 1000.0) / 4.8 * 60.0).roundToInt().coerceAtLeast(1)
                NavTravelMode.CAR -> ((distM / 1000.0) / 32.0 * 60.0).roundToInt().coerceAtLeast(1)
            }
            val finalMin = if (durS > 30) (durS / 60.0).roundToInt().coerceAtLeast(1) else speedAdjustMin

            Quad(distM / 1000.0, finalMin, pts, parsedSteps)
        }.getOrNull()

        val (distKm, durMin, pts, steps) = osrmRoute ?: run {
            val straightKm = AirInterpolator.haversineKm(fromLat, fromLon, toLat, toLon).coerceAtLeast(0.1)
            val estKm = straightKm * 1.25
            val estMin = when (mode) {
                NavTravelMode.BIKE -> (estKm / 15.0 * 60.0).roundToInt().coerceAtLeast(1)
                NavTravelMode.WALK -> (estKm / 4.5 * 60.0).roundToInt().coerceAtLeast(1)
                NavTravelMode.CAR -> (estKm / 30.0 * 60.0).roundToInt().coerceAtLeast(1)
            }
            val fallbackSteps = listOf(
                RouteStep("🧭", "იმოძრავეთ დანიშნულების მიმართულებით", destinationNameKa, estKm * 1000.0, fromLat, fromLon),
                RouteStep("🏁", "მიხვედით დანიშნულების ადგილზე", destinationNameKa, 0.0, toLat, toLon)
            )
            Quad(estKm, estMin, listOf(fromLat to fromLon, toLat to toLon), fallbackSteps)
        }

        // Sample air quality along start, midpoint, and destination
        val midPt = pts[pts.size / 2]
        val samples = listOf(fromLat to fromLon, midPt, toLat to toLon).mapNotNull { (la, lo) ->
            val est = AirInterpolator.estimateForPoint(la, lo, "", stations)
            if (mode == NavTravelMode.WALK) est?.walking?.score else est?.cycling?.score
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
            avgAirScore = avgAir,
            steps = steps
        )
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
