package ge.veloair.app.data

import kotlin.math.roundToInt

data class WalkingAssessment(
    val score: Int,
    val level: AqiLevel,
    val verdictKa: String,
    val summaryKa: String,
    val durationAdviceKa: String,
    val areaAdviceKa: String,
    val breathingAdviceKa: String,
    val bestWindowKa: String
)

object WalkingAdvisor {

    fun assess(pollutants: Map<PollutantType, PollutantReading>, bestWindowFromCycling: String): WalkingAssessment {
        val activeReadings = pollutants.values.filter { it.latestValue != null }
        if (activeReadings.isEmpty()) {
            return WalkingAssessment(
                score = 0,
                level = AqiLevel.NO_DATA,
                verdictKa = "მონაცემები დროებით მიუწვდომელია",
                summaryKa = "სადგურიდან ბოლო საათის გაზომვა ჯერ არ შემოსულა.",
                durationAdviceKa = "შეამოწმეთ უახლოესი აქტიური სადგური.",
                areaAdviceKa = "უპირატესობა მიანიჭეთ პარკებსა და გამწვანებულ ეზოებს.",
                breathingAdviceKa = "ისუნთქეთ ცხვირით და მოერიდეთ საცობებს.",
                bestWindowKa = bestWindowFromCycling
            )
        }

        // Walking has ~2-3x lower ventilation than intense cycling, so moderate PM10 is slightly less harsh,
        // BUT pedestrians walk right next to car exhaust pipes where NO2, CO, and PM2.5 concentrate.
        var maxPenalty = 0.0
        var weightedSum = 0.0
        var weightTotal = 0.0

        for (reading in activeReadings) {
            val v = reading.latestValue ?: continue
            val t = reading.type
            val basePenalty = computeWalkingPenalty(t, v)
            val weight = when (t) {
                PollutantType.PM25 -> 1.35
                PollutantType.NO2 -> 1.30
                PollutantType.PM10 -> 0.95
                PollutantType.O3 -> 1.00
                PollutantType.CO -> 0.95
                PollutantType.SO2 -> 0.85
            }
            weightedSum += basePenalty * weight
            weightTotal += weight
            if (basePenalty > maxPenalty) maxPenalty = basePenalty
        }

        val avgPenalty = if (weightTotal > 0) weightedSum / weightTotal else maxPenalty
        val combinedPenalty = (maxPenalty * 0.58 + avgPenalty * 0.42).coerceIn(0.0, 100.0)
        val score = (100.0 - combinedPenalty).roundToInt().coerceIn(8, 100)
        val worstLevel = activeReadings.maxByOrNull { it.level.rank }?.level ?: AqiLevel.NO_DATA

        val (verdict, summary) = when {
            score >= 82 -> "იდეალურია ფეხით სეირნობისთვის!" to
                "ჰაერი ძალიან სუფთაა. შეგიძლიათ თავისუფლად ისეირნოთ ქალაქშიც და პარკებშიც ნებისმიერი ხანგრძლივობით."
            score >= 66 -> "კარგია სეირნობისთვის" to
                "სასიამოვნო პირობებია ფეხით გასეირნებისთვის. სჯობს პარკები, სკვერები და მშვიდი ქუჩები."
            score >= 48 -> "საშუალო — აირჩიე პარკი" to
                "ჰაერი ზომიერად დაბინძურებულია. მოერიდეთ ცენტრალური გამზირების ტროტუარებს და ისეირნეთ გამწვანებულ ზონაში."
            score >= 28 -> "არასასურველია გრძელი სეირნობა" to
                "დაბინძურება მაღალია. ფეხით მოსიარულეები გამონაბოლქვის სიმაღლეზე არიან — შეზღუდეთ გარეთ ყოფნის დრო."
            else -> "სჯობს სეირნობა გადადოთ!" to
                "ჰაერი ძალიან დაბინძურებულია. ჯანმრთელობისთვის სჯობს დარჩეთ დახურულ სივრცეში, განსაკუთრებით ბავშვებსა და ხანდაზმულებს."
        }

        val durationAdvice = when {
            score >= 82 -> "60–120+ წუთი სრულიად უსაფრთხოა — მათ შორის სწრაფი სიარული (Power Walk)."
            score >= 66 -> "45–90 წუთი მშვენიერია; ცენტრალურ ქუჩებზე ეცადეთ არ შეჩერდეთ შუქნიშნებთან."
            score >= 48 -> "30–45 წუთი მშვიდი ნაბიჯით, მხოლოდ პარკში ან მანქანებისგან მოშორებით."
            score >= 28 -> "15–20 წუთამდე აუცილებელი გადაადგილება; სასეირნო გასვლა სჯობს სხვა დროს გადადოთ."
            else -> "არ არის რეკომენდებული ფეხით სეირნობა. დახურეთ ფანჯრები პიკის საათებში."
        }

        val no2High = (pollutants[PollutantType.NO2]?.level?.rank ?: 0) >= AqiLevel.MODERATE.rank
        val pmHigh = (pollutants[PollutantType.PM25]?.level?.rank ?: 0) >= AqiLevel.MODERATE.rank ||
            (pollutants[PollutantType.PM10]?.level?.rank ?: 0) >= AqiLevel.MODERATE.rank

        val areaAdvice = when {
            no2High -> "გამზირებზე მაღალია NO₂ (გამონაბოლქვი). მთავარი გზიდან 30 მეტრით შიგნით, მეორეხარისხოვან ქუჩაზე ან პარკში დაბინძურება 30–50%-ით ნაკლებია!"
            pmHigh -> "მომატებულია წვრილი ნაწილაკები (PM). აირჩიეთ ტყე-პარკები (ვაკის პარკი, ბოტანიკური, ლისი) და მოერიდეთ მშენებლობებთან ახლოს სეირნობას."
            score >= 82 -> "სუფთაა როგორც პარკები, ისე ცენტრალური სასეირნო ქუჩები და სანაპიროები."
            else -> "უპირატესობა მიანიჭეთ მწვანე ზონებს, პარკებს და შიდა ქუჩებს."
        }

        val breathingAdvice = when {
            score >= 70 -> "ისუნთქეთ მშვიდად ცხვირით (ცხვირი ბუნებრივად ფილტრავს მტვრის ნაწილაკებს). მოერიდეთ პიკის საათს (08:30–10:30, 17:30–20:00) გზის პირას."
            score >= 48 -> "ისუნთქეთ ცხვირით, მოერიდეთ სწრაფ სიარულს საცობებთან და საბავშვო ეტლით გადაადგილებას მთავარ გამზირებზე."
            else -> "გარეთ გასვლის აუცილებლობისას გამოიყენეთ FFP2 ნიღაბი და დაბრუნებისას დაიბანეთ სახე/ცხვირი."
        }

        return WalkingAssessment(
            score = score,
            level = worstLevel,
            verdictKa = verdict,
            summaryKa = summary,
            durationAdviceKa = durationAdvice,
            areaAdviceKa = areaAdvice,
            breathingAdviceKa = breathingAdvice,
            bestWindowKa = bestWindowFromCycling
        )
    }

