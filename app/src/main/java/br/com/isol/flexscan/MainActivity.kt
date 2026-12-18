package br.com.isol.flexscan

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.isol.flexscan.domain.model.ConnectionState
import br.com.isol.flexscan.domain.model.DtcSeverity
import br.com.isol.flexscan.ui.screens.DashboardScreen
import br.com.isol.flexscan.ui.screens.DiagnosticsScreen
import br.com.isol.flexscan.ui.screens.GpsUiStatus
import br.com.isol.flexscan.ui.screens.SettingsScreen
import br.com.isol.flexscan.ui.screens.SettingsSection
import br.com.isol.flexscan.ui.screens.TripsScreen
import br.com.isol.flexscan.ui.theme.AutoBackground
import br.com.isol.flexscan.ui.theme.AutoSurface
import br.com.isol.flexscan.ui.theme.CyanAccent
import br.com.isol.flexscan.ui.theme.EmeraldPrimary
import br.com.isol.flexscan.ui.theme.FlexScanTheme
import br.com.isol.flexscan.ui.theme.RedDanger
import br.com.isol.flexscan.ui.theme.TextMuted
import br.com.isol.flexscan.ui.theme.TextPrimary
import br.com.isol.flexscan.ui.viewmodel.MainViewModel

enum class FlexScanTab(val label: String, val icon: ImageVector) {
    PAINEL("Painel", Icons.Rounded.Speed),
    VIAGENS("Viagens", Icons.Rounded.Route),
    DIAGNOSTICO("Diagnóstico", Icons.Rounded.Build),
    AJUSTES("Ajustes", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as FlexScanApplication

        setContent {
            val viewModel: MainViewModel = viewModel(
                factory = MainViewModel.Factory(app.repository)
            )
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

            FlexScanTheme(themeMode = themeMode) {
                var showSplash by rememberSaveable { mutableStateOf(true) }

                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(450L)
                    showSplash = false
                }

                if (showSplash) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(FlexScanTheme.colors.background),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "FlexScan",
                                color = FlexScanTheme.colors.textPrimary,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "by Hostwind Brasil",
                                color = FlexScanTheme.colors.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    FlexScanRoot(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun FlexScanRoot(viewModel: MainViewModel) {
    val colors = FlexScanTheme.colors
    val tabs = FlexScanTab.entries
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var settingsSection by remember { mutableStateOf(SettingsSection.HOME) }

    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val liveSamples by viewModel.liveConsumptionSamples.collectAsStateWithLifecycle()
    val connectionStatus by viewModel.connectionStatus.collectAsStateWithLifecycle()
    val presentation by viewModel.dashboardPresentation.collectAsStateWithLifecycle()
    val diagnosticStatus by viewModel.diagnosticStatus.collectAsStateWithLifecycle()
    val vehicleProfile by viewModel.vehicleProfile.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val dashboardTemplates by viewModel.dashboardTemplates.collectAsStateWithLifecycle()
    val activeTemplate by viewModel.activeTemplate.collectAsStateWithLifecycle()
    val consumptionSummary by viewModel.consumptionSummary.collectAsStateWithLifecycle()
    val trips by viewModel.trips.collectAsStateWithLifecycle()
    val savedPlaces by viewModel.savedPlaces.collectAsStateWithLifecycle()
    val selectedDestination by viewModel.selectedDestination.collectAsStateWithLifecycle()
    val gpsTrackingEnabled by viewModel.gpsTrackingEnabled.collectAsStateWithLifecycle()
    val isGpsTracking by viewModel.isGpsTracking.collectAsStateWithLifecycle()
    val currentLocation by viewModel.currentLocation.collectAsStateWithLifecycle()
    val dtcs by viewModel.dtcs.collectAsStateWithLifecycle()
    val isScanningDtcs by viewModel.isScanningDtcs.collectAsStateWithLifecycle()
    val lastScanTimestamp by viewModel.lastScanTimestamp.collectAsStateWithLifecycle()
    val pairedDevices by viewModel.pairedDevices.collectAsStateWithLifecycle()
    val discoveredDevices by viewModel.discoveredDevices.collectAsStateWithLifecycle()
    val isScanningBluetooth by viewModel.isScanningBluetooth.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPairedDevices()
        viewModel.tryAutoConnect()
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) {
            viewModel.toggleGpsTracking(true)
        }
    }

    val requestBluetoothPermissions = {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        btPermissionLauncher.launch(permissions)
    }

    val requestLocationPermissions = {
        gpsPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    val isConnected = connectionStatus.state == ConnectionState.CONNECTED ||
        connectionStatus.state == ConnectionState.SIMULATOR
    val isDriving = telemetry.speedKmh > 10
    val activity = LocalContext.current as? Activity

    val gpsUiStatus = when {
        !gpsTrackingEnabled -> GpsUiStatus.DISABLED
        !isGpsTracking -> GpsUiStatus.WAITING_SIGNAL
        currentLocation != null -> GpsUiStatus.RECORDING
        else -> GpsUiStatus.WAITING_SIGNAL
    }

    val openAdapterSetup: () -> Unit = {
        if (connectionStatus.state == ConnectionState.ERROR) {
            viewModel.tryAutoConnect()
        } else {
            settingsSection = SettingsSection.ADAPTER
            coroutineScope.launch {
                pagerState.scrollToPage(FlexScanTab.AJUSTES.ordinal)
            }
        }
    }

    DisposableEffect(isConnected, activity) {
        if (isConnected) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { }
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    val activeDtcCount = dtcs.count { it.severity == DtcSeverity.ACTIVE }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = colors.surface,
                    contentColor = colors.textPrimary
                )
            }
        },
        bottomBar = {
            NavigationBar(containerColor = colors.surface) {
                tabs.forEachIndexed { index, tab ->
                    val selected = pagerState.currentPage == index
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (tab == FlexScanTab.AJUSTES) {
                                settingsSection = SettingsSection.HOME
                            }
                            coroutineScope.launch {
                                pagerState.scrollToPage(index)
                            }
                        },
                        icon = {
                            if (tab == FlexScanTab.DIAGNOSTICO && activeDtcCount > 0) {
                                BadgedBox(badge = {
                                    Badge(containerColor = colors.critical) {
                                        Text("$activeDtcCount", fontSize = 11.sp, color = colors.onPrimary)
                                    }
                                }) {
                                    Icon(tab.icon, contentDescription = tab.label)
                                }
                            } else {
                                Icon(tab.icon, contentDescription = tab.label)
                            }
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.primary,
                            selectedTextColor = colors.primary,
                            unselectedIconColor = colors.textSecondary,
                            unselectedTextColor = colors.textSecondary,
                            indicatorColor = colors.primary.copy(alpha = 0.14f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { page ->
            when (tabs[page]) {
                FlexScanTab.PAINEL -> DashboardScreen(
                    telemetry = telemetry,
                    connectionStatus = connectionStatus,
                    presentation = presentation,
                    vehicleProfile = vehicleProfile,
                    templates = dashboardTemplates,
                    activeTemplate = activeTemplate,
                    onSelectTemplate = viewModel::selectDashboardTemplate,
                    onSaveTemplate = viewModel::saveDashboardTemplate,
                    onDeleteTemplate = viewModel::deleteDashboardTemplate,
                    onClickConnectionBar = openAdapterSetup,
                    onStopDemo = viewModel::stopDemoMode,
                    onDrivingBlockedAction = {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Pare o veículo para ajustar os painéis.")
                        }
                    }
                )
                FlexScanTab.VIAGENS -> TripsScreen(
                    trips = trips,
                    summary = consumptionSummary,
                    telemetry = telemetry,
                    liveSamples = liveSamples,
                    connectionStatus = connectionStatus,
                    vehicleProfile = vehicleProfile,
                    gpsUiStatus = gpsUiStatus,
                    onSelectPeriod = viewModel::selectPeriod,
                    onConnectAdapterClick = openAdapterSetup,
                    onDeleteTrip = { trip ->
                        viewModel.deleteTrip(trip)
                        coroutineScope.launch {
                            val res = snackbarHostState.showSnackbar(
                                message = "Viagem removida.",
                                actionLabel = "Desfazer"
                            )
                            if (res == SnackbarResult.ActionPerformed) {
                                viewModel.restoreTrip(trip)
                            }
                        }
                    }
                )
                FlexScanTab.DIAGNOSTICO -> DiagnosticsScreen(
                    dtcs = dtcs,
                    diagnosticStatus = diagnosticStatus,
                    connectionUiState = presentation.connectionUiState,
                    bannerText = presentation.bannerText,
                    isScanning = isScanningDtcs,
                    isConnected = connectionStatus.state == ConnectionState.CONNECTED,
                    isDriving = isDriving,
                    lastScanTimestamp = lastScanTimestamp,
                    onClickConnectionBar = openAdapterSetup,
                    onRunScan = viewModel::runFullDtcScan
                )
                FlexScanTab.AJUSTES -> SettingsScreen(
                    vehicleProfile = vehicleProfile,
                    themeMode = themeMode,
                    connectionStatus = connectionStatus,
                    isDriving = isDriving,
                    pairedDevices = pairedDevices,
                    discoveredDevices = discoveredDevices,
                    isScanningBluetooth = isScanningBluetooth,
                    savedPlaces = savedPlaces,
                    selectedDestination = selectedDestination,
                    gpsTrackingEnabled = gpsTrackingEnabled,
                    isGpsTracking = isGpsTracking,
                    initialSection = settingsSection,
                    onSelectThemeMode = viewModel::setThemeMode,
                    onRequestBluetoothPermissions = requestBluetoothPermissions,
                    onRefreshDevices = viewModel::refreshPairedDevices,
                    onStartBluetoothScan = viewModel::startBluetoothScan,
                    onStopBluetoothScan = viewModel::stopBluetoothScan,
                    onConnectAdapter = viewModel::pairAndConnectAdapter,
                    onDisconnectAdapter = viewModel::disconnectAdapter,
                    onStartDemo = viewModel::startDemoMode,
                    onStopDemo = viewModel::stopDemoMode,
                    onSelectCalcMode = viewModel::setConsumptionCalcMode,
                    onChangeFlexRatio = viewModel::setFlexEthanolRatio,
                    onToggleGpsTracking = { enabled ->
                        if (enabled) requestLocationPermissions()
                        viewModel.toggleGpsTracking(enabled)
                    },
                    onSelectDestination = viewModel::selectDestination,
                    onAddPlaceFromCurrentGps = viewModel::savePlaceFromCurrentLocation,
                    onAddPlaceFromAddress = viewModel::savePlaceFromAddress,
                    onDeletePlace = viewModel::deleteSavedPlace,
                    onSaveProfile = viewModel::saveVehicleSettings
                )
            }
        }
    }
}

