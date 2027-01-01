package ge.veloair.app.data

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class PointAirEstimate(
    val lat: Double,
    val lon: Double,
    val labelKa: String,
    val elevationM: Int?,
    val estimatedPollutants: Map<PollutantType, PollutantReading>,
    val overallLevel: AqiLevel,
    val cycling: CyclingAssessment,
    val walking: WalkingAssessment,
    val nearestStationName: String,
    val nearestStationDistanceKm: Double,
    val isExactStation: Boolean
)

object AirInterpolator {

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    /**
     * Estimates air quality at ANY point (lat, lon) in Georgia using Inverse Distance Weighting (IDW)
     * over active air.gov.ge monitoring stations, with a gentle altitude adjustment when the target
     * point sits significantly higher than nearby valley roadside stations (e.g., Lisi, Mtatsminda, Kojori).
     */
    fun estimateForPoint(
        lat: Double,
        lon: Double,
        labelKa: String,
        stations: List<StationData>,
        targetElevationM: Int? = null,
        climbGradientPct: Double? = null
    ): PointAirEstimate? {
        val active = stations.filter { it.pollutants.values.any { r -> r.latestValue != null } }
        if (active.isEmpty()) return null

        val withDist = active.map { st ->
            st to haversineKm(lat, lon, st.lat, st.lon)
        }.sortedBy { it.second }

        val nearest = withDist.first()
        val nearestStation = nearest.first
        val nearestDist = nearest.second

        // Use up to 4 closest stations within 80 km (or at least the closest 2)
        val pool = withDist.filter { it.second <= 80.0 }.take(4).ifEmpty { withDist.take(2) }

        val estimatedPollutants = LinkedHashMap<PollutantType, PollutantReading>()

        for (pType in PollutantType.entries) {
            var weightedVal = 0.0
            var weightSum = 0.0
            var weightedElev = 0.0
            var elevWeightSum = 0.0
            var latestTs = nearestStation.lastUpdated

            for ((st, dist) in pool) {
                val reading = st.pollutants[pType] ?: continue
                val v = reading.latestValue ?: continue
                // Smooth IDW weight (avoids division by zero at 0 km)
                val w = 1.0 / (dist.coerceAtLeast(0.25).pow(1.8))
                weightedVal += v * w
                weightSum += w
                if (st.elevationM != null) {
                    weightedElev += st.elevationM * w
                    elevWeightSum += w
                }
                if (reading.latestTimestamp != null && (latestTs == null || reading.latestTimestamp.isAfter(latestTs))) {
                    latestTs = reading.latestTimestamp
                }
            }

            if (weightSum > 0.0) {
                var estVal = weightedVal / weightSum

                // Realistic elevation dispersion adjustment for higher hills/plateaus (e.g., Lisi +200m, Kojori +800m)
                if (targetElevationM != null && elevWeightSum > 0.0) {
                    val baseElev = weightedElev / elevWeightSum
                    val elevDiff = (targetElevationM - baseElev).coerceIn(-100.0, 900.0)
                    if (elevDiff > 80.0) {
                        val factor = when (pType) {
                            PollutantType.NO2 -> (1.0 - (elevDiff / 1000.0) * 0.28).coerceAtLeast(0.68)
                            PollutantType.PM25, PollutantType.PM10 -> (1.0 - (elevDiff / 1000.0) * 0.16).coerceAtLeast(0.78)
                            PollutantType.CO -> (1.0 - (elevDiff / 1000.0) * 0.22).coerceAtLeast(0.72)
                            PollutantType.O3 -> (1.0 + (elevDiff / 1000.0) * 0.05).coerceAtMost(1.08)
                            PollutantType.SO2 -> (1.0 - (elevDiff / 1000.0) * 0.12).coerceAtLeast(0.82)
                        }
                        estVal *= factor
                    }
                }

                val rounded = (estVal * 10.0).roundToInt() / 10.0
                estimatedPollutants[pType] = PollutantReading(
                    type = pType,
                    latestValue = rounded,
                    latestTimestamp = latestTs,
                    level = pType.evaluateLevel(rounded),
                    hourlySeries = nearestStation.pollutants[pType]?.hourlySeries.orEmpty()
                )
            }
        }

        val overallLevel = estimatedPollutants.values
            .filter { it.level != AqiLevel.NO_DATA }
            .maxByOrNull { it.level.rank }?.level ?: AqiLevel.NO_DATA

        var cycling = CyclingAdvisor.assess(estimatedPollutants)

        // If evaluating a steep climb, slightly tighten cycling score when air is already moderate/poor
        // because steep climbs demand much higher lung ventilation
        if (climbGradientPct != null && climbGradientPct >= 5.0 && cycling.score in 1..78) {
            val extraPenalty = ((climbGradientPct - 4.0) * 1.4).roundToInt().coerceIn(0, 10)
            val adjustedScore = (cycling.score - extraPenalty).coerceIn(5, 100)
            cycling = cycling.copy(
                score = adjustedScore,
                intensityAdviceKa = "აღმართზე (${String.format("%.1f", climbGradientPct)}%) სუნთქვა 6–10× ინტენსიურია: " +
                    cycling.intensityAdviceKa
            )
        }

        val walking = WalkingAdvisor.assess(estimatedPollutants, cycling.bestWindowKa)

        return PointAirEstimate(
            lat = lat,
            lon = lon,
            labelKa = labelKa,
            elevationM = targetElevationM,
            estimatedPollutants = estimatedPollutants,
            overallLevel = overallLevel,
            cycling = cycling,
            walking = walking,
            nearestStationName = nearestStation.displayName(),
            nearestStationDistanceKm = nearestDist,
            isExactStation = nearestDist < 0.25
        )
    }
}
