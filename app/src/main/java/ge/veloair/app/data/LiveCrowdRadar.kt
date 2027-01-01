package ge.veloair.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URI
import java.time.DayOfWeek
import java.util.UUID

enum class CrowdLevel(
    val emoji: String,
    val labelKa: String,
    val colorHex: Long
) {
    QUIET("🟢", "მშვიდი", 0xFF35EEE6),
    MODERATE("🟡", "ზომიერი ხალხმრავლობა", 0xFFF0E641),
    BUSY("🔴", "ხალხმრავალი / დატვირთული", 0xFFFA504F)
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
    val isFirebaseLive: Boolean
)

object LiveCrowdRadar {

    private const val PREFS_NAME = "ihaeri_crowd_v1"
    private const val KEY_ANON_ID = "anon_device_id"
    private const val KEY_FIREBASE_URL = "firebase_rtdb_url"
    private const val PRESENCE_TTL_MS = 20L * 60L * 1000L // 20 minutes

    fun getOrCreateAnonId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_ANON_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = "u_" + UUID.randomUUID().toString().replace("-", "").take(12)
        prefs.edit().putString(KEY_ANON_ID, created).apply()
        return created
    }

    fun getFirebaseDbUrl(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_FIREBASE_URL, "")?.trim().orEmpty()
    }

    fun saveFirebaseDbUrl(context: Context, rawUrl: String): Boolean {
        val cleaned = rawUrl.trim().trimEnd('/')
        if (cleaned.isEmpty()) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().remove(KEY_FIREBASE_URL).apply()
            return true
        }
        if (!isValidFirebaseRtdbUrl(cleaned)) return false
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_FIREBASE_URL, cleaned).apply()
        return true
    }

    fun isValidFirebaseRtdbUrl(url: String): Boolean {
        return runCatching {
            val uri = URI(url)
            val host = uri.host?.lowercase().orEmpty()
            uri.scheme.equals("https", ignoreCase = true) &&
                (host.endsWith(".firebaseio.com") || host.endsWith(".firebasedatabase.app"))
        }.getOrDefault(false)
    }

    suspend fun publishPresence(
        context: Context,
        activity: LiveUserActivity,
        cityKa: String,
        lat: Double,
        lon: Double
    ): Boolean = withContext(Dispatchers.IO) {
        val baseUrl = getFirebaseDbUrl(context)
        if (!isValidFirebaseRtdbUrl(baseUrl) || !SafeHttpClient.isValidGeoCoord(lat, lon)) {
            return@withContext false
        }
        val anonId = getOrCreateAnonId(context)
        val url = "$baseUrl/presence/$anonId.json"

        runCatching {
            if (activity == LiveUserActivity.NONE) {
                val delReq = Request.Builder()
                    .url(url)
                    .delete()
                    .header("User-Agent", "ihaeri/2.0 (Android)")
                    .build()
                SafeHttpClient.apiClient.newCall(delReq).execute().use { it.isSuccessful }
            } else {
                val payload = JSONObject().apply {
                    put("activity", activity.code)
                    put("city", SafeHttpClient.sanitizeInput(cityKa, 40))
                    // Round coordinates to ~300m grid for strict user privacy!
                    put("lat", Math.round(lat * 300.0) / 300.0)
                    put("lon", Math.round(lon * 300.0) / 300.0)
                    put("ts", System.currentTimeMillis())
                }.toString()

                val putReq = Request.Builder()
                    .url(url)
                    .put(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .header("User-Agent", "ihaeri/2.0 (Android)")
                    .build()
                SafeHttpClient.apiClient.newCall(putReq).execute().use { it.isSuccessful }
            }
        }.getOrDefault(false)
    }

    suspend fun fetchLiveCountsForCity(
        context: Context,
        cityKa: String,
        station: StationData?,
        weather: WeatherSnapshot?,
        localActivity: LiveUserActivity
    ): LiveCrowdSummary = withContext(Dispatchers.IO) {
        val baseUrl = getFirebaseDbUrl(context)
        var liveCyclists = 0
        var liveWalkers = 0
        var firebaseConnected = false

        if (isValidFirebaseRtdbUrl(baseUrl)) {
            val nowMs = System.currentTimeMillis()
            runCatching {
                val body = SafeHttpClient.executeBoundedGet(
                    url = "$baseUrl/presence.json",
                    userAgent = "ihaeri/2.0 (Android)"
                )
                if (body.trim() != "null" && body.trim().startsWith("{")) {
                    val root = JSONObject(body)
                    val keys = root.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val item = root.optJSONObject(k) ?: continue
                        val ts = item.optLong("ts", 0L)
                        if (nowMs - ts > PRESENCE_TTL_MS) continue
                        val c = item.optString("city", "")
                        if (cityKa == "ყველა" || cityKa == "ჩემი ლოკაცია" || c.equals(cityKa, ignoreCase = true)) {
                            when (item.optString("activity", "")) {
                                "cycling" -> liveCyclists++
                                "walking" -> liveWalkers++
                            }
                        }
                    }
                    firebaseConnected = true
                } else if (body.trim() == "null") {
                    firebaseConnected = true
                }
            }
        }

        if (!firebaseConnected) {
            if (localActivity == LiveUserActivity.CYCLING) liveCyclists += 1
            if (localActivity == LiveUserActivity.WALKING) liveWalkers += 1
        }

        val estimatedLevel = estimateUrbanBusyness(station, weather, liveCyclists + liveWalkers)
        val desc = if (firebaseConnected) {
            "⚡ Firebase ლაივ: $liveCyclists ველოსიპედისტი 🚲 • $liveWalkers ფეხით 🚶 ($cityKa)"
        } else {
            val hour = nowGeorgia().hour
            val timeNote = when (hour) {
                in 8..10 -> "დილის პიკის საათი"
                in 17..20 -> "საღამოს სეირნობისა და მოძრაობის პიკი"
                in 12..16 -> "დღის აქტიური მონაკვეთი"
                else -> "მშვიდი საათები"
            }
            "${estimatedLevel.labelKa} ($timeNote • NO₂ და ამინდის მიხედვით)"
        }

        LiveCrowdSummary(
            activeCyclists = liveCyclists,
            activeWalkers = liveWalkers,
            level = estimatedLevel,
            descriptionKa = desc,
            isFirebaseLive = firebaseConnected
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
