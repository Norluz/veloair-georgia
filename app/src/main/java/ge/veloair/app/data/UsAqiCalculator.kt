package ge.veloair.app.data

import kotlin.math.floor
import kotlin.math.roundToInt

enum class UsAqiCategory(
    val labelKa: String,
    val bannerBgHex: Long,
    val badgeBgHex: Long,
    val onBannerHex: Long,
    val pillBgHex: Long,
    val pillTextHex: Long
) {
    GOOD(
        labelKa = "კარგი",
        bannerBgHex = 0xFFA8E05FL,
        badgeBgHex = 0xFF87C13CL,
        onBannerHex = 0xFF2D4512L,
        pillBgHex = 0xFFA8E05FL,
        pillTextHex = 0xFF2D4512L
    ),
    MODERATE(
        labelKa = "საშუალო",
        bannerBgHex = 0xFFFDD64BL,
        badgeBgHex = 0xFFE5BA2CL,
        onBannerHex = 0xFF4A3800L,
        pillBgHex = 0xFFFDD64BL,
        pillTextHex = 0xFF4A3800L
    ),
    UNHEALTHY_SENSITIVE(
        labelKa = "მგრძნობიარეთათვის ცუდი",
        bannerBgHex = 0xFFFF9B57L,
        badgeBgHex = 0xFFE57F39L,
        onBannerHex = 0xFF4A1D00L,
        pillBgHex = 0xFFFF9B57L,
        pillTextHex = 0xFF4A1D00L
    ),
    UNHEALTHY(
        labelKa = "არაჯანსაღი",
        bannerBgHex = 0xFFFE6A69L,
        badgeBgHex = 0xFFE24E4DL,
        onBannerHex = 0xFFFFFFFFL,
        pillBgHex = 0xFFFE6A69L,
        pillTextHex = 0xFFFFFFFFL
    ),
    VERY_UNHEALTHY(
        labelKa = "ძალიან არაჯანსაღი",
        bannerBgHex = 0xFFA97ABCL,
        badgeBgHex = 0xFF8E5FA1L,
        onBannerHex = 0xFFFFFFFFL,
        pillBgHex = 0xFFA97ABCL,
        pillTextHex = 0xFFFFFFFFL
    ),
    HAZARDOUS(
        labelKa = "საშიში",
        bannerBgHex = 0xFFA87383L,
        badgeBgHex = 0xFF8B5767L,
        onBannerHex = 0xFFFFFFFFL,
        pillBgHex = 0xFFA87383L,
        pillTextHex = 0xFFFFFFFFL
    )
}

data class UsAqiResult(
    val aqi: Int,
    val category: UsAqiCategory,
    val mainPollutant: PollutantType?,
    val mainValue: Double?
)

/**
 * Exact 2024 US EPA AQI breakpoints (identical to IQAir AirVisual).
 * Note: Under the updated Feb 2024 EPA rule, PM2.5 > 9.0 µg/m³ transitions from Good (0–50)
 * into Moderate (51–100) — e.g. 11.5 µg/m³ => 55 US AQI ("Moderate").
 */
object UsAqiCalculator {

    private data class Breakpoint(
        val cLow: Double,
        val cHigh: Double,
        val iLow: Int,
        val iHigh: Int
    )

    private val pm25Breakpoints = listOf(
        Breakpoint(0.0, 9.0, 0, 50),
        Breakpoint(9.1, 35.4, 51, 100),
        Breakpoint(35.5, 55.4, 101, 150),
        Breakpoint(55.5, 125.4, 151, 200),
        Breakpoint(125.5, 225.4, 201, 300),
        Breakpoint(225.5, 325.4, 301, 500)
    )

    private val pm10Breakpoints = listOf(
        Breakpoint(0.0, 54.0, 0, 50),
        Breakpoint(55.0, 154.0, 51, 100),
        Breakpoint(155.0, 254.0, 101, 150),
        Breakpoint(255.0, 354.0, 151, 200),
        Breakpoint(355.0, 424.0, 201, 300),
        Breakpoint(425.0, 604.0, 301, 500)
    )

    private val no2PpbBreakpoints = listOf(
        Breakpoint(0.0, 53.0, 0, 50),
        Breakpoint(54.0, 100.0, 51, 100),
        Breakpoint(101.0, 360.0, 101, 150),
        Breakpoint(361.0, 649.0, 151, 200),
        Breakpoint(650.0, 1249.0, 201, 300),
        Breakpoint(1250.0, 2049.0, 301, 500)
    )

    private val o3PpbBreakpoints = listOf(
        Breakpoint(0.0, 54.0, 0, 50),
        Breakpoint(55.0, 70.0, 51, 100),
        Breakpoint(71.0, 85.0, 101, 150),
        Breakpoint(86.0, 105.0, 151, 200),
        Breakpoint(106.0, 200.0, 201, 300)
    )

    private val so2PpbBreakpoints = listOf(
        Breakpoint(0.0, 35.0, 0, 50),
        Breakpoint(36.0, 75.0, 51, 100),
        Breakpoint(76.0, 185.0, 101, 150),
        Breakpoint(186.0, 304.0, 151, 200),
        Breakpoint(305.0, 604.0, 201, 300),
        Breakpoint(605.0, 1004.0, 301, 500)
    )

    private val coPpmBreakpoints = listOf(
        Breakpoint(0.0, 4.4, 0, 50),
        Breakpoint(4.5, 9.4, 51, 100),
        Breakpoint(9.5, 12.4, 101, 150),
        Breakpoint(12.5, 15.4, 151, 200),
        Breakpoint(15.5, 30.4, 201, 300),
        Breakpoint(30.5, 50.4, 301, 500)
    )

