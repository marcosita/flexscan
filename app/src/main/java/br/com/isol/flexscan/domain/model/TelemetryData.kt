package br.com.isol.flexscan.domain.model

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    INITIALIZING,
    CONNECTED,
    SIMULATOR,
    ERROR
}

enum class FuelType(
    val label: String,
    val defaultAfr: Double,
    val densityGramsPerLiter: Double
) {
    GASOLINE_E27("Gasolina E27", 13.2, 742.0),
    ETHANOL("Etanol Hidratado", 9.0, 809.0),
    FLEX_MIX("Mistura Flex", 11.8, 765.0)
}

enum class ConsumptionCalcMode(val label: String, val description: String) {
    MAF("Sensor MAF (PID 01 10)", "Leitura direta de fluxo de massa de ar"),
    MAP_SPEED_DENSITY(
        "MAP + IAT + RPM (Speed-Density)",
        "Estimativa por pressão no coletor, cilindrada e VE"
    )
}

enum class PollingRate(val label: String, val subtitle: String, val intervalMs: Long) {
    FAST_10HZ("Rápido (10 Hz)", "Adaptador v1.5 Original", 100L),
    NORMAL_5HZ("Normal (5 Hz)", "Compatibilidade Clones", 200L)
}

data class VehicleProfile(
    val modelName: String = "VW Gol G4 1.0 Flex (2011/2012)",
    val displacementLiters: Double = 1.0,
    val volumetricEfficiencyPct: Double = 82.0,
    val fuelType: FuelType = FuelType.ETHANOL,
    val flexEthanolRatio: Double = 1.0,
    val fuelPricePerLiter: Double = 4.19,
    val consumptionCalcMode: ConsumptionCalcMode = ConsumptionCalcMode.MAP_SPEED_DENSITY,
    val pollingRate: PollingRate = PollingRate.FAST_10HZ,
    val selectedAdapterAddress: String? = null,
    val selectedAdapterName: String? = null
)

data class TelemetryData(
    val rpm: Int = 0,
    val speedKmh: Int = 0,
    val throttlePct: Float = 0f,
    val engineLoadPct: Float = 0f,
    val coolantTempC: Int = 0,
    val intakeAirTempC: Int = 25,
    val mapKpa: Float = 101.3f,
    val mafGramsPerSec: Float = 0f,
    val fuelLevelPct: Float = 0f,
    val batteryVoltage: Float = 0f,
    val instantConsumptionKmL: Float = 0f,
    val instantLitersPerHour: Float = 0f,
    val tripAverageKmL: Float = 0f,
    val tripDistanceKm: Float = 0f,
    val tripLitersUsed: Float = 0f,
    val estimatedGear: String = "N",
    val isEcoActive: Boolean = false,
    val latencyMs: Int = 0
) {
    /** Pressão relativa do coletor/turbo em bar (MAP - pressão atmosférica 101.3 kPa). */
    val boostPressureBar: Float
        get() = (mapKpa - 101.3f) / 100f
}

data class ConnectionStatus(
    val state: ConnectionState = ConnectionState.DISCONNECTED,
    val deviceName: String = "Nenhum adaptador",
    val latencyMs: Int = 0,
    val batteryVoltage: Float = 0f,
    val statusMessage: String = "Desconectado"
)

enum class DtcSeverity {
    ACTIVE,
    PENDING
}

data class DtcInfo(
    val code: String,
    val title: String,
    val description: String,
    val probableCause: String,
    val severity: DtcSeverity,
    val timestamp: Long = System.currentTimeMillis()
)

data class ModuleStatus(
    val name: String,
    val code: String,
    val isOk: Boolean,
    val statusText: String
)

data class PairedBluetoothDevice(
    val name: String,
    val address: String,
    val isPaired: Boolean = true
)

