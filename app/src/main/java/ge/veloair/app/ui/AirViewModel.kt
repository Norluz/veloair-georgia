package ge.veloair.app.ui

import android.app.Application
import android.content.Context
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ge.veloair.app.BuildConfig
import ge.veloair.app.alerts.AirMonitorService
import ge.veloair.app.alerts.AlertSoundManager
import ge.veloair.app.alerts.AlertSoundPreset
import ge.veloair.app.alerts.VeloNotificationHelper
import ge.veloair.app.data.AirGovApi
import ge.veloair.app.data.AirInterpolator
import ge.veloair.app.data.AlertPreferences
import ge.veloair.app.data.AlertSettings
import ge.veloair.app.data.AlertSeverity
import ge.veloair.app.data.AppReleaseInfo
import ge.veloair.app.data.AppUpdater
import ge.veloair.app.data.ChangeAlert
import ge.veloair.app.data.DeviceLocationHelper
import ge.veloair.app.data.DwellStatus
import ge.veloair.app.data.EmojiHelper
import ge.veloair.app.data.GeorgianCities
import ge.veloair.app.data.HourlyPoint
import ge.veloair.app.data.LegalComplianceInfo
import ge.veloair.app.data.LiveCrowdRadar
import ge.veloair.app.data.LiveCrowdSummary
import ge.veloair.app.data.LiveUserActivity
import ge.veloair.app.data.PieSummary365
import ge.veloair.app.data.PinnedDwellSpot
import ge.veloair.app.data.PlaceGeocoder
import ge.veloair.app.data.PointAirEstimate
import ge.veloair.app.data.PollutantType
import ge.veloair.app.data.PreferredActivity
import ge.veloair.app.data.SensitivityProfile
import ge.veloair.app.data.StationData
import ge.veloair.app.data.StationaryTracker
import ge.veloair.app.data.UsAqiCalculator
import ge.veloair.app.data.UserContextMode
import ge.veloair.app.data.UserProfile
import ge.veloair.app.data.UserProfileStore
import ge.veloair.app.data.WeatherApi
import ge.veloair.app.data.WeatherSnapshot
import ge.veloair.app.data.nowGeorgia
import ge.veloair.app.widget.IhaeriWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.format.DateTimeFormatter

enum class AppTab(val titleKa: String) {
    HOME("მთავარი"),
    CLIMBS("მარშრუტები"),
    MAP("რუკა"),
    STATIONS("სადგურები"),
    GUIDE("რჩევები")
}

enum class ActivityMode(val labelKa: String) {
    CYCLING("ველო-გასვლა"),
    WALKING("ფეხით სეირნობა")
}

data class StationDetailsState(
    val station: StationData,
    val isLoading: Boolean = true,
    val pie365: PieSummary365? = null,
    val chart30d: Map<PollutantType, List<HourlyPoint>> = emptyMap(),
    val error: String? = null
)

data class UpdateUiState(
    val availableRelease: AppReleaseInfo? = null,
    val showDialog: Boolean = false,
    val isChecking: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedApk: File? = null,
    val statusMessageKa: String? = null,
    val lastCheckedKa: String? = null,
    val needsInstallPermissionHint: Boolean = false
)

