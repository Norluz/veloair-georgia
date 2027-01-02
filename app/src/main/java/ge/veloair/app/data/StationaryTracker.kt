package ge.veloair.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.UUID

data class DwellStatus(
    val anchorLat: Double,
    val anchorLon: Double,
    val anchorSinceMs: Long,
    val dwellMinutes: Long,
    val addressKa: String,
    val dueReminderMinutes: Int? = null
)

data class PinnedDwellSpot(
    val id: String,
    val lat: Double,
    val lon: Double,
    val labelKa: String,
    val durationMin: Long,
    val savedAtKa: String
)

object StationaryTracker {

    private const val PREFS_NAME = "ihaeri_stationary_v1"
    private const val KEY_ANCHOR_LAT = "anchor_lat"
    private const val KEY_ANCHOR_LON = "anchor_lon"
    private const val KEY_ANCHOR_SINCE_MS = "anchor_since_ms"
    private const val KEY_NOTIFIED_MILESTONE = "notified_milestone_min"
    private const val KEY_ANCHOR_ADDRESS = "anchor_address_ka"
    private const val KEY_PINNED_SPOTS_JSON = "pinned_spots_json"
    private const val MAX_PINNED_SPOTS = 6

    const val ANCHOR_RADIUS_METERS = 65.0
    val MILESTONES_MIN = listOf(45, 90, 150)

    fun formatDwellDurationKa(minutes: Long): String {
        val safe = minutes.coerceAtLeast(0L)
        if (safe < 60L) return "$safe წთ"
        val hours = safe / 60L
        val remMin = safe % 60L
        return if (remMin == 0L) "$hours სთ" else "$hours სთ $remMin წთ"
    }

    internal fun evaluateDwell(
        prevLat: Double?,
        prevLon: Double?,
        prevSinceMs: Long,
        prevNotifiedMin: Int,
        curLat: Double,
        curLon: Double,
        nowMs: Long,
        localHour: Int,
        addressKa: String
    ): Pair<DwellStatus, Int> {
        val sameSpot = prevLat != null && prevLon != null && prevSinceMs > 0L &&
            SafeHttpClient.isValidGeoCoord(prevLat, prevLon) &&
            AirInterpolator.haversineKm(prevLat, prevLon, curLat, curLon) * 1000.0 <= ANCHOR_RADIUS_METERS

        if (!sameSpot) {
            return DwellStatus(
                anchorLat = curLat,
                anchorLon = curLon,
                anchorSinceMs = nowMs,
                dwellMinutes = 0L,
                addressKa = addressKa,
                dueReminderMinutes = null
            ) to 0
        }

        val dwellMin = ((nowMs - prevSinceMs).coerceAtLeast(0L)) / 60_000L
        val isQuietNight = localHour >= 23 || localHour < 8
        val crossedMilestone = if (!isQuietNight) {
            MILESTONES_MIN.lastOrNull { dwellMin >= it && it > prevNotifiedMin }
        } else {
            null
        }
        val nextNotified = if (crossedMilestone != null) crossedMilestone else prevNotifiedMin

        return DwellStatus(
            anchorLat = prevLat!!,
            anchorLon = prevLon!!,
            anchorSinceMs = prevSinceMs,
            dwellMinutes = dwellMin,
            addressKa = addressKa,
            dueReminderMinutes = crossedMilestone
        ) to nextNotified
    }

    fun recordLocation(
        context: Context,
        lat: Double,
        lon: Double,
        addressKa: String,
        nowMs: Long = System.currentTimeMillis()
    ): DwellStatus {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hasPrev = prefs.contains(KEY_ANCHOR_LAT) && prefs.contains(KEY_ANCHOR_LON)
        val prevLat = if (hasPrev) prefs.getFloat(KEY_ANCHOR_LAT, 0f).toDouble() else null
        val prevLon = if (hasPrev) prefs.getFloat(KEY_ANCHOR_LON, 0f).toDouble() else null
        val prevSince = prefs.getLong(KEY_ANCHOR_SINCE_MS, 0L)
        val prevNotified = prefs.getInt(KEY_NOTIFIED_MILESTONE, 0)
        val cleanAddr = addressKa.ifBlank { prefs.getString(KEY_ANCHOR_ADDRESS, "").orEmpty() }
            .ifBlank { "მიმდინარე ლოკაცია" }

        val localHour = Instant.ofEpochMilli(nowMs).atZone(GEORGIA_ZONE).hour
        val (status, nextNotified) = evaluateDwell(
            prevLat = prevLat,
            prevLon = prevLon,
            prevSinceMs = prevSince,
            prevNotifiedMin = prevNotified,
            curLat = lat,
            curLon = lon,
            nowMs = nowMs,
            localHour = localHour,
            addressKa = cleanAddr
        )

        prefs.edit()
            .putFloat(KEY_ANCHOR_LAT, status.anchorLat.toFloat())
            .putFloat(KEY_ANCHOR_LON, status.anchorLon.toFloat())
            .putLong(KEY_ANCHOR_SINCE_MS, status.anchorSinceMs)
            .putInt(KEY_NOTIFIED_MILESTONE, nextNotified)
            .putString(KEY_ANCHOR_ADDRESS, SafeHttpClient.sanitizeInput(status.addressKa, 96))
            .apply()

        return status
    }

