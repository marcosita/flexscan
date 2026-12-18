package br.com.isol.flexscan.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.isol.flexscan.domain.model.ConnectionState
import br.com.isol.flexscan.domain.model.ConnectionStatus
import br.com.isol.flexscan.domain.model.ConsumptionCalcMode
import br.com.isol.flexscan.domain.model.ConsumptionSample
import br.com.isol.flexscan.domain.model.TelemetryData
import br.com.isol.flexscan.domain.model.VehicleProfile
import br.com.isol.flexscan.ui.components.ConsumptionVariationChartCard
import br.com.isol.flexscan.ui.theme.AutoBackground
import br.com.isol.flexscan.ui.theme.AutoBorder
import br.com.isol.flexscan.ui.theme.AutoSurface
import br.com.isol.flexscan.ui.theme.AutoSurfaceElevated
import br.com.isol.flexscan.ui.theme.CyanAccent
import br.com.isol.flexscan.ui.theme.EmeraldPrimary
import br.com.isol.flexscan.ui.theme.PtBrFormat
import br.com.isol.flexscan.ui.theme.TextPrimary
import br.com.isol.flexscan.ui.theme.TextSecondary
import br.com.isol.flexscan.ui.viewmodel.ConsumptionSummaryUi
import br.com.isol.flexscan.ui.viewmodel.StatsPeriod

