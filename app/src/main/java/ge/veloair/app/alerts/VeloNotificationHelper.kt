package ge.veloair.app.alerts

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
import ge.veloair.app.data.AlertPreferences
import ge.veloair.app.data.ChangeAlert
import ge.veloair.app.data.WeatherApi
import java.util.concurrent.TimeUnit

object VeloNotificationHelper {

    const val CHANNEL_ID = "veloair_changes_channel"
    private const val WORK_NAME = "veloair_hourly_monitor"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "ტემპერატურისა და ჰაერის ცვლილებები",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "შეტყობინებები ტემპერატურის მკვეთრი ვარდნის/მატების, ქარის, წვიმისა და ჰაერის ხარისხის ცვლილებისას."
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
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

    fun showSystemNotification(context: Context, alert: ChangeAlert) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.id.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_veloair)
            .setContentTitle(alert.titleKa)
            .setContentText(alert.messageKa)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${alert.messageKa}\n\n${alert.adviceKa}")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(alert.id.hashCode(), notification)
        }
    }

    /**
     * Battery-friendly periodic background monitoring using Google's recommended WorkManager API.
     */
    fun schedulePeriodicChecks(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<AirWeatherCheckWorker>(1, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}

class AirWeatherCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = AlertPreferences(applicationContext)
        val settings = prefs.loadSettings()
        if (!settings.popupsEnabled) return Result.success()

        val (lat, lon) = prefs.getLastMonitoredCoords()
        val prevTemp = prefs.getLastTempC()
        val prevAqi = prefs.getLastAqiRank()
        val lastCode = prefs.getLastStationCode()

        val weather = runCatching { WeatherApi.fetchWeather(lat, lon) }.getOrNull()
        val stations = runCatching { AirGovApi().fetchAllStations48h() }.getOrDefault(emptyList())
        val station = stations.firstOrNull { it.code == lastCode } ?: stations.firstOrNull()

        val alerts = WeatherApi.detectAlerts(
            weather = weather,
            prevTempC = prevTemp,
            station = station,
            prevAqiRank = prevAqi,
            tempAlertsEnabled = settings.tempAlertsEnabled,
            airAlertsEnabled = settings.airAlertsEnabled
        )

        val topAlert = alerts.firstOrNull { !prefs.wasAlertShownRecently(it.id) }
        if (topAlert != null) {
            VeloNotificationHelper.showSystemNotification(applicationContext, topAlert)
            prefs.markAlertShown(topAlert.id)
        }

        prefs.saveSnapshot(
            tempC = weather?.temperatureC,
            aqiRank = station?.overallLevel?.rank,
            lat = station?.lat ?: lat,
            lon = station?.lon ?: lon,
            stationCode = station?.code ?: lastCode
        )

        return Result.success()
    }
}
