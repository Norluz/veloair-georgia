package ge.veloair.app

import ge.veloair.app.alerts.AlertSoundPreset
import ge.veloair.app.data.AirInterpolator
import ge.veloair.app.data.AppUpdater
import ge.veloair.app.data.AqiLevel
import ge.veloair.app.data.BusStopService
import ge.veloair.app.data.CrowdLevel
import ge.veloair.app.data.CyclingAdvisor
import ge.veloair.app.data.EmojiHelper
import ge.veloair.app.data.GeorgianWalkingSpots
import ge.veloair.app.data.HourlyPoint
import ge.veloair.app.data.LegalComplianceInfo
import ge.veloair.app.data.LiveCrowdRadar
import ge.veloair.app.data.MapObjectsService
import ge.veloair.app.data.PoiCategory
import ge.veloair.app.data.PollutantReading
import ge.veloair.app.data.PollutantType
import ge.veloair.app.data.RouteNavigator
import ge.veloair.app.data.SafeHttpClient
import ge.veloair.app.data.StationData
import ge.veloair.app.data.StationaryTracker
import ge.veloair.app.data.TrafficSignalPoint
import ge.veloair.app.data.UsAqiCalculator
import ge.veloair.app.data.UsAqiCategory
import ge.veloair.app.data.UserContextAdvisor
import ge.veloair.app.data.UserContextMode
import ge.veloair.app.data.WalkingAdvisor
import ge.veloair.app.data.WeatherApi
import ge.veloair.app.data.WeatherSnapshot
import ge.veloair.app.ui.components.AtmosphereMode
import ge.veloair.app.ui.components.resolveLiveAtmosphere
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class SecurityAndResilienceTest {

    @Test
    fun updaterBlocksUntrustedAndHttpUrls() {
        assertTrue(SafeHttpClient.isTrustedGithubUrl("https://github.com/Norluz/veloair-georgia/releases/download/v1.9.1/ihaeri.apk"))
        assertTrue(SafeHttpClient.isTrustedGithubUrl("https://objects.githubusercontent.com/github-production-release-asset/file.apk"))
        assertTrue(SafeHttpClient.isTrustedGithubUrl("https://release-assets.githubusercontent.com/file.apk"))

        // Downgrade & spoofed domains MUST be rejected
        assertFalse(SafeHttpClient.isTrustedGithubUrl("http://github.com/Norluz/veloair-georgia/file.apk"))
        assertFalse(SafeHttpClient.isTrustedGithubUrl("https://github.com.evil.example/file.apk"))
        assertFalse(SafeHttpClient.isTrustedGithubUrl("https://evil-githubusercontent.com/file.apk"))
        assertFalse(SafeHttpClient.isTrustedGithubUrl("javascript:alert(1)"))
        assertFalse(SafeHttpClient.isTrustedGithubUrl(""))
    }

    @Test
    fun geoCoordinatesRejectOutOfBoundsAndNaN() {
        assertTrue(SafeHttpClient.isValidGeoCoord(41.7151, 44.7871))
        assertFalse(SafeHttpClient.isValidGeoCoord(91.0, 44.7))
        assertFalse(SafeHttpClient.isValidGeoCoord(-89.0, 44.7))
        assertFalse(SafeHttpClient.isValidGeoCoord(41.7, 181.0))
        assertFalse(SafeHttpClient.isValidGeoCoord(Double.NaN, 44.7))
        assertFalse(SafeHttpClient.isValidGeoCoord(Double.POSITIVE_INFINITY, 44.7))
    }

    @Test
    fun pollutantEvaluationHandlesFuzzedExtremeValues() {
        assertEquals(AqiLevel.NO_DATA, PollutantType.PM25.evaluateLevel(null))
        assertEquals(AqiLevel.NO_DATA, PollutantType.PM25.evaluateLevel(Double.NaN))
        assertEquals(AqiLevel.NO_DATA, PollutantType.PM25.evaluateLevel(Double.POSITIVE_INFINITY))
        assertEquals(AqiLevel.NO_DATA, PollutantType.PM25.evaluateLevel(-50.0))
        assertEquals(AqiLevel.NO_DATA, PollutantType.PM25.evaluateLevel(999_999.0))
        assertEquals(AqiLevel.GOOD, PollutantType.PM25.evaluateLevel(5.0))
        assertEquals(AqiLevel.VERY_POOR, PollutantType.PM25.evaluateLevel(250.0))
    }

    @Test
    fun cyclingAndWalkingAdvisorsNeverCrashOnExtremeOrEmptyData() {
        val emptyCycling = CyclingAdvisor.assess(emptyMap())
        assertEquals(0, emptyCycling.score)
        val emptyWalking = WalkingAdvisor.assess(emptyMap(), emptyCycling.bestWindowKa)
        assertEquals(0, emptyWalking.score)

        val extremeMap = mapOf(
            PollutantType.PM25 to PollutantReading(PollutantType.PM25, 5000.0, null, AqiLevel.VERY_POOR, emptyList()),
            PollutantType.NO2 to PollutantReading(PollutantType.NO2, 9999.0, null, AqiLevel.VERY_POOR, emptyList())
        )
        val c = CyclingAdvisor.assess(extremeMap)
        val w = WalkingAdvisor.assess(extremeMap, c.bestWindowKa)
        assertTrue(c.score in 5..100)
        assertTrue(w.score in 8..100)
    }

    @Test
    fun inputSanitizerStripsControlCharsAndCapsLength() {
        val malicious = "  hello\u0000\u0007\u001Bworld" + "A".repeat(500)
        val clean = SafeHttpClient.sanitizeInput(malicious, 50)
        assertEquals(50, clean.length)
        assertFalse(clean.contains('\u0000'))
        assertFalse(clean.contains('\u001B'))
    }

    @Test
    fun versionComparisonHandlesEdgeCases() {
        assertTrue(AppUpdater.isNewerVersion("1.9.1", "1.9.0"))
        assertTrue(AppUpdater.isNewerVersion("2.0.0", "1.9.9"))
        assertFalse(AppUpdater.isNewerVersion("1.9.0", "1.9.0"))
        assertFalse(AppUpdater.isNewerVersion("1.8.9", "1.9.0"))
        assertFalse(AppUpdater.isNewerVersion("invalid", "1.9.0"))
    }

    @Test
    fun interpolatorHandlesEmptyStationsSafely() {
        val result = AirInterpolator.estimateForPoint(41.7151, 44.7871, "Test", emptyList())
        assertEquals(null, result)
    }

    @Test
    fun crowdEstimatorAndEmojiHelperWorkCleanly() {
        val level = LiveCrowdRadar.estimateUrbanBusyness(null, null, 0)
        assertTrue(level.labelKa.isNotBlank())
        assertTrue(EmojiHelper.weatherEmoji(0).isNotBlank())
    }

    @Test
    fun sanitizeFileTokenBlocksPathTraversal() {
        val traversal1 = SafeHttpClient.sanitizeFileToken("../../evil.apk")
        assertFalse(traversal1.contains("/"))
        assertFalse(traversal1.contains(".."))

        val traversal2 = SafeHttpClient.sanitizeFileToken("3.2.0/../foo")
        assertFalse(traversal2.contains("/"))
        assertFalse(traversal2.contains(".."))

        val traversal3 = SafeHttpClient.sanitizeFileToken("..\\windows\\path")
        assertFalse(traversal3.contains("\\"))
        assertFalse(traversal3.contains(".."))

        assertEquals("3.2.1", SafeHttpClient.sanitizeFileToken("3.2.1"))
    }

    @Test
    fun trustedRepoReleaseUrlEnforcesRepoAndHttps() {
        assertTrue(
            SafeHttpClient.isTrustedRepoReleaseUrl(
                "https://github.com/Norluz/veloair-georgia/releases/download/v3.2.1/ihaeri-v3.2.1.apk",
                "Norluz",
                "veloair-georgia"
            )
        )
        assertTrue(
            SafeHttpClient.isTrustedRepoReleaseUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/ihaeri.apk",
                "Norluz",
                "veloair-georgia"
            )
        )
        // Spoofed repo or HTTP downgrade MUST be rejected
        assertFalse(
            SafeHttpClient.isTrustedRepoReleaseUrl(
                "https://github.com/evil/veloair-georgia/releases/download/v9/a.apk",
                "Norluz",
                "veloair-georgia"
            )
        )
        assertFalse(
            SafeHttpClient.isTrustedRepoReleaseUrl(
                "http://github.com/Norluz/veloair-georgia/releases/download/v3.2.1/ihaeri-v3.2.1.apk",
                "Norluz",
                "veloair-georgia"
            )
        )
        assertFalse(
            SafeHttpClient.isTrustedRepoReleaseUrl(
                "https://github.com/Norluz/veloair-georgia/raw/main/evil.apk",
                "Norluz",
                "veloair-georgia"
            )
        )
    }

    @Test
    fun resolveLiveAtmosphereMapsWeatherAndAqi() {
        fun sampleWeather(code: Int, wind: Double = 5.0) = WeatherSnapshot(
            temperatureC = 14.0,
            feelsLikeC = 13.0,
            humidityPct = 60,
            windKmh = wind,
            weatherCode = code,
            conditionKa = "",
            tempDeltaNext3h = 0.0,
            tempDeltaPast3h = 0.0,
            rainNext3hMm = 0.0,
            observedAtKa = ""
        )
        assertEquals(AtmosphereMode.RAIN, resolveLiveAtmosphere(sampleWeather(61), AqiLevel.GOOD))
        assertEquals(AtmosphereMode.SNOW, resolveLiveAtmosphere(sampleWeather(73), AqiLevel.GOOD))
        assertEquals(AtmosphereMode.BAD_AIR, resolveLiveAtmosphere(sampleWeather(0), AqiLevel.POOR))
        assertEquals(AtmosphereMode.WIND, resolveLiveAtmosphere(sampleWeather(1, wind = 20.0), AqiLevel.GOOD))
        assertEquals(AtmosphereMode.CLEAR_FRESH, resolveLiveAtmosphere(sampleWeather(0, wind = 4.0), AqiLevel.GOOD))
    }

    @Test
    fun hourlyScores24hCapsAt24AndMarksRecommended() {
        assertTrue(CyclingAdvisor.computeHourlyScores24h(emptyMap()).isEmpty())

        val base = LocalDateTime.of(2027, 1, 1, 0, 0)
        val points = (0 until 30).map { i ->
            val value = if (i % 2 == 0) 5.0 else 45.0 // alternating clean vs poor
            HourlyPoint(base.plusHours(i.toLong()), value)
        }
        val readings = mapOf(
            PollutantType.PM25 to PollutantReading(
                type = PollutantType.PM25,
                latestValue = 45.0,
                latestTimestamp = points.last().timestamp,
                level = AqiLevel.POOR,
                hourlySeries = points
            )
        )
        val result = CyclingAdvisor.computeHourlyScores24h(readings, currentScoreOverride = 88)
        assertEquals(24, result.size)
        assertEquals("ახლა", result.last().hourLabel)
        assertEquals(88, result.last().score)
        assertTrue(result.last().isNow)
        assertTrue(result.last().isRecommended)
        assertFalse(result.first().isNow)
        assertTrue(result.all { it.isRecommended == (it.score >= 65) })
    }

    @Test
    fun userContextAdvisorReturnsTailoredTilesForAllModes() {
        val cleanMap = mapOf(
            PollutantType.PM25 to PollutantReading(PollutantType.PM25, 5.0, null, AqiLevel.GOOD, emptyList()),
            PollutantType.NO2 to PollutantReading(PollutantType.NO2, 15.0, null, AqiLevel.GOOD, emptyList())
        )
        val poorMap = mapOf(
            PollutantType.PM25 to PollutantReading(PollutantType.PM25, 65.0, null, AqiLevel.POOR, emptyList()),
            PollutantType.NO2 to PollutantReading(PollutantType.NO2, 220.0, null, AqiLevel.POOR, emptyList()),
            PollutantType.O3 to PollutantReading(PollutantType.O3, 190.0, null, AqiLevel.MODERATE, emptyList())
        )
        fun sampleStation(map: Map<PollutantType, PollutantReading>, level: AqiLevel): StationData {
            val c = CyclingAdvisor.assess(map)
            val w = WalkingAdvisor.assess(map, c.bestWindowKa)
            return StationData(1, "TST", 1, "თბილისი", "ტესტი", 41.7, 44.8, 450, map, level, null, c, w)
        }
        val cleanSt = sampleStation(cleanMap, AqiLevel.GOOD)
        val poorSt = sampleStation(poorMap, AqiLevel.POOR)

        for (mode in UserContextMode.entries) {
            val a1 = UserContextAdvisor.buildAdvice(mode, cleanSt, null)
            val a2 = UserContextAdvisor.buildAdvice(mode, poorSt, null)
            assertEquals(4, a1.tiles.size)
            assertEquals(4, a2.tiles.size)
            assertTrue(a1.headlineKa.isNotBlank() && a1.summaryKa.isNotBlank() && a1.mascotEmoji.isNotBlank())
            assertTrue(a2.headlineKa.isNotBlank() && a2.summaryKa.isNotBlank() && a2.mascotEmoji.isNotBlank())
            assertTrue(a1.tiles.all { it.title.isNotBlank() && it.value.isNotBlank() })
            assertTrue(a2.tiles.all { it.title.isNotBlank() && it.value.isNotBlank() })
        }
    }

    @Test
    fun alertSoundPresetsAreRichUniqueAndBackwardsCompatible() {
        assertTrue(AlertSoundPreset.entries.size >= 14)
        val ids = AlertSoundPreset.entries.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(AlertSoundPreset.entries.all { it.labelKa.isNotBlank() && it.descKa.isNotBlank() && it.emoji.isNotBlank() })
        assertEquals(AlertSoundPreset.MOUNTAIN_WIND, AlertSoundPreset.fromId("breeze"))
        assertEquals(AlertSoundPreset.URGENT_ALERT, AlertSoundPreset.fromId("urgent"))
        assertEquals(AlertSoundPreset.CRYSTAL_DROP, AlertSoundPreset.fromId("unknown_id"))
    }

    @Test
    fun detectAlertsTriggersOnScorePm25AndLevelChanges() {
        fun sampleStation(pm25: Double, level: AqiLevel): StationData {
            val map = mapOf(
                PollutantType.PM25 to PollutantReading(PollutantType.PM25, pm25, null, level, emptyList())
            )
            val c = CyclingAdvisor.assess(map)
            val w = WalkingAdvisor.assess(map, c.bestWindowKa)
            return StationData(1, "GPS", 0, "ჩემი ლოკაცია", "ვაკე", 41.7, 44.76, 450, map, level, null, c, w)
        }

        val stGood = sampleStation(6.0, AqiLevel.GOOD)
        val curUsAqi = UsAqiCalculator.computeForStation(stGood).aqi
        val scoreAlerts = WeatherApi.detectAlerts(
            weather = null,
            prevTempC = null,
            station = stGood,
            prevAqiRank = AqiLevel.GOOD.rank,
            tempAlertsEnabled = true,
            airAlertsEnabled = true,
            prevAirScore = curUsAqi + 3, // Any US AQI shift must fire a popup!
            prevPm25 = 6.0,
            sameLocation = true
        )
        assertTrue(scoreAlerts.isNotEmpty())
        assertEquals(curUsAqi, scoreAlerts.first().score)
        assertEquals(curUsAqi + 3, scoreAlerts.first().prevScore)
        assertTrue(scoreAlerts.first().titleKa.contains("US AQI"))
        assertTrue(scoreAlerts.first().emoji.isNotBlank())
        assertTrue(scoreAlerts.first().adviceKa.isNotBlank())

        // Verify all US AQI popup category specs return distinct emojis and crisp Georgian labels
        val good = WeatherApi.usAqiAlertSpec(30)
        val mod = WeatherApi.usAqiAlertSpec(55)
        val sens = WeatherApi.usAqiAlertSpec(120)
        val unhl = WeatherApi.usAqiAlertSpec(170)
        val vUnhl = WeatherApi.usAqiAlertSpec(250)
        assertTrue(good.categoryKa.contains("კარგი"))
        assertTrue(mod.categoryKa.contains("საშუალო"))
        assertTrue(sens.categoryKa.contains("მგრძნობიარ"))
        assertTrue(unhl.categoryKa.contains("არაჯანსაღი"))
        assertTrue(vUnhl.categoryKa.contains("ძალიან"))
        assertEquals(5, setOf(good.emoji, mod.emoji, sens.emoji, unhl.emoji, vUnhl.emoji).size)

        val pmAlerts = WeatherApi.detectAlerts(
            weather = null,
            prevTempC = null,
            station = sampleStation(11.5, AqiLevel.GOOD),
            prevAqiRank = AqiLevel.GOOD.rank,
            tempAlertsEnabled = true,
            airAlertsEnabled = true,
            prevAirScore = null,
            prevPm25 = 6.0,
            sameLocation = true
        )
        assertTrue(pmAlerts.any { it.titleKa.contains("PM2.5") })

        val noFalseAlerts = WeatherApi.detectAlerts(
            weather = null,
            prevTempC = null,
            station = sampleStation(11.5, AqiLevel.GOOD),
            prevAqiRank = AqiLevel.MODERATE.rank,
            tempAlertsEnabled = true,
            airAlertsEnabled = true,
            prevAirScore = 95,
            prevPm25 = 2.0,
            sameLocation = false
        )
        assertTrue(noFalseAlerts.isEmpty())
    }

    @Test
    fun routeNavigatorManeuversBearingAndHighContrastColors() {
        val left = RouteNavigator.formatManeuverKa("turn", "left")
        val right = RouteNavigator.formatManeuverKa("turn", "right")
        val round = RouteNavigator.formatManeuverKa("roundabout", "")
        val arrive = RouteNavigator.formatManeuverKa("arrive", "")
        val depart = RouteNavigator.formatManeuverKa("depart", "")
        assertTrue(left.second.contains("მარცხნივ"))
        assertTrue(right.second.contains("მარჯვნივ"))
        assertTrue(round.second.contains("წრიულ"))
        assertTrue(arrive.second.contains("მიხვედით"))
        assertTrue(depart.first.isNotBlank() && depart.second.isNotBlank())

        val north = RouteNavigator.bearingDegrees(41.7, 44.8, 41.8, 44.8)
        val east = RouteNavigator.bearingDegrees(41.7, 44.8, 41.7, 44.9)
        assertTrue(north < 5f || north > 355f)
        assertTrue(east in 85f..95f)

        // Ensure old low-contrast neon dark-theme colors are replaced
        assertFalse(AqiLevel.GOOD.color == androidx.compose.ui.graphics.Color(0xFF35EEE6))
        assertFalse(AqiLevel.MODERATE.color == androidx.compose.ui.graphics.Color(0xFFF0E641))
    }

    @Test
    fun usAqiCalculatorMatches2024EpaAndIqAir() {
        // Exact IQAir reference check: PM2.5 11.5 µg/m³ == 55 US AQI ("Moderate")
        assertEquals(55, UsAqiCalculator.pm25ToUsAqi(11.5))
        assertEquals(UsAqiCategory.MODERATE, UsAqiCalculator.categoryForAqi(55))
        assertEquals(0, UsAqiCalculator.pm25ToUsAqi(0.0))
        assertEquals(UsAqiCategory.GOOD, UsAqiCalculator.categoryForAqi(UsAqiCalculator.pm25ToUsAqi(7.0)))
        assertEquals(UsAqiCategory.UNHEALTHY_SENSITIVE, UsAqiCalculator.categoryForAqi(UsAqiCalculator.pm25ToUsAqi(40.0)))
        assertEquals(UsAqiCategory.UNHEALTHY, UsAqiCalculator.categoryForAqi(UsAqiCalculator.pm25ToUsAqi(80.0)))
    }

    @Test
    fun parkBusynessEstimatorProducesValidRangesAndGeorgianText() {
        val spot = GeorgianWalkingSpots.parksAndZones.first()
        val busyClear = LiveCrowdRadar.estimateParkBusyness(spot, weather = null, aqiScore = 85, liveUsers = 2)
        assertTrue(busyClear.percent in 8..96)
        assertTrue(busyClear.shortBadgeKa.isNotBlank())
        assertTrue(busyClear.detailKa.isNotBlank())
        assertTrue(busyClear.peakHoursKa.isNotBlank())

        val rainy = WeatherSnapshot(
            temperatureC = 10.0,
            feelsLikeC = 9.0,
            humidityPct = 90,
            windKmh = 12.0,
            weatherCode = 63,
            conditionKa = "წვიმა",
            tempDeltaNext3h = 0.0,
            tempDeltaPast3h = 0.0,
            rainNext3hMm = 5.0,
            observedAtKa = ""
        )
        val busyRainy = LiveCrowdRadar.estimateParkBusyness(spot, weather = rainy, aqiScore = 85, liveUsers = 0)
        assertTrue(busyRainy.percent <= busyClear.percent)
    }

    @Test
    fun busStopServiceParsesRoutesAndSortsNumerically() {
        val sampleJson = """
            {
              "elements": [
                {
                  "type": "node",
                  "id": 12345,
                  "lat": 41.7231,
                  "lon": 44.7189,
                  "tags": {
                    "highway": "bus_stop",
                    "name:ka": "ელიზბარ მინდელის ქუჩა",
                    "ref": "1946",
                    "shelter": "yes",
                    "route_ref": "304;383"
                  }
                },
                {
                  "type": "relation",
                  "id": 9001,
                  "tags": {
                    "type": "route",
                    "route": "share_taxi",
                    "ref": "402",
                    "from": "საბურთალო",
                    "to": "დიდუბე"
                  }
                },
                {
                  "type": "relation",
                  "id": 9002,
                  "tags": {
                    "type": "route",
                    "route": "bus",
                    "ref": "304",
                    "from": "მინდელის ქ.",
                    "to": "ბარათაშვილის ქ.",
                    "interval": "12 წთ"
                  }
                }
              ]
            }
        """.trimIndent()

        val stop = BusStopService.parseOverpassDetailsJson(sampleJson, 41.7230, 44.7188)
        assertTrue(stop != null)
        assertEquals("ელიზბარ მინდელის ქუჩა", stop?.nameKa)
        assertEquals("1946", stop?.stopCode)
        assertTrue(stop?.hasShelter == true)
        assertEquals(listOf("304", "383", "402"), stop?.routes?.map { it.ref })
        assertFalse(stop?.routes?.get(0)?.isMinibus ?: true)
        assertTrue(stop?.routes?.get(2)?.isMinibus ?: false)
        assertEquals("12 წთ", stop?.routes?.get(0)?.intervalKa)
    }

    @Test
    fun ttcStopsAndLiveArrivalsParseAndCountdownFormatsCorrectly() {
        val stopsJson = """
            [
              {"id":"1:996","code":"996","name":"ანა ანტონოვსკაიას ქუჩა","lat":41.724369,"lon":44.748007,"vehicleMode":"BUS"},
              {"id":"1:metro_1_10","code":null,"name":"მ/ს რუსთაველი","lat":41.704138,"lon":44.789613,"vehicleMode":"SUBWAY"},
              {"id":"1:gondola_1","code":null,"name":"რიყე","lat":41.692039,"lon":44.810776,"vehicleMode":"GONDOLA"}
            ]
        """.trimIndent()
        val stops = BusStopService.parseTtcStopsJson(stopsJson)
        assertEquals(2, stops.size)
        assertTrue(stops[0].isTtcOfficial)
        assertEquals("1:996", stops[0].stopId)
        assertEquals("996", stops[0].stopCode)
        assertEquals("SUBWAY", stops[1].vehicleMode)
        assertEquals(null, stops[1].stopCode)

        val arrivalsJson = """
            [
              {"shortName":"304","color":"00B38B","headsign":"გლდანი","vehicleMode":"BUS","realtime":true,"realtimeArrivalMinutes":13,"scheduledArrivalMinutes":-82},
              {"shortName":"531","color":"0033B4","headsign":"თბილისი მოლი","vehicleMode":"BUS","realtime":true,"realtimeArrivalMinutes":1,"scheduledArrivalMinutes":18},
              {"shortName":"300","color":"00B38B","headsign":"ბარათაშვილი","vehicleMode":"BUS","realtime":false,"realtimeArrivalMinutes":0,"scheduledArrivalMinutes":6}
            ]
        """.trimIndent()
        val arrivals = BusStopService.parseTtcArrivalTimesJson(arrivalsJson)
        assertEquals(listOf("531", "300", "304"), arrivals.map { it.shortName })
        assertTrue(arrivals[0].isMinibus)
        assertFalse(arrivals[2].isMinibus)
        assertTrue(arrivals[0].realtime)
        assertFalse(arrivals[1].realtime)
        assertEquals(6, arrivals[1].arrivalMinutes)

        assertEquals("ახლა", BusStopService.formatLiveCountdownKa(1, elapsedSeconds = 52, isRealtime = true))
        assertEquals("45 წმ", BusStopService.formatLiveCountdownKa(1, elapsedSeconds = 15, isRealtime = true))
        assertEquals("2 წთ 30 წმ", BusStopService.formatLiveCountdownKa(3, elapsedSeconds = 30, isRealtime = true))
        assertEquals("13 წთ 00 წმ", BusStopService.formatLiveCountdownKa(13, elapsedSeconds = 0, isRealtime = true))
        assertEquals("14 წთ 48 წმ", BusStopService.formatLiveCountdownKa(15, elapsedSeconds = 12, isRealtime = true))
        assertEquals("~18 წთ", BusStopService.formatLiveCountdownKa(18, elapsedSeconds = 10, isRealtime = false))

        // Verify routes & live vehicle positions parsing + home departure planner
        val routesJson = """
            [
              {"id":"1:R97674","shortName":"304","longName":"გლდანი - უნივერსიტეტი","color":"00B38B","mode":"BUS"},
              {"id":"1:minibus_531","shortName":"531","longName":"თბილისი მოლი","color":"0033B4","mode":"BUS"}
            ]
        """.trimIndent()
        val routes = BusStopService.parseTtcRoutesJson(routesJson)
        assertEquals(2, routes.size)
        assertFalse(routes[0].isMinibus)
        assertTrue(routes[1].isMinibus)

        val positionsJson = """
            [
              {"lat":41.7250,"lon":44.7490,"heading":90,"nextStopId":"1:996"}
            ]
        """.trimIndent()
        val targetStop = stops[0].copy(lat = 41.7240, lon = 44.7480)
        val vehicles = BusStopService.parseTtcPositionsJson(positionsJson, arrivals[0], stops, targetStop)
        assertEquals(1, vehicles.size)
        assertEquals("ანა ანტონოვსკაიას ქუჩა", vehicles[0].nearestStopNameKa)
        assertTrue(vehicles[0].distanceToUserStopM in 50..300)

        val leaveNow = BusStopService.formatHomeDepartureAdviceKa(remainingSec = 120L, walkDistanceM = 200)
        assertTrue(leaveNow.contains("ახლავე"))
        val leaveSoon = BusStopService.formatHomeDepartureAdviceKa(remainingSec = 600L, walkDistanceM = 200)
        assertTrue(leaveSoon.contains("გადით"))

        // Official Google Encoded Polyline reference test vector
        val decoded = BusStopService.decodeEncodedPolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertEquals(3, decoded.size)
        assertEquals(38.5, decoded[0].first, 0.001)
        assertEquals(-120.2, decoded[0].second, 0.001)
        assertEquals(40.7, decoded[1].first, 0.001)
        assertEquals(-120.95, decoded[1].second, 0.001)
        assertEquals(43.252, decoded[2].first, 0.001)
        assertEquals(-126.453, decoded[2].second, 0.001)

        // Verify route-number search ranking (prefix ranked before substring) & route pattern parsing
        val matches = BusStopService.filterRoutesByQuery(routes, "№304")
        assertEquals(1, matches.size)
        assertEquals("304", matches[0].shortName)
        assertEquals(listOf("304", "531"), BusStopService.filterRoutesByQuery(routes, "3").map { it.shortName })
        assertEquals(listOf("304"), BusStopService.filterRoutesByQuery(routes, "30").map { it.shortName })

        val patternsJson = """
            {
              "patterns": [
                {"patternSuffix":"0:01","headsign":"სახელმწიფო უნივერსიტეტი"},
                {"patternSuffix":"1:01","headsign":"ბარათაშვილის ქ."},
                {"patternSuffix":"0:01","headsign":"დუბლიკატი"}
              ]
            }
        """.trimIndent()
        val patterns = BusStopService.parseTtcRoutePatternsJson(patternsJson)
        assertEquals(2, patterns.size)
        assertEquals("0:01", patterns[0].first)
        assertEquals("ბარათაშვილის ქ.", patterns[1].second)

        // Verify GPS-fused ETA corrects lagging TTC timers for fast minibuses (e.g. #401)
        val fusedClose = BusStopService.computeFusedEtaSeconds(
            ttcRemainingSec = 200L,
            vehicleDistanceM = 250,
            isMinibus = true,
            isApproaching = true
        )
        assertTrue("Expected GPS ETA < 70s, got $fusedClose", fusedClose < 70L)

        val fusedFar = BusStopService.computeFusedEtaSeconds(
            ttcRemainingSec = 200L,
            vehicleDistanceM = 1500,
            isMinibus = true,
            isApproaching = true
        )
        assertEquals(200L, fusedFar)

        val fusedAway = BusStopService.computeFusedEtaSeconds(
            ttcRemainingSec = 200L,
            vehicleDistanceM = 700,
            isMinibus = true,
            isApproaching = false
        )
        assertEquals(200L, fusedAway)

        val urgentMinibus = BusStopService.formatHomeDepartureAdviceKa(
            remainingSec = 50L,
            walkDistanceM = 100,
            isMinibus = true,
            vehicleDistanceM = 250
        )
        assertTrue(urgentMinibus.contains("ახლოსაა"))
    }

    @Test
    fun approachingVehicleFilteringAndPolylineExtrapolationWorkCorrectly() {
        val stops = listOf(
            ge.veloair.app.data.BusStopInfo("1:S0", "გაჩერება 0", "100", 41.7200, 44.7400, isTtcOfficial = true),
            ge.veloair.app.data.BusStopInfo("1:S1", "გაჩერება 1", "101", 41.7220, 44.7400, isTtcOfficial = true),
            ge.veloair.app.data.BusStopInfo("1:S2", "გაჩერება 2", "102", 41.7240, 44.7400, isTtcOfficial = true),
            ge.veloair.app.data.BusStopInfo("1:S3", "გაჩერება 3", "103", 41.7250, 44.7400, isTtcOfficial = true)
        )
        val arrival401 = ge.veloair.app.data.LiveBusArrival(
            shortName = "401",
            colorHex = 0xFF0033B4L,
            headsignKa = "სახელმწიფო უნივერსიტეტი",
            isMinibus = true,
            realtime = true,
            arrivalMinutes = 2,
            scheduledMinutes = null,
            patternSuffix = "0:01"
        )
        // Vehicle A is only ~111m away at S3 (already PASSED S2!), Vehicle B is ~445m away at S0 (APPROACHING S2)
        val posJson = """
            [
              {"lat":41.7250,"lon":44.7400,"heading":0,"nextStopId":"1:S3"},
              {"lat":41.7200,"lon":44.7400,"heading":0,"nextStopId":"1:S0"}
            ]
        """.trimIndent()
        val ranked = BusStopService.parseTtcPositionsJson(posJson, arrival401, stops, stops[2], stops)
        assertEquals(2, ranked.size)
        assertEquals("1:S0", ranked[0].nextStopId)
        assertEquals(2, ranked[0].stopsAway)
        assertTrue(ranked[0].routeDistanceToStopM != null && ranked[0].routeDistanceToStopM!! > 350)
        assertEquals("1:S3", ranked[1].nextStopId)
        assertEquals(-1, ranked[1].stopsAway)

        // Straight north-south polyline dead-reckoning checks
        val line = listOf(41.7200 to 44.7400, 41.7250 to 44.7400)
        val moved40 = BusStopService.extrapolateAlongPolyline(41.7200, 44.7400, line, 40.0)
        assertTrue("Expected ~0.00036 deg north, got ${moved40.first - 41.7200}", moved40.first - 41.7200 in 0.00028..0.00045)

        val clamped = BusStopService.extrapolateAlongPolyline(41.7200, 44.7400, line, 500.0)
        val movedDistM = ge.veloair.app.data.AirInterpolator.haversineKm(41.7200, 44.7400, clamped.first, clamped.second) * 1000.0
        assertTrue("Expected advance clamped <= 86m, got $movedDistM", movedDistM in 80.0..86.0)
    }

    @Test
    fun ttcV3PositionsMapPolylinesAndParkedVehicleRankingWorkCorrectly() {
        val stops = listOf(
            ge.veloair.app.data.BusStopInfo("1:970", "ანა პოლიტკოვსკაიას ქ.", "970", 41.7220, 44.7030, isTtcOfficial = true),
            ge.veloair.app.data.BusStopInfo("1:940", "ვაჟა-ფშაველას გამზ.", "940", 41.7260, 44.7300, isTtcOfficial = true),
            ge.veloair.app.data.BusStopInfo("1:824", "ბარათაშვილის ქ.", "824", 41.6966, 44.8042, isTtcOfficial = true)
        )
        val arr326 = ge.veloair.app.data.LiveBusArrival(
            shortName = "326",
            colorHex = 0xFF00B38BL,
            headsignKa = "ბარათაშვილის ქ.",
            isMinibus = false,
            realtime = true,
            arrivalMinutes = 4,
            scheduledMinutes = 5,
            patternSuffix = "0:01"
        )
        // Live TTC v3 response format: parked vehicle is closer to user stop, active approaching vehicle is farther
        val v3PosJson = """
            {
              "0:01": [
                {"vehicleId":"1:3299","lat":41.6967,"lon":44.8041,"heading":null,"nextStopId":null},
                {"vehicleId":"1:3329","lat":41.7258,"lon":44.7295,"heading":84.25,"nextStopId":"1:940"}
              ]
            }
        """.trimIndent()
        val parsed = BusStopService.parseTtcPositionsJson(v3PosJson, arr326, stops, stops[2], stops, patternSuffix = "0:01")
        assertEquals(2, parsed.size)
        // Active in-trip vehicle MUST rank above parked terminus vehicle
        assertEquals("1:3329", parsed[0].vehicleId)
        assertTrue(parsed[0].isActiveInTrip)
        assertTrue(parsed[0].hasHeading)
        assertEquals(84, parsed[0].heading)
        assertEquals("1:3299", parsed[1].vehicleId)
        assertFalse(parsed[1].isActiveInTrip)
        assertFalse(parsed[1].hasHeading)

        // Official TTC v3 polyline map format
        val v3PolyJson = """
            {"0:01":{"encodedValue":"_p~iF~ps|U_ulLnnqC_mqNvxq`@","color":"00B38B"}}
        """.trimIndent()
        val poly = BusStopService.parseTtcV3PolylineJson(v3PolyJson, "0:01")
        assertEquals(3, poly.size)
        assertEquals(38.5, poly[0].first, 0.001)
        assertEquals(-120.2, poly[0].second, 0.001)

        // Real v3 326 route detail JSON containing BOTH directions (1:01 & 0:01)
        val detail326 = """
            {
              "patterns": [
                {"patternSuffix":"1:01","directionId":1,"firstStop":{"id":"1:824","name":"ნიკოლოზ ბარათაშვილის ქუჩა"},"lastStop":{"id":"1:970","name":"ანა პოლიტკოვსკაიას ქუჩა"},"headsign":"პოლიტკოვსკაიას ქ."},
                {"patternSuffix":"0:01","directionId":0,"firstStop":{"id":"1:970","name":"ანა პოლიტკოვსკაიას ქუჩა"},"lastStop":{"id":"1:824","name":"ნიკოლოზ ბარათაშვილის ქუჩა"},"headsign":"ბარათაშვილის ქ."}
              ]
            }
        """.trimIndent()
        val pats = BusStopService.parseTtcRoutePatternsJson(detail326)
        assertEquals(2, pats.size)
        assertEquals("1:01", pats[0].first)
        assertEquals("0:01", pats[1].first)
        assertTrue(pats[0].second.contains("პოლიტკოვსკაიას"))
        assertTrue(pats[1].second.contains("ბარათაშვილის"))
    }

    @Test
    fun monotonicPolylineProjectionPreventsBusRollbackAndFollowsCorners() {
        // Build an L-shaped route: East ~200m, then North ~200m
        val p0 = 41.7200 to 44.7400
        val p1 = 41.7200 to 44.7424 // ~199m East at lat 41.72
        val p2 = 41.7218 to 44.7424 // ~200m North
        val lRoute = listOf(p0, p1, p2)

        // Noisy point ~12m north of the East leg near midpoint (~100m along)
        val noisyProj = BusStopService.projectOntoRoutePolyline(
            lat = 41.72011,
            lon = 44.7412,
            polyline = lRoute,
            minProgressMeters = 80.0,
            headingDeg = 90.0
        )
        assertTrue(noisyProj != null)
        assertEquals(41.7200, noisyProj!!.lat, 0.00005)
        assertTrue("Expected cross-track ~12m, got ${noisyProj.crossTrackMeters}", noisyProj.crossTrackMeters in 8.0..18.0)
        assertTrue("Expected along ~100m, got ${noisyProj.distanceAlongMeters}", noisyProj.distanceAlongMeters in 85.0..115.0)
        assertTrue("Expected east bearing ~90°, got ${noisyProj.bearingDeg}", noisyProj.bearingDeg in 80.0..100.0)

        // Anti-rollback monotonic progress guard
        assertEquals(300.0, BusStopService.resolveMonotonicProgress(300.0, 260.0), 0.01) // blocks 40m backward slip
        assertEquals(345.0, BusStopService.resolveMonotonicProgress(300.0, 345.0), 0.01) // allows forward move
        assertEquals(40.0, BusStopService.resolveMonotonicProgress(1200.0, 40.0), 0.01)  // allows full trip restart

        // Curve-following corner point (~199m lands right on p1, NOT cutting diagonally)
        val cornerLenM = ge.veloair.app.data.AirInterpolator.haversineKm(p0.first, p0.second, p1.first, p1.second) * 1000.0
        val cornerPt = BusStopService.pointAtDistanceAlongPolyline(lRoute, cornerLenM)
        assertEquals(p1.first, cornerPt.first, 0.00005)
        assertEquals(p1.second, cornerPt.second, 0.00005)
    }

    @Test
    fun alertCooldownPrevents3MinuteForecastSpamWhileAllowingRealChanges() {
        val now = 1_700_000_000_000L
        val min = 60L * 1000L
        val hour = 60L * min

        // Forecast temperature drop: suppressed at 3 min & 2 hours, allowed after 4 hours
        assertTrue(ge.veloair.app.data.AlertPreferences.shouldSuppressAlert("temp_forecast_drop", "temp_forecast_drop", now - 3 * min, now))
        assertTrue(ge.veloair.app.data.AlertPreferences.shouldSuppressAlert("temp_forecast_drop", "temp_forecast_drop", now - 2 * hour, now))
        assertFalse(ge.veloair.app.data.AlertPreferences.shouldSuppressAlert("temp_forecast_drop", "temp_forecast_drop", now - 4 * hour - min, now))

        // Wind & rain forecasts: suppressed at 1 hour, allowed after 3 hours
        assertTrue(ge.veloair.app.data.AlertPreferences.shouldSuppressAlert("wind_high", "wind_high", now - hour, now))
        assertFalse(ge.veloair.app.data.AlertPreferences.shouldSuppressAlert("wind_high", "wind_high", now - 3 * hour - min, now))
        assertTrue(ge.veloair.app.data.AlertPreferences.shouldSuppressAlert("rain_forecast", "rain_forecast", now - hour, now))
        assertFalse(ge.veloair.app.data.AlertPreferences.shouldSuppressAlert("rain_forecast", "rain_forecast", now - 3 * hour - min, now))

        // High AQI alert: suppressed at 30 min, allowed after 2 hours
        assertTrue(ge.veloair.app.data.AlertPreferences.shouldSuppressAlert("aqi_high_GPS_120", "aqi_high_GPS_120", now - 30 * min, now))
        assertFalse(ge.veloair.app.data.AlertPreferences.shouldSuppressAlert("aqi_high_GPS_120", "aqi_high_GPS_120", now - 2 * hour - min, now))

        // Air score unchanged: suppressed at 30 min, allowed at 61 min
        assertTrue(ge.veloair.app.data.AlertPreferences.shouldSuppressAlert("aqi_score_GPS_55", "aqi_score_GPS_55", now - 30 * min, now))
        assertFalse(ge.veloair.app.data.AlertPreferences.shouldSuppressAlert("aqi_score_GPS_55", "aqi_score_GPS_55", now - 61 * min, now))

        // Air score genuinely changed: suppressed at 2 min (anti-jitter), allowed at 6 min
        assertTrue(ge.veloair.app.data.AlertPreferences.shouldSuppressAlert("aqi_score_GPS_72", "aqi_score_GPS_55", now - 2 * min, now))
        assertFalse(ge.veloair.app.data.AlertPreferences.shouldSuppressAlert("aqi_score_GPS_72", "aqi_score_GPS_55", now - 6 * min, now))
    }

    @Test
    fun detectAlertsFiresStrictlyOnAirOrTemperatureChangesOnly() {
        val map = mapOf(
            PollutantType.PM25 to PollutantReading(PollutantType.PM25, 45.0, null, AqiLevel.POOR, emptyList())
        )
        val c = CyclingAdvisor.assess(map)
        val w = WalkingAdvisor.assess(map, c.bestWindowKa)
        val highStaticStation = StationData(1, "GPS", 0, "ჩემი ლოკაცია", "ვაკე", 41.7, 44.76, 450, map, AqiLevel.POOR, null, c, w)
        val curAqi = UsAqiCalculator.computeForStation(highStaticStation).aqi

        val noisyUnchangedWeather = WeatherSnapshot(
            temperatureC = 10.4,
            feelsLikeC = 8.0,
            humidityPct = 85,
            windKmh = 35.0,
            weatherCode = 63,
            conditionKa = "წვიმა",
            tempDeltaNext3h = -5.0,
            tempDeltaPast3h = 0.0,
            rainNext3hMm = 5.0,
            observedAtKa = "16:00"
        )
        // NO real air or temperature change -> MUST return empty even with wind, rain, forecast drop & high static AQI!
        val none = WeatherApi.detectAlerts(
            weather = noisyUnchangedWeather,
            prevTempC = 10.0,
            station = highStaticStation,
            prevAqiRank = AqiLevel.POOR.rank,
            tempAlertsEnabled = true,
            airAlertsEnabled = true,
            prevAirScore = curAqi,
            prevPm25 = 45.0,
            sameLocation = true
        )
        assertTrue("Expected zero alerts when air & temp unchanged, got ${none.map { it.id }}", none.isEmpty())

        // Actual temperature drop >= 1.5°C -> MUST fire 1 temp_live alert
        val tempDrop = WeatherApi.detectAlerts(
            weather = noisyUnchangedWeather.copy(temperatureC = 10.0),
            prevTempC = 12.0,
            station = highStaticStation,
            prevAqiRank = AqiLevel.POOR.rank,
            tempAlertsEnabled = true,
            airAlertsEnabled = true,
            prevAirScore = curAqi,
            prevPm25 = 45.0,
            sameLocation = true,
            prevWeatherCode = 63
        )
        assertEquals(1, tempDrop.size)
        assertTrue(tempDrop.first().id.startsWith("temp_live_"))

        // Unchanged rain (63 -> 63) -> MUST return empty
        val sameRain = WeatherApi.detectAlerts(
            weather = noisyUnchangedWeather.copy(weatherCode = 63),
            prevTempC = 10.4,
            station = highStaticStation,
            prevAqiRank = AqiLevel.POOR.rank,
            tempAlertsEnabled = true,
            airAlertsEnabled = true,
            prevAirScore = curAqi,
            prevPm25 = 45.0,
            sameLocation = true,
            prevWeatherCode = 63
        )
        assertTrue(sameRain.isEmpty())

        // Genuine dry -> rain transition (1 -> 63) -> MUST fire weather_change_precip (3h cooldown)
        val startedRaining = WeatherApi.detectAlerts(
            weather = noisyUnchangedWeather.copy(weatherCode = 63),
            prevTempC = 10.4,
            station = highStaticStation,
            prevAqiRank = AqiLevel.POOR.rank,
            tempAlertsEnabled = true,
            airAlertsEnabled = true,
            prevAirScore = curAqi,
            prevPm25 = 45.0,
            sameLocation = true,
            prevWeatherCode = 1
        )
        assertEquals(1, startedRaining.size)
        assertEquals("weather_change_precip", startedRaining.first().id)
        val now = 1_700_000_000_000L
        assertTrue(ge.veloair.app.data.AlertPreferences.shouldSuppressAlert("weather_change_precip", "weather_change_precip", now - 60L * 60L * 1000L, now))
        assertFalse(ge.veloair.app.data.AlertPreferences.shouldSuppressAlert("weather_change_precip", "weather_change_precip", now - 4L * 60L * 60L * 1000L, now))
    }

    @Test
    fun appUpdaterExtractsReleaseTagFromRedirectUrl() {
        assertEquals(
            "v4.7.4",
            AppUpdater.extractTagFromReleaseUrl("https://github.com/Norluz/veloair-georgia/releases/tag/v4.7.4")
        )
        assertEquals(
            "v4.7.4",
            AppUpdater.extractTagFromReleaseUrl("https://github.com/Norluz/veloair-georgia/releases/tag/v4.7.4?source=web")
        )
        assertEquals(
            null,
            AppUpdater.extractTagFromReleaseUrl("https://github.com/Norluz/veloair-georgia/releases/latest")
        )
    }

    @Test
    fun usAqiMatchesIqAirAndCalibratesForecastAgainstGroundSensors() {
        // Exact IQAir reference screenshot check: PM2.5 14.5 µg/m³ == 61 US AQI ("Moderate")
        assertEquals(61, UsAqiCalculator.pm25ToUsAqi(14.5))
        assertEquals(UsAqiCategory.MODERATE, UsAqiCalculator.categoryForAqi(61))

        // Open-Meteo raw model=98 while live air.gov.ge ground station=56 -> calibrated +1h MUST anchor near 56
        val calibrated1h = UsAqiCalculator.calibrateForecastAqi(
            rawForecastAqi = 98,
            liveGroundAqi = 56,
            liveModelAqi = 98,
            hoursAhead = 1
        )
        assertTrue("Expected calibrated +1h AQI in 54..60, got $calibrated1h", calibrated1h in 54..60)

        // +0h MUST return live ground reading directly
        assertEquals(56, UsAqiCalculator.calibrateForecastAqi(98, 56, 98, hoursAhead = 0))
    }

    @Test
    fun parkBusynessModelReflectsSeasonDarknessAndTemperature() {
        val mziuri = GeorgianWalkingSpots.parksAndZones.first { it.id.contains("mziuri") }
        val tbilisi = ZoneId.of("Asia/Tbilisi")

        val winterNight = ZonedDateTime.of(2027, 1, 2, 20, 17, 0, 0, tbilisi) // Saturday night
        val coldClear = WeatherSnapshot(
            temperatureC = 3.0,
            feelsLikeC = 1.0,
            humidityPct = 82,
            windKmh = 5.0,
            weatherCode = 0,
            conditionKa = "მოწმენდილი",
            tempDeltaNext3h = 0.0,
            tempDeltaPast3h = 0.0,
            rainNext3hMm = 0.0,
            observedAtKa = "20:15"
        )
        val winterResult = LiveCrowdRadar.estimateParkBusynessForTime(
            spot = mziuri,
            weather = coldClear,
            aqiScore = 82,
            liveUsers = 0,
            now = winterNight
        )
        assertEquals(CrowdLevel.QUIET, winterResult.level)
        assertTrue("Expected winter night <= 25%, got ${winterResult.percent}%", winterResult.percent <= 25)
        assertFalse(winterResult.detailKa.contains("შაბათ-კვირის აქტივობა"))
        assertTrue(winterResult.detailKa.contains("შეფასებითი"))
        assertTrue(winterResult.peakHoursKa.contains("16:30"))

        val warmSpringEvening = ZonedDateTime.of(2027, 5, 15, 18, 30, 0, 0, tbilisi) // Saturday
        val pleasant = coldClear.copy(temperatureC = 22.0, feelsLikeC = 22.0, weatherCode = 1)
        val springResult = LiveCrowdRadar.estimateParkBusynessForTime(
            spot = mziuri,
            weather = pleasant,
            aqiScore = 85,
            liveUsers = 0,
            now = warmSpringEvening
        )
        assertEquals(CrowdLevel.BUSY, springResult.level)
        assertTrue("Expected warm spring Saturday >= 75%, got ${springResult.percent}%", springResult.percent >= 75)

        val heavyRain = pleasant.copy(weatherCode = 63, rainNext3hMm = 6.0)
        val rainyResult = LiveCrowdRadar.estimateParkBusynessForTime(
            spot = mziuri,
            weather = heavyRain,
            aqiScore = 85,
            liveUsers = 0,
            now = warmSpringEvening
        )
        assertTrue(
            "Expected rain drop >= 25 pts: spring=${springResult.percent}, rain=${rainyResult.percent}",
            springResult.percent - rainyResult.percent >= 25
        )

        val summerEvening = ZonedDateTime.of(2027, 7, 15, 20, 0, 0, 0, tbilisi)
        val summerResult = LiveCrowdRadar.estimateParkBusynessForTime(
            spot = mziuri,
            weather = pleasant,
            aqiScore = 85,
            liveUsers = 0,
            now = summerEvening
        )
        assertTrue(summerResult.peakHoursKa.contains("22:00"))
    }

    @Test
    fun mapObjectsServiceParsesTrafficSignalsAndPoisWithGeorgianPriority() {
        val signalsJson = """
            {
              "elements": [
                {"type":"node","id":101,"lat":41.7200,"lon":44.7700},
                {"type":"node","id":102,"lat":41.7250,"lon":44.7750},
                {"type":"node","id":0,"lat":41.7200,"lon":44.7700}
              ]
            }
        """.trimIndent()
        val signals = MapObjectsService.parseTrafficSignalsJson(signalsJson)
        assertEquals(2, signals.size)
        val hit = MapObjectsService.findNearestTrafficSignal(41.7202, 44.7701, signals, maxDistanceM = 55.0)
        assertEquals(101L, hit?.id)
        val miss = MapObjectsService.findNearestTrafficSignal(41.7220, 44.7720, signals, maxDistanceM = 55.0)
        assertEquals(null, miss)

        val poisJson = """
            {
              "elements": [
                {
                  "type":"node","id":1,"lat":41.7201,"lon":44.7701,
                  "tags":{"shop":"supermarket","name":"Carrefour","name:ka":"კარფური","addr:street":"პეკინის გამზ.","addr:housenumber":"14","opening_hours":"09:00-23:00"}
                },
                {
                  "type":"node","id":2,"lat":41.72012,"lon":44.77011,
                  "tags":{"shop":"supermarket","name:ka":"კარფური"}
                },
                {
                  "type":"way","id":3,"center":{"lat":41.7210,"lon":44.7710},
                  "tags":{"amenity":"pharmacy","name:ka":"ავერსი"}
                },
                {
                  "type":"node","id":4,"lat":41.7220,"lon":44.7715,
                  "tags":{"amenity":"cafe","name":"Entree","name:ka":"ანტრე"}
                },
                {
                  "type":"node","id":5,"lat":41.7225,"lon":44.7720,
                  "tags":{"amenity":"bank","name:ka":"თიბისი"}
                },
                {
                  "type":"node","id":6,"lat":41.7230,"lon":44.7725,
                  "tags":{"amenity":"fuel","name:ka":"სოკარი"}
                },
                {
                  "type":"node","id":7,"lat":41.7235,"lon":44.7730,
                  "tags":{"shop":"bakery","name:ka":"თონე"}
                }
              ]
            }
        """.trimIndent()
        val pois = MapObjectsService.parseRoadsidePoisJson(poisJson, 41.7200, 44.7700)
        assertEquals(6, pois.size) // duplicate Carrefour merged
        assertEquals("კარფური", pois.first().nameKa)
        assertEquals(PoiCategory.SUPERMARKET_MALL, pois.first().category)
        assertEquals("პეკინის გამზ. №14", pois.first().addressKa)
        assertEquals("09:00-23:00", pois.first().openingHours)
        assertTrue(pois.any { it.category == PoiCategory.PHARMACY_HEALTH && it.nameKa == "ავერსი" })
        assertTrue(pois.any { it.category == PoiCategory.FOOD_CAFE && it.nameKa == "ანტრე" })
        assertTrue(pois.any { it.category == PoiCategory.BANK_FINANCE && it.nameKa == "თიბისი" })
        assertTrue(pois.any { it.category == PoiCategory.FUEL_AUTO && it.nameKa == "სოკარი" })
        assertTrue(pois.any { it.category == PoiCategory.SHOP_RETAIL && it.nameKa == "თონე" })
    }

    @Test
    fun stationaryTrackerDetectsMilestonesRespectsNightAndResetsOnMove() {
        val t0 = 1_700_000_000_000L
        // 46 min staying at same spot at 14:00 -> fires 45m milestone once
        val (s1, n1) = StationaryTracker.evaluateDwell(
            prevLat = 41.7200, prevLon = 44.7700, prevSinceMs = t0, prevNotifiedMin = 0,
            curLat = 41.7202, curLon = 44.7701, nowMs = t0 + 46L * 60_000L, localHour = 14, addressKa = "საბურთალო"
        )
        assertEquals(46L, s1.dwellMinutes)
        assertEquals(45, s1.dueReminderMinutes)
        assertEquals(45, n1)

        // Repeat check at 50 min -> already notified 45m, no duplicate
        val (s2, n2) = StationaryTracker.evaluateDwell(
            prevLat = s1.anchorLat, prevLon = s1.anchorLon, prevSinceMs = s1.anchorSinceMs, prevNotifiedMin = n1,
            curLat = 41.7201, curLon = 44.7701, nowMs = t0 + 50L * 60_000L, localHour = 14, addressKa = "საბურთალო"
        )
        assertEquals(null, s2.dueReminderMinutes)
        assertEquals(45, n2)

        // At 91 min -> fires 90m milestone
        val (s3, n3) = StationaryTracker.evaluateDwell(
            prevLat = s2.anchorLat, prevLon = s2.anchorLon, prevSinceMs = s2.anchorSinceMs, prevNotifiedMin = n2,
            curLat = 41.7201, curLon = 44.7701, nowMs = t0 + 91L * 60_000L, localHour = 15, addressKa = "საბურთალო"
        )
        assertEquals(90, s3.dueReminderMinutes)
        assertEquals(90, n3)

        // Quiet night hour (01:00) -> never emits popup reminder
        val (sNight, _) = StationaryTracker.evaluateDwell(
            prevLat = 41.7200, prevLon = 44.7700, prevSinceMs = t0, prevNotifiedMin = 0,
            curLat = 41.7200, curLon = 44.7700, nowMs = t0 + 60L * 60_000L, localHour = 1, addressKa = "სახლი"
        )
        assertEquals(null, sNight.dueReminderMinutes)

        // Moved > 65m away -> resets timer to 0
        val (sMoved, nMoved) = StationaryTracker.evaluateDwell(
            prevLat = 41.7200, prevLon = 44.7700, prevSinceMs = t0, prevNotifiedMin = 90,
            curLat = 41.7220, curLon = 44.7720, nowMs = t0 + 100L * 60_000L, localHour = 16, addressKa = "ვაკე"
        )
        assertEquals(0L, sMoved.dwellMinutes)
        assertEquals(0, nMoved)
        assertEquals(null, sMoved.dueReminderMinutes)

        assertEquals("45 წთ", StationaryTracker.formatDwellDurationKa(45))
        assertEquals("1 სთ", StationaryTracker.formatDwellDurationKa(60))
        assertEquals("1 სთ 25 წთ", StationaryTracker.formatDwellDurationKa(85))
    }

    @Test
    fun legalComplianceInfoContainsAllSourcesDisclaimersAndHttpsLinks() {
        assertTrue(LegalComplianceInfo.PRIVACY_POLICY_URL.startsWith("https://github.com/"))
        assertTrue(LegalComplianceInfo.TERMS_OF_USE_URL.startsWith("https://github.com/"))
        assertEquals(9, LegalComplianceInfo.SOURCES.size)
        assertTrue(LegalComplianceInfo.SOURCES.all { it.url.startsWith("https://") })
        assertTrue(LegalComplianceInfo.SOURCES.all { it.nameKa.isNotBlank() && it.licenseKa.isNotBlank() && it.purposeKa.isNotBlank() })

        val urls = LegalComplianceInfo.SOURCES.map { it.url }.joinToString(" ")
        listOf(
            "air.gov.ge",
            "transit.ttc.com.ge",
            "open-meteo.com",
            "openstreetmap.org",
            "openfreemap.org",
            "esri.com",
            "project-osrm.org",
            "airnow.gov",
            "FiraGO"
        ).forEach { expected ->
            assertTrue("Missing source attribution for $expected", urls.contains(expected))
        }

        assertTrue(LegalComplianceInfo.GOVERNMENT_DISCLAIMER_KA.contains("არაოფიციალური"))
        assertTrue(LegalComplianceInfo.GOVERNMENT_DISCLAIMER_KA.contains("air.gov.ge"))
        assertTrue(LegalComplianceInfo.GOVERNMENT_DISCLAIMER_KA.contains("TTC"))
        assertTrue(LegalComplianceInfo.MEDICAL_DISCLAIMER_KA.contains("საინფორმაციო"))
        assertTrue(LegalComplianceInfo.MEDICAL_DISCLAIMER_KA.contains("ექიმ"))
    }
}
