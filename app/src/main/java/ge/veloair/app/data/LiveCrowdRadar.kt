package ge.veloair.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.time.DayOfWeek
import java.util.UUID

enum class CrowdLevel(
    val emoji: String,
    val labelKa: String,
    val colorHex: Long
) {
    QUIET("🟢", "მშვიდი", 0xFF059669),
    MODERATE("🟡", "ზომიერი ხალხმრავლობა", 0xFFD97706),
    BUSY("🔴", "ხალხმრავალი / დატვირთული", 0xFFDC2626)
}

enum class LiveUserActivity(val code: String, val emoji: String, val labelKa: String) {
    NONE("none", "⏸️", "გამორთულია"),
    CYCLING("cycling", "🚲", "ვკატაობ ახლა"),
    WALKING("walking", "🚶", "ვსეირნობ ახლა")
}

data class LiveCrowdSummary(
    val activeCyclists: Int,
    val activeWalkers: Int,
    val level: CrowdLevel,
    val descriptionKa: String,
    val isLiveConnected: Boolean
)

data class ParkBusyness(
    val percent: Int,
    val level: CrowdLevel,
    val shortBadgeKa: String,
    val detailKa: String,
    val peakHoursKa: String
)

object LiveCrowdRadar {

    private const val PREFS_NAME = "ihaeri_crowd_v2"
    private const val KEY_ANON_ID = "anon_device_id"
    private const val RELAY_TOPIC_URL = "https://ntfy.sh/ihaeri-ge-live-radar-v2"

