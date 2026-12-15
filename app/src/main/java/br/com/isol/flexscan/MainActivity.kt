package br.com.isol.flexscan

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.isol.flexscan.domain.model.DtcSeverity
import br.com.isol.flexscan.ui.screens.ConsumptionScreen
import br.com.isol.flexscan.ui.screens.DashboardScreen
import br.com.isol.flexscan.ui.screens.DiagnosticsScreen
import br.com.isol.flexscan.ui.screens.SettingsScreen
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
    CONSUMO("Consumo", Icons.Rounded.LocalGasStation),
    DIAGNOSTICO("Diagnóst.", Icons.Rounded.Build),
    VIAGENS("Viagens", Icons.Rounded.Route),
    CONFIG("Config.", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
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
                    delay(1450L)
                    showSplash = false
                }

                Crossfade(targetState = showSplash, label = "splashCrossfade") { isSplash ->
                    if (isSplash) {
                        FlexScanSplashScreen()
                    } else {
                        FlexScanRoot(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun FlexScanSplashScreen() {
    val alphaAnim = remember { Animatable(0f) }
    val scaleAnim = remember { Animatable(0.86f) }

    LaunchedEffect(Unit) {
        launch { alphaAnim.animateTo(1f, animationSpec = tween(550)) }
        launch { scaleAnim.animateTo(1f, animationSpec = tween(600)) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AutoBackground),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .alpha(alphaAnim.value)
                .scale(scaleAnim.value)
                .padding(24.dp)
        ) {
            // Logotipo vetorial automotivo FlexScan
            Box(
                modifier = Modifier.size(116.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 10.dp.toPx()
                    val diameter = size.minDimension - stroke
                    val topLeft = Offset(stroke / 2f, stroke / 2f)
                    val arcSize = Size(diameter, diameter)

                    drawCircle(
                        color = AutoSurface,
                        radius = size.minDimension / 2f
                    )

                    drawArc(
                        brush = Brush.sweepGradient(listOf(EmeraldPrimary, CyanAccent)),
                        startAngle = 140f,
                        sweepAngle = 260f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )

                    // Ponteiro estilizado
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val needle = Path().apply {
                        moveTo(cx - 5.dp.toPx(), cy + 6.dp.toPx())
                        lineTo(cx + 26.dp.toPx(), cy - 22.dp.toPx())
                        lineTo(cx + 4.dp.toPx(), cy + 10.dp.toPx())
                        close()
                    }
                    drawPath(path = needle, color = CyanAccent)
                    drawCircle(color = EmeraldPrimary, radius = 6.dp.toPx(), center = Offset(cx, cy))
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Flex",
                    color = TextPrimary,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Scan",
                    color = EmeraldPrimary,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = CyanAccent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "OBD2",
                        color = CyanAccent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Telemetria & Diagnóstico Automotivo",
                color = br.com.isol.flexscan.ui.theme.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE}",
                color = TextMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun FlexScanRoot(viewModel: MainViewModel) {
    val tabs = FlexScanTab.entries
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val connectionStatus by viewModel.connectionStatus.collectAsStateWithLifecycle()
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
    val liveRoutePoints by viewModel.liveRoutePoints.collectAsStateWithLifecycle()
    val dtcs by viewModel.dtcs.collectAsStateWithLifecycle()
    val moduleStatuses by viewModel.moduleStatuses.collectAsStateWithLifecycle()
    val isScanningDtcs by viewModel.isScanningDtcs.collectAsStateWithLifecycle()
    val lastScanTimestamp by viewModel.lastScanTimestamp.collectAsStateWithLifecycle()
    val pairedDevices by viewModel.pairedDevices.collectAsStateWithLifecycle()
    val discoveredDevices by viewModel.discoveredDevices.collectAsStateWithLifecycle()
    val isScanningBluetooth by viewModel.isScanningBluetooth.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPairedDevices()
        viewModel.tryAutoConnect()
    }

    val requestBluetoothPermissions = {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        permissionLauncher.launch(permissions)
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    val hasActiveDtc = dtcs.any { it.severity == DtcSeverity.ACTIVE }

    Scaffold(
        containerColor = AutoBackground,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = AutoSurface,
                    contentColor = TextPrimary
                )
            }
        },
        bottomBar = {
            NavigationBar(containerColor = AutoSurface) {
                tabs.forEachIndexed { index, tab ->
                    val selected = pagerState.currentPage == index
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        },
                        icon = {
                            if (tab == FlexScanTab.DIAGNOSTICO && hasActiveDtc) {
                                BadgedBox(badge = { Badge(containerColor = RedDanger) }) {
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
                            selectedIconColor = CyanAccent,
                            selectedTextColor = CyanAccent,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted,
                            indicatorColor = EmeraldPrimary.copy(alpha = 0.16f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { page ->
            when (tabs[page]) {
                FlexScanTab.PAINEL -> DashboardScreen(
                    telemetry = telemetry,
                    connectionStatus = connectionStatus,
                    vehicleProfile = vehicleProfile,
                    templates = dashboardTemplates,
                    activeTemplate = activeTemplate,
                    onSelectTemplate = viewModel::selectDashboardTemplate,
                    onSaveTemplate = viewModel::saveDashboardTemplate,
                    onDeleteTemplate = viewModel::deleteDashboardTemplate
                )
                FlexScanTab.CONSUMO -> ConsumptionScreen(
                    summary = consumptionSummary,
                    telemetry = telemetry,
                    vehicleProfile = vehicleProfile,
                    savedPlaces = savedPlaces,
                    selectedDestination = selectedDestination,
                    gpsTrackingEnabled = gpsTrackingEnabled,
                    isGpsTracking = isGpsTracking,
                    currentLocation = currentLocation,
                    liveRoutePoints = liveRoutePoints,
                    onSelectPeriod = viewModel::selectPeriod,
                    onSelectCalcMode = viewModel::setConsumptionCalcMode,
                    onSelectFuelType = viewModel::setFuelType,
                    onChangeFlexRatio = viewModel::setFlexEthanolRatio,
                    onToggleGpsTracking = viewModel::toggleGpsTracking,
                    onSelectDestination = viewModel::selectDestination,
                    onAddPlaceFromCurrentGps = viewModel::savePlaceFromCurrentLocation,
                    onAddPlaceFromAddress = viewModel::savePlaceFromAddress,
                    onDeletePlace = viewModel::deleteSavedPlace
                )
                FlexScanTab.DIAGNOSTICO -> DiagnosticsScreen(
                    dtcs = dtcs,
                    moduleStatuses = moduleStatuses,
                    isScanning = isScanningDtcs,
                    lastScanTimestamp = lastScanTimestamp,
                    onRunScan = viewModel::runFullDtcScan,
                    onClearDtcs = viewModel::clearAllDtcs
                )
                FlexScanTab.VIAGENS -> TripsScreen(trips = trips)
                FlexScanTab.CONFIG -> SettingsScreen(
                    vehicleProfile = vehicleProfile,
                    themeMode = themeMode,
                    connectionStatus = connectionStatus,
                    pairedDevices = pairedDevices,
                    discoveredDevices = discoveredDevices,
                    isScanningBluetooth = isScanningBluetooth,
                    onSelectThemeMode = viewModel::setThemeMode,
                    onRequestBluetoothPermissions = requestBluetoothPermissions,
                    onRefreshDevices = viewModel::refreshPairedDevices,
                    onStartBluetoothScan = viewModel::startBluetoothScan,
                    onStopBluetoothScan = viewModel::stopBluetoothScan,
                    onConnectAdapter = viewModel::pairAndConnectAdapter,
                    onDisconnectAdapter = viewModel::disconnectAdapter,
                    onSaveProfile = viewModel::saveVehicleSettings
                )
            }
        }
    }
}

