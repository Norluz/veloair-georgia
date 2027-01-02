package ge.veloair.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.abs

data class HourlyForecastItem(
    val hourLabel: String,
    val tempC: Double,
    val rainProbPct: Int,
    val windKmh: Double,
    val weatherCode: Int,
    val conditionKa: String,
    val humidityPct: Int = 0,
    val windDirDeg: Int = 0,
    val usAqi: Int? = null
)

data class DailyForecastItem(
    val dayLabelKa: String,
    val minTempC: Double,
    val maxTempC: Double,
    val rainProbPct: Int,
    val maxWindKmh: Double,
    val conditionKa: String,
    val weatherCode: Int = 0,
    val usAqi: Int? = null
)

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
    val observedAtKa: String,
    val hourlyNext12: List<HourlyForecastItem> = emptyList(),
    val dailyNext5: List<DailyForecastItem> = emptyList(),
    val windDirDeg: Int = 0,
    val openMeteoUsAqi: Int? = null,
    val openMeteoPm25: Double? = null
) {
    fun syncedWeatherAirAdviceKa(aqiLevel: AqiLevel): String {
        val nextRainProb = hourlyNext12.take(4).maxOfOrNull { it.rainProbPct } ?: 0
        return when {
            nextRainProb >= 55 || rainNext3hMm >= 0.8 ->
                "მოსალოდნელია წვიმა ($nextRainProb%) — ნალექი გაასუფთავებს ჰაერს მტვრისგან, თუმცა სველი ასფალტი სრიალაა ველოსიპედისთვის."
            windKmh >= 22.0 ->
                "ძლიერი ქარი (${windKmh.toInt()} კმ/სთ) ფანტავს გამონაბოლქვს და ასუფთავებს ჰაერს, თუმცა ველოთი გვერდით/საპირისპირო ქარს მიაქციეთ ყურადღება."
            windKmh < 6.0 && temperatureC < 7.0 && aqiLevel.rank >= AqiLevel.MODERATE.rank ->
                "უყარო და ცივი ამინდია — დაბინძურება დაბლობში გროვდება. სჯობს მაღლობზე (მაგ: ლისი ან მთაწმინდა) ასვლა."
            temperatureC >= 25.0 && weatherCode <= 1 ->
                "მზიანი და თბილი ამინდია — შუადღეს ოზონი (O₃) იმატებს; სუფთა ჰაერისთვის საუკეთესოა დილა ან საღამო."
            aqiLevel == AqiLevel.GOOD || aqiLevel == AqiLevel.FAIR ->
                "ამინდიც (${conditionKa}) და ჰაერის ხარისხიც (${aqiLevel.labelKa}) სრულ ჰარმონიაშია — მშვენიერი დროა გასვლისთვის!"
            else ->
                "ამინდი: $conditionKa (${String.format("%.1f", temperatureC)}°C), ჰაერი: ${aqiLevel.labelKa}. დაგეგმეთ გასვლა ტემპერატურისა და ქარის გათვალისწინებით."
        }
    }
}

enum class AlertSeverity { INFO, WARNING, CRITICAL }

data class AirPopupSpec(
    val emoji: String,
    val categoryKa: String,
    val recommendationKa: String,
    val severity: AlertSeverity
)

data class ChangeAlert(
    val id: String,
    val titleKa: String,
    val messageKa: String,
    val adviceKa: String,
    val severity: AlertSeverity,
    val score: Int? = null,
    val prevScore: Int? = null,
    val emoji: String = "🌿"
)

object WeatherApi {

