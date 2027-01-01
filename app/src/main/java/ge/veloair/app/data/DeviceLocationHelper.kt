package ge.veloair.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

object DeviceLocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(context: Context): Pair<Double, Double>? {
        if (!hasLocationPermission(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

        // 1. Check recent last-known location across providers for instant response
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var bestLast: Location? = null
        for (p in providers) {
            val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
            if (bestLast == null || loc.time > bestLast.time) {
                bestLast = loc
            }
        }
        if (bestLast != null && (System.currentTimeMillis() - bestLast.time) < 15 * 60 * 1000L) {
            return bestLast.latitude to bestLast.longitude
        }

        // 2. Request fresh single location fix (modern API 30+ on Android 11+, legacy fallback below)
        val activeProvider = when {
            runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
                LocationManager.NETWORK_PROVIDER
            runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
                LocationManager.GPS_PROVIDER
            else -> null
        }

        if (activeProvider != null) {
            val fresh = withTimeoutOrNull(6000L) {
                suspendCancellableCoroutine<Pair<Double, Double>?> { cont ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val signal = CancellationSignal()
                        cont.invokeOnCancellation { signal.cancel() }
                        try {
                            lm.getCurrentLocation(
                                activeProvider,
                                signal,
                                ContextCompat.getMainExecutor(context)
                            ) { location ->
                                if (cont.isActive) {
                                    cont.resume(location?.let { it.latitude to it.longitude })
                                }
                            }
                        } catch (_: Exception) {
                            if (cont.isActive) cont.resume(null)
                        }
                    } else {
                        val listener = object : LocationListener {
                            override fun onLocationChanged(location: Location) {
                                runCatching { lm.removeUpdates(this) }
                                if (cont.isActive) cont.resume(location.latitude to location.longitude)
                            }
                        }
                        try {
                            @Suppress("DEPRECATION")
                            lm.requestSingleUpdate(activeProvider, listener, Looper.getMainLooper())
                            cont.invokeOnCancellation {
                                runCatching { lm.removeUpdates(listener) }
                            }
                        } catch (_: Exception) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
            }
            if (fresh != null) return fresh
        }

        return bestLast?.let { it.latitude to it.longitude }
    }
}
