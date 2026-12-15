package br.com.isol.flexscan.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import br.com.isol.flexscan.ui.theme.AmberAlert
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
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DashboardScreen(
    telemetry: TelemetryData,
    connectionStatus: ConnectionStatus,
    vehicleProfile: VehicleProfile,
    templates: List<DashboardTemplate>,
    activeTemplate: DashboardTemplate,
    onSelectTemplate: (String) -> Unit,
    onSaveTemplate: (DashboardTemplate) -> Unit,
    onDeleteTemplate: (String) -> Unit
) {
    var editingTemplate by remember { mutableStateOf<DashboardTemplate?>(null) }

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

    val scrollModifier = if (activeTemplate.metrics.size > 4) {
        Modifier.verticalScroll(rememberScrollState())
    } else {
        Modifier
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AutoBackground)
            .then(scrollModifier)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Barra Superior Compacta (1 linha: Status + Latência + Bateria)
        CompactConnectionBar(
            connectionStatus = connectionStatus,
            vehicleName = vehicleProfile.modelName
        )

        // Seletor de Templates de Painel + Botão Editar / Novo
        TemplateSelectorRow(
            templates = templates,
            activeTemplateId = activeTemplate.id,
            onSelectTemplate = onSelectTemplate,
            onEditActive = { editingTemplate = activeTemplate },
            onCreateNew = {
                editingTemplate = DashboardTemplate(
                    id = "custom_${System.currentTimeMillis()}",
                    name = "Meu Painel ${templates.size + 1}",
                    showTachometerCluster = true,
                    metrics = listOf(
                        DashboardMetric.COOLANT_TEMP,
                        DashboardMetric.INSTANT_CONSUMPTION,
                        DashboardMetric.BATTERY_VOLTAGE
                    )
                )
            }
        )

        // Conta-giros Circular + Velocímetro Digital (opcional por template)
        if (activeTemplate.showTachometerCluster) {
            TachometerClusterCard(
                telemetry = telemetry,
                clusterStyle = activeTemplate.clusterStyle,
                compact = activeTemplate.metrics.size > 2
            )
        }

        // Grade dinâmica de displays configurados no template ativo
        val metricRows = activeTemplate.metrics.chunked(2)
        metricRows.forEach { rowMetrics ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowMetrics.forEach { metric ->
                    MetricDisplayCard(
                        modifier = Modifier.weight(1f),
                        metric = metric,
                        telemetry = telemetry
                    )
                }
                if (rowMetrics.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CompactConnectionBar(
    connectionStatus: ConnectionStatus,
    vehicleName: String
) {
    val dotColor by animateColorAsState(
        targetValue = when (connectionStatus.state) {
            ConnectionState.CONNECTED -> EmeraldPrimary
            ConnectionState.SIMULATOR -> CyanAccent
            ConnectionState.CONNECTING, ConnectionState.INITIALIZING -> AmberAlert
            ConnectionState.ERROR -> RedDanger
            ConnectionState.DISCONNECTED -> TextMuted
        },
        label = "dotColor"
    )

    Surface(
        color = AutoSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AutoBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (connectionStatus.state == ConnectionState.CONNECTED) {
                        "${connectionStatus.deviceName} • ${connectionStatus.latencyMs}ms"
                    } else {
                        "${connectionStatus.statusMessage} • $vehicleName"
                    },
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.BatteryChargingFull,
                    contentDescription = "Tensão da Bateria",
                    tint = if (connectionStatus.batteryVoltage in 1f..11.8f) RedDanger else EmeraldPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = String.format(Locale.getDefault(), "%.1fV", connectionStatus.batteryVoltage),
                    color = if (connectionStatus.batteryVoltage in 1f..11.8f) RedDanger else EmeraldPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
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
            IconButton(onClick = onEditActive, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Editar Template",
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
            IconButton(onClick = onCreateNew, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Novo Template",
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
    clusterStyle: ClusterStyle,
    compact: Boolean
) {
    val animatedRpm by animateFloatAsState(
        targetValue = telemetry.rpm.toFloat().coerceIn(0f, 8000f),
        animationSpec = tween(durationMillis = 120),
        label = "rpmAnim"
    )
    val gaugeSize = if (clusterStyle == ClusterStyle.DUAL_SIDE_BY_SIDE) {
        if (compact) 156.dp else 176.dp
    } else {
        if (compact) 216.dp else 252.dp
    }

    val instantConsumptionText = when {
        telemetry.rpm <= 0 -> "— km/L"
        telemetry.speedKmh <= 3 -> String.format(Locale("pt", "BR"), "%.2f L/h", telemetry.instantLitersPerHour)
        else -> String.format(Locale("pt", "BR"), "%.1f km/L", telemetry.instantConsumptionKmL)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = AutoSurface),
        border = BorderStroke(1.dp, AutoBorder),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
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
                            text = "${telemetry.rpm}",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = if (telemetry.rpm >= 6500) RedDanger else CyanAccent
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
                        text = "${telemetry.speedKmh}",
                        fontSize = if (compact) 46.sp else 54.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        color = TextPrimary
                    )
                    Text(
                        text = "km/h",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    GearAndEcoRow(telemetry = telemetry)
                    Text(
                        text = "Consumo: $instantConsumptionText",
                        color = EmeraldPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "TPS ${telemetry.throttlePct.toInt()}%",
                        color = TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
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
                            text = "${telemetry.rpm} RPM",
                            color = if (telemetry.rpm >= 6500) RedDanger else CyanAccent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${telemetry.speedKmh}",
                            fontSize = if (compact) 48.sp else 58.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = TextPrimary
                        )
                        Text(
                            text = "km/h",
                            fontSize = 13.sp,
                            color = TextSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        GearAndEcoRow(telemetry = telemetry)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${telemetry.rpm} RPM",
                        color = if (telemetry.rpm >= 6500) RedDanger else CyanAccent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = instantConsumptionText,
                        color = EmeraldPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "TPS ${telemetry.throttlePct.toInt()}%",
                        color = TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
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

        Surface(
            color = if (telemetry.isEcoActive) EmeraldPrimary.copy(alpha = 0.2f)
            else AutoSurfaceElevated,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(
                1.dp,
                if (telemetry.isEcoActive) EmeraldPrimary else AutoBorder
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Eco,
                    contentDescription = null,
                    tint = if (telemetry.isEcoActive) EmeraldPrimary else TextMuted,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "ECO",
                    color = if (telemetry.isEcoActive) EmeraldPrimary else TextMuted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun MetricDisplayCard(
    modifier: Modifier = Modifier,
    metric: DashboardMetric,
    telemetry: TelemetryData
) {
    val isMoving = telemetry.speedKmh > 3
    val isIdle = telemetry.rpm in 650..1150 && telemetry.speedKmh <= 2
    val isWarm = telemetry.coolantTempC >= 70

    val render = when (metric) {
        DashboardMetric.COOLANT_TEMP -> {
            val overheat = telemetry.coolantTempC >= 103
            val coldThermostat = telemetry.coolantTempC in 1..69 && telemetry.rpm > 600
            MetricRender(
                value = "${telemetry.coolantTempC}",
                unit = "°C",
                progress = ((telemetry.coolantTempC - 20f) / 100f).coerceIn(0.02f, 1f),
                idealMin = (88f - 20f) / 100f,
                idealMax = (100f - 20f) / 100f,
                accent = when {
                    overheat -> RedDanger
                    coldThermostat -> AmberAlert
                    else -> EmeraldPrimary
                },
                reference = "Ideal: 88–100 °C",
                alertMessage = when {
                    overheat -> "Superaquecimento!"
                    coldThermostat -> "Abaixo (<70 °C)"
                    else -> null
                },
                isCritical = overheat,
                isWarning = coldThermostat
            )
        }
        DashboardMetric.INSTANT_CONSUMPTION -> {
            val valStr = if (isMoving) {
                String.format(Locale.getDefault(), "%.1f", telemetry.instantConsumptionKmL)
            } else {
                String.format(Locale.getDefault(), "%.2f", telemetry.instantLitersPerHour)
            }
            val u = if (isMoving) "km/L" else "L/h"
            MetricRender(
                value = valStr,
                unit = u,
                progress = if (isMoving) (telemetry.instantConsumptionKmL / 20f).coerceIn(0.02f, 1f)
                else (telemetry.instantLitersPerHour / 4f).coerceIn(0.02f, 1f),
                idealMin = if (isMoving) 8f / 20f else 0.7f / 4f,
                idealMax = if (isMoving) 15f / 20f else 1.2f / 4f,
                accent = if (isMoving && telemetry.instantConsumptionKmL < 6.5f) AmberAlert else EmeraldPrimary,
                reference = if (isMoving) "Ideal: 8–15 km/L" else "Ideal: 0,7–1,2 L/h",
                alertMessage = null,
                isCritical = false,
                isWarning = false
            )
        }
        DashboardMetric.TRIP_AVERAGE -> MetricRender(
            value = String.format(Locale.getDefault(), "%.1f", telemetry.tripAverageKmL),
            unit = "km/L",
            progress = (telemetry.tripAverageKmL / 20f).coerceIn(0.02f, 1f),
            idealMin = 8f / 20f,
            idealMax = 15f / 20f,
            accent = EmeraldPrimary,
            reference = "Ideal: 8–15 km/L",
            alertMessage = null,
            isCritical = false,
            isWarning = false
        )
        DashboardMetric.ENGINE_LOAD -> {
            val highIdleLoad = isIdle && isWarm && telemetry.engineLoadPct > 35f
            MetricRender(
                value = "${telemetry.engineLoadPct.toInt()}",
                unit = "%",
                progress = (telemetry.engineLoadPct / 100f).coerceIn(0.02f, 1f),
                idealMin = 0.18f,
                idealMax = 0.65f,
                accent = if (highIdleLoad || telemetry.engineLoadPct > 85f) AmberAlert else CyanAccent,
                reference = "Lenta: 18–30%",
                alertMessage = if (highIdleLoad) "Carga alta na lenta" else null,
                isCritical = false,
                isWarning = highIdleLoad
            )
        }
        DashboardMetric.MAP_PRESSURE -> {
            val boost = telemetry.boostPressureBar
            val vacuumLeak = isIdle && isWarm && boost > -0.45f
            MetricRender(
                value = String.format(Locale.getDefault(), "%+.2f", boost),
                unit = "bar",
                progress = ((boost + 0.8f) / 1.2f).coerceIn(0.02f, 1f),
                idealMin = (-0.75f + 0.8f) / 1.2f,
                idealMax = (-0.50f + 0.8f) / 1.2f,
                accent = if (vacuumLeak) AmberAlert else CyanAccent,
                reference = "Lenta: -0,75 a -0,50",
                alertMessage = if (vacuumLeak) "Vácuo baixo" else null,
                isCritical = false,
                isWarning = vacuumLeak
            )
        }
        DashboardMetric.THROTTLE_TPS -> {
            val highIdleTps = isIdle && isWarm && telemetry.throttlePct > 20f
            MetricRender(
                value = "${telemetry.throttlePct.toInt()}",
                unit = "%",
                progress = (telemetry.throttlePct / 100f).coerceIn(0.02f, 1f),
                idealMin = 0.10f,
                idealMax = 0.45f,
                accent = if (highIdleTps) AmberAlert else CyanAccent,
                reference = "Lenta: 10–16%",
                alertMessage = if (highIdleTps) "TPS alto" else null,
                isCritical = false,
                isWarning = highIdleTps
            )
        }
        DashboardMetric.INTAKE_TEMP -> {
            val sensorFault = telemetry.rpm > 0 && (telemetry.intakeAirTempC <= -30 || telemetry.intakeAirTempC >= 85)
            MetricRender(
                value = "${telemetry.intakeAirTempC}",
                unit = "°C",
                progress = ((telemetry.intakeAirTempC + 10f) / 90f).coerceIn(0.02f, 1f),
                idealMin = (25f + 10f) / 90f,
                idealMax = (60f + 10f) / 90f,
                accent = if (sensorFault) RedDanger else AmberAlert,
                reference = "Ideal: 25–60 °C",
                alertMessage = if (sensorFault) "Sensor IAT fora!" else null,
                isCritical = sensorFault,
                isWarning = false
            )
        }
        DashboardMetric.BATTERY_VOLTAGE -> {
            val noCharge = telemetry.rpm > 600 && telemetry.batteryVoltage in 1f..13.1f
            val overCharge = telemetry.batteryVoltage > 14.8f
            val lowStatic = telemetry.rpm <= 600 && telemetry.batteryVoltage in 1f..11.8f
            val critical = noCharge || overCharge || lowStatic
            MetricRender(
                value = String.format(Locale.getDefault(), "%.1f", telemetry.batteryVoltage),
                unit = "V",
                progress = ((telemetry.batteryVoltage - 10f) / 5.5f).coerceIn(0.02f, 1f),
                idealMin = (13.6f - 10f) / 5.5f,
                idealMax = (14.4f - 10f) / 5.5f,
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
            val lowFuel = telemetry.fuelLevelPct in 1f..15f
            MetricRender(
                value = "${telemetry.fuelLevelPct.toInt()}",
                unit = "%",
                progress = (telemetry.fuelLevelPct / 100f).coerceIn(0.02f, 1f),
                idealMin = 0.15f,
                idealMax = 1.0f,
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
        modifier = modifier,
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
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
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
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = render.value,
                    color = TextPrimary,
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
            RangeGaugeBar(
                progress = render.progress,
                idealMin = render.idealMin,
                idealMax = render.idealMax,
                pointerColor = render.accent
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = render.alertMessage ?: render.reference,
                color = when {
                    render.isCritical -> RedDanger
                    render.isWarning -> AmberAlert
                    else -> TextSecondary
                },
                fontSize = 12.sp,
                fontWeight = if (render.alertMessage != null) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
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
    val selectedMetrics = remember { mutableStateListOf<DashboardMetric>().apply { addAll(initial.metrics) } }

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
                    fontSize = 17.sp
                )
                if (canDelete) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Excluir Template",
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
                    onValueChange = { name = it },
                    label = { Text("Nome do Template") },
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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Conta-giros + Velocímetro",
                        color = TextPrimary,
                        fontSize = 13.sp,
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
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    ClusterStyle.entries.forEach { style ->
                        val isSelected = clusterStyle == style
                        FilterChip(
                            selected = isSelected,
                            onClick = { clusterStyle = style },
                            label = { Text(style.label, fontSize = 12.sp) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Text(
                    text = "Displays deste Painel (apenas os marcados serão lidos no OBD2):",
                    color = TextSecondary,
                    fontSize = 12.sp
                )

                DashboardMetric.entries.forEach { metric ->
                    val checked = selectedMetrics.contains(metric)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                if (isChecked) {
                                    if (!selectedMetrics.contains(metric)) selectedMetrics.add(metric)
                                } else {
                                    selectedMetrics.remove(metric)
                                }
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = EmeraldPrimary,
                                uncheckedColor = TextSecondary
                            )
                        )
                        Text(
                            text = "${metric.label} (${metric.unit})",
                            color = TextPrimary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.ifBlank { "Painel Personalizado" },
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
