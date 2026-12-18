package br.com.isol.flexscan.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.isol.flexscan.domain.model.ClusterStyle
import br.com.isol.flexscan.domain.model.ConnectionState
import br.com.isol.flexscan.domain.model.ConnectionStatus
import br.com.isol.flexscan.domain.model.DashboardMetric
import br.com.isol.flexscan.domain.model.DashboardTemplate
import br.com.isol.flexscan.domain.model.TelemetryData
import br.com.isol.flexscan.domain.model.VehicleProfile
import br.com.isol.flexscan.ui.components.ConnectionBanner
import br.com.isol.flexscan.ui.components.EmptyStateCard
import br.com.isol.flexscan.ui.components.MetricCard
import br.com.isol.flexscan.ui.components.PrimaryButton
import br.com.isol.flexscan.ui.theme.AmberAlert
import br.com.isol.flexscan.ui.theme.AutoBackground
import br.com.isol.flexscan.ui.theme.AutoBorder
import br.com.isol.flexscan.ui.theme.AutoSurface
import br.com.isol.flexscan.ui.theme.AutoSurfaceElevated
import br.com.isol.flexscan.ui.theme.CyanAccent
import br.com.isol.flexscan.ui.theme.EmeraldPrimary
import br.com.isol.flexscan.ui.theme.FlexScanTheme
import br.com.isol.flexscan.ui.theme.PtBrFormat
import br.com.isol.flexscan.ui.theme.RedDanger
import br.com.isol.flexscan.ui.theme.TextPrimary
import br.com.isol.flexscan.ui.theme.TextSecondary
import br.com.isol.flexscan.ui.viewmodel.ConnectionUiState
import br.com.isol.flexscan.ui.viewmodel.DashboardPresentation
import br.com.isol.flexscan.ui.viewmodel.TelemetryPresentationMapper
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DashboardScreen(
    telemetry: TelemetryData,
    connectionStatus: ConnectionStatus,
    presentation: DashboardPresentation,
    vehicleProfile: VehicleProfile,
    templates: List<DashboardTemplate>,
    activeTemplate: DashboardTemplate,
    onSelectTemplate: (String) -> Unit,
    onSaveTemplate: (DashboardTemplate) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onClickConnectionBar: () -> Unit,
    onStopDemo: () -> Unit,
    onDrivingBlockedAction: () -> Unit
) {
    val colors = FlexScanTheme.colors
    var editingTemplate by remember { mutableStateOf<DashboardTemplate?>(null) }
    val isConnected = presentation.hasLiveReading ||
        presentation.connectionUiState == ConnectionUiState.CONNECTED_WAITING
    val isDriving = telemetry.speedKmh > 10
    val hasConfiguredAdapter = !vehicleProfile.selectedAdapterAddress.isNullOrBlank()

    editingTemplate?.let { tpl ->
        TemplateEditorDialog(
            initial = tpl,
            canDelete = templates.size > 1 && templates.any { it.id == tpl.id },
            onDismiss = { editingTemplate = null },
            onSave = { updated ->
                onSaveTemplate(updated)
                editingTemplate = null
            },
            onDelete = {
                onDeleteTemplate(tpl.id)
                editingTemplate = null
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
        // Cabeçalho limpo: FlexScan + ConnectionBanner (como Mockup 01)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FlexScan",
                color = colors.textPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold
            )
            ConnectionBanner(
                uiState = presentation.connectionUiState,
                label = presentation.bannerText,
                onClick = onClickConnectionBar
            )
        }

        // Rótulo permanente de Demonstração (nunca confunde com leitura real)
        if (presentation.isDemo) {
            Surface(
                color = colors.info.copy(alpha = 0.16f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.info),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Demonstração ativa • dados simulados",
                        color = colors.info,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    TextButton(onClick = onStopDemo) {
                        Text("Encerrar", color = colors.info, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Primeira abertura sem adaptador configurado
        if (!hasConfiguredAdapter && !isConnected && !presentation.isDemo) {
            EmptyStateCard(
                title = "Nenhum adaptador configurado",
                message = "Conecte um adaptador ELM327 para acompanhar velocidade, RPM e consumo em tempo real.",
                actionLabel = "Conectar adaptador",
                onAction = onClickConnectionBar
            )
        }

        // Mostrador Principal (Velocidade 68sp + RPM secundário + Arco discreto)
        if (activeTemplate.showTachometerCluster) {
            PrimaryDrivingDialCard(
                telemetry = telemetry,
                presentation = presentation
            )
        }

        // Consumo destacado uma única vez (36-44sp)
        MetricCard(
            title = presentation.consumptionLabel,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = presentation.consumptionValueText,
                color = if (presentation.hasLiveReading) colors.textPrimary else colors.textSecondary,
                fontSize = 38.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Default
            )
        }

        // Seletor de Templates e métricas adicionais (Economia / Técnico / Personalizado)
        if (!isDriving || activeTemplate.id != "painel_1") {
            Spacer(modifier = Modifier.height(4.dp))
            TemplateSelectorRow(
                templates = templates,
                activeTemplateId = activeTemplate.id,
                onSelectTemplate = onSelectTemplate,
                onEditActive = {
                    if (isDriving) onDrivingBlockedAction() else editingTemplate = activeTemplate
                },
                onCreateNew = {
                    if (isDriving) {
                        onDrivingBlockedAction()
                    } else {
                        editingTemplate = DashboardTemplate(
                            id = "custom_${System.currentTimeMillis()}",
                            name = "Painel ${templates.size + 1}",
                            showTachometerCluster = true,
                            metrics = listOf(
                                DashboardMetric.COOLANT_TEMP,
                                DashboardMetric.BATTERY_VOLTAGE
                            )
                        )
                    }
                }
            )

            // Métricas extras para Economia / Técnico / Personalizado (sem duplicar consumo em Direção)
            val extraMetrics = if (activeTemplate.id == "painel_1") {
                emptyList()
            } else {
                activeTemplate.metrics.filter { it != DashboardMetric.INSTANT_CONSUMPTION }
            }
            val metricRows = extraMetrics.chunked(2)
            metricRows.forEach { rowMetrics ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowMetrics.forEach { metric ->
                        MetricDisplayCard(
                            modifier = Modifier.weight(1f),
                            metric = metric,
                            telemetry = telemetry,
                            isConnected = isConnected || presentation.isDemo
                        )
                    }
                    if (rowMetrics.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun PrimaryDrivingDialCard(
    telemetry: TelemetryData,
    presentation: DashboardPresentation
) {
    val colors = FlexScanTheme.colors
    val targetRpm = if (presentation.hasLiveReading) telemetry.rpm.toFloat().coerceIn(0f, 7000f) else 0f
    val animatedRpm by animateFloatAsState(
        targetValue = targetRpm,
        animationSpec = tween(durationMillis = 120),
        label = "rpmArcAnim"
    )

    val dialDesc = if (presentation.hasLiveReading) {
        "Velocidade ${presentation.speedText} quilômetros por hora, ${presentation.rpmText}, temperatura ${telemetry.coolantTempC} graus"
    } else {
        "Sem leitura ao vivo"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.border),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = dialDesc }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = presentation.rpmText,
                    color = colors.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(186.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = colors.surfaceRaised
                    val activeColor = if (animatedRpm >= 6000f) colors.warning else colors.primary
                    Canvas(modifier = Modifier.size(204.dp)) {
                        val strokeWidth = 12.dp.toPx()
                        val diameter = size.minDimension - strokeWidth
                        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                        val arcSize = Size(diameter, diameter)

                        val startAngle = 175f
                        val sweepTotal = 190f

                        drawArc(
                            color = trackColor,
                            startAngle = startAngle,
                            sweepAngle = sweepTotal,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )

                        val ratio = (animatedRpm / 7000f).coerceIn(0f, 1f)
                        val activeSweep = sweepTotal * ratio
                        if (activeSweep > 1f) {
                            drawArc(
                                color = activeColor,
                                startAngle = startAngle,
                                sweepAngle = activeSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = 34.dp)
                    ) {
                        Text(
                            text = presentation.speedText,
                            color = colors.textPrimary,
                            fontSize = 64.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "km/h",
                            color = colors.textSecondary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (!presentation.hasLiveReading) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Sem leitura ao vivo",
                                color = colors.textSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Barra vertical de temperatura do motor (50–120°C) à direita do bloco RPM/velocidade
            VerticalCoolantTempBar(
                tempC = telemetry.coolantTempC,
                hasReading = presentation.hasLiveReading && telemetry.coolantTempC > -20
            )
        }
    }
}

@Composable
private fun VerticalCoolantTempBar(
    tempC: Int,
    hasReading: Boolean
) {
    val colors = FlexScanTheme.colors
    val statusText = when {
        !hasReading -> "—"
        tempC >= 105 -> "QUENTE"
        tempC < 75 -> "FRIO"
        else -> "NORMAL"
    }
    val statusColor = when {
        !hasReading -> colors.textSecondary
        tempC >= 105 -> colors.critical
        tempC < 75 -> colors.info
        else -> colors.primary
    }

    Column(
        modifier = Modifier.width(68.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = if (hasReading) "${tempC}°" else "—",
            color = if (hasReading && tempC >= 105) colors.critical else colors.textPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = "TEMP",
            color = colors.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )

        val trackBg = colors.surfaceRaised
        val knobBorder = colors.surface
        val redColor = colors.critical
        val yellowColor = colors.warning
        val greenColor = colors.primary
        val blueColor = colors.info

        Canvas(
            modifier = Modifier
                .width(18.dp)
                .height(124.dp)
        ) {
            val barW = 10.dp.toPx()
            val barX = (size.width - barW) / 2f
            if (!hasReading) {
                drawRoundRect(
                    color = trackBg,
                    topLeft = Offset(barX, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
            } else {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(redColor, yellowColor, greenColor, blueColor)
                    ),
                    topLeft = Offset(barX, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
                val ratio = ((tempC - 50f) / 70f).coerceIn(0f, 1f)
                val markerY = size.height - (ratio * size.height)
                drawCircle(
                    color = knobBorder,
                    radius = 7.dp.toPx(),
                    center = Offset(size.width / 2f, markerY)
                )
                drawCircle(
                    color = if (tempC >= 105) redColor else Color.White,
                    radius = 4.5.dp.toPx(),
                    center = Offset(size.width / 2f, markerY)
                )
            }
        }

        Surface(
            color = if (hasReading && tempC >= 105) colors.critical.copy(alpha = 0.2f) else colors.surfaceRaised,
            shape = RoundedCornerShape(8.dp),
            border = if (hasReading && tempC >= 105) BorderStroke(1.dp, colors.critical) else null
        ) {
            Text(
                text = statusText,
                color = statusColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun CompactConnectionBar(
    connectionStatus: ConnectionStatus,
    vehicleName: String,
    onClick: () -> Unit
) {
    val dotColor by animateColorAsState(
        targetValue = when (connectionStatus.state) {
            ConnectionState.CONNECTED -> EmeraldPrimary
            ConnectionState.SIMULATOR -> CyanAccent
            ConnectionState.CONNECTING, ConnectionState.INITIALIZING -> AmberAlert
            ConnectionState.ERROR -> RedDanger
            ConnectionState.DISCONNECTED -> TextSecondary
        },
        label = "dotColor"
    )
    val hasBatteryReading = connectionStatus.batteryVoltage > 0.5f &&
        (connectionStatus.state == ConnectionState.CONNECTED || connectionStatus.state == ConnectionState.SIMULATOR)

    Surface(
        onClick = onClick,
        color = AutoSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            if (connectionStatus.state == ConnectionState.ERROR) RedDanger.copy(alpha = 0.6f) else AutoBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when (connectionStatus.state) {
                        ConnectionState.CONNECTED -> "${connectionStatus.deviceName} • ${connectionStatus.latencyMs}ms"
                        ConnectionState.ERROR -> "${connectionStatus.statusMessage} (toque p/ tentar)"
                        ConnectionState.DISCONNECTED -> "Desconectado • toque p/ conectar"
                        else -> "${connectionStatus.statusMessage} • $vehicleName"
                    },
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val battColor = when {
                    !hasBatteryReading -> TextSecondary
                    connectionStatus.batteryVoltage <= 11.8f -> RedDanger
                    else -> EmeraldPrimary
                }
                Icon(
                    imageVector = Icons.Rounded.BatteryChargingFull,
                    contentDescription = "Tensão da bateria",
                    tint = battColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = if (hasBatteryReading) "${PtBrFormat.decimal(connectionStatus.batteryVoltage, 1)} V" else "— V",
                    color = battColor,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun TemplateSelectorRow(
    templates: List<DashboardTemplate>,
    activeTemplateId: String,
    onSelectTemplate: (String) -> Unit,
    onEditActive: () -> Unit,
    onCreateNew: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            templates.forEach { tpl ->
                val selected = tpl.id == activeTemplateId
                FilterChip(
                    selected = selected,
                    onClick = { onSelectTemplate(tpl.id) },
                    label = {
                        Text(
                            text = tpl.name,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanAccent.copy(alpha = 0.18f),
                        selectedLabelColor = CyanAccent,
                        containerColor = AutoSurface,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = AutoBorder,
                        selectedBorderColor = CyanAccent
                    )
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))
        Surface(
            color = AutoSurfaceElevated,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, AutoBorder)
        ) {
            IconButton(onClick = onEditActive, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Editar painel atual",
                    tint = CyanAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        Surface(
            color = AutoSurfaceElevated,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, AutoBorder)
        ) {
            IconButton(onClick = onCreateNew, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Criar novo painel",
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun TachometerClusterCard(
    telemetry: TelemetryData,
    isConnected: Boolean,
    clusterStyle: ClusterStyle,
    compact: Boolean
) {
    val activeRpm = if (isConnected) telemetry.rpm else 0
    val activeSpeed = if (isConnected) telemetry.speedKmh else 0
    val animatedRpm by animateFloatAsState(
        targetValue = activeRpm.toFloat().coerceIn(0f, 8000f),
        animationSpec = tween(durationMillis = 120),
        label = "rpmAnim"
    )
    val gaugeSize = if (clusterStyle == ClusterStyle.DUAL_SIDE_BY_SIDE) {
        if (compact) 156.dp else 176.dp
    } else {
        if (compact) 216.dp else 252.dp
    }

    val instantConsumptionText = when {
        !isConnected || telemetry.rpm <= 0 -> "— km/L"
        telemetry.speedKmh <= 3 -> "${PtBrFormat.decimal(telemetry.instantLitersPerHour, 2)} L/h"
        else -> "${PtBrFormat.decimal(telemetry.instantConsumptionKmL, 1)} km/L"
    }

    val clusterDescription = if (isConnected) {
        "Velocidade $activeSpeed quilômetros por hora, $activeRpm RPM, marcha ${telemetry.estimatedGear}, consumo $instantConsumptionText"
    } else {
        "Painel desconectado, sem leitura"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = AutoSurface),
        border = BorderStroke(1.dp, AutoBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = clusterDescription }
    ) {
        if (clusterStyle == ClusterStyle.DUAL_SIDE_BY_SIDE) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier.size(gaugeSize),
                    contentAlignment = Alignment.Center
                ) {
                    RpmArcCanvas(animatedRpm = animatedRpm, strokeDp = 14f)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isConnected) "$activeRpm" else "—",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = if (activeRpm >= 6500) RedDanger else CyanAccent
                        )
                        Text(
                            text = "RPM",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isConnected) "$activeSpeed" else "—",
                        fontSize = if (compact) 46.sp else 54.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        color = TextPrimary
                    )
                    Text(
                        text = "km/h",
                        fontSize = 14.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (isConnected) {
                        GearAndEcoRow(telemetry = telemetry)
                    }
                    Text(
                        text = instantConsumptionText,
                        color = if (isConnected) EmeraldPrimary else TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(gaugeSize),
                    contentAlignment = Alignment.Center
                ) {
                    RpmArcCanvas(
                        animatedRpm = animatedRpm,
                        strokeDp = if (compact) 16f else 19f
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isConnected) "$activeRpm RPM" else "— RPM",
                            color = if (activeRpm >= 6500) RedDanger else CyanAccent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = if (isConnected) "$activeSpeed" else "—",
                            fontSize = if (compact) 48.sp else 58.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = TextPrimary
                        )
                        Text(
                            text = "km/h",
                            fontSize = 14.sp,
                            color = TextSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (isConnected) {
                            Spacer(modifier = Modifier.height(6.dp))
                            GearAndEcoRow(telemetry = telemetry)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Consumo: $instantConsumptionText",
                        color = if (isConnected) EmeraldPrimary else TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = if (isConnected) "TPS ${telemetry.throttlePct.toInt()}%" else "TPS —",
                        color = TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun RpmArcCanvas(animatedRpm: Float, strokeDp: Float) {
    val elevated = AutoSurfaceElevated
    val red = RedDanger
    val emerald = EmeraldPrimary
    val amber = AmberAlert
    val cyan = CyanAccent
    val tickColor = TextSecondary

    Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = strokeDp.dp.toPx()
        val diameter = size.minDimension - strokeWidth
        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
        val arcSize = Size(diameter, diameter)

        val startAngle = 145f
        val sweepTotal = 250f
        val redlineStartRatio = 6500f / 8000f

        drawArc(
            color = elevated,
            startAngle = startAngle,
            sweepAngle = sweepTotal,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        drawArc(
            color = red.copy(alpha = 0.30f),
            startAngle = startAngle + sweepTotal * redlineStartRatio,
            sweepAngle = sweepTotal * (1f - redlineStartRatio),
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        val rpmRatio = (animatedRpm / 8000f).coerceIn(0f, 1f)
        val activeSweep = sweepTotal * rpmRatio
        if (activeSweep > 1f) {
            val activeBrush = if (animatedRpm >= 6500f) {
                Brush.sweepGradient(listOf(emerald, amber, red))
            } else {
                Brush.sweepGradient(listOf(emerald, cyan))
            }
            drawArc(
                brush = activeBrush,
                startAngle = startAngle,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        val center = Offset(size.width / 2f, size.height / 2f)
        val tickOuter = diameter / 2f - strokeWidth * 0.85f
        val tickInner = tickOuter - 8.dp.toPx()
        for (step in 0..8) {
            val frac = step / 8f
            val angleRad = Math.toRadians((startAngle + sweepTotal * frac).toDouble())
            val startPt = Offset(
                center.x + (tickInner * cos(angleRad)).toFloat(),
                center.y + (tickInner * sin(angleRad)).toFloat()
            )
            val endPt = Offset(
                center.x + (tickOuter * cos(angleRad)).toFloat(),
                center.y + (tickOuter * sin(angleRad)).toFloat()
            )
            drawLine(
                color = if (step >= 7) red else tickColor,
                start = startPt,
                end = endPt,
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun GearAndEcoRow(telemetry: TelemetryData) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = AutoSurfaceElevated,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.55f))
        ) {
            Text(
                text = telemetry.estimatedGear,
                color = CyanAccent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        if (telemetry.isEcoActive) {
            Surface(
                color = EmeraldPrimary.copy(alpha = 0.2f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, EmeraldPrimary)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Eco,
                        contentDescription = "Modo econômico ativo",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "ECO",
                        color = EmeraldPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricDisplayCard(
    modifier: Modifier = Modifier,
    metric: DashboardMetric,
    telemetry: TelemetryData,
    isConnected: Boolean
) {
    val isMoving = telemetry.speedKmh > 3
    val isIdle = telemetry.rpm in 650..1150 && telemetry.speedKmh <= 2
    val isWarm = telemetry.coolantTempC >= 70
    val hasEngineReading = isConnected && telemetry.rpm > 0

    val render = if (!isConnected) {
        MetricRender(
            value = "—",
            unit = metric.unit,
            progress = 0f,
            idealMin = 0f,
            idealMax = 1f,
            hasZone = false,
            hasValidReading = false,
            accent = TextSecondary,
            reference = "Desconectado",
            alertMessage = null,
            isCritical = false,
            isWarning = false
        )
    } else when (metric) {
        DashboardMetric.COOLANT_TEMP -> {
            val valid = telemetry.coolantTempC > -20 && (telemetry.rpm > 0 || telemetry.coolantTempC > 0)
            val overheat = valid && telemetry.coolantTempC >= 103
            val coldThermostat = valid && telemetry.coolantTempC in 1..69 && telemetry.rpm > 600
            MetricRender(
                value = if (valid) "${telemetry.coolantTempC}" else "—",
                unit = "°C",
                progress = ((telemetry.coolantTempC - 20f) / 100f).coerceIn(0.02f, 1f),
                idealMin = (88f - 20f) / 100f,
                idealMax = (100f - 20f) / 100f,
                hasZone = valid,
                hasValidReading = valid,
                accent = when {
                    !valid -> TextSecondary
                    overheat -> RedDanger
                    coldThermostat -> AmberAlert
                    else -> EmeraldPrimary
                },
                reference = "Ideal: 88–100 °C",
                alertMessage = when {
                    overheat -> "Superaquecimento!"
                    coldThermostat -> "Motor frio (<70 °C)"
                    else -> null
                },
                isCritical = overheat,
                isWarning = coldThermostat
            )
        }
        DashboardMetric.INSTANT_CONSUMPTION -> {
            val valStr = if (!hasEngineReading) "—"
            else if (isMoving) PtBrFormat.decimal(telemetry.instantConsumptionKmL, 1)
            else PtBrFormat.decimal(telemetry.instantLitersPerHour, 2)
            val u = if (isMoving) "km/L" else "L/h"
            MetricRender(
                value = valStr,
                unit = u,
                progress = if (isMoving) (telemetry.instantConsumptionKmL / 20f).coerceIn(0.02f, 1f)
                else (telemetry.instantLitersPerHour / 4f).coerceIn(0.02f, 1f),
                idealMin = if (isMoving) 8f / 20f else 0.7f / 4f,
                idealMax = if (isMoving) 15f / 20f else 1.2f / 4f,
                hasZone = hasEngineReading,
                hasValidReading = hasEngineReading,
                accent = if (isMoving && telemetry.instantConsumptionKmL < 6.5f) AmberAlert else EmeraldPrimary,
                reference = if (isMoving) "Ideal: 8–15 km/L" else "Ideal: 0,7–1,2 L/h",
                alertMessage = null,
                isCritical = false,
                isWarning = false
            )
        }
        DashboardMetric.TRIP_AVERAGE -> {
            val valid = telemetry.tripAverageKmL > 0f
            MetricRender(
                value = if (valid) PtBrFormat.decimal(telemetry.tripAverageKmL, 1) else "—",
                unit = "km/L",
                progress = (telemetry.tripAverageKmL / 20f).coerceIn(0.02f, 1f),
                idealMin = 8f / 20f,
                idealMax = 15f / 20f,
                hasZone = valid,
                hasValidReading = valid,
                accent = EmeraldPrimary,
                reference = "Ideal: 8–15 km/L",
                alertMessage = null,
                isCritical = false,
                isWarning = false
            )
        }
        DashboardMetric.ENGINE_LOAD -> {
            val highIdleLoad = isIdle && isWarm && telemetry.engineLoadPct > 35f
            MetricRender(
                value = if (hasEngineReading) "${telemetry.engineLoadPct.toInt()}" else "—",
                unit = "%",
                progress = (telemetry.engineLoadPct / 100f).coerceIn(0.02f, 1f),
                idealMin = 0.18f,
                idealMax = 0.30f,
                hasZone = false,
                hasValidReading = hasEngineReading,
                accent = if (highIdleLoad) AmberAlert else CyanAccent,
                reference = "Na lenta: 18–30%",
                alertMessage = if (highIdleLoad) "Carga alta na lenta" else null,
                isCritical = false,
                isWarning = highIdleLoad
            )
        }
        DashboardMetric.MAP_PRESSURE -> {
            val boost = telemetry.boostPressureBar
            val vacuumLeak = isIdle && isWarm && boost > -0.45f
            MetricRender(
                value = if (hasEngineReading) PtBrFormat.signedDecimal(boost, 2) else "—",
                unit = "bar",
                progress = ((boost + 0.8f) / 1.2f).coerceIn(0.02f, 1f),
                idealMin = 0f,
                idealMax = 1f,
                hasZone = false,
                hasValidReading = hasEngineReading,
                accent = if (vacuumLeak) AmberAlert else CyanAccent,
                reference = "Na lenta: -0,75 a -0,50",
                alertMessage = if (vacuumLeak) "Vácuo baixo na lenta" else null,
                isCritical = false,
                isWarning = vacuumLeak
            )
        }
        DashboardMetric.THROTTLE_TPS -> {
            val highIdleTps = isIdle && isWarm && telemetry.throttlePct > 20f
            MetricRender(
                value = if (hasEngineReading) "${telemetry.throttlePct.toInt()}" else "—",
                unit = "%",
                progress = (telemetry.throttlePct / 100f).coerceIn(0.02f, 1f),
                idealMin = 0.10f,
                idealMax = 0.16f,
                hasZone = false,
                hasValidReading = hasEngineReading,
                accent = if (highIdleTps) AmberAlert else CyanAccent,
                reference = "Na lenta: 10–16%",
                alertMessage = if (highIdleTps) "TPS alto na lenta" else null,
                isCritical = false,
                isWarning = highIdleTps
            )
        }
        DashboardMetric.INTAKE_TEMP -> {
            val sensorFault = hasEngineReading && (telemetry.intakeAirTempC <= -30 || telemetry.intakeAirTempC >= 85)
            MetricRender(
                value = if (hasEngineReading) "${telemetry.intakeAirTempC}" else "—",
                unit = "°C",
                progress = ((telemetry.intakeAirTempC + 10f) / 90f).coerceIn(0.02f, 1f),
                idealMin = (25f + 10f) / 90f,
                idealMax = (60f + 10f) / 90f,
                hasZone = hasEngineReading,
                hasValidReading = hasEngineReading,
                accent = if (sensorFault) RedDanger else EmeraldPrimary,
                reference = "Ideal: 25–60 °C",
                alertMessage = if (sensorFault) "Sensor IAT fora!" else null,
                isCritical = sensorFault,
                isWarning = false
            )
        }
        DashboardMetric.BATTERY_VOLTAGE -> {
            val valid = telemetry.batteryVoltage > 0.5f
            val noCharge = valid && telemetry.rpm > 600 && telemetry.batteryVoltage <= 13.1f
            val overCharge = valid && telemetry.batteryVoltage > 14.8f
            val lowStatic = valid && telemetry.rpm <= 600 && telemetry.batteryVoltage <= 11.8f
            val critical = noCharge || overCharge || lowStatic
            MetricRender(
                value = if (valid) PtBrFormat.decimal(telemetry.batteryVoltage, 1) else "—",
                unit = "V",
                progress = ((telemetry.batteryVoltage - 10f) / 5.5f).coerceIn(0.02f, 1f),
                idealMin = (13.6f - 10f) / 5.5f,
                idealMax = (14.4f - 10f) / 5.5f,
                hasZone = valid,
                hasValidReading = valid,
                accent = if (critical) RedDanger else EmeraldPrimary,
                reference = "Ideal: 13,6–14,4 V",
                alertMessage = when {
                    noCharge -> "Não carrega"
                    overCharge -> "Sobrecarga (>14,8V)"
                    lowStatic -> "Bateria fraca"
                    else -> null
                },
                isCritical = critical,
                isWarning = false
            )
        }
        DashboardMetric.FUEL_LEVEL -> {
            val valid = telemetry.fuelLevelPct > 0f
            val lowFuel = valid && telemetry.fuelLevelPct <= 15f
            MetricRender(
                value = if (valid) "${telemetry.fuelLevelPct.toInt()}" else "—",
                unit = "%",
                progress = (telemetry.fuelLevelPct / 100f).coerceIn(0.02f, 1f),
                idealMin = 0.15f,
                idealMax = 1.0f,
                hasZone = valid,
                hasValidReading = valid,
                accent = if (lowFuel) AmberAlert else EmeraldPrimary,
                reference = "Mínimo: 15%",
                alertMessage = if (lowFuel) "Reserva" else null,
                isCritical = false,
                isWarning = lowFuel
            )
        }
    }

    val containerBg = when {
        render.isCritical -> RedDanger.copy(alpha = 0.14f)
        render.isWarning -> AmberAlert.copy(alpha = 0.12f)
        else -> AutoSurface
    }
    val borderColor = when {
        render.isCritical -> RedDanger
        render.isWarning -> AmberAlert
        else -> AutoBorder
    }

    Card(
        modifier = modifier.semantics {
            contentDescription = "${metric.label}: ${render.value} ${render.unit}, ${render.alertMessage ?: render.reference}"
        },
        colors = CardDefaults.cardColors(containerColor = containerBg),
        border = BorderStroke(if (render.isCritical || render.isWarning) 1.5.dp else 1.dp, borderColor),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = metric.label,
                    color = if (render.isCritical || render.isWarning) TextPrimary else TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                if (render.hasValidReading && render.hasZone) {
                    val zoneTag = when {
                        render.progress < render.idealMin -> "Abaixo"
                        render.progress > render.idealMax -> "Acima"
                        else -> "Ideal"
                    }
                    val zoneColor = when {
                        render.progress < render.idealMin -> AmberAlert
                        render.progress > render.idealMax -> RedDanger
                        else -> EmeraldPrimary
                    }
                    Text(
                        text = zoneTag,
                        color = zoneColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = render.value,
                    color = if (render.hasValidReading) TextPrimary else TextSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 26.sp
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = render.unit,
                    color = render.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            if (render.hasValidReading && render.hasZone) {
                RangeGaugeBar(
                    progress = render.progress,
                    idealMin = render.idealMin,
                    idealMax = render.idealMax,
                    pointerColor = render.accent
                )
            } else if (render.hasValidReading) {
                LinearProgressIndicator(
                    progress = { render.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = render.accent,
                    trackColor = AutoSurfaceElevated
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(AutoSurfaceElevated)
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = render.reference,
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            if (render.alertMessage != null) {
                Text(
                    text = render.alertMessage,
                    color = if (render.isCritical) RedDanger else AmberAlert,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun RangeGaugeBar(
    progress: Float,
    idealMin: Float,
    idealMax: Float,
    pointerColor: Color
) {
    val belowColor = AmberAlert.copy(alpha = 0.35f)
    val idealColor = EmeraldPrimary.copy(alpha = 0.55f)
    val aboveColor = RedDanger.copy(alpha = 0.42f)
    val dividerColor = TextPrimary.copy(alpha = 0.75f)
    val knobBorder = AutoSurface

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val barHeight = 8.dp.toPx()
        val barTop = (size.height - barHeight) / 2f
        val minX = size.width * idealMin.coerceIn(0f, 1f)
        val maxX = size.width * idealMax.coerceIn(idealMin, 1f)

        // Zona Abaixo do Normal
        if (minX > 0f) {
            drawRoundRect(
                color = belowColor,
                topLeft = Offset(0f, barTop),
                size = Size(minX, barHeight),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }

        // Zona Ideal de Operação
        if (maxX > minX) {
            drawRect(
                color = idealColor,
                topLeft = Offset(minX, barTop),
                size = Size(maxX - minX, barHeight)
            )
        }

        // Zona Acima da Referência
        if (maxX < size.width) {
            drawRoundRect(
                color = aboveColor,
                topLeft = Offset(maxX, barTop),
                size = Size(size.width - maxX, barHeight),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }

        // Marcadores de limite mínimo e máximo da faixa ideal
        if (idealMin > 0.02f) {
            drawLine(
                color = dividerColor,
                start = Offset(minX, barTop - 1.dp.toPx()),
                end = Offset(minX, barTop + barHeight + 1.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )
        }
        if (idealMax < 0.98f) {
            drawLine(
                color = dividerColor,
                start = Offset(maxX, barTop - 1.dp.toPx()),
                end = Offset(maxX, barTop + barHeight + 1.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )
        }

        // Ponteiro do valor atual
        val px = (size.width * progress.coerceIn(0.02f, 0.98f))
        val cy = size.height / 2f
        drawCircle(color = knobBorder, radius = 6.dp.toPx(), center = Offset(px, cy))
        drawCircle(color = pointerColor, radius = 4.5.dp.toPx(), center = Offset(px, cy))
    }
}

private data class MetricRender(
    val value: String,
    val unit: String,
    val progress: Float,
    val idealMin: Float,
    val idealMax: Float,
    val hasZone: Boolean,
    val hasValidReading: Boolean,
    val accent: Color,
    val reference: String,
    val alertMessage: String?,
    val isCritical: Boolean,
    val isWarning: Boolean
)

@Composable
private fun TemplateEditorDialog(
    initial: DashboardTemplate,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (DashboardTemplate) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var showTach by remember { mutableStateOf(initial.showTachometerCluster) }
    var clusterStyle by remember { mutableStateOf(initial.clusterStyle) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val selectedMetrics = remember { mutableStateListOf<DashboardMetric>().apply { addAll(initial.metrics) } }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = AutoSurface,
            title = { Text("Excluir painel?", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "O painel '${initial.name}' será removido.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger)
                ) {
                    Text("Excluir", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AutoSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Configurar Painel",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                if (canDelete) {
                    IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Excluir painel",
                            tint = RedDanger
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(22) },
                    label = { Text("Nome do Painel (máx. 22)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = AutoBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Conta-giros + Velocímetro",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Switch(
                        checked = showTach,
                        onCheckedChange = { showTach = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AutoBackground,
                            checkedTrackColor = CyanAccent
                        )
                    )
                }

                if (showTach) {
                    Text(
                        text = "Estilo do Mostrador Principal:",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    ClusterStyle.entries.forEach { style ->
                        val isSelected = clusterStyle == style
                        FilterChip(
                            selected = isSelected,
                            onClick = { clusterStyle = style },
                            label = { Text(style.label, fontSize = 13.sp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        )
                    }
                }

                Text(
                    text = "Displays deste Painel (mínimo 1):",
                    color = TextSecondary,
                    fontSize = 13.sp
                )

                DashboardMetric.entries.forEach { metric ->
                    val checked = selectedMetrics.contains(metric)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                if (checked) selectedMetrics.remove(metric)
                                else selectedMetrics.add(metric)
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = EmeraldPrimary,
                                uncheckedColor = TextSecondary
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${metric.label} (${metric.unit})",
                            color = TextPrimary,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedMetrics.isNotEmpty(),
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.ifBlank { "Painel" },
                            showTachometerCluster = showTach,
                            clusterStyle = clusterStyle,
                            metrics = selectedMetrics.toList()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Salvar", color = AutoBackground, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}
