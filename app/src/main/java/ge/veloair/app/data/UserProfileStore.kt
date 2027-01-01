package ge.veloair.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.format.DateTimeFormatter

enum class SensitivityProfile(val labelKa: String, val descKa: String) {
    STANDARD("სტანდარტული", "ზოგადი რეკომენდაციები ჯანმრთელი ზრდასრულისთვის"),
    SENSITIVE("მგრძნობიარე", "ასთმა, ალერგია, გულ-სისხლძარღვთა მგრძნობელობა ან ბავშვთან ერთად სეირნობა")
}

enum class PreferredActivity(val labelKa: String) {
    BOTH("ველო და სეირნობა"),
    CYCLING("მხოლოდ ველოსიპედი"),
    WALKING("მხოლოდ ფეხით სეირნობა")
}

data class ActivityLogEntry(
    val id: Long,
    val typeKa: String,
    val cityKa: String,
    val score: Int,
    val tempC: Double?,
    val timestampKa: String
)

data class UserProfile(
    val isSignedIn: Boolean = false,
    val name: String = "",
    val email: String = "",
    val sensitivity: SensitivityProfile = SensitivityProfile.STANDARD,
    val preferredActivity: PreferredActivity = PreferredActivity.BOTH,
    val favoriteStationCodes: Set<String> = emptySet(),
    val activityLogs: List<ActivityLogEntry> = emptyList()
)

class UserProfileStore(context: Context) {

    private val prefs = context.getSharedPreferences("ihaeri_profile_v1", Context.MODE_PRIVATE)

    fun load(): UserProfile {
        val signedIn = prefs.getBoolean(KEY_SIGNED_IN, false)
        val name = prefs.getString(KEY_NAME, "") ?: ""
        val email = prefs.getString(KEY_EMAIL, "") ?: ""
        val sens = runCatching {
            SensitivityProfile.valueOf(prefs.getString(KEY_SENSITIVITY, SensitivityProfile.STANDARD.name)!!)
        }.getOrDefault(SensitivityProfile.STANDARD)
        val act = runCatching {
            PreferredActivity.valueOf(prefs.getString(KEY_ACTIVITY, PreferredActivity.BOTH.name)!!)
        }.getOrDefault(PreferredActivity.BOTH)
        val favs = prefs.getStringSet(KEY_FAVS, emptySet())?.toSet() ?: emptySet()
        val logs = parseLogs(prefs.getString(KEY_LOGS, "[]") ?: "[]")

        return UserProfile(
            isSignedIn = signedIn,
            name = name,
            email = email,
            sensitivity = sens,
            preferredActivity = act,
            favoriteStationCodes = favs,
            activityLogs = logs
        )
    }

    fun signIn(name: String, email: String): UserProfile {
        val cleanName = SafeHttpClient.sanitizeInput(name, 60)
        val cleanEmail = SafeHttpClient.sanitizeInput(email, 100)
        prefs.edit()
            .putBoolean(KEY_SIGNED_IN, true)
            .putString(KEY_NAME, cleanName)
            .putString(KEY_EMAIL, cleanEmail)
            .apply()
        return load()
    }

    fun signOut(): UserProfile {
        prefs.edit()
            .putBoolean(KEY_SIGNED_IN, false)
            .apply()
        return load()
    }

    fun updatePreferences(sensitivity: SensitivityProfile, activity: PreferredActivity): UserProfile {
        prefs.edit()
            .putString(KEY_SENSITIVITY, sensitivity.name)
            .putString(KEY_ACTIVITY, activity.name)
            .apply()
        return load()
    }

    fun toggleFavoriteStation(code: String): UserProfile {
        val current = load().favoriteStationCodes.toMutableSet()
        if (current.contains(code)) current.remove(code) else current.add(code)
        prefs.edit().putStringSet(KEY_FAVS, current).apply()
        return load()
    }

    fun addActivityLog(typeKa: String, cityKa: String, score: Int, tempC: Double?): UserProfile {
        val current = load().activityLogs.toMutableList()
        val cleanTemp = tempC?.takeIf { it.isFinite() }
        val entry = ActivityLogEntry(
            id = System.currentTimeMillis(),
            typeKa = SafeHttpClient.sanitizeInput(typeKa, 40).ifBlank { "გასვლა" },
            cityKa = SafeHttpClient.sanitizeInput(cityKa, 40).ifBlank { "თბილისი" },
            score = score.coerceIn(0, 100),
            tempC = cleanTemp,
            timestampKa = nowGeorgia().format(DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm"))
        )
        current.add(0, entry)
        val trimmed = current.take(30)
        prefs.edit().putString(KEY_LOGS, serializeLogs(trimmed)).apply()
        return load()
    }

    private fun parseLogs(raw: String): List<ActivityLogEntry> {
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<ActivityLogEntry>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val temp = if (o.has("tempC") && !o.isNull("tempC")) o.optDouble("tempC") else null
                list.add(
                    ActivityLogEntry(
                        id = o.optLong("id", i.toLong()),
                        typeKa = o.optString("typeKa", "გასვლა"),
                        cityKa = o.optString("cityKa", "თბილისი"),
                        score = o.optInt("score", 0),
                        tempC = temp,
                        timestampKa = o.optString("timestampKa", "")
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    private fun serializeLogs(logs: List<ActivityLogEntry>): String {
        val arr = JSONArray()
        for (l in logs) {
            val o = JSONObject()
            o.put("id", l.id)
            o.put("typeKa", l.typeKa)
            o.put("cityKa", l.cityKa)
            o.put("score", l.score)
            if (l.tempC != null) o.put("tempC", l.tempC)
            o.put("timestampKa", l.timestampKa)
            arr.put(o)
        }
        return arr.toString()
    }

    companion object {
        private const val KEY_SIGNED_IN = "signed_in"
        private const val KEY_NAME = "name"
        private const val KEY_EMAIL = "email"
        private const val KEY_SENSITIVITY = "sensitivity"
        private const val KEY_ACTIVITY = "preferred_activity"
        private const val KEY_FAVS = "favorite_stations"
        private const val KEY_LOGS = "activity_logs"
    }
}
