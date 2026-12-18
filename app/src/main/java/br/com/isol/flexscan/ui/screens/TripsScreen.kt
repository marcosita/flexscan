package br.com.isol.flexscan.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.isol.flexscan.data.local.entity.TripEntity
import br.com.isol.flexscan.data.location.RoutePoint
import br.com.isol.flexscan.domain.model.ConnectionState
import br.com.isol.flexscan.domain.model.ConnectionStatus
import br.com.isol.flexscan.domain.model.ConsumptionCalcMode
import br.com.isol.flexscan.domain.model.ConsumptionSample
import br.com.isol.flexscan.domain.model.TelemetryData
import br.com.isol.flexscan.domain.model.VehicleProfile
import br.com.isol.flexscan.ui.components.ConsumptionVariationChartCard
import br.com.isol.flexscan.ui.components.EmptyStateCard
import br.com.isol.flexscan.ui.components.MetricCard
import br.com.isol.flexscan.ui.components.RouteMapView
import br.com.isol.flexscan.ui.components.TripRow
import br.com.isol.flexscan.ui.components.openInExternalMaps
import br.com.isol.flexscan.ui.theme.FlexScanTheme
import br.com.isol.flexscan.ui.theme.PtBrFormat
import br.com.isol.flexscan.ui.viewmodel.ConsumptionSummaryUi
import br.com.isol.flexscan.ui.viewmodel.StatsPeriod
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TripsSubSection(val label: String) {
    HISTORICO("Histórico"),
    CONSUMO("Consumo")
}

enum class GpsUiStatus(val label: String) {
    DISABLED("GPS desativado"),
    PERMISSION_DENIED("Permissão GPS negada"),
    WAITING_SIGNAL("Aguardando sinal GPS"),
    RECORDING("Gravando trajeto"),
    UNAVAILABLE("GPS indisponível")
}

