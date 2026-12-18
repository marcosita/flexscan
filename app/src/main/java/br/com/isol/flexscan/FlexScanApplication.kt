package br.com.isol.flexscan

import android.app.Application
import br.com.isol.flexscan.data.local.FlexScanDatabase
import br.com.isol.flexscan.data.local.VehiclePreferences
import br.com.isol.flexscan.data.location.GpsRouteTracker
import br.com.isol.flexscan.data.obd.Elm327BluetoothManager
import br.com.isol.flexscan.data.obd.ObdSimulatorEngine
import br.com.isol.flexscan.data.repository.FlexScanRepository

/**
 * FlexScan OBD2
 * Desenvolvido por Marcos Lima — Hostwind Brasil - Tecnologia e Marketing
 * Distribuição gratuita e contato: https://hostwind.com.br
 */
class FlexScanApplication : Application() {

    val database: FlexScanDatabase by lazy { FlexScanDatabase.getInstance(this) }
    val vehiclePreferences: VehiclePreferences by lazy { VehiclePreferences(this) }
    val bluetoothManager: Elm327BluetoothManager by lazy { Elm327BluetoothManager(this) }
    val simulatorEngine: ObdSimulatorEngine by lazy { ObdSimulatorEngine() }
    val gpsTracker: GpsRouteTracker by lazy { GpsRouteTracker(this) }

    val repository: FlexScanRepository by lazy {
        FlexScanRepository(
            bluetoothManager = bluetoothManager,
            simulatorEngine = simulatorEngine,
            tripDao = database.tripDao(),
            dtcDao = database.dtcDao(),
            savedPlaceDao = database.savedPlaceDao(),
            gpsTracker = gpsTracker,
            vehiclePreferences = vehiclePreferences
        )
    }
}

