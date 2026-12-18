package br.com.isol.flexscan.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.isol.flexscan.domain.model.DtcInfo
import br.com.isol.flexscan.domain.model.DtcSeverity
import br.com.isol.flexscan.ui.components.ConnectionBanner
import br.com.isol.flexscan.ui.components.DiagnosticStateCard
import br.com.isol.flexscan.ui.components.PrimaryButton
import br.com.isol.flexscan.ui.theme.FlexScanTheme
import br.com.isol.flexscan.ui.viewmodel.ConnectionUiState
import br.com.isol.flexscan.ui.viewmodel.DiagnosticStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DiagnosticsScreen(
    dtcs: List<DtcInfo>,
    diagnosticStatus: DiagnosticStatus,
    connectionUiState: ConnectionUiState,
    bannerText: String,
    isScanning: Boolean,
    isConnected: Boolean,
    isDriving: Boolean,
    lastScanTimestamp: Long?,
    onClickConnectionBar: () -> Unit,
    onRunScan: () -> Unit
) {
    val colors = FlexScanTheme.colors
    val context = LocalContext.current

    val subtitle = when {
        isDriving -> "Pare o veículo para ler os códigos com segurança."
        !isConnected && diagnosticStatus == DiagnosticStatus.NOT_VERIFIED -> "Conecte o adaptador e leia os códigos com o carro parado."
        lastScanTimestamp != null -> {
            val fmt = SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR"))
            "Última leitura válida: ${fmt.format(Date(lastScanTimestamp))}"
        }
        else -> "Leia os códigos com o carro parado."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Diagnóstico",
            color = colors.textPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold
        )

        ConnectionBanner(
            uiState = connectionUiState,
            label = bannerText,
            onClick = onClickConnectionBar
        )

        Spacer(modifier = Modifier.height(8.dp))

        DiagnosticStateCard(
            status = diagnosticStatus,
            codeCount = dtcs.size,
            subtitle = subtitle
        )

        PrimaryButton(
            text = when {
                isScanning -> "Verificando…"
                !isConnected -> "Conecte o adaptador para ler"
                isDriving -> "Pare o veículo para ler"
                else -> "Ler códigos"
            },
            enabled = isConnected && !isScanning && !isDriving,
            onClick = onRunScan
        )

        if (dtcs.isNotEmpty() && (diagnosticStatus == DiagnosticStatus.CODES_FOUND || lastScanTimestamp != null)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (lastScanTimestamp != null && diagnosticStatus == DiagnosticStatus.NOT_VERIFIED) {
                        "Leitura histórica (${dtcs.size})"
                    } else {
                        "Códigos encontrados (${dtcs.size})"
                    },
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                OutlinedButton(
                    onClick = {
                        val report = buildString {
                            appendLine("Relatório de Falhas FlexScan OBD2")
                            dtcs.forEach { d ->
                                val sev = if (d.severity == DtcSeverity.ACTIVE) "Ativo" else "Pendente"
                                appendLine("• ${d.code} ($sev): ${d.title}")
                                appendLine("  Causa provável: ${d.probableCause}")
                            }
                        }
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, report)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Compartilhar relatório"))
                    },
                    border = BorderStroke(1.dp, colors.info),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Compartilhar códigos",
                        tint = colors.info,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Enviar", color = colors.info, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            dtcs.forEach { dtc ->
                DtcExpandableCard(dtc = dtc)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun DtcExpandableCard(dtc: DtcInfo) {
    val colors = FlexScanTheme.colors
    var expanded by remember { mutableStateOf(dtc.severity == DtcSeverity.ACTIVE) }
    val severityColor = if (dtc.severity == DtcSeverity.ACTIVE) colors.critical else colors.warning

    Card(
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.border),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { stateDescription = if (expanded) "Expandido" else "Recolhido" }
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = severityColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = dtc.code,
                            color = severityColor,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = dtc.title,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = if (dtc.severity == DtcSeverity.ACTIVE) "Código ativo" else "Código pendente",
                            color = severityColor,
                            fontSize = 14.sp
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Recolher detalhes" else "Expandir detalhes",
                    tint = colors.textSecondary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceRaised)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Descrição: ${dtc.description}",
                        color = colors.textPrimary,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Causa provável: ${dtc.probableCause}",
                        color = colors.textSecondary,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
