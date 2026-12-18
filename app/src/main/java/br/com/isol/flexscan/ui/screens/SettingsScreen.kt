package br.com.isol.flexscan.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.isol.flexscan.BuildConfig
import br.com.isol.flexscan.R
import br.com.isol.flexscan.data.local.entity.SavedPlaceEntity
import br.com.isol.flexscan.domain.model.ConnectionState
import br.com.isol.flexscan.domain.model.ConnectionStatus
import br.com.isol.flexscan.domain.model.ConsumptionCalcMode
import br.com.isol.flexscan.domain.model.FuelType
import br.com.isol.flexscan.domain.model.PairedBluetoothDevice
import br.com.isol.flexscan.domain.model.PollingRate
import br.com.isol.flexscan.domain.model.VehicleProfile
import br.com.isol.flexscan.domain.model.VehicleProfileCatalog
import br.com.isol.flexscan.ui.components.PrimaryButton
import br.com.isol.flexscan.ui.components.ValidatedField
import br.com.isol.flexscan.ui.components.openInExternalMaps
import br.com.isol.flexscan.ui.theme.AppThemeMode
import br.com.isol.flexscan.ui.theme.FlexScanTheme
import br.com.isol.flexscan.ui.theme.PtBrFormat
import kotlin.math.roundToInt

enum class SettingsSection {
    HOME,
    ADAPTER,
    VEHICLE,
    APPEARANCE,
    PRIVACY,
    ABOUT
}

@Composable
fun SettingsScreen(
    vehicleProfile: VehicleProfile,
    themeMode: AppThemeMode,
    connectionStatus: ConnectionStatus,
    isDriving: Boolean,
    pairedDevices: List<PairedBluetoothDevice>,
    discoveredDevices: List<PairedBluetoothDevice>,
    isScanningBluetooth: Boolean,
    savedPlaces: List<SavedPlaceEntity>,
    selectedDestination: SavedPlaceEntity?,
    gpsTrackingEnabled: Boolean,
    isGpsTracking: Boolean,
    initialSection: SettingsSection = SettingsSection.HOME,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onRequestBluetoothPermissions: () -> Unit,
    onRefreshDevices: () -> Unit,
    onStartBluetoothScan: () -> Unit,
    onStopBluetoothScan: () -> Unit,
    onConnectAdapter: (PairedBluetoothDevice) -> Unit,
    onDisconnectAdapter: () -> Unit,
    onStartDemo: () -> Unit,
    onStopDemo: () -> Unit,
    onSelectCalcMode: (ConsumptionCalcMode) -> Unit,
    onChangeFlexRatio: (Double) -> Unit,
    onToggleGpsTracking: (Boolean) -> Unit,
    onSelectDestination: (SavedPlaceEntity?) -> Unit,
    onAddPlaceFromCurrentGps: (name: String, category: String) -> Unit,
    onAddPlaceFromAddress: (name: String, category: String, address: String) -> Unit,
    onDeletePlace: (Long) -> Unit,
    onSaveProfile: (
        modelName: String,
        displacement: Double,
        vePct: Double,
        fuelType: FuelType,
        fuelPrice: Double,
        pollingRate: PollingRate
    ) -> Unit
) {
    var activeSection by rememberSaveable(initialSection) { mutableStateOf(initialSection) }

    if (activeSection != SettingsSection.HOME) {
        BackHandler { activeSection = SettingsSection.HOME }
    }

    when (activeSection) {
        SettingsSection.HOME -> SettingsHomeView(
            vehicleProfile = vehicleProfile,
            connectionStatus = connectionStatus,
            themeMode = themeMode,
            isDriving = isDriving,
            onNavigate = { activeSection = it }
        )
        SettingsSection.ADAPTER -> AdapterSettingsView(
            vehicleProfile = vehicleProfile,
            connectionStatus = connectionStatus,
            pairedDevices = pairedDevices,
            discoveredDevices = discoveredDevices,
            isScanningBluetooth = isScanningBluetooth,
            onBack = { activeSection = SettingsSection.HOME },
            onRequestBluetoothPermissions = onRequestBluetoothPermissions,
            onRefreshDevices = onRefreshDevices,
            onStartBluetoothScan = onStartBluetoothScan,
            onStopBluetoothScan = onStopBluetoothScan,
            onConnectAdapter = onConnectAdapter,
            onDisconnectAdapter = onDisconnectAdapter,
            onStartDemo = onStartDemo,
            onStopDemo = onStopDemo
        )
        SettingsSection.VEHICLE -> VehicleSettingsView(
            vehicleProfile = vehicleProfile,
            isDriving = isDriving,
            onBack = { activeSection = SettingsSection.HOME },
            onSelectCalcMode = onSelectCalcMode,
            onChangeFlexRatio = onChangeFlexRatio,
            onSaveProfile = onSaveProfile
        )
        SettingsSection.APPEARANCE -> AppearanceSettingsView(
            themeMode = themeMode,
            onBack = { activeSection = SettingsSection.HOME },
            onSelectThemeMode = onSelectThemeMode
        )
        SettingsSection.PRIVACY -> PrivacyAndGpsSettingsView(
            isDriving = isDriving,
            savedPlaces = savedPlaces,
            selectedDestination = selectedDestination,
            gpsTrackingEnabled = gpsTrackingEnabled,
            isGpsTracking = isGpsTracking,
            onBack = { activeSection = SettingsSection.HOME },
            onToggleGpsTracking = onToggleGpsTracking,
            onSelectDestination = onSelectDestination,
            onAddPlaceFromCurrentGps = onAddPlaceFromCurrentGps,
            onAddPlaceFromAddress = onAddPlaceFromAddress,
            onDeletePlace = onDeletePlace
        )
        SettingsSection.ABOUT -> AboutSettingsView(
            onBack = { activeSection = SettingsSection.HOME }
        )
    }
}

