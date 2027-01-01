package ge.veloair.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import ge.veloair.app.MainActivity
import ge.veloair.app.R
import ge.veloair.app.data.AirGovApi
import ge.veloair.app.data.AlertPreferences
import ge.veloair.app.data.EmojiHelper
import ge.veloair.app.data.GeorgianCities
import ge.veloair.app.data.PollutantType
import ge.veloair.app.data.WeatherApi
import ge.veloair.app.data.nowGeorgia
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

class IhaeriWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            renderCached(context, appWidgetManager, id)
        }
        refreshFromNetwork(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_REFRESH) {
            refreshFromNetwork(context)
        }
    }

    private fun refreshFromNetwork(context: Context) {
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastRefreshMs < REFRESH_COOLDOWN_MS) return
        lastRefreshMs = nowMs

        val pendingResult = goAsync()
        widgetScope.launch {
            try {
                val prefs = AlertPreferences(context)
                val city = prefs.getSelectedCity()
                val stations = runCatching { AirGovApi().fetchAllStations48h() }.getOrDefault(emptyList())
                val pool = if (city == "ყველა") stations else stations.filter { it.cityKa == city }
                val st = pool.maxByOrNull { it.cycling.score }
                    ?: GeorgianCities.findByName(city)?.let { GeorgianCities.buildSyntheticStationForCity(it, stations) }
                    ?: stations.firstOrNull()

                if (st != null) {
                    val weather = runCatching { WeatherApi.fetchWeather(st.lat, st.lon) }.getOrNull()
                    val pm25 = st.pollutants[PollutantType.PM25]?.latestValue
                    val tempPart = weather?.let {
                        "${EmojiHelper.weatherEmoji(it.weatherCode)} ${String.format("%.0f", it.temperatureC)}°C"
                    } ?: ""
                    val pmPart = pm25?.let { "PM2.5: ${String.format("%.1f", it)}" } ?: st.overallLevel.shortKa
                    val timePart = nowGeorgia().format(DateTimeFormatter.ofPattern("HH:mm"))
                    val meta = listOf(tempPart, pmPart, timePart).filter { it.isNotBlank() }.joinToString(" • ")

                    saveWidgetSnapshot(
                        context = context,
                        cityKa = st.cityKa,
                        score = st.cycling.score,
                        verdictKa = st.cycling.verdictKa,
                        aqiLabelKa = st.overallLevel.shortKa,
                        aqiColorArgb = st.overallLevel.color.toArgb(),
                        metaKa = meta,
                        emoji = EmojiHelper.aqiMoodEmoji(st.overallLevel, isWalking = false)
                    )
                    updateAllWidgets(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val ACTION_WIDGET_REFRESH = "ge.veloair.app.ACTION_WIDGET_REFRESH"
        private const val PREFS_WIDGET = "ihaeri_widget_cache"
        private const val REFRESH_COOLDOWN_MS = 15_000L
        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        @Volatile
        private var lastRefreshMs = 0L

        fun saveWidgetSnapshot(
            context: Context,
            cityKa: String,
            score: Int,
            verdictKa: String,
            aqiLabelKa: String,
            aqiColorArgb: Int,
            metaKa: String,
            emoji: String
        ) {
            context.getSharedPreferences(PREFS_WIDGET, Context.MODE_PRIVATE)
                .edit()
                .putString("city", cityKa)
                .putInt("score", score)
                .putString("verdict", verdictKa)
                .putString("aqi_label", aqiLabelKa)
                .putInt("aqi_color", aqiColorArgb)
                .putString("meta", metaKa)
                .putString("emoji", emoji)
                .apply()
        }

        fun updateAllWidgets(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val comp = ComponentName(context, IhaeriWidgetProvider::class.java)
            val ids = mgr.getAppWidgetIds(comp)
            for (id in ids) {
                renderCached(context, mgr, id)
            }
        }

        private fun renderCached(context: Context, mgr: AppWidgetManager, widgetId: Int) {
            val prefs = context.getSharedPreferences(PREFS_WIDGET, Context.MODE_PRIVATE)
            val city = prefs.getString("city", "თბილისი") ?: "თბილისი"
            val score = prefs.getInt("score", 0)
            val verdict = prefs.getString("verdict", "გახსენით ihaeri განახლებისთვის") ?: ""
            val aqiLabel = prefs.getString("aqi_label", "ihaeri") ?: "ihaeri"
            val aqiColor = prefs.getInt("aqi_color", 0xFF35EEE6.toInt())
            val meta = prefs.getString("meta", "ihaeri • თბილისის დრო") ?: ""
            val emoji = prefs.getString("emoji", "🚲") ?: "🚲"

            val views = RemoteViews(context.packageName, R.layout.widget_ihaeri)
            views.setTextViewText(R.id.widget_city, "🚲 ihaeri • $city")
            views.setTextViewText(R.id.widget_aqi_pill, aqiLabel)
            views.setTextColor(R.id.widget_aqi_pill, aqiColor)
            views.setTextViewText(R.id.widget_score, if (score > 0) "$score" else "--")
            views.setTextColor(R.id.widget_score, aqiColor)
            views.setTextViewText(R.id.widget_verdict, verdict)
            views.setTextViewText(R.id.widget_meta, meta)
            views.setTextViewText(R.id.widget_emoji, emoji)

            // Tap widget to open ihaeri
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPi)

            // Tap ↻ to refresh live data directly on the widget
            val refreshIntent = Intent(context, IhaeriWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_REFRESH
            }
            val refreshPi = PendingIntent.getBroadcast(
                context,
                1,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh, refreshPi)

            mgr.updateAppWidget(widgetId, views)
        }
    }
}