data class AirUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorKa: String? = null,
    val stations: List<StationData> = emptyList(),
    val selectedCity: String = "თბილისი",
    val selectedStationCode: String? = null,
    val activeTab: AppTab = AppTab.HOME,
    val activityMode: ActivityMode = ActivityMode.CYCLING,
    val mapFilterPollutant: PollutantType? = null,
    val mapFocusTarget: PointAirEstimate? = null,
    val focusMapBusSearch: Boolean = false,
    val stationDetails: StationDetailsState? = null,
    val updateState: UpdateUiState = UpdateUiState(),
    val weather: WeatherSnapshot? = null,
    val activeAlertPopup: ChangeAlert? = null,
    val recentScorePopup: ChangeAlert? = null,
    val alertSettings: AlertSettings = AlertSettings(),
    val userProfile: UserProfile = UserProfile(),
    val userLatLon: Pair<Double, Double>? = null,
    val userLocationStation: StationData? = null,
    val liveUserActivity: LiveUserActivity = LiveUserActivity.NONE,
    val crowdSummary: LiveCrowdSummary? = null,
    val userContextMode: UserContextMode = UserContextMode.HOME,
    val showContextPicker: Boolean = true,
    val isLocationPermissionGranted: Boolean = true,
    val isLocationServiceEnabled: Boolean = true,
    val locationPromptDismissed: Boolean = false,
    val isDarkTheme: Boolean = false,
    val dwellStatus: DwellStatus? = null,
    val pinnedDwellSpots: List<PinnedDwellSpot> = emptyList()
) {
    val cities: List<String> by lazy {
        val official = stations.map { it.cityKa }.distinct().sortedWith(
            compareBy<String> { if (it == "თბილისი") 0 else 1 }.thenBy { it }
        )
        val extras = GeorgianCities.all.map { it.nameKa }.filter { it !in official }
        val gpsPrefix = if (userLocationStation != null) listOf("ჩემი ლოკაცია") else emptyList()
        gpsPrefix + official + extras + listOf("ყველა")
    }

    val filteredStations: List<StationData> by lazy {
        if (selectedCity == "ჩემი ლოკაცია") listOfNotNull(userLocationStation)
        else if (selectedCity == "ყველა") stations
        else {
            val official = stations.filter { it.cityKa == selectedCity }
            if (official.isNotEmpty()) official
            else {
                val gCity = GeorgianCities.findByName(selectedCity)
                val synthetic = gCity?.let { GeorgianCities.buildSyntheticStationForCity(it, stations) }
                listOfNotNull(synthetic)
            }
        }
    }

    val selectedStation: StationData? by lazy {
        val pool = filteredStations.ifEmpty { stations }
        pool.firstOrNull { it.code == selectedStationCode }
            ?: pool.maxByOrNull { it.cycling.score }
            ?: stations.firstOrNull()
    }

    val cleanestInCity: StationData? by lazy {
        filteredStations.filter { it.cycling.score > 0 }.maxByOrNull { it.cycling.score }
    }

    val cleanestNationwide: StationData? by lazy {
        stations.filter { it.cycling.score > 0 }.maxByOrNull { it.cycling.score }
    }

    val mostPollutedNow: List<StationData> by lazy {
        val officialInCity = stations.filter {
            (selectedCity == "ყველა" || selectedCity == "ჩემი ლოკაცია" || it.cityKa == selectedCity) &&
                it.cycling.score > 0
        }
        val pool = if (officialInCity.size >= 2) officialInCity else stations.filter { it.cycling.score > 0 }
        pool.sortedBy { it.cycling.score }.take(4)
    }
}

class AirViewModel(application: Application) : AndroidViewModel(application) {

    private val api = AirGovApi()
    private val updater = AppUpdater()
    private val alertPrefs = AlertPreferences(application)
    private val profileStore = UserProfileStore(application)

    private val _uiState = MutableStateFlow(
        AirUiState(
            selectedCity = alertPrefs.getSelectedCity(),
            alertSettings = alertPrefs.loadSettings(),
            userProfile = profileStore.load(),
            isDarkTheme = alertPrefs.isDarkTheme(),
            dwellStatus = StationaryTracker.loadCurrentDwell(application),
            pinnedDwellSpots = StationaryTracker.loadPinnedSpots(application)
        )
    )
    val uiState: StateFlow<AirUiState> = _uiState.asStateFlow()

    private val _liveClockKa = MutableStateFlow("")
    val liveClockKa: StateFlow<String> = _liveClockKa.asStateFlow()

    private val isAppInForeground = MutableStateFlow(true)
    private var userManuallyPickedCity = false
    private var lastAutoUpdateCheckMs: Long = 0L
    private var stationsJob: Job? = null
    private var weatherJob: Job? = null
    private var locationJob: Job? = null
    private var detailsJob: Job? = null

    private fun pickNearestOrBestCode(pool: List<StationData>, userLatLon: Pair<Double, Double>?): String? {
        if (pool.isEmpty()) return null
        return if (userLatLon != null) {
            pool.minByOrNull {
                AirInterpolator.haversineKm(userLatLon.first, userLatLon.second, it.lat, it.lon)
            }?.code
        } else {
            pool.maxByOrNull { it.cycling.score }?.code
        }
    }

    init {
        VeloNotificationHelper.ensureChannel(application)
        VeloNotificationHelper.schedulePeriodicChecks(application)
        syncBackgroundMonitor(application)
        viewModelScope.launch(Dispatchers.IO) {
            AppUpdater.cleanupOldApks(application)
        }
        viewModelScope.launch {
            AirMonitorService.latestAlert.collect { incoming ->
                if (incoming != null && _uiState.value.activeAlertPopup?.id != incoming.id) {
                    _uiState.update {
                        it.copy(
                            activeAlertPopup = incoming,
                            recentScorePopup = if (incoming.score != null) incoming else it.recentScorePopup
                        )
                    }
                }
            }
        }
        loadStations(isManualRefresh = false)
        checkForAppUpdate(userInitiated = false)
        startAutoRefreshLoop()
    }

