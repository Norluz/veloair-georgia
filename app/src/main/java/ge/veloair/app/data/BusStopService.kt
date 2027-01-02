package ge.veloair.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.LinkedHashMap
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class BusRouteInfo(
    val ref: String,
    val nameKa: String,
    val fromKa: String?,
    val toKa: String?,
    val vehicleTypeKa: String,
    val isMinibus: Boolean,
    val operatorKa: String?,
    val intervalKa: String?
)

data class LiveBusArrival(
    val shortName: String,
    val colorHex: Long,
    val headsignKa: String,
    val isMinibus: Boolean,
    val realtime: Boolean,
    val arrivalMinutes: Int,
    val scheduledMinutes: Int?,
    val patternSuffix: String = ""
)

data class TtcRouteRef(
    val id: String,
    val shortName: String,
    val longName: String,
    val isMinibus: Boolean
)

data class LiveBusVehicle(
    val shortName: String,
    val isMinibus: Boolean,
    val colorHex: Long,
    val lat: Double,
    val lon: Double,
    val heading: Int,
    val nearestStopNameKa: String,
    val distanceToUserStopM: Int,
    val nextStopId: String = "",
    val routeStopIndex: Int = -1,
    val stopsAway: Int? = null,
    val routeDistanceToStopM: Int? = null,
    val vehicleId: String = "",
    val hasHeading: Boolean = false,
    val isActiveInTrip: Boolean = true
)

data class RouteDirectionBundle(
    val routeId: String,
    val shortName: String,
    val isMinibus: Boolean,
    val patternSuffix: String,
    val headsignKa: String,
    val originNameKa: String,
    val destinationNameKa: String,
    val stops: List<BusStopInfo>,
    val polyline: List<Pair<Double, Double>>,
    val allPatterns: List<Pair<String, String>>
)

data class RouteDirectionEta(
    val patternSuffix: String,
    val headsignKa: String,
    val nearestStop: BusStopInfo,
    val walkDistanceM: Int,
    val arrivals: List<LiveBusArrival>,
    val fetchedAtMs: Long,
    val routeStops: List<BusStopInfo> = emptyList()
)

data class PolylineProjection(
    val lat: Double,
    val lon: Double,
    val distanceAlongMeters: Double,
    val crossTrackMeters: Double,
    val bearingDeg: Double
)

data class RouteSearchEtaResult(
    val route: TtcRouteRef,
    val colorHex: Long,
    val directions: List<RouteDirectionEta>
)

data class BusStopInfo(
    val stopId: String,
    val nameKa: String,
    val stopCode: String?,
    val lat: Double,
    val lon: Double,
    val vehicleMode: String = "BUS",
    val isTtcOfficial: Boolean = false,
    val distanceM: Int = 0,
    val arrivals: List<LiveBusArrival> = emptyList(),
    val routes: List<BusRouteInfo> = emptyList(),
    val hasShelter: Boolean = false,
    val hasBench: Boolean = false,
    val fetchedAtMs: Long = 0L
)

object BusStopService {

    private const val TTC_BASE_URL = "https://transit.ttc.com.ge/pis-gateway/api/v2"
    private const val TTC_V3_BASE_URL = "https://transit.ttc.com.ge/pis-gateway/api/v3"
    private const val TTC_API_KEY = "c0a2f304-551a-4d08-b8df-2c53ecd57f9f"
    private const val TTC_STOPS_TTL_MS = 6L * 60L * 60L * 1000L // 6 hours

