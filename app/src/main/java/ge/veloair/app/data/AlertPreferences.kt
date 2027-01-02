package ge.veloair.app.data

import android.content.Context
import ge.veloair.app.alerts.AlertSoundPreset

data class AlertSettings(
    val popupsEnabled: Boolean = true,
    val tempAlertsEnabled: Boolean = true,
    val airAlertsEnabled: Boolean = true,
    val backgroundMonitorEnabled: Boolean = false,
    val soundPreset: AlertSoundPreset = AlertSoundPreset.CRYSTAL_DROP
)

class AlertPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("veloair_alerts_v1", Context.MODE_PRIVATE)

    fun loadSettings(): AlertSettings = AlertSettings(
        popupsEnabled = prefs.getBoolean(KEY_POPUPS, true),
        tempAlertsEnabled = prefs.getBoolean(KEY_TEMP, true),
        airAlertsEnabled = prefs.getBoolean(KEY_AIR, true),
        backgroundMonitorEnabled = prefs.getBoolean(KEY_BG_MONITOR, false),
        soundPreset = AlertSoundPreset.fromId(prefs.getString(KEY_SOUND, AlertSoundPreset.CRYSTAL_DROP.id))
    )

    fun saveSettings(settings: AlertSettings) {
        prefs.edit()
            .putBoolean(KEY_POPUPS, settings.popupsEnabled)
            .putBoolean(KEY_TEMP, settings.tempAlertsEnabled)
            .putBoolean(KEY_AIR, settings.airAlertsEnabled)
            .putBoolean(KEY_BG_MONITOR, settings.backgroundMonitorEnabled)
            .putString(KEY_SOUND, settings.soundPreset.id)
            .apply()
    }

    fun getLastTempC(): Double? {
        if (!prefs.contains(KEY_LAST_TEMP)) return null
        return prefs.getFloat(KEY_LAST_TEMP, Float.NaN).toDouble().takeIf { !it.isNaN() }
    }

    fun getLastAqiRank(): Int? {
        if (!prefs.contains(KEY_LAST_AQI)) return null
        return prefs.getInt(KEY_LAST_AQI, -1).takeIf { it >= 0 }
    }

    fun getLastAirScore(): Int? {
        if (!prefs.contains(KEY_LAST_SCORE)) return null
        return prefs.getInt(KEY_LAST_SCORE, -1).takeIf { it > 0 }
    }

    fun getLastPm25(): Double? {
        if (!prefs.contains(KEY_LAST_PM25)) return null
        return prefs.getFloat(KEY_LAST_PM25, Float.NaN).toDouble().takeIf { it.isFinite() }
    }

    fun getLastMonitoredCoords(): Pair<Double, Double> {
        val lat = prefs.getFloat(KEY_LAST_LAT, 41.7151f).toDouble()
        val lon = prefs.getFloat(KEY_LAST_LON, 44.7871f).toDouble()
        return lat to lon
    }

    fun getLastStationCode(): String? = prefs.getString(KEY_LAST_STATION, null)

    fun getLastWeatherCode(): Int? {
        if (!prefs.contains(KEY_LAST_WEATHER_CODE)) return null
        return prefs.getInt(KEY_LAST_WEATHER_CODE, -1).takeIf { it >= 0 }
    }

    fun getLastBackgroundCheckMs(): Long = prefs.getLong(KEY_LAST_BG_CHECK_MS, 0L)

    fun markBackgroundCheckNow() {
        prefs.edit().putLong(KEY_LAST_BG_CHECK_MS, System.currentTimeMillis()).apply()
    }

    fun hasRequestedBatteryOpt(): Boolean = prefs.getBoolean(KEY_BATTERY_OPT_PROMPTED, false)

    fun markBatteryOptRequested() {
        prefs.edit().putBoolean(KEY_BATTERY_OPT_PROMPTED, true).apply()
    }

    fun wasUpdateVersionNotified(versionName: String): Boolean {
        return prefs.getString(KEY_LAST_NOTIFIED_UPDATE_VER, null) == versionName
    }

    fun markUpdateVersionNotified(versionName: String) {
        prefs.edit().putString(KEY_LAST_NOTIFIED_UPDATE_VER, versionName).apply()
    }

    fun shouldCheckUpdateInBackground(nowMs: Long = System.currentTimeMillis()): Boolean {
        val last = prefs.getLong(KEY_LAST_BG_UPDATE_CHECK_MS, 0L)
        return (nowMs - last) >= 10L * 60L * 1000L
    }

    fun markBackgroundUpdateChecked(nowMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_BG_UPDATE_CHECK_MS, nowMs).apply()
    }

    fun getSelectedCity(): String = prefs.getString(KEY_SELECTED_CITY, "თბილისი") ?: "თბილისი"

    fun saveSelectedCity(cityKa: String) {
        prefs.edit().putString(KEY_SELECTED_CITY, cityKa).apply()
    }

    fun isDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK_THEME, false)

    fun saveDarkTheme(isDark: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, isDark).apply()
    }

    fun saveSnapshot(
        tempC: Double?,
        aqiRank: Int?,
        lat: Double?,
        lon: Double?,
        stationCode: String?,
        airScore: Int? = null,
        pm25: Double? = null,
        weatherCode: Int? = null
    ) {
        val editor = prefs.edit()
        if (tempC != null) editor.putFloat(KEY_LAST_TEMP, tempC.toFloat())
        if (aqiRank != null && aqiRank > 0) editor.putInt(KEY_LAST_AQI, aqiRank)
        if (airScore != null && airScore > 0) editor.putInt(KEY_LAST_SCORE, airScore)
        if (pm25 != null && pm25.isFinite()) editor.putFloat(KEY_LAST_PM25, pm25.toFloat())
        if (weatherCode != null && weatherCode >= 0) editor.putInt(KEY_LAST_WEATHER_CODE, weatherCode)
        if (lat != null && lon != null) {
            editor.putFloat(KEY_LAST_LAT, lat.toFloat())
            editor.putFloat(KEY_LAST_LON, lon.toFloat())
        }
        if (!stationCode.isNullOrBlank()) editor.putString(KEY_LAST_STATION, stationCode)
        editor.apply()
    }

    fun wasAlertShownRecently(alertId: String): Boolean {
        val bucket = alertBucketFor(alertId)
        val lastId = prefs.getString("${KEY_BUCKET_ID_PREFIX}$bucket", null)
        val lastTime = prefs.getLong("${KEY_BUCKET_TS_PREFIX}$bucket", 0L)
        return shouldSuppressAlert(
            alertId = alertId,
            lastShownIdForBucket = lastId,
            lastShownAtMs = lastTime,
            nowMs = System.currentTimeMillis()
        )
    }

    fun markAlertShown(alertId: String) {
        val bucket = alertBucketFor(alertId)
        val now = System.currentTimeMillis()
        prefs.edit()
            .putString("${KEY_BUCKET_ID_PREFIX}$bucket", alertId)
            .putLong("${KEY_BUCKET_TS_PREFIX}$bucket", now)
            .putString(KEY_LAST_ALERT_ID, alertId)
            .putLong(KEY_LAST_ALERT_TS, now)
            .apply()
    }

    /**
     * Atomically checks per-category cooldown and reserves the alert slot so
     * foreground AirViewModel and background AirMonitorService never double-fire.
     */
    fun tryAcquireAlertSlot(alertId: String): Boolean {
        synchronized(ALERT_LOCK) {
            val bucket = alertBucketFor(alertId)
            val now = System.currentTimeMillis()
            val lastId = prefs.getString("${KEY_BUCKET_ID_PREFIX}$bucket", null)
            val lastTime = prefs.getLong("${KEY_BUCKET_TS_PREFIX}$bucket", 0L)
            if (shouldSuppressAlert(alertId, lastId, lastTime, now)) {
                return false
            }
            prefs.edit()
                .putString("${KEY_BUCKET_ID_PREFIX}$bucket", alertId)
                .putLong("${KEY_BUCKET_TS_PREFIX}$bucket", now)
                .putString(KEY_LAST_ALERT_ID, alertId)
                .putLong(KEY_LAST_ALERT_TS, now)
                .commit()
            return true
        }
    }

    companion object {
        private val ALERT_LOCK = Any()
        private const val KEY_POPUPS = "popups_enabled"
        private const val KEY_TEMP = "temp_alerts_enabled"
        private const val KEY_AIR = "air_alerts_enabled"
        private const val KEY_BG_MONITOR = "bg_monitor_enabled"
        private const val KEY_SOUND = "alert_sound_preset"
        private const val KEY_LAST_TEMP = "last_temp_c"
        private const val KEY_LAST_AQI = "last_aqi_rank"
        private const val KEY_LAST_SCORE = "last_air_score"
        private const val KEY_LAST_PM25 = "last_pm25"
        private const val KEY_LAST_LAT = "last_lat"
        private const val KEY_LAST_LON = "last_lon"
        private const val KEY_LAST_STATION = "last_station_code"
        private const val KEY_LAST_WEATHER_CODE = "last_weather_code"
        private const val KEY_LAST_BG_CHECK_MS = "last_bg_check_ms"
        private const val KEY_BATTERY_OPT_PROMPTED = "battery_opt_prompted"
        private const val KEY_LAST_NOTIFIED_UPDATE_VER = "last_notified_update_ver"
        private const val KEY_LAST_BG_UPDATE_CHECK_MS = "last_bg_update_check_ms"
        private const val KEY_LAST_ALERT_ID = "last_alert_id"
        private const val KEY_LAST_ALERT_TS = "last_alert_ts"
        private const val KEY_BUCKET_ID_PREFIX = "alert_id_"
        private const val KEY_BUCKET_TS_PREFIX = "alert_ts_"
        private const val KEY_SELECTED_CITY = "selected_city_ka"
        private const val KEY_DARK_THEME = "is_dark_theme"

        fun alertBucketFor(alertId: String): String = when {
            alertId.startsWith("temp_forecast_drop") -> "temp_forecast_drop"
            alertId.startsWith("temp_forecast_rise") -> "temp_forecast_rise"
            alertId.startsWith("temp_forecast_") -> "temp_forecast"
            alertId.startsWith("temp_live_") -> "temp_live"
            alertId.startsWith("wind_") -> "wind_high"
            alertId.startsWith("rain_") -> "rain_forecast"
            alertId.startsWith("weather_change_") -> "weather_change"
            alertId.startsWith("aqi_high_") -> "aqi_high"
            alertId.startsWith("aqi_change_") ||
                alertId.startsWith("aqi_score_") ||
                alertId.startsWith("pm25_change_") -> "air_change"
            else -> alertId
        }

        fun shouldSuppressAlert(
            alertId: String,
            lastShownIdForBucket: String?,
            lastShownAtMs: Long,
            nowMs: Long
        ): Boolean {
            if (lastShownAtMs <= 0L) return false
            val elapsedMs = (nowMs - lastShownAtMs).coerceAtLeast(0L)
            val bucket = alertBucketFor(alertId)
            val cooldownMs = when {
                bucket.startsWith("temp_forecast") -> 4L * 60L * 60L * 1000L // 4 hours
                bucket == "wind_high" || bucket == "rain_forecast" || bucket == "weather_change" -> 3L * 60L * 60L * 1000L // 3 hours
                bucket == "aqi_high" -> 2L * 60L * 60L * 1000L // 2 hours
                bucket == "temp_live" -> 60L * 60L * 1000L // 60 minutes
                bucket == "air_change" -> {
                    if (lastShownIdForBucket == alertId) 60L * 60L * 1000L // 60 min for unchanged score
                    else 5L * 60L * 1000L // 5 min anti-jitter guard for genuine change
                }
                else -> 30L * 60L * 1000L // 30 minutes default
            }
            return elapsedMs < cooldownMs
        }
    }
}