@Composable
fun ConsumptionScreen(
    summary: ConsumptionSummaryUi,
    telemetry: TelemetryData,
    liveSamples: List<ConsumptionSample>,
    connectionStatus: ConnectionStatus,
    vehicleProfile: VehicleProfile,
    onSelectPeriod: (StatsPeriod) -> Unit
) {
    val isConnected = connectionStatus.state == ConnectionState.CONNECTED ||
        connectionStatus.state == ConnectionState.SIMULATOR
    val usingMafFallback = vehicleProfile.consumptionCalcMode == ConsumptionCalcMode.MAF &&
        isConnected && telemetry.rpm > 0 && telemetry.mafGramsPerSec <= 0.1f

    val activeMethodLabel = when {
        usingMafFallback -> "Em uso: MAP + IAT + RPM (MAF indisponível neste veículo)"
        vehicleProfile.consumptionCalcMode == ConsumptionCalcMode.MAF -> "Método ativo: Sensor MAF (PID 01 10)"
        else -> "Método ativo: MAP + IAT + RPM (Speed-Density)"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AutoBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Consumo",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        // Cartão Ao Vivo em grade 2x2 com peso igual
        LiveConsumptionCard(
            telemetry = telemetry,
            isConnected = isConnected,
            fuelPricePerLiter = vehicleProfile.fuelPricePerLiter,
            activeMethodLabel = activeMethodLabel
        )

        // Variação de km/L na viagem atual (gráfico interativo)
        if (isConnected) {
            ConsumptionVariationChartCard(
                samples = liveSamples,
                tripAvgKmL = telemetry.tripAverageKmL,
                title = "Variação na viagem atual (km/L)"
            )
        }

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
                            fontSize = 13.sp
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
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

        val hasPeriodData = summary.totalDistanceKm >= 0.02 || summary.totalLiters >= 0.005

        if (!hasPeriodData) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AutoSurface),
                border = BorderStroke(1.dp, AutoBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Nenhuma viagem registrada no período (${summary.period.label.lowercase()}). Conecte ao veículo para iniciar a medição.",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            // 4 números do período em grade 2x2 com peso igual
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatCard(
                    modifier = Modifier.weight(1f),
                    label = "Média no período",
                    value = "${PtBrFormat.decimal(summary.avgKmL, 1)} km/L",
                    accent = EmeraldPrimary
                )
                SummaryStatCard(
                    modifier = Modifier.weight(1f),
                    label = "Custo estimado",
                    value = PtBrFormat.currency(summary.totalCostBrl),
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
                    value = "${PtBrFormat.decimal(summary.totalDistanceKm, 1)} km • ${PtBrFormat.decimal(summary.totalLiters, 1)} L",
                    accent = TextPrimary
                )
                SummaryStatCard(
                    modifier = Modifier.weight(1f),
                    label = "Eco Score",
                    value = "${summary.ecoScore}/100",
                    accent = EmeraldPrimary
                )
            }

            ConsumptionHistoryChartCard(points = summary.chartPoints)
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun LiveConsumptionCard(
    telemetry: TelemetryData,
    isConnected: Boolean,
    fuelPricePerLiter: Double,
    activeMethodLabel: String
) {
    val hasEngine = isConnected && telemetry.rpm > 0
    val isMoving = hasEngine && telemetry.speedKmh > 5 && telemetry.instantConsumptionKmL > 0f
    val liveCost = telemetry.tripLitersUsed * fuelPricePerLiter
    val kmLText = if (isMoving) "${PtBrFormat.decimal(telemetry.instantConsumptionKmL, 1)} km/L" else "—"
    val lhText = if (hasEngine) "${PtBrFormat.decimal(telemetry.instantLitersPerHour, 2)} L/h" else "—"

    Card(
        colors = CardDefaults.cardColors(containerColor = AutoSurface),
        border = BorderStroke(1.dp, if (hasEngine) EmeraldPrimary.copy(alpha = 0.55f) else AutoBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Consumo Atual (Ao Vivo)",
                color = TextSecondary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )

            // km/L ao lado do L/h (parado: L/h principal e "—" em km/L; andando: km/L principal e L/h ao lado)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMoving) "Instantâneo" else "Fluxo (lenta)",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = if (isMoving) kmLText else lhText,
                        color = if (hasEngine) EmeraldPrimary else TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMoving) "Fluxo" else "km/L",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = if (isMoving) lhText else kmLText,
                        color = if (isMoving) CyanAccent else TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )
                }
            }

            // Grade 2x2 com peso igual (sem risco de colar rótulos)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiveMetricBox(
                    modifier = Modifier.weight(1f),
                    label = "Média da viagem",
                    value = if (hasEngine && telemetry.tripAverageKmL > 0f) {
                        "${PtBrFormat.decimal(telemetry.tripAverageKmL, 1)} km/L"
                    } else "—",
                    valueColor = if (hasEngine) CyanAccent else TextSecondary
                )
                LiveMetricBox(
                    modifier = Modifier.weight(1f),
                    label = "Distância",
                    value = if (isConnected && telemetry.tripDistanceKm > 0f) {
                        "${PtBrFormat.decimal(telemetry.tripDistanceKm, 2)} km"
                    } else "—",
                    valueColor = TextPrimary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiveMetricBox(
                    modifier = Modifier.weight(1f),
                    label = "Combustível",
                    value = if (isConnected && telemetry.tripLitersUsed > 0f) {
                        "${PtBrFormat.decimal(telemetry.tripLitersUsed, 2)} L"
                    } else "—",
                    valueColor = TextPrimary
                )
                LiveMetricBox(
                    modifier = Modifier.weight(1f),
                    label = "Custo atual",
                    value = if (isConnected && liveCost > 0.0) PtBrFormat.currency(liveCost) else "—",
                    valueColor = if (isConnected && liveCost > 0.0) EmeraldPrimary else TextSecondary
                )
            }

            Text(
                text = activeMethodLabel,
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun LiveMetricBox(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    valueColor: Color
) {
    Surface(
        modifier = modifier,
        color = AutoSurfaceElevated,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(text = label, color = TextSecondary, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                color = valueColor,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun SummaryStatCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    accent: Color
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = AutoSurface),
        border = BorderStroke(1.dp, AutoBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = label, color = TextSecondary, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                color = accent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun ConsumptionHistoryChartCard(points: List<Pair<String, Float>>) {
    val visiblePoints = points.takeLast(7)
    val chartDesc = if (visiblePoints.isEmpty()) {
        "Gráfico de histórico sem dados suficientes"
    } else {
        "Histórico de consumo das últimas ${visiblePoints.size} viagens"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = AutoSurface),
        border = BorderStroke(1.dp, AutoBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = chartDesc }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Histórico por Viagem (km/L)",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (visiblePoints.isEmpty()) {
                Text(
                    text = "Sem dados suficientes para o período.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            } else {
                val borderCol = AutoBorder
                val emeraldCol = EmeraldPrimary
                val cyanCol = CyanAccent
                val bgCol = AutoBackground

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    val maxVal = (visiblePoints.maxOf { it.second } + 2f).coerceAtLeast(16f)
                    val minVal = 0f
                    val range = (maxVal - minVal).coerceAtLeast(1f)
                    val stepX = if (visiblePoints.size > 1) size.width / (visiblePoints.size - 1) else size.width

                    val coords = visiblePoints.mapIndexed { idx, pair ->
                        val x = idx * stepX
                        val normY = (pair.second - minVal) / range
                        val y = size.height - (normY * (size.height - 20.dp.toPx())) - 10.dp.toPx()
                        Offset(x, y)
                    }

                    for (g in 0..3) {
                        val gy = size.height * (g / 3f)
                        drawLine(
                            color = borderCol,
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
                                    emeraldCol.copy(alpha = 0.28f),
                                    emeraldCol.copy(alpha = 0.0f)
                                )
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = emeraldCol,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    coords.forEach { pt ->
                        drawCircle(color = cyanCol, radius = 5.dp.toPx(), center = pt)
                        drawCircle(color = bgCol, radius = 2.dp.toPx(), center = pt)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    visiblePoints.forEach { (label, value) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = PtBrFormat.decimal(value, 1),
                                color = EmeraldPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(text = label, color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