    fun loadCurrentDwell(context: Context, nowMs: Long = System.currentTimeMillis()): DwellStatus? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_ANCHOR_LAT) || !prefs.contains(KEY_ANCHOR_LON)) return null
        val since = prefs.getLong(KEY_ANCHOR_SINCE_MS, 0L)
        if (since <= 0L) return null
        val lat = prefs.getFloat(KEY_ANCHOR_LAT, 0f).toDouble()
        val lon = prefs.getFloat(KEY_ANCHOR_LON, 0f).toDouble()
        if (!SafeHttpClient.isValidGeoCoord(lat, lon)) return null
        val addr = prefs.getString(KEY_ANCHOR_ADDRESS, "მიმდინარე ლოკაცია") ?: "მიმდინარე ლოკაცია"
        val dwellMin = ((nowMs - since).coerceAtLeast(0L)) / 60_000L
        return DwellStatus(
            anchorLat = lat,
            anchorLon = lon,
            anchorSinceMs = since,
            dwellMinutes = dwellMin,
            addressKa = addr,
            dueReminderMinutes = null
        )
    }

    fun pinCurrentSpot(
        context: Context,
        lat: Double,
        lon: Double,
        labelKa: String,
        durationMin: Long
    ): List<PinnedDwellSpot> {
        val existing = loadPinnedSpots(context).toMutableList()
        val savedAtKa = nowGeorgia().format(DateTimeFormatter.ofPattern("dd.MM, HH:mm"))
        val safeLabel = SafeHttpClient.sanitizeInput(labelKa.ifBlank { "მონიშნული ადგილი" }, 60)
        // Update existing nearby pin instead of duplicating
        val nearIdx = existing.indexOfFirst {
            AirInterpolator.haversineKm(it.lat, it.lon, lat, lon) * 1000.0 <= 60.0
        }
        val entry = PinnedDwellSpot(
            id = if (nearIdx >= 0) existing[nearIdx].id else "pin_${UUID.randomUUID().toString().take(8)}",
            lat = lat,
            lon = lon,
            labelKa = safeLabel,
            durationMin = durationMin.coerceAtLeast(1L),
            savedAtKa = savedAtKa
        )
        if (nearIdx >= 0) {
            existing[nearIdx] = entry
        } else {
            existing.add(0, entry)
        }
        val capped = existing.take(MAX_PINNED_SPOTS)
        savePinnedSpots(context, capped)
        return capped
    }

    fun removePinnedSpot(context: Context, id: String): List<PinnedDwellSpot> {
        val updated = loadPinnedSpots(context).filterNot { it.id == id }
        savePinnedSpots(context, updated)
        return updated
    }

    fun loadPinnedSpots(context: Context): List<PinnedDwellSpot> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_PINNED_SPOTS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = ArrayList<PinnedDwellSpot>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val lat = obj.optDouble("lat", Double.NaN)
                val lon = obj.optDouble("lon", Double.NaN)
                if (!SafeHttpClient.isValidGeoCoord(lat, lon)) continue
                list.add(
                    PinnedDwellSpot(
                        id = obj.optString("id", "pin_$i"),
                        lat = lat,
                        lon = lon,
                        labelKa = obj.optString("label", "მონიშნული ადგილი"),
                        durationMin = obj.optLong("durationMin", 0L),
                        savedAtKa = obj.optString("savedAtKa", "")
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    private fun savePinnedSpots(context: Context, spots: List<PinnedDwellSpot>) {
        val arr = JSONArray()
        spots.forEach { spot ->
            arr.put(
                JSONObject().apply {
                    put("id", spot.id)
                    put("lat", spot.lat)
                    put("lon", spot.lon)
                    put("label", spot.labelKa)
                    put("durationMin", spot.durationMin)
                    put("savedAtKa", spot.savedAtKa)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PINNED_SPOTS_JSON, arr.toString())
            .apply()
    }
}
