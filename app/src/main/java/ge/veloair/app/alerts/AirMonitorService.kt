package ge.veloair.app.alerts

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import ge.veloair.app.MainActivity
import ge.veloair.app.R
import ge.veloair.app.data.ChangeAlert
import ge.veloair.app.data.nowGeorgia
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

class AirMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        VeloNotificationHelper.ensureChannel(applicationContext)
        val initialNotif = buildStatusNotification("ihaeri მუშაობს ფონში • ველოდებით შემოწმებას...")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, initialNotif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, initialNotif)
        }
        _isRunning.value = true

        if (monitorJob?.isActive != true) {
            monitorJob = serviceScope.launch {
                val timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss")
                while (isActive) {
                    val (alert, station) = runCatching {
                        VeloNotificationHelper.runSingleMonitorCheck(applicationContext, playSound = true)
                    }.getOrDefault(null to null)

                    val checkedAt = nowGeorgia().format(timeFmt)
                    _lastCheckKa.value = checkedAt
                    if (alert != null) {
                        _latestAlert.value = alert
                    }

                    val statusText = if (station != null) {
                        val usAqiRes = ge.veloair.app.data.UsAqiCalculator.computeForStation(station)
                        val spec = ge.veloair.app.data.WeatherApi.usAqiAlertSpec(usAqiRes.aqi)
                        "${spec.emoji} ${usAqiRes.aqi} US AQI (${usAqiRes.category.labelKa}) • $checkedAt"
                    } else {
                        "მონიტორინგი აქტიურია • შემოწმდა $checkedAt"
                    }
                    updateStatusNotification(statusText)
                    delay(CHECK_INTERVAL_MS)
                }
            }
        }

        return START_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        // Android 15 (API 35) foreground dataSync limit compliance; 15-min WorkManager continues monitoring.
        stopSelf()
    }

    override fun onDestroy() {
        _isRunning.value = false
        monitorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun buildStatusNotification(text: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            901,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, VeloNotificationHelper.MONITOR_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_veloair)
            .setContentTitle("ihaeri • ცოცხალი ჰაერის მონიტორინგი")
            .setContentText(text)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pi)
            .build()
    }

    private fun updateStatusNotification(text: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { nm.notify(NOTIF_ID, buildStatusNotification(text)) }
    }

    companion object {
        private const val NOTIF_ID = 9001
        private const val CHECK_INTERVAL_MS = 60_000L // Every 1 minute continuous check
        private const val ACTION_STOP = "ge.veloair.app.ACTION_STOP_MONITOR"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _lastCheckKa = MutableStateFlow("")
        val lastCheckKa: StateFlow<String> = _lastCheckKa.asStateFlow()

        private val _latestAlert = MutableStateFlow<ChangeAlert?>(null)
        val latestAlert: StateFlow<ChangeAlert?> = _latestAlert.asStateFlow()

        fun start(context: Context) {
            if (!VeloNotificationHelper.hasNotificationPermission(context)) return
            runCatching {
                val intent = Intent(context.applicationContext, AirMonitorService::class.java)
                ContextCompat.startForegroundService(context.applicationContext, intent)
            }
        }

        fun cancelStatusNotification(context: Context) {
            runCatching {
                val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(NOTIF_ID)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.applicationContext.stopService(Intent(context.applicationContext, AirMonitorService::class.java))
            }
            cancelStatusNotification(context)
            _isRunning.value = false
        }
    }
}
