package ge.veloair.app.data

import androidx.compose.ui.graphics.Color
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

val GEORGIA_ZONE: ZoneId = ZoneId.of("Asia/Tbilisi")

fun nowGeorgia(): ZonedDateTime = ZonedDateTime.now(GEORGIA_ZONE)

enum class AqiLevel(
    val rank: Int,
    val labelKa: String,
    val shortKa: String,
    val color: Color,
    val onColor: Color,
    val healthAdviceKa: String,
    val sensitiveAdviceKa: String
) {
    GOOD(
        rank = 1,
        labelKa = "ძალიან კარგი",
        shortKa = "ძალიან კარგი",
        color = Color(0xFF059669),
        onColor = Color(0xFFFFFFFF),
        healthAdviceKa = "ჰაერის ხარისხი იდეალურია. ყველანაირი გარე აქტივობა და ინტენსიური სპორტი სრულიად უსაფრთხოა.",
        sensitiveAdviceKa = "მგრძნობიარე ჯგუფებისთვის (ბავშვები, ხანდაზმულები, ასთმის მქონე პირები) შეზღუდვა არ არსებობს."
    ),
    FAIR(
        rank = 2,
        labelKa = "კარგი",
        shortKa = "კარგი",
        color = Color(0xFF16A34A),
        onColor = Color(0xFFFFFFFF),
        healthAdviceKa = "ჰაერის ხარისხი კარგია და დაბალი რისკის შემცველია. თავისუფლად შეგიძლიათ ისეირნოთ და ივარჯიშოთ გარეთ.",
        sensitiveAdviceKa = "განსაკუთრებით მგრძნობიარე პირებმა ყურადღება მიაქციონ სიმპტომებს ხანგრძლივი დატვირთვისას."
    ),
    MODERATE(
        rank = 3,
        labelKa = "საშუალო",
        shortKa = "საშუალო",
        color = Color(0xFFD97706),
        onColor = Color(0xFFFFFFFF),
        healthAdviceKa = "ჰაერი ზომიერად დაბინძურებულია. უმეტესობისთვის მისაღებია, თუმცა ხანგრძლივი ინტენსიური ვარჯიში არასასურველია.",
        sensitiveAdviceKa = "მგრძნობიარე ჯგუფებმა შეამცირონ გარეთ ინტენსიური ფიზიკური აქტივობა."
    ),
    POOR(
        rank = 4,
        labelKa = "ცუდი",
        shortKa = "ცუდი",
        color = Color(0xFFEA580C),
        onColor = Color(0xFFFFFFFF),
        healthAdviceKa = "დაბინძურების მაღალი დონეა. შეამცირეთ გარეთ ყოფნის დრო და მოერიდეთ ფიზიკურ დატვირთვას.",
        sensitiveAdviceKa = "მგრძნობიარე ჯგუფებმა მოერიდონ გარეთ გასვლას და დახურონ ფანჯრები პიკის საათებში."
    ),
    VERY_POOR(
        rank = 5,
        labelKa = "ძალიან ცუდი",
        shortKa = "ძალიან ცუდი",
        color = Color(0xFFDC2626),
        onColor = Color(0xFFFFFFFF),
        healthAdviceKa = "ჯანმრთელობისთვის საშიში დონეა! მოერიდეთ გარეთ ფიზიკურ აქტივობას და დარჩით დახურულ სივრცეში.",
        sensitiveAdviceKa = "მგრძნობიარე ჯგუფებმა აუცილებლად თავი შეიკავონ გარეთ გასვლისგან და გამოიყენონ ჰაერის გამწმენდი."
    ),
    NO_DATA(
        rank = 0,
        labelKa = "მონაცემი არ არის",
        shortKa = "უცნობი",
        color = Color(0xFF64748B),
        onColor = Color(0xFFFFFFFF),
        healthAdviceKa = "ამ სადგურზე მიმდინარე საათის გაზომვები დროებით მიუწვდომელია.",
        sensitiveAdviceKa = "გთხოვთ შეამოწმოთ უახლოესი აქტიური სადგური."
    )
}