    private fun computeWalkingPenalty(type: PollutantType, value: Double): Double {
        return when {
            value <= type.goodMax -> (value / type.goodMax) * 14.0
            value <= type.fairMax -> 14.0 + ((value - type.goodMax) / (type.fairMax - type.goodMax)) * 16.0
            value <= type.moderateMax -> 30.0 + ((value - type.fairMax) / (type.moderateMax - type.fairMax)) * 22.0
            value <= type.poorMax -> 52.0 + ((value - type.moderateMax) / (type.poorMax - type.moderateMax)) * 26.0
            else -> (78.0 + ((value - type.poorMax) / (type.poorMax.coerceAtLeast(1.0))) * 22.0).coerceAtMost(100.0)
        }
    }
}

data class WalkingSpot(
    val id: String,
    val nameKa: String,
    val cityKa: String,
    val typeKa: String,
    val noteKa: String,
    val elevationM: Int,
    val lat: Double,
    val lon: Double,
    val isGreenZone: Boolean
)

object GeorgianWalkingSpots {
    val parksAndZones: List<WalkingSpot> = listOf(
        WalkingSpot(
            id = "vake_park",
            nameKa = "ვაკის პარკი",
            cityKa = "თბილისი",
            typeKa = "დიდი პარკი • გამწვანება",
            noteKa = "ხეები ეფექტურად აკავებს ჭავჭავაძის გამზირის მტვერს; საუკეთესოა პარკის ზედა ნაწილი.",
            elevationM = 475,
            lat = 41.7115,
            lon = 44.7495,
            isGreenZone = true
        ),
        WalkingSpot(
            id = "botanical_tbilisi",
            nameKa = "თბილისის ბოტანიკური ბაღი",
            cityKa = "თბილისი",
            typeKa = "ბოტანიკური ბაღი • ხეობა",
            noteKa = "ავტოტრანსპორტისგან სრულად იზოლირებული მწვანე ოაზისი ქალაქის ცენტრში.",
            elevationM = 480,
            lat = 41.6869,
            lon = 44.8056,
            isGreenZone = true
        ),
        WalkingSpot(
            id = "lisi_walk",
            nameKa = "ლისის ტბის სანაპირო",
            cityKa = "თბილისი",
            typeKa = "ტბის პირას • ღია სივრცე",
            noteKa = "მაღლობი და ქარის ცირკულაცია ამცირებს გამონაბოლქვის დაგროვებას.",
            elevationM = 640,
            lat = 41.7442,
            lon = 44.7364,
            isGreenZone = true
        ),
        WalkingSpot(
            id = "mziuri_park",
            nameKa = "მზიურის პარკი",
            cityKa = "თბილისი",
            typeKa = "პარკი • სასეირნო ბილიკები",
            noteKa = "კარგია მშვიდი სეირნობისთვის, თუმცა პიკის საათში სჯობს პარკის შიდა სიღრმეში ყოფნა.",
            elevationM = 435,
            lat = 41.7112,
            lon = 44.7736,
            isGreenZone = true
        ),
        WalkingSpot(
            id = "dighomi_forest",
            nameKa = "დიღმის ტყე-პარკი",
            cityKa = "თბილისი",
            typeKa = "ტყე-პარკი",
            noteKa = "მრავალწლიანი ხეები და სუფთა ბილიკები დიღმის მხარეს.",
            elevationM = 445,
            lat = 41.7712,
            lon = 44.7775,
            isGreenZone = true
        ),
        WalkingSpot(
            id = "kikvidze_park",
            nameKa = "კიკვიძის პარკი",
            cityKa = "თბილისი",
            typeKa = "უბნის პარკი",
            noteKa = "ნაძალადევში ყველაზე გამწვანებული ადგილი ფეხით სეირნობისთვის.",
            elevationM = 430,
            lat = 41.7460,
            lon = 44.7918,
            isGreenZone = true
        ),
        WalkingSpot(
            id = "batumi_boulevard",
            nameKa = "ბათუმის ბულვარი",
            cityKa = "ბათუმი",
            typeKa = "ზღვისპირა ბულვარი",
            noteKa = "ზღვის ბრიზი და 7 კმ გამწვანებული სასეირნო ზოლი — ერთ-ერთი საუკეთესო ჰაერი საქართველოში.",
            elevationM = 6,
            lat = 41.6480,
            lon = 41.6225,
            isGreenZone = true
        ),
        WalkingSpot(
            id = "kutaisi_botanical",
            nameKa = "ქუთაისის ბოტანიკური ბაღი",
            cityKa = "ქუთაისი",
            typeKa = "ბოტანიკური ბაღი",
            noteKa = "მშვიდი, გამწვანებული სასეირნო სივრცე მანქანების გამონაბოლქვისგან მოშორებით.",
            elevationM = 175,
            lat = 42.2755,
            lon = 42.7125,
            isGreenZone = true
        ),
        WalkingSpot(
            id = "rustavi_park",
            nameKa = "რუსთავის კულტურისა და დასვენების პარკი",
            cityKa = "რუსთავი",
            typeKa = "დიდი პარკი • ტბა",
            noteKa = "რუსთავის ყველაზე სუფთა მწვანე ზონა, მოშორებული სამრეწველო ზონასა და მთავარ მაგისტრალებს.",
            elevationM = 345,
            lat = 41.5355,
            lon = 45.0120,
            isGreenZone = true
        ),
        WalkingSpot(
            id = "telavi_nadikvari",
            nameKa = "ნადიკვარის პარკი",
            cityKa = "თელავი",
            typeKa = "პანორამული პარკი",
            noteKa = "ალაზნის ველის ხედით, სუფთა ჰაერით და მშვიდი ბილიკებით.",
            elevationM = 740,
            lat = 41.9182,
            lon = 45.4795,
            isGreenZone = true
        ),
        WalkingSpot(
            id = "zugdidi_botanical",
            nameKa = "ზუგდიდის ბოტანიკური ბაღი",
            cityKa = "ზუგდიდი",
            typeKa = "ისტორიული ბოტანიკური ბაღი",
            noteKa = "უნიკალური ხეებით სავსე მშვიდი პარკი ქალაქის ცენტრში.",
            elevationM = 105,
            lat = 42.5122,
            lon = 41.8745,
            isGreenZone = true
        ),
        WalkingSpot(
            id = "borjomi_park",
            nameKa = "ბორჯომის ცენტრალური პარკი",
            cityKa = "ბორჯომი",
            typeKa = "კურორტის ტყე-პარკი",
            noteKa = "წიწვოვანი ტყისა და მდინარის ხეობის უსუფთავესი ჰაერი.",
            elevationM = 830,
            lat = 41.8325,
            lon = 43.3910,
            isGreenZone = true
        ),
        WalkingSpot(
            id = "kobuleti_boulevard",
            nameKa = "ქობულეთის ზღვისპირა ბულვარი",
            cityKa = "ქობულეთი",
            typeKa = "ფიჭვნარი • ზღვის სანაპირო",
            noteKa = "ფიჭვნარისა და ზღვის ბრიზის კომბინაცია იდეალურია ფეხით სეირნობისთვის.",
            elevationM = 8,
            lat = 41.8250,
            lon = 41.7745,
            isGreenZone = true
        ),
        WalkingSpot(
            id = "gori_park",
            nameKa = "ახალბაღის პარკი",
            cityKa = "გორი",
            typeKa = "ქალაქის პარკი",
            noteKa = "გორის მთავარი გამწვანებული სასეირნო ზონა მშვიდი ბილიკებით.",
            elevationM = 590,
            lat = 41.9765,
            lon = 44.1095,
            isGreenZone = true
        )
    )
}
