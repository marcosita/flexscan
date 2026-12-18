package br.com.isol.flexscan.ui.viewmodel

import br.com.isol.flexscan.domain.model.ConnectionState
import br.com.isol.flexscan.domain.model.ConnectionStatus
import br.com.isol.flexscan.domain.model.TelemetryData
import br.com.isol.flexscan.ui.theme.PtBrFormat

enum class ConnectionUiState {
    DISCONNECTED,
    CONNECTING,
    INITIALIZING,
    RECONNECTING,
    CONNECTED_WAITING,
    CONNECTED_READING,
    ERROR,
    DEMO
}

sealed interface SensorReading<out T> {
    data object Unavailable : SensorReading<Nothing>
    data object Waiting : SensorReading<Nothing>
    data class Value<T>(val value: T) : SensorReading<T>
}

enum class DiagnosticStatus {
    NOT_VERIFIED,
    SCANNING,
    NO_CODES_FOUND,
    CODES_FOUND,
    INCOMPLETE,
    FAILED
}

data class DashboardPresentation(
    val connectionUiState: ConnectionUiState,
    val bannerText: String,
    val speedText: String,
    val rpmText: String,
    val consumptionLabel: String,
    val consumptionValueText: String,
    val hasLiveReading: Boolean,
    val isDemo: Boolean
)

object TelemetryPresentationMapper {

    fun mapConnectionUiState(
        status: ConnectionStatus,
        telemetry: TelemetryData,
        hasConfiguredAdapter: Boolean
    ): ConnectionUiState {
        return when (status.state) {
            ConnectionState.SIMULATOR -> ConnectionUiState.DEMO
            ConnectionState.CONNECTING -> ConnectionUiState.CONNECTING
            ConnectionState.INITIALIZING -> ConnectionUiState.INITIALIZING
            ConnectionState.ERROR -> if (hasConfiguredAdapter) ConnectionUiState.RECONNECTING else ConnectionUiState.ERROR
            ConnectionState.DISCONNECTED -> {
                if (status.statusMessage.contains("Veículo desligado", ignoreCase = true) ||
                    status.statusMessage.contains("Aguardando", ignoreCase = true)
                ) {
                    ConnectionUiState.RECONNECTING
                } else {
                    ConnectionUiState.DISCONNECTED
                }
            }
            ConnectionState.CONNECTED -> {
                if (status.statusMessage.contains("Aguardando ignição", ignoreCase = true) ||
                    telemetry.rpm <= 0
                ) {
                    ConnectionUiState.CONNECTED_WAITING
                } else {
                    ConnectionUiState.CONNECTED_READING
                }
            }
        }
    }

    fun mapDashboard(
        status: ConnectionStatus,
        telemetry: TelemetryData,
        hasConfiguredAdapter: Boolean
    ): DashboardPresentation {
        val uiState = mapConnectionUiState(status, telemetry, hasConfiguredAdapter)
        val hasLive = uiState == ConnectionUiState.CONNECTED_READING || uiState == ConnectionUiState.DEMO

        val bannerText = when (uiState) {
            ConnectionUiState.CONNECTED_READING,
            ConnectionUiState.CONNECTED_WAITING -> "Conectado ao ELM327"
            ConnectionUiState.DEMO -> "Demonstração"
            ConnectionUiState.RECONNECTING -> "Reconectando…"
            ConnectionUiState.CONNECTING -> "Conectando…"
            ConnectionUiState.INITIALIZING -> "Inicializando…"
            ConnectionUiState.ERROR -> "Erro de conexão"
            ConnectionUiState.DISCONNECTED -> "Desconectado"
        }

        val speedText = if (hasLive) "${telemetry.speedKmh}" else "—"
        val rpmText = if (hasLive) "${formatIntPtBr(telemetry.rpm)} RPM" else "— RPM"

        val (consLabel, consValue) = when {
            !hasLive -> "Consumo instantâneo" to "— km/L"
            telemetry.speedKmh > 5 && telemetry.instantConsumptionKmL > 0f ->
                "Consumo instantâneo" to "${PtBrFormat.decimal(telemetry.instantConsumptionKmL, 1)} km/L"
            telemetry.rpm > 0 ->
                "Consumo em marcha lenta" to "${PtBrFormat.decimal(telemetry.instantLitersPerHour, 2)} L/h"
            else -> "Consumo instantâneo" to "— km/L"
        }

        return DashboardPresentation(
            connectionUiState = uiState,
            bannerText = bannerText,
            speedText = speedText,
            rpmText = rpmText,
            consumptionLabel = consLabel,
            consumptionValueText = consValue,
            hasLiveReading = hasLive,
            isDemo = uiState == ConnectionUiState.DEMO
        )
    }

    private fun formatIntPtBr(value: Int): String {
        return String.format(java.util.Locale("pt", "BR"), "%,d", value)
    }
}

