package ge.veloair.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ge.veloair.app.alerts.VeloNotificationHelper
import ge.veloair.app.data.DeviceLocationHelper
import ge.veloair.app.ui.AirViewModel
import ge.veloair.app.ui.AppTab
import ge.veloair.app.ui.components.ChangeAlertPopup
import ge.veloair.app.ui.components.CityPickerSheet
import ge.veloair.app.ui.components.ContextPickerSheet
import ge.veloair.app.ui.components.UpdateAvailableDialog
import ge.veloair.app.ui.screens.ClimbsScreen
import ge.veloair.app.ui.screens.GuideAndUpdateScreen
import ge.veloair.app.ui.screens.HomeScreen
import ge.veloair.app.ui.screens.MapScreen
import ge.veloair.app.ui.screens.ProfileSheet
import ge.veloair.app.ui.screens.StationDetailSheet
import ge.veloair.app.ui.screens.StationsScreen
import ge.veloair.app.ui.theme.VeloAirTheme
import ge.veloair.app.ui.theme.VeloColors

class MainActivity : ComponentActivity() {
    private val openUpdateSignal = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.getBooleanExtra(VeloNotificationHelper.EXTRA_OPEN_UPDATE_DIALOG, false) == true) {
            openUpdateSignal.value = true
        }
        enableEdgeToEdge()
        setContent {
            val vm: AirViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()
            val shouldOpenUpdate by openUpdateSignal
            LaunchedEffect(shouldOpenUpdate) {
                if (shouldOpenUpdate) {
                    openUpdateSignal.value = false
                    vm.checkForAppUpdate(userInitiated = true)
                }
            }
            VeloAirTheme(darkTheme = state.isDarkTheme) {
                VeloAirApp(vm = vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(VeloNotificationHelper.EXTRA_OPEN_UPDATE_DIALOG, false)) {
            openUpdateSignal.value = true
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VeloAirApp(vm: AirViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showCityPicker by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    vm.setAppInForeground(true)
                    vm.refreshLocationStatus(context)
                    vm.syncBackgroundMonitor(context)
                }
                Lifecycle.Event.ON_RESUME -> vm.refreshLocationStatus(context)
                Lifecycle.Event.ON_STOP -> vm.setAppInForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        vm.syncBackgroundMonitor(context)
    }

    val multiPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val locGranted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        vm.refreshLocationStatus(context)
        vm.syncBackgroundMonitor(context)
        if (locGranted && DeviceLocationHelper.isLocationEnabled(context)) {
            vm.refreshUserLocation(switchToMyLocation = true)
        }
    }

    fun requestOrOpenLocation() {
        if (!DeviceLocationHelper.hasLocationPermission(context)) {
            multiPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else if (!DeviceLocationHelper.isLocationEnabled(context)) {
            DeviceLocationHelper.openLocationSettings(context)
        } else {
            vm.refreshUserLocation(switchToMyLocation = true)
        }
    }

    LaunchedEffect(Unit) {
        val toRequest = mutableListOf<String>()
        if (!DeviceLocationHelper.hasLocationPermission(context)) {
            toRequest.add(Manifest.permission.ACCESS_FINE_LOCATION)
            toRequest.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !VeloNotificationHelper.hasNotificationPermission(context)
        ) {
            toRequest.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (toRequest.isNotEmpty()) {
            multiPermissionLauncher.launch(toRequest.toTypedArray())
        } else if (VeloNotificationHelper.hasNotificationPermission(context) &&
            !VeloNotificationHelper.isIgnoringBatteryOptimizations(context) &&
            vm.shouldAutoPromptBatteryOpt()
        ) {
            vm.markBatteryOptPrompted()
            VeloNotificationHelper.requestIgnoreBatteryOptimizations(context)
        }
    }

    val navTabs = listOf(
        AppTab.HOME to Icons.Rounded.Home,
        AppTab.CLIMBS to Icons.Rounded.Terrain,
        AppTab.MAP to Icons.Rounded.Map,
        AppTab.STATIONS to Icons.Rounded.List,
        AppTab.GUIDE to Icons.Rounded.Info
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            containerColor = VeloColors.Background,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = VeloColors.Surface,
                            titleContentColor = VeloColors.TextPrimary
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_launcher_veloair),
                                    contentDescription = "ihaeri",
                                    modifier = Modifier
                                        .size(34.dp)
                                        .shadow(4.dp, RoundedCornerShape(10.dp))
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "ihaeri",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = VeloColors.TextPrimary
                                )
                            }
                        },
                        actions = {
                            Surface(
                                onClick = { showCityPicker = true },
                                shape = RoundedCornerShape(50),
                                color = VeloColors.SurfaceElevated,
                                border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.28f)),
                                shadowElevation = 1.dp,
                                modifier = Modifier.padding(end = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = VeloColors.AccentTeal,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = state.selectedCity,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VeloColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 92.dp)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "ქალაქის არჩევა",
                                        tint = VeloColors.AccentTeal,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            IconButton(onClick = { vm.toggleDarkTheme() }) {
                                Icon(
                                    imageVector = if (state.isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = "თემის შეცვლა",
                                    tint = if (state.isDarkTheme) Color(0xFFFDE047) else VeloColors.TextSecondary
                                )
                            }
                            IconButton(onClick = { showProfileSheet = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = "პირადი კაბინეტი",
                                    tint = if (state.userProfile.isSignedIn) VeloColors.AccentTeal else VeloColors.TextSecondary
                                )
                            }
                            if (state.updateState.availableRelease != null) {
                                IconButton(onClick = { vm.showUpdateDialog() }) {
                                    Icon(
                                        imageVector = Icons.Rounded.SystemUpdate,
                                        contentDescription = "განახლება",
                                        tint = VeloColors.AccentTeal
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    vm.loadStations(isManualRefresh = true)
                                    vm.checkForAppUpdate(userInitiated = false)
                                },
                                enabled = !state.isRefreshing
                            ) {
                                if (state.isRefreshing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(19.dp),
                                        strokeWidth = 2.dp,
                                        color = VeloColors.AccentTeal
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "განახლება",
                                        tint = VeloColors.TextPrimary
                                    )
                                }
                            }
                        }
                    )
                    HorizontalDivider(color = VeloColors.Border.copy(alpha = 0.75f), thickness = 1.dp)

                    // Persistent Update Banner if new version is available and dialog was dismissed
                    val rel = state.updateState.availableRelease
                    if (rel != null && !state.updateState.showDialog) {
                        Surface(
                            onClick = { vm.showUpdateDialog() },
                            color = VeloColors.AccentTeal.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, VeloColors.AccentTeal.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.SystemUpdate,
                                        contentDescription = null,
                                        tint = VeloColors.AccentTeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "ახალი ვერსია v${rel.versionName} მზადაა",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = VeloColors.AccentTeal
                                    )
                                }
                                Text(
                                    text = "განახლება →",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = VeloColors.TextPrimary
                                )
                            }
                        }
                    }

                    // Persistent Location-Off Reminder Banner
                    val locMissing = !state.isLocationServiceEnabled || !state.isLocationPermissionGranted
                    if (locMissing) {
                        Surface(
                            onClick = { requestOrOpenLocation() },
                            color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color(0xFFD97706).copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOff,
                                        contentDescription = null,
                                        tint = Color(0xFFD97706),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (!state.isLocationPermissionGranted) {
                                            "ლოკაციის ნებართვა გამორთულია"
                                        } else {
                                            "ლოკაცია გამორთულია — ჩართეთ ზუსტი უბნისთვის"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VeloColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ჩართვა →",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFFB45309)
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!isWideScreen) {
                    Column {
                        HorizontalDivider(color = VeloColors.Border.copy(alpha = 0.8f), thickness = 1.dp)
                        NavigationBar(
                            containerColor = VeloColors.Surface,
                            tonalElevation = 0.dp
                        ) {
                            navTabs.forEach { (tab, icon) ->
                                val selected = state.activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { vm.selectTab(tab) },
                                    icon = { Icon(icon, contentDescription = tab.titleKa) },
                                    label = { Text(tab.titleKa, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = VeloColors.AccentTeal,
                                        selectedTextColor = VeloColors.AccentTeal,
                                        indicatorColor = VeloColors.AccentTeal.copy(alpha = 0.13f),
                                        unselectedIconColor = VeloColors.TextMuted,
                                        unselectedTextColor = VeloColors.TextMuted
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = VeloColors.Surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        navTabs.forEach { (tab, icon) ->
                            val selected = state.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                icon = { Icon(icon, contentDescription = tab.titleKa) },
                                label = { Text(tab.titleKa, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = VeloColors.AccentTeal,
                                    selectedTextColor = VeloColors.AccentTeal,
                                    indicatorColor = VeloColors.AccentTeal.copy(alpha = 0.16f),
                                    unselectedIconColor = VeloColors.TextMuted,
                                    unselectedTextColor = VeloColors.TextMuted
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = if (state.activeTab == AppTab.MAP) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier.widthIn(max = 840.dp).fillMaxSize()
                    }

                    when {
                        state.isLoading -> {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = VeloColors.AccentTeal)
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "იტვირთება ჰაერის მონაცემები...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VeloColors.TextSecondary
                                )
                            }
                        }

                        state.errorKa != null && state.stations.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = state.errorKa ?: "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VeloColors.TextSecondary
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { vm.loadStations(isManualRefresh = true) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VeloColors.AccentTeal,
                                        contentColor = VeloColors.Background
                                    )
                                ) {
                                    Text("ხელახლა ცდა")
                                }
                            }
                        }

                        else -> {
                            when (state.activeTab) {
                                AppTab.HOME -> HomeScreen(
                                    state = state,
                                    liveClockFlow = vm.liveClockKa,
                                    onSelectCity = vm::selectCity,
                                    onSelectStation = vm::selectStation,
                                    onSelectMode = vm::setActivityMode,
                                    onToggleFavorite = vm::toggleFavoriteStation,
                                    onSetLiveActivity = vm::setLiveUserActivity,
                                    onOpenDetails = vm::openStationDetails,
                                    onOpenClimbs = { vm.selectTab(AppTab.CLIMBS) },
                                    onOpenBusSearch = vm::openMapBusSearch,
                                    onOpenContextPicker = vm::openContextPicker,
                                    onDismissScorePopup = vm::dismissScorePopup,
                                    onRefreshMyLocation = { requestOrOpenLocation() },
                                    modifier = contentModifier
                                )

                                AppTab.CLIMBS -> ClimbsScreen(
                                    state = state,
                                    onShowPointOnMap = { estimate ->
                                        if (estimate != null) {
                                            vm.focusPointOnMap(estimate)
                                        } else {
                                            vm.selectTab(AppTab.MAP)
                                        }
                                    },
                                    onOpenStationDetails = vm::openStationDetails,
                                    modifier = contentModifier
                                )

                                AppTab.MAP -> MapScreen(
                                    state = state,
                                    onFilterPollutant = vm::setMapFilterPollutant,
                                    onSelectStationForHome = {
                                        vm.selectStation(it)
                                        vm.selectTab(AppTab.HOME)
                                    },
                                    onOpenDetails = vm::openStationDetails,
                                    onClearMapTarget = vm::clearMapFocusTarget,
                                    autoFocusBusSearch = state.focusMapBusSearch,
                                    onConsumedBusSearchFocus = vm::clearMapBusSearchFocus,
                                    onRequestMyLocation = { requestOrOpenLocation() },
                                    onPinDwellSpot = vm::pinCurrentDwellSpot,
                                    onRemovePinnedSpot = vm::removePinnedDwellSpot,
                                    modifier = contentModifier
                                )

                                AppTab.STATIONS -> StationsScreen(
                                    state = state,
                                    onOpenDetails = vm::openStationDetails,
                                    modifier = contentModifier
                                )

                                AppTab.GUIDE -> GuideAndUpdateScreen(
                                    updateState = state.updateState,
                                    alertSettings = state.alertSettings,
                                    selectedCity = state.selectedCity,
                                    isDarkTheme = state.isDarkTheme,
                                    onSetDarkTheme = vm::setDarkTheme,
                                    onUpdateAlertSettings = vm::updateAlertSettings,
                                    onPreviewSound = vm::previewSound,
                                    onRequestNotificationPermission = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    onTestAlertPopup = vm::triggerTestAlertPopup,
                                    onCheckUpdate = { vm.checkForAppUpdate(userInitiated = true) },
                                    onInstallUpdate = { vm.downloadAndInstallUpdate(context) },
                                    onClearAllLocalData = vm::clearAllLocalUserData,
                                    modifier = contentModifier
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Station Details Bottom Sheet (30-day chart + 365-day donut)
    val details = state.stationDetails
    if (details != null) {
        StationDetailSheet(
            details = details,
            onDismiss = vm::closeStationDetails,
            onSetAsPrimary = {
                vm.selectStation(details.station)
                vm.selectTab(AppTab.HOME)
            }
        )
    }

    // Auto-Update Dialog (1-click APK download & install)
    UpdateAvailableDialog(
        updateState = state.updateState,
        onDismiss = vm::dismissUpdateDialog,
        onUpdateClick = { vm.downloadAndInstallUpdate(context) }
    )

    // Temperature & Air Quality Change Popup (queued cleanly after startup context picker)
    if (!state.showContextPicker) {
        ChangeAlertPopup(
            alert = state.activeAlertPopup,
            onDismiss = vm::dismissAlertPopup,
            onDisablePopups = {
                vm.updateAlertSettings(state.alertSettings.copy(popupsEnabled = false))
            }
        )
    }

    // All-Georgia City Picker Sheet
    if (showCityPicker) {
        CityPickerSheet(
            selectedCity = state.selectedCity,
            stations = state.stations,
            onSelectCity = vm::selectCity,
            onDismiss = { showCityPicker = false }
        )
    }

    // Personal Cabinet / Profile Sheet
    if (showProfileSheet) {
        ProfileSheet(
            state = state,
            onSignIn = vm::signIn,
            onSignOut = vm::signOut,
            onUpdatePrefs = vm::updateProfilePreferences,
            onLogActivity = vm::logCurrentActivity,
            onSelectStation = {
                vm.selectStation(it)
                vm.selectTab(AppTab.HOME)
            },
            onDismiss = { showProfileSheet = false }
        )
    }

    // Startup "Where Are You Now?" Context Picker Sheet
    if (state.showContextPicker) {
        ContextPickerSheet(
            currentMode = state.userContextMode,
            onSelectMode = vm::selectUserContext,
            onDismiss = vm::dismissContextPicker
        )
    }

    // Location-Off Reminder Dialog (shown right after context picker when GPS or permission is off)
    if ((!state.isLocationServiceEnabled || !state.isLocationPermissionGranted) &&
        !state.locationPromptDismissed &&
        !state.showContextPicker
    ) {
        val permMissing = !state.isLocationPermissionGranted
        AlertDialog(
            onDismissRequest = vm::dismissLocationPrompt,
            containerColor = VeloColors.Surface,
            titleContentColor = VeloColors.TextPrimary,
            textContentColor = VeloColors.TextSecondary,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.LocationOff,
                    contentDescription = null,
                    tint = Color(0xFFD97706)
                )
            },
            title = {
                Text(
                    text = if (permMissing) "ლოკაციის ნებართვა 📍" else "ლოკაცია გამორთულია 📍",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Text(
                    text = if (permMissing) {
                        "მიეცით ihaeri-ს ლოკაციის ნებართვა, რათა ავტომატურად განსაზღვროს თქვენი უბანი და ზუსტი ჰაერის ხარისხი."
                    } else {
                        "ტელეფონში ლოკაცია (GPS) გამორთულია. ჩართეთ, რომ ihaeri-მ ავტომატურად შეამოწმოს ჰაერის ხარისხი ზუსტად იქ, სადაც ახლა ხართ."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.dismissLocationPrompt()
                        requestOrOpenLocation()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD97706),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = if (permMissing) "ნებართვის მიცემა" else "ლოკაციის ჩართვა",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = vm::dismissLocationPrompt) {
                    Text("მოგვიანებით", color = VeloColors.TextMuted)
                }
            }
        )
    }
}