enum class PollutantType(
    val apiNames: List<String>,
    val symbol: String,
    val nameKa: String,
    val unitKa: String,
    val descriptionKa: String,
    val cyclingImpactKa: String,
    val goodMax: Double,
    val fairMax: Double,
    val moderateMax: Double,
    val poorMax: Double,
    val scaleMax: Double
) {
    PM25(
        apiNames = listOf("PM2.5", "PM25"),
        symbol = "PM2.5",
        nameKa = "წვრილი ნაწილაკები (PM2.5)",
        unitKa = "მკგ/მ³",
        descriptionKa = "2.5 მიკრონზე მცირე ზომის ნაწილაკები, რომლებიც ღრმად აღწევს ფილტვებსა და სისხლში.",
        cyclingImpactKa = "ველოსიპედით სწრაფი სიარულისას სუნთქვა 5–10-ჯერ ინტენსიურია, ამიტომ მაღალი PM2.5 ყველაზე საზიანოა ფილტვებისთვის.",
        goodMax = 10.0,
        fairMax = 20.0,
        moderateMax = 25.0,
        poorMax = 50.0,
        scaleMax = 75.0
    ),
    PM10(
        apiNames = listOf("PM10"),
        symbol = "PM10",
        nameKa = "მყარი ნაწილაკები (PM10)",
        unitKa = "მკგ/მ³",
        descriptionKa = "გზის მტვერი, სამშენებლო მტვერი და სატრანსპორტო ნაწილაკები.",
        cyclingImpactKa = "მაღალი PM10 იწვევს ყელისა და სასუნთქი გზების გაღიზიანებას, განსაკუთრებით ქარიან ამინდში და გზატკეცილებზე.",
        goodMax = 20.0,
        fairMax = 35.0,
        moderateMax = 50.0,
        poorMax = 100.0,
        scaleMax = 150.0
    ),
    NO2(
        apiNames = listOf("NO2", "NO₂"),
        symbol = "NO₂",
        nameKa = "აზოტის დიოქსიდი",
        unitKa = "მკგ/მ³",
        descriptionKa = "ძირითადად ავტოტრანსპორტის გამონაბოლქვისგან წარმოქმნილი აირი.",
        cyclingImpactKa = "საცობებსა და ცენტრალურ გამზირებზე NO₂ მკვეთრად იმატებს. ველოთი მოერიდეთ გადატვირთულ გზებს.",
        goodMax = 40.0,
        fairMax = 100.0,
        moderateMax = 200.0,
        poorMax = 400.0,
        scaleMax = 400.0
    ),
    O3(
        apiNames = listOf("O3", "O₃"),
        symbol = "O₃",
        nameKa = "მიწისპირა ოზონი",
        unitKa = "მკგ/მ³",
        descriptionKa = "მზის სხივებისა და გამონაბოლქვის რეაქციით წარმოქმნილი აირი, პიკს აღწევს შუადღეს.",
        cyclingImpactKa = "მაღალი ოზონი ამცირებს ფილტვების გამტარობას და იწვევს ხველას. სჯობს დილით ადრე ან საღამოს კატაობა.",
        goodMax = 80.0,
        fairMax = 120.0,
        moderateMax = 180.0,
        poorMax = 240.0,
        scaleMax = 260.0
    ),
    SO2(
        apiNames = listOf("SO2", "SO₂"),
        symbol = "SO₂",
        nameKa = "გოგირდის დიოქსიდი",
        unitKa = "მკგ/მ³",
        descriptionKa = "წარმოიქმნება საწვავის წვისა და სამრეწველო პროცესების შედეგად.",
        cyclingImpactKa = "სწრაფად აღიზიანებს სასუნთქ გზებს მაღალი დატვირთვის დროს, განსაკუთრებით ასთმის მქონე ველოსიპედისტებში.",
        goodMax = 100.0,
        fairMax = 200.0,
        moderateMax = 350.0,
        poorMax = 500.0,
        scaleMax = 500.0
    ),
    CO(
        apiNames = listOf("CO"),
        symbol = "CO",
        nameKa = "ნახშირჟანგი",
        unitKa = "მგ/მ³",
        descriptionKa = "უსუნო აირი სატრანსპორტო გამონაბოლქვიდან და არასრული წვიდან.",
        cyclingImpactKa = "ამცირებს ჟანგბადის მიწოდებას კუნთებისთვის, რაც ველო-გასვლისას სწრაფ დაღლილობას იწვევს.",
        goodMax = 5.0,
        fairMax = 7.0,
        moderateMax = 10.0,
        poorMax = 15.0,
        scaleMax = 20.0
    );

    fun evaluateLevel(value: Double?): AqiLevel {
        if (value == null || !value.isFinite() || value < 0.0 || value > 100_000.0) return AqiLevel.NO_DATA
        return when {
            value <= goodMax -> AqiLevel.GOOD
            value <= fairMax -> AqiLevel.FAIR
            value <= moderateMax -> AqiLevel.MODERATE
            value <= poorMax -> AqiLevel.POOR
            else -> AqiLevel.VERY_POOR
        }
    }

    companion object {
        fun fromApiName(raw: String): PollutantType? {
            val cleaned = raw.trim().uppercase()
            return entries.firstOrNull { type ->
                type.apiNames.any { it.equals(cleaned, ignoreCase = true) }
            }
        }
    }
}

data class HourlyPoint(
    val timestamp: LocalDateTime,
    val value: Double
)

data class PollutantReading(
    val type: PollutantType,
    val latestValue: Double?,
    val latestTimestamp: LocalDateTime?,
    val level: AqiLevel,
    val hourlySeries: List<HourlyPoint>
)

data class CyclingAssessment(
    val score: Int,
    val level: AqiLevel,
    val verdictKa: String,
    val summaryKa: String,
    val intensityAdviceKa: String,
    val routeAdviceKa: String,
    val protectionAdviceKa: String,
    val bestWindowKa: String,
    val dominantPollutant: PollutantType?
)

data class StationData(
    val id: Int,
    val code: String,
    val municipalityId: Int,
    val cityKa: String,
    val addressKa: String,
    val lat: Double,
    val lon: Double,
    val elevationM: Int?,
    val pollutants: Map<PollutantType, PollutantReading>,
    val overallLevel: AqiLevel,
    val lastUpdated: LocalDateTime?,
    val cycling: CyclingAssessment,
    val walking: WalkingAssessment
) {
    fun displayName(): String {
        return if (addressKa.isNotBlank()) addressKa else "$cityKa ($code)"
    }
}

data class PieSummary365(
    val good: Int,
    val fair: Int,
    val moderate: Int,
    val poor: Int,
    val veryPoor: Int,
    val noData: Int
) {
    val total: Int get() = good + fair + moderate + poor + veryPoor + noData
}

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val publishedAtKa: String
)

private val TIME_FMT_SHORT = DateTimeFormatter.ofPattern("HH:mm")
private val DATE_TIME_FMT_KA = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm")

fun LocalDateTime?.formatGeorgiaTime(): String {
    if (this == null) return "—"
    return "${this.format(DATE_TIME_FMT_KA)} (თბილისი)"
}

fun LocalDateTime.formatHourShort(): String = this.format(TIME_FMT_SHORT)
