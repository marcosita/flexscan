package br.com.isol.flexscan.data.repository

import br.com.isol.flexscan.data.local.VehiclePreferences
import br.com.isol.flexscan.data.local.dao.DtcDao
import br.com.isol.flexscan.data.local.dao.SavedPlaceDao
import br.com.isol.flexscan.data.local.dao.TripDao
import br.com.isol.flexscan.data.local.entity.DtcEntity
import br.com.isol.flexscan.data.local.entity.SavedPlaceEntity
import br.com.isol.flexscan.data.local.entity.TripEntity
import br.com.isol.flexscan.data.location.GpsRouteTracker
import br.com.isol.flexscan.data.location.RoutePoint
import br.com.isol.flexscan.data.obd.Elm327BluetoothManager
import br.com.isol.flexscan.data.obd.ObdSimulatorEngine
import br.com.isol.flexscan.domain.model.ConnectionState
import br.com.isol.flexscan.domain.model.ConnectionStatus
import br.com.isol.flexscan.domain.model.ConsumptionCalcMode
import br.com.isol.flexscan.domain.model.ConsumptionCalculator
import br.com.isol.flexscan.domain.model.ConsumptionSample
import br.com.isol.flexscan.domain.model.DashboardTemplate
import br.com.isol.flexscan.domain.model.DtcInfo
import br.com.isol.flexscan.domain.model.DtcSeverity
import br.com.isol.flexscan.domain.model.PairedBluetoothDevice
import br.com.isol.flexscan.domain.model.TelemetryData
import br.com.isol.flexscan.domain.model.VehicleProfile
import br.com.isol.flexscan.ui.theme.AppThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Repositório principal que unifica telemetria Bluetooth/Simulador,
 * histórico de viagens no Room, locais salvos, rastreamento GPS, códigos DTC e preferências do veículo.
 */
