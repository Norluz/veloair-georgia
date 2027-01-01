package ge.veloair.app.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ge.veloair.app.data.AirGovApi
import ge.veloair.app.data.AppReleaseInfo
import ge.veloair.app.data.AppUpdater
import ge.veloair.app.data.HourlyPoint
import ge.veloair.app.data.PieSummary365
import ge.veloair.app.data.PointAirEstimate
import ge.veloair.app.data.PollutantType
import ge.veloair.app.data.StationData
import ge.veloair.app.data.nowGeorgia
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
    val stationDetails: StationDetailsState? = null,
    val updateState: UpdateUiState = UpdateUiState()
) {
    val cities: List<String>
        get() = listOf("ყველა") + stations.map { it.cityKa }.distinct().sortedWith(
            compareBy<String> { if (it == "თბილისი") 0 else 1 }.thenBy { it }
        )

    val filteredStations: List<StationData>
        get() = if (selectedCity == "ყველა") stations else stations.filter { it.cityKa == selectedCity }

    val selectedStation: StationData?
        get() {
            val pool = filteredStations.ifEmpty { stations }
            return pool.firstOrNull { it.code == selectedStationCode }
                ?: pool.maxByOrNull { it.cycling.score }
                ?: stations.firstOrNull()
        }

    val cleanestInCity: StationData?
        get() = filteredStations.filter { it.cycling.score > 0 }.maxByOrNull { it.cycling.score }

    val cleanestNationwide: StationData?
        get() = stations.filter { it.cycling.score > 0 }.maxByOrNull { it.cycling.score }

    val mostPollutedNow: List<StationData>
        get() {
            val pool = filteredStations.filter { it.cycling.score > 0 }.ifEmpty {
                stations.filter { it.cycling.score > 0 }
            }
            return pool.sortedBy { it.cycling.score }.take(3)
        }
}

class AirViewModel : ViewModel() {

    private val api = AirGovApi()
    private val updater = AppUpdater()

    private val _uiState = MutableStateFlow(AirUiState())
    val uiState: StateFlow<AirUiState> = _uiState.asStateFlow()

    init {
        loadStations(isManualRefresh = false)
        checkForAppUpdate(userInitiated = false)
    }

    fun loadStations(isManualRefresh: Boolean = true) {
        viewModelScope.launch {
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
                        current.selectedCity == "ყველა" -> "ყველა"
                        stations.any { it.cityKa == current.selectedCity } -> current.selectedCity
                        hasTbilisi -> "თბილისი"
                        else -> "ყველა"
                    }
                    val pool = if (city == "ყველა") stations else stations.filter { it.cityKa == city }
                    val chosenCode = current.selectedStationCode?.takeIf { code ->
                        pool.any { it.code == code }
                    } ?: pool.maxByOrNull { it.cycling.score }?.code

                    current.copy(
                        isLoading = false,
                        isRefreshing = false,
                        stations = stations,
                        selectedCity = city,
                        selectedStationCode = chosenCode,
                        errorKa = if (stations.isEmpty()) "სადგურების მონაცემები ვერ მოიძებნა." else null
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

    fun selectCity(city: String) {
        _uiState.update { current ->
            val pool = if (city == "ყველა") current.stations else current.stations.filter { it.cityKa == city }
            val bestCode = pool.maxByOrNull { it.cycling.score }?.code
            current.copy(selectedCity = city, selectedStationCode = bestCode)
        }
    }

    fun selectStation(station: StationData) {
        _uiState.update {
            it.copy(
                selectedCity = if (it.selectedCity == "ყველა") "ყველა" else station.cityKa,
                selectedStationCode = station.code
            )
        }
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

    fun openStationDetails(station: StationData) {
        _uiState.update {
            it.copy(stationDetails = StationDetailsState(station = station, isLoading = true))
        }
        viewModelScope.launch {
            try {
                val pie = runCatching { api.fetchStation365Pie(station.code) }.getOrNull()
                val chart30 = runCatching { api.fetchStation30DayChart(station.code) }.getOrDefault(emptyMap())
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
                val release = updater.checkForUpdate()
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
