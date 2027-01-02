package ge.veloair.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONObject
import java.util.LinkedHashMap
import kotlin.math.roundToInt

data class TrafficSignalPoint(
    val id: Long,
    val lat: Double,
    val lon: Double
)

enum class PoiCategory(
    val emoji: String,
    val labelKa: String,
    val colorHex: Long,
    val priority: Int
) {
    SUPERMARKET_MALL("🛒", "მარკეტი / სავაჭრო", 0xFF1A73E8, 1),
    PHARMACY_HEALTH("💊", "აფთიაქი / კლინიკა", 0xFFEA4335, 2),
    FOOD_CAFE("☕", "კაფე / რესტორანი", 0xFFF97316, 3),
    BANK_FINANCE("🏦", "ბანკი", 0xFF0D9488, 4),
    FUEL_AUTO("⛽", "გასამართი სადგური", 0xFF475569, 5),
    SHOP_RETAIL("🛍️", "მაღაზია", 0xFF2563EB, 6)
}

data class RoadsidePoi(
    val id: Long,
    val nameKa: String,
    val category: PoiCategory,
    val lat: Double,
    val lon: Double,
    val addressKa: String? = null,
    val openingHours: String? = null
)

object MapObjectsService {

    private val OVERPASS_ENDPOINTS = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter"
    )

    private const val CACHE_TTL_MS = 15L * 60L * 1000L // 15 minutes
    private const val MAX_CACHE_ENTRIES = 24
    private const val MAX_POIS_PER_VIEW = 32
    private const val DEDUP_DISTANCE_METERS = 18.0

    private data class CacheEntry<T>(val timestampMs: Long, val items: List<T>)

    private val signalCache = object : LinkedHashMap<String, CacheEntry<TrafficSignalPoint>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CacheEntry<TrafficSignalPoint>>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    private val poiCache = object : LinkedHashMap<String, CacheEntry<RoadsidePoi>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CacheEntry<RoadsidePoi>>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    private fun gridKey(lat: Double, lon: Double, scale: Double, radiusM: Int): String {
        val gLat = (lat * scale).roundToInt()
        val gLon = (lon * scale).roundToInt()
        return "$gLat:$gLon:$radiusM"
    }

    private fun executeOverpassQuery(query: String): String? {
        val formBody = FormBody.Builder()
            .add("data", query)
            .build()
        for (endpoint in OVERPASS_ENDPOINTS) {
            val res = runCatching {
                val req = Request.Builder()
                    .url(endpoint)
                    .post(formBody)
                    .header("User-Agent", "ihaeri/4.8 (Android)")
                    .header("Accept", "application/json")
                    .build()
                SafeHttpClient.apiClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body ?: return@use null
                    SafeHttpClient.readBoundedUtf8(body, 1024L * 1024L)
                }
            }.getOrNull()
            if (!res.isNullOrBlank()) return res
        }
        return null
    }

    suspend fun fetchTrafficSignals(
        lat: Double,
        lon: Double,
        radiusM: Int = 1400
    ): List<TrafficSignalPoint> = withContext(Dispatchers.IO) {
        if (!SafeHttpClient.isValidGeoCoord(lat, lon)) return@withContext emptyList()
        val safeRadius = radiusM.coerceIn(250, 2500)
        val key = gridKey(lat, lon, 140.0, safeRadius)
        val now = System.currentTimeMillis()
        synchronized(signalCache) {
            val cached = signalCache[key]
            if (cached != null && now - cached.timestampMs < CACHE_TTL_MS) {
                return@withContext cached.items
            }
        }

        val query = "[out:json][timeout:10];node[\"highway\"=\"traffic_signals\"](around:$safeRadius,$lat,$lon);out body;"
        val raw = executeOverpassQuery(query) ?: return@withContext emptyList()
        val parsed = runCatching { parseTrafficSignalsJson(raw) }.getOrDefault(emptyList())
        if (parsed.isNotEmpty()) {
            synchronized(signalCache) {
                signalCache[key] = CacheEntry(now, parsed)
            }
        }
        parsed
    }

    suspend fun fetchRoadsidePois(
        lat: Double,
        lon: Double,
        radiusM: Int = 520
    ): List<RoadsidePoi> = withContext(Dispatchers.IO) {
        if (!SafeHttpClient.isValidGeoCoord(lat, lon)) return@withContext emptyList()
        val safeRadius = radiusM.coerceIn(180, 1000)
        val key = gridKey(lat, lon, 300.0, safeRadius)
        val now = System.currentTimeMillis()
        synchronized(poiCache) {
            val cached = poiCache[key]
            if (cached != null && now - cached.timestampMs < CACHE_TTL_MS) {
                return@withContext cached.items
            }
        }

        val query = """
            [out:json][timeout:10];
            (
              nwr["shop"~"^(supermarket|mall|convenience|bakery|department_store|clothes|electronics|chemist|beauty|hardware|shoes|books|alcohol|greengrocer)$"]["name"](around:$safeRadius,$lat,$lon);
              nwr["amenity"~"^(pharmacy|bank|cafe|restaurant|fast_food|fuel|clinic|hospital)$"]["name"](around:$safeRadius,$lat,$lon);
            );
            out center 70;
        """.trimIndent()
        val raw = executeOverpassQuery(query) ?: return@withContext emptyList()
        val parsed = runCatching { parseRoadsidePoisJson(raw, lat, lon) }.getOrDefault(emptyList())
        if (parsed.isNotEmpty()) {
            synchronized(poiCache) {
                poiCache[key] = CacheEntry(now, parsed)
            }
        }
        parsed
    }

    internal fun parseTrafficSignalsJson(rawJson: String): List<TrafficSignalPoint> {
        val root = JSONObject(rawJson)
        val elements = root.optJSONArray("elements") ?: return emptyList()
        val out = ArrayList<TrafficSignalPoint>(elements.length())
        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            val id = el.optLong("id", 0L)
            val lat = el.optDouble("lat", Double.NaN)
            val lon = el.optDouble("lon", Double.NaN)
            if (id <= 0L || !SafeHttpClient.isValidGeoCoord(lat, lon)) continue
            out.add(TrafficSignalPoint(id = id, lat = lat, lon = lon))
        }
        return out
    }

    internal fun parseRoadsidePoisJson(
        rawJson: String,
        centerLat: Double,
        centerLon: Double
    ): List<RoadsidePoi> {
        val root = JSONObject(rawJson)
        val elements = root.optJSONArray("elements") ?: return emptyList()
        val candidates = ArrayList<Pair<RoadsidePoi, Double>>(elements.length())

        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            val id = el.optLong("id", 0L)
            val tags = el.optJSONObject("tags") ?: continue
            val centerObj = el.optJSONObject("center")
            val lat = if (el.has("lat")) el.optDouble("lat", Double.NaN) else centerObj?.optDouble("lat", Double.NaN) ?: Double.NaN
            val lon = if (el.has("lon")) el.optDouble("lon", Double.NaN) else centerObj?.optDouble("lon", Double.NaN) ?: Double.NaN
            if (id <= 0L || !SafeHttpClient.isValidGeoCoord(lat, lon)) continue

            val nameKa = tags.optString("name:ka", "").trim()
                .ifBlank { tags.optString("name", "").trim() }
            if (nameKa.isBlank()) continue
            val safeName = SafeHttpClient.sanitizeInput(nameKa, 48)

            val shop = tags.optString("shop", "").lowercase()
            val amenity = tags.optString("amenity", "").lowercase()
            val category = resolveCategory(shop, amenity) ?: continue

            val street = tags.optString("addr:street", "").trim()
            val house = tags.optString("addr:housenumber", "").trim()
            val addr = when {
                street.isNotBlank() && house.isNotBlank() -> SafeHttpClient.sanitizeInput("$street №$house", 64)
                street.isNotBlank() -> SafeHttpClient.sanitizeInput(street, 64)
                else -> null
            }
            val hours = tags.optString("opening_hours", "").trim().takeIf { it.isNotBlank() }?.let {
                SafeHttpClient.sanitizeInput(it, 48)
            }
            val distM = AirInterpolator.haversineKm(centerLat, centerLon, lat, lon) * 1000.0
            candidates.add(
                RoadsidePoi(
                    id = id,
                    nameKa = safeName,
                    category = category,
                    lat = lat,
                    lon = lon,
                    addressKa = addr,
                    openingHours = hours
                ) to distM
            )
        }

        val sorted = candidates.sortedWith(
            compareBy<Pair<RoadsidePoi, Double>> { it.first.category.priority }.thenBy { it.second }
        )

        val deduped = ArrayList<RoadsidePoi>(MAX_POIS_PER_VIEW)
        for ((poi, _) in sorted) {
            val isDuplicate = deduped.any { existing ->
                val dM = AirInterpolator.haversineKm(existing.lat, existing.lon, poi.lat, poi.lon) * 1000.0
                dM < DEDUP_DISTANCE_METERS && (
                    existing.nameKa.equals(poi.nameKa, ignoreCase = true) ||
                        existing.category == poi.category && dM < 10.0
                    )
            }
            if (!isDuplicate) {
                deduped.add(poi)
                if (deduped.size >= MAX_POIS_PER_VIEW) break
            }
        }
        return deduped
    }

    private fun resolveCategory(shop: String, amenity: String): PoiCategory? {
        return when {
            shop in setOf("supermarket", "mall", "department_store", "convenience") -> PoiCategory.SUPERMARKET_MALL
            amenity in setOf("pharmacy", "clinic", "hospital") || shop == "chemist" -> PoiCategory.PHARMACY_HEALTH
            amenity in setOf("cafe", "restaurant", "fast_food") -> PoiCategory.FOOD_CAFE
            amenity == "bank" -> PoiCategory.BANK_FINANCE
            amenity == "fuel" -> PoiCategory.FUEL_AUTO
            shop.isNotBlank() -> PoiCategory.SHOP_RETAIL
            else -> null
        }
    }

    fun findNearestTrafficSignal(
        lat: Double,
        lon: Double,
        signals: List<TrafficSignalPoint>,
        maxDistanceM: Double = 55.0
    ): TrafficSignalPoint? {
        if (!SafeHttpClient.isValidGeoCoord(lat, lon) || signals.isEmpty()) return null
        var best: TrafficSignalPoint? = null
        var bestDistM = maxDistanceM
        for (sig in signals) {
            val dM = AirInterpolator.haversineKm(lat, lon, sig.lat, sig.lon) * 1000.0
            if (dM <= bestDistM) {
                bestDistM = dM
                best = sig
            }
        }
        return best
    }
}
