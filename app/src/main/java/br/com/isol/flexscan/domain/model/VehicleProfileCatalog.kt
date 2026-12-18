package br.com.isol.flexscan.domain.model

enum class ProfileLayer(val label: String) {
    CALIBRATED("Calibrado"),
    GENERIC("Genérico"),
    CUSTOM("Personalizado")
}

data class VehiclePreset(
    val id: String,
    val layer: ProfileLayer,
    val modelName: String,
    val displacementLiters: Double,
    val volumetricEfficiencyPct: Double,
    val defaultFuelType: FuelType,
    val calcMode: ConsumptionCalcMode,
    val pollingRate: PollingRate
)

object VehicleProfileCatalog {
    val presets: List<VehiclePreset> = listOf(
        VehiclePreset(
            id = "vw_gol_g4_10",
            layer = ProfileLayer.CALIBRATED,
            modelName = "VW Gol G4 1.0 Flex (2011/2012)",
            displacementLiters = 1.0,
            volumetricEfficiencyPct = 82.0,
            defaultFuelType = FuelType.ETHANOL,
            calcMode = ConsumptionCalcMode.MAP_SPEED_DENSITY,
            pollingRate = PollingRate.NORMAL_5HZ
        ),
        VehiclePreset(
            id = "vw_gol_g5_16",
            layer = ProfileLayer.CALIBRATED,
            modelName = "VW Gol G5/G6 1.6 Flex",
            displacementLiters = 1.6,
            volumetricEfficiencyPct = 84.0,
            defaultFuelType = FuelType.FLEX_MIX,
            calcMode = ConsumptionCalcMode.MAP_SPEED_DENSITY,
            pollingRate = PollingRate.FAST_10HZ
        ),
        VehiclePreset(
            id = "fiat_fire_10",
            layer = ProfileLayer.CALIBRATED,
            modelName = "Fiat Uno/Palio Fire 1.0 Flex",
            displacementLiters = 1.0,
            volumetricEfficiencyPct = 80.0,
            defaultFuelType = FuelType.ETHANOL,
            calcMode = ConsumptionCalcMode.MAP_SPEED_DENSITY,
            pollingRate = PollingRate.NORMAL_5HZ
        ),
        VehiclePreset(
            id = "chevrolet_14_flex",
            layer = ProfileLayer.CALIBRATED,
            modelName = "Chevrolet Corsa/Onix 1.4 Flex",
            displacementLiters = 1.4,
            volumetricEfficiencyPct = 85.0,
            defaultFuelType = FuelType.GASOLINE_E27,
            calcMode = ConsumptionCalcMode.MAP_SPEED_DENSITY,
            pollingRate = PollingRate.FAST_10HZ
        ),
        VehiclePreset(
            id = "generic_obd2",
            layer = ProfileLayer.GENERIC,
            modelName = "Veículo Genérico OBD2 (1.6)",
            displacementLiters = 1.6,
            volumetricEfficiencyPct = 82.0,
            defaultFuelType = FuelType.GASOLINE_E27,
            calcMode = ConsumptionCalcMode.MAP_SPEED_DENSITY,
            pollingRate = PollingRate.NORMAL_5HZ
        )
    )
}

