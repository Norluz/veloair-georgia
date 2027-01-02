package ge.veloair.app.alerts

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import ge.veloair.app.data.AlertPreferences
import ge.veloair.app.data.AlertSeverity
import ge.veloair.app.data.ChangeAlert
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class BackgroundCheckReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appCtx = context.applicationContext
        val action = intent?.action ?: return
        val prefs = AlertPreferences(appCtx)
        val settings = prefs.loadSettings()

        if (action == VeloNotificationHelper.ACTION_TEST_BG_POPUP) {
            val testAlert = ChangeAlert(
                id = "bg_test_${System.currentTimeMillis()}",
                titleKa = "🧪 ფონური Popup მუშაობს! ✅",
                messageKa = "შეტყობინებები დახურულ აპლიკაციაზეც წარმატებით მოდის.",
                adviceKa = "ახლა ჰაერის, ტემპერატურის, ამინდის ან ახალი ვერსიის ცვლილებაზე Popup ავტომატურად ამოვარდება!",
                severity = AlertSeverity.INFO,
                emoji = "🧪"
            )
            VeloNotificationHelper.showSystemNotification(appCtx, testAlert)
            AlertSoundManager.play(appCtx, settings.soundPreset)
            return
        }

        if (!settings.popupsEnabled || !VeloNotificationHelper.hasNotificationPermission(appCtx)) {
            VeloNotificationHelper.cancelBackgroundAlarm(appCtx)
            return
        }

        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                VeloNotificationHelper.schedulePeriodicChecks(appCtx)
            }
            VeloNotificationHelper.ACTION_BG_AIR_CHECK -> {
                // Re-arm the next Doze-safe 5-minute alarm immediately so the chain never breaks
                VeloNotificationHelper.scheduleNextBackgroundAlarm(appCtx)

                val pending = goAsync()
                val pm = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
                val wakeLock = runCatching {
                    pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ihaeri:BgAirCheck")?.apply {
                        acquire(25_000L)
                    }
                }.getOrNull()

                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val res = withTimeoutOrNull(8_500L) {
                            runCatching {
                                VeloNotificationHelper.runSingleMonitorCheck(appCtx, playSound = true)
                            }.getOrNull()
                        }
                        if (res == null) {
                            // Slow network fallback: offload to expedited WorkManager immediately
                            val fallback = OneTimeWorkRequestBuilder<AirWeatherCheckWorker>()
                                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                                .setConstraints(
                                    Constraints.Builder()
                                        .setRequiredNetworkType(NetworkType.CONNECTED)
                                        .build()
                                )
                                .build()
                            WorkManager.getInstance(appCtx).enqueue(fallback)
                        }
                    } finally {
                        if (wakeLock?.isHeld == true) {
                            runCatching { wakeLock.release() }
                        }
                        pending.finish()
                    }
                }
            }
        }
    }
}
