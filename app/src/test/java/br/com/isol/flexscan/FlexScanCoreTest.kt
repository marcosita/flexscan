package br.com.isol.flexscan

import br.com.isol.flexscan.data.obd.ObdPidParser
import br.com.isol.flexscan.domain.model.ConsumptionCalcMode
import br.com.isol.flexscan.domain.model.ConsumptionCalculator
import br.com.isol.flexscan.domain.model.DtcSeverity
import br.com.isol.flexscan.domain.model.FuelType
import br.com.isol.flexscan.domain.model.VehicleProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlexScanCoreTest {

    @Test
    fun parseRpmAndSpeed_returnsExpectedValues() {
        // 41 0C 1A F8 -> ((0x1A * 256) + 0xF8) / 4 = (6656 + 248) / 4 = 1726 RPM
        assertEquals(1726, ObdPidParser.parseRpm("41 0C 1A F8 \r>"))
        // ATS0 (sem espaços) -> 410C1AF8
        assertEquals(1726, ObdPidParser.parseRpm("410C1AF8\r>"))
        // 41 0D 50 -> 80 km/h
        assertEquals(80, ObdPidParser.parseSpeed("41 0D 50 \r>"))
        assertEquals(80, ObdPidParser.parseSpeed("410D50>"))
        // 41 05 82 -> 130 - 40 = 90 °C
        assertEquals(90, ObdPidParser.parseCoolantTemp("41 05 82"))
    }

    @Test
    fun parseDtcResponse_decodesP0171AndP0420() {
        // P0171 -> 0x01 0x71; P0420 -> 0x04 0x20
        val dtcs = ObdPidParser.parseDtcResponse("43 01 71 04 20 00 00", DtcSeverity.ACTIVE)
        assertEquals(2, dtcs.size)
        assertEquals("P0171", dtcs[0].code)
        assertEquals("P0420", dtcs[1].code)
    }

    @Test
    fun speedDensityAndFlexAfr_computeReasonableConsumption() {
        val gasProfile = VehicleProfile(
            displacementLiters = 1.4,
            volumetricEfficiencyPct = 85.0,
            fuelType = FuelType.GASOLINE_E27,
            consumptionCalcMode = ConsumptionCalcMode.MAP_SPEED_DENSITY
        )
        val lphGas = ConsumptionCalculator.calculateLitersPerHour(
            rpm = 2200,
            mapKpa = 65f,
            intakeAirTempC = 30,
            mafGramsPerSec = 0f,
            profile = gasProfile
        )
        val kmLGas = ConsumptionCalculator.calculateInstantKmPerLiter(80, lphGas)
        assertTrue(lphGas > 2f && lphGas < 15f)
        assertTrue(kmLGas > 8f && kmLGas < 25f)

        val ethProfile = gasProfile.copy(fuelType = FuelType.ETHANOL)
        val lphEth = ConsumptionCalculator.calculateLitersPerHour(
            rpm = 2200,
            mapKpa = 65f,
            intakeAirTempC = 30,
            mafGramsPerSec = 0f,
            profile = ethProfile
        )
        assertTrue(lphEth > lphGas)
    }
}