    fun shouldAutoPromptBatteryOpt(): Boolean =
        !BuildConfig.IS_PLAY_STORE_BUILD && !alertPrefs.hasRequestedBatteryOpt()

    fun markBatteryOptPrompted() {
        alertPrefs.markBatteryOptRequested()
    }

    fun syncBackgroundMonitor(context: Context) {
        // Always stop the permanent silent foreground status notification;
        // keep periodic background checks active whenever notification permission is granted
        // so important app update alerts arrive even when air popups are muted.
        AirMonitorService.stop(context)
        AirMonitorService.cancelStatusNotification(context)
        if (VeloNotificationHelper.hasNotificationPermission(context)) {
            VeloNotificationHelper.schedulePeriodicChecks(context)
        } else {
            VeloNotificationHelper.cancelPeriodicChecks(context)
        }
    }

    fun setAppInForeground(inForeground: Boolean) {
        val wasInBackground = !isAppInForeground.value
        isAppInForeground.value = inForeground
        if (inForeground) {
            _liveClockKa.value = nowGeorgia().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
            if (wasInBackground && !_uiState.value.isLoading && !_uiState.value.isRefreshing) {
                loadStations(isManualRefresh = true)
            }
            if (wasInBackground && System.currentTimeMillis() - lastAutoUpdateCheckMs > 60_000L) {
                checkForAppUpdate(userInitiated = false)
            }
        }
    }

    private fun startAutoRefreshLoop() {
        // Live 1-second Georgia clock ticker (only ticks in foreground)
        viewModelScope.launch {
            val secFmt = DateTimeFormatter.ofPattern("HH:mm:ss")
            while (true) {
                if (isAppInForeground.value) {
                    _liveClockKa.value = nowGeorgia().format(secFmt)
                }
                delay(1000L)
            }
        }
        // Automatic live data sync every 30 seconds + update check every 5 minutes while open
        viewModelScope.launch {
            var tick = 0
            while (true) {
                delay(30_000L)
                tick++
                if (isAppInForeground.value && !_uiState.value.isLoading && !_uiState.value.isRefreshing) {
                    loadStations(isManualRefresh = true)
                    updateStationaryFromCurrentCoords()
                }
                if (isAppInForeground.value && tick % 10 == 0) {
                    checkForAppUpdate(userInitiated = false)
                }
            }
        }
    }

