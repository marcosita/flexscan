package br.com.isol.flexscan.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.isol.flexscan.BuildConfig
import br.com.isol.flexscan.domain.model.ConnectionState
import br.com.isol.flexscan.domain.model.ConnectionStatus
import br.com.isol.flexscan.domain.model.FuelType
import br.com.isol.flexscan.domain.model.PairedBluetoothDevice
import br.com.isol.flexscan.domain.model.PollingRate
import br.com.isol.flexscan.domain.model.VehicleProfile
import br.com.isol.flexscan.ui.theme.AppThemeMode
import br.com.isol.flexscan.ui.theme.AutoBackground
import br.com.isol.flexscan.ui.theme.AutoBorder
import br.com.isol.flexscan.ui.theme.AutoSurface
import br.com.isol.flexscan.ui.theme.AutoSurfaceElevated
import br.com.isol.flexscan.ui.theme.CyanAccent
import br.com.isol.flexscan.ui.theme.EmeraldPrimary
import br.com.isol.flexscan.ui.theme.RedDanger
import br.com.isol.flexscan.ui.theme.TextMuted
import br.com.isol.flexscan.ui.theme.TextPrimary
import br.com.isol.flexscan.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    vehicleProfile: VehicleProfile,
    themeMode: AppThemeMode,
    connectionStatus: ConnectionStatus,
    pairedDevices: List<PairedBluetoothDevice>,
    discoveredDevices: List<PairedBluetoothDevice>,
    isScanningBluetooth: Boolean,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onRequestBluetoothPermissions: () -> Unit,
    onRefreshDevices: () -> Unit,
    onStartBluetoothScan: () -> Unit,
    onStopBluetoothScan: () -> Unit,
    onConnectAdapter: (PairedBluetoothDevice) -> Unit,
    onDisconnectAdapter: () -> Unit,
    onSaveProfile: (
        modelName: String,
        displacement: Double,
        vePct: Double,
        fuelType: FuelType,
        fuelPrice: Double,
        pollingRate: PollingRate
    ) -> Unit
) {
    var modelName by remember(vehicleProfile.modelName) { mutableStateOf(vehicleProfile.modelName) }
    var displacementText by remember(vehicleProfile.displacementLiters) {
        mutableStateOf(vehicleProfile.displacementLiters.toString())
    }
    var veText by remember(vehicleProfile.volumetricEfficiencyPct) {
        mutableStateOf(vehicleProfile.volumetricEfficiencyPct.toInt().toString())
    }
    var fuelPriceText by remember(vehicleProfile.fuelPricePerLiter) {
        mutableStateOf(vehicleProfile.fuelPricePerLiter.toString())
    }
    var selectedFuel by remember(vehicleProfile.fuelType) { mutableStateOf(vehicleProfile.fuelType) }
    var selectedPolling by remember(vehicleProfile.pollingRate) {
        mutableStateOf(vehicleProfile.pollingRate)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CyanAccent,
        unfocusedBorderColor = AutoBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = CyanAccent,
        unfocusedLabelColor = TextSecondary
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AutoBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Configurações & Perfil",
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        // Seletor de Adaptadores Bluetooth Pareados
        Card(
            colors = CardDefaults.cardColors(containerColor = AutoSurface),
            border = BorderStroke(1.dp, AutoBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Bluetooth,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Adaptadores ELM327 Pareados",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    IconButton(onClick = {
                        onRequestBluetoothPermissions()
                        onRefreshDevices()
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Atualizar",
                            tint = CyanAccent
                        )
                    }
                }

                if (connectionStatus.state == ConnectionState.CONNECTED) {
                    OutlinedButton(
                        onClick = onDisconnectAdapter,
                        border = BorderStroke(1.dp, RedDanger),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Desconectar ${connectionStatus.deviceName}",
                            color = RedDanger,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (pairedDevices.isEmpty() && discoveredDevices.isEmpty()) {
                    Text(
                        text = "Nenhum adaptador pareado encontrado. Conceda as permissões de Bluetooth e toque em Buscar Próximos.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onRequestBluetoothPermissions()
                            onRefreshDevices()
                        },
                        border = BorderStroke(1.dp, AutoBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Permitir / Atualizar", color = TextPrimary, fontSize = 11.sp)
                    }

                    Button(
                        onClick = {
                            if (isScanningBluetooth) {
                                onStopBluetoothScan()
                            } else {
                                onRequestBluetoothPermissions()
                                onStartBluetoothScan()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isScanningBluetooth) RedDanger else CyanAccent
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isScanningBluetooth) {
                            CircularProgressIndicator(
                                color = AutoBackground,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Parar Busca",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.BluetoothSearching,
                                contentDescription = null,
                                tint = AutoBackground,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Buscar Próximos",
                                color = AutoBackground,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (pairedDevices.isNotEmpty()) {
                    Text(
                        text = "Dispositivos Pareados",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    pairedDevices.forEach { device ->
                        val isSelected = vehicleProfile.selectedAdapterAddress == device.address
                        Surface(
                            onClick = { onConnectAdapter(device) },
                            color = if (isSelected) EmeraldPrimary.copy(alpha = 0.14f) else AutoSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (isSelected) EmeraldPrimary else AutoBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = device.name,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = device.address,
                                        color = TextMuted,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = if (isSelected) "Selecionado" else "Conectar",
                                    color = if (isSelected) EmeraldPrimary else CyanAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                if (discoveredDevices.isNotEmpty()) {
                    Text(
                        text = "Encontrados Próximos (Toque para Parear)",
                        color = CyanAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    discoveredDevices.forEach { device ->
                        Surface(
                            onClick = { onConnectAdapter(device) },
                            color = AutoSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = device.name,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = device.address,
                                        color = TextMuted,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = "Parear & Conectar",
                                    color = CyanAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Perfil do Veículo
        Card(
            colors = CardDefaults.cardColors(containerColor = AutoSurface),
            border = BorderStroke(1.dp, AutoBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Perfil do Veículo & Calibração",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                OutlinedTextField(
                    value = modelName,
                    onValueChange = { modelName = it },
                    label = { Text("Nome / Modelo do Carro") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = displacementText,
                        onValueChange = { displacementText = it },
                        label = { Text("Cilindrada (L)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = veText,
                        onValueChange = { veText = it },
                        label = { Text("VE (%)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Atalhos rápidos de cilindrada comuns no Brasil
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("1.0", "1.4", "1.6", "2.0").forEach { disp ->
                        FilterChip(
                            selected = displacementText == disp,
                            onClick = { displacementText = disp },
                            label = { Text("${disp}L", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent.copy(alpha = 0.2f),
                                selectedLabelColor = CyanAccent,
                                containerColor = AutoSurfaceElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = fuelPriceText,
                    onValueChange = { fuelPriceText = it },
                    label = { Text("Preço por Litro (R$)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Combustível Padrão",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FuelType.entries.forEach { fuel ->
                        FilterChip(
                            selected = selectedFuel == fuel,
                            onClick = { selectedFuel = fuel },
                            label = { Text(fuel.label, fontSize = 11.sp, maxLines = 1) },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = EmeraldPrimary,
                                containerColor = AutoSurfaceElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                Text(
                    text = "Taxa de Polling OBD2",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PollingRate.entries.forEach { rate ->
                        val isSel = selectedPolling == rate
                        Surface(
                            onClick = { selectedPolling = rate },
                            color = if (isSel) EmeraldPrimary.copy(alpha = 0.14f) else AutoSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (isSel) EmeraldPrimary else AutoBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = rate.label,
                                    color = if (isSel) EmeraldPrimary else TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = rate.subtitle,
                                    color = TextMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val disp = displacementText.replace(",", ".").toDoubleOrNull() ?: 1.0
                        val ve = veText.replace(",", ".").toDoubleOrNull() ?: 82.0
                        val price = fuelPriceText.replace(",", ".").toDoubleOrNull() ?: 4.19
                        onSaveProfile(modelName, disp, ve, selectedFuel, price, selectedPolling)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        tint = AutoBackground,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Salvar Calibração e Recalcular",
                        color = AutoBackground,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Aparência: Tema Claro ou Escuro
        Card(
            colors = CardDefaults.cardColors(containerColor = AutoSurface),
            border = BorderStroke(1.dp, AutoBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Aparência (Tema)",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val selected = themeMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectThemeMode(mode) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (mode == AppThemeMode.DARK) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = mode.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent.copy(alpha = 0.2f),
                                selectedLabelColor = CyanAccent,
                                selectedLeadingIconColor = CyanAccent,
                                containerColor = AutoSurfaceElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
            }
        }

        // Versionamento do Sistema & Link de Novidades
        var showChangelog by remember { mutableStateOf(false) }

        Card(
            colors = CardDefaults.cardColors(containerColor = AutoSurface),
            border = BorderStroke(1.dp, AutoBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "FlexScan OBD2",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = BuildConfig.APPLICATION_ID,
                            color = TextSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        )
                    }
                    Surface(
                        color = AutoSurfaceElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            color = CyanAccent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showChangelog = true },
                    border = BorderStroke(1.dp, EmeraldPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Ver novidades, correções e histórico de versões",
                        color = EmeraldPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        if (showChangelog) {
            ChangelogDialog(onDismiss = { showChangelog = false })
        }
    }
}

@Composable
private fun ChangelogDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AutoSurface,
        title = {
            Text(
                text = "Novidades & Versões",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ChangelogVersionBlock(
                    version = "v1.2.0-beta (Atual • Build 3)",
                    items = listOf(
                        "Tela mantida acesa continuamente durante o uso",
                        "Consumo ao vivo + gravação automática de viagens reais",
                        "Cadastro de endereços (Casa, Trabalho, etc.) e percurso GPS sem afetar o delay do painel",
                        "Mapa gratuito (OpenStreetMap) com rota, consumo, velocidade média e duração",
                        "Dados zerados automaticamente ao desligar o veículo e retomados ao ligar",
                        "Conexão automática com o último adaptador ELM327 pareado",
                        "Novo mostrador de faixa de operação em 3 zonas (Abaixo / Ideal / Acima)",
                        "Template 'Integrado • Centro' com RPM + Velocidade juntos",
                        "Calibração do indicador de marcha (1ª a 5ª) e opção de Tema Claro / Escuro"
                    )
                )
                HorizontalDivider(color = AutoBorder)
                ChangelogVersionBlock(
                    version = "v1.1.0 (Build 2)",
                    items = listOf(
                        "Templates personalizáveis de painel e leitura otimizada de PIDs",
                        "Cálculo Speed-Density (MAP + IAT + RPM) e fator Flex"
                    )
                )
                HorizontalDivider(color = AutoBorder)
                ChangelogVersionBlock(
                    version = "v1.0.0 (Build 1)",
                    items = listOf(
                        "Versão inicial com conexão ELM327 Bluetooth, painel OBD2 e diagnóstico DTC"
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar", color = CyanAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    )
}

@Composable
private fun ChangelogVersionBlock(version: String, items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = version,
            color = EmeraldPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
        items.forEach { item ->
            Text(
                text = "• $item",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
    }
}

