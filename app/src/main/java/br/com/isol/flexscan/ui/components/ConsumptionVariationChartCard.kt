package br.com.isol.flexscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.isol.flexscan.domain.model.ConsumptionSample
import br.com.isol.flexscan.ui.theme.AmberAlert
import br.com.isol.flexscan.ui.theme.AutoBackground
import br.com.isol.flexscan.ui.theme.AutoBorder
import br.com.isol.flexscan.ui.theme.AutoSurface
import br.com.isol.flexscan.ui.theme.AutoSurfaceElevated
import br.com.isol.flexscan.ui.theme.CyanAccent
import br.com.isol.flexscan.ui.theme.EmeraldPrimary
import br.com.isol.flexscan.ui.theme.PtBrFormat
import br.com.isol.flexscan.ui.theme.RedDanger
import br.com.isol.flexscan.ui.theme.TextPrimary
import br.com.isol.flexscan.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun ConsumptionVariationChartCard(
    samples: List<ConsumptionSample>,
    tripAvgKmL: Float,
    title: String = "Variação na viagem (km/L)",
    modifier: Modifier = Modifier
) {
    var selectedIdx by remember(samples.size) { mutableStateOf<Int?>(null) }

    val minSample = remember(samples) { samples.minByOrNull { it.kmPerLiter } }
    val maxSample = remember(samples) { samples.maxByOrNull { it.kmPerLiter } }
    val avgDisplay = if (tripAvgKmL > 0f) tripAvgKmL else samples.map { it.kmPerLiter }.average().toFloat()

    val desc = if (samples.isEmpty()) {
        "$title: aguardando amostras em movimento"
    } else {
        "$title: média ${PtBrFormat.decimal(avgDisplay, 1)} km/L, melhor ${PtBrFormat.decimal(maxSample?.kmPerLiter ?: 0f, 1)}, pior ${PtBrFormat.decimal(minSample?.kmPerLiter ?: 0f, 1)}"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = AutoSurface),
        border = BorderStroke(1.dp, AutoBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = desc }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(
                    text = "Escala 0–${PtBrFormat.decimal(maxOf(maxSample?.kmPerLiter ?: 16f, avgDisplay, 14f) + 2f, 0)}",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (samples.isEmpty()) {
                Text(
                    text = "Dirija acima de 5 km/h para registrar a curva de variação em km/L.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            } else {
                val maxVal = (maxOf(maxSample?.kmPerLiter ?: 0f, avgDisplay, 14f) + 2f)
                val borderCol = AutoBorder
                val emeraldCol = EmeraldPrimary
                val cyanCol = CyanAccent
                val redCol = RedDanger
                val amberCol = AmberAlert
                val bgCol = AutoBackground

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Rótulos honestos do eixo Y (começando em 0)
                    Column(
                        modifier = Modifier
                            .height(140.dp)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(PtBrFormat.decimal(maxVal, 0), color = TextSecondary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                        Text(PtBrFormat.decimal(maxVal / 2f, 0), color = TextSecondary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                        Text("0", color = TextSecondary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    }

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(140.dp)
                            .pointerInput(samples) {
                                detectTapGestures { offset ->
                                    if (samples.isNotEmpty()) {
                                        val stepX = if (samples.size > 1) size.width.toFloat() / (samples.size - 1) else size.width.toFloat()
                                        var bestIdx = 0
                                        var bestDist = Float.MAX_VALUE
                                        samples.indices.forEach { idx ->
                                            val x = if (samples.size > 1) idx * stepX else size.width / 2f
                                            val d = abs(offset.x - x)
                                            if (d < bestDist) {
                                                bestDist = d
                                                bestIdx = idx
                                            }
                                        }
                                        selectedIdx = bestIdx
                                    }
                                }
                            }
                    ) {
                        val stepX = if (samples.size > 1) size.width / (samples.size - 1) else size.width

                        // Grades horizontais (0, 50%, 100%)
                        for (g in 0..2) {
                            val gy = size.height * (g / 2f)
                            drawLine(
                                color = borderCol,
                                start = Offset(0f, gy),
                                end = Offset(size.width, gy),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        // Linha de referência da média da viagem
                        if (avgDisplay > 0f) {
                            val avgNorm = (avgDisplay / maxVal).coerceIn(0f, 1f)
                            val avgY = size.height - (avgNorm * size.height)
                            drawLine(
                                color = amberCol,
                                start = Offset(0f, avgY),
                                end = Offset(size.width, avgY),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                        }

                        val coords = samples.mapIndexed { idx, s ->
                            val x = if (samples.size > 1) idx * stepX else size.width / 2f
                            val normY = (s.kmPerLiter / maxVal).coerceIn(0f, 1f)
                            val y = size.height - (normY * size.height)
                            Offset(x, y)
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
                                        cyanCol.copy(alpha = 0.25f),
                                        cyanCol.copy(alpha = 0.0f)
                                    )
                                )
                            )
                            drawPath(
                                path = linePath,
                                color = cyanCol,
                                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        // Destaca mínimo e máximo
                        val minIdx = samples.indexOfFirst { it === minSample }
                        val maxIdx = samples.indexOfFirst { it === maxSample }
                        if (minIdx >= 0) {
                            drawCircle(color = redCol, radius = 5.dp.toPx(), center = coords[minIdx])
                            drawCircle(color = bgCol, radius = 2.dp.toPx(), center = coords[minIdx])
                        }
                        if (maxIdx >= 0) {
                            drawCircle(color = emeraldCol, radius = 5.dp.toPx(), center = coords[maxIdx])
                            drawCircle(color = bgCol, radius = 2.dp.toPx(), center = coords[maxIdx])
                        }

                        // Ponto tocado pelo usuário
                        selectedIdx?.let { idx ->
                            if (idx in coords.indices) {
                                val pt = coords[idx]
                                drawLine(
                                    color = cyanCol.copy(alpha = 0.6f),
                                    start = Offset(pt.x, 0f),
                                    end = Offset(pt.x, size.height),
                                    strokeWidth = 1.5.dp.toPx()
                                )
                                drawCircle(color = Color.White, radius = 6.dp.toPx(), center = pt)
                                drawCircle(color = cyanCol, radius = 4.dp.toPx(), center = pt)
                            }
                        }
                    }
                }

                // Tooltip do ponto selecionado
                val picked = selectedIdx?.let { samples.getOrNull(it) }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = AutoSurfaceElevated,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val infoText = if (picked != null) {
                        val timeStr = SimpleDateFormat("HH:mm:ss", Locale("pt", "BR"))
                            .format(Date(picked.timestampMs))
                        "Ponto: ${PtBrFormat.decimal(picked.kmPerLiter, 1)} km/L • ${picked.speedKmh} km/h • $timeStr"
                    } else {
                        "Toque no gráfico para ver km/L, velocidade e horário"
                    }
                    Text(
                        text = infoText,
                        color = if (picked != null) CyanAccent else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (picked != null) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Resumo abaixo do gráfico: Média, Melhor trecho e Pior trecho
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VariationStatPill(
                        modifier = Modifier.weight(1f),
                        label = "Média",
                        value = "${PtBrFormat.decimal(avgDisplay, 1)} km/L",
                        color = AmberAlert
                    )
                    VariationStatPill(
                        modifier = Modifier.weight(1f),
                        label = "Melhor",
                        value = "${PtBrFormat.decimal(maxSample?.kmPerLiter ?: 0f, 1)} km/L",
                        color = EmeraldPrimary
                    )
                    VariationStatPill(
                        modifier = Modifier.weight(1f),
                        label = "Pior",
                        value = "${PtBrFormat.decimal(minSample?.kmPerLiter ?: 0f, 1)} km/L",
                        color = RedDanger
                    )
                }
            }
        }
    }
}

@Composable
private fun VariationStatPill(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    color: Color
) {
    Surface(
        modifier = modifier,
        color = AutoSurfaceElevated,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(text = label, color = TextSecondary, fontSize = 12.sp)
            Text(
                text = value,
                color = color,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

