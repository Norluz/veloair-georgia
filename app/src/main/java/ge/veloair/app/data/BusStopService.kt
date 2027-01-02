package ge.veloair.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONObject
import java.util.LinkedHashMap
import kotlin.math.roundToInt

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

data class BusStopInfo(
    val osmId: Long,
    val nameKa: String,
    val stopCode: String?,
    val lat: Double,
    val lon: Double,
    val distanceM: Int = 0,
    val routes: List<BusRouteInfo> = emptyList(),
    val hasShelter: Boolean = false,
    val hasBench: Boolean = false
)

object BusStopService {

    private val ENDPOINTS = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter"
    )

    private const val CACHE_TTL_MS = 10 * 60 * 1000L
    private const val MAX_CACHE_ENTRIES = 30

    private data class CacheEntry(val timestampMs: Long, val stops: List<BusStopInfo>)

    private val gridCache = object : LinkedHashMap<String, CacheEntry>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CacheEntry>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    private fun executeOverpass(query: String): String? {
        for (endpoint in ENDPOINTS) {
            val result = runCatching {
                val form = FormBody.Builder().add("data", query).build()
                val req = Request.Builder()
                    .url(endpoint)
                    .post(form)
                    .header("User-Agent", "ihaeri/4.1 (Android)")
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

    suspend fun fetchNearbyBusStops(
        lat: Double,
        lon: Double,
        radiusM: Int = 750
    ): List<BusStopInfo> = withContext(Dispatchers.IO) {
        if (!SafeHttpClient.isValidGeoCoord(lat, lon)) return@withContext emptyList()
        val key = "${(lat * 250.0).roundToInt()}_${(lon * 250.0).roundToInt()}"
        val now = System.currentTimeMillis()
        synchronized(gridCache) {
            val cached = gridCache[key]
            if (cached != null && now - cached.timestampMs < CACHE_TTL_MS) {
                return@withContext cached.stops
            }
        }

        val query = "[out:json][timeout:10];(" +
            "node(around:$radiusM,$lat,$lon)[\"highway\"=\"bus_stop\"];" +
            "node(around:$radiusM,$lat,$lon)[\"public_transport\"=\"platform\"][\"bus\"=\"yes\"];" +
            ");out body 80;"

        val raw = executeOverpass(query) ?: return@withContext emptyList()
        val parsed = parseOverpassNearbyJson(raw, lat, lon)
        if (parsed.isNotEmpty()) {
            synchronized(gridCache) {
                gridCache[key] = CacheEntry(now, parsed)
            }
        }
        parsed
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
                    osmId = el.optLong("id"),
                    nameKa = nameKa,
                    stopCode = code,
                    lat = lat,
                    lon = lon,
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
                            osmId = el.optLong("id"),
                            nameKa = nameKa,
                            stopCode = code,
                            lat = lat,
                            lon = lon,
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
                    // Prefer relation with richer from/to metadata if ref already seen
                    val existing = routeByRef[ref]
                    if (existing == null || (existing.fromKa == null && info.fromKa != null)) {
                        routeByRef[ref] = info
                    }
                }
            }
        }

        val stop = bestNode ?: return null

        // Merge fallback route_ref numbers from stop node tags when relation is absent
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
