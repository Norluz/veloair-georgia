package ge.veloair.app.data

import android.content.Context

data class DataSourceAttribution(
    val nameKa: String,
    val providerKa: String,
    val licenseKa: String,
    val purposeKa: String,
    val url: String
)

object LegalComplianceInfo {

    const val PRIVACY_POLICY_URL =
        "https://github.com/Norluz/veloair-georgia/blob/main/PRIVACY_POLICY.md"
    const val TERMS_OF_USE_URL =
        "https://github.com/Norluz/veloair-georgia/blob/main/TERMS_OF_USE.md"

    const val GOVERNMENT_DISCLAIMER_KA =
        "ihaeri არის დამოუკიდებელი, არაოფიციალური აპლიკაცია. იგი არ წარმოადგენს და არ არის აფილირებული " +
            "საქართველოს მთავრობასთან, გარემოს დაცვისა და სოფლის მეურნეობის სამინისტროსთან, " +
            "გარემოს ეროვნულ სააგენტოსთან (air.gov.ge) ან თბილისის სატრანსპორტო კომპანიასთან (TTC). " +
            "ოფიციალური საჯარო მონაცემები გამოიყენება საინფორმაციო მიზნით შესაბამისი წყაროების მითითებით."

    const val MEDICAL_DISCLAIMER_KA =
        "ჰაერის ხარისხის შეფასებები, ველო-გასვლის, სეირნობისა და მგრძნობიარე ჯგუფებისთვის მოცემული " +
            "რეკომენდაციები ატარებს მხოლოდ საინფორმაციო ხასიათს და არ წარმოადგენს სამედიცინო რჩევას, " +
            "დიაგნოზს ან მკურნალობას. ჯანმრთელობის პრობლემების შემთხვევაში მიმართეთ ექიმს."

    const val DATA_SAFETY_SUMMARY_KA =
        "• ლოკაცია (GPS): გამოიყენება მხოლოდ უახლოესი ჰაერის სადგურის, გაჩერებების, ამინდისა და " +
            "დაყოვნების ტაიმერის საჩვენებლად. ზუსტი GPS კოორდინატები არ იყიდება და არ ეგზავნება რეკლამის სერვერებს.\n" +
            "• ლოკალური პროფილი და მონიშნული ადგილები: ინახება მხოლოდ თქვენს მოწყობილობაზე.\n" +
            "• ცოცხალი რადარი (არასავალდებულო): ჩართვისას იგზავნება მხოლოდ ანონიმური ID და ~500მ-ით დამრგვალებული კოორდინატი (ntfy.sh).\n" +
            "• რეკლამა და თრეკერები: 0 — აპლიკაციაში არ არის რეკლამა ან ანალიტიკური SDK.\n" +
            "• წაშლის უფლება: შეგიძლიათ ნებისმიერ დროს 1 კლიკით წაშალოთ ყველა ლოკალური მონაცემი."

    val SOURCES: List<DataSourceAttribution> = listOf(
        DataSourceAttribution(
            nameKa = "air.gov.ge — გარემოს ეროვნული სააგენტო (NEA)",
            providerKa = "საქართველოს გარემოს ეროვნული სააგენტო",
            licenseKa = "საჯარო მონაცემები",
            purposeKa = "ოფიციალური ჰაერის ხარისხის სადგურები (PM2.5, PM10, NO₂, O₃, SO₂, CO)",
            url = "https://air.gov.ge/"
        ),
        DataSourceAttribution(
            nameKa = "TTC — თბილისის სატრანსპორტო კომპანია",
            providerKa = "თბილისის სატრანსპორტო კომპანია",
            licenseKa = "საჯარო სატრანსპორტო API",
            purposeKa = "ავტობუსების, მიკროავტობუსებისა და მეტროს გაჩერებები, განრიგი და GPS პოზიციები",
            url = "https://transit.ttc.com.ge/"
        ),
        DataSourceAttribution(
            nameKa = "Open-Meteo",
            providerKa = "Open-Meteo GmbH",
            licenseKa = "CC BY 4.0",
            purposeKa = "ამინდის მიმდინარე მაჩვენებლები, ტემპერატურა, ნალექი, ქარი და AQI პროგნოზი",
            url = "https://open-meteo.com/"
        ),
        DataSourceAttribution(
            nameKa = "OpenStreetMap",
            providerKa = "© OpenStreetMap contributors",
            licenseKa = "ODbL 1.0",
            purposeKa = "რუკის ობიექტები, შენობები, გზები, მაღაზიები, შუქნიშნები და გეოკოდირება",
            url = "https://www.openstreetmap.org/copyright"
        ),
        DataSourceAttribution(
            nameKa = "OpenFreeMap",
            providerKa = "OpenFreeMap / OpenMapTiles",
            licenseKa = "Open Source (BSD / ODbL)",
            purposeKa = "ვექტორული რუკის ფილები და სტილი (დღე და ღამე)",
            url = "https://openfreemap.org/"
        ),
        DataSourceAttribution(
            nameKa = "Esri World Imagery & World Hillshade",
            providerKa = "Esri, Maxar, Earthstar Geographics",
            licenseKa = "Esri Attribution Terms",
            purposeKa = "სატელიტური გამოსახულება და ტოპოგრაფიული რელიეფის ფენა",
            url = "https://www.esri.com/"
        ),
        DataSourceAttribution(
            nameKa = "OSRM — მარშრუტიზაციის ძრავა",
            providerKa = "Project OSRM / OpenStreetMap",
            licenseKa = "BSD-2-Clause",
            purposeKa = "ველოსიპედისა და ფეხით სავალი ნავიგაციის მარშრუტები",
            url = "https://router.project-osrm.org/"
        ),
        DataSourceAttribution(
            nameKa = "US EPA AirNow — US AQI სტანდარტი",
            providerKa = "U.S. Environmental Protection Agency",
            licenseKa = "საჯარო მეთოდოლოგია",
            purposeKa = "ჰაერის ხარისხის ინდექსის (US AQI 0–500) გამოთვლის ფორმულები",
            url = "https://www.airnow.gov/aqi/aqi-basics/"
        ),
        DataSourceAttribution(
            nameKa = "FiraGO შრიფტი",
            providerKa = "bBox Type / Carrois Corporate",
            licenseKa = "SIL Open Font License 1.1",
            purposeKa = "ქართული და ლათინური ტიპოგრაფია",
            url = "https://github.com/bBoxType/FiraGO"
        )
    )

    fun clearAllLocalUserData(context: Context) {
        context.getSharedPreferences("ihaeri_profile_v1", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("ihaeri_stationary_v1", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("ihaeri_crowd_v2", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("veloair_alert_prefs", Context.MODE_PRIVATE).edit()
            .remove("last_temp_c")
            .remove("last_aqi_rank")
            .remove("last_air_score")
            .remove("last_pm25")
            .remove("last_lat")
            .remove("last_lon")
            .remove("last_station_code")
            .remove("last_weather_code")
            .remove("last_alert_id")
            .remove("last_alert_ts")
            .apply()
    }
}