    fun usAqiAlertSpec(usAqi: Int): AirPopupSpec = when {
        usAqi <= 50 -> AirPopupSpec(
            emoji = "🌿",
            categoryKa = "კარგი",
            recommendationKa = "ჰაერი სუფთაა — იდეალურია ველოსიპედით გასვლისა და სეირნობისთვის!",
            severity = AlertSeverity.INFO
        )
        usAqi <= 100 -> AirPopupSpec(
            emoji = "🌤️",
            categoryKa = "საშუალო",
            recommendationKa = "ნორმალური ჰაერია; მგრძნობიარე ადამიანებმა შეამცირონ ხანგრძლივი ინტენსიური დატვირთვა.",
            severity = AlertSeverity.INFO
        )
        usAqi <= 150 -> AirPopupSpec(
            emoji = "⚠️",
            categoryKa = "მგრძნობიარეთათვის ცუდი",
            recommendationKa = "მოერიდეთ გადატვირთულ გამზირებს, აირჩიეთ პარკები ან მშვიდი ტემპი.",
            severity = AlertSeverity.WARNING
        )
        usAqi <= 200 -> AirPopupSpec(
            emoji = "😷",
            categoryKa = "არაჯანსაღი",
            recommendationKa = "შეზღუდეთ გარეთ ვარჯიში და დახურეთ ფანჯრები; აუცილებლობისას გამოიყენეთ ნიღაბი.",
            severity = AlertSeverity.WARNING
        )
        else -> AirPopupSpec(
            emoji = "🚨",
            categoryKa = "ძალიან არაჯანსაღი",
            recommendationKa = "დარჩით შენობაში, დახურეთ ფანჯრები და ჩართეთ ჰაერის გამწმენდი.",
            severity = AlertSeverity.CRITICAL
        )
    }

    fun airCategorySpec(score: Int, level: AqiLevel): AirPopupSpec = when {
        level == AqiLevel.VERY_POOR || score in 1..24 -> AirPopupSpec(
            emoji = "🚨🏠",
            categoryKa = "უვარგისი ჰაერი!",
            recommendationKa = "დარჩით შენობაში 🏠 ჩართეთ გამწმენდი და გადადეთ გარეთ გასვლა ⚠️",
            severity = AlertSeverity.CRITICAL
        )
        level == AqiLevel.POOR || score in 25..44 -> AirPopupSpec(
            emoji = "🌫️😷",
            categoryKa = "დაბინძურებული ჰაერი",
            recommendationKa = "დახურეთ ფანჯრები 🔒 შეამცირეთ გარეთ ყოფნა, გამოიყენეთ FFP2 ნიღაბი 😷",
            severity = AlertSeverity.CRITICAL
        )
        level == AqiLevel.MODERATE || score in 45..64 -> AirPopupSpec(
            emoji = "🌤️😐",
            categoryKa = "ნორმალური ჰაერი",
            recommendationKa = "მშვიდი ტემპით ისეირნეთ პარკებში 🌳 მოერიდეთ საცობიან გამზირებს 🚦",
            severity = AlertSeverity.WARNING
        )
        score >= 80 -> AirPopupSpec(
            emoji = "🤩🌿",
            categoryKa = "ძალიან კარგი ჰაერი",
            recommendationKa = "იდეალურია ველოსა და სეირნობისთვის 🚴🚶 გააღეთ ფანჯრები 🪟",
            severity = AlertSeverity.INFO
        )
        else -> AirPopupSpec(
            emoji = "😊🌿",
            categoryKa = "კარგი ჰაერი",
            recommendationKa = "კარგი დროა ფეხით სეირნობისა და ველო-გასვლისთვის 🚶🚲",
            severity = AlertSeverity.INFO
        )
    }