    private fun interpolate(value: Double, breakpoints: List<Breakpoint>): Int {
        if (!value.isFinite() || value <= 0.0) return 0
        for (bp in breakpoints) {
            if (value <= bp.cHigh) {
                val clamped = value.coerceAtLeast(bp.cLow)
                val ratio = (clamped - bp.cLow) / (bp.cHigh - bp.cLow).coerceAtLeast(0.0001)
                return (ratio * (bp.iHigh - bp.iLow) + bp.iLow).roundToInt()
            }
        }
        return 500
    }

    fun pm25ToUsAqi(ugm3: Double): Int {
        if (!ugm3.isFinite() || ugm3 <= 0.0) return 0
        val truncated = floor(ugm3 * 10.0) / 10.0
        return interpolate(truncated, pm25Breakpoints)
    }

    fun pm10ToUsAqi(ugm3: Double): Int {
        if (!ugm3.isFinite() || ugm3 <= 0.0) return 0
        return interpolate(floor(ugm3), pm10Breakpoints)
    }

    fun no2ToUsAqi(ugm3: Double): Int = interpolate(floor(ugm3 / 1.88), no2PpbBreakpoints)

    fun o3ToUsAqi(ugm3: Double): Int = interpolate(floor(ugm3 / 1.96), o3PpbBreakpoints)

    fun so2ToUsAqi(ugm3: Double): Int = interpolate(floor(ugm3 / 2.62), so2PpbBreakpoints)

    fun coToUsAqi(mgm3: Double): Int {
        if (!mgm3.isFinite() || mgm3 <= 0.0) return 0
        val ppm = floor((mgm3 / 1.145) * 10.0) / 10.0
        return interpolate(ppm, coPpmBreakpoints)
    }

    fun categoryForAqi(aqi: Int): UsAqiCategory = when {
        aqi <= 50 -> UsAqiCategory.GOOD
        aqi <= 100 -> UsAqiCategory.MODERATE
        aqi <= 150 -> UsAqiCategory.UNHEALTHY_SENSITIVE
        aqi <= 200 -> UsAqiCategory.UNHEALTHY
        aqi <= 300 -> UsAqiCategory.VERY_UNHEALTHY
        else -> UsAqiCategory.HAZARDOUS
    }

    fun pollutantToUsAqi(type: PollutantType, value: Double): Int = when (type) {
        PollutantType.PM25 -> pm25ToUsAqi(value)
        PollutantType.PM10 -> pm10ToUsAqi(value)
        PollutantType.NO2 -> no2ToUsAqi(value)
        PollutantType.O3 -> o3ToUsAqi(value)
        PollutantType.SO2 -> so2ToUsAqi(value)
        PollutantType.CO -> coToUsAqi(value)
    }

    fun computeForPollutants(
        pollutants: Map<PollutantType, PollutantReading>,
        fallbackOpenMeteoAqi: Int? = null,
        fallbackOpenMeteoPm25: Double? = null
    ): UsAqiResult {
        var maxAqi = 0
        var mainType: PollutantType? = null
        var mainVal: Double? = null

        for ((pType, reading) in pollutants) {
            val v = reading.latestValue ?: continue
            if (!v.isFinite() || v < 0.0) continue
            val subAqi = pollutantToUsAqi(pType, v)
            if (subAqi >= maxAqi) {
                maxAqi = subAqi
                mainType = pType
                mainVal = v
            }
        }

        // If the official station lacks PM2.5 or Open-Meteo satellite/model sees a higher PM2.5 AQI, blend cleanly
        val hasPm25 = pollutants[PollutantType.PM25]?.latestValue != null
        if (!hasPm25 && fallbackOpenMeteoAqi != null && fallbackOpenMeteoAqi > maxAqi) {
            maxAqi = fallbackOpenMeteoAqi
            if (fallbackOpenMeteoPm25 != null) {
                mainType = PollutantType.PM25
                mainVal = fallbackOpenMeteoPm25
            }
        }

        val finalAqi = maxAqi.coerceIn(0, 500)
        return UsAqiResult(
            aqi = finalAqi,
            category = categoryForAqi(finalAqi),
            mainPollutant = mainType,
            mainValue = mainVal
        )
    }

    fun computeForStation(
        station: StationData,
        fallbackOpenMeteoAqi: Int? = null,
        fallbackOpenMeteoPm25: Double? = null
    ): UsAqiResult = computeForPollutants(station.pollutants, fallbackOpenMeteoAqi, fallbackOpenMeteoPm25)

    /**
     * Calibrates coarse Open-Meteo CAMS forecast AQI values against the live ground sensor reading
     * (same anchor technique IQAir uses so "Now" and upcoming hours/days never jump wildly from 56 to 98).
     * Calibration weight decays smoothly over 72 hours so multi-day model trends stay intact.
     */
    fun calibrateForecastAqi(
        rawForecastAqi: Int?,
        liveGroundAqi: Int,
        liveModelAqi: Int?,
        hoursAhead: Int
    ): Int {
        if (liveGroundAqi <= 0) return (rawForecastAqi ?: 0).coerceIn(0, 500)
        if (hoursAhead <= 0 || rawForecastAqi == null || rawForecastAqi <= 0) return liveGroundAqi.coerceIn(0, 500)
        if (liveModelAqi == null || liveModelAqi <= 0) return liveGroundAqi.coerceIn(0, 500)

        val ratio = (liveGroundAqi.toDouble() / liveModelAqi.toDouble()).coerceIn(0.35, 2.5)
        val decay = (1.0 - (hoursAhead.coerceAtLeast(0) / 72.0)).coerceIn(0.25, 1.0)
        val effectiveFactor = 1.0 + (ratio - 1.0) * decay
        return (rawForecastAqi * effectiveFactor).roundToInt().coerceIn(1, 500)
    }
}
