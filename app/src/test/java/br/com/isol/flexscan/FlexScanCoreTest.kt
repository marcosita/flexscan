package br.com.isol.flexscan

import br.com.isol.flexscan.data.obd.ObdPidParser
import br.com.isol.flexscan.domain.model.ConnectionState
import br.com.isol.flexscan.domain.model.ConnectionStatus
import br.com.isol.flexscan.domain.model.ConsumptionCalcMode
import br.com.isol.flexscan.domain.model.ConsumptionCalculator
import br.com.isol.flexscan.domain.model.DtcSeverity
import br.com.isol.flexscan.domain.model.FuelType
import br.com.isol.flexscan.domain.model.TelemetryData
import br.com.isol.flexscan.domain.model.VehicleProfile
import br.com.isol.flexscan.domain.model.VehicleProfileCatalog
import br.com.isol.flexscan.ui.viewmodel.ConnectionUiState
import br.com.isol.flexscan.ui.viewmodel.TelemetryPresentationMapper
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

    @Test
    fun movingAverageFilter_smoothsReadingsAndStopsZeroOutKmL() {
        assertEquals(0f, ConsumptionCalculator.calculateInstantKmPerLiter(0, 0.9f), 0.001f)
        assertEquals(0f, ConsumptionCalculator.calculateInstantKmPerLiter(5, 1.2f), 0.001f)
        assertTrue(ConsumptionCalculator.calculateInstantKmPerLiter(60, 5.0f) == 12.0f)

        val filter = ConsumptionCalculator.MovingAverageFilter(windowMs = 3000L)
        val t0 = 10_000L
        assertEquals(12.0f, filter.addAndSmooth(12.0f, t0), 0.01f)
        assertEquals(12.2f, filter.addAndSmooth(12.4f, t0 + 1000L), 0.01f)
        // Amostra antiga (> 3s) sai da janela
        assertEquals(12.4f, filter.addAndSmooth(12.4f, t0 + 3500L), 0.01f)
    }

    @Test
    fun presentationMapper_distinguishesDisconnectedReconnectingIdleMovingAndDemo() {
        val disconnected = TelemetryPresentationMapper.mapDashboard(
            status = ConnectionStatus(state = ConnectionState.DISCONNECTED),
            telemetry = TelemetryData(speedKmh = 68, rpm = 2150),
            hasConfiguredAdapter = false
        )
        assertEquals(ConnectionUiState.DISCONNECTED, disconnected.connectionUiState)
        assertEquals("—", disconnected.speedText)
        assertEquals("— RPM", disconnected.rpmText)
        assertEquals("— km/L", disconnected.consumptionValueText)

        val reconnecting = TelemetryPresentationMapper.mapDashboard(
            status = ConnectionStatus(state = ConnectionState.ERROR),
            telemetry = TelemetryData(speedKmh = 50, rpm = 2000),
            hasConfiguredAdapter = true
        )
        assertEquals(ConnectionUiState.RECONNECTING, reconnecting.connectionUiState)
        assertEquals("—", reconnecting.speedText)

        val idle = TelemetryPresentationMapper.mapDashboard(
            status = ConnectionStatus(state = ConnectionState.CONNECTED),
            telemetry = TelemetryData(speedKmh = 0, rpm = 850, instantLitersPerHour = 0.85f),
            hasConfiguredAdapter = true
        )
        assertEquals(ConnectionUiState.CONNECTED_READING, idle.connectionUiState)
        assertEquals("0", idle.speedText)
        assertEquals("0,85 L/h", idle.consumptionValueText)

        val moving = TelemetryPresentationMapper.mapDashboard(
            status = ConnectionStatus(state = ConnectionState.CONNECTED),
            telemetry = TelemetryData(speedKmh = 68, rpm = 2150, instantConsumptionKmL = 13.4f),
            hasConfiguredAdapter = true
        )
        assertEquals("68", moving.speedText)
        assertEquals("13,4 km/L", moving.consumptionValueText)

        val demo = TelemetryPresentationMapper.mapDashboard(
            status = ConnectionStatus(state = ConnectionState.SIMULATOR),
            telemetry = TelemetryData(speedKmh = 45, rpm = 1800, instantConsumptionKmL = 11.2f),
            hasConfiguredAdapter = false
        )
        assertTrue(demo.isDemo)
        assertEquals("Demonstração", demo.bannerText)
    }

    @Test
    fun parseDtcCanCountByteAndBatteryValidation_workCorrectly() {
        // CAN Mode 03 com byte de contagem (02) antes dos 2 DTCs: 43 02 01 71 04 20
        val canDtcs = ObdPidParser.parseDtcResponse("43 02 01 71 04 20", DtcSeverity.ACTIVE)
        assertEquals(2, canDtcs.size)
        assertEquals("P0171", canDtcs[0].code)
        assertEquals("P0420", canDtcs[1].code)

        // NO DATA retorna vazio
        assertTrue(ObdPidParser.parseDtcResponse("NO DATA", DtcSeverity.ACTIVE).isEmpty())

        // Tensão da bateria válida vs ruído
        assertEquals(13.8f, ObdPidParser.parseBatteryVoltage("13.8V\r>") ?: 0f, 0.01f)
        assertEquals(null, ObdPidParser.parseBatteryVoltage("NO DATA"))
        assertEquals(null, ObdPidParser.parseBatteryVoltage("99.9"))
    }

    @Test
    fun vehicleProfileCatalog_containsCalibratedGolG4() {
        val gol = VehicleProfileCatalog.presets.first()
        assertEquals("vw_gol_g4_10", gol.id)
        assertEquals(1.0, gol.displacementLiters, 0.01)
        assertEquals(ConsumptionCalcMode.MAP_SPEED_DENSITY, gol.calcMode)
    }
}