class FlexScanRepository(
    private val bluetoothManager: Elm327BluetoothManager,
    private val simulatorEngine: ObdSimulatorEngine,
    private val tripDao: TripDao,
    private val dtcDao: DtcDao,
    private val savedPlaceDao: SavedPlaceDao,
    private val gpsTracker: GpsRouteTracker,
    private val vehiclePreferences: VehiclePreferences
) {
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var autoReconnectJob: Job? = null

    @Volatile
    private var manualDisconnect = false

    private val _autoReconnectEnabled = MutableStateFlow(true)
    val autoReconnectEnabled: StateFlow<Boolean> = _autoReconnectEnabled.asStateFlow()

    private val _gpsTrackingEnabled = MutableStateFlow(true)
    val gpsTrackingEnabled: StateFlow<Boolean> = _gpsTrackingEnabled.asStateFlow()

    private val _selectedDestination = MutableStateFlow<SavedPlaceEntity?>(null)
    val selectedDestination: StateFlow<SavedPlaceEntity?> = _selectedDestination.asStateFlow()

    private val _mafFallbackNotice = MutableStateFlow<String?>(null)
    val mafFallbackNotice: StateFlow<String?> = _mafFallbackNotice.asStateFlow()

    fun clearMafFallbackNotice() {
        _mafFallbackNotice.value = null
    }

    val vehicleProfile: StateFlow<VehicleProfile> = vehiclePreferences.profile
    val themeMode: StateFlow<AppThemeMode> = vehiclePreferences.themeMode
    val dashboardTemplates: StateFlow<List<DashboardTemplate>> = vehiclePreferences.templates
    val activeTemplateId: StateFlow<String> = vehiclePreferences.activeTemplateId
    val activeTemplate: StateFlow<DashboardTemplate> = combine(
        dashboardTemplates,
        activeTemplateId
    ) { templates, id ->
        templates.firstOrNull { it.id == id } ?: templates.first()
    }.stateIn(
        scope = repoScope,
        started = SharingStarted.Eagerly,
        initialValue = DashboardTemplate.defaults().first()
    )

    val discoveredBluetoothDevices: StateFlow<List<PairedBluetoothDevice>> =
        bluetoothManager.discoveredDevices
    val isScanningBluetooth: StateFlow<Boolean> = bluetoothManager.isScanningBluetooth

    val connectionStatus: StateFlow<ConnectionStatus> = combine(
        bluetoothManager.connectionStatus,
        simulatorEngine.isRunning,
        simulatorEngine.connectionStatus
    ) { btStatus, simRunning, simStatus ->
        if (simRunning) simStatus else btStatus
    }.stateIn(
        scope = repoScope,
        started = SharingStarted.Eagerly,
        initialValue = ConnectionStatus()
    )

    val telemetry: StateFlow<TelemetryData> = combine(
        bluetoothManager.telemetry,
        simulatorEngine.isRunning,
        simulatorEngine.telemetry
    ) { btTel, simRunning, simTel ->
        if (simRunning) simTel else btTel
    }.stateIn(
        scope = repoScope,
        started = SharingStarted.Eagerly,
        initialValue = TelemetryData()
    )
    val liveConsumptionSamples: StateFlow<List<ConsumptionSample>> = bluetoothManager.consumptionSamples

    val trips: Flow<List<TripEntity>> = tripDao.observeAllTrips()
    val savedPlaces: Flow<List<SavedPlaceEntity>> = savedPlaceDao.observeAllPlaces()

    val isGpsTracking: StateFlow<Boolean> = gpsTracker.isTracking
    val currentLocation: StateFlow<RoutePoint?> = gpsTracker.currentLocation
    val liveRoutePoints: StateFlow<List<RoutePoint>> = gpsTracker.routePoints

    init {
        bluetoothManager.setOnSessionEndedListener { snapshot, sessionStartMs ->
            saveRealTrip(snapshot, sessionStartMs)
        }
        bluetoothManager.setOnMafUnsupportedListener {
            val current = vehicleProfile.value
            if (current.consumptionCalcMode == ConsumptionCalcMode.MAF) {
                vehiclePreferences.updateProfile(
                    current.copy(consumptionCalcMode = ConsumptionCalcMode.MAP_SPEED_DENSITY)
                )
                _mafFallbackNotice.value = "Sensor MAF indisponível neste veículo — cálculo alterado para Speed-Density (MAP)."
            }
        }
        startAutoReconnectLoop()
    }

    val dtcs: Flow<List<DtcInfo>> = dtcDao.observeAllDtcs().map { list ->
        list.map { entity ->
            DtcInfo(
                code = entity.code,
                title = entity.title,
                description = entity.description,
                probableCause = entity.probableCause,
                severity = runCatching { DtcSeverity.valueOf(entity.severity) }
                    .getOrDefault(DtcSeverity.ACTIVE),
                timestamp = entity.detectedAtMs
            )
        }
    }

    fun getPairedBluetoothDevices(): List<PairedBluetoothDevice> =
        bluetoothManager.getPairedDevices()

    fun hasBluetoothPermission(): Boolean = bluetoothManager.hasBluetoothConnectPermission()

    fun hasBluetoothScanPermission(): Boolean = bluetoothManager.hasBluetoothScanPermission()

    fun startBluetoothDiscovery(): Boolean = bluetoothManager.startDiscovery()

    fun stopBluetoothDiscovery() = bluetoothManager.stopDiscovery()

    fun pairDevice(address: String, onResult: (Boolean) -> Unit) =
        bluetoothManager.requestPairing(address, onResult)

    fun connectToAdapter(address: String, name: String) {
        manualDisconnect = false
        repoScope.launch {
            simulatorEngine.stop()
            val ok = bluetoothManager.connect(
                deviceAddress = address,
                deviceName = name,
                scope = repoScope,
                profileProvider = { vehicleProfile.value },
                activeTemplateProvider = { activeTemplate.value }
            )
            if (ok && _gpsTrackingEnabled.value && gpsTracker.hasLocationPermission()) {
                gpsTracker.startTracking(resetRoute = true)
            }
        }
    }

    fun tryAutoConnectIfConfigured() {
        if (manualDisconnect || !_autoReconnectEnabled.value) return
        val addr = vehicleProfile.value.selectedAdapterAddress ?: return
        val name = vehicleProfile.value.selectedAdapterName ?: "ELM327 OBD2"
        val state = connectionStatus.value.state
        if (state == ConnectionState.DISCONNECTED || state == ConnectionState.ERROR) {
            if (bluetoothManager.hasBluetoothConnectPermission()) {
                connectToAdapter(addr, name)
            }
        }
    }

    private fun startAutoReconnectLoop() {
        autoReconnectJob?.cancel()
        autoReconnectJob = repoScope.launch {
            delay(1800L)
            var backoffMs = 4000L
            while (isActive) {
                if (!manualDisconnect && _autoReconnectEnabled.value && !simulatorEngine.isRunning.value) {
                    val addr = vehicleProfile.value.selectedAdapterAddress
                    val name = vehicleProfile.value.selectedAdapterName ?: "ELM327 OBD2"
                    val state = bluetoothManager.connectionStatus.value.state
                    if (addr != null &&
                        (state == ConnectionState.DISCONNECTED || state == ConnectionState.ERROR) &&
                        bluetoothManager.hasBluetoothConnectPermission()
                    ) {
                        val ok = bluetoothManager.connect(
                            deviceAddress = addr,
                            deviceName = name,
                            scope = repoScope,
                            profileProvider = { vehicleProfile.value },
                            activeTemplateProvider = { activeTemplate.value }
                        )
                        if (ok) {
                            backoffMs = 4000L
                            if (_gpsTrackingEnabled.value && gpsTracker.hasLocationPermission()) {
                                gpsTracker.startTracking(resetRoute = true)
                            }
                        } else {
                            backoffMs = (backoffMs + 2000L).coerceAtMost(10000L)
                        }
                    } else {
                        backoffMs = 4000L
                    }
                }
                delay(backoffMs)
            }
        }
    }

    fun selectDashboardTemplate(id: String) {
        vehiclePreferences.setActiveTemplate(id)
    }

    fun setThemeMode(mode: AppThemeMode) {
        vehiclePreferences.setThemeMode(mode)
    }

    fun saveDashboardTemplate(template: DashboardTemplate) {
        val current = dashboardTemplates.value.toMutableList()
        val idx = current.indexOfFirst { it.id == template.id }
        if (idx >= 0) {
            current[idx] = template
        } else {
            current.add(template)
        }
        vehiclePreferences.saveTemplates(current)
        vehiclePreferences.setActiveTemplate(template.id)
    }

    fun deleteDashboardTemplate(id: String) {
        val current = dashboardTemplates.value
        if (current.size <= 1) return
        val updated = current.filterNot { it.id == id }
        vehiclePreferences.saveTemplates(updated)
        if (activeTemplateId.value == id) {
            vehiclePreferences.setActiveTemplate(updated.first().id)
        }
    }

    fun disconnectAdapter() {
        manualDisconnect = true
        simulatorEngine.stop()
        val snapshot = telemetry.value
        val startMs = bluetoothManager.currentSessionStartMs.takeIf { it > 0L }
            ?: (System.currentTimeMillis() - 60_000L)
        if (snapshot.tripDistanceKm >= 0.05f || snapshot.tripLitersUsed >= 0.01f) {
            saveRealTrip(snapshot, startMs)
        } else {
            gpsTracker.stopTracking()
        }
        bluetoothManager.disconnect()
    }

    fun startDemoMode() {
        manualDisconnect = true
        bluetoothManager.disconnect()
        simulatorEngine.start(repoScope) { vehicleProfile.value }
    }

    fun stopDemoMode() {
        simulatorEngine.stop()
    }

    fun setGpsTrackingEnabled(enabled: Boolean) {
        _gpsTrackingEnabled.value = enabled
        if (enabled && gpsTracker.hasLocationPermission()) {
            gpsTracker.startTracking(resetRoute = false)
        } else if (!enabled) {
            gpsTracker.stopTracking()
        }
    }

    fun hasLocationPermission(): Boolean = gpsTracker.hasLocationPermission()

    fun selectDestination(place: SavedPlaceEntity?) {
        _selectedDestination.value = place
    }

    suspend fun savePlaceFromCurrentLocation(name: String, category: String): Boolean {
        if (!gpsTracker.hasLocationPermission()) return false
        val loc = gpsTracker.getBestLastKnownLocation()
        val currentPt = gpsTracker.currentLocation.value
        val lat = loc?.latitude ?: currentPt?.latitude ?: return false
        val lon = loc?.longitude ?: currentPt?.longitude ?: return false
        val addr = gpsTracker.reverseGeocode(lat, lon) ?: String.format("%.5f, %.5f", lat, lon)
        savedPlaceDao.insertPlace(
            SavedPlaceEntity(
                name = name.ifBlank { "Local" },
                category = category,
                addressText = addr,
                latitude = lat,
                longitude = lon
            )
        )
        return true
    }

    suspend fun savePlaceFromAddress(name: String, category: String, addressQuery: String): Boolean {
        val coords = gpsTracker.geocodeAddress(addressQuery) ?: return false
        savedPlaceDao.insertPlace(
            SavedPlaceEntity(
                name = name.ifBlank { addressQuery },
                category = category,
                addressText = addressQuery,
                latitude = coords.first,
                longitude = coords.second
            )
        )
        return true
    }

    suspend fun deleteSavedPlace(id: Long) {
        if (_selectedDestination.value?.id == id) {
            _selectedDestination.value = null
        }
        savedPlaceDao.deletePlace(id)
    }

    suspend fun deleteTrip(id: Long) {
        tripDao.deleteTrip(id)
    }

    suspend fun restoreTrip(trip: TripEntity) {
        tripDao.insertTrip(trip)
    }

    fun updateVehicleProfile(profile: VehicleProfile) {
        vehiclePreferences.updateProfile(profile)
    }

    /**
     * Executa leitura real Mode 03 e Mode 07 via ELM327.
     * Retorna null se o adaptador não estiver conectado.
     */
    suspend fun scanDtcsWithOutcome(): Elm327BluetoothManager.DtcScanOutcome? {
        if (connectionStatus.value.state != ConnectionState.CONNECTED) {
            return null
        }

        val outcome = bluetoothManager.scanDtcsWithOutcome()
        if (!outcome.hasError) {
            val now = System.currentTimeMillis()
            dtcDao.clearAll()
            if (outcome.dtcs.isNotEmpty()) {
                dtcDao.insertAll(
                    outcome.dtcs.map {
                        DtcEntity(
                            code = it.code,
                            title = it.title,
                            description = it.description,
                            probableCause = it.probableCause,
                            severity = it.severity.name,
                            detectedAtMs = now
                        )
                    }
                )
            }
        }
        return outcome
    }

    suspend fun scanDtcs(): List<DtcInfo>? = scanDtcsWithOutcome()?.dtcs

    suspend fun clearDtcs(): Boolean {
        if (connectionStatus.value.state != ConnectionState.CONNECTED) {
            return false
        }
        val clearedOnEcu = bluetoothManager.clearDtcs()
        if (clearedOnEcu) {
            dtcDao.clearAll()
        }
        return clearedOnEcu
    }

    private fun saveRealTrip(data: TelemetryData, sessionStartMs: Long) {
        val profile = vehicleProfile.value
        val dist = data.tripDistanceKm.toDouble().coerceAtLeast(0.01)
        val liters = data.tripLitersUsed.toDouble().coerceAtLeast(0.005)
        val avgKmL = (dist / liters).coerceIn(1.5, 40.0)
        val cost = liters * profile.fuelPricePerLiter
        val eco = ConsumptionCalculator.calculateEcoScore(avgKmL.toFloat(), profile.fuelType)
        val nowMs = System.currentTimeMillis()
        val durationSec = ((nowMs - sessionStartMs) / 1000L).coerceAtLeast(10L)
        val avgSpeed = ((dist / (durationSec / 3600.0))).coerceIn(5.0, 180.0)

        val routePoints = gpsTracker.routePoints.value
        gpsTracker.clearRoute()
        val routeJson = RoutePoint.listToJson(routePoints)
        val samplesJson = ConsumptionSample.listToJson(bluetoothManager.consumptionSamples.value)

        repoScope.launch {
            val places = savedPlaces.first()
            val startPt = routePoints.firstOrNull()
            val endPt = routePoints.lastOrNull()
            val originPlace = startPt?.let { findNearestPlace(it, places) }
            val destPlace = _selectedDestination.value ?: endPt?.let { findNearestPlace(it, places) }

            val originName = originPlace?.name ?: ""
            val destName = destPlace?.name ?: ""
            val title = when {
                originName.isNotBlank() && destName.isNotBlank() && originName != destName ->
                    "$originName → $destName"
                destName.isNotBlank() -> "Trajeto → $destName"
                originName.isNotBlank() -> "Saída de $originName"
                else -> "Viagem • ${profile.modelName}"
            }

            tripDao.insertTrip(
                TripEntity(
                    title = title,
                    timestampMs = nowMs,
                    distanceKm = dist,
                    durationSeconds = durationSec,
                    avgSpeedKmh = avgSpeed,
                    maxSpeedKmh = maxOf(data.speedKmh, avgSpeed.toInt()),
                    maxRpm = maxOf(data.rpm, 1000),
                    avgConsumptionKmL = avgKmL,
                    litersConsumed = liters,
                    totalCostBrl = cost,
                    fuelTypeLabel = profile.fuelType.label,
                    ecoScore = eco,
                    routeType = if (avgSpeed > 65.0) "Rodovia" else if (avgSpeed > 38.0) "Misto" else "Urbano",
                    originName = originName,
                    destinationName = destName,
                    routePointsJson = routeJson,
                    consumptionSamplesJson = samplesJson
                )
            )
        }
    }

    private fun findNearestPlace(point: RoutePoint, places: List<SavedPlaceEntity>): SavedPlaceEntity? {
        return places.minByOrNull {
            GpsRouteTracker.distanceMeters(point.latitude, point.longitude, it.latitude, it.longitude)
        }?.takeIf {
            GpsRouteTracker.distanceMeters(point.latitude, point.longitude, it.latitude, it.longitude) <= 300f
        }
    }
}

