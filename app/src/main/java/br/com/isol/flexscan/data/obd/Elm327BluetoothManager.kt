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

    private val _discoveredDevices = MutableStateFlow<List<PairedBluetoothDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<PairedBluetoothDevice>> = _discoveredDevices.asStateFlow()

    private val _isScanningBluetooth = MutableStateFlow(false)
    val isScanningBluetooth: StateFlow<Boolean> = _isScanningBluetooth.asStateFlow()

    private var discoveryReceiver: BroadcastReceiver? = null
    private var pendingPairCallback: ((Boolean) -> Unit)? = null
    private var pendingPairAddress: String? = null
    private val unsupportedPids = mutableSetOf<String>()
    private var onSessionEndedListener: ((TelemetryData, Long) -> Unit)? = null

    fun setOnSessionEndedListener(listener: (TelemetryData, Long) -> Unit) {
        onSessionEndedListener = listener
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

            val batteryV = ObdPidParser.parseBatteryVoltage(sendCommandWithRetry("ATRV")) ?: 12.6f
            _connectionStatus.value = ConnectionStatus(
                state = ConnectionState.CONNECTED,
                deviceName = deviceName,
                latencyMs = 24,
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
        // ATS0 remove espaços; ATAT2 ativa timing adaptativo agressivo; ATST19 reduz timeout para ~100ms
        val initCommands = listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATAT2", "ATST19", "ATSP0")
        for (cmd in initCommands) {
            val response = sendCommandWithRetry(cmd, timeoutMs = if (cmd == "ATZ") 2500L else 900L)
            if (response.isBlank() && cmd == "ATZ") {
                return false
            }
            delay(if (cmd == "ATZ") 300L else 40L)
        }
        return true
    }

    private suspend fun queryPidFast(pidCommand: String, allowCacheUnsupported: Boolean = true): String {
        if (allowCacheUnsupported && pidCommand in unsupportedPids) return ""
        val response = sendCommandWithRetry(pidCommand, timeoutMs = 450L, retries = 1)
        val upper = response.uppercase()
        if (upper.contains("NO DATA") || upper.contains("?") || upper.contains("UNABLE TO CONNECT")) {
            if (allowCacheUnsupported) {
                unsupportedPids.add(pidCommand)
            }
            return ""
        }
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
            var ecuSleeping = false
            var sessionStartMs = System.currentTimeMillis()
            var lastCycleNs = System.nanoTime()
            var tripDistanceKm = 0f
            var tripLitersUsed = 0f

            var coolantTemp = 0
            var intakeTemp = 25
            var fuelLevel = 0f
            var batteryVoltage = _connectionStatus.value.batteryVoltage

            while (isActive && socket?.isConnected == true) {
                val profile = profileProvider()
                val template = activeTemplateProvider()
                val metrics = template.metrics.toSet()
                val startNs = System.nanoTime()

                // Sempre lê RPM para detectar ignição ligada/desligada e calcular consumo
                val rpmRaw = queryPidFast("010C1", allowCacheUnsupported = false)
                val parsedRpm = ObdPidParser.parseRpm(rpmRaw)

                if (parsedRpm == null) {
                    ecuSilentCycles++
                    if (ecuSilentCycles >= 3) {
                        if (!ecuSleeping) {
                            ecuSleeping = true
                            val snapshot = _telemetry.value
                            if (snapshot.tripDistanceKm >= 0.05f || snapshot.tripLitersUsed >= 0.01f) {
                                onSessionEndedListener?.invoke(snapshot, sessionStartMs)
                            }
                            tripDistanceKm = 0f
                            tripLitersUsed = 0f
                            coolantTemp = 0
                            intakeTemp = 25
                            fuelLevel = 0f
                            _telemetry.value = TelemetryData()
                            _connectionStatus.value = _connectionStatus.value.copy(
                                statusMessage = "Veículo desligado • Aguardando ignição..."
                            )
                        }
                        delay(1000L)
                        lastCycleNs = System.nanoTime()
                        continue
                    }
                } else {
                    ecuSilentCycles = 0
                    if (ecuSleeping) {
                        ecuSleeping = false
                        unsupportedPids.clear()
                        sessionStartMs = System.currentTimeMillis()
                        lastCycleNs = System.nanoTime()
                        _connectionStatus.value = _connectionStatus.value.copy(
                            statusMessage = "ELM327 Conectado"
                        )
                    }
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
                    if (metrics.contains(DashboardMetric.COOLANT_TEMP)) {
                        coolantTemp = ObdPidParser.parseCoolantTemp(queryPidFast("01051")) ?: coolantTemp
                    }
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

                val instantKmL = ConsumptionCalculator.calculateInstantKmPerLiter(speed, litersPerHour)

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
            if (_connectionStatus.value.state == ConnectionState.CONNECTED) {
                _connectionStatus.value = ConnectionStatus(
                    state = ConnectionState.DISCONNECTED,
                    statusMessage = "Conexão encerrada • Veículo desligado"
                )
            }
        }
    }

    suspend fun scanDtcs(): List<DtcInfo> = withContext(Dispatchers.IO) {
        if (socket?.isConnected != true) return@withContext emptyList()
        val activeRaw = sendCommandWithRetry("03", timeoutMs = 2500L)
        val pendingRaw = sendCommandWithRetry("07", timeoutMs = 2500L)
        val active = ObdPidParser.parseDtcResponse(activeRaw, DtcSeverity.ACTIVE)
        val pending = ObdPidParser.parseDtcResponse(pendingRaw, DtcSeverity.PENDING)
            .filter { pend -> active.none { it.code == pend.code } }
        active + pending
    }

    suspend fun clearDtcs(): Boolean = withContext(Dispatchers.IO) {
        if (socket?.isConnected != true) return@withContext false
        val response = sendCommandWithRetry("04", timeoutMs = 2500L)
        response.uppercase().contains("44") || !ObdPidParser.isErrorResponse(response)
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
        return withTimeoutOrNull(timeoutMs) {
            try {
                // Limpa buffer residual antes de enviar novo comando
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
        } ?: ""
    }

    fun disconnect() {
        pollingJob?.cancel()
        pollingJob = null
        runCatching { inputStream?.close() }
        runCatching { outputStream?.close() }
        runCatching { socket?.close() }
        inputStream = null
        outputStream = null
        socket = null
        _telemetry.value = TelemetryData()
        _connectionStatus.value = ConnectionStatus(
            state = ConnectionState.DISCONNECTED,
            statusMessage = "Desconectado"
        )
    }

    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }
}