    private val OVERPASS_ENDPOINTS = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter"
    )

    private const val OSM_CACHE_TTL_MS = 10 * 60 * 1000L
    private const val MAX_OSM_CACHE_ENTRIES = 30

    private data class OsmCacheEntry(val timestampMs: Long, val stops: List<BusStopInfo>)

    @Volatile
    private var cachedTtcStops: List<BusStopInfo>? = null

    @Volatile
    private var cachedTtcStopsAtMs: Long = 0L

    @Volatile
    private var cachedTtcRoutes: List<TtcRouteRef>? = null

    @Volatile
    private var cachedTtcRoutesAtMs: Long = 0L

    private val osmGridCache = object : LinkedHashMap<String, OsmCacheEntry>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, OsmCacheEntry>?): Boolean {
            return size > MAX_OSM_CACHE_ENTRIES
        }
    }

    fun isInTbilisiMetroArea(lat: Double, lon: Double): Boolean {
        return lat in 41.55..41.90 && lon in 44.55..45.10
    }

    fun formatRemainingSecondsKa(
        remainingSec: Long,
        isRealtime: Boolean
    ): String {
        val safeSec = remainingSec.coerceAtLeast(0L)
        if (!isRealtime) {
            val mins = ((safeSec + 59L) / 60L).coerceAtLeast(0L)
            return if (mins <= 0L) "< 1 წთ" else "~$mins წთ"
        }
        return when {
            safeSec <= 10L -> "ახლა"
            safeSec < 60L -> "$safeSec წმ"
            else -> {
                val mins = safeSec / 60L
                val secs = safeSec % 60L
                String.format("%d წთ %02d წმ", mins, secs)
            }
        }
    }

    fun formatLiveCountdownKa(
        arrivalMinutes: Int,
        elapsedSeconds: Long,
        isRealtime: Boolean
    ): String {
        val safeElapsed = elapsedSeconds.coerceAtLeast(0L)
        val remainingSec = (arrivalMinutes * 60L - safeElapsed).coerceAtLeast(0L)
        return formatRemainingSecondsKa(remainingSec, isRealtime)
    }

    fun computeFusedEtaSeconds(
        ttcRemainingSec: Long,
        vehicleDistanceM: Int?,
        isMinibus: Boolean,
        isApproaching: Boolean,
        isRouteDistance: Boolean = false
    ): Long {
        val safeTtc = ttcRemainingSec.coerceAtLeast(0L)
        if (vehicleDistanceM == null || vehicleDistanceM < 0) return safeTtc
        if (vehicleDistanceM <= 1300 && (isApproaching || vehicleDistanceM <= 500)) {
            val roadFactor = if (isRouteDistance) 1.06 else 1.18
            val roadDistM = vehicleDistanceM * roadFactor
            val speedMps = if (isMinibus) 7.8 else 5.8
            val bufferSec = if (isMinibus) 8L else 11L
            val gpsEtaSec = (roadDistM / speedMps).roundToLong() + bufferSec
            return minOf(safeTtc, gpsEtaSec).coerceAtLeast(0L)
        }
        return safeTtc
    }

    internal fun extrapolateAlongPolyline(
        lat: Double,
        lon: Double,
        polyline: List<Pair<Double, Double>>,
        advanceMeters: Double
    ): Pair<Double, Double> {
        val advance = advanceMeters.coerceIn(0.0, 85.0)
        if (advance <= 0.5 || polyline.size < 2) return lat to lon
        if (!SafeHttpClient.isValidGeoCoord(lat, lon)) return lat to lon

        var bestIdx = 0
        var bestDistM = Double.MAX_VALUE
        for (i in polyline.indices) {
            val dM = AirInterpolator.haversineKm(lat, lon, polyline[i].first, polyline[i].second) * 1000.0
            if (dM < bestDistM) {
                bestDistM = dM
                bestIdx = i
            }
        }

        var remaining = advance
        var curLat = polyline[bestIdx].first
        var curLon = polyline[bestIdx].second
        var idx = bestIdx
        while (idx < polyline.lastIndex && remaining > 0.0) {
            val next = polyline[idx + 1]
            val segLenM = AirInterpolator.haversineKm(curLat, curLon, next.first, next.second) * 1000.0
            if (segLenM <= 0.01) {
                idx++
                continue
            }
            if (remaining <= segLenM) {
                val t = remaining / segLenM
                val outLat = curLat + (next.first - curLat) * t
                val outLon = curLon + (next.second - curLon) * t
                return if (SafeHttpClient.isValidGeoCoord(outLat, outLon)) outLat to outLon else lat to lon
            }
            remaining -= segLenM
            curLat = next.first
            curLon = next.second
            idx++
        }
        return if (SafeHttpClient.isValidGeoCoord(curLat, curLon)) curLat to curLon else lat to lon
    }

    internal fun projectOntoRoutePolyline(
        lat: Double,
        lon: Double,
        polyline: List<Pair<Double, Double>>,
        minProgressMeters: Double? = null,
        headingDeg: Double? = null
    ): PolylineProjection? {
        if (polyline.size < 2 || !SafeHttpClient.isValidGeoCoord(lat, lon)) return null
        val cosLat = kotlin.math.cos(Math.toRadians(lat)).coerceAtLeast(0.1)
        val metersPerDegLat = 111_320.0
        val metersPerDegLon = metersPerDegLat * cosLat

        var cumMeters = 0.0
        var bestProj: PolylineProjection? = null
        var bestCost = Double.MAX_VALUE

        for (i in 0 until polyline.lastIndex) {
            val a = polyline[i]
            val b = polyline[i + 1]
            val segLenM = AirInterpolator.haversineKm(a.first, a.second, b.first, b.second) * 1000.0
            if (segLenM <= 0.05) continue

            val ax = (a.second - lon) * metersPerDegLon
            val ay = (a.first - lat) * metersPerDegLat
            val bx = (b.second - lon) * metersPerDegLon
            val by = (b.first - lat) * metersPerDegLat
            val abx = bx - ax
            val aby = by - ay
            val abLenSq = abx * abx + aby * aby
            val t = if (abLenSq > 1e-9) {
                ((-ax * abx - ay * aby) / abLenSq).coerceIn(0.0, 1.0)
            } else {
                0.0
            }
            val projX = ax + abx * t
            val projY = ay + aby * t
            val crossTrackM = kotlin.math.hypot(projX, projY)
            val alongM = cumMeters + segLenM * t
            val bearing = RouteNavigator.bearingDegrees(a.first, a.second, b.first, b.second).toDouble()

            var cost = crossTrackM
            if (headingDeg != null && !headingDeg.isNaN()) {
                val rawDiff = kotlin.math.abs(((headingDeg - bearing + 540.0) % 360.0) - 180.0)
                if (rawDiff > 85.0) {
                    cost += 140.0
                }
            }
            if (minProgressMeters != null) {
                if (alongM < minProgressMeters - 25.0) {
                    cost += 60.0
                } else if (alongM in (minProgressMeters - 10.0)..(minProgressMeters + 450.0)) {
                    cost = (cost - 15.0).coerceAtLeast(0.0)
                }
            }

            if (cost < bestCost) {
                bestCost = cost
                val pLat = a.first + (b.first - a.first) * t
                val pLon = a.second + (b.second - a.second) * t
                if (SafeHttpClient.isValidGeoCoord(pLat, pLon)) {
                    bestProj = PolylineProjection(
                        lat = pLat,
                        lon = pLon,
                        distanceAlongMeters = alongM,
                        crossTrackMeters = crossTrackM,
                        bearingDeg = bearing
                    )
                }
            }
            cumMeters += segLenM
        }

        return bestProj?.takeIf { it.crossTrackMeters <= 90.0 }
    }

    internal fun pointAtDistanceAlongPolyline(
        polyline: List<Pair<Double, Double>>,
        distanceMeters: Double
    ): Pair<Double, Double> {
        if (polyline.isEmpty()) return 0.0 to 0.0
        if (polyline.size == 1 || distanceMeters <= 0.0) return polyline.first()

        var remaining = distanceMeters
        for (i in 0 until polyline.lastIndex) {
            val a = polyline[i]
            val b = polyline[i + 1]
            val segLenM = AirInterpolator.haversineKm(a.first, a.second, b.first, b.second) * 1000.0
            if (segLenM <= 0.05) continue
            if (remaining <= segLenM) {
                val t = (remaining / segLenM).coerceIn(0.0, 1.0)
                val outLat = a.first + (b.first - a.first) * t
                val outLon = a.second + (b.second - a.second) * t
                return if (SafeHttpClient.isValidGeoCoord(outLat, outLon)) outLat to outLon else a
            }
            remaining -= segLenM
        }
        return polyline.last()
    }

    internal fun resolveMonotonicProgress(
        prevMaxMeters: Double?,
        candidateMeters: Double
    ): Double {
        if (prevMaxMeters == null) return candidateMeters.coerceAtLeast(0.0)
        if (candidateMeters >= prevMaxMeters) return candidateMeters
        val rollback = prevMaxMeters - candidateMeters
        return if (rollback > 400.0) {
            // Bus finished route and restarted from origin
            candidateMeters.coerceAtLeast(0.0)
        } else {
            // Block ALL backward slipping from GPS jitter or stale TTC server responses
            prevMaxMeters
        }
    }

    fun formatHomeDepartureAdviceKa(
        remainingSec: Long,
        walkDistanceM: Int,
        isMinibus: Boolean = false,
        vehicleDistanceM: Int? = null
    ): String {
        if (vehicleDistanceM != null && vehicleDistanceM in 1..320 && remainingSec <= 90L) {
            return "⚡ ახლოსაა ($vehicleDistanceM მ) • სასწრაფოდ გადით!"
        }
        val walkMin = (walkDistanceM / 75.0).roundToInt().coerceAtLeast(1)
        val walkSec = walkMin * 60L
        val bufferSec = if (isMinibus) 75L else 60L
        val leaveInSec = remainingSec - walkSec - bufferSec
        return when {
            leaveInSec <= 0L -> "🏃 გაჩერებამდე ~$walkMin წთ • ახლავე გადით სახლიდან!"
            leaveInSec < 60L -> "⚡ გაჩერებამდე ~$walkMin წთ • გადით $leaveInSec წმ-ში!"
            else -> {
                val m = leaveInSec / 60L
                val s = leaveInSec % 60L
                String.format("🏠 გაჩერებამდე ~$walkMin წთ • გადით %d წთ %02d წმ-ში", m, s)
            }
        }
    }

    private fun executeTtcGet(url: String, noCache: Boolean = false): String? {
        return runCatching {
            val finalUrl = if (noCache) {
                val sep = if (url.contains('?')) "&" else "?"
                "${url}${sep}_ts=${System.currentTimeMillis()}"
            } else {
                url
            }
            val builder = Request.Builder()
                .url(finalUrl)
                .get()
                .header("X-Api-Key", TTC_API_KEY)
                .header("Accept", "application/json")
                .header("User-Agent", "ihaeri/4.7.1 (Android)")
            if (noCache) {
                builder
                    .header("Cache-Control", "no-cache, no-store, must-revalidate")
                    .header("Pragma", "no-cache")
            }
            SafeHttpClient.apiClient.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()?.takeIf { it.length <= 4 * 1024 * 1024 }
            }
        }.getOrNull()
    }

    private fun executeOverpass(query: String): String? {
        for (endpoint in OVERPASS_ENDPOINTS) {
            val result = runCatching {
                val form = FormBody.Builder().add("data", query).build()
                val req = Request.Builder()
                    .url(endpoint)
                    .post(form)
                    .header("User-Agent", "ihaeri/4.2 (Android)")
                    .header("Accept", "application/json")
                    .build()
                SafeHttpClient.apiClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    resp.body?.string()?.takeIf { it.length <= 2 * 1024 * 1024 }
                }
            }.getOrNull()
            if (!result.isNullOrBlank()) return result
        }
        return null
    }

    suspend fun loadAllTtcStops(forceRefresh: Boolean = false): List<BusStopInfo> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cached = cachedTtcStops
        if (!forceRefresh && cached != null && cached.isNotEmpty() && now - cachedTtcStopsAtMs < TTC_STOPS_TTL_MS) {
            return@withContext cached
        }
        val raw = executeTtcGet("$TTC_BASE_URL/stops?locale=ka") ?: return@withContext cached.orEmpty()
        val parsed = parseTtcStopsJson(raw)
        if (parsed.isNotEmpty()) {
            cachedTtcStops = parsed
            cachedTtcStopsAtMs = now
        }
        parsed
    }

    suspend fun fetchNearbyBusStops(
        lat: Double,
        lon: Double,
        radiusM: Int = 650
    ): List<BusStopInfo> = withContext(Dispatchers.IO) {
        if (!SafeHttpClient.isValidGeoCoord(lat, lon)) return@withContext emptyList()

        // Use exact official TTC stops inside Tbilisi metro area
        if (isInTbilisiMetroArea(lat, lon)) {
            val allStops = loadAllTtcStops()
            if (allStops.isNotEmpty()) {
                return@withContext allStops.mapNotNull { stop ->
                    val distM = (AirInterpolator.haversineKm(lat, lon, stop.lat, stop.lon) * 1000.0).roundToInt()
                    if (distM <= radiusM) stop.copy(distanceM = distM) else null
                }
                    .sortedBy { it.distanceM }
                    .take(45)
            }
        }

        // Fallback to OpenStreetMap Overpass API outside Tbilisi (or if TTC unreachable)
        val key = "${(lat * 250.0).roundToInt()}_${(lon * 250.0).roundToInt()}"
        val now = System.currentTimeMillis()
        synchronized(osmGridCache) {
            val cached = osmGridCache[key]
            if (cached != null && now - cached.timestampMs < OSM_CACHE_TTL_MS) {
                return@withContext cached.stops
            }
        }

        val query = "[out:json][timeout:10];(" +
            "node(around:$radiusM,$lat,$lon)[\"highway\"=\"bus_stop\"];" +
            "node(around:$radiusM,$lat,$lon)[\"public_transport\"=\"platform\"][\"bus\"=\"yes\"];" +
            ");out body 60;"

        val raw = executeOverpass(query) ?: return@withContext emptyList()
        val parsed = parseOverpassNearbyJson(raw, lat, lon)
        if (parsed.isNotEmpty()) {
            synchronized(osmGridCache) {
                osmGridCache[key] = OsmCacheEntry(now, parsed)
            }
        }
        parsed
    }

    suspend fun fetchLiveArrivalsForStop(stop: BusStopInfo): BusStopInfo = withContext(Dispatchers.IO) {
        if (stop.isTtcOfficial) {
            val url = "$TTC_BASE_URL/stops/${stop.stopId}/arrival-times?locale=ka&ignoreScheduledArrivalTimes=false"
            val raw = executeTtcGet(url, noCache = true) ?: return@withContext stop
            val arrivals = parseTtcArrivalTimesJson(raw)
            return@withContext stop.copy(
                arrivals = arrivals,
                fetchedAtMs = System.currentTimeMillis()
            )
        } else {
            val osmId = stop.stopId.removePrefix("osm:").toLongOrNull()
            return@withContext fetchBusStopDetails(stop.lat, stop.lon, osmId) ?: stop
        }
    }

    suspend fun findClosestStopAtPoint(
        lat: Double,
        lon: Double,
        maxRadiusM: Int = 40
    ): BusStopInfo? = withContext(Dispatchers.IO) {
        if (!SafeHttpClient.isValidGeoCoord(lat, lon)) return@withContext null

        if (isInTbilisiMetroArea(lat, lon)) {
            val allStops = loadAllTtcStops()
            if (allStops.isNotEmpty()) {
                val match = allStops
                    .map { it to (AirInterpolator.haversineKm(lat, lon, it.lat, it.lon) * 1000.0).roundToInt() }
                    .filter { it.second <= maxRadiusM }
                    .minByOrNull { it.second }
                if (match != null) {
                    return@withContext fetchLiveArrivalsForStop(match.first.copy(distanceM = match.second))
                }
            }
        }

        fetchBusStopDetails(lat, lon, stopOsmId = null, maxRadiusM = maxRadiusM)
    }

    suspend fun fetchBusStopDetails(
        lat: Double,
        lon: Double,
        stopOsmId: Long? = null,
        maxRadiusM: Int = 65
    ): BusStopInfo? = withContext(Dispatchers.IO) {
        if (!SafeHttpClient.isValidGeoCoord(lat, lon)) return@withContext null

        val query = if (stopOsmId != null) {
            "[out:json][timeout:12];" +
                "node($stopOsmId)->.s;" +
                ".s out body;" +
                "rel(bn.s)[\"type\"=\"route\"][\"route\"~\"bus|share_taxi|minibus|trolleybus\"];" +
                "out tags;"
        } else {
            "[out:json][timeout:12];(" +
                "node(around:$maxRadiusM,$lat,$lon)[\"highway\"=\"bus_stop\"];" +
                "node(around:$maxRadiusM,$lat,$lon)[\"public_transport\"=\"platform\"][\"bus\"=\"yes\"];" +
                ")->.s;" +
                ".s out body;" +
                "rel(bn.s)[\"type\"=\"route\"][\"route\"~\"bus|share_taxi|minibus|trolleybus\"];" +
                "out tags;"
        }

        val raw = executeOverpass(query) ?: return@withContext null
        parseOverpassDetailsJson(raw, lat, lon)
    }

    internal fun parseTtcStopsJson(jsonStr: String): List<BusStopInfo> {
        val arr = runCatching { JSONArray(jsonStr) }.getOrNull() ?: return emptyList()
        val result = ArrayList<BusStopInfo>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val name = obj.optString("name").trim()
            val lat = obj.optDouble("lat", Double.NaN)
            val lon = obj.optDouble("lon", Double.NaN)
            if (id.isBlank() || name.isBlank() || !SafeHttpClient.isValidGeoCoord(lat, lon)) continue
            val mode = obj.optString("vehicleMode", "BUS").trim().uppercase().ifBlank { "BUS" }
            if (mode == "GONDOLA") continue
            val code = if (obj.isNull("code")) null else obj.optString("code").trim().ifBlank { null }
            result.add(
                BusStopInfo(
                    stopId = id,
                    nameKa = name,
                    stopCode = code,
                    lat = lat,
                    lon = lon,
                    vehicleMode = mode,
                    isTtcOfficial = true
                )
            )
        }
        return result
    }

    fun searchCachedRoutes(query: String, limit: Int = 6): List<TtcRouteRef> {
        val routes = cachedTtcRoutes ?: return emptyList()
        return filterRoutesByQuery(routes, query, limit)
    }

    internal fun filterRoutesByQuery(
        routes: List<TtcRouteRef>,
        query: String,
        limit: Int = 6
    ): List<TtcRouteRef> {
        val q = query.trim().removePrefix("№").removePrefix("#").trim()
        if (q.isEmpty()) return emptyList()
        return routes.filter {
            it.shortName.contains(q, ignoreCase = true) ||
                (q.length >= 3 && it.longName.contains(q, ignoreCase = true))
        }.sortedWith(
            compareBy<TtcRouteRef>(
                { if (it.shortName.equals(q, ignoreCase = true)) 0 else if (it.shortName.startsWith(q, ignoreCase = true)) 1 else 2 },
                { it.shortName.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 9999 },
                { it.shortName }
            )
        ).take(limit)
    }

    internal fun parseTtcRoutePatternsJson(jsonStr: String): List<Pair<String, String>> {
        val obj = runCatching { JSONObject(jsonStr) }.getOrNull() ?: return emptyList()
        val arr = obj.optJSONArray("patterns") ?: return emptyList()
        val seen = LinkedHashMap<String, String>()
        for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue
            val suffix = p.optString("patternSuffix").trim()
            if (suffix.isBlank() || seen.containsKey(suffix)) continue
            val headsign = p.optString("headsign").trim().ifBlank {
                p.optJSONObject("lastStop")?.optString("name")?.trim().orEmpty()
            }
            seen[suffix] = headsign
        }
        return seen.entries.map { it.key to it.value }
    }

    suspend fun fetchRouteNearestStopEta(
        route: TtcRouteRef,
        userLat: Double,
        userLon: Double
    ): RouteSearchEtaResult? = withContext(Dispatchers.IO) {
        if (!SafeHttpClient.isValidGeoCoord(userLat, userLon)) return@withContext null
        val routeRaw = executeTtcGet("$TTC_V3_BASE_URL/routes/${route.id}?locale=ka") ?: return@withContext null
        val patterns = parseTtcRoutePatternsJson(routeRaw).take(2)
        if (patterns.isEmpty()) return@withContext null

        val directions = mutableListOf<RouteDirectionEta>()
        for ((suffix, headsign) in patterns) {
            val stopsRaw = executeTtcGet(
                "$TTC_V3_BASE_URL/routes/${route.id}/stops?patternSuffix=$suffix&locale=ka"
            ) ?: continue
            val stops = parseTtcStopsJson(stopsRaw)
            if (stops.isEmpty()) continue
            val closestPair = stops
                .map { it to (AirInterpolator.haversineKm(userLat, userLon, it.lat, it.lon) * 1000.0).roundToInt() }
                .minByOrNull { it.second } ?: continue
            val nearestStop = closestPair.first.copy(distanceM = closestPair.second)

            val arrWithRouteRaw = executeTtcGet(
                "$TTC_BASE_URL/stops/${nearestStop.stopId}/arrival-times?locale=ka&routeId=${route.id}&ignoreScheduledArrivalTimes=false",
                noCache = true
            )
            var matched = if (!arrWithRouteRaw.isNullOrBlank()) {
                val allForRoute = parseTtcArrivalTimesJson(arrWithRouteRaw)
                    .filter { it.shortName.equals(route.shortName, ignoreCase = true) }
                val exactDir = allForRoute.filter { it.patternSuffix == suffix || it.patternSuffix.isBlank() }
                (if (exactDir.isNotEmpty()) exactDir else allForRoute).map {
                    if (it.patternSuffix.isBlank()) it.copy(patternSuffix = suffix) else it
                }
            } else {
                emptyList()
            }
            if (matched.isEmpty()) {
                val arrAllRaw = executeTtcGet(
                    "$TTC_BASE_URL/stops/${nearestStop.stopId}/arrival-times?locale=ka&ignoreScheduledArrivalTimes=false",
                    noCache = true
                )
                if (!arrAllRaw.isNullOrBlank()) {
                    val allForRoute = parseTtcArrivalTimesJson(arrAllRaw)
                        .filter { it.shortName.equals(route.shortName, ignoreCase = true) }
                    val exactDir = allForRoute.filter { it.patternSuffix == suffix || it.patternSuffix.isBlank() }
                    matched = (if (exactDir.isNotEmpty()) exactDir else allForRoute).map {
                        if (it.patternSuffix.isBlank()) it.copy(patternSuffix = suffix) else it
                    }
                }
            }
            directions.add(
                RouteDirectionEta(
                    patternSuffix = suffix,
                    headsignKa = headsign.ifBlank { route.longName },
                    nearestStop = nearestStop,
                    walkDistanceM = closestPair.second,
                    arrivals = matched.take(4),
                    fetchedAtMs = System.currentTimeMillis(),
                    routeStops = stops
                )
            )
        }

        if (directions.isEmpty()) return@withContext null
        RouteSearchEtaResult(
            route = route,
            colorHex = if (route.isMinibus) 0xFF0033B4L else 0xFF00B38BL,
            directions = directions
        )
    }

    suspend fun loadAllTtcRoutes(forceRefresh: Boolean = false): List<TtcRouteRef> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cached = cachedTtcRoutes
        if (!forceRefresh && cached != null && cached.isNotEmpty() && now - cachedTtcRoutesAtMs < TTC_STOPS_TTL_MS) {
            return@withContext cached
        }
        val raw = executeTtcGet("$TTC_V3_BASE_URL/routes?modes=BUS&locale=ka")
            ?: executeTtcGet("$TTC_BASE_URL/routes?modes=BUS&locale=ka")
            ?: return@withContext cached.orEmpty()
        val parsed = parseTtcRoutesJson(raw)
        if (parsed.isNotEmpty()) {
            cachedTtcRoutes = parsed
            cachedTtcRoutesAtMs = now
        }
        parsed
    }

    internal fun parseTtcV3PolylineJson(
        jsonStr: String,
        patternSuffix: String = ""
    ): List<Pair<Double, Double>> {
        val root = runCatching { JSONObject(jsonStr) }.getOrNull() ?: return emptyList()
        var encoded = ""
        if (patternSuffix.isNotBlank()) {
            encoded = root.optJSONObject(patternSuffix)?.optString("encodedValue", "").orEmpty()
        }
        if (encoded.isBlank()) {
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val child = root.optJSONObject(k) ?: continue
                val candidate = child.optString("encodedValue", "")
                if (candidate.isNotBlank()) {
                    encoded = candidate
                    break
                }
            }
        }
        if (encoded.isBlank()) {
            encoded = root.optString("encodedValue", "")
        }
        return if (encoded.isNotBlank()) decodeEncodedPolyline(encoded) else emptyList()
    }

    suspend fun fetchRouteDirectionBundle(
        shortName: String,
        isMinibus: Boolean,
        preferredPatternSuffix: String = ""
    ): RouteDirectionBundle? = withContext(Dispatchers.IO) {
        val routes = loadAllTtcRoutes()
        if (routes.isEmpty()) return@withContext null
        val route = routes.firstOrNull {
            it.shortName.equals(shortName, ignoreCase = true) && it.isMinibus == isMinibus
        } ?: routes.firstOrNull {
            it.shortName.equals(shortName, ignoreCase = true)
        } ?: return@withContext null

        val routeRaw = executeTtcGet("$TTC_V3_BASE_URL/routes/${route.id}?locale=ka") ?: return@withContext null
        val allPatterns = parseTtcRoutePatternsJson(routeRaw).take(2)
        val matchedPattern = allPatterns.firstOrNull {
            preferredPatternSuffix.isNotBlank() && it.first == preferredPatternSuffix
        } ?: allPatterns.firstOrNull()
        val activeSuffix = matchedPattern?.first ?: preferredPatternSuffix.ifBlank { "0:01" }
        val headsign = matchedPattern?.second.orEmpty()

        val stopsRaw = executeTtcGet(
            "$TTC_V3_BASE_URL/routes/${route.id}/stops?patternSuffix=$activeSuffix&locale=ka"
        )
        val stops = if (!stopsRaw.isNullOrBlank()) parseTtcStopsJson(stopsRaw) else emptyList()

        // Prefer official TTC v3 exact-pattern polyline endpoint
        var poly = executeTtcGet(
            "$TTC_V3_BASE_URL/routes/${route.id}/polylines?patternSuffixes=$activeSuffix"
        )?.let { parseTtcV3PolylineJson(it, activeSuffix) }.orEmpty()

        // Fallback to corrected v2 forward mapping (1:01 -> true, 0:01 -> false)
        if (poly.isEmpty()) {
            val primaryForward = activeSuffix.startsWith("1")
            fun fetchDecodedV2(forward: Boolean): List<Pair<Double, Double>> {
                val polyRaw = executeTtcGet("$TTC_BASE_URL/routes/${route.id}/polyline?forward=$forward") ?: return emptyList()
                return parseTtcV3PolylineJson(polyRaw, activeSuffix)
            }
            poly = fetchDecodedV2(primaryForward).ifEmpty { fetchDecodedV2(!primaryForward) }
        }

        if (stops.size >= 2 && poly.size >= 2) {
            val firstStop = stops.first()
            val lastStop = stops.last()
            val isLoop = firstStop.stopId == lastStop.stopId
            if (!isLoop) {
                val dStartToFirst = AirInterpolator.haversineKm(poly.first().first, poly.first().second, firstStop.lat, firstStop.lon)
                val dStartToLast = AirInterpolator.haversineKm(poly.first().first, poly.first().second, lastStop.lat, lastStop.lon)
                if (dStartToLast < dStartToFirst) {
                    poly = poly.reversed()
                }
            }
        }

        val originName = stops.firstOrNull()?.nameKa.orEmpty()
        val destName = headsign.ifBlank { stops.lastOrNull()?.nameKa.orEmpty() }
        RouteDirectionBundle(
            routeId = route.id,
            shortName = route.shortName,
            isMinibus = route.isMinibus,
            patternSuffix = activeSuffix,
            headsignKa = destName,
            originNameKa = originName,
            destinationNameKa = destName,
            stops = stops,
            polyline = poly,
            allPatterns = allPatterns
        )
    }

    suspend fun fetchLiveVehiclePositions(
        arrival: LiveBusArrival,
        targetStop: BusStopInfo,
        routeStops: List<BusStopInfo> = emptyList()
    ): List<LiveBusVehicle> = withContext(Dispatchers.IO) {
        val routes = loadAllTtcRoutes()
        if (routes.isEmpty()) return@withContext emptyList()
        val route = routes.firstOrNull {
            it.shortName.equals(arrival.shortName, ignoreCase = true) && it.isMinibus == arrival.isMinibus
        } ?: routes.firstOrNull {
            it.shortName.equals(arrival.shortName, ignoreCase = true)
        } ?: return@withContext emptyList()

        val allStops = loadAllTtcStops()
        val suffix = arrival.patternSuffix.trim()

        // Official TTC v3 exact-pattern positions endpoint: NEVER mix opposite directions!
        if (suffix.isNotBlank()) {
            val v3Raw = executeTtcGet(
                "$TTC_V3_BASE_URL/routes/${route.id}/positions?patternSuffixes=$suffix",
                noCache = true
            )
            if (v3Raw != null) {
                return@withContext parseTtcPositionsJson(
                    jsonStr = v3Raw,
                    arrival = arrival,
                    allStops = allStops,
                    targetStop = targetStop,
                    routeStops = routeStops,
                    patternSuffix = suffix
                )
            }
        }

        // Fallback to corrected v2 mapping (1:01 -> forward=true, 0:01 -> forward=false)
        val primaryForward = suffix.startsWith("1")
        val primaryRaw = executeTtcGet("$TTC_BASE_URL/routes/${route.id}/positions?forward=$primaryForward", noCache = true)
        val primaryVehicles = if (!primaryRaw.isNullOrBlank()) {
            parseTtcPositionsJson(primaryRaw, arrival, allStops, targetStop, routeStops, patternSuffix = suffix)
        } else {
            emptyList()
        }
        if (primaryVehicles.isNotEmpty() || suffix.isNotBlank()) return@withContext primaryVehicles

        val altRaw = executeTtcGet("$TTC_BASE_URL/routes/${route.id}/positions?forward=${!primaryForward}", noCache = true)
        if (!altRaw.isNullOrBlank()) {
            parseTtcPositionsJson(altRaw, arrival, allStops, targetStop, routeStops, patternSuffix = suffix)
        } else {
            emptyList()
        }
    }

    suspend fun fetchRoutePolyline(arrival: LiveBusArrival): List<Pair<Double, Double>> = withContext(Dispatchers.IO) {
        val routes = loadAllTtcRoutes()
        if (routes.isEmpty()) return@withContext emptyList()
        val route = routes.firstOrNull {
            it.shortName.equals(arrival.shortName, ignoreCase = true) && it.isMinibus == arrival.isMinibus
        } ?: routes.firstOrNull {
            it.shortName.equals(arrival.shortName, ignoreCase = true)
        } ?: return@withContext emptyList()

        val suffix = arrival.patternSuffix.trim()
        if (suffix.isNotBlank()) {
            val v3Poly = executeTtcGet(
                "$TTC_V3_BASE_URL/routes/${route.id}/polylines?patternSuffixes=$suffix"
            )?.let { parseTtcV3PolylineJson(it, suffix) }.orEmpty()
            if (v3Poly.isNotEmpty()) return@withContext v3Poly
        }

        val primaryForward = suffix.startsWith("1")
        val raw = executeTtcGet("$TTC_BASE_URL/routes/${route.id}/polyline?forward=$primaryForward")
            ?.takeIf { it.isNotBlank() }
            ?: executeTtcGet("$TTC_BASE_URL/routes/${route.id}/polyline?forward=${!primaryForward}")
            ?: return@withContext emptyList()

        parseTtcV3PolylineJson(raw, suffix)
    }

    internal fun decodeEncodedPolyline(encoded: String): List<Pair<Double, Double>> {
        if (encoded.isBlank()) return emptyList()
        val poly = ArrayList<Pair<Double, Double>>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        try {
            while (index < len) {
                var b: Int
                var shift = 0
                var result = 0
                do {
                    if (index >= len) return poly
                    b = encoded[index++].code - 63
                    result = result or ((b and 0x1f) shl shift)
                    shift += 5
                } while (b >= 0x20)
                val dlat = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
                lat += dlat

                shift = 0
                result = 0
                do {
                    if (index >= len) return poly
                    b = encoded[index++].code - 63
                    result = result or ((b and 0x1f) shl shift)
                    shift += 5
                } while (b >= 0x20)
                val dlng = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
                lng += dlng

                val latD = lat / 1E5
                val lonD = lng / 1E5
                if (SafeHttpClient.isValidGeoCoord(latD, lonD)) {
                    poly.add(latD to lonD)
                }
            }
        } catch (_: Exception) {
            return poly
        }
        return poly
    }

    internal fun parseTtcRoutesJson(jsonStr: String): List<TtcRouteRef> {
        val arr = runCatching { JSONArray(jsonStr) }.getOrNull() ?: return emptyList()
        val out = ArrayList<TtcRouteRef>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val shortName = obj.optString("shortName").trim()
            if (id.isBlank() || shortName.isBlank()) continue
            val longName = obj.optString("longName").trim()
            val colorClean = obj.optString("color").trim().removePrefix("#")
            val isMini = id.startsWith("1:minibus", ignoreCase = true) ||
                colorClean.equals("0033B4", ignoreCase = true) ||
                (shortName.filter { it.isDigit() }.toIntOrNull()?.let { it in 400..599 } == true)
            out.add(TtcRouteRef(id = id, shortName = shortName, longName = longName, isMinibus = isMini))
        }
        return out
    }

    internal fun parseTtcPositionsJson(
        jsonStr: String,
        arrival: LiveBusArrival,
        allStops: List<BusStopInfo>,
        targetStop: BusStopInfo,
        routeStops: List<BusStopInfo> = emptyList(),
        patternSuffix: String = ""
    ): List<LiveBusVehicle> {
        val trimmed = jsonStr.trim()
        val arr: JSONArray = if (trimmed.startsWith("{")) {
            val mapObj = runCatching { JSONObject(trimmed) }.getOrNull() ?: return emptyList()
            val bySuffix = if (patternSuffix.isNotBlank()) mapObj.optJSONArray(patternSuffix) else null
            bySuffix ?: run {
                val keys = mapObj.keys()
                var firstArr: JSONArray? = null
                while (keys.hasNext()) {
                    val candidate = mapObj.optJSONArray(keys.next())
                    if (candidate != null) {
                        firstArr = candidate
                        break
                    }
                }
                firstArr ?: return emptyList()
            }
        } else {
            runCatching { JSONArray(trimmed) }.getOrNull() ?: return emptyList()
        }

        val stopsById = if (allStops.isNotEmpty()) allStops.associateBy { it.stopId } else emptyMap()
        val routeStopIndexById = if (routeStops.isNotEmpty()) {
            val map = HashMap<String, Int>(routeStops.size * 2)
            routeStops.forEachIndexed { idx, s ->
                map[s.stopId] = idx
                val bare = s.stopId.removePrefix("1:")
                if (!map.containsKey(bare)) map[bare] = idx
            }
            map
        } else {
            emptyMap()
        }
        val userStopIdx = if (routeStops.isNotEmpty()) {
            routeStopIndexById[targetStop.stopId]
                ?: routeStopIndexById[targetStop.stopId.removePrefix("1:")]
                ?: run {
                    val nearest = routeStops.withIndex().minByOrNull { (_, s) ->
                        AirInterpolator.haversineKm(targetStop.lat, targetStop.lon, s.lat, s.lon) * 1000.0
                    }
                    if (nearest != null &&
                        AirInterpolator.haversineKm(targetStop.lat, targetStop.lon, nearest.value.lat, nearest.value.lon) * 1000.0 <= 160.0
                    ) {
                        nearest.index
                    } else {
                        -1
                    }
                }
        } else {
            -1
        }

        val out = ArrayList<LiveBusVehicle>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val lat = obj.optDouble("lat", Double.NaN)
            val lon = obj.optDouble("lon", Double.NaN)
            if (!SafeHttpClient.isValidGeoCoord(lat, lon)) continue

            val vehicleId = if (obj.isNull("vehicleId")) "" else obj.optString("vehicleId").trim()
            val headingRaw = if (obj.isNull("heading")) Double.NaN else obj.optDouble("heading", Double.NaN)
            val hasHeading = !headingRaw.isNaN() && !headingRaw.isInfinite()
            val heading = if (hasHeading) headingRaw.roundToInt() else 0
            val nextStopId = if (obj.isNull("nextStopId")) "" else obj.optString("nextStopId").trim()
            val isActiveInTrip = nextStopId.isNotBlank() || hasHeading

            val vehStopIdx = if (routeStops.isNotEmpty()) {
                val byId = if (nextStopId.isNotBlank()) {
                    routeStopIndexById[nextStopId] ?: routeStopIndexById["1:$nextStopId"]
                } else {
                    null
                }
                byId ?: run {
                    val maxSnapM = if (isActiveInTrip) 220.0 else 120.0
                    val nearest = routeStops.withIndex().minByOrNull { (_, s) ->
                        AirInterpolator.haversineKm(lat, lon, s.lat, s.lon) * 1000.0
                    }
                    if (nearest != null &&
                        AirInterpolator.haversineKm(lat, lon, nearest.value.lat, nearest.value.lon) * 1000.0 <= maxSnapM
                    ) {
                        nearest.index
                    } else {
                        -1
                    }
                }
            } else {
                -1
            }

            val stopsAway = if (userStopIdx >= 0 && vehStopIdx >= 0) {
                userStopIdx - vehStopIdx
            } else {
                null
            }

            val routeDistanceToStopM = if (stopsAway != null && stopsAway >= 0 && routeStops.isNotEmpty()) {
                var totalKm = AirInterpolator.haversineKm(
                    lat, lon, routeStops[vehStopIdx].lat, routeStops[vehStopIdx].lon
                )
                for (j in vehStopIdx until userStopIdx) {
                    totalKm += AirInterpolator.haversineKm(
                        routeStops[j].lat, routeStops[j].lon,
                        routeStops[j + 1].lat, routeStops[j + 1].lon
                    )
                }
                (totalKm * 1000.0).roundToInt()
            } else {
                null
            }

            val matchedStop = when {
                vehStopIdx >= 0 -> routeStops[vehStopIdx]
                nextStopId.isNotBlank() -> stopsById[nextStopId] ?: stopsById["1:$nextStopId"]
                else -> null
            }
            val nearestStop = matchedStop ?: allStops.minByOrNull {
                AirInterpolator.haversineKm(lat, lon, it.lat, it.lon)
            }
            val stopName = nearestStop?.nameKa ?: "თბილისი"
            val distToTargetM = (AirInterpolator.haversineKm(lat, lon, targetStop.lat, targetStop.lon) * 1000.0).roundToInt()
            out.add(
                LiveBusVehicle(
                    shortName = arrival.shortName,
                    isMinibus = arrival.isMinibus,
                    colorHex = arrival.colorHex,
                    lat = lat,
                    lon = lon,
                    heading = heading,
                    nearestStopNameKa = stopName,
                    distanceToUserStopM = distToTargetM,
                    nextStopId = nextStopId,
                    routeStopIndex = vehStopIdx,
                    stopsAway = stopsAway,
                    routeDistanceToStopM = routeDistanceToStopM,
                    vehicleId = vehicleId,
                    hasHeading = hasHeading,
                    isActiveInTrip = isActiveInTrip
                )
            )
        }
        return out.sortedWith(
            compareBy<LiveBusVehicle>(
                {
                    when {
                        it.isActiveInTrip && it.stopsAway != null && it.stopsAway >= 0 -> 0 // active approaching
                        it.isActiveInTrip && it.stopsAway == null -> 1                       // active unknown idx
                        it.isActiveInTrip -> 2                                               // active passed
                        else -> 3                                                            // parked at terminus
                    }
                },
                { it.routeDistanceToStopM ?: it.distanceToUserStopM }
            )
        )
    }

    internal fun parseTtcArrivalTimesJson(jsonStr: String): List<LiveBusArrival> {
        val arr = runCatching { JSONArray(jsonStr) }.getOrNull() ?: return emptyList()
        val list = ArrayList<LiveBusArrival>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val shortName = obj.optString("shortName").trim()
            if (shortName.isBlank()) continue
            val colorClean = obj.optString("color").trim().removePrefix("#")
            val isMinibus = colorClean.equals("0033B4", ignoreCase = true) ||
                (shortName.filter { it.isDigit() }.toIntOrNull()?.let { it in 400..599 } == true)
            val parsedRgb = if (colorClean.length == 6) {
                colorClean.toLongOrNull(16)?.let { 0xFF000000L or it }
            } else {
                null
            }
            val colorHex = parsedRgb ?: if (isMinibus) 0xFF0033B4L else 0xFF00B38BL
            val headsign = obj.optString("headsign").trim()
            val realtime = obj.optBoolean("realtime", false)
            val rtMin = obj.optInt("realtimeArrivalMinutes", -1)
            val schedMin = if (obj.isNull("scheduledArrivalMinutes")) null else obj.optInt("scheduledArrivalMinutes", -1)
            val effectiveMin = when {
                realtime && rtMin >= 0 -> rtMin
                schedMin != null && schedMin >= 0 -> schedMin
                rtMin >= 0 -> rtMin
                else -> 0
            }
            val patternSuffix = obj.optString("patternSuffix").trim()
            list.add(
                LiveBusArrival(
                    shortName = shortName,
                    colorHex = colorHex,
                    headsignKa = headsign.ifBlank { if (isMinibus) "მიკროავტობუსი" else "ავტობუსი" },
                    isMinibus = isMinibus,
                    realtime = realtime,
                    arrivalMinutes = effectiveMin,
                    scheduledMinutes = schedMin,
                    patternSuffix = patternSuffix
                )
            )
        }
        return list.sortedWith(
            compareBy<LiveBusArrival>(
                { it.arrivalMinutes },
                { if (it.realtime) 0 else 1 },
                { it.shortName.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 9999 },
                { it.shortName }
            )
        )
    }

    internal fun parseOverpassNearbyJson(
        jsonStr: String,
        queryLat: Double,
        queryLon: Double
    ): List<BusStopInfo> {
        val root = runCatching { JSONObject(jsonStr) }.getOrNull() ?: return emptyList()
        val elements = root.optJSONArray("elements") ?: return emptyList()
        val stops = mutableListOf<BusStopInfo>()

        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            if (el.optString("type") != "node") continue
            val lat = el.optDouble("lat", Double.NaN)
            val lon = el.optDouble("lon", Double.NaN)
            if (!SafeHttpClient.isValidGeoCoord(lat, lon)) continue
            val tags = el.optJSONObject("tags") ?: JSONObject()
            val nameKa = tags.optString("name:ka").ifBlank {
                tags.optString("name").ifBlank { "ავტობუსის გაჩერება" }
            }
            val code = tags.optString("ref").ifBlank { tags.optString("local_ref") }.ifBlank { null }
            val routeRefs = extractRouteRefNumbers(tags.optString("route_ref"))
            val quickRoutes = routeRefs.map { ref ->
                val isMini = isMinibusRef(ref, "")
                BusRouteInfo(
                    ref = ref,
                    nameKa = "",
                    fromKa = null,
                    toKa = null,
                    vehicleTypeKa = if (isMini) "მიკროავტობუსი" else "ავტობუსი",
                    isMinibus = isMini,
                    operatorKa = null,
                    intervalKa = null
                )
            }
            val distM = (AirInterpolator.haversineKm(queryLat, queryLon, lat, lon) * 1000.0).roundToInt()
            stops.add(
                BusStopInfo(
                    stopId = "osm:${el.optLong("id")}",
                    nameKa = nameKa,
                    stopCode = code,
                    lat = lat,
                    lon = lon,
                    vehicleMode = "BUS",
                    isTtcOfficial = false,
                    distanceM = distM,
                    routes = sortRoutes(quickRoutes),
                    hasShelter = tags.optString("shelter") == "yes",
                    hasBench = tags.optString("bench") == "yes"
                )
            )
        }
        return stops
    }

    internal fun parseOverpassDetailsJson(
        jsonStr: String,
        queryLat: Double,
        queryLon: Double
    ): BusStopInfo? {
        val root = runCatching { JSONObject(jsonStr) }.getOrNull() ?: return null
        val elements = root.optJSONArray("elements") ?: return null

        var bestNode: BusStopInfo? = null
        var bestNodeTags = JSONObject()
        val routeByRef = LinkedHashMap<String, BusRouteInfo>()

        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            when (el.optString("type")) {
                "node" -> {
                    val lat = el.optDouble("lat", Double.NaN)
                    val lon = el.optDouble("lon", Double.NaN)
                    if (!SafeHttpClient.isValidGeoCoord(lat, lon)) continue
                    val distM = (AirInterpolator.haversineKm(queryLat, queryLon, lat, lon) * 1000.0).roundToInt()
                    if (bestNode == null || distM < bestNode.distanceM) {
                        val tags = el.optJSONObject("tags") ?: JSONObject()
                        bestNodeTags = tags
                        val nameKa = tags.optString("name:ka").ifBlank {
                            tags.optString("name").ifBlank { "ავტობუსის გაჩერება" }
                        }
                        val code = tags.optString("ref").ifBlank { tags.optString("local_ref") }.ifBlank { null }
                        bestNode = BusStopInfo(
                            stopId = "osm:${el.optLong("id")}",
                            nameKa = nameKa,
                            stopCode = code,
                            lat = lat,
                            lon = lon,
                            vehicleMode = "BUS",
                            isTtcOfficial = false,
                            distanceM = distM,
                            hasShelter = tags.optString("shelter") == "yes",
                            hasBench = tags.optString("bench") == "yes"
                        )
                    }
                }
                "relation" -> {
                    val tags = el.optJSONObject("tags") ?: continue
                    val ref = tags.optString("ref").trim()
                    if (ref.isBlank()) continue
                    val routeTag = tags.optString("route").trim()
                    val isMini = isMinibusRef(ref, routeTag)
                    val info = BusRouteInfo(
                        ref = ref,
                        nameKa = tags.optString("name:ka").ifBlank { tags.optString("name") }.trim(),
                        fromKa = tags.optString("from").trim().ifBlank { null },
                        toKa = tags.optString("to").trim().ifBlank { null },
                        vehicleTypeKa = if (isMini) "მიკროავტობუსი" else "ავტობუსი",
                        isMinibus = isMini,
                        operatorKa = tags.optString("operator").trim().ifBlank { null },
                        intervalKa = tags.optString("interval").trim().ifBlank { null }
                    )
                    val existing = routeByRef[ref]
                    if (existing == null || (existing.fromKa == null && info.fromKa != null)) {
                        routeByRef[ref] = info
                    }
                }
            }
        }

        val stop = bestNode ?: return null

        extractRouteRefNumbers(bestNodeTags.optString("route_ref")).forEach { ref ->
            if (!routeByRef.containsKey(ref)) {
                val isMini = isMinibusRef(ref, "")
                routeByRef[ref] = BusRouteInfo(
                    ref = ref,
                    nameKa = "",
                    fromKa = null,
                    toKa = null,
                    vehicleTypeKa = if (isMini) "მიკროავტობუსი" else "ავტობუსი",
                    isMinibus = isMini,
                    operatorKa = null,
                    intervalKa = null
                )
            }
        }

        return stop.copy(routes = sortRoutes(routeByRef.values.toList()))
    }

    private fun extractRouteRefNumbers(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return raw.split(';', ',')
            .map { it.trim() }
            .filter { it.isNotBlank() && it.length <= 12 }
            .distinct()
    }

    private fun isMinibusRef(ref: String, routeTag: String): Boolean {
        if (routeTag == "share_taxi" || routeTag == "minibus") return true
        val num = ref.filter { it.isDigit() }.toIntOrNull()
        return num != null && num in 400..599
    }

    private fun sortRoutes(routes: List<BusRouteInfo>): List<BusRouteInfo> {
        return routes.sortedWith(
            compareBy<BusRouteInfo>(
                { it.ref.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 9999 },
                { it.ref }
            )
        )
    }
}