@Composable
fun TripsScreen(
    trips: List<TripEntity>,
    summary: ConsumptionSummaryUi,
    telemetry: TelemetryData,
    liveSamples: List<ConsumptionSample>,
    connectionStatus: ConnectionStatus,
    vehicleProfile: VehicleProfile,
    gpsUiStatus: GpsUiStatus,
    onSelectPeriod: (StatsPeriod) -> Unit,
    onConnectAdapterClick: () -> Unit,
    onDeleteTrip: (TripEntity) -> Unit
) {
    var activeSection by rememberSaveable { mutableStateOf(TripsSubSection.HISTORICO) }
    var selectedTripId by rememberSaveable { mutableStateOf<Long?>(null) }

    val selectedTrip = selectedTripId?.let { id -> trips.firstOrNull { it.id == id } }
    if (selectedTrip != null) {
        BackHandler { selectedTripId = null }
        TripDetailScreen(
            trip = selectedTrip,
            onBack = { selectedTripId = null },
            onDelete = {
                selectedTripId = null
                onDeleteTrip(selectedTrip)
            }
        )
        return
    }

    val colors = FlexScanTheme.colors
    val cutoff = System.currentTimeMillis() - summary.period.daysBack * 24L * 60L * 60L * 1000L
    val filteredTrips = remember(trips, summary.period) {
        trips.filter { it.timestampMs >= cutoff }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Viagens",
            color = colors.textPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold
        )

        // Controle segmentado: Histórico | Consumo (como Mockup 02/03)
        Surface(
            color = colors.surfaceRaised,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                TripsSubSection.entries.forEach { section ->
                    val selected = activeSection == section
                    Surface(
                        onClick = { activeSection = section },
                        color = if (selected) colors.primary else colors.surfaceRaised,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = section.label,
                                color = if (selected) colors.onPrimary else colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }

        // Seletor de Período (Hoje / Últimos 7 dias / 30 dias)
        PeriodDropdownSelector(
            selected = summary.period,
            onSelect = onSelectPeriod
        )

        if (activeSection == TripsSubSection.HISTORICO) {
            TripsHistorySection(
                filteredTrips = filteredTrips,
                onSelectTrip = { selectedTripId = it.id },
                onConnectAdapterClick = onConnectAdapterClick
            )
        } else {
            TripsConsumptionSection(
                summary = summary,
                telemetry = telemetry,
                liveSamples = liveSamples,
                connectionStatus = connectionStatus,
                vehicleProfile = vehicleProfile,
                gpsUiStatus = gpsUiStatus,
                onConnectAdapterClick = onConnectAdapterClick
            )
        }
    }
}

@Composable
private fun PeriodDropdownSelector(
    selected: StatsPeriod,
    onSelect: (StatsPeriod) -> Unit
) {
    val colors = FlexScanTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val displayLabel = when (selected) {
        StatsPeriod.TODAY -> "Hoje"
        StatsPeriod.SEVEN_DAYS -> "Últimos 7 dias"
        StatsPeriod.THIRTY_DAYS -> "Últimos 30 dias"
    }

    Surface(
        onClick = { expanded = true },
        color = colors.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarToday,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = displayLabel,
                color = colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                StatsPeriod.entries.forEach { period ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = when (period) {
                                    StatsPeriod.TODAY -> "Hoje"
                                    StatsPeriod.SEVEN_DAYS -> "Últimos 7 dias"
                                    StatsPeriod.THIRTY_DAYS -> "Últimos 30 dias"
                                },
                                fontSize = 15.sp
                            )
                        },
                        onClick = {
                            onSelect(period)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TripsHistorySection(
    filteredTrips: List<TripEntity>,
    onSelectTrip: (TripEntity) -> Unit,
    onConnectAdapterClick: () -> Unit
) {
    val colors = FlexScanTheme.colors

    if (filteredTrips.isEmpty()) {
        EmptyStateCard(
            title = "Nenhuma viagem no período",
            message = "Conecte o adaptador ao veículo para registrar distância, consumo médio e trajetos.",
            actionLabel = "Conectar adaptador",
            onAction = onConnectAdapterClick
        )
        return
    }

    val totalKm = filteredTrips.sumOf { it.distanceKm }
    val totalCost = filteredTrips.sumOf { it.totalCostBrl }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MetricCard(title = "Distância", modifier = Modifier.weight(1f)) {
            Text(
                text = "${PtBrFormat.decimal(totalKm, 0)} km",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        MetricCard(title = "Custo estimado", modifier = Modifier.weight(1f)) {
            Text(
                text = PtBrFormat.currency(totalCost),
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(filteredTrips, key = { it.id }) { trip ->
            TripRow(
                title = trip.title,
                subtitle = "${PtBrFormat.decimal(trip.distanceKm, 1)} km • ${PtBrFormat.decimal(trip.avgConsumptionKmL, 1)} km/L",
                onClick = { onSelectTrip(trip) }
            )
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun TripsConsumptionSection(
    summary: ConsumptionSummaryUi,
    telemetry: TelemetryData,
    liveSamples: List<ConsumptionSample>,
    connectionStatus: ConnectionStatus,
    vehicleProfile: VehicleProfile,
    gpsUiStatus: GpsUiStatus,
    onConnectAdapterClick: () -> Unit
) {
    val colors = FlexScanTheme.colors
    val isConnected = connectionStatus.state == ConnectionState.CONNECTED ||
        connectionStatus.state == ConnectionState.SIMULATOR
    val hasPeriodData = summary.totalDistanceKm >= 0.02 || summary.totalLiters >= 0.005

    val usingMafFallback = vehicleProfile.consumptionCalcMode == ConsumptionCalcMode.MAF &&
        isConnected && telemetry.rpm > 0 && telemetry.mafGramsPerSec <= 0.1f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Estado explícito de GPS
        Surface(
            color = colors.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = gpsUiStatus.label,
                    color = if (gpsUiStatus == GpsUiStatus.RECORDING) colors.primary else colors.textSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (usingMafFallback) {
                    Text(
                        text = "Modo: Speed-Density",
                        color = colors.info,
                        fontSize = 14.sp
                    )
                }
            }
        }

        if (!hasPeriodData && !isConnected) {
            EmptyStateCard(
                title = "Sem dados de consumo no período",
                message = "Nenhuma viagem registrada. Conecte o adaptador para iniciar a medição.",
                actionLabel = "Conectar adaptador",
                onAction = onConnectAdapterClick
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(title = "Consumo médio", modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (summary.avgKmL > 0.0) "${PtBrFormat.decimal(summary.avgKmL, 1)} km/L" else "—",
                        color = colors.textPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                MetricCard(title = "Custo estimado", modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (summary.totalCostBrl > 0.0) PtBrFormat.currency(summary.totalCostBrl) else "—",
                        color = colors.textPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (isConnected) {
                ConsumptionVariationChartCard(
                    samples = liveSamples,
                    tripAvgKmL = telemetry.tripAverageKmL,
                    title = "Variação na viagem atual (km/L)"
                )
            }

            if (summary.chartPoints.isNotEmpty()) {
                TripsBarChartCard(points = summary.chartPoints)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun TripsBarChartCard(points: List<Pair<String, Float>>) {
    val colors = FlexScanTheme.colors
    val visible = points.takeLast(7)
    val summaryDesc = "Consumo por viagem: " + visible.joinToString { "${it.first} ${PtBrFormat.decimal(it.second, 1)} km/L" }

    Card(
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.border),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = summaryDesc }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Consumo por viagem",
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "km/L", color = colors.textSecondary, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(12.dp))

            val barColor = colors.primary
            val baseLine = colors.border
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                val maxVal = (visible.maxOf { it.second } + 2f).coerceAtLeast(16f)
                val slotW = size.width / visible.size
                val barW = (slotW * 0.58f).coerceAtMost(42.dp.toPx())

                visible.forEachIndexed { idx, (_, value) ->
                    val ratio = (value / maxVal).coerceIn(0f, 1f)
                    val h = (size.height - 8.dp.toPx()) * ratio
                    val x = idx * slotW + (slotW - barW) / 2f
                    val y = size.height - h
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, y),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }

                drawLine(
                    color = baseLine,
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                visible.forEach { (label, valKmL) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(PtBrFormat.decimal(valKmL, 1), color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(label, color = colors.textSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun TripDetailScreen(
    trip: TripEntity,
    onBack: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = FlexScanTheme.colors
    val context = LocalContext.current
    val dateStr = remember(trip.timestampMs) {
        SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale("pt", "BR")).format(Date(trip.timestampMs))
    }
    val durationText = if (trip.durationSeconds < 60) "< 1 min" else "${trip.durationSeconds / 60} min"
    val routePoints = remember(trip.routePointsJson) { RoutePoint.listFromJson(trip.routePointsJson) }
    val samples = remember(trip.consumptionSamplesJson) { ConsumptionSample.listFromJson(trip.consumptionSamplesJson) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Voltar para viagens",
                    tint = colors.textPrimary
                )
            }
            Text(
                text = "Detalhe da viagem",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Excluir viagem",
                    tint = colors.critical
                )
            }
        }

        Column {
            Text(text = trip.title, color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(text = "$dateStr • ${trip.routeType}", color = colors.textSecondary, fontSize = 14.sp)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(title = "Distância", modifier = Modifier.weight(1f)) {
                Text("${PtBrFormat.decimal(trip.distanceKm, 1)} km", color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
            MetricCard(title = "Duração", modifier = Modifier.weight(1f)) {
                Text(durationText, color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(title = "Consumo médio", modifier = Modifier.weight(1f)) {
                Text("${PtBrFormat.decimal(trip.avgConsumptionKmL, 1)} km/L", color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
            MetricCard(title = "Custo estimado", modifier = Modifier.weight(1f)) {
                Text(PtBrFormat.currency(trip.totalCostBrl), color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        if (samples.isNotEmpty()) {
            ConsumptionVariationChartCard(
                samples = samples,
                tripAvgKmL = trip.avgConsumptionKmL.toFloat(),
                title = "Variação na viagem (km/L)"
            )
        }

        // Trajeto (mapa apenas quando houver coordenadas válidas)
        Card(
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, colors.border),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(text = "Trajeto", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                if (routePoints.isEmpty()) {
                    Text(
                        text = "Rota GPS não gravada nesta viagem.",
                        color = colors.textSecondary,
                        fontSize = 14.sp
                    )
                } else {
                    RouteMapView(
                        routePoints = routePoints,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )
                    val destPt = routePoints.last()
                    OutlinedButton(
                        onClick = {
                            openInExternalMaps(context, destPt.latitude, destPt.longitude, trip.title)
                        },
                        border = BorderStroke(1.dp, colors.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Directions, contentDescription = null, tint = colors.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Abrir destino no Maps", color = colors.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
