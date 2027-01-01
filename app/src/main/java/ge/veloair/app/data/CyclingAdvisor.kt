package ge.veloair.app.data

import java.time.LocalDateTime
import kotlin.math.roundToInt

data class HourlyAirScore(
    val hourLabel: String,
    val score: Int,
    val isNow: Boolean = false,
    val isRecommended: Boolean = score >= 65
)

object CyclingAdvisor {

    fun computeScoreForValues(values: Map<PollutantType, Double>): Pair<Int, PollutantType?> {
        var maxPenalty = 0.0
        var weightedSum = 0.0
        var weightTotal = 0.0
        var dominant: PollutantType? = null

        for ((t, v) in values) {
            if (!v.isFinite() || v < 0.0 || v > 100_000.0) continue
            val penalty = computePenalty(t, v)
            val weight = when (t) {
                PollutantType.PM25 -> 1.45
                PollutantType.NO2 -> 1.25
                PollutantType.O3 -> 1.15
                PollutantType.PM10 -> 1.10
                PollutantType.SO2 -> 0.85
                PollutantType.CO -> 0.80
            }
            weightedSum += penalty * weight
            weightTotal += weight
            if (penalty >= maxPenalty) {
                maxPenalty = penalty
                dominant = t
            }
        }

        if (weightTotal <= 0.0) return 0 to null
        val avgPenalty = weightedSum / weightTotal
        // Blend worst pollutant (65%) and overall mix (35%) so one toxic pollutant always warns the cyclist
        val combinedPenalty = (maxPenalty * 0.65 + avgPenalty * 0.35).coerceIn(0.0, 100.0)
        val score = (100.0 - combinedPenalty).roundToInt().coerceIn(5, 100)
        return score to dominant
    }

    fun computeHourlyScores24h(
        pollutants: Map<PollutantType, PollutantReading>,
        currentScoreOverride: Int? = null
    ): List<HourlyAirScore> {
        val byHour = LinkedHashMap<LocalDateTime, MutableMap<PollutantType, Double>>()
        for ((pType, reading) in pollutants) {
            for (pt in reading.hourlySeries) {
                if (!pt.value.isFinite() || pt.value < 0.0 || pt.value > 100_000.0) continue
                val bucket = pt.timestamp.withMinute(0).withSecond(0).withNano(0)
                byHour.getOrPut(bucket) { LinkedHashMap() }[pType] = pt.value
            }
        }
        val sortedHours = byHour.entries.sortedBy { it.key }.takeLast(24)
        if (sortedHours.isEmpty()) return emptyList()
        return sortedHours.mapIndexed { idx, (dt, vals) ->
            val isNow = idx == sortedHours.lastIndex
            val rawScore = computeScoreForValues(vals).first
            val finalScore = if (isNow && currentScoreOverride != null && currentScoreOverride > 0) {
                currentScoreOverride
            } else {
                rawScore
            }
            HourlyAirScore(
                hourLabel = if (isNow) "ახლა" else String.format("%02d:00", dt.hour),
                score = finalScore,
                isNow = isNow,
                isRecommended = finalScore >= 65
            )
        }
    }