    suspend fun fetchWeather(lat: Double, lon: Double): WeatherSnapshot? = withContext(Dispatchers.IO) {
        if (!SafeHttpClient.isValidGeoCoord(lat, lon)) return@withContext null
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,wind_direction_10m,weather_code" +
            "&hourly=temperature_2m,relative_humidity_2m,precipitation,precipitation_probability,wind_speed_10m,wind_direction_10m,weather_code" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max" +
            "&past_hours=6&forecast_days=7" +
            "&timezone=Asia%2FTbilisi"

        // Fetch Open-Meteo Air Quality forecast (US AQI + PM2.5) for hourly & daily IQAir pills
        val aqUrl = "https://air-quality-api.open-meteo.com/v1/air-quality" +
            "?latitude=$lat&longitude=$lon" +
            "&current=us_aqi,pm2_5" +
            "&hourly=us_aqi,pm2_5" +
            "&forecast_days=5" +
            "&timezone=Asia%2FTbilisi"

        val aqData = runCatching {
            val aqBody = SafeHttpClient.executeBoundedGet(aqUrl, "ihaeri/4.0 (Android)")
            val aqJson = JSONObject(aqBody)
            val aqCur = aqJson.optJSONObject("current")
            val curUsAqi = aqCur?.optDouble("us_aqi", Double.NaN)?.takeIf { it.isFinite() }?.toInt()
            val curPm25 = aqCur?.optDouble("pm2_5", Double.NaN)?.takeIf { it.isFinite() }
            val byHourAqi = LinkedHashMap<String, Int>()
            val byDayAqi = LinkedHashMap<String, MutableList<Int>>()
            val aqHourly = aqJson.optJSONObject("hourly")
            val aqTimes = aqHourly?.optJSONArray("time")
            val aqVals = aqHourly?.optJSONArray("us_aqi")
            if (aqTimes != null && aqVals != null) {
                for (i in 0 until minOf(aqTimes.length(), aqVals.length())) {
                    val t = aqTimes.optString(i, "")
                    val v = aqVals.optDouble(i, Double.NaN)
                    if (t.length >= 13 && v.isFinite() && v >= 0.0) {
                        val aqiInt = v.toInt().coerceIn(0, 500)
                        byHourAqi[t.take(13)] = aqiInt
                        byDayAqi.getOrPut(t.take(10)) { mutableListOf() }.add(aqiInt)
                    }
                }
            }
            Triple(Pair(curUsAqi, curPm25), byHourAqi, byDayAqi)
        }.getOrNull()

        val curOmAqi = aqData?.first?.first
        val curOmPm25 = aqData?.first?.second
        val hourlyAqiMap = aqData?.second.orEmpty()
        val dailyAqiMap = aqData?.third.orEmpty()

        runCatching {
            val body = SafeHttpClient.executeBoundedGet(url, "ihaeri/4.0 (Android)")
            val json = JSONObject(body)
            val cur = json.optJSONObject("current") ?: return@runCatching null

            val temp = cur.optDouble("temperature_2m", Double.NaN)
            if (!temp.isFinite()) return@runCatching null
            val feels = cur.optDouble("apparent_temperature", temp)
            val humidity = cur.optInt("relative_humidity_2m", 0)
            val wind = cur.optDouble("wind_speed_10m", 0.0)
            val windDir = cur.optInt("wind_direction_10m", 0)
            val code = cur.optInt("weather_code", 0)
            val timeStr = cur.optString("time", "")

            var deltaNext3h = 0.0
            var deltaPast3h = 0.0
            var rainNext3h = 0.0
            val hourlyList = mutableListOf<HourlyForecastItem>()

            val hourly = json.optJSONObject("hourly")
            if (hourly != null) {
                val times = hourly.optJSONArray("time")
                val temps = hourly.optJSONArray("temperature_2m")
                val hums = hourly.optJSONArray("relative_humidity_2m")
                val precips = hourly.optJSONArray("precipitation")
                val probs = hourly.optJSONArray("precipitation_probability")
                val winds = hourly.optJSONArray("wind_speed_10m")
                val windDirs = hourly.optJSONArray("wind_direction_10m")
                val codes = hourly.optJSONArray("weather_code")

                if (times != null && temps != null) {
                    val nowHourPrefix = nowGeorgia().toLocalDateTime().toString().take(13)
                    var nowIdx = -1
                    for (i in 0 until times.length()) {
                        if (times.optString(i).startsWith(nowHourPrefix)) {
                            nowIdx = i
                            break
                        }
                    }
                    if (nowIdx < 0) nowIdx = 6.coerceAtMost((temps.length() - 1).coerceAtLeast(0))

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

                    val endHour = (nowIdx + 23).coerceAtMost(temps.length() - 1)
                    for (i in nowIdx..endHour) {
                        val tStr = times.optString(i, "")
                        val hLabel = if (i == nowIdx) "ახლა" else tStr.substringAfter("T", "").take(5)
                        val hTemp = temps.optDouble(i, temp)
                        val hHum = hums?.optInt(i, humidity) ?: humidity
                        val hProb = probs?.optInt(i, 0) ?: 0
                        val hWind = winds?.optDouble(i, wind) ?: wind
                        val hWindDir = windDirs?.optInt(i, windDir) ?: windDir
                        val hCode = codes?.optInt(i, code) ?: code
                        val hAqi = if (tStr.length >= 13) hourlyAqiMap[tStr.take(13)] else null
                        hourlyList.add(
                            HourlyForecastItem(
                                hourLabel = hLabel,
                                tempC = hTemp,
                                rainProbPct = hProb,
                                windKmh = hWind,
                                weatherCode = hCode,
                                conditionKa = weatherCodeToKa(hCode),
                                humidityPct = hHum,
                                windDirDeg = hWindDir,
                                usAqi = hAqi
                            )
                        )
                    }
                }
            }

            val dailyList = mutableListOf<DailyForecastItem>()
            val daily = json.optJSONObject("daily")
            var lastKnownDailyAqi = curOmAqi
            if (daily != null) {
                val dTimes = daily.optJSONArray("time")
                val dMax = daily.optJSONArray("temperature_2m_max")
                val dMin = daily.optJSONArray("temperature_2m_min")
                val dProb = daily.optJSONArray("precipitation_probability_max")
                val dWind = daily.optJSONArray("wind_speed_10m_max")
                val dCode = daily.optJSONArray("weather_code")
                if (dTimes != null && dMax != null && dMin != null) {
                    val count = minOf(dTimes.length(), 7)
                    for (i in 0 until count) {
                        val dateStr = dTimes.optString(i, "")
                        val dayLabel = formatDayLabelKa(dateStr, i)
                        val wCode = dCode?.optInt(i, 0) ?: 0
                        val vals = if (dateStr.length >= 10) dailyAqiMap[dateStr.take(10)] else null
                        val avgAqi = vals?.takeIf { it.isNotEmpty() }?.average()?.toInt()
                        if (avgAqi != null) lastKnownDailyAqi = avgAqi
                        dailyList.add(
                            DailyForecastItem(
                                dayLabelKa = dayLabel,
                                minTempC = dMin.optDouble(i, temp),
                                maxTempC = dMax.optDouble(i, temp),
                                rainProbPct = dProb?.optInt(i, 0) ?: 0,
                                maxWindKmh = dWind?.optDouble(i, 0.0) ?: 0.0,
                                conditionKa = weatherCodeToKa(wCode),
                                weatherCode = wCode,
                                usAqi = avgAqi ?: lastKnownDailyAqi
                            )
                        )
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
                observedAtKa = observedKa,
                hourlyNext12 = hourlyList,
                dailyNext5 = dailyList,
                windDirDeg = windDir,
                openMeteoUsAqi = curOmAqi,
                openMeteoPm25 = curOmPm25
            )
        }.getOrNull()
    }

    fun detectAlerts(
        weather: WeatherSnapshot?,
        prevTempC: Double?,
        station: StationData?,
        prevAqiRank: Int?,
        tempAlertsEnabled: Boolean,
        airAlertsEnabled: Boolean,
        prevAirScore: Int? = null,
        prevPm25: Double? = null,
        sameLocation: Boolean = true
    ): List<ChangeAlert> {
        val alerts = mutableListOf<ChangeAlert>()

        if (tempAlertsEnabled && weather != null) {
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
            val usAqiRes = UsAqiCalculator.computeForStation(
                station = station,
                fallbackOpenMeteoAqi = weather?.openMeteoUsAqi,
                fallbackOpenMeteoPm25 = weather?.openMeteoPm25
            )
            val curAqi = usAqiRes.aqi
            val curRank = station.overallLevel.rank
            val curPm25 = station.pollutants[PollutantType.PM25]?.latestValue
            val spec = usAqiAlertSpec(curAqi)
            val pmNote = curPm25?.let { " • PM2.5: ${String.format("%.1f", it)} მკგ/მ³" } ?: ""
            val hasPrev = prevAirScore != null && prevAirScore > 0 && prevAirScore != curAqi

            if (sameLocation && prevAqiRank != null && prevAqiRank > 0 && curRank > 0 && curRank != prevAqiRank) {
                val deltaStr = if (hasPrev) " ($prevAirScore → $curAqi)" else ""
                alerts.add(
                    ChangeAlert(
                        id = "aqi_change_${station.code}_${curRank}_$curAqi",
                        titleKa = "${spec.emoji} $curAqi US AQI • ${usAqiRes.category.labelKa}$deltaStr",
                        messageKa = "${station.displayName()}$pmNote",
                        adviceKa = spec.recommendationKa,
                        severity = spec.severity,
                        score = curAqi,
                        prevScore = prevAirScore,
                        emoji = spec.emoji
                    )
                )
            } else if (sameLocation && hasPrev) {
                alerts.add(
                    ChangeAlert(
                        id = "aqi_score_${station.code}_$curAqi",
                        titleKa = "${spec.emoji} $curAqi US AQI • ${usAqiRes.category.labelKa} ($prevAirScore → $curAqi)",
                        messageKa = "${station.displayName()}$pmNote",
                        adviceKa = spec.recommendationKa,
                        severity = spec.severity,
                        score = curAqi,
                        prevScore = prevAirScore,
                        emoji = spec.emoji
                    )
                )
            } else if (sameLocation && prevPm25 != null && curPm25 != null && abs(curPm25 - prevPm25) >= 2.0) {
                val rose = curPm25 > prevPm25
                val pmEmoji = if (rose) "🌫️" else "✨"
                alerts.add(
                    ChangeAlert(
                        id = "pm25_change_${station.code}_${curPm25.toInt()}_$curAqi",
                        titleKa = "$pmEmoji PM2.5: ${String.format("%.1f", prevPm25)} → ${String.format("%.1f", curPm25)} ($curAqi US AQI)",
                        messageKa = "${station.displayName()} • ${usAqiRes.category.labelKa}",
                        adviceKa = spec.recommendationKa,
                        severity = if (rose) AlertSeverity.WARNING else AlertSeverity.INFO,
                        score = curAqi,
                        prevScore = prevAirScore,
                        emoji = spec.emoji
                    )
                )
            } else if (curAqi >= 101) {
                alerts.add(
                    ChangeAlert(
                        id = "aqi_high_${station.code}_$curAqi",
                        titleKa = "${spec.emoji} $curAqi US AQI • ${usAqiRes.category.labelKa}",
                        messageKa = "${station.displayName()}$pmNote",
                        adviceKa = spec.recommendationKa,
                        severity = spec.severity,
                        score = curAqi,
                        prevScore = prevAirScore,
                        emoji = spec.emoji
                    )
                )
            }
        }

        return alerts
    }

    private fun formatDayLabelKa(dateStr: String, index: Int): String {
        if (index == 0) return "დღეს"
        if (index == 1) return "ხვალ"
        return try {
            val d = LocalDate.parse(dateStr.take(10))
            when (d.dayOfWeek) {
                DayOfWeek.MONDAY -> "ორშაბათი"
                DayOfWeek.TUESDAY -> "სამშაბათი"
                DayOfWeek.WEDNESDAY -> "ოთხშაბათი"
                DayOfWeek.THURSDAY -> "ხუთშაბათი"
                DayOfWeek.FRIDAY -> "პარასკევი"
                DayOfWeek.SATURDAY -> "შაბათი"
                DayOfWeek.SUNDAY -> "კვირა"
            }
        } catch (_: Exception) {
            dateStr
        }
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
