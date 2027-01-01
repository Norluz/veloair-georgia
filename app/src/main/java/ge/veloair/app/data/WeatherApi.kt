package ge.veloair.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class WeatherSnapshot(
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPct: Int,
    val windKmh: Double,
    val weatherCode: Int,
    val conditionKa: String,
    val tempDeltaNext3h: Double,
    val tempDeltaPast3h: Double,
    val rainNext3hMm: Double,
    val observedAtKa: String
)

enum class AlertSeverity { INFO, WARNING, CRITICAL }

data class ChangeAlert(
    val id: String,
    val titleKa: String,
    val messageKa: String,
    val adviceKa: String,
    val severity: AlertSeverity
)

object WeatherApi {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun fetchWeather(lat: Double, lon: Double): WeatherSnapshot? = withContext(Dispatchers.IO) {
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,weather_code" +
            "&hourly=temperature_2m,precipitation" +
            "&past_hours=6&forecast_hours=12" +
            "&timezone=Asia%2FTbilisi"

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "VeloAirGeorgia/1.4 (Android)")
            .build()

        runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string() ?: return@use null
                val json = JSONObject(body)
                val cur = json.optJSONObject("current") ?: return@use null

                val temp = cur.optDouble("temperature_2m", Double.NaN)
                if (temp.isNaN()) return@use null
                val feels = cur.optDouble("apparent_temperature", temp)
                val humidity = cur.optInt("relative_humidity_2m", 0)
                val wind = cur.optDouble("wind_speed_10m", 0.0)
                val code = cur.optInt("weather_code", 0)
                val timeStr = cur.optString("time", "")

                var deltaNext3h = 0.0
                var deltaPast3h = 0.0
                var rainNext3h = 0.0

                val hourly = json.optJSONObject("hourly")
                if (hourly != null) {
                    val times = hourly.optJSONArray("time")
                    val temps = hourly.optJSONArray("temperature_2m")
                    val precips = hourly.optJSONArray("precipitation")
                    if (times != null && temps != null) {
                        val nowHourPrefix = nowGeorgia().toLocalDateTime().toString().take(13)
                        var nowIdx = -1
                        for (i in 0 until times.length()) {
                            if (times.optString(i).startsWith(nowHourPrefix)) {
                                nowIdx = i
                                break
                            }
                        }
                        if (nowIdx < 0) nowIdx = (times.length() / 3).coerceAtLeast(0)

                        val pastIdx = (nowIdx - 3).coerceAtLeast(0)
                        val nextIdx = (nowIdx + 3).coerceAtMost(temps.length() - 1)
                        val pastT = temps.optDouble(pastIdx, temp)
                        val nextT = temps.optDouble(nextIdx, temp)
                        deltaPast3h = temp - pastT
                        deltaNext3h = nextT - temp

                        if (precips != null) {
                            for (i in nowIdx..nextIdx) {
                                rainNext3h += precips.optDouble(i, 0.0)
                            }
                        }
                    }
                }

                val observedKa = try {
                    LocalDateTime.parse(timeStr.take(16)).formatHourShort()
                } catch (_: Exception) {
                    nowGeorgia().toLocalDateTime().formatHourShort()
                }

