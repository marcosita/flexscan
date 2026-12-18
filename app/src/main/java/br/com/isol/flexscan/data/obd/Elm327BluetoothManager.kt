package br.com.isol.flexscan.data.obd

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import br.com.isol.flexscan.domain.model.ConnectionState
import br.com.isol.flexscan.domain.model.ConnectionStatus
import br.com.isol.flexscan.domain.model.ConsumptionCalcMode
import br.com.isol.flexscan.domain.model.ConsumptionCalculator
import br.com.isol.flexscan.domain.model.ConsumptionSample
import br.com.isol.flexscan.domain.model.DashboardMetric
import br.com.isol.flexscan.domain.model.DashboardTemplate
import br.com.isol.flexscan.domain.model.DtcInfo
import br.com.isol.flexscan.domain.model.DtcSeverity
import br.com.isol.flexscan.domain.model.PairedBluetoothDevice
import br.com.isol.flexscan.domain.model.PollingRate
import br.com.isol.flexscan.domain.model.TelemetryData
import br.com.isol.flexscan.domain.model.VehicleProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

/**
 * Gerenciador de conexão Bluetooth Classic (SPP/RFCOMM) para adaptadores ELM327.
 * Implementa fila sequencial de comandos AT/PID via Mutex, controle de timeout/retry
 * para clones ELM327 e polling com prioridade (alta frequência vs baixa frequência).
 */
class Elm327BluetoothManager(private val context: Context) {

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val commandMutex = Mutex()
    private var socket: BluetoothSocket? = null
    private var inputStream: InputStream? = null
    private var outputStream: OutputStream? = null
    private var pollingJob: Job? = null

    private val _connectionStatus = MutableStateFlow(ConnectionStatus())
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _telemetry = MutableStateFlow(TelemetryData())
    val telemetry: StateFlow<TelemetryData> = _telemetry.asStateFlow()

    private val _consumptionSamples = MutableStateFlow<List<ConsumptionSample>>(emptyList())
    val consumptionSamples: StateFlow<List<ConsumptionSample>> = _consumptionSamples.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<PairedBluetoothDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<PairedBluetoothDevice>> = _discoveredDevices.asStateFlow()

    private val _isScanningBluetooth = MutableStateFlow(false)
    val isScanningBluetooth: StateFlow<Boolean> = _isScanningBluetooth.asStateFlow()

    private var discoveryReceiver: BroadcastReceiver? = null
    private var pendingPairCallback: ((Boolean) -> Unit)? = null
    private var pendingPairAddress: String? = null
    private val unsupportedPids = mutableSetOf<String>()
    private val noDataCounts = mutableMapOf<String, Int>()
    private var onSessionEndedListener: ((TelemetryData, Long) -> Unit)? = null
    private var onMafUnsupportedListener: (() -> Unit)? = null

    @Volatile
    var currentSessionStartMs: Long = 0L
        private set

    fun setOnSessionEndedListener(listener: (TelemetryData, Long) -> Unit) {
        onSessionEndedListener = listener
    }

    fun setOnMafUnsupportedListener(listener: () -> Unit) {
        onMafUnsupportedListener = listener
    }

