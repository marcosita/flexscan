package br.com.isol.flexscan.domain.model

enum class DashboardMetric(
    val label: String,
    val unit: String,
    val isHighPriority: Boolean
) {
    COOLANT_TEMP("Arrefecimento", "°C", isHighPriority = false),
    INSTANT_CONSUMPTION("Consumo Inst.", "km/L", isHighPriority = true),
    TRIP_AVERAGE("Média Viagem", "km/L", isHighPriority = true),
    ENGINE_LOAD("Carga Motor", "%", isHighPriority = true),
    MAP_PRESSURE("Coletor (MAP)", "bar", isHighPriority = true),
    THROTTLE_TPS("Borboleta (TPS)", "%", isHighPriority = true),
    INTAKE_TEMP("Temp. Admissão", "°C", isHighPriority = false),
    BATTERY_VOLTAGE("Bateria", "V", isHighPriority = false),
    FUEL_LEVEL("Combustível", "%", isHighPriority = false)
}

enum class ClusterStyle(val label: String) {
    DUAL_SIDE_BY_SIDE("Lado a Lado (RPM + Velocidade)"),
    UNIFIED_RPM_SPEED_CENTER("Integrado (Velocidade no Centro do RPM)")
}

data class DashboardTemplate(
    val id: String,
    val name: String,
    val showTachometerCluster: Boolean = true,
    val clusterStyle: ClusterStyle = ClusterStyle.DUAL_SIDE_BY_SIDE,
    val metrics: List<DashboardMetric>
) {
    companion object {
        fun defaults(): List<DashboardTemplate> = listOf(
            DashboardTemplate(
                id = "painel_1",
                name = "Painel 1 • Direção",
                showTachometerCluster = true,
                clusterStyle = ClusterStyle.DUAL_SIDE_BY_SIDE,
                metrics = listOf(
                    DashboardMetric.INSTANT_CONSUMPTION,
                    DashboardMetric.COOLANT_TEMP,
                    DashboardMetric.BATTERY_VOLTAGE
                )
            ),
            DashboardTemplate(
                id = "painel_integrado",
                name = "Integrado • Centro",
                showTachometerCluster = true,
                clusterStyle = ClusterStyle.UNIFIED_RPM_SPEED_CENTER,
                metrics = listOf(
                    DashboardMetric.COOLANT_TEMP,
                    DashboardMetric.INSTANT_CONSUMPTION,
                    DashboardMetric.BATTERY_VOLTAGE,
                    DashboardMetric.ENGINE_LOAD
                )
            ),
            DashboardTemplate(
                id = "painel_2",
                name = "Painel 2 • Economia",
                showTachometerCluster = true,
                metrics = listOf(
                    DashboardMetric.INSTANT_CONSUMPTION,
                    DashboardMetric.TRIP_AVERAGE,
                    DashboardMetric.ENGINE_LOAD,
                    DashboardMetric.COOLANT_TEMP
                )
            ),
            DashboardTemplate(
                id = "painel_3",
                name = "Painel 3 • Técnico",
                showTachometerCluster = true,
                metrics = listOf(
                    DashboardMetric.INSTANT_CONSUMPTION,
                    DashboardMetric.MAP_PRESSURE,
                    DashboardMetric.THROTTLE_TPS,
                    DashboardMetric.INTAKE_TEMP,
                    DashboardMetric.ENGINE_LOAD,
                    DashboardMetric.COOLANT_TEMP,
                    DashboardMetric.BATTERY_VOLTAGE
                )
            )
        )
    }
}

