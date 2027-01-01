package ge.veloair.app.data

enum class UserContextMode(
    val emoji: String,
    val shortKa: String,
    val titleKa: String,
    val subtitleKa: String
) {
    HOME(
        emoji = "🏠",
        shortKa = "სახლი",
        titleKa = "სახლში ვარ",
        subtitleKa = "ფანჯრების განიავება და შიდა ჰაერი"
    ),
    CYCLING(
        emoji = "🚴",
        shortKa = "ველო",
        titleKa = "ველოსიპედით გავდივარ",
        subtitleKa = "ტემპი, ქარი, აღმართები და ნიღაბი"
    ),
    WALKING(
        emoji = "🚶",
        shortKa = "სეირნობა",
        titleKa = "ფეხით ვსეირნობ",
        subtitleKa = "პარკები, უბნები და სუნთქვა"
    ),
    TRANSPORT(
        emoji = "🚗",
        shortKa = "ტრანსპორტი",
        titleKa = "ტრანსპორტში ვარ",
        subtitleKa = "სალონის ცირკულაცია, საცობები და NO₂"
    ),
    OUTDOOR_SPORT(
        emoji = "🏃",
        shortKa = "სპორტი",
        titleKa = "გარეთ / სპორტზე ვარ",
        subtitleKa = "ვარჯიში, ოზონი და ფიზიკური დატვირთვა"
    )
}

enum class RecTone { GOOD, CAUTION, WARN, INFO }

data class ContextRecTile(
    val emoji: String,
    val title: String,
    val value: String,
    val tone: RecTone
)

data class ContextAdvice(
    val headlineKa: String,
    val summaryKa: String,
    val tiles: List<ContextRecTile>,
    val mascotEmoji: String,
    val mascotAccentHex: Long
)

object UserContextAdvisor {

