package br.com.isol.flexscan.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.isol.flexscan.data.local.entity.SavedPlaceEntity
import br.com.isol.flexscan.data.location.RoutePoint
import br.com.isol.flexscan.domain.model.ConsumptionCalcMode
import br.com.isol.flexscan.domain.model.FuelType
import br.com.isol.flexscan.domain.model.TelemetryData
import br.com.isol.flexscan.domain.model.VehicleProfile
import br.com.isol.flexscan.ui.components.RouteMapView
import br.com.isol.flexscan.ui.components.openInExternalMaps
import br.com.isol.flexscan.ui.theme.AutoBackground
import br.com.isol.flexscan.ui.theme.AutoBorder
import br.com.isol.flexscan.ui.theme.AutoSurface
import br.com.isol.flexscan.ui.theme.AutoSurfaceElevated
import br.com.isol.flexscan.ui.theme.CyanAccent
import br.com.isol.flexscan.ui.theme.EmeraldPrimary
import br.com.isol.flexscan.ui.theme.TextMuted
import br.com.isol.flexscan.ui.theme.TextPrimary
import br.com.isol.flexscan.ui.theme.TextSecondary
import br.com.isol.flexscan.ui.viewmodel.ConsumptionSummaryUi
import br.com.isol.flexscan.ui.viewmodel.StatsPeriod
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConsumptionScreen(
    summary: ConsumptionSummaryUi,
    telemetry: TelemetryData,
    vehicleProfile: VehicleProfile,
    savedPlaces: List<SavedPlaceEntity>,
    selectedDestination: SavedPlaceEntity?,
    gpsTrackingEnabled: Boolean,
    isGpsTracking: Boolean,
    currentLocation: RoutePoint?,
    liveRoutePoints: List<RoutePoint>,
    onSelectPeriod: (StatsPeriod) -> Unit,
    onSelectCalcMode: (ConsumptionCalcMode) -> Unit,
    onSelectFuelType: (FuelType) -> Unit,
    onChangeFlexRatio: (Double) -> Unit,
    onToggleGpsTracking: (Boolean) -> Unit,
    onSelectDestination: (SavedPlaceEntity?) -> Unit,
    onAddPlaceFromCurrentGps: (name: String, category: String) -> Unit,
    onAddPlaceFromAddress: (name: String, category: String, address: String) -> Unit,
    onDeletePlace: (Long) -> Unit
) {
    val context = LocalContext.current
    var showAddPlaceDialog by remember { mutableStateOf(false) }
    var showLiveMap by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AutoBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Consumo & Percurso Flex",
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        // Card Ao Vivo da Viagem Atual (OBD2 em tempo real)
        LiveTripConsumptionCard(
            telemetry = telemetry,
            fuelPricePerLiter = vehicleProfile.fuelPricePerLiter
        )

        // Filtros de Período (Hoje, 7 dias, 30 dias)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatsPeriod.entries.forEach { period ->
                val selected = summary.period == period
                FilterChip(
                    selected = selected,
                    onClick = { onSelectPeriod(period) },
                    label = {
                        Text(
                            text = period.label,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldPrimary.copy(alpha = 0.2f),
                        selectedLabelColor = EmeraldPrimary,
                        containerColor = AutoSurface,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = AutoBorder,
                        selectedBorderColor = EmeraldPrimary
                    )
                )
            }
        }

        // Resumo Principal: Média km/L, Custo R$, Distância, Eco Score
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                label = "Média no Período",
                value = String.format(Locale.getDefault(), "%.1f km/L", summary.avgKmL),
                accent = EmeraldPrimary
            )
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                label = "Custo Estimado",
                value = String.format(Locale.getDefault(), "R$ %.2f", summary.totalCostBrl),
                accent = CyanAccent
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                label = "Distância / Litros",
                value = String.format(
                    Locale.getDefault(),
                    "%.1f km • %.1f L",
                    summary.totalDistanceKm,
                    summary.totalLiters
                ),
                accent = TextPrimary
            )
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                label = "Eco Score",
                value = "${summary.ecoScore}/100",
                accent = EmeraldPrimary
            )
        }

        // Barra de Eco Score
        Card(
            colors = CardDefaults.cardColors(containerColor = AutoSurface),
            border = BorderStroke(1.dp, AutoBorder),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Índice de Condução Econômica",
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "${summary.ecoScore}%",
                        color = EmeraldPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (summary.ecoScore / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = EmeraldPrimary,
                    trackColor = AutoSurfaceElevated
                )
            }
        }

        // Modo de Cálculo (MAF vs MAP + IAT + RPM)
        Card(
            colors = CardDefaults.cardColors(containerColor = AutoSurface),
            border = BorderStroke(1.dp, AutoBorder),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Método de Cálculo de Consumo",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                ConsumptionCalcMode.entries.forEach { mode ->
                    val isSelected = vehicleProfile.consumptionCalcMode == mode
                    Surface(
                        onClick = { onSelectCalcMode(mode) },
                        color = if (isSelected) CyanAccent.copy(alpha = 0.14f) else AutoSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) CyanAccent else AutoBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = mode.label,
                                color = if (isSelected) CyanAccent else TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = mode.description,
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // Fator Flex (Gasolina E27 / Etanol / Mistura Flex)
        Card(
            colors = CardDefaults.cardColors(containerColor = AutoSurface),
            border = BorderStroke(1.dp, AutoBorder),
            shape = RoundedCornerShape(16.dp)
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
                    Text(
                        text = "Fator Flex (AFR)",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = String.format(
                            Locale.getDefault(),
                            "AFR %.1f:1",
                            summary.effectiveAfr
                        ),
                        color = EmeraldPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FuelType.entries.forEach { fuel ->
                        val selected = vehicleProfile.fuelType == fuel
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFuelType(fuel) },
                            label = {
                                Text(
                                    text = fuel.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = EmeraldPrimary,
                                containerColor = AutoSurfaceElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                if (vehicleProfile.fuelType == FuelType.FLEX_MIX) {
                    val ethanolPct = (vehicleProfile.flexEthanolRatio * 100).roundToInt()
                    Text(
                        text = "Proporção: ${100 - ethanolPct}% Gasolina E27 / $ethanolPct% Etanol",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Slider(
                        value = vehicleProfile.flexEthanolRatio.toFloat(),
                        onValueChange = { onChangeFlexRatio(it.toDouble()) },
                        colors = SliderDefaults.colors(
                            thumbColor = EmeraldPrimary,
                            activeTrackColor = EmeraldPrimary,
                            inactiveTrackColor = AutoSurfaceElevated
                        )
                    )
                }
            }
        }

        // Percurso GPS e Endereços Salvos (Casa, Trabalho, Outros)
        Card(
            colors = CardDefaults.cardColors(containerColor = AutoSurface),
            border = BorderStroke(1.dp, AutoBorder),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Percurso por GPS & Endereços",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = if (isGpsTracking) {
                                "GPS ativo em paralelo (${liveRoutePoints.size} pts) • sem delay no painel"
                            } else {
                                "Ative para gravar o trajeto no mapa sem afetar o painel"
                            },
                            color = if (isGpsTracking) EmeraldPrimary else TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = gpsTrackingEnabled,
                        onCheckedChange = onToggleGpsTracking,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AutoBackground,
                            checkedTrackColor = EmeraldPrimary
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showAddPlaceDialog = true },
                        border = BorderStroke(1.dp, CyanAccent),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddLocationAlt,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cadastrar Endereço", color = CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = { showLiveMap = !showLiveMap },
                        border = BorderStroke(1.dp, EmeraldPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Map,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showLiveMap) "Ocultar Mapa" else "Ver Mapa GPS",
                            color = EmeraldPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (savedPlaces.isNotEmpty()) {
                    Text(
                        text = "Locais Salvos (toque para definir destino):",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        savedPlaces.forEach { place ->
                            val isSelected = selectedDestination?.id == place.id
                            val icon = when (place.category) {
                                "HOME" -> Icons.Rounded.Home
                                "WORK" -> Icons.Rounded.Work
                                else -> Icons.Rounded.LocationOn
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    onSelectDestination(if (isSelected) null else place)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = {
                                    Text(text = place.name, fontSize = 11.sp)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanAccent.copy(alpha = 0.2f),
                                    selectedLabelColor = CyanAccent,
                                    selectedLeadingIconColor = CyanAccent,
                                    containerColor = AutoSurfaceElevated,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }

                    savedPlaces.forEach { place ->
                        Surface(
                            color = AutoSurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AutoBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = place.name,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = place.addressText,
                                        color = TextMuted,
                                        fontSize = 10.sp,
                                        maxLines = 1
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        openInExternalMaps(
                                            context = context,
                                            latitude = place.latitude,
                                            longitude = place.longitude,
                                            label = place.name
                                        )
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Directions,
                                        contentDescription = "Abrir no Maps",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onDeletePlace(place.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remover",
                                        tint = TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (showLiveMap) {
                    RouteMapView(
                        routePoints = liveRoutePoints,
                        currentLocation = currentLocation,
                        savedPlaces = savedPlaces,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )
                }
            }
        }

        // Gráfico de Histórico de Consumo por Viagem
        ConsumptionHistoryChartCard(points = summary.chartPoints)
    }

    if (showAddPlaceDialog) {
        AddSavedPlaceDialog(
            onDismiss = { showAddPlaceDialog = false },
            onSaveFromCurrentGps = { name, category ->
                onAddPlaceFromCurrentGps(name, category)
                showAddPlaceDialog = false
            },
            onSaveFromAddress = { name, category, address ->
                onAddPlaceFromAddress(name, category, address)
                showAddPlaceDialog = false
            }
        )
    }
}

@Composable
private fun LiveTripConsumptionCard(
    telemetry: TelemetryData,
    fuelPricePerLiter: Double
) {
    val liveCost = telemetry.tripLitersUsed * fuelPricePerLiter
    val instantText = when {
        telemetry.rpm <= 0 -> "0.0 km/L"
        telemetry.speedKmh <= 3 -> String.format(
            Locale.getDefault(),
            "%.2f L/h",
            telemetry.instantLitersPerHour
        )
        else -> String.format(
            Locale.getDefault(),
            "%.1f km/L",
            telemetry.instantConsumptionKmL
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = AutoSurface),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.55f)),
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
                Text(
                    text = "Consumo Atual (Ao Vivo)",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    text = instantText,
                    color = EmeraldPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Média Viagem", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = String.format(Locale.getDefault(), "%.1f km/L", telemetry.tripAverageKmL),
                        color = CyanAccent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Column {
                    Text("Distância", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = String.format(Locale.getDefault(), "%.2f km", telemetry.tripDistanceKm),
                        color = TextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Column {
                    Text("Litros", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = String.format(Locale.getDefault(), "%.2f L", telemetry.tripLitersUsed),
                        color = TextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Column {
                    Text("Custo Atual", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = String.format(Locale.getDefault(), "R$ %.2f", liveCost),
                        color = EmeraldPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AddSavedPlaceDialog(
    onDismiss: () -> Unit,
    onSaveFromCurrentGps: (name: String, category: String) -> Unit,
    onSaveFromAddress: (name: String, category: String, address: String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("HOME") }
    var name by remember { mutableStateOf("Casa") }
    var address by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AutoSurface,
        title = {
            Text(
                text = "Cadastrar Endereço",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("HOME" to "Casa", "WORK" to "Trabalho", "OTHER" to "Outro").forEach { (cat, label) ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = cat
                                if (name == "Casa" || name == "Trabalho" || name == "Outro") {
                                    name = label
                                }
                            },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome do Local (ex: Casa, Trabalho)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Endereço (opcional se usar GPS atual)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onSaveFromCurrentGps(name, selectedCategory) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        tint = AutoBackground,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Usar Posição GPS Atual", color = AutoBackground, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = address.isNotBlank(),
                onClick = { onSaveFromAddress(name, selectedCategory, address) }
            ) {
                Text("Salvar Endereço", color = CyanAccent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun SummaryStatCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = AutoSurface),
        border = BorderStroke(1.dp, AutoBorder),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = label, color = TextSecondary, fontSize = 11.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                color = accent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun ConsumptionHistoryChartCard(points: List<Pair<String, Float>>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AutoSurface),
        border = BorderStroke(1.dp, AutoBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Histórico de Consumo por Viagem (km/L)",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (points.isEmpty()) {
                Text(
                    text = "Sem dados suficientes para o período.",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    val maxVal = (points.maxOf { it.second } + 2f).coerceAtLeast(16f)
                    val minVal = (points.minOf { it.second } - 2f).coerceAtLeast(4f)
                    val range = (maxVal - minVal).coerceAtLeast(1f)
                    val stepX = if (points.size > 1) size.width / (points.size - 1) else size.width

                    val coords = points.mapIndexed { idx, pair ->
                        val x = idx * stepX
                        val normY = (pair.second - minVal) / range
                        val y = size.height - (normY * (size.height - 20.dp.toPx())) - 10.dp.toPx()
                        Offset(x, y)
                    }

                    // Linhas de grade horizontais
                    for (g in 0..3) {
                        val gy = size.height * (g / 3f)
                        drawLine(
                            color = AutoBorder,
                            start = Offset(0f, gy),
                            end = Offset(size.width, gy),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    if (coords.size > 1) {
                        val linePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            coords.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(coords.last().x, size.height)
                            lineTo(coords.first().x, size.height)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    EmeraldPrimary.copy(alpha = 0.28f),
                                    EmeraldPrimary.copy(alpha = 0.0f)
                                )
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = EmeraldPrimary,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    coords.forEach { pt ->
                        drawCircle(color = CyanAccent, radius = 5.dp.toPx(), center = pt)
                        drawCircle(color = AutoBackground, radius = 2.dp.toPx(), center = pt)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    points.forEach { (label, value) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = String.format(Locale.getDefault(), "%.1f", value),
                                color = EmeraldPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                            Text(text = label, color = TextMuted, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