    fun hasBluetoothConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasBluetoothScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<PairedBluetoothDevice> {
        val adapter = bluetoothAdapter ?: return emptyList()
        if (!adapter.isEnabled || !hasBluetoothConnectPermission()) return emptyList()
        return try {
            adapter.bondedDevices
                ?.map {
                    PairedBluetoothDevice(
                        name = it.name ?: "ELM327 OBD2",
                        address = it.address,
                        isPaired = true
                    )
                }
                ?.sortedBy { it.name }
                ?: emptyList()
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery(): Boolean {
        val adapter = bluetoothAdapter ?: return false
        if (!adapter.isEnabled || !hasBluetoothConnectPermission() || !hasBluetoothScanPermission()) {
            return false
        }

        stopDiscovery()
        _discoveredDevices.value = emptyList()

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    BluetoothDevice.ACTION_FOUND -> {
                        val device: BluetoothDevice? =
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                intent.getParcelableExtra(
                                    BluetoothDevice.EXTRA_DEVICE,
                                    BluetoothDevice::class.java
                                )
                            } else {
                                @Suppress("DEPRECATION")
                                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                            }
                        device ?: return
                        val addr = device.address ?: return
                        val devName = runCatching { device.name }.getOrNull() ?: "Dispositivo OBD2"
                        val isBonded = runCatching {
                            device.bondState == BluetoothDevice.BOND_BONDED
                        }.getOrDefault(false)

                        if (!isBonded && _discoveredDevices.value.none { it.address == addr }) {
                            _discoveredDevices.value = _discoveredDevices.value + PairedBluetoothDevice(
                                name = devName,
                                address = addr,
                                isPaired = false
                            )
                        }
                    }

                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                        _isScanningBluetooth.value = false
                    }

                    BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                        val device: BluetoothDevice? =
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                intent.getParcelableExtra(
                                    BluetoothDevice.EXTRA_DEVICE,
                                    BluetoothDevice::class.java
                                )
                            } else {
                                @Suppress("DEPRECATION")
                                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                            }
                        val state = intent.getIntExtra(
                            BluetoothDevice.EXTRA_BOND_STATE,
                            BluetoothDevice.BOND_NONE
                        )
                        if (device?.address == pendingPairAddress && state != BluetoothDevice.BOND_BONDING) {
                            val paired = state == BluetoothDevice.BOND_BONDED
                            pendingPairCallback?.invoke(paired)
                            pendingPairCallback = null
                            pendingPairAddress = null
                        }
                    }
                }
            }
        }

        discoveryReceiver = receiver
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)

        return try {
            if (adapter.isDiscovering) adapter.cancelDiscovery()
            val started = adapter.startDiscovery()
            _isScanningBluetooth.value = started
            started
        } catch (_: SecurityException) {
            _isScanningBluetooth.value = false
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        val adapter = bluetoothAdapter
        if (adapter != null && hasBluetoothScanPermission()) {
            runCatching {
                if (adapter.isDiscovering) adapter.cancelDiscovery()
            }
        }
        _isScanningBluetooth.value = false
        discoveryReceiver?.let {
            runCatching { context.unregisterReceiver(it) }
        }
        discoveryReceiver = null
    }

    @SuppressLint("MissingPermission")
    fun requestPairing(deviceAddress: String, onResult: (Boolean) -> Unit) {
        val adapter = bluetoothAdapter
        if (adapter == null || !hasBluetoothConnectPermission()) {
            onResult(false)
            return
        }
        try {
            stopDiscovery()
            val device = adapter.getRemoteDevice(deviceAddress)
            if (device.bondState == BluetoothDevice.BOND_BONDED) {
                onResult(true)
                return
            }
            pendingPairAddress = deviceAddress
            pendingPairCallback = onResult
            if (!device.createBond()) {
                pendingPairAddress = null
                pendingPairCallback = null
                onResult(false)
            }
        } catch (_: SecurityException) {
            onResult(false)
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun connect(
        deviceAddress: String,
        deviceName: String,
        scope: CoroutineScope,
        profileProvider: () -> VehicleProfile,
        activeTemplateProvider: () -> DashboardTemplate
    ): Boolean = withContext(Dispatchers.IO) {
        disconnect()
        unsupportedPids.clear()
        noDataCounts.clear()

        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _connectionStatus.value = ConnectionStatus(
                state = ConnectionState.ERROR,
                deviceName = deviceName,
                statusMessage = "Bluetooth desativado no aparelho"
            )
            return@withContext false
        }

        if (!hasBluetoothConnectPermission()) {
            _connectionStatus.value = ConnectionStatus(
                state = ConnectionState.ERROR,
                deviceName = deviceName,
                statusMessage = "Permissão BLUETOOTH_CONNECT necessária"
            )
            return@withContext false
        }

        _connectionStatus.value = ConnectionStatus(
            state = ConnectionState.CONNECTING,
            deviceName = deviceName,
            statusMessage = "Conectando RFCOMM..."
        )

        try {
            val device = adapter.getRemoteDevice(deviceAddress)
            val rfcommSocket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                runCatching { adapter.cancelDiscovery() }
            }

            rfcommSocket.connect()
            socket = rfcommSocket
            inputStream = rfcommSocket.inputStream
            outputStream = rfcommSocket.outputStream

            _connectionStatus.value = ConnectionStatus(
                state = ConnectionState.INITIALIZING,
                deviceName = deviceName,
                statusMessage = "Inicializando ELM327 (ATZ)..."
            )

            val initialized = initializeElm327()
            if (!initialized) {
                disconnect()
                _connectionStatus.value = ConnectionStatus(
                    state = ConnectionState.ERROR,
                    deviceName = deviceName,
                    statusMessage = "Falha ao inicializar comandos AT"
                )
                return@withContext false
            }

            val atrStartNs = System.nanoTime()
            val batteryV = ObdPidParser.parseBatteryVoltage(sendCommandWithRetry("ATRV")) ?: 12.6f
            val measuredLatency = ((System.nanoTime() - atrStartNs) / 1_000_000L).toInt().coerceIn(1, 2000)
            _connectionStatus.value = ConnectionStatus(
                state = ConnectionState.CONNECTED,
                deviceName = deviceName,
                latencyMs = measuredLatency,
                batteryVoltage = batteryV,
                statusMessage = "ELM327 Conectado"
            )

            startPollingLoop(scope, profileProvider, activeTemplateProvider)
            true
        } catch (e: IOException) {
            disconnect()
            _connectionStatus.value = ConnectionStatus(
                state = ConnectionState.ERROR,
                deviceName = deviceName,
                statusMessage = "Erro de conexão: ${e.localizedMessage ?: "Socket fechado"}"
            )
            false
        } catch (e: SecurityException) {
            disconnect()
            _connectionStatus.value = ConnectionStatus(
                state = ConnectionState.ERROR,
                deviceName = deviceName,
                statusMessage = "Permissão Bluetooth negada"
            )
            false
        }
    }

    private suspend fun initializeElm327(): Boolean {
        // ATST32 (~200ms) evita cortes prematuros em ECUs KWP2000/ISO 9141 lentas (ex.: Gol G4)
        val initCommands = listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATAT2", "ATST32", "ATSP0")
        for (cmd in initCommands) {
            val response = sendCommandWithRetry(cmd, timeoutMs = if (cmd == "ATZ") 2500L else 1000L)
            val upper = response.uppercase()
            if (cmd == "ATZ") {
                if (response.isBlank()) return false
            } else {
                if (upper.isBlank() || upper.contains("?")) return false
                if (!upper.contains("OK") && cmd != "ATAT2") return false
            }
            delay(if (cmd == "ATZ") 300L else 50L)
        }
        // Sondagem de protocolo (BUS INIT) com timeout generoso para KWP/ISO 9141
        val probe = sendCommandWithRetry("0100", timeoutMs = 5000L, retries = 2)
        val probeUpper = probe.uppercase()
        if (probeUpper.contains("UNABLE TO CONNECT") || probeUpper.contains("BUS INIT: ...ERROR")) {
            return false
        }
        return true
    }

    private suspend fun queryPidFast(
        pidCommand: String,
        allowCacheUnsupported: Boolean = true,
        ecuResponding: Boolean = true,
        timeoutMs: Long = 600L
    ): String {
        if (allowCacheUnsupported && pidCommand in unsupportedPids) return ""
        val response = sendCommandWithRetry(pidCommand, timeoutMs = timeoutMs, retries = 1)
        val upper = response.uppercase()
        if (upper.contains("NO DATA")) {
            if (allowCacheUnsupported && ecuResponding) {
                val count = (noDataCounts[pidCommand] ?: 0) + 1
                noDataCounts[pidCommand] = count
                if (count >= 3) {
                    unsupportedPids.add(pidCommand)
                    if (pidCommand == "01101") {
                        onMafUnsupportedListener?.invoke()
                    }
                }
            }
            return ""
        }
        if (upper.contains("?") || upper.contains("UNABLE TO CONNECT") || response.isBlank()) {
            // Falha transitória de barramento: nunca cacheia como PID inexistente
            return ""
        }
        noDataCounts.remove(pidCommand)
        return response
    }

    private fun startPollingLoop(
        scope: CoroutineScope,
        profileProvider: () -> VehicleProfile,
        activeTemplateProvider: () -> DashboardTemplate
    ) {
        pollingJob?.cancel()
        pollingJob = scope.launch(Dispatchers.IO) {
            var cycleCount = 0
            var ecuSilentCycles = 0
            val sessionStartMs = System.currentTimeMillis()
            currentSessionStartMs = sessionStartMs
            var lastCycleNs = System.nanoTime()
            var tripDistanceKm = 0f
            var tripLitersUsed = 0f
            val kmLSmoother = ConsumptionCalculator.MovingAverageFilter(windowMs = 3000L)
            var lastSampleMs = 0L
            _consumptionSamples.value = emptyList()

            var coolantTemp = 0
            var intakeTemp = 25
            var fuelLevel = 0f
            var batteryVoltage = _connectionStatus.value.batteryVoltage

            while (isActive && socket?.isConnected == true) {
                val profile = profileProvider()
                val template = activeTemplateProvider()
                val metrics = template.metrics.toSet()
                val startNs = System.nanoTime()

                // Primeira leitura de RPM usa timeout maior para cobrir BUS INIT lento (KWP/ISO 9141)
                val rpmTimeout = if (cycleCount == 0) 2000L else 650L
                val rpmRaw = queryPidFast("010C1", allowCacheUnsupported = false, ecuResponding = false, timeoutMs = rpmTimeout)
                val parsedRpm = ObdPidParser.parseRpm(rpmRaw)

                if (parsedRpm == null) {
                    ecuSilentCycles++
                    if (ecuSilentCycles >= 3) {
                        // ECU parou de responder: fecha o socket como desconexão real para reconexão limpa
                        val snapshot = _telemetry.value
                        if (snapshot.tripDistanceKm >= 0.05f || snapshot.tripLitersUsed >= 0.01f) {
                            onSessionEndedListener?.invoke(snapshot, sessionStartMs)
                        }
                        closeSocketStreams()
                        _telemetry.value = TelemetryData()
                        _consumptionSamples.value = emptyList()
                        _connectionStatus.value = ConnectionStatus(
                            state = ConnectionState.DISCONNECTED,
                            statusMessage = "Veículo desligado • Desconectado"
                        )
                        return@launch
                    }
                    delay(350L)
                    lastCycleNs = System.nanoTime()
                    continue
                } else {
                    ecuSilentCycles = 0
                }

                val needThrottle = template.showTachometerCluster || metrics.contains(DashboardMetric.THROTTLE_TPS)
                val needLoad = metrics.contains(DashboardMetric.ENGINE_LOAD)
                val needMap = metrics.contains(DashboardMetric.MAP_PRESSURE) ||
                    profile.consumptionCalcMode == ConsumptionCalcMode.MAP_SPEED_DENSITY
                val needMaf = profile.consumptionCalcMode == ConsumptionCalcMode.MAF

                val rpm = parsedRpm ?: _telemetry.value.rpm
                val speed = ObdPidParser.parseSpeed(queryPidFast("010D1", allowCacheUnsupported = false))
                    ?: _telemetry.value.speedKmh

                // Atualiza cluster imediatamente após RPM + Velocidade para menor atraso visual
                val quickGear = ConsumptionCalculator.estimateGear(speed, rpm)
                _telemetry.value = _telemetry.value.copy(
                    rpm = rpm,
                    speedKmh = speed,
                    estimatedGear = quickGear
                )

                val throttle = if (needThrottle) {
                    ObdPidParser.parseThrottle(queryPidFast("01111", allowCacheUnsupported = false))
                        ?: _telemetry.value.throttlePct
                } else _telemetry.value.throttlePct

                val load = if (needLoad) {
                    ObdPidParser.parseEngineLoad(queryPidFast("01041", allowCacheUnsupported = false))
                        ?: _telemetry.value.engineLoadPct
                } else _telemetry.value.engineLoadPct

                var mapKpa = _telemetry.value.mapKpa
                var mafGs = _telemetry.value.mafGramsPerSec
                if (needMaf) {
                    mafGs = ObdPidParser.parseMaf(queryPidFast("01101")) ?: mafGs
                }
                if (needMap) {
                    mapKpa = ObdPidParser.parseMapKpa(queryPidFast("010B1", allowCacheUnsupported = false)) ?: mapKpa
                }

                // --- BAIXA PRIORIDADE (a cada 10 ciclos) ---
                if (cycleCount % 10 == 0) {
                    // Temperatura do motor sempre lida para exibir no marcador vertical do Painel
                    coolantTemp = ObdPidParser.parseCoolantTemp(queryPidFast("01051")) ?: coolantTemp
                    if (metrics.contains(DashboardMetric.INTAKE_TEMP) ||
                        profile.consumptionCalcMode == ConsumptionCalcMode.MAP_SPEED_DENSITY
                    ) {
                        intakeTemp = ObdPidParser.parseIntakeAirTemp(queryPidFast("010F1")) ?: intakeTemp
                    }
                    if (metrics.contains(DashboardMetric.FUEL_LEVEL)) {
                        fuelLevel = ObdPidParser.parseFuelLevel(queryPidFast("012F1")) ?: fuelLevel
                    }
                    if (metrics.contains(DashboardMetric.BATTERY_VOLTAGE) || cycleCount % 30 == 0) {
                        batteryVoltage = ObdPidParser.parseBatteryVoltage(sendCommandWithRetry("ATRV", timeoutMs = 450L, retries = 1)) ?: batteryVoltage
                    }
                }

                val nowNs = System.nanoTime()
                val latencyMs = ((nowNs - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                val dtHours = ((nowNs - lastCycleNs) / 3_600_000_000_000.0).toFloat().coerceIn(0f, 0.005f)
                lastCycleNs = nowNs

                val litersPerHour = if (rpm > 0) {
                    ConsumptionCalculator.calculateLitersPerHour(
                        rpm = rpm,
                        mapKpa = mapKpa,
                        intakeAirTempC = intakeTemp,
                        mafGramsPerSec = mafGs,
                        profile = profile
                    )
                } else 0f

                val rawInstantKmL = ConsumptionCalculator.calculateInstantKmPerLiter(speed, litersPerHour)
                val nowMs = System.currentTimeMillis()
                val instantKmL = kmLSmoother.addAndSmooth(rawInstantKmL, nowMs)

                if (speed > 5 && instantKmL > 0f && (nowMs - lastSampleMs) >= 3000L) {
                    lastSampleMs = nowMs
                    val currentList = _consumptionSamples.value
                    _consumptionSamples.value = (currentList + ConsumptionSample(
                        kmPerLiter = instantKmL,
                        speedKmh = speed,
                        timestampMs = nowMs
                    )).takeLast(1200)
                }

                if (rpm > 0) {
                    tripDistanceKm += speed * dtHours
                    tripLitersUsed += litersPerHour * dtHours
                }
                val tripAvgKmL = if (tripDistanceKm >= 0.05f && tripLitersUsed >= 0.002f) {
                    (tripDistanceKm / tripLitersUsed).coerceIn(1f, 45f)
                } else 0f

                val gear = ConsumptionCalculator.estimateGear(speed, rpm)
                val isEco = rpm in 900..2599 && throttle < 35f && speed > 15

                _telemetry.value = _telemetry.value.copy(
                    rpm = rpm,
                    speedKmh = speed,
                    throttlePct = throttle,
                    engineLoadPct = load,
                    coolantTempC = coolantTemp,
                    intakeAirTempC = intakeTemp,
                    mapKpa = mapKpa,
                    mafGramsPerSec = mafGs,
                    fuelLevelPct = fuelLevel,
                    batteryVoltage = batteryVoltage,
                    instantConsumptionKmL = instantKmL,
                    instantLitersPerHour = litersPerHour,
                    tripAverageKmL = tripAvgKmL,
                    tripDistanceKm = tripDistanceKm,
                    tripLitersUsed = tripLitersUsed,
                    estimatedGear = gear,
                    isEcoActive = isEco,
                    latencyMs = latencyMs
                )

                _connectionStatus.value = _connectionStatus.value.copy(
                    latencyMs = latencyMs,
                    batteryVoltage = batteryVoltage
                )

                cycleCount++
                val tailDelay = if (profile.pollingRate == PollingRate.FAST_10HZ) 10L else 80L
                delay(tailDelay)
            }

            // Se o socket fechou inesperadamente (carro desligado / perda de energia)
            val snapshot = _telemetry.value
            if (snapshot.tripDistanceKm >= 0.05f || snapshot.tripLitersUsed >= 0.01f) {
                onSessionEndedListener?.invoke(snapshot, sessionStartMs)
            }
            _telemetry.value = TelemetryData()
        _consumptionSamples.value = emptyList()
            if (_connectionStatus.value.state == ConnectionState.CONNECTED) {
                _connectionStatus.value = ConnectionStatus(
                    state = ConnectionState.DISCONNECTED,
                    statusMessage = "Conexão encerrada • Veículo desligado"
                )
            }
        }
    }

    data class DtcScanOutcome(
        val dtcs: List<DtcInfo>,
        val isComplete: Boolean,
        val hasError: Boolean
    )

    suspend fun scanDtcsWithOutcome(): DtcScanOutcome = withContext(Dispatchers.IO) {
        if (socket?.isConnected != true) {
            return@withContext DtcScanOutcome(emptyList(), isComplete = false, hasError = true)
        }
        val activeRaw = sendCommandWithRetry("03", timeoutMs = 2500L)
        val pendingRaw = sendCommandWithRetry("07", timeoutMs = 2500L)

        val activeValid = activeRaw.isNotBlank() &&
            (!ObdPidParser.isErrorResponse(activeRaw) || activeRaw.uppercase().contains("NO DATA"))
        val pendingValid = pendingRaw.isNotBlank() &&
            (!ObdPidParser.isErrorResponse(pendingRaw) || pendingRaw.uppercase().contains("NO DATA"))

        if (!activeValid && !pendingValid) {
            return@withContext DtcScanOutcome(emptyList(), isComplete = false, hasError = true)
        }

        val active = if (activeValid) ObdPidParser.parseDtcResponse(activeRaw, DtcSeverity.ACTIVE) else emptyList()
        val pending = if (pendingValid) {
            ObdPidParser.parseDtcResponse(pendingRaw, DtcSeverity.PENDING)
                .filter { pend -> active.none { it.code == pend.code } }
        } else emptyList()

        DtcScanOutcome(
            dtcs = active + pending,
            isComplete = activeValid && pendingValid,
            hasError = false
        )
    }

    suspend fun scanDtcs(): List<DtcInfo> = scanDtcsWithOutcome().dtcs

    suspend fun clearDtcs(): Boolean = withContext(Dispatchers.IO) {
        if (socket?.isConnected != true) return@withContext false
        val current = _telemetry.value
        if (current.speedKmh > 2 || current.rpm > 200) {
            // Trava de segurança: exige veículo parado e motor desligado
            return@withContext false
        }
        val response = sendCommandWithRetry("04", timeoutMs = 2500L)
        response.uppercase().contains("44")
    }

    /**
     * Fila sequencial protegida por Mutex com retry para clones ELM327 instáveis.
     */
    private suspend fun sendCommandWithRetry(
        command: String,
        timeoutMs: Long = 1000L,
        retries: Int = 2
    ): String = commandMutex.withLock {
        repeat(retries) { attempt ->
            val result = sendRawCommand(command, timeoutMs)
            if (result.isNotBlank() && !result.contains("?")) {
                return@withLock result
            }
            if (attempt < retries - 1) delay(60L)
        }
        return@withLock ""
    }

    private suspend fun sendRawCommand(command: String, timeoutMs: Long): String {
        val out = outputStream ?: return ""
        val inp = inputStream ?: return ""
        val result = withTimeoutOrNull(timeoutMs) {
            try {
                // Drena bytes residuais de respostas atrasadas antes de enviar o novo comando
                while (inp.available() > 0) inp.read()

                out.write("$command\r".toByteArray(Charsets.US_ASCII))
                out.flush()

                val sb = StringBuilder()
                val buffer = ByteArray(256)
                while (true) {
                    if (inp.available() > 0) {
                        val read = inp.read(buffer)
                        if (read <= 0) break
                        val chunk = String(buffer, 0, read, Charsets.US_ASCII)
                        sb.append(chunk)
                        if (chunk.contains('>')) break
                    } else {
                        delay(4L)
                    }
                }
                sb.toString()
            } catch (_: IOException) {
                ""
            }
        }
        if (result == null) {
            // Se deu timeout, drena brevemente para evitar contaminar o próximo comando
            delay(40L)
            runCatching { while (inp.available() > 0) inp.read() }
        }
        return result ?: ""
    }

    private fun closeSocketStreams() {
        runCatching { inputStream?.close() }
        runCatching { outputStream?.close() }
        runCatching { socket?.close() }
        inputStream = null
        outputStream = null
        socket = null
    }

    fun disconnect() {
        pollingJob?.cancel()
        pollingJob = null
        closeSocketStreams()
        _telemetry.value = TelemetryData()
        _consumptionSamples.value = emptyList()
        _connectionStatus.value = ConnectionStatus(
            state = ConnectionState.DISCONNECTED,
            statusMessage = "Desconectado"
        )
    }

    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }
}