    fun getOrCreateAnonId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_ANON_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = "u_" + UUID.randomUUID().toString().replace("-", "").take(10)
        prefs.edit().putString(KEY_ANON_ID, created).apply()
        return created
    }

    suspend fun publishPresence(
        context: Context,
        activity: LiveUserActivity,
        cityKa: String,
        lat: Double,
        lon: Double
    ): Boolean = withContext(Dispatchers.IO) {
        val anonId = getOrCreateAnonId(context)
        val payload = JSONObject().apply {
            put("id", anonId)
            put("act", activity.code)
            put("city", SafeHttpClient.sanitizeInput(cityKa, 36))
            if (SafeHttpClient.isValidGeoCoord(lat, lon)) {
                put("lat", Math.round(lat * 200.0) / 200.0)
                put("lon", Math.round(lon * 200.0) / 200.0)
            }
        }.toString()

        runCatching {
            val req = Request.Builder()
                .url(RELAY_TOPIC_URL)
                .post(payload.toRequestBody("text/plain; charset=utf-8".toMediaType()))
                .header("User-Agent", "ihaeri/2.1 (Android)")
                .build()
            SafeHttpClient.apiClient.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    suspend fun fetchLiveCountsForCity(
        context: Context,
        cityKa: String,
        station: StationData?,
        weather: WeatherSnapshot?,
        localActivity: LiveUserActivity
    ): LiveCrowdSummary = withContext(Dispatchers.IO) {
        val latestByDevice = LinkedHashMap<String, Pair<String, String>>() // id -> (act, city)
        var relayOnline = false

        runCatching {
            val rawLines = SafeHttpClient.executeBoundedGet(
                url = "$RELAY_TOPIC_URL/json?poll=1&since=20m",
                userAgent = "ihaeri/2.1 (Android)",
                maxBytes = 512L * 1024L
            )
            relayOnline = true
            rawLines.lineSequence().forEach { line ->
                val trimmed = line.trim()
                if (!trimmed.startsWith("{")) return@forEach
                val envelope = runCatching { JSONObject(trimmed) }.getOrNull() ?: return@forEach
                if (envelope.optString("event") != "message") return@forEach
                val msg = envelope.optString("message", "").trim()
                if (!msg.startsWith("{")) return@forEach
                val data = runCatching { JSONObject(msg) }.getOrNull() ?: return@forEach
                val id = data.optString("id", "").take(24)
                val act = data.optString("act", "none")
                val c = data.optString("city", "")
                if (id.isNotBlank()) {
                    latestByDevice[id] = act to c
                }
            }
        }

        // Ensure local device's own chosen activity is reflected immediately
        val myId = getOrCreateAnonId(context)
        latestByDevice[myId] = localActivity.code to cityKa

        var liveCyclists = 0
        var liveWalkers = 0
        for ((_, pair) in latestByDevice) {
            val (act, c) = pair
            val cityMatch = cityKa == "ყველა" || cityKa == "ჩემი ლოკაცია" || c.equals(cityKa, ignoreCase = true)
            if (!cityMatch) continue
            when (act) {
                "cycling" -> liveCyclists++
                "walking" -> liveWalkers++
            }
        }

        val estimatedLevel = estimateUrbanBusyness(station, weather, liveCyclists + liveWalkers)
        val hour = nowGeorgia().hour
        val timeNote = when (hour) {
            in 8..10 -> "დილის პიკი"
            in 17..20 -> "საღამოს პიკი"
            in 12..16 -> "დღის აქტივობა"
            else -> "მშვიდი საათები"
        }
        val desc = if (liveCyclists + liveWalkers > 0) {
            "⚡ ლაივ: $liveCyclists ველო 🚲 • $liveWalkers ფეხით 🚶 | ${estimatedLevel.labelKa} ($timeNote)"
        } else {
            "${estimatedLevel.labelKa} ($timeNote • NO₂ ტრაფიკი და ამინდი)"
        }

        LiveCrowdSummary(
            activeCyclists = liveCyclists,
            activeWalkers = liveWalkers,
            level = estimatedLevel,
            descriptionKa = desc,
            isLiveConnected = relayOnline
        )
    }

    fun estimateUrbanBusyness(
        station: StationData?,
        weather: WeatherSnapshot?,
        liveUsers: Int
    ): CrowdLevel {
        val now = nowGeorgia()
        val hour = now.hour
        val isWeekend = now.dayOfWeek == DayOfWeek.SATURDAY || now.dayOfWeek == DayOfWeek.SUNDAY
        val no2 = station?.pollutants?.get(PollutantType.NO2)?.latestValue ?: 0.0
        val rainNow = (weather?.rainNext3hMm ?: 0.0) >= 1.5

        var score = 0
        if (hour in 8..10 || hour in 17..20) score += 2
        else if (hour in 11..16 || hour == 21) score += 1
        if (isWeekend && hour in 11..20) score += 1
        if (no2 >= 45.0) score += 2 else if (no2 >= 25.0) score += 1
        if (liveUsers >= 10) score += 2 else if (liveUsers >= 3) score += 1
        if (rainNow) score -= 2

        return when {
            score >= 4 -> CrowdLevel.BUSY
            score >= 2 -> CrowdLevel.MODERATE
            else -> CrowdLevel.QUIET
        }
    }

    fun estimateParkBusyness(
        spot: WalkingSpot,
        weather: WeatherSnapshot?,
        aqiScore: Int?,
        liveUsers: Int = 0
    ): ParkBusyness {
        val now = nowGeorgia()
        val hour = now.hour
        val isWeekend = now.dayOfWeek == DayOfWeek.SATURDAY || now.dayOfWeek == DayOfWeek.SUNDAY

        val basePopularity = when {
            spot.id.contains("lisi") || spot.id.contains("vake") || spot.id.contains("turtle") -> 10
            spot.id.contains("batumi") || spot.id.contains("mziuri") || spot.id.contains("rike") || spot.id.contains("mtatsminda") -> 8
            spot.elevationM >= 800 -> -8
            else -> 0
        }

        val timeBase = when (hour) {
            in 0..6 -> 12
            in 7..10 -> 36
            in 11..15 -> 49
            in 16..20 -> 72
            else -> 31
        }

        var pct = timeBase + basePopularity
        if (isWeekend && hour in 11..20) pct += 14

        val rainNow = (weather?.rainNext3hMm ?: 0.0) >= 1.5
        val tempC = weather?.temperatureC
        val wind = weather?.windKmh ?: 0.0
        val weatherNote = when {
            rainNow -> {
                pct -= 32
                "წვიმის გამო ნაკლები ხალხია"
            }
            tempC != null && tempC < 4.0 -> {
                pct -= 14
                "სიცივის გამო მშვიდი გარემოა"
            }
            wind >= 28.0 -> {
                pct -= 10
                "ქარის გამო დაბალი აქტივობაა"
            }
            tempC != null && tempC in 14.0..26.0 -> {
                pct += 8
                "სასიამოვნო ამინდი იზიდავს სტუმრებს"
            }
            else -> "სტაბილური ამინდი"
        }

        if (aqiScore != null && aqiScore < 45) pct -= 12
        if (liveUsers > 0) pct += (liveUsers * 3).coerceAtMost(15)

        val clamped = pct.coerceIn(8, 96)
        val level = when {
            clamped >= 68 -> CrowdLevel.BUSY
            clamped >= 38 -> CrowdLevel.MODERATE
            else -> CrowdLevel.QUIET
        }
        val shortLabel = when (level) {
            CrowdLevel.QUIET -> "მშვიდი"
            CrowdLevel.MODERATE -> "ზომიერი"
            CrowdLevel.BUSY -> "დატვირთული"
        }
        val timeNote = when {
            isWeekend && hour in 11..20 -> "შაბათ-კვირის აქტივობა"
            hour in 16..20 -> "საღამოს პიკი"
            hour in 7..10 -> "დილის ვარჯიშის საათი"
            hour in 11..15 -> "დღის საათები"
            else -> "მშვიდი საათები"
        }
        val detail = "$timeNote • $weatherNote"
        val peakHours = if (isWeekend) "პიკი: 13:00–19:30" else "პიკი: 17:00–20:00"

        return ParkBusyness(
            percent = clamped,
            level = level,
            shortBadgeKa = "${level.emoji} $clamped% • $shortLabel",
            detailKa = detail,
            peakHoursKa = peakHours
        )
    }
}

object EmojiHelper {
    fun aqiMoodEmoji(level: AqiLevel, isWalking: Boolean): String = when (level) {
        AqiLevel.GOOD -> if (isWalking) "🤩🌳" else "🤩🚲"
        AqiLevel.FAIR -> if (isWalking) "😊🚶" else "😊🌿"
        AqiLevel.MODERATE -> "😐🌫️"
        AqiLevel.POOR -> "😷⚠️"
        AqiLevel.VERY_POOR -> "🚨🏠"
        AqiLevel.NO_DATA -> "🛰️✨"
    }

    fun aqiTapReactionKa(level: AqiLevel): String = when (level) {
        AqiLevel.GOOD -> "სუპერ სუფთა ჰაერია! 🎉 ღრმად ჩაისუნთქე და გადი გარეთ! 🌿"
        AqiLevel.FAIR -> "მშვენიერი განწყობა და კარგი ჰაერია! 😊 სასიამოვნო გასვლა! ✨"
        AqiLevel.MODERATE -> "მშვიდი ტემპით და პარკებისკენ! 🌳 ცოტა ფრთხილად გამზირებზე 🚦"
        AqiLevel.POOR -> "დღეს სჯობს მოკლე გასვლა და მწვანე ზონა 😷🌿"
        AqiLevel.VERY_POOR -> "დღეს დასვენების დღეა შინ! 🏠☕ გაუფრთხილდი ფილტვებს!"
        AqiLevel.NO_DATA -> "სადგური მალე განაახლებს მონაცემებს 🛰️"
    }

    fun weatherEmoji(code: Int): String = when (code) {
        0 -> "☀️"
        1, 2 -> "⛅"
        3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55 -> "🌦️"
        61, 63, 65, 80, 81, 82 -> "🌧️"
        66, 67 -> "🌨️"
        71, 73, 75, 77, 85, 86 -> "❄️"
        95, 96, 99 -> "⛈️"
        else -> "🌤️"
    }
}
