package br.com.isol.flexscan.data.obd

import br.com.isol.flexscan.domain.model.ConnectionState
import br.com.isol.flexscan.domain.model.ConnectionStatus
import br.com.isol.flexscan.domain.model.ConsumptionCalculator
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
import kotlin.math.sin
import kotlin.random.Random

/**
 * Motor de simulação OBD2 integrado para testes sem adaptador físico ELM327.
 * Simula aceleração, trocas de marcha D1..D6, pressão de turbo/coletor, temperatura e consumo.
 */
class ObdSimulatorEngine {

    private var simJob: Job? = null

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _telemetry = MutableStateFlow(idleCruisingTelemetry())
    val telemetry: StateFlow<TelemetryData> = _telemetry.asStateFlow()

    private val _connectionStatus = MutableStateFlow(
        ConnectionStatus(
            state = ConnectionState.DISCONNECTED,
            deviceName = "Modo Simulador",
            latencyMs = 0,
            batteryVoltage = 12.6f,
            statusMessage = "Simulador inativo"
        )
    )
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    fun start(scope: CoroutineScope, profileProvider: () -> VehicleProfile) {
        if (_isRunning.value) return
        _isRunning.value = true

        _connectionStatus.value = ConnectionStatus(
            state = ConnectionState.SIMULATOR,
            deviceName = "Simulador ELM327",
            latencyMs = 15,
            batteryVoltage = 13.8f,
            statusMessage = "Modo Simulador Ativo"
        )

        simJob = scope.launch(Dispatchers.Default) {
            var speed = 48.0
            var accelerating = true
            var simTime = 0.0
            var fuelPct = 74.0f
            var distanceKm = 0.0f
            var litersUsed = 0.0f

            while (isActive && _isRunning.value) {
                val profile = profileProvider()
                val dtHours = 0.15 / 3600.0
                simTime += 0.15

                if (accelerating) {
                    speed += 1.8
                    if (speed >= 122.0) accelerating = false
                } else {
                    speed -= 1.7
                    if (speed <= 28.0) accelerating = true
                }

                val speedInt = speed.toInt().coerceIn(0, 190)
                val gear = when {
                    speedInt < 22 -> 1
                    speedInt < 44 -> 2
                    speedInt < 68 -> 3
                    speedInt < 94 -> 4
                    else -> 5
                }
                val gearRatios = mapOf(1 to 122, 2 to 82, 3 to 58, 4 to 43, 5 to 34)
                val baseRpm = speedInt * (gearRatios[gear] ?: 43)
                val rpm = (baseRpm + if (accelerating) 420 else -160).coerceIn(850, 6300)

                val throttle = if (accelerating) {
                    (58.0 + sin(simTime * 2.6) * 16.0).toFloat().coerceIn(15f, 92f)
                } else {
                    8.5f
                }
                val load = if (accelerating) {
                    (58f + (rpm / 6500f) * 32f).coerceIn(18f, 95f)
                } else {
                    18f
                }
                // Motor aspirado 1.0 (sem turbo): MAP varia de ~34 kPa (vácuo) até ~98 kPa (plena carga)
                val mapKpa = if (accelerating) {
                    76f + (rpm / 6500f) * 22f
                } else {
                    36f
                }
                val coolant = (91.0 + sin(simTime * 0.35) * 3.0).toInt()
                val intakeTemp = (33.0 + sin(simTime * 0.2) * 2.0).toInt()
                val mafGs = ConsumptionCalculator.estimateMafFromMap(
                    rpm = rpm,
                    mapKpa = mapKpa,
                    intakeAirTempC = intakeTemp,
                    displacementLiters = profile.displacementLiters,
                    volumetricEfficiencyPct = profile.volumetricEfficiencyPct
                )

                val litersPerHour = ConsumptionCalculator.calculateLitersPerHour(
                    rpm = rpm,
                    mapKpa = mapKpa,
                    intakeAirTempC = intakeTemp,
                    mafGramsPerSec = mafGs,
                    profile = profile
                )
                val instantKmL = ConsumptionCalculator.calculateInstantKmPerLiter(speedInt, litersPerHour)

                distanceKm += (speed * dtHours).toFloat()
                litersUsed += (litersPerHour * dtHours).toFloat()
                val tripAvg = if (litersUsed > 0.0005f) {
                    (distanceKm / litersUsed).coerceIn(3f, 30f)
                } else {
                    instantKmL
                }

                fuelPct = (fuelPct - 0.0008f).coerceAtLeast(12f)
                val battery = (13.7f + sin(simTime * 0.5).toFloat() * 0.2f)
                val latency = 13 + Random.nextInt(7)
                val isEco = rpm in 900..2599 && throttle < 35f && speedInt > 15

                _telemetry.value = TelemetryData(
                    rpm = rpm,
                    speedKmh = speedInt,
                    throttlePct = throttle,
                    engineLoadPct = load,
                    coolantTempC = coolant,
                    intakeAirTempC = intakeTemp,
                    mapKpa = mapKpa,
                    mafGramsPerSec = mafGs,
                    fuelLevelPct = fuelPct,
                    batteryVoltage = battery,
                    instantConsumptionKmL = instantKmL,
                    instantLitersPerHour = litersPerHour,
                    tripAverageKmL = tripAvg,
                    tripDistanceKm = distanceKm,
                    tripLitersUsed = litersUsed,
                    estimatedGear = "D$gear",
                    isEcoActive = isEco,
                    latencyMs = latency
                )

                _connectionStatus.value = ConnectionStatus(
                    state = ConnectionState.SIMULATOR,
                    deviceName = "Simulador ELM327",
                    latencyMs = latency,
                    batteryVoltage = battery,
                    statusMessage = "Simulador • ${profile.modelName}"
                )

                delay(150L)
            }
        }
    }

    fun stop() {
        _isRunning.value = false
        simJob?.cancel()
        simJob = null
        _telemetry.value = idleCruisingTelemetry()
        _connectionStatus.value = ConnectionStatus(
            state = ConnectionState.DISCONNECTED,
            deviceName = "Nenhum adaptador",
            latencyMs = 0,
            batteryVoltage = 12.6f,
            statusMessage = "Desconectado"
        )
    }

    private fun idleCruisingTelemetry() = TelemetryData(
        rpm = 820,
        speedKmh = 0,
        throttlePct = 12f,
        engineLoadPct = 21f,
        coolantTempC = 89,
        intakeAirTempC = 32,
        mapKpa = 42f,
        mafGramsPerSec = 2.8f,
        fuelLevelPct = 74f,
        batteryVoltage = 12.6f,
        instantConsumptionKmL = 0f,
        instantLitersPerHour = 0.85f,
        tripAverageKmL = 13.6f,
        estimatedGear = "N",
        isEcoActive = false,
        latencyMs = 0
    )
}