@Composable
private fun SettingsHomeView(
    vehicleProfile: VehicleProfile,
    connectionStatus: ConnectionStatus,
    themeMode: AppThemeMode,
    isDriving: Boolean,
    onNavigate: (SettingsSection) -> Unit
) {
    val colors = FlexScanTheme.colors

    val adapterSubtitle = when (connectionStatus.state) {
        ConnectionState.CONNECTED -> "ELM327 conectado"
        ConnectionState.SIMULATOR -> "Modo demonstração ativo"
        ConnectionState.CONNECTING, ConnectionState.INITIALIZING -> "Conectando…"
        ConnectionState.ERROR -> "Erro ao conectar"
        ConnectionState.DISCONNECTED -> vehicleProfile.selectedAdapterName ?: "Nenhum adaptador configurado"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Ajustes",
            color = colors.textPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold
        )

        if (isDriving) {
            DrivingModeBanner()
        }

        Text(
            text = "Seu FlexScan",
            color = colors.textSecondary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        SettingsMenuRow(
            icon = Icons.Rounded.Bluetooth,
            title = "Adaptador",
            subtitle = adapterSubtitle,
            onClick = { onNavigate(SettingsSection.ADAPTER) }
        )
        SettingsMenuRow(
            icon = Icons.Rounded.LocalGasStation,
            title = "Veículo e combustível",
            subtitle = "${vehicleProfile.fuelType.label} • ${vehicleProfile.modelName}",
            onClick = { onNavigate(SettingsSection.VEHICLE) }
        )
        SettingsMenuRow(
            icon = Icons.Rounded.Palette,
            title = "Aparência",
            subtitle = themeMode.label,
            onClick = { onNavigate(SettingsSection.APPEARANCE) }
        )
        SettingsMenuRow(
            icon = Icons.Rounded.Lock,
            title = "Privacidade",
            subtitle = "GPS, locais salvos e permissões",
            onClick = { onNavigate(SettingsSection.PRIVACY) }
        )
        SettingsMenuRow(
            icon = Icons.Rounded.Info,
            title = "Sobre",
            subtitle = "v${BuildConfig.VERSION_NAME} • Novidades",
            onClick = { onNavigate(SettingsSection.ABOUT) }
        )

        Spacer(modifier = Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = stringResource(R.string.developer_authorship),
                color = colors.textSecondary,
                fontSize = 12.sp
            )
            Text(
                text = stringResource(R.string.developer_website_label),
                color = colors.info,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = FlexScanTheme.colors
    Surface(
        onClick = onClick,
        color = colors.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(text = subtitle, color = colors.textSecondary, fontSize = 14.sp, maxLines = 1)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Abrir $title",
                tint = colors.textSecondary
            )
        }
    }
}