    fun assess(pollutants: Map<PollutantType, PollutantReading>): CyclingAssessment {
        val activeReadings = pollutants.values.filter { it.latestValue != null }
        if (activeReadings.isEmpty()) {
            return CyclingAssessment(
                score = 0,
                level = AqiLevel.NO_DATA,
                verdictKa = "მონაცემები დროებით მიუწვდომელია",
                summaryKa = "სადგურიდან ბოლო საათის გაზომვა ჯერ არ შემოსულა. სცადეთ სხვა ახლომდებარე სადგური.",
                intensityAdviceKa = "შეამოწმეთ უახლოესი აქტიური სადგური გასვლამდე.",
                routeAdviceKa = "აირჩიეთ გამწვანებული ზონა ან სანაპირო.",
                protectionAdviceKa = "დააკვირდით ვიზუალურ ხილვადობას და ქარს.",
                bestWindowKa = "ინფორმაცია არ არის",
                dominantPollutant = null
            )
        }

        val latestMap = LinkedHashMap<PollutantType, Double>()
        for (reading in activeReadings) {
            val v = reading.latestValue ?: continue
            latestMap[reading.type] = v
        }
        val (score, dominant) = computeScoreForValues(latestMap)

        val worstLevel = activeReadings.maxByOrNull { it.level.rank }?.level ?: AqiLevel.NO_DATA

        val (verdict, summary) = when {
            score >= 82 -> "იდეალურია ველო-გასვლისთვის!" to
                "ჰაერი სუფთაა — თავისუფლად დაგეგმეთ როგორც გრძელი გასვლა, ისე ინტენსიური ინტერვალური ვარჯიში."
            score >= 65 -> "კარგია ველოსიპედისთვის" to
                "ჰაერის ხარისხი ხელსაყრელია. სასიამოვნო გასვლა გამოვა, განსაკუთრებით პარკებსა და ნაკლებად დატვირთულ ქუჩებზე."
            score >= 45 -> "საშუალო — მსუბუქი ტემპით" to
                "დაბინძურება საშუალოა. ინტენსიური სუნთქვისას მეტი ნაწილაკი ხვდება ფილტვებში, ამიტომ შეინარჩუნეთ მშვიდი ტემპი."
            score >= 25 -> "არასასურველია ინტენსიური გასვლა" to
                "ჰაერი დაბინძურებულია. თუ მაინც გადიხართ, შეამცირეთ დრო, მოერიდეთ აღმართებს და ცენტრალურ გამზირებს."
            else -> "გადადე ველო-გასვლა!" to
                "დაბინძურება ძალიან მაღალია. ღია ცის ქვეშ ვარჯიში მავნებელია — სჯობს დახურული ველოტრენაჟორი ან სხვა დრო."
        }

        val intensityAdvice = when {
            score >= 82 -> "ნებისმიერი დატვირთვა — მაღალი პულსი, აღმართები და სპრინტები სრულიად უსაფრთხოა."
            score >= 65 -> "საშუალო და მაღალი ტემპი მისაღებია; ცენტრალურ გზებზე სჯობს მშვიდი რიტმი."
            score >= 45 -> "დაბალი/საშუალო პულსი (ზონა 1–2). მოერიდეთ მაქსიმალურ დატვირთვას და პირით ღრმა სუნთქვას."
            score >= 25 -> "მხოლოდ მოკლე, ძალიან მშვიდი გადაადგილება (30 წთ-მდე). გადადეთ ვარჯიში."
            else -> "ფიზიკური დატვირთვა გარეთ არ არის რეკომენდებული."
        }

        val no2High = (pollutants[PollutantType.NO2]?.level?.rank ?: 0) >= AqiLevel.MODERATE.rank
        val pmHigh = (pollutants[PollutantType.PM25]?.level?.rank ?: 0) >= AqiLevel.MODERATE.rank ||
            (pollutants[PollutantType.PM10]?.level?.rank ?: 0) >= AqiLevel.MODERATE.rank
        val o3High = (pollutants[PollutantType.O3]?.level?.rank ?: 0) >= AqiLevel.MODERATE.rank

        val routeAdvice = when {
            no2High -> "მაღალი NO₂ (გამონაბოლქვი): მოერიდეთ მთავარ გამზირებს და საცობებს — აირჩიეთ პარკები, სანაპირო ან მაღლობი."
            o3High -> "მაღალი ოზონი (O₃): აირჩიეთ ჩრდილიანი, გამწვანებული მარშრუტი და გადით დილით ადრე ან საღამოს."
            pmHigh -> "მომატებული მტვერი/ნაწილაკები: მოერიდეთ სამშენებლო ზონებს და ქარიან მაგისტრალებს; სჯობს ტყე-პარკები."
            score >= 82 -> "ნებისმიერი მარშრუტი მშვენიერია — შეგიძლიათ აირჩიოთ როგორც ქალაქის ველობილიკები, ისე ქალაქგარე გზები."
            else -> "უპირატესობა მიანიჭეთ მწვანე ზონებსა და მეორეხარისხოვან ქუჩებს."
        }

        val protectionAdvice = when {
            score >= 70 -> "დამცავი ნიღაბი საჭირო არ არის. არ დაგავიწყდეთ წყალი და ველო-ჩაფხუტი."
            score >= 45 -> "საცობიან მონაკვეთებში სასურველია სპორტული ნიღაბი ან ბაფი; ატარეთ საკმარისი წყალი."
            else -> "აუცილებლობის შემთხვევაში გამოიყენეთ FFP2/N95 რესპირატორი და მოერიდეთ ღია პირით სუნთქვას."
        }

        val bestWindow = computeBestWindow(pollutants)

        return CyclingAssessment(
            score = score,
            level = worstLevel,
            verdictKa = verdict,
            summaryKa = summary,
            intensityAdviceKa = intensityAdvice,
            routeAdviceKa = routeAdvice,
            protectionAdviceKa = protectionAdvice,
            bestWindowKa = bestWindow,
            dominantPollutant = dominant
        )
    }

    private fun computePenalty(type: PollutantType, value: Double): Double {
        return when {
            value <= type.goodMax -> (value / type.goodMax) * 18.0
            value <= type.fairMax -> 18.0 + ((value - type.goodMax) / (type.fairMax - type.goodMax)) * 18.0
            value <= type.moderateMax -> 36.0 + ((value - type.fairMax) / (type.moderateMax - type.fairMax)) * 22.0
            value <= type.poorMax -> 58.0 + ((value - type.moderateMax) / (type.poorMax - type.moderateMax)) * 24.0
            else -> (82.0 + ((value - type.poorMax) / (type.poorMax.coerceAtLeast(1.0))) * 18.0).coerceAtMost(100.0)
        }
    }

    private fun computeBestWindow(pollutants: Map<PollutantType, PollutantReading>): String {
        val primary = pollutants[PollutantType.PM25]
            ?: pollutants[PollutantType.PM10]
            ?: pollutants[PollutantType.NO2]
            ?: pollutants.values.firstOrNull { it.hourlySeries.isNotEmpty() }
            ?: return "დილის 06:00 – 09:00 (ზოგადი რეკომენდაცია)"

        val series = primary.hourlySeries
        if (series.size < 4) return "დილის 06:00 – 09:00 (თბილისის დროით)"

        // Group by hour of day (0..23) over the last 48h and find the cleanest 3-hour window
        val byHour = series.groupBy { it.timestamp.hour }
            .mapValues { (_, pts) -> pts.map { it.value }.average() }

        var bestStart = 6
        var bestAvg = Double.MAX_VALUE
        for (start in 0..23) {
            val h1 = byHour[start] ?: continue
            val h2 = byHour[(start + 1) % 24] ?: h1
            val h3 = byHour[(start + 2) % 24] ?: h2
            val avg = (h1 + h2 + h3) / 3.0
            if (avg < bestAvg) {
                bestAvg = avg
                bestStart = start
            }
        }
        val endHour = (bestStart + 3) % 24
        return String.format("%02d:00 – %02d:00 (ბოლო 48 სთ-ის ტრენდით)", bestStart, endHour)
    }
}