    fun buildAdvice(
        mode: UserContextMode,
        station: StationData,
        weather: WeatherSnapshot?
    ): ContextAdvice {
        val score = station.cycling.score
        val walkScore = station.walking.score
        val no2High = (station.pollutants[PollutantType.NO2]?.level?.rank ?: 0) >= AqiLevel.MODERATE.rank
        val o3High = (station.pollutants[PollutantType.O3]?.level?.rank ?: 0) >= AqiLevel.MODERATE.rank
        val rainNow = (weather?.rainNext3hMm ?: 0.0) >= 0.8
        val strongWind = (weather?.windKmh ?: 0.0) >= 20.0
        val tempC = weather?.temperatureC ?: 15.0

        return when (mode) {
            UserContextMode.HOME -> {
                val (headline, summary, mascot, accent) = when {
                    score >= 75 -> Quad(
                        "გაანიავეთ სახლი თავისუფლად!",
                        "გარეთ სუფთა ჰაერია — გააღეთ ფანჯრები 20–30 წუთით შიდა სივრცის განახლებისთვის.",
                        "🏡",
                        0xFF10B981L
                    )
                    score >= 55 -> Quad(
                        "მოკლე განიავება ჯობს",
                        "ჰაერი ზომიერია — გაანიავეთ 5–10 წუთით და მოერიდეთ ქუჩის მხარეს ფანჯრების დიდხანს გაღებას.",
                        "🪟",
                        0xFF0EA5E9L
                    )
                    else -> Quad(
                        "დახურეთ ფანჯრები!",
                        "გარეთ დაბინძურებული ჰაერია — ჩართეთ ჰაერის გამწმენდი ან დახურეთ ფანჯრები პიკის საათებში.",
                        "🛡️",
                        0xFFEA580CL
                    )
                }
                val windowTile = if (rainNow) {
                    ContextRecTile("🌧️", "ფანჯრები", "დახურეთ (წვიმა)", RecTone.CAUTION)
                } else if (score >= 65) {
                    ContextRecTile("🪟", "განიავება", "გააღეთ 25 წთ", RecTone.GOOD)
                } else {
                    ContextRecTile("🪟", "განიავება", "დახურეთ", RecTone.WARN)
                }
                val purifierTile = if (score >= 65) {
                    ContextRecTile("🍃", "გამწმენდი", "არ სჭირდება", RecTone.GOOD)
                } else {
                    ContextRecTile("🌀", "გამწმენდი", "ჩართეთ რეჟიმი", RecTone.WARN)
                }
                val outsideTile = if (walkScore >= 65) {
                    ContextRecTile("🚶", "გასვლა", "მშვენიერია", RecTone.GOOD)
                } else {
                    ContextRecTile("🏠", "გასვლა", "მოიცადეთ", RecTone.CAUTION)
                }
                val clothesTile = when {
                    tempC <= 7.0 -> ContextRecTile("🧥", "ჩაცმულობა", "თბილად (${tempC.toInt()}°)", RecTone.INFO)
                    tempC <= 16.0 -> ContextRecTile("🧶", "ჩაცმულობა", "მსუბუქი ქურთუკი", RecTone.INFO)
                    else -> ContextRecTile("👕", "ჩაცმულობა", "თავისუფალი", RecTone.GOOD)
                }
                ContextAdvice(
                    headlineKa = headline,
                    summaryKa = summary,
                    tiles = listOf(windowTile, purifierTile, outsideTile, clothesTile),
                    mascotEmoji = mascot,
                    mascotAccentHex = accent
                )
            }

            UserContextMode.CYCLING -> {
                val (headline, summary, mascot, accent) = when {
                    score >= 80 && !rainNow -> Quad(
                        "იდეალური დროა ველო-გასვლისთვის!",
                        station.cycling.summaryKa,
                        "🚴",
                        0xFF10B981L
                    )
                    score >= 60 -> Quad(
                        "კარგი პირობებია ველოსიპედისთვის",
                        if (strongWind) "ქარი (${weather?.windKmh?.toInt() ?: 0} კმ/სთ) ასუფთავებს ჰაერს, თუმცა გვერდით ნაკადს მიაქციეთ ყურადღება." else station.cycling.summaryKa,
                        "🚲",
                        0xFF0D9488L
                    )
                    else -> Quad(
                        "ფრთხილად ველო-გასვლაზე!",
                        "დაბინძურებული ჰაერისას აღმართებზე სუნთქვა ძლიერდება — სჯობს მშვიდი ტემპი ან მოკლე მარშრუტი.",
                        "😷",
                        0xFFEA580CL
                    )
                }
                ContextAdvice(
                    headlineKa = headline,
                    summaryKa = summary,
                    tiles = listOf(
                        ContextRecTile(
                            "⚡",
                            "ტემპი",
                            when {
                                score >= 80 -> "ნებისმიერი"
                                score >= 60 -> "საშუალო"
                                score >= 45 -> "მშვიდი"
                                else -> "გადადეთ"
                            },
                            if (score >= 60) RecTone.GOOD else if (score >= 45) RecTone.CAUTION else RecTone.WARN
                        ),
                        ContextRecTile(
                            "💨",
                            "ქარი / გზა",
                            when {
                                rainNow -> "სველი ასფალტი"
                                strongWind -> "ქარი ${weather?.windKmh?.toInt()} კმ/სთ"
                                else -> "მშვიდი"
                            },
                            if (rainNow || strongWind) RecTone.CAUTION else RecTone.GOOD
                        ),
                        ContextRecTile(
                            "🛣️",
                            "მარშრუტი",
                            if (no2High) "პარკებით" else "ნებისმიერი",
                            if (no2High) RecTone.CAUTION else RecTone.GOOD
                        ),
                        ContextRecTile(
                            "😷",
                            "ნიღაბი",
                            if (score >= 55) "არ სჭირდება" else "FFP2 / ბაფი",
                            if (score >= 55) RecTone.GOOD else RecTone.WARN
                        )
                    ),
                    mascotEmoji = mascot,
                    mascotAccentHex = accent
                )
            }

            UserContextMode.WALKING -> {
                val (headline, summary, mascot, accent) = when {
                    walkScore >= 80 -> Quad(
                        "სასიამოვნო სეირნობის დროა!",
                        "ჰაერი სუფთაა — თავისუფლად ისეირნეთ პარკებშიც და ქალაქის ქუჩებშიც.",
                        "🚶",
                        0xFF0EA5E9L
                    )
                    walkScore >= 60 -> Quad(
                        "კარგი დროა ფეხით სეირნობისთვის",
                        "უპირატესობა მიანიჭეთ მწვანე სკვერებს, სანაპიროს და მეორეხარისხოვან ქუჩებს.",
                        "🌿",
                        0xFF10B981L
                    )
                    else -> Quad(
                        "შეზღუდეთ ხანგრძლივი სეირნობა",
                        "მოერიდეთ საცობიან გამზირებს და ისუნთქეთ მშვიდად ცხვირით; აირჩიეთ მხოლოდ პარკები.",
                        "😷",
                        0xFFEA580CL
                    )
                }
                ContextAdvice(
                    headlineKa = headline,
                    summaryKa = summary,
                    tiles = listOf(
                        ContextRecTile(
                            "⏱️",
                            "ხანგრძლივობა",
                            when {
                                walkScore >= 80 -> "60–120 წთ"
                                walkScore >= 60 -> "40–60 წთ"
                                else -> "20 წთ-მდე"
                            },
                            if (walkScore >= 60) RecTone.GOOD else RecTone.WARN
                        ),
                        ContextRecTile(
                            "🌳",
                            "სად ჯობს",
                            if (no2High || walkScore < 65) "მხოლოდ პარკი" else "ყველგან",
                            if (no2High || walkScore < 65) RecTone.CAUTION else RecTone.GOOD
                        ),
                        ContextRecTile(
                            "🫁",
                            "სუნთქვა",
                            if (walkScore >= 65) "თავისუფალი" else "ცხვირით მშვიდად",
                            if (walkScore >= 65) RecTone.GOOD else RecTone.CAUTION
                        ),
                        ContextRecTile(
                            "😷",
                            "ნიღაბი",
                            if (walkScore >= 55) "არ სჭირდება" else "FFP2 ნიღაბი",
                            if (walkScore >= 55) RecTone.GOOD else RecTone.WARN
                        )
                    ),
                    mascotEmoji = mascot,
                    mascotAccentHex = accent
                )
            }

            UserContextMode.TRANSPORT -> {
                val (headline, summary, mascot, accent) = when {
                    no2High || score < 60 -> Quad(
                        "ჩართეთ სალონის შიდა ცირკულაცია!",
                        "გზებზე და საცობებში გამონაბოლქვი (NO₂) მაღალია — დახურეთ ფანჯრები და გამოიყენეთ რეცირკულაცია.",
                        "🚗",
                        0xFFD97706L
                    )
                    else -> Quad(
                        "მშვიდი მგზავრობა!",
                        "ჰაერი გზებზეც შედარებით სუფთაა — საცობში შესვლისას მაინც სჯობს შიდა ცირკულაცია.",
                        "🚌",
                        0xFF0284C7L
                    )
                }
                ContextAdvice(
                    headlineKa = headline,
                    summaryKa = summary,
                    tiles = listOf(
                        ContextRecTile(
                            "🔄",
                            "სალონი",
                            if (no2High || score < 65) "შიდა ცირკ." else "გარე ჰაერი",
                            if (no2High || score < 65) RecTone.WARN else RecTone.GOOD
                        ),
                        ContextRecTile(
                            "🚘",
                            "ფანჯრები",
                            if (no2High || score < 65) "დახურული" else "შეიძლება ღია",
                            if (no2High || score < 65) RecTone.CAUTION else RecTone.GOOD
                        ),
                        ContextRecTile(
                            "⛽",
                            "NO₂ საფრთხე",
                            if (no2High) "მომატებული" else "დაბალი",
                            if (no2High) RecTone.WARN else RecTone.GOOD
                        ),
                        ContextRecTile(
                            "🚶",
                            "ფეხით ჯობს?",
                            if (walkScore >= 70 && !rainNow) "კი, სუფთაა!" else "ტრანსპორტით",
                            if (walkScore >= 70 && !rainNow) RecTone.GOOD else RecTone.INFO
                        )
                    ),
                    mascotEmoji = mascot,
                    mascotAccentHex = accent
                )
            }

            UserContextMode.OUTDOOR_SPORT -> {
                val (headline, summary, mascot, accent) = when {
                    score >= 82 && !o3High -> Quad(
                        "სრული თავისუფლება ვარჯიშისთვის!",
                        "ჰაერი იდეალურია სირბილის, ინტერვალებისა და მაღალი პულსისთვის.",
                        "🏃",
                        0xFF10B981L
                    )
                    score >= 60 -> Quad(
                        "ზომიერი დატვირთვა რეკომენდებულია",
                        if (o3High) "ოზონი მომატებულია — სჯობს ჩრდილიანი ზონა და დილა/საღამო." else "ინტენსიური სპრინტები შეცვალეთ სტაბილური ტემპით.",
                        "💪",
                        0xFF0EA5E9L
                    )
                    else -> Quad(
                        "გადაიტანეთ ვარჯიში დარბაზში!",
                        "მაღალი დატვირთვისას ფილტვები 8–10× მეტ დაბინძურებულ ჰაერს ისუნთქავს — დღეს დახურული დარბაზი ჯობს.",
                        "🏋️",
                        0xFFDC2626L
                    )
                }
                ContextAdvice(
                    headlineKa = headline,
                    summaryKa = summary,
                    tiles = listOf(
                        ContextRecTile(
                            "❤️",
                            "ინტენსივობა",
                            when {
                                score >= 82 -> "მაქსიმალური"
                                score >= 60 -> "ზონა 2–3"
                                else -> "დაბალი / დარბ."
                            },
                            if (score >= 60) RecTone.GOOD else RecTone.WARN
                        ),
                        ContextRecTile(
                            "☀️",
                            "ოზონი (O₃)",
                            if (o3High) "მაღალია" else "ნორმაშია",
                            if (o3High) RecTone.CAUTION else RecTone.GOOD
                        ),
                        ContextRecTile(
                            "📍",
                            "ლოკაცია",
                            if (score >= 70) "ღია სივრცე" else "დარბაზი",
                            if (score >= 70) RecTone.GOOD else RecTone.WARN
                        ),
                        ContextRecTile(
                            "💧",
                            "წყალი",
                            if (tempC >= 20) "ბევრი წყალი" else "საკმარისი",
                            RecTone.INFO
                        )
                    ),
                    mascotEmoji = mascot,
                    mascotAccentHex = accent
                )
            }
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
