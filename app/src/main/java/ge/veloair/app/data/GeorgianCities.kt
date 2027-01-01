package ge.veloair.app.data

data class GeorgianCity(
    val nameKa: String,
    val regionKa: String,
    val lat: Double,
    val lon: Double,
    val elevationM: Int
)

object GeorgianCities {
    val all: List<GeorgianCity> = listOf(
        GeorgianCity("თბილისი", "თბილისი", 41.7151, 44.7871, 440),
        GeorgianCity("ბათუმი", "აჭარა", 41.6461, 41.6405, 8),
        GeorgianCity("ქუთაისი", "იმერეთი", 42.2679, 42.6946, 150),
        GeorgianCity("რუსთავი", "ქვემო ქართლი", 41.5495, 44.9932, 350),
        GeorgianCity("გორი", "შიდა ქართლი", 41.9842, 44.1158, 588),
        GeorgianCity("ზუგდიდი", "სამეგრელო", 42.5088, 41.8709, 100),
        GeorgianCity("ფოთი", "სამეგრელო", 42.1462, 41.6719, 3),
        GeorgianCity("თელავი", "კახეთი", 41.9198, 45.4731, 720),
        GeorgianCity("ახალციხე", "სამცხე-ჯავახეთი", 41.6390, 42.9826, 1000),
        GeorgianCity("ზესტაფონი", "იმერეთი", 42.1100, 43.0525, 160),
        GeorgianCity("ოზურგეთი", "გურია", 41.9244, 42.0068, 80),
        GeorgianCity("ქობულეთი", "აჭარა", 41.8214, 41.7753, 10),
        GeorgianCity("ბორჯომი", "სამცხე-ჯავახეთი", 41.8427, 43.3897, 820),
        GeorgianCity("ბაკურიანი", "სამცხე-ჯავახეთი", 41.7497, 43.5325, 1700),
        GeorgianCity("გუდაური", "მცხეთა-მთიანეთი", 42.4779, 44.4762, 2196),
        GeorgianCity("მესტია", "სვანეთი", 43.0458, 42.7278, 1500),
        GeorgianCity("მცხეთა", "მცხეთა-მთიანეთი", 41.8451, 44.7187, 460),
        GeorgianCity("კასპი", "შიდა ქართლი", 41.9252, 44.4257, 560),
        GeorgianCity("გარდაბანი", "ქვემო ქართლი", 41.4605, 45.0928, 300),
        GeorgianCity("მარნეული", "ქვემო ქართლი", 41.4759, 44.8089, 420),
        GeorgianCity("სიღნაღი", "კახეთი", 41.6184, 45.9217, 790),
        GeorgianCity("აბასთუმანი", "სამცხე-ჯავახეთი", 41.7525, 42.8336, 1300),
        GeorgianCity("ამბროლაური", "რაჭა", 42.5211, 43.1622, 550)
    )

    fun findByName(nameKa: String): GeorgianCity? =
        all.firstOrNull { it.nameKa.equals(nameKa, ignoreCase = true) }

    fun buildSyntheticStationForCity(city: GeorgianCity, allStations: List<StationData>): StationData? {
        val est = AirInterpolator.estimateForPoint(
            lat = city.lat,
            lon = city.lon,
            labelKa = "${city.nameKa} (შეფასება ~)",
            stations = allStations,
            targetElevationM = city.elevationM
        ) ?: return null

        val lastUpdated = est.estimatedPollutants.values.mapNotNull { it.latestTimestamp }.maxOrNull()
        return StationData(
            id = -city.nameKa.hashCode(),
            code = "EST",
            municipalityId = 0,
            cityKa = city.nameKa,
            addressKa = "${city.nameKa} • უახლოესი სადგური: ${est.nearestStationName} (${String.format("%.1f", est.nearestStationDistanceKm)} კმ)",
            lat = city.lat,
            lon = city.lon,
            elevationM = city.elevationM,
            pollutants = est.estimatedPollutants,
            overallLevel = est.overallLevel,
            lastUpdated = lastUpdated,
            cycling = est.cycling,
            walking = est.walking
        )
    }
}
