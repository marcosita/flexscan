package br.com.isol.flexscan.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import br.com.isol.flexscan.data.local.entity.SavedPlaceEntity
import br.com.isol.flexscan.data.local.entity.TripEntity
import br.com.isol.flexscan.data.location.RoutePoint
import br.com.isol.flexscan.data.repository.FlexScanRepository
import br.com.isol.flexscan.domain.model.ConnectionStatus
import br.com.isol.flexscan.domain.model.ConsumptionCalcMode
import br.com.isol.flexscan.domain.model.ConsumptionCalculator
import br.com.isol.flexscan.domain.model.ConsumptionSample
import br.com.isol.flexscan.domain.model.DashboardTemplate
import br.com.isol.flexscan.domain.model.DtcInfo
import br.com.isol.flexscan.domain.model.DtcSeverity
import br.com.isol.flexscan.domain.model.FuelType
import br.com.isol.flexscan.domain.model.ModuleStatus
import br.com.isol.flexscan.domain.model.PairedBluetoothDevice
import br.com.isol.flexscan.domain.model.PollingRate
import br.com.isol.flexscan.domain.model.TelemetryData
import br.com.isol.flexscan.domain.model.VehicleProfile
import br.com.isol.flexscan.ui.theme.AppThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StatsPeriod(val label: String, val daysBack: Int) {
    TODAY("Hoje", 1),
    SEVEN_DAYS("7 dias", 7),
    THIRTY_DAYS("30 dias", 30)
}

data class ConsumptionSummaryUi(
    val period: StatsPeriod = StatsPeriod.SEVEN_DAYS,
    val avgKmL: Double = 0.0,
    val totalDistanceKm: Double = 0.0,
    val totalLiters: Double = 0.0,
    val totalCostBrl: Double = 0.0,
    val ecoScore: Int = 85,
    val effectiveAfr: Double = 13.2,
    val chartPoints: List<Pair<String, Float>> = emptyList()
)

class MainViewModel(private val repository: FlexScanRepository) : ViewModel() {

    val telemetry: StateFlow<TelemetryData> = repository.telemetry
    val liveConsumptionSamples: StateFlow<List<ConsumptionSample>> = repository.liveConsumptionSamples
    val connectionStatus: StateFlow<ConnectionStatus> = repository.connectionStatus
    val vehicleProfile: StateFlow<VehicleProfile> = repository.vehicleProfile
    val themeMode: StateFlow<AppThemeMode> = repository.themeMode
    val dashboardTemplates: StateFlow<List<DashboardTemplate>> = repository.dashboardTemplates
    val activeTemplate: StateFlow<DashboardTemplate> = repository.activeTemplate

    val trips: StateFlow<List<TripEntity>> = repository.trips.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val savedPlaces: StateFlow<List<SavedPlaceEntity>> = repository.savedPlaces.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val isGpsTracking: StateFlow<Boolean> = repository.isGpsTracking
    val gpsTrackingEnabled: StateFlow<Boolean> = repository.gpsTrackingEnabled
    val currentLocation: StateFlow<RoutePoint?> = repository.currentLocation
    val liveRoutePoints: StateFlow<List<RoutePoint>> = repository.liveRoutePoints
    val selectedDestination: StateFlow<SavedPlaceEntity?> = repository.selectedDestination

    val dtcs: StateFlow<List<DtcInfo>> = repository.dtcs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _selectedPeriod = MutableStateFlow(StatsPeriod.SEVEN_DAYS)
    val selectedPeriod: StateFlow<StatsPeriod> = _selectedPeriod.asStateFlow()

    private val _diagnosticStatus = MutableStateFlow(DiagnosticStatus.NOT_VERIFIED)
    val diagnosticStatus: StateFlow<DiagnosticStatus> = _diagnosticStatus.asStateFlow()