                WeatherSnapshot(
                    temperatureC = temp,
                    feelsLikeC = feels,
                    humidityPct = humidity,
                    windKmh = wind,
                    weatherCode = code,
                    conditionKa = weatherCodeToKa(code),
                    tempDeltaNext3h = deltaNext3h,
                    tempDeltaPast3h = deltaPast3h,
                    rainNext3hMm = rainNext3h,
                    observedAtKa = observedKa
                )
            }
        }.getOrNull()
    }

    fun detectAlerts(
        weather: WeatherSnapshot?,
        prevTempC: Double?,
        station: StationData?,
        prevAqiRank: Int?,
        tempAlertsEnabled: Boolean,
        airAlertsEnabled: Boolean
    ): List<ChangeAlert> {
        val alerts = mutableListOf<ChangeAlert>()

        if (tempAlertsEnabled && weather != null) {
            // 1. Live temperature change since last check
            if (prevTempC != null && abs(weather.temperatureC - prevTempC) >= 2.0) {
                val diff = weather.temperatureC - prevTempC
                val isDrop = diff < 0
                alerts.add(
                    ChangeAlert(
                        id = "temp_live_${weather.temperatureC.toInt()}_${isDrop}",
                        titleKa = if (isDrop) "ტემპერატურა დაეცა (${String.format("%.1f", diff)}°C)"
                        else "ტემპერატურა გაიზარდა (+${String.format("%.1f", diff)}°C)",
                        messageKa = "ახლა ${String.format("%.1f", weather.temperatureC)}°C-ია (იგრძნობა ${String.format("%.1f", weather.feelsLikeC)}°C, ${weather.conditionKa}).",
                        adviceKa = if (isDrop) {
                            "ველოთი ან ფეხით გასვლისას ჩაიცვით ქარსაწინააღმდეგო ჟილეტი ან დამატებითი ფენა."
                        } else {
                            "აირჩიეთ მსუბუქი სუნთქვადი ტანსაცმელი და თან იქონიეთ წყალი."
                        },
                        severity = if (abs(diff) >= 4.0) AlertSeverity.CRITICAL else AlertSeverity.WARNING
                    )
                )
            } else if (abs(weather.tempDeltaNext3h) >= 3.0) {
                // 2. Upcoming 3-hour sharp temperature drop or rise
                val isDrop = weather.tempDeltaNext3h < 0
                alerts.add(
                    ChangeAlert(
                        id = "temp_forecast_${weather.tempDeltaNext3h.toInt()}",
                        titleKa = if (isDrop) {
                            "მოსალოდნელია ტემპერატურის ვარდნა (${String.format("%.1f", weather.tempDeltaNext3h)}°C)"
                        } else {
                            "მოსალოდნელია დათბობა (+${String.format("%.1f", weather.tempDeltaNext3h)}°C)"
                        },
                        messageKa = "მომდევნო 3 საათში ტემპერატურა შეიცვლება ${String.format("%.1f", weather.temperatureC)}°C-დან ${String.format("%.1f", weather.temperatureC + weather.tempDeltaNext3h)}°C-მდე.",
                        adviceKa = if (isDrop) {
                            "თუ საღამომდე რჩებით გარეთ ან აღმართზე მიდიხართ (მაგ: ლისი/კოჯორი), თბილი ქურთუკი წაიღეთ."
                        } else {
                            "გათვალისწინეთ დათბობა გასვლის დაგეგმვისას."
                        },
                        severity = AlertSeverity.WARNING
                    )
                )
            }

            // 3. Strong wind or upcoming rain alert for cyclists & walkers
            if (weather.windKmh >= 26.0) {
                alerts.add(
                    ChangeAlert(
                        id = "wind_${weather.windKmh.toInt()}",
                        titleKa = "ძლიერი ქარი (${weather.windKmh.toInt()} კმ/სთ)",
                        messageKa = "ქარის სიჩქარე მაღალია. ღია სივრცეებსა და ხიდებზე გვერდითი ქარი იგრძნობა.",
                        adviceKa = "ველოთი სიფრთხილით იმოძრავეთ დაშვებებზე; ფეხით სეირნობისას მოერიდეთ მტვრიან ადგილებს.",
                        severity = AlertSeverity.WARNING
                    )
                )
            } else if (weather.rainNext3hMm >= 1.0) {
                alerts.add(
                    ChangeAlert(
                        id = "rain_${weather.rainNext3hMm.toInt()}",
                        titleKa = "მოსალოდნელია ნალექი",
                        messageKa = "მომდევნო 3 საათში პროგნოზირებულია წვიმა (${String.format("%.1f", weather.rainNext3hMm)} მმ).",
                        adviceKa = "წაიღეთ საწვიმარი; სველი ასფალტი ველოსიპედისთვის სრიალაა — შეამცირეთ სიჩქარე მოსახვევებში.",
                        severity = AlertSeverity.INFO
                    )
                )
            }
        }

        if (airAlertsEnabled && station != null) {
            val curRank = station.overallLevel.rank
            if (prevAqiRank != null && prevAqiRank > 0 && curRank > 0 && curRank != prevAqiRank) {
                val worsened = curRank > prevAqiRank
                alerts.add(
                    ChangeAlert(
                        id = "aqi_change_${station.code}_$curRank",
                        titleKa = if (worsened) {
                            "ჰაერის ხარისხი გაუარესდა (${station.overallLevel.labelKa})"
                        } else {
                            "ჰაერის ხარისხი გაუმჯობესდა (${station.overallLevel.labelKa})"
                        },
                        messageKa = "${station.cityKa} • ${station.displayName()} — ველო-ქულა: ${station.cycling.score}/100, სეირნობა: ${station.walking.score}/100.",
                        adviceKa = if (worsened) station.cycling.routeAdviceKa else "კარგი დროა ველო-გასვლის ან ფეხით სეირნობისთვის!",
                        severity = if (worsened && curRank >= AqiLevel.POOR.rank) AlertSeverity.CRITICAL else AlertSeverity.INFO
                    )
                )
            } else if (curRank >= AqiLevel.POOR.rank) {
                alerts.add(
                    ChangeAlert(
                        id = "aqi_high_${station.code}_$curRank",
                        titleKa = "მაღალი დაბინძურება: ${station.overallLevel.labelKa}",
                        messageKa = "${station.displayName()} — ჰაერის დაბინძურება ჯანმრთელობისთვის არასასურველ დონეზეა.",
                        adviceKa = station.walking.areaAdviceKa,
                        severity = AlertSeverity.CRITICAL
                    )
                )
            }
        }

        return alerts
    }

    private fun weatherCodeToKa(code: Int): String = when (code) {
        0 -> "მოწმენდილი ცა"
        1, 2 -> "ნაწილობრივ ღრუბლიანი"
        3 -> "ღრუბლიანი"
        45, 48 -> "ნისლი"
        51, 53, 55 -> "ჟინჟღლი"
        61, 63, 65 -> "წვიმა"
        66, 67 -> "ყინულოვანი წვიმა"
        71, 73, 75, 77 -> "თოვლი"
        80, 81, 82 -> "თავსხმა წვიმა"
        85, 86 -> "თოვლის ნალექი"
        95, 96, 99 -> "ჭექა-ქუხილი"
        else -> "ცვალებადი ამინდი"
    }
}
