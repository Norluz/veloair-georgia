package ge.veloair.app.alerts

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ge.veloair.app.MainActivity
import ge.veloair.app.R
import ge.veloair.app.data.AirGovApi
import ge.veloair.app.data.AirInterpolator
import ge.veloair.app.data.AlertPreferences
import ge.veloair.app.data.ChangeAlert
import ge.veloair.app.data.EmojiHelper
import ge.veloair.app.data.PollutantType
import ge.veloair.app.data.StationData
import ge.veloair.app.data.UsAqiCalculator
import ge.veloair.app.data.WeatherApi
import ge.veloair.app.data.nowGeorgia
import ge.veloair.app.widget.IhaeriWidgetProvider
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

object VeloNotificationHelper {

    const val CHANNEL_ID = "ihaeri_live_alerts_v2"
    const val MONITOR_CHANNEL_ID = "ihaeri_monitor_status"
    const val ACTION_BG_AIR_CHECK = "ge.veloair.app.ACTION_BG_AIR_CHECK"
    private const val WORK_NAME = "veloair_hourly_monitor"
    private const val BG_ALARM_REQ_CODE = 9007
    private const val BG_ALARM_INTERVAL_MS = 5L * 60L * 1000L // 5 minutes Doze-safe chain

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val alertChannel = NotificationChannel(
                CHANNEL_ID,
                "ჰაერისა და ტემპერატურის ცვლილებები",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "შეტყობინებები მხოლოდ ჰაერის ხარისხის ან ტემპერატურის ცვლილებისას."
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 220, 120, 220)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(false)
            }
            nm.createNotificationChannel(alertChannel)

            // Remove old permanent silent monitoring status channel if present
            runCatching { nm.deleteNotificationChannel(MONITOR_CHANNEL_ID) }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun openNotificationChannelSettings(context: Context) {
        ensureChannel(context)
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL_ID)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra("app_package", context.packageName)
                putExtra("app_uid", context.applicationInfo.uid)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun showSystemNotification(context: Context, alert: ChangeAlert) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val notifId = AlertPreferences.alertBucketFor(alert.id).hashCode()
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_veloair)
            .setContentTitle(alert.titleKa)
            .setContentText(alert.adviceKa.ifBlank { alert.messageKa })
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${alert.messageKa}\n\n${alert.adviceKa}")
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } else {
            true
        }
    }

    fun requestIgnoreBatteryOptimizations(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun scheduleNextBackgroundAlarm(context: Context) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(appCtx, BackgroundCheckReceiver::class.java).apply {
            action = ACTION_BG_AIR_CHECK
        }
        val pi = PendingIntent.getBroadcast(
            appCtx,
            BG_ALARM_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = SystemClock.elapsedRealtime() + BG_ALARM_INTERVAL_MS
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
            } else {
                am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
            }
        }
    }

    fun cancelBackgroundAlarm(context: Context) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(appCtx, BackgroundCheckReceiver::class.java).apply {
            action = ACTION_BG_AIR_CHECK
        }
        val pi = PendingIntent.getBroadcast(
            appCtx,
            BG_ALARM_REQ_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        runCatching { am.cancel(pi) }
        pi.cancel()
    }

    /**
     * Silent background monitoring combining a 5-min Doze-safe AlarmManager chain
     * with a 15-min WorkManager watchdog (KEEP policy so opening the app never resets it!).
     * Zero permanent status-bar notification.
     */
    fun schedulePeriodicChecks(context: Context) {
        val appCtx = context.applicationContext
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<AirWeatherCheckWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(appCtx).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
        scheduleNextBackgroundAlarm(appCtx)
    }

    fun cancelPeriodicChecks(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        cancelBackgroundAlarm(context)
    }

    suspend fun runSingleMonitorCheck(context: Context, playSound: Boolean): Pair<ChangeAlert?, StationData?> {
        val prefs = AlertPreferences(context)
        val settings = prefs.loadSettings()
        if (!settings.popupsEnabled) return null to null

        val (lat, lon) = prefs.getLastMonitoredCoords()
        val prevTemp = prefs.getLastTempC()
        val prevAqi = prefs.getLastAqiRank()
        val prevScore = prefs.getLastAirScore()
        val prevPm25 = prefs.getLastPm25()
        val prevWeatherCode = prefs.getLastWeatherCode()
        val lastCode = prefs.getLastStationCode()

        val stations = runCatching { AirGovApi().fetchAllStations48h() }.getOrDefault(emptyList())
        val station: StationData? = if (lastCode == "GPS" || lastCode == "EST") {
            val est = AirInterpolator.estimateForPoint(lat, lon, "ჩემი ლოკაცია", stations)
            if (est != null) {
                val lastUpdated = est.estimatedPollutants.values.mapNotNull { it.latestTimestamp }.maxOrNull()
                StationData(
                    id = -9999,
                    code = lastCode,
                    municipalityId = 0,
                    cityKa = "ჩემი ლოკაცია",
                    addressKa = "ჩემი ლოკაცია • ${est.nearestStationName}",
                    lat = lat,
                    lon = lon,
                    elevationM = null,
                    pollutants = est.estimatedPollutants,
                    overallLevel = est.overallLevel,
                    lastUpdated = lastUpdated,
                    cycling = est.cycling,
                    walking = est.walking
                )
            } else {
                stations.firstOrNull()
            }
        } else {
            stations.firstOrNull { it.code == lastCode }
                ?: stations.minByOrNull { AirInterpolator.haversineKm(lat, lon, it.lat, it.lon) }
                ?: stations.firstOrNull()
        }

        val weather = runCatching {
            WeatherApi.fetchWeather(station?.lat ?: lat, station?.lon ?: lon)
        }.getOrNull()

        val sameLocation = lastCode == null || station == null || station.code == lastCode
        val alerts = WeatherApi.detectAlerts(
            weather = weather,
            prevTempC = prevTemp,
            station = station,
            prevAqiRank = prevAqi,
            tempAlertsEnabled = settings.tempAlertsEnabled,
            airAlertsEnabled = settings.airAlertsEnabled,
            prevAirScore = prevScore,
            prevPm25 = prevPm25,
            sameLocation = sameLocation,
            prevWeatherCode = prevWeatherCode
        )

        val topAlert = alerts.firstOrNull { prefs.tryAcquireAlertSlot(it.id) }
        if (topAlert != null) {
            showSystemNotification(context, topAlert)
            if (playSound) {
                AlertSoundManager.play(context, settings.soundPreset)
            }
        }

        val pm25 = station?.pollutants?.get(PollutantType.PM25)?.latestValue
        val usAqiRes = station?.let {
            UsAqiCalculator.computeForStation(it, weather?.openMeteoUsAqi, weather?.openMeteoPm25)
        }
        prefs.saveSnapshot(
            tempC = weather?.temperatureC,
            aqiRank = station?.overallLevel?.rank,
            lat = station?.lat ?: lat,
            lon = station?.lon ?: lon,
            stationCode = station?.code ?: lastCode,
            airScore = usAqiRes?.aqi,
            pm25 = pm25,
            weatherCode = weather?.weatherCode
        )
        prefs.markBackgroundCheckNow()

        if (station != null && usAqiRes != null) {
            val tempPart = weather?.let {
                "${EmojiHelper.weatherEmoji(it.weatherCode)} ${String.format("%.0f", it.temperatureC)}°C"
            } ?: ""
            val pmPart = pm25?.let { "PM2.5: ${String.format("%.1f", it)}" } ?: usAqiRes.category.labelKa
            val timePart = nowGeorgia().format(DateTimeFormatter.ofPattern("HH:mm"))
            IhaeriWidgetProvider.saveWidgetSnapshot(
                context = context,
                cityKa = station.cityKa,
                score = usAqiRes.aqi,
                verdictKa = usAqiRes.category.labelKa,
                aqiLabelKa = "US AQI • ${usAqiRes.category.labelKa}",
                aqiColorArgb = usAqiRes.category.badgeBgHex.toInt(),
                metaKa = listOf(tempPart, pmPart, timePart).filter { it.isNotBlank() }.joinToString(" • "),
                emoji = EmojiHelper.aqiMoodEmoji(station.overallLevel, isWalking = false)
            )
            IhaeriWidgetProvider.updateAllWidgets(context)
        }

        return topAlert to station
    }
}

class AirWeatherCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        VeloNotificationHelper.runSingleMonitorCheck(applicationContext, playSound = true)
        val prefs = AlertPreferences(applicationContext)
        if (prefs.loadSettings().popupsEnabled && VeloNotificationHelper.hasNotificationPermission(applicationContext)) {
            // Self-healing watchdog: re-arm 5-min Doze-safe alarm chain
            VeloNotificationHelper.scheduleNextBackgroundAlarm(applicationContext)
        }
        return Result.success()
    }
}
