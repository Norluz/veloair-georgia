package ge.veloair.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class AirGovApi {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val queryFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:00:00")

    suspend fun fetchAllStations48h(): List<StationData> = withContext(Dispatchers.IO) {
        val now = nowGeorgia()
        val from = now.minusHours(48)
        val url = "https://air.gov.ge/api/get_data_1hour/" +
            "?from_date_time=${from.format(queryFmt)}" +
            "&to_date_time=${now.format(queryFmt)}" +
            "&station_code=all" +
            "&municipality_id=all" +
            "&substance=all" +
            "&last_data=false" +
            "&chart=false" +
            "&format=json"

        val body = executeGet(url)
        val stations = parseStationsJson(body)
        if (stations.isNotEmpty()) {
            return@withContext stations
        }

        // Fallback to last_data=true if 48h window returned empty
        val fallbackUrl = "https://air.gov.ge/api/get_data_1hour/" +
            "?from_date_time=${now.minusHours(24).format(queryFmt)}" +
            "&to_date_time=${now.format(queryFmt)}" +
            "&station_code=all" +
            "&municipality_id=all" +
            "&substance=all" +
            "&last_data=true" +
            "&chart=false" +
            "&format=json"
        parseStationsJson(executeGet(fallbackUrl))
    }

    suspend fun fetchStation30DayChart(stationCode: String): Map<PollutantType, List<HourlyPoint>> =
        withContext(Dispatchers.IO) {
            val now = nowGeorgia()
            val from = now.minusDays(30)
            val encodedCode = URLEncoder.encode(stationCode, "UTF-8")
            val url = "https://air.gov.ge/api/get_data_1hour/" +
                "?from_date_time=${from.format(queryFmt)}" +
                "&to_date_time=${now.format(queryFmt)}" +
                "&station_code=$encodedCode" +
                "&municipality_id=all" +
                "&substance=all" +
                "&last_data=false" +
                "&chart=true" +
                "&format=json"

            val body = executeGet(url)
            val stations = parseStationsJson(body)
            val station = stations.firstOrNull() ?: return@withContext emptyMap()
            station.pollutants.mapValues { it.value.hourlySeries }
        }

    suspend fun fetchStation365Pie(stationCode: String): PieSummary365? =
        withContext(Dispatchers.IO) {
            val encodedCode = URLEncoder.encode(stationCode, "UTF-8")
            val url = "https://air.gov.ge/api/get_pie_chart_data/" +
                "?st_code=$encodedCode&days=365&substance_name=all"
            val body = executeGet(url)
            val obj = JSONObject(body)
            PieSummary365(
                good = obj.optInt("good", 0),
                fair = obj.optInt("fair", 0),
                moderate = obj.optInt("moderate", 0),
                poor = obj.optInt("poor", 0),
                veryPoor = obj.optInt("very_poor", 0),
                noData = obj.optInt("no_data", 0)
            )
        }

    private fun executeGet(url: String): String {
        return SafeHttpClient.executeBoundedGet(
            url = url,
            userAgent = "ihaeri/1.9 (Android; air.gov.ge client)"
        )
    }

    private fun parseStationsJson(raw: String): List<StationData> {
        val arr = JSONArray(raw)
        val result = mutableListOf<StationData>()
        val maxStations = minOf(arr.length(), 500)

        for (i in 0 until maxStations) {
            val obj = arr.optJSONObject(i) ?: continue
            val code = obj.optString("code", "").trim().take(32)
            if (code.isBlank()) continue

            val id = obj.optInt("id", i)
            val municipalityId = obj.optInt("municipality_id", 0)
            val lat = obj.optDouble("lat", Double.NaN)
            val lon = obj.optDouble("long", Double.NaN)
            if (!SafeHttpClient.isValidGeoCoord(lat, lon)) continue

            val elevRaw = obj.optString("elev", "").trim()
            val elev = elevRaw.toDoubleOrNull()?.toInt()

            val settlementRaw = obj.optString("settlement", "").trim()
            val addressKaRaw = obj.optString("address", "").trim()
            val addressEnRaw = obj.optString("address_en", "").trim()

            val cityKa = resolveCityKa(code, settlementRaw, addressKaRaw, addressEnRaw, municipalityId)
            val addressKa = resolveReadableAddressKa(code, cityKa, addressKaRaw, addressEnRaw)

            val equipArr = obj.optJSONArray("stationequipment_set") ?: JSONArray()
            val pollutants = LinkedHashMap<PollutantType, PollutantReading>()

            for (j in 0 until equipArr.length()) {
                val eq = equipArr.optJSONObject(j) ?: continue
                val subObj = eq.optJSONObject("substance") ?: continue
                val subName = subObj.optString("name", "")
                val pType = PollutantType.fromApiName(subName) ?: continue

                val dataArr = eq.optJSONArray("data1hour_set") ?: JSONArray()
                val points = mutableListOf<HourlyPoint>()
                val maxPoints = minOf(dataArr.length(), 2000)
                for (k in 0 until maxPoints) {
                    val dp = dataArr.optJSONObject(k) ?: continue
                    if (dp.isNull("value")) continue
                    val value = dp.optDouble("value", Double.NaN)
                    if (!value.isFinite() || value < 0.0 || value > 100_000.0) continue
                    val dtStr = dp.optString("date_time", "")
                    val dt = parseGeorgiaDateTime(dtStr) ?: continue
                    points.add(HourlyPoint(dt, value))
                }
                points.sortBy { it.timestamp }
                val latest = points.lastOrNull()
                val level = pType.evaluateLevel(latest?.value)

                pollutants[pType] = PollutantReading(
                    type = pType,
                    latestValue = latest?.value,
                    latestTimestamp = latest?.timestamp,
                    level = level,
                    hourlySeries = points
                )
            }

            val overallLevel = pollutants.values
                .filter { it.level != AqiLevel.NO_DATA }
                .maxByOrNull { it.level.rank }?.level ?: AqiLevel.NO_DATA

            val lastUpdated = pollutants.values
                .mapNotNull { it.latestTimestamp }
                .maxOrNull()

            val cycling = CyclingAdvisor.assess(pollutants)
            val walking = WalkingAdvisor.assess(pollutants, cycling.bestWindowKa)

            result.add(
                StationData(
                    id = id,
                    code = code,
                    municipalityId = municipalityId,
                    cityKa = cityKa,
                    addressKa = addressKa,
                    lat = lat,
                    lon = lon,
                    elevationM = elev,
                    pollutants = pollutants,
                    overallLevel = overallLevel,
                    lastUpdated = lastUpdated,
                    cycling = cycling,
                    walking = walking
                )
            )
        }

        return result.sortedByDescending { it.cycling.score }
    }

    private fun parseGeorgiaDateTime(raw: String): LocalDateTime? {
        val s = raw.trim()
        if (s.isBlank() || s == "null") return null
        return try {
            // Try offset date time first (e.g. 2027-01-01T16:00:00+04:00 or Z)
            if (s.endsWith("Z") || s.contains("+") || (s.length > 19 && s[19] == '-')) {
                OffsetDateTime.parse(s).atZoneSameInstant(GEORGIA_ZONE).toLocalDateTime()
            } else {
                LocalDateTime.parse(s.replace(" ", "T").take(19))
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveCityKa(
        code: String,
        settlement: String,
        addressKa: String,
        addressEn: String,
        municipalityId: Int
    ): String {
        val codeUp = code.uppercase()
        if (codeUp in setOf("TSRT", "KZBG", "VRKT", "ORN01", "VERE") || codeUp.startsWith("TB") || municipalityId == 51) {
            return "თბილისი"
        }

        val cleanedSettlement = settlement
            .replace("ქ.", "")
            .replace("ქალაქი", "")
            .replace("დაბა", "")
            .replace("სოფ.", "")
            .trim()

        val combined = "$cleanedSettlement $addressKa $addressEn".lowercase()
        return when {
            combined.contains("თბილის") || combined.contains("tbilisi") ||
                combined.contains("წერეთლ") || combined.contains("ყაზბეგ") ||
                combined.contains("ვარკეთილ") || combined.contains("გელოვან") ||
                combined.contains("კოსტავა") -> "თბილისი"
            combined.contains("ბათუმ") || combined.contains("batumi") -> "ბათუმი"
            combined.contains("ქუთაის") || combined.contains("kutaisi") -> "ქუთაისი"
            combined.contains("რუსთავ") || combined.contains("rustavi") -> "რუსთავი"
            combined.contains("გორ") || combined.contains("gori") -> "გორი"
            combined.contains("ზესტაფონ") || combined.contains("zestafoni") -> "ზესტაფონი"
            combined.contains("ახალციხ") || combined.contains("akhaltsikhe") -> "ახალციხე"
            combined.contains("თელავ") || combined.contains("telavi") -> "თელავი"
            combined.contains("ფოთ") || combined.contains("poti") -> "ფოთი"
            combined.contains("ზუგდიდ") || combined.contains("zugdidi") -> "ზუგდიდი"
            combined.contains("მესტი") || combined.contains("mestia") -> "მესტია"
            combined.contains("ოზურგეთ") || combined.contains("ozurgeti") -> "ოზურგეთი"
            combined.contains("გარდაბან") || combined.contains("gardabani") -> "გარდაბანი"
            combined.contains("კასპ") || combined.contains("kaspi") -> "კასპი"
            combined.contains("მცხეთ") || combined.contains("mtskheta") -> "მცხეთა"
            combined.contains("აბასთუმან") || combined.contains("abastumani") -> "აბასთუმანი"
            cleanedSettlement.isNotBlank() && cleanedSettlement != "null" -> cleanedSettlement
            else -> "საქართველო"
        }
    }

    private fun resolveReadableAddressKa(
        code: String,
        cityKa: String,
        addressKa: String,
        addressEn: String
    ): String {
        val knownTbilisi = when (code.uppercase()) {
            "TSRT" -> "წერეთლის გამზ. №105 (დიდუბე)"
            "KZBG" -> "ყაზბეგის გამზ. • გოძიაშვილის ბაღი (საბურთალო)"
            "VRKT" -> "ვარკეთილი 3, IIIა მ/რ"
            "ORN01" -> "მარშალ გელოვანის გამზ. №34 (დიღომი)"
            "VERE" -> "მ. კოსტავას ქ. №31 (ვერა)"
            else -> null
        }
        if (knownTbilisi != null) return knownTbilisi
        return when {
            addressKa.isNotBlank() && addressKa != "null" -> addressKa
            addressEn.isNotBlank() && addressEn != "null" -> addressEn
            else -> "$cityKa ($code)"
        }
    }
}