    val dashboardPresentation: StateFlow<DashboardPresentation> = combine(
        connectionStatus,
        telemetry,
        vehicleProfile
    ) { status, tel, profile ->
        TelemetryPresentationMapper.mapDashboard(
            status = status,
            telemetry = tel,
            hasConfiguredAdapter = !profile.selectedAdapterAddress.isNullOrBlank()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TelemetryPresentationMapper.mapDashboard(
            ConnectionStatus(),
            TelemetryData(),
            hasConfiguredAdapter = false
        )
    )

    private val _isScanningDtcs = MutableStateFlow(false)
    val isScanningDtcs: StateFlow<Boolean> = _isScanningDtcs.asStateFlow()

    private val _lastScanTimestamp = MutableStateFlow<Long?>(null)
    val lastScanTimestamp: StateFlow<Long?> = _lastScanTimestamp.asStateFlow()

    private val _pairedDevices = MutableStateFlow<List<PairedBluetoothDevice>>(emptyList())
    val pairedDevices: StateFlow<List<PairedBluetoothDevice>> = _pairedDevices.asStateFlow()

    val discoveredDevices: StateFlow<List<PairedBluetoothDevice>> = repository.discoveredBluetoothDevices
    val isScanningBluetooth: StateFlow<Boolean> = repository.isScanningBluetooth

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val consumptionSummary: StateFlow<ConsumptionSummaryUi> = combine(
        trips,
        _selectedPeriod,
        vehicleProfile,
        telemetry
    ) { allTrips, period, profile, live ->
        val cutoff = System.currentTimeMillis() - period.daysBack * 24L * 60L * 60L * 1000L
        val filtered = allTrips.filter { it.timestampMs >= cutoff }

        val liveDist = live.tripDistanceKm.toDouble().coerceAtLeast(0.0)
        val liveLiters = live.tripLitersUsed.toDouble().coerceAtLeast(0.0)
        val hasLive = liveDist >= 0.02 || liveLiters >= 0.005

        if (filtered.isEmpty() && !hasLive) {
            ConsumptionSummaryUi(
                period = period,
                avgKmL = 0.0,
                totalDistanceKm = 0.0,
                totalLiters = 0.0,
                totalCostBrl = 0.0,
                ecoScore = 0,
                effectiveAfr = ConsumptionCalculator.effectiveAfr(profile),
                chartPoints = emptyList()
            )
        } else {
            val savedDist = filtered.sumOf { it.distanceKm }
            val savedLiters = filtered.sumOf { it.litersConsumed }
            val totalDist = savedDist + liveDist
            val totalLiters = savedLiters + liveLiters

            val rawAvg = if (totalLiters > 0.001 && totalDist > 0.01) {
                totalDist / totalLiters
            } else if (live.tripAverageKmL > 0f) {
                live.tripAverageKmL.toDouble()
            } else if (filtered.isNotEmpty()) {
                filtered.map { it.avgConsumptionKmL }.average()
            } else 0.0

            val avgKmL = rawAvg.coerceIn(0.0, 45.0)
            val cost = totalLiters * profile.fuelPricePerLiter
            val eco = if (avgKmL > 0.0) {
                ConsumptionCalculator.calculateEcoScore(avgKmL.toFloat(), profile.fuelType)
            } else 0

            val chartPoints = buildList {
                filtered.take(6).reversed().forEachIndexed { idx, trip ->
                    add("V${idx + 1}" to trip.avgConsumptionKmL.toFloat())
                }
                if (hasLive && live.tripAverageKmL > 0f) {
                    add("Atual" to live.tripAverageKmL)
                }
            }

            ConsumptionSummaryUi(
                period = period,
                avgKmL = avgKmL,
                totalDistanceKm = totalDist,
                totalLiters = totalLiters,
                totalCostBrl = cost,
                ecoScore = eco,
                effectiveAfr = ConsumptionCalculator.effectiveAfr(profile),
                chartPoints = chartPoints
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ConsumptionSummaryUi()
    )

    val moduleStatuses: StateFlow<List<ModuleStatus>> = dtcs.combine(_lastScanTimestamp) { dtcList, lastScan ->
        if (lastScan == null || dtcList.isEmpty()) {
            emptyList()
        } else {
            val areas = mutableListOf<ModuleStatus>()
            val ecuDtcs = dtcList.filter { it.code.startsWith("P01") || it.code.startsWith("P02") || it.code.startsWith("P03") || it.code.startsWith("P05") || it.code.startsWith("P06") }
            if (ecuDtcs.isNotEmpty()) {
                areas.add(
                    ModuleStatus(
                        name = "Injeção / Motor",
                        code = ecuDtcs.joinToString(", ") { it.code },
                        isOk = false,
                        statusText = "${ecuDtcs.size} código(s)"
                    )
                )
            }
            val emissionDtcs = dtcList.filter { it.code.startsWith("P04") }
            if (emissionDtcs.isNotEmpty()) {
                areas.add(
                    ModuleStatus(
                        name = "Emissões / Catalisador",
                        code = emissionDtcs.joinToString(", ") { it.code },
                        isOk = false,
                        statusText = "${emissionDtcs.size} código(s)"
                    )
                )
            }
            val otherDtcs = dtcList.filter { it !in ecuDtcs && it !in emissionDtcs }
            if (otherDtcs.isNotEmpty()) {
                areas.add(
                    ModuleStatus(
                        name = "Outros Sistemas",
                        code = otherDtcs.joinToString(", ") { it.code },
                        isOk = false,
                        statusText = "${otherDtcs.size} código(s)"
                    )
                )
            }
            areas
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        refreshPairedDevices()
        repository.tryAutoConnectIfConfigured()
        viewModelScope.launch {
            repository.mafFallbackNotice.collect { notice ->
                if (notice != null) {
                    showToast(notice)
                    repository.clearMafFallbackNotice()
                }
            }
        }
    }

    fun tryAutoConnect() {
        repository.tryAutoConnectIfConfigured()
    }

    fun toggleGpsTracking(enabled: Boolean) {
        if (enabled && !repository.hasLocationPermission()) {
            showToast("Conceda permissão de Localização para acompanhar a rota por GPS.")
            return
        }
        repository.setGpsTrackingEnabled(enabled)
        showToast(if (enabled) "Rastreamento GPS de rota ativado." else "Rastreamento GPS pausado.")
    }

    fun selectDestination(place: SavedPlaceEntity?) {
        repository.selectDestination(place)
        if (place != null) {
            showToast("Destino selecionado: ${place.name}")
        }
    }

    fun savePlaceFromCurrentLocation(name: String, category: String) {
        viewModelScope.launch {
            val ok = repository.savePlaceFromCurrentLocation(name, category)
            showToast(
                if (ok) "Local '$name' salvo com sua posição GPS atual!"
                else "Não foi possível obter a posição GPS. Verifique a permissão de localização."
            )
        }
    }

    fun savePlaceFromAddress(name: String, category: String, address: String) {
        viewModelScope.launch {
            val ok = repository.savePlaceFromAddress(name, category, address)
            showToast(
                if (ok) "Endereço '$name' salvo!"
                else "Não foi possível localizar o endereço '$address'. Tente incluir cidade/UF."
            )
        }
    }

    fun deleteSavedPlace(id: Long) {
        viewModelScope.launch {
            repository.deleteSavedPlace(id)
            showToast("Local removido.")
        }
    }

    fun deleteTrip(trip: TripEntity) {
        viewModelScope.launch {
            repository.deleteTrip(trip.id)
        }
    }

    fun restoreTrip(trip: TripEntity) {
        viewModelScope.launch {
            repository.restoreTrip(trip)
        }
    }

    fun selectDashboardTemplate(id: String) {
        repository.selectDashboardTemplate(id)
    }

    fun setThemeMode(mode: AppThemeMode) {
        repository.setThemeMode(mode)
    }

    fun saveDashboardTemplate(template: DashboardTemplate) {
        repository.saveDashboardTemplate(template)
        showToast("Template '${template.name}' salvo!")
    }

    fun deleteDashboardTemplate(id: String) {
        repository.deleteDashboardTemplate(id)
        showToast("Template removido.")
    }

    fun selectPeriod(period: StatsPeriod) {
        _selectedPeriod.value = period
    }

    fun setConsumptionCalcMode(mode: ConsumptionCalcMode) {
        val updated = vehicleProfile.value.copy(consumptionCalcMode = mode)
        repository.updateVehicleProfile(updated)
        showToast("Cálculo alterado para ${mode.label}")
    }

    fun setFuelType(fuelType: FuelType) {
        val updated = vehicleProfile.value.copy(fuelType = fuelType)
        repository.updateVehicleProfile(updated)
    }

    fun setFlexEthanolRatio(ratio: Double) {
        val updated = vehicleProfile.value.copy(
            fuelType = FuelType.FLEX_MIX,
            flexEthanolRatio = ratio.coerceIn(0.0, 1.0)
        )
        repository.updateVehicleProfile(updated)
    }

    fun runFullDtcScan() {
        if (_isScanningDtcs.value) return
        viewModelScope.launch {
            _isScanningDtcs.value = true
            _diagnosticStatus.value = DiagnosticStatus.SCANNING
            val outcome = repository.scanDtcsWithOutcome()
            _isScanningDtcs.value = false
            if (outcome == null) {
                _diagnosticStatus.value = DiagnosticStatus.FAILED
                showToast("Conecte ao adaptador ELM327 primeiro para ler a ECU.")
                return@launch
            }
            if (outcome.hasError) {
                _diagnosticStatus.value = DiagnosticStatus.FAILED
                showToast("Não foi possível concluir a leitura da ECU.")
                return@launch
            }
            _lastScanTimestamp.value = System.currentTimeMillis()
            val found = outcome.dtcs
            _diagnosticStatus.value = when {
                found.isNotEmpty() -> DiagnosticStatus.CODES_FOUND
                !outcome.isComplete -> DiagnosticStatus.INCOMPLETE
                else -> DiagnosticStatus.NO_CODES_FOUND
            }
            val activeCount = found.count { it.severity == DtcSeverity.ACTIVE }
            showToast(
                when {
                    found.isNotEmpty() -> "Varredura concluída: ${found.size} código(s) ($activeCount ativo)."
                    !outcome.isComplete -> "Leitura incompleta: verifique a ignição e tente novamente."
                    else -> "Nenhum código encontrado nesta leitura."
                }
            )
        }
    }

    fun startDemoMode() {
        repository.startDemoMode()
        showToast("Modo demonstração ativo (dados simulados).")
    }

    fun stopDemoMode() {
        repository.stopDemoMode()
        showToast("Modo demonstração encerrado.")
    }

    fun clearAllDtcs() {
        viewModelScope.launch {
            val ok = repository.clearDtcs()
            showToast(
                if (ok) "Comando Mode 04 enviado: códigos apagados com sucesso!"
                else "Conecte ao adaptador ELM327 para limpar os códigos na ECU."
            )
        }
    }

    fun refreshPairedDevices() {
        _pairedDevices.value = repository.getPairedBluetoothDevices()
    }

    fun startBluetoothScan() {
        if (!repository.hasBluetoothPermission() || !repository.hasBluetoothScanPermission()) {
            showToast("Conceda as permissões de Bluetooth e Localização primeiro.")
            return
        }
        val started = repository.startBluetoothDiscovery()
        if (started) {
            showToast("Buscando adaptadores ELM327 próximos...")
        } else {
            showToast("Verifique se o Bluetooth do celular está ligado.")
        }
    }

    fun stopBluetoothScan() {
        repository.stopBluetoothDiscovery()
    }

    fun pairAndConnectAdapter(device: PairedBluetoothDevice) {
        if (device.isPaired) {
            connectAdapter(device)
        } else {
            showToast("Solicitando pareamento com ${device.name}...")
            repository.pairDevice(device.address) { paired ->
                refreshPairedDevices()
                if (paired) {
                    connectAdapter(device.copy(isPaired = true))
                } else {
                    showToast("Pareamento não concluído. Verifique o PIN (1234 ou 0000).")
                }
            }
        }
    }

    fun connectAdapter(device: PairedBluetoothDevice) {
        val updated = vehicleProfile.value.copy(
            selectedAdapterAddress = device.address,
            selectedAdapterName = device.name
        )
        repository.updateVehicleProfile(updated)
        repository.connectToAdapter(device.address, device.name)
        showToast("Conectando a ${device.name}...")
    }

    fun disconnectAdapter() {
        repository.disconnectAdapter()
        showToast("Adaptador ELM327 desconectado.")
    }

    fun saveVehicleSettings(
        modelName: String,
        displacementLiters: Double,
        volumetricEfficiencyPct: Double,
        fuelType: FuelType,
        fuelPricePerLiter: Double,
        pollingRate: PollingRate
    ) {
        val updated = vehicleProfile.value.copy(
            modelName = modelName.ifBlank { "Veículo OBD2" },
            displacementLiters = displacementLiters.coerceIn(0.6, 8.0),
            volumetricEfficiencyPct = volumetricEfficiencyPct.coerceIn(40.0, 120.0),
            fuelType = fuelType,
            fuelPricePerLiter = fuelPricePerLiter.coerceIn(1.0, 25.0),
            pollingRate = pollingRate
        )
        repository.updateVehicleProfile(updated)
        showToast("Perfil do veículo salvo e fórmulas recalculadas!")
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    class Factory(private val repository: FlexScanRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}

