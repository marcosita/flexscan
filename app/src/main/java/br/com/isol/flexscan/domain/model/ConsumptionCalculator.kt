package br.com.isol.flexscan.domain.model

import kotlin.math.max
import kotlin.math.min

/**
 * Calculadora de consumo instantâneo, fluxo de ar estimado (Speed-Density)
 * e fator Flex (Gasolina E27, Etanol Hidratado e Mistura proporcional).
 */
object ConsumptionCalculator {

    private const val MOLAR_MASS_AIR = 28.97 // g/mol
    private const val GAS_CONSTANT_R = 8.314 // J/(mol*K)

    fun effectiveAfr(profile: VehicleProfile): Double = when (profile.fuelType) {
        FuelType.GASOLINE_E27 -> FuelType.GASOLINE_E27.defaultAfr
        FuelType.ETHANOL -> FuelType.ETHANOL.defaultAfr
        FuelType.FLEX_MIX -> {
            val ratio = profile.flexEthanolRatio.coerceIn(0.0, 1.0)
            FuelType.GASOLINE_E27.defaultAfr * (1.0 - ratio) + FuelType.ETHANOL.defaultAfr * ratio
        }
    }

    fun effectiveDensityGramsPerLiter(profile: VehicleProfile): Double = when (profile.fuelType) {
        FuelType.GASOLINE_E27 -> FuelType.GASOLINE_E27.densityGramsPerLiter
        FuelType.ETHANOL -> FuelType.ETHANOL.densityGramsPerLiter
        FuelType.FLEX_MIX -> {
            val ratio = profile.flexEthanolRatio.coerceIn(0.0, 1.0)
            FuelType.GASOLINE_E27.densityGramsPerLiter * (1.0 - ratio) +
                FuelType.ETHANOL.densityGramsPerLiter * ratio
        }
    }

    /**
     * Estima o fluxo de massa de ar (MAF em g/s) pelo método Speed-Density
     * usando MAP (kPa), IAT (°C), RPM, cilindrada (L) e Eficiência Volumétrica (%).
     */
    fun estimateMafFromMap(
        rpm: Int,
        mapKpa: Float,
        intakeAirTempC: Int,
        displacementLiters: Double,
        volumetricEfficiencyPct: Double
    ): Float {
        if (rpm <= 0 || mapKpa <= 0f) return 0f
        val tempKelvin = (intakeAirTempC + 273.15).coerceAtLeast(220.0)
        val imap = (rpm.toDouble() * mapKpa.toDouble()) / tempKelvin
        val ve = (volumetricEfficiencyPct / 100.0).coerceIn(0.3, 1.3)
        // Motor 4 tempos: 2 rotações por ciclo -> divisor 120 (60s * 2 rev)
        val maf = (imap / 120.0) * ve * displacementLiters * (MOLAR_MASS_AIR / GAS_CONSTANT_R)
        return maf.toFloat().coerceAtLeast(0f)
    }

    /**
     * Calcula litros por hora (L/h) a partir do MAF (direto ou estimado) e perfil Flex.
     */
    fun calculateLitersPerHour(
        rpm: Int,
        mapKpa: Float,
        intakeAirTempC: Int,
        mafGramsPerSec: Float,
        profile: VehicleProfile
    ): Float {
        val effectiveMaf = when (profile.consumptionCalcMode) {
            ConsumptionCalcMode.MAF -> {
                if (mafGramsPerSec > 0.1f) mafGramsPerSec
                else estimateMafFromMap(
                    rpm, mapKpa, intakeAirTempC,
                    profile.displacementLiters, profile.volumetricEfficiencyPct
                )
            }
            ConsumptionCalcMode.MAP_SPEED_DENSITY -> {
                estimateMafFromMap(
                    rpm, mapKpa, intakeAirTempC,
                    profile.displacementLiters, profile.volumetricEfficiencyPct
                )
            }
        }
        if (effectiveMaf <= 0f) return 0f

        val afr = effectiveAfr(profile)
        val density = effectiveDensityGramsPerLiter(profile)
        val fuelGramsPerSec = effectiveMaf / afr
        val litersPerHour = (fuelGramsPerSec / density) * 3600.0
        return litersPerHour.toFloat().coerceIn(0f, 60f)
    }

    /**
     * Retorna consumo instantâneo em km/L quando o veículo está em movimento (> 3 km/h),
     * ou 0f quando parado (a UI exibe L/h neste caso).
     */
    fun calculateInstantKmPerLiter(speedKmh: Int, litersPerHour: Float): Float {
        if (speedKmh <= 3 || litersPerHour <= 0.05f) return 0f
        return (speedKmh.toFloat() / litersPerHour).coerceIn(1f, 45f)
    }

    /**
     * Estima a marcha atual (1ª..5ª) a partir da relação RPM/velocidade
     * calibrada para câmbio manual de 5 marchas (ex.: veículos 1.0/1.6 Flex).
     */
    fun estimateGear(speedKmh: Int, rpm: Int): String {
        if (speedKmh <= 2) return if (rpm > 0) "N" else "P"
        val ratio = rpm.toFloat() / speedKmh.toFloat()
        return when {
            ratio > 102f -> "1ª"
            ratio > 58f -> "2ª"
            ratio > 44f -> "3ª"
            ratio > 34f -> "4ª"
            else -> "5ª"
        }
    }

    /**
     * Calcula Eco Score (0..100) baseado na média de consumo e estilo de condução.
     */
    fun calculateEcoScore(avgKmL: Float, fuelType: FuelType): Int {
        val baseline = when (fuelType) {
            FuelType.GASOLINE_E27 -> 12.5f
            FuelType.ETHANOL -> 9.0f
            FuelType.FLEX_MIX -> 11.0f
        }
        val ratio = (avgKmL / baseline) * 82f
        return min(100, max(35, ratio.toInt()))
    }
}

