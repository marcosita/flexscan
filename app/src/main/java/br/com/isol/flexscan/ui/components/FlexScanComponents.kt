package br.com.isol.flexscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.isol.flexscan.ui.theme.AppThemeMode
import br.com.isol.flexscan.ui.theme.FlexScanTheme
import br.com.isol.flexscan.ui.viewmodel.ConnectionUiState
import br.com.isol.flexscan.ui.viewmodel.DiagnosticStatus

@Composable
fun ConnectionBanner(
    uiState: ConnectionUiState,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FlexScanTheme.colors
    val (bg, fg, isReconnecting) = when (uiState) {
        ConnectionUiState.CONNECTED_READING,
        ConnectionUiState.CONNECTED_WAITING -> Triple(colors.primary.copy(alpha = 0.22f), colors.primary, false)
        ConnectionUiState.DEMO -> Triple(colors.info.copy(alpha = 0.2f), colors.info, false)
        ConnectionUiState.RECONNECTING,
        ConnectionUiState.CONNECTING,
        ConnectionUiState.INITIALIZING -> Triple(colors.warning.copy(alpha = 0.22f), colors.warning, true)
        ConnectionUiState.ERROR -> Triple(colors.critical.copy(alpha = 0.22f), colors.critical, false)
        ConnectionUiState.DISCONNECTED -> Triple(colors.surfaceRaised, colors.textSecondary, false)
    }

    Surface(
        onClick = onClick,
        color = bg,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics { contentDescription = "Estado da conexão: $label" }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isReconnecting) {
                Icon(
                    imageVector = Icons.Rounded.Sync,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(fg)
                )
            }
            Text(
                text = label,
                color = fg,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MetricCard(
    modifier: Modifier = Modifier,
    title: String,
    content: @Composable () -> Unit
) {
    val colors = FlexScanTheme.colors
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.border),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
fun TelemetryValue(
    value: String,
    unit: String,
    isAvailable: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = FlexScanTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = value,
            color = if (isAvailable) colors.textPrimary else colors.textSecondary,
            style = MaterialTheme.typography.displayMedium
        )
        if (unit.isNotBlank()) {
            Text(
                text = unit,
                color = colors.textSecondary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val colors = FlexScanTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            disabledContainerColor = colors.disabledContainer,
            disabledContentColor = colors.disabledContent
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}

@Composable
fun ValidatedField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    errorText: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    val colors = FlexScanTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        label = { Text(label, fontSize = 14.sp) },
        isError = errorText != null,
        supportingText = if (errorText != null) {
            { Text(errorText, color = colors.critical, fontSize = 14.sp) }
        } else null,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.focus,
            unfocusedBorderColor = colors.border,
            errorBorderColor = colors.critical,
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            focusedLabelColor = colors.focus,
            unfocusedLabelColor = colors.textSecondary
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun DiagnosticStateCard(
    status: DiagnosticStatus,
    codeCount: Int,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = FlexScanTheme.colors
    val (icon, tint, headline) = when (status) {
        DiagnosticStatus.NOT_VERIFIED -> Triple(Icons.Rounded.Build, colors.info, "Ainda não verificado")
        DiagnosticStatus.SCANNING -> Triple(Icons.Rounded.Sync, colors.info, "Verificando…")
        DiagnosticStatus.NO_CODES_FOUND -> Triple(Icons.Rounded.CheckCircle, colors.success, "Nenhum código encontrado nesta leitura")
        DiagnosticStatus.CODES_FOUND -> Triple(
            Icons.Rounded.Warning,
            colors.critical,
            if (codeCount == 1) "1 código encontrado" else "$codeCount códigos encontrados"
        )
        DiagnosticStatus.INCOMPLETE -> Triple(Icons.Rounded.Warning, colors.warning, "Leitura incompleta")
        DiagnosticStatus.FAILED -> Triple(Icons.Rounded.ErrorOutline, colors.critical, "Não foi possível concluir")
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = colors.surfaceRaised,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.size(96.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (status == DiagnosticStatus.SCANNING) {
                    CircularProgressIndicator(color = tint, modifier = Modifier.size(40.dp))
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = headline,
                        tint = tint,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
        }
        Text(
            text = headline,
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = subtitle,
            color = colors.textSecondary,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
fun TripRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FlexScanTheme.colors
    Surface(
        onClick = onClick,
        color = colors.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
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
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = colors.textSecondary,
                    fontSize = 14.sp
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Abrir detalhes",
                tint = colors.textSecondary
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = FlexScanTheme.colors
    Card(
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.border),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = title, color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(text = message, color = colors.textSecondary, fontSize = 14.sp)
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onAction,
                    border = BorderStroke(1.dp, colors.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Bluetooth, contentDescription = null, tint = colors.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(actionLabel, color = colors.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ComponentsPreviewDark() {
    FlexScanTheme(themeMode = AppThemeMode.DARK) {
        Column(
            modifier = Modifier
                .background(FlexScanTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ConnectionBanner(ConnectionUiState.RECONNECTING, "Reconectando…", onClick = {})
            MetricCard(title = "Consumo instantâneo") {
                TelemetryValue(value = "—", unit = "km/L", isAvailable = false)
            }
            TripRow(title = "Casa → Trabalho", subtitle = "12,4 km • 13,4 km/L", onClick = {})
            PrimaryButton(text = "Ler códigos", onClick = {})
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ComponentsPreviewLight() {
    FlexScanTheme(themeMode = AppThemeMode.LIGHT) {
        Column(
            modifier = Modifier
                .background(FlexScanTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ConnectionBanner(ConnectionUiState.CONNECTED_READING, "Conectado ao ELM327", onClick = {})
            MetricCard(title = "Consumo instantâneo") {
                TelemetryValue(value = "13,4", unit = "km/L", isAvailable = true)
            }
            DiagnosticStateCard(
                status = DiagnosticStatus.NOT_VERIFIED,
                codeCount = 0,
                subtitle = "Leia os códigos com o carro parado."
            )
        }
    }
}