    fun loadStations(isManualRefresh: Boolean = true) {
        stationsJob?.cancel()
        stationsJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isManualRefresh && it.stations.isEmpty(),
                    isRefreshing = isManualRefresh,
                    errorKa = null
                )
            }
            try {
                val stations = api.fetchAllStations48h()
                _uiState.update { current ->
                    val hasTbilisi = stations.any { it.cityKa == "თბილისი" }
                    val city = when {
                        current.selectedCity == "ჩემი ლოკაცია" -> "ჩემი ლოკაცია"
                        current.selectedCity == "ყველა" -> "ყველა"
                        stations.any { it.cityKa == current.selectedCity } -> current.selectedCity
                        GeorgianCities.findByName(current.selectedCity) != null -> current.selectedCity
                        hasTbilisi -> "თბილისი"
                        else -> "ყველა"
                    }
                    val chosenCode = if (city == "ჩემი ლოკაცია") {
                        "GPS"
                    } else {
                        val officialPool = if (city == "ყველა") stations else stations.filter { it.cityKa == city }
                        current.selectedStationCode?.takeIf { code ->
                            officialPool.any { it.code == code }
                        } ?: pickNearestOrBestCode(officialPool, current.userLatLon) ?: "EST"
                    }

                    current.copy(
                        isLoading = false,
                        isRefreshing = false,
                        stations = stations,
                        selectedCity = city,
                        selectedStationCode = chosenCode,
                        errorKa = if (stations.isEmpty()) "სადგურების მონაცემები ვერ მოიძებნა." else null
                    )
                }
                _uiState.value.selectedStation?.let { fetchWeatherAndCheckAlerts(it) }
                if (DeviceLocationHelper.hasLocationPermission(getApplication())) {
                    refreshUserLocation(
                        switchToMyLocation = !userManuallyPickedCity || _uiState.value.selectedCity == "ჩემი ლოკაცია"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorKa = "მონაცემების ჩატვირთვა ვერ მოხერხდა. შეამოწმეთ ინტერნეტი.\n(${e.message ?: "უცნობი შეცდომა"})"
                    )
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun setActivityMode(mode: ActivityMode) {
        _uiState.update { it.copy(activityMode = mode) }
    }

    fun selectUserContext(mode: UserContextMode) {
        val mappedActivity = if (mode == UserContextMode.WALKING) ActivityMode.WALKING else ActivityMode.CYCLING
        _uiState.update {
            it.copy(
                userContextMode = mode,
                showContextPicker = false,
                activityMode = mappedActivity
            )
        }
    }

    fun openContextPicker() {
        _uiState.update { it.copy(showContextPicker = true) }
    }

    fun dismissContextPicker() {
        _uiState.update { it.copy(showContextPicker = false) }
    }

    fun refreshLocationStatus(context: Context) {
        val perm = DeviceLocationHelper.hasLocationPermission(context)
        val enabled = DeviceLocationHelper.isLocationEnabled(context)
        val prev = _uiState.value
        val wasUnavailable = !prev.isLocationPermissionGranted || !prev.isLocationServiceEnabled
        val ready = perm && enabled
        _uiState.update {
            it.copy(
                isLocationPermissionGranted = perm,
                isLocationServiceEnabled = enabled,
                locationPromptDismissed = if (ready) false else it.locationPromptDismissed
            )
        }
        if (ready && (wasUnavailable || prev.userLatLon == null)) {
            refreshUserLocation(switchToMyLocation = !userManuallyPickedCity || prev.selectedCity == "ჩემი ლოკაცია")
        }
    }

    fun dismissLocationPrompt() {
        _uiState.update { it.copy(locationPromptDismissed = true) }
    }

    fun selectCity(city: String) {
        if (city == "ჩემი ლოკაცია") {
            userManuallyPickedCity = false
            alertPrefs.saveSelectedCity("ჩემი ლოკაცია")
            refreshUserLocation(switchToMyLocation = true)
            return
        }
        userManuallyPickedCity = true
        alertPrefs.saveSelectedCity(city)
        _uiState.update { current ->
            val officialPool = if (city == "ყველა") current.stations else current.stations.filter { it.cityKa == city }
            val bestCode = pickNearestOrBestCode(officialPool, current.userLatLon) ?: "EST"
            current.copy(selectedCity = city, selectedStationCode = bestCode)
        }
        _uiState.value.selectedStation?.let { fetchWeatherAndCheckAlerts(it) }
    }

    fun selectStation(station: StationData) {
        userManuallyPickedCity = true
        _uiState.update {
            it.copy(
                selectedCity = if (it.selectedCity == "ყველა") "ყველა" else station.cityKa,
                selectedStationCode = station.code
            )
        }
        fetchWeatherAndCheckAlerts(station)
    }

    private fun fetchWeatherAndCheckAlerts(station: StationData) {
        weatherJob?.cancel()
        weatherJob = viewModelScope.launch {
            val prevTemp = alertPrefs.getLastTempC()
            val prevAqi = alertPrefs.getLastAqiRank()
            val prevScore = alertPrefs.getLastAirScore()
            val prevPm25 = alertPrefs.getLastPm25()
            val prevCode = alertPrefs.getLastStationCode()
            val sameLocation = prevCode == null || prevCode == station.code
            val weather = WeatherApi.fetchWeather(station.lat, station.lon)
            val settings = _uiState.value.alertSettings

            val alerts = if (settings.popupsEnabled) {
                WeatherApi.detectAlerts(
                    weather = weather,
                    prevTempC = prevTemp,
                    station = station,
                    prevAqiRank = prevAqi,
                    tempAlertsEnabled = settings.tempAlertsEnabled,
                    airAlertsEnabled = settings.airAlertsEnabled,
                    prevAirScore = prevScore,
                    prevPm25 = prevPm25,
                    sameLocation = sameLocation,
                    prevWeatherCode = alertPrefs.getLastWeatherCode()
                )
            } else {
                emptyList()
            }

            val freshAlert = alerts.firstOrNull { alertPrefs.tryAcquireAlertSlot(it.id) }
            if (freshAlert != null) {
                AlertSoundManager.play(getApplication(), settings.soundPreset)
                VeloNotificationHelper.showSystemNotification(getApplication(), freshAlert)
            }

            val pm25Now = station.pollutants[PollutantType.PM25]?.latestValue
            val usAqiRes = UsAqiCalculator.computeForStation(
                station = station,
                fallbackOpenMeteoAqi = weather?.openMeteoUsAqi,
                fallbackOpenMeteoPm25 = weather?.openMeteoPm25
            )
            alertPrefs.saveSnapshot(
                tempC = weather?.temperatureC,
                aqiRank = station.overallLevel.rank,
                lat = station.lat,
                lon = station.lon,
                stationCode = station.code,
                airScore = usAqiRes.aqi,
                pm25 = pm25Now,
                weatherCode = weather?.weatherCode
            )

            val crowd = LiveCrowdRadar.fetchLiveCountsForCity(
                context = getApplication(),
                cityKa = _uiState.value.selectedCity,
                station = station,
                weather = weather,
                localActivity = _uiState.value.liveUserActivity
            )

            // Sync Android Home Screen Widget immediately with official 2024 US AQI
            val pm25 = station.pollutants[PollutantType.PM25]?.latestValue
            val tempPart = weather?.let {
                "${EmojiHelper.weatherEmoji(it.weatherCode)} ${String.format("%.0f", it.temperatureC)}°C"
            } ?: ""
            val pmPart = pm25?.let { "PM2.5: ${String.format("%.1f", it)}" } ?: usAqiRes.category.labelKa
            val timePart = nowGeorgia().format(DateTimeFormatter.ofPattern("HH:mm"))
            IhaeriWidgetProvider.saveWidgetSnapshot(
                context = getApplication(),
                cityKa = station.cityKa,
                score = usAqiRes.aqi,
                verdictKa = usAqiRes.category.labelKa,
                aqiLabelKa = "US AQI • ${usAqiRes.category.labelKa}",
                aqiColorArgb = usAqiRes.category.badgeBgHex.toInt(),
                metaKa = listOf(tempPart, pmPart, timePart).filter { it.isNotBlank() }.joinToString(" • "),
                emoji = EmojiHelper.aqiMoodEmoji(station.overallLevel, _uiState.value.activityMode == ActivityMode.WALKING)
            )
            IhaeriWidgetProvider.updateAllWidgets(getApplication())

            _uiState.update { current ->
                current.copy(
                    weather = weather ?: current.weather,
                    crowdSummary = crowd,
                    activeAlertPopup = freshAlert ?: current.activeAlertPopup,
                    recentScorePopup = if (freshAlert?.score != null) freshAlert else current.recentScorePopup
                )
            }
        }
    }

    fun setLiveUserActivity(activity: LiveUserActivity) {
        _uiState.update { it.copy(liveUserActivity = activity) }
        viewModelScope.launch {
            val st = _uiState.value.selectedStation
            val lat = _uiState.value.userLatLon?.first ?: st?.lat ?: 41.7151
            val lon = _uiState.value.userLatLon?.second ?: st?.lon ?: 44.7871
            LiveCrowdRadar.publishPresence(
                context = getApplication(),
                activity = activity,
                cityKa = _uiState.value.selectedCity,
                lat = lat,
                lon = lon
            )
            val crowd = LiveCrowdRadar.fetchLiveCountsForCity(
                context = getApplication(),
                cityKa = _uiState.value.selectedCity,
                station = st,
                weather = _uiState.value.weather,
                localActivity = activity
            )
            _uiState.update { it.copy(crowdSummary = crowd) }
        }
    }

    fun dismissAlertPopup() {
        _uiState.update { it.copy(activeAlertPopup = null) }
    }

    fun dismissScorePopup() {
        _uiState.update { it.copy(recentScorePopup = null) }
    }

    fun updateAlertSettings(newSettings: AlertSettings) {
        alertPrefs.saveSettings(newSettings)
        _uiState.update {
            it.copy(
                alertSettings = newSettings,
                activeAlertPopup = if (!newSettings.popupsEnabled) null else it.activeAlertPopup,
                recentScorePopup = if (!newSettings.popupsEnabled) null else it.recentScorePopup
            )
        }
        syncBackgroundMonitor(getApplication())
    }

    fun setDarkTheme(isDark: Boolean) {
        alertPrefs.saveDarkTheme(isDark)
        _uiState.update { it.copy(isDarkTheme = isDark) }
    }

    fun toggleDarkTheme() {
        setDarkTheme(!_uiState.value.isDarkTheme)
    }

    fun previewSound(preset: AlertSoundPreset) {
        AlertSoundManager.play(getApplication(), preset)
    }

    fun triggerTestAlertPopup() {
        val st = _uiState.value.selectedStation
        val weather = _uiState.value.weather
        val usAqiRes = st?.let {
            UsAqiCalculator.computeForStation(it, weather?.openMeteoUsAqi, weather?.openMeteoPm25)
        }
        val aqi = usAqiRes?.aqi?.takeIf { it > 0 } ?: 55
        val cat = UsAqiCalculator.categoryForAqi(aqi)
        val spec = WeatherApi.usAqiAlertSpec(aqi)
        val prev = (aqi - 4).coerceAtLeast(1)
        val testAlert = ChangeAlert(
            id = "test_${System.currentTimeMillis()}",
            titleKa = "${spec.emoji} $aqi US AQI • ${cat.labelKa} ($prev → $aqi)",
            messageKa = "${st?.displayName() ?: "თბილისი"} • ხმა: ${_uiState.value.alertSettings.soundPreset.emoji} ${_uiState.value.alertSettings.soundPreset.labelKa}",
            adviceKa = spec.recommendationKa,
            severity = spec.severity,
            score = aqi,
            prevScore = prev,
            emoji = spec.emoji
        )
        AlertSoundManager.play(getApplication(), _uiState.value.alertSettings.soundPreset)
        VeloNotificationHelper.showSystemNotification(getApplication(), testAlert)
        _uiState.update { it.copy(activeAlertPopup = testAlert, recentScorePopup = testAlert) }
    }

    fun signIn(name: String, email: String) {
        val updated = profileStore.signIn(name, email)
        _uiState.update { it.copy(userProfile = updated) }
    }

    fun signOut() {
        val updated = profileStore.signOut()
        _uiState.update { it.copy(userProfile = updated) }
    }

    fun updateProfilePreferences(sensitivity: SensitivityProfile, activity: PreferredActivity) {
        val updated = profileStore.updatePreferences(sensitivity, activity)
        val newMode = when (activity) {
            PreferredActivity.WALKING -> ActivityMode.WALKING
            PreferredActivity.CYCLING -> ActivityMode.CYCLING
            PreferredActivity.BOTH -> _uiState.value.activityMode
        }
        _uiState.update { it.copy(userProfile = updated, activityMode = newMode) }
    }

    fun toggleFavoriteStation(code: String) {
        if (code == "EST" || code == "GPS") return
        val updated = profileStore.toggleFavoriteStation(code)
        _uiState.update { it.copy(userProfile = updated) }
    }

    fun refreshUserLocation(switchToMyLocation: Boolean = true) {
        locationJob?.cancel()
        locationJob = viewModelScope.launch {
            val coords = DeviceLocationHelper.getCurrentLocation(getApplication()) ?: return@launch
            val (lat, lon) = coords
            _uiState.update { current -> current.copy(userLatLon = coords) }
            val stations = _uiState.value.stations
            if (stations.isEmpty()) return@launch

            val est = AirInterpolator.estimateForPoint(
                lat = lat,
                lon = lon,
                labelKa = "ჩემი ლოკაცია",
                stations = stations
            )
            val resolvedAddress = PlaceGeocoder.reverseGeocodeKa(lat, lon)
            val gpsStation = if (est != null) {
                val lastUpdated = est.estimatedPollutants.values.mapNotNull { it.latestTimestamp }.maxOrNull()
                val addrLine = if (!resolvedAddress.isNullOrBlank()) {
                    resolvedAddress
                } else {
                    "ჩემი ლოკაცია • ${est.nearestStationName}"
                }
                StationData(
                    id = -9999,
                    code = "GPS",
                    municipalityId = 0,
                    cityKa = "ჩემი ლოკაცია",
                    addressKa = addrLine,
                    lat = lat,
                    lon = lon,
                    elevationM = null,
                    pollutants = est.estimatedPollutants,
                    overallLevel = est.overallLevel,
                    lastUpdated = lastUpdated,
                    cycling = est.cycling,
                    walking = est.walking
                )
            } else {
                null
            }

            val shouldSwitch = gpsStation != null && (
                switchToMyLocation || (!userManuallyPickedCity && _uiState.value.selectedCity != "ჩემი ლოკაცია")
            )

            if (shouldSwitch) {
                alertPrefs.saveSelectedCity("ჩემი ლოკაცია")
            }

            val dwell = StationaryTracker.recordLocation(
                context = getApplication(),
                lat = lat,
                lon = lon,
                addressKa = resolvedAddress.orEmpty().ifBlank { gpsStation?.addressKa.orEmpty() }
            )
            emitDwellReminderIfDue(dwell)

            _uiState.update { current ->
                current.copy(
                    userLatLon = coords,
                    userLocationStation = gpsStation ?: current.userLocationStation,
                    selectedCity = if (shouldSwitch) "ჩემი ლოკაცია" else current.selectedCity,
                    selectedStationCode = if (shouldSwitch) "GPS" else current.selectedStationCode,
                    dwellStatus = dwell
                )
            }

            if (gpsStation != null && shouldSwitch) {
                fetchWeatherAndCheckAlerts(gpsStation)
            }
        }
    }

    private fun updateStationaryFromCurrentCoords() {
        val coords = _uiState.value.userLatLon ?: return
        val addr = _uiState.value.userLocationStation?.addressKa
            ?: _uiState.value.selectedStation?.addressKa
            ?: ""
        val dwell = StationaryTracker.recordLocation(
            context = getApplication(),
            lat = coords.first,
            lon = coords.second,
            addressKa = addr
        )
        _uiState.update { it.copy(dwellStatus = dwell) }
        emitDwellReminderIfDue(dwell)
    }

    private fun emitDwellReminderIfDue(dwell: DwellStatus) {
        val due = dwell.dueReminderMinutes ?: return
        val settings = _uiState.value.alertSettings
        if (!settings.popupsEnabled) return
        val dwellText = StationaryTracker.formatDwellDurationKa(due.toLong())
        val alert = ChangeAlert(
            id = "stationary_${due}",
            titleKa = "⏱️ $dwellText ერთ ადგილას იმყოფებით",
            messageKa = dwell.addressKa,
            adviceKa = "შეგიძლიათ მონიშნოთ ეს ადგილი რუკაზე (📌) ან შეისვენოთ სუფთა ჰაერზე.",
            severity = AlertSeverity.INFO,
            emoji = "⏱️"
        )
        _uiState.update { it.copy(activeAlertPopup = alert) }
        AlertSoundManager.play(getApplication(), settings.soundPreset)
    }

    fun pinCurrentDwellSpot() {
        val st = _uiState.value
        val dwell = st.dwellStatus ?: return
        val lat = st.userLatLon?.first ?: dwell.anchorLat
        val lon = st.userLatLon?.second ?: dwell.anchorLon
        val updated = StationaryTracker.pinCurrentSpot(
            context = getApplication(),
            lat = lat,
            lon = lon,
            labelKa = dwell.addressKa,
            durationMin = dwell.dwellMinutes
        )
        _uiState.update { it.copy(pinnedDwellSpots = updated) }
    }

    fun removePinnedDwellSpot(id: String) {
        val updated = StationaryTracker.removePinnedSpot(getApplication(), id)
        _uiState.update { it.copy(pinnedDwellSpots = updated) }
    }

    fun clearAllLocalUserData() {
        LegalComplianceInfo.clearAllLocalUserData(getApplication())
        _uiState.update {
            it.copy(
                userProfile = UserProfile(),
                dwellStatus = null,
                pinnedDwellSpots = emptyList()
            )
        }
    }

    fun logCurrentActivity(typeKa: String) {
        val st = _uiState.value.selectedStation
        val score = if (typeKa.contains("სეირნობა")) st?.walking?.score ?: 0 else st?.cycling?.score ?: 0
        val updated = profileStore.addActivityLog(
            typeKa = typeKa,
            cityKa = _uiState.value.selectedCity,
            score = score,
            tempC = _uiState.value.weather?.temperatureC
        )
        _uiState.update { it.copy(userProfile = updated) }
    }

    fun setMapFilterPollutant(pollutant: PollutantType?) {
        _uiState.update { it.copy(mapFilterPollutant = pollutant) }
    }

    fun focusPointOnMap(estimate: PointAirEstimate) {
        _uiState.update {
            it.copy(
                mapFocusTarget = estimate,
                activeTab = AppTab.MAP
            )
        }
    }

    fun clearMapFocusTarget() {
        _uiState.update { it.copy(mapFocusTarget = null) }
    }

    fun openMapBusSearch() {
        _uiState.update { it.copy(activeTab = AppTab.MAP, focusMapBusSearch = true) }
    }

    fun clearMapBusSearchFocus() {
        _uiState.update { it.copy(focusMapBusSearch = false) }
    }

    fun openStationDetails(station: StationData) {
        detailsJob?.cancel()
        _uiState.update {
            it.copy(stationDetails = StationDetailsState(station = station, isLoading = true))
        }
        detailsJob = viewModelScope.launch {
            try {
                // If synthetic/GPS station, resolve nearest official air.gov.ge station for 30d/365d charts
                val queryCode = if (station.code == "EST" || station.code == "GPS") {
                    _uiState.value.stations.minByOrNull { st ->
                        AirInterpolator.haversineKm(station.lat, station.lon, st.lat, st.lon)
                    }?.code ?: station.code
                } else {
                    station.code
                }
                val pie = runCatching { api.fetchStation365Pie(queryCode) }.getOrNull()
                val chart30 = runCatching { api.fetchStation30DayChart(queryCode) }.getOrDefault(emptyMap())
                _uiState.update { current ->
                    val curDetails = current.stationDetails ?: return@update current
                    if (curDetails.station.code != station.code) return@update current
                    current.copy(
                        stationDetails = curDetails.copy(
                            isLoading = false,
                            pie365 = pie,
                            chart30d = chart30
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.update { current ->
                    val curDetails = current.stationDetails ?: return@update current
                    current.copy(
                        stationDetails = curDetails.copy(
                            isLoading = false,
                            error = e.message
                        )
                    )
                }
            }
        }
    }

    fun closeStationDetails() {
        _uiState.update { it.copy(stationDetails = null) }
    }

    fun checkForAppUpdate(userInitiated: Boolean) {
        if (!BuildConfig.ALLOW_SELF_UPDATE) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    updateState = it.updateState.copy(
                        isChecking = true,
                        statusMessageKa = if (userInitiated) "ვამოწმებთ ახალ ვერსიას..." else it.updateState.statusMessageKa
                    )
                )
            }
            val nowStr = nowGeorgia().format(DateTimeFormatter.ofPattern("HH:mm"))
            try {
                lastAutoUpdateCheckMs = System.currentTimeMillis()
                val release = updater.checkForUpdate()
                if (release != null && !alertPrefs.wasUpdateVersionNotified(release.versionName)) {
                    alertPrefs.markUpdateVersionNotified(release.versionName)
                }
                _uiState.update { current ->
                    current.copy(
                        updateState = current.updateState.copy(
                            isChecking = false,
                            availableRelease = release,
                            showDialog = release != null,
                            lastCheckedKa = nowStr,
                            statusMessageKa = when {
                                release != null -> "გამოვიდა ახალი ვერსია v${release.versionName}!"
                                userInitiated -> "თქვენ გაქვთ უახლესი ვერსია."
                                else -> null
                            }
                        )
                    )
                }
            } catch (_: Exception) {
                _uiState.update { current ->
                    current.copy(
                        updateState = current.updateState.copy(
                            isChecking = false,
                            lastCheckedKa = nowStr,
                            statusMessageKa = if (userInitiated) "განახლების შემოწმება ვერ მოხერხდა." else null
                        )
                    )
                }
            }
        }
    }

    fun showUpdateDialog() {
        _uiState.update {
            it.copy(updateState = it.updateState.copy(showDialog = true))
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update {
            it.copy(updateState = it.updateState.copy(showDialog = false))
        }
    }

    fun downloadAndInstallUpdate(context: Context) {
        val release = _uiState.value.updateState.availableRelease ?: return
        val existingApk = _uiState.value.updateState.downloadedApk
        if (existingApk != null && existingApk.exists()) {
            val started = updater.installApk(context, existingApk)
            _uiState.update {
                it.copy(
                    updateState = it.updateState.copy(
                        needsInstallPermissionHint = !started,
                        statusMessageKa = if (!started) {
                            "ჩართეთ „უცნობი აპლიკაციების ინსტალაცია“ და ისევ დააჭირეთ განახლებას."
                        } else {
                            "ინსტალაციის ფანჯარა გახსნილია."
                        }
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    updateState = it.updateState.copy(
                        isDownloading = true,
                        downloadProgress = 0f,
                        needsInstallPermissionHint = false,
                        statusMessageKa = "იტვირთება ახალი APK ფაილი..."
                    )
                )
            }
            try {
                val apkFile = updater.downloadApk(context, release) { progress ->
                    _uiState.update {
                        it.copy(updateState = it.updateState.copy(downloadProgress = progress))
                    }
                }
                val started = updater.installApk(context, apkFile)
                _uiState.update {
                    it.copy(
                        updateState = it.updateState.copy(
                            isDownloading = false,
                            downloadedApk = apkFile,
                            needsInstallPermissionHint = !started,
                            statusMessageKa = if (started) {
                                "ჩამოტვირთვა დასრულდა — დაადასტურეთ განახლება."
                            } else {
                                "ჩართეთ „ამ წყაროდან დაშვება“ პარამეტრებში და შემდეგ დააჭირეთ „ინსტალაცია“."
                            }
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        updateState = it.updateState.copy(
                            isDownloading = false,
                            statusMessageKa = "შეცდომა: ${e.message ?: "ჩამოტვირთვა ვერ მოხერხდა"}"
                        )
                    )
                }
            }
        }
    }
}