@Composable
private fun SubSectionHeader(title: String, onBack: () -> Unit) {
    val colors = FlexScanTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Voltar para Ajustes",
                tint = colors.textPrimary
            )
        }
        Text(
            text = title,
            color = colors.textPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun AdapterSettingsView(
    vehicleProfile: VehicleProfile,
    connectionStatus: ConnectionStatus,
    pairedDevices: List<PairedBluetoothDevice>,
    discoveredDevices: List<PairedBluetoothDevice>,
    isScanningBluetooth: Boolean,
    onBack: () -> Unit,
    onRequestBluetoothPermissions: () -> Unit,
    onRefreshDevices: () -> Unit,
    onStartBluetoothScan: () -> Unit,
    onStopBluetoothScan: () -> Unit,
    onConnectAdapter: (PairedBluetoothDevice) -> Unit,
    onDisconnectAdapter: () -> Unit,
    onStartDemo: () -> Unit,
    onStopDemo: () -> Unit
) {
    val colors = FlexScanTheme.colors
    var showDisconnectConfirm by remember { mutableStateOf(false) }
    val isConnecting = connectionStatus.state == ConnectionState.CONNECTING ||
        connectionStatus.state == ConnectionState.INITIALIZING
    val isConnected = connectionStatus.state == ConnectionState.CONNECTED
    val isDemo = connectionStatus.state == ConnectionState.SIMULATOR
    val allDevices = pairedDevices + discoveredDevices

    if (showDisconnectConfirm) {
        AlertDialog(
            onDismissRequest = { showDisconnectConfirm = false },
            containerColor = colors.surface,
            title = { Text("Desconectar adaptador?", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("A leitura OBD2 atual será encerrada.", color = colors.textSecondary, fontSize = 14.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        showDisconnectConfirm = false
                        onDisconnectAdapter()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.critical)
                ) { Text("Desconectar", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectConfirm = false }) {
                    Text("Cancelar", color = colors.textSecondary)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SubSectionHeader(title = "Adaptador", onBack = onBack)

        if (!isConnected && !isDemo && allDevices.isEmpty() && !isScanningBluetooth) {
            // Estado inicial limpo (como Mockup 03)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = colors.surfaceRaised,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.size(96.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Bluetooth,
                            contentDescription = null,
                            tint = colors.info,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
                Text(
                    text = "Nenhum adaptador conectado",
                    color = colors.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Ligue a ignição com o carro parado.",
                    color = colors.textSecondary,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                PrimaryButton(
                    text = "Buscar adaptadores",
                    onClick = {
                        onRequestBluetoothPermissions()
                        onRefreshDevices()
                        onStartBluetoothScan()
                    }
                )
                OutlinedButton(
                    onClick = onStartDemo,
                    border = BorderStroke(1.dp, colors.border),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Ver demonstração", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            Card(
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.border),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Estado: ${connectionStatus.statusMessage}",
                        color = when (connectionStatus.state) {
                            ConnectionState.CONNECTED -> colors.primary
                            ConnectionState.ERROR -> colors.critical
                            ConnectionState.CONNECTING, ConnectionState.INITIALIZING -> colors.warning
                            else -> colors.textSecondary
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (isConnected) {
                        OutlinedButton(
                            onClick = { showDisconnectConfirm = true },
                            border = BorderStroke(1.dp, colors.critical),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Desconectar ${connectionStatus.deviceName}", color = colors.critical, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (isDemo) {
                        OutlinedButton(
                            onClick = onStopDemo,
                            border = BorderStroke(1.dp, colors.info),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Encerrar demonstração", color = colors.info, fontWeight = FontWeight.Bold)
                        }
                    }

                    PrimaryButton(
                        text = if (isScanningBluetooth) "Parar busca" else "Buscar adaptadores",
                        enabled = !isConnecting,
                        onClick = {
                            onRequestBluetoothPermissions()
                            onRefreshDevices()
                            if (isScanningBluetooth) onStopBluetoothScan() else onStartBluetoothScan()
                        }
                    )

                    if (isScanningBluetooth) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(color = colors.info, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Procurando adaptadores próximos…", color = colors.textSecondary, fontSize = 14.sp)
                        }
                    }

                    allDevices.forEach { device ->
                        val isSelected = vehicleProfile.selectedAdapterAddress == device.address
                        val isThisConnected = isSelected && isConnected
                        val isThisConnecting = isSelected && isConnecting

                        Surface(
                            color = colors.surfaceRaised,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (isThisConnected) colors.primary else colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(device.name, color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(
                                        text = when {
                                            isThisConnected -> "Conectado"
                                            isThisConnecting -> "Conectando…"
                                            device.isPaired -> "Pareado"
                                            else -> "Disponível para parear"
                                        },
                                        color = if (isThisConnected) colors.primary else colors.textSecondary,
                                        fontSize = 14.sp
                                    )
                                }
                                Button(
                                    onClick = { onConnectAdapter(device) },
                                    enabled = !isConnecting && !isThisConnected,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primary,
                                        contentColor = colors.onPrimary
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isThisConnected -> "Ativo"
                                            isThisConnecting -> "…"
                                            device.isPaired -> "Conectar"
                                            else -> "Parear"
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (!isDemo && !isConnected) {
                        OutlinedButton(
                            onClick = onStartDemo,
                            border = BorderStroke(1.dp, colors.border),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Ver demonstração", color = colors.textPrimary, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VehicleSettingsView(
    vehicleProfile: VehicleProfile,
    isDriving: Boolean,
    onBack: () -> Unit,
    onSelectCalcMode: (ConsumptionCalcMode) -> Unit,
    onChangeFlexRatio: (Double) -> Unit,
    onSaveProfile: (
        modelName: String,
        displacement: Double,
        vePct: Double,
        fuelType: FuelType,
        fuelPrice: Double,
        pollingRate: PollingRate
    ) -> Unit
) {
    val colors = FlexScanTheme.colors
    var modelName by remember(vehicleProfile.modelName) { mutableStateOf(vehicleProfile.modelName) }
    var displacementText by remember(vehicleProfile.displacementLiters) {
        mutableStateOf(PtBrFormat.decimal(vehicleProfile.displacementLiters, 1))
    }
    var veText by remember(vehicleProfile.volumetricEfficiencyPct) {
        mutableStateOf(vehicleProfile.volumetricEfficiencyPct.toInt().toString())
    }
    var fuelPriceText by remember(vehicleProfile.fuelPricePerLiter) {
        mutableStateOf(PtBrFormat.decimal(vehicleProfile.fuelPricePerLiter, 2))
    }
    var selectedFuel by remember(vehicleProfile.fuelType) { mutableStateOf(vehicleProfile.fuelType) }
    var selectedPolling by remember(vehicleProfile.pollingRate) { mutableStateOf(vehicleProfile.pollingRate) }
    var showAdvanced by rememberSaveable { mutableStateOf(false) }

    val parsedDisp = displacementText.replace(",", ".").toDoubleOrNull()
    val parsedVe = veText.replace(",", ".").toDoubleOrNull()
    val parsedPrice = fuelPriceText.replace(",", ".").toDoubleOrNull()

    val dispError = if (parsedDisp == null || parsedDisp !in 0.6..8.0) "0,6 a 8,0 L" else null
    val veError = if (parsedVe == null || parsedVe !in 40.0..120.0) "40 a 120%" else null
    val priceError = if (parsedPrice == null || parsedPrice !in 1.0..25.0) "R$ 1,00 a 25,00" else null
    val modelError = if (modelName.isBlank()) "Informe o modelo" else null
    val formValid = modelError == null && dispError == null && veError == null && priceError == null

    val hasChanges = modelName != vehicleProfile.modelName ||
        (parsedDisp != null && kotlin.math.abs(parsedDisp - vehicleProfile.displacementLiters) > 0.01) ||
        (parsedVe != null && kotlin.math.abs(parsedVe - vehicleProfile.volumetricEfficiencyPct) > 0.5) ||
        (parsedPrice != null && kotlin.math.abs(parsedPrice - vehicleProfile.fuelPricePerLiter) > 0.005) ||
        selectedFuel != vehicleProfile.fuelType ||
        selectedPolling != vehicleProfile.pollingRate

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SubSectionHeader(title = "Veículo e combustível", onBack = onBack)

        if (isDriving) DrivingModeBanner()

        Card(
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, colors.border),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Perfis calibrados", color = colors.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VehicleProfileCatalog.presets.forEach { preset ->
                        val isCurrent = modelName == preset.modelName
                        FilterChip(
                            selected = isCurrent,
                            enabled = !isDriving,
                            onClick = {
                                modelName = preset.modelName
                                displacementText = PtBrFormat.decimal(preset.displacementLiters, 1)
                                veText = preset.volumetricEfficiencyPct.toInt().toString()
                                selectedFuel = preset.defaultFuelType
                                selectedPolling = preset.pollingRate
                                onSelectCalcMode(preset.calcMode)
                            },
                            label = {
                                Text(
                                    text = "${preset.modelName.substringBefore(" (")} (${preset.layer.label})",
                                    fontSize = 13.sp
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                ValidatedField(
                    value = modelName,
                    onValueChange = { if (!isDriving) modelName = it },
                    enabled = !isDriving,
                    label = "Modelo do veículo",
                    errorText = modelError
                )

                ValidatedField(
                    value = fuelPriceText,
                    onValueChange = { if (!isDriving) fuelPriceText = it },
                    enabled = !isDriving,
                    label = "Preço do combustível (R$/L)",
                    errorText = priceError,
                    keyboardType = KeyboardType.Decimal
                )

                Text("Combustível no tanque", color = colors.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FuelType.entries.forEach { fuel ->
                        FilterChip(
                            selected = selectedFuel == fuel,
                            enabled = !isDriving,
                            onClick = { selectedFuel = fuel },
                            label = { Text(fuel.label, fontSize = 14.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                if (selectedFuel == FuelType.FLEX_MIX) {
                    val ethanolPct = (vehicleProfile.flexEthanolRatio * 100).roundToInt()
                    Text(
                        text = "Mistura Flex: ${100 - ethanolPct}% Gasolina / $ethanolPct% Etanol",
                        color = colors.textSecondary,
                        fontSize = 14.sp
                    )
                    Slider(
                        value = vehicleProfile.flexEthanolRatio.toFloat(),
                        enabled = !isDriving,
                        onValueChange = { onChangeFlexRatio(it.toDouble()) },
                        colors = SliderDefaults.colors(thumbColor = colors.primary, activeTrackColor = colors.primary)
                    )
                }
            }
        }

        // Avançado (calibração e método de cálculo)
        Card(
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, colors.border),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { showAdvanced = !showAdvanced },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Avançado (calibração e leitura)", color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Icon(
                        imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (showAdvanced) "Recolher avançado" else "Expandir avançado",
                        tint = colors.textSecondary
                    )
                }

                if (showAdvanced) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ValidatedField(
                            value = displacementText,
                            onValueChange = { if (!isDriving) displacementText = it },
                            enabled = !isDriving,
                            label = "Motor (L)",
                            errorText = dispError,
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                        ValidatedField(
                            value = veText,
                            onValueChange = { if (!isDriving) veText = it },
                            enabled = !isDriving,
                            label = "VE (%)",
                            errorText = veError,
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Método de cálculo", color = colors.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    ConsumptionCalcMode.entries.forEach { mode ->
                        val isSelected = vehicleProfile.consumptionCalcMode == mode
                        Surface(
                            onClick = { if (!isDriving) onSelectCalcMode(mode) },
                            color = if (isSelected) colors.info.copy(alpha = 0.14f) else colors.surfaceRaised,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (isSelected) colors.info else colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(mode.label, color = if (isSelected) colors.info else colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(mode.description, color = colors.textSecondary, fontSize = 13.sp)
                            }
                        }
                    }

                    Text("Frequência de leitura", color = colors.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PollingRate.entries.forEach { rate ->
                            val isSelected = selectedPolling == rate
                            Surface(
                                onClick = { if (!isDriving) selectedPolling = rate },
                                color = if (isSelected) colors.info.copy(alpha = 0.14f) else colors.surfaceRaised,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (isSelected) colors.info else colors.border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(rate.label, color = if (isSelected) colors.info else colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(rate.subtitle, color = colors.textSecondary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (hasChanges) {
            PrimaryButton(
                text = if (formValid) "Salvar alterações" else "Corrija os campos destacados",
                enabled = formValid && !isDriving,
                icon = Icons.Rounded.Save,
                onClick = {
                    if (parsedDisp != null && parsedVe != null && parsedPrice != null) {
                        onSaveProfile(modelName, parsedDisp, parsedVe, selectedFuel, parsedPrice, selectedPolling)
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSettingsView(
    themeMode: AppThemeMode,
    onBack: () -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit
) {
    val colors = FlexScanTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SubSectionHeader(title = "Aparência", onBack = onBack)

        Card(
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, colors.border),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Tema do aplicativo", color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val icon = when (mode) {
                            AppThemeMode.AUTO -> Icons.Rounded.BrightnessAuto
                            AppThemeMode.DARK -> Icons.Rounded.DarkMode
                            AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                        }
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { onSelectThemeMode(mode) },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text(mode.label, fontSize = 14.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyAndGpsSettingsView(
    isDriving: Boolean,
    savedPlaces: List<SavedPlaceEntity>,
    selectedDestination: SavedPlaceEntity?,
    gpsTrackingEnabled: Boolean,
    isGpsTracking: Boolean,
    onBack: () -> Unit,
    onToggleGpsTracking: (Boolean) -> Unit,
    onSelectDestination: (SavedPlaceEntity?) -> Unit,
    onAddPlaceFromCurrentGps: (name: String, category: String) -> Unit,
    onAddPlaceFromAddress: (name: String, category: String, address: String) -> Unit,
    onDeletePlace: (Long) -> Unit
) {
    val colors = FlexScanTheme.colors
    val context = LocalContext.current
    var showAddPlaceDialog by remember { mutableStateOf(false) }
    var placePendingDelete by remember { mutableStateOf<SavedPlaceEntity?>(null) }

    if (showAddPlaceDialog) {
        AddSavedPlaceDialog(
            onDismiss = { showAddPlaceDialog = false },
            onSaveFromCurrentGps = { name, cat ->
                onAddPlaceFromCurrentGps(name, cat)
                showAddPlaceDialog = false
            },
            onSaveFromAddress = { name, cat, addr ->
                onAddPlaceFromAddress(name, cat, addr)
                showAddPlaceDialog = false
            }
        )
    }

    placePendingDelete?.let { place ->
        AlertDialog(
            onDismissRequest = { placePendingDelete = null },
            containerColor = colors.surface,
            title = { Text("Remover local?", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("Deseja remover '${place.name}'?", color = colors.textSecondary, fontSize = 14.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePlace(place.id)
                        placePendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.critical)
                ) { Text("Remover", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { placePendingDelete = null }) {
                    Text("Cancelar", color = colors.textSecondary)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SubSectionHeader(title = "Privacidade e GPS", onBack = onBack)

        if (isDriving) DrivingModeBanner()

        Card(
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, colors.border),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Gravar trajeto por GPS", color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            text = if (isGpsTracking) "GPS ativo com o app aberto" else "Solicita localização apenas quando ativado",
                            color = colors.textSecondary,
                            fontSize = 14.sp
                        )
                    }
                    Switch(
                        checked = gpsTrackingEnabled,
                        enabled = !isDriving,
                        onCheckedChange = onToggleGpsTracking,
                        colors = SwitchDefaults.colors(checkedThumbColor = colors.onPrimary, checkedTrackColor = colors.primary)
                    )
                }

                OutlinedButton(
                    onClick = { showAddPlaceDialog = true },
                    enabled = !isDriving,
                    border = BorderStroke(1.dp, colors.info),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, tint = colors.info)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cadastrar endereço", color = colors.info, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                savedPlaces.forEach { place ->
                    val isSelected = selectedDestination?.id == place.id
                    val icon = when (place.category) {
                        "HOME" -> Icons.Rounded.Home
                        "WORK" -> Icons.Rounded.Work
                        else -> Icons.Rounded.LocationOn
                    }
                    Surface(
                        color = if (isSelected) colors.info.copy(alpha = 0.14f) else colors.surfaceRaised,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (isSelected) colors.info else colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectDestination(if (isSelected) null else place) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = null, tint = if (isSelected) colors.info else colors.textSecondary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(place.name, color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(place.addressText, color = colors.textSecondary, fontSize = 13.sp, maxLines = 1)
                            }
                            IconButton(
                                onClick = { openInExternalMaps(context, place.latitude, place.longitude, place.name) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Directions, contentDescription = "Abrir no Maps", tint = colors.primary)
                            }
                            IconButton(
                                enabled = !isDriving,
                                onClick = { placePendingDelete = place },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remover local", tint = colors.critical)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutSettingsView(onBack: () -> Unit) {
    val colors = FlexScanTheme.colors
    val context = LocalContext.current
    var showChangelog by remember { mutableStateOf(false) }

    val authorship = stringResource(R.string.developer_authorship)
    val websiteUrl = stringResource(R.string.developer_website_url)
    val downloadUrl = stringResource(R.string.developer_download_url)
    val websiteLabel = stringResource(R.string.developer_website_label)
    val whatsappUrl = stringResource(R.string.developer_whatsapp_url)
    val whatsappLabel = stringResource(R.string.developer_whatsapp_label)
    val developerEmail = stringResource(R.string.developer_email)

    fun openUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    if (showChangelog) {
        ChangelogDialog(onDismiss = { showChangelog = false })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SubSectionHeader(title = "Sobre", onBack = onBack)

        Card(
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, colors.border),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("FlexScan OBD2", color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(BuildConfig.APPLICATION_ID, color = colors.textSecondary, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                    }
                    Surface(
                        color = colors.surfaceRaised,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            color = colors.info,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                HorizontalDivider(color = colors.border)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = authorship,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = websiteLabel,
                        color = colors.info,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        modifier = Modifier.clickable { openUrl(websiteUrl) }
                    )
                    Text(
                        text = stringResource(R.string.app_free_distribution),
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }

                PrimaryButton(
                    text = "Verificar atualização",
                    onClick = { openUrl(downloadUrl) }
                )

                OutlinedButton(
                    onClick = { openUrl(whatsappUrl) },
                    border = BorderStroke(1.dp, colors.info),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Falar com o desenvolvedor • WhatsApp $whatsappLabel", color = colors.info, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                OutlinedButton(
                    onClick = { openUrl("mailto:$developerEmail?subject=FlexScan") },
                    border = BorderStroke(1.dp, colors.border),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(developerEmail, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }

                OutlinedButton(
                    onClick = { showChangelog = true },
                    border = BorderStroke(1.dp, colors.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = colors.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ver novidades e correções da versão", color = colors.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun DrivingModeBanner() {
    val colors = FlexScanTheme.colors
    Surface(
        color = colors.warning.copy(alpha = 0.16f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, colors.warning),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.warning)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Pare o veículo para ajustar as configurações.",
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun AddSavedPlaceDialog(
    onDismiss: () -> Unit,
    onSaveFromCurrentGps: (name: String, category: String) -> Unit,
    onSaveFromAddress: (name: String, category: String, address: String) -> Unit
) {
    val colors = FlexScanTheme.colors
    var selectedCategory by remember { mutableStateOf("HOME") }
    var name by remember { mutableStateOf("Casa") }
    var useCurrentGps by remember { mutableStateOf(true) }
    var address by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Cadastrar endereço", color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("HOME" to "Casa", "WORK" to "Trabalho", "OTHER" to "Outro").forEach { (cat, label) ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = cat
                                if (name == "Casa" || name == "Trabalho" || name == "Outro") name = label
                            },
                            label = { Text(label, fontSize = 13.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome do local") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = useCurrentGps,
                        onClick = { useCurrentGps = true },
                        label = { Text("GPS atual", fontSize = 13.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !useCurrentGps,
                        onClick = { useCurrentGps = false },
                        label = { Text("Endereço", fontSize = 13.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (!useCurrentGps) {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Rua, número, cidade") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && (useCurrentGps || address.isNotBlank()),
                onClick = {
                    if (useCurrentGps) onSaveFromCurrentGps(name, selectedCategory)
                    else onSaveFromAddress(name, selectedCategory, address)
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
            ) {
                Icon(
                    imageVector = if (useCurrentGps) Icons.Rounded.MyLocation else Icons.Rounded.Save,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Salvar", color = colors.onPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = colors.textSecondary)
            }
        }
    )
}

@Composable
private fun ChangelogDialog(onDismiss: () -> Unit) {
    val colors = FlexScanTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Novidades & Versões", color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("v1.2.0-beta (Build 3)", color = colors.primary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("• Redesign UI/UX: 4 abas (Painel, Viagens, Diagnóstico, Ajustes)\n• Estados verdadeiros de conexão, leitura e diagnóstico\n• Variação de km/L suavizada (3s) e gráfico interativo\n• Tema Automático, Escuro e Claro", color = colors.textSecondary, fontSize = 14.sp)
                HorizontalDivider(color = colors.border)
                Text("v1.1.0 (Build 2)", color = colors.primary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("• Templates personalizáveis e cálculo Speed-Density", color = colors.textSecondary, fontSize = 14.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar", color = colors.info, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    )
}
