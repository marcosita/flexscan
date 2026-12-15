package br.com.isol.flexscan.data.local

import android.content.Context
import br.com.isol.flexscan.domain.model.ClusterStyle
import br.com.isol.flexscan.domain.model.ConsumptionCalcMode
import br.com.isol.flexscan.domain.model.DashboardMetric
import br.com.isol.flexscan.domain.model.DashboardTemplate
import br.com.isol.flexscan.domain.model.FuelType
import br.com.isol.flexscan.domain.model.PollingRate
import br.com.isol.flexscan.domain.model.VehicleProfile
import br.com.isol.flexscan.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class VehiclePreferences(context: Context) {
    private val prefs = context.getSharedPreferences("flexscan_vehicle_prefs", Context.MODE_PRIVATE)

    private val _profile = MutableStateFlow(loadProfile())
    val profile: StateFlow<VehicleProfile> = _profile.asStateFlow()

    private val _templates = MutableStateFlow(loadTemplates())
    val templates: StateFlow<List<DashboardTemplate>> = _templates.asStateFlow()

    private val _activeTemplateId = MutableStateFlow(
        prefs.getString(KEY_ACTIVE_TEMPLATE, DashboardTemplate.defaults().first().id)
            ?: DashboardTemplate.defaults().first().id
    )
    val activeTemplateId: StateFlow<String> = _activeTemplateId.asStateFlow()

    private val _themeMode = MutableStateFlow(
        runCatching {
            AppThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, AppThemeMode.DARK.name) ?: "")
        }.getOrDefault(AppThemeMode.DARK)
    )
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    private fun loadProfile(): VehicleProfile {
        val prefsVersion = prefs.getInt(KEY_PREFS_VERSION, 1)
        if (prefsVersion < CURRENT_PREFS_VERSION) {
            // Atualiza padrão para VW Gol G4 1.0 Flex com Etanol a R$ 4,19
            prefs.edit()
                .putString(KEY_MODEL_NAME, "VW Gol G4 1.0 Flex (2011/2012)")
                .putFloat(KEY_DISPLACEMENT, 1.0f)
                .putFloat(KEY_VE_PCT, 82.0f)
                .putString(KEY_FUEL_TYPE, FuelType.ETHANOL.name)
                .putFloat(KEY_FLEX_RATIO, 1.0f)
                .putFloat(KEY_FUEL_PRICE, 4.19f)
                .putInt(KEY_PREFS_VERSION, CURRENT_PREFS_VERSION)
                .apply()
        }

        val fuelName = prefs.getString(KEY_FUEL_TYPE, FuelType.ETHANOL.name)
        val calcModeName = prefs.getString(KEY_CALC_MODE, ConsumptionCalcMode.MAP_SPEED_DENSITY.name)
        val pollingName = prefs.getString(KEY_POLLING_RATE, PollingRate.FAST_10HZ.name)

        return VehicleProfile(
            modelName = prefs.getString(KEY_MODEL_NAME, "VW Gol G4 1.0 Flex (2011/2012)")
                ?: "VW Gol G4 1.0 Flex (2011/2012)",
            displacementLiters = prefs.getFloat(KEY_DISPLACEMENT, 1.0f).toDouble(),
            volumetricEfficiencyPct = prefs.getFloat(KEY_VE_PCT, 82.0f).toDouble(),
            fuelType = runCatching { FuelType.valueOf(fuelName ?: "") }
                .getOrDefault(FuelType.ETHANOL),
            flexEthanolRatio = prefs.getFloat(KEY_FLEX_RATIO, 1.0f).toDouble(),
            fuelPricePerLiter = prefs.getFloat(KEY_FUEL_PRICE, 4.19f).toDouble(),
            consumptionCalcMode = runCatching { ConsumptionCalcMode.valueOf(calcModeName ?: "") }
                .getOrDefault(ConsumptionCalcMode.MAP_SPEED_DENSITY),
            pollingRate = runCatching { PollingRate.valueOf(pollingName ?: "") }
                .getOrDefault(PollingRate.FAST_10HZ),
            selectedAdapterAddress = prefs.getString(KEY_ADAPTER_ADDR, null),
            selectedAdapterName = prefs.getString(KEY_ADAPTER_NAME, null)
        )
    }

    fun updateProfile(profile: VehicleProfile) {
        prefs.edit()
            .putString(KEY_MODEL_NAME, profile.modelName)
            .putFloat(KEY_DISPLACEMENT, profile.displacementLiters.toFloat())
            .putFloat(KEY_VE_PCT, profile.volumetricEfficiencyPct.toFloat())
            .putString(KEY_FUEL_TYPE, profile.fuelType.name)
            .putFloat(KEY_FLEX_RATIO, profile.flexEthanolRatio.toFloat())
            .putFloat(KEY_FUEL_PRICE, profile.fuelPricePerLiter.toFloat())
            .putString(KEY_CALC_MODE, profile.consumptionCalcMode.name)
            .putString(KEY_POLLING_RATE, profile.pollingRate.name)
            .putString(KEY_ADAPTER_ADDR, profile.selectedAdapterAddress)
            .putString(KEY_ADAPTER_NAME, profile.selectedAdapterName)
            .apply()
        _profile.value = profile
    }

    private fun loadTemplates(): List<DashboardTemplate> {
        val raw = prefs.getString(KEY_TEMPLATES_JSON, null) ?: return DashboardTemplate.defaults()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<DashboardTemplate>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val metricsArr = obj.getJSONArray("metrics")
                val metrics = mutableListOf<DashboardMetric>()
                for (j in 0 until metricsArr.length()) {
                    runCatching { DashboardMetric.valueOf(metricsArr.getString(j)) }
                        .getOrNull()?.let { metrics.add(it) }
                }
                list.add(
                    DashboardTemplate(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        showTachometerCluster = obj.optBoolean("showTachometerCluster", true),
                        clusterStyle = runCatching {
                            ClusterStyle.valueOf(obj.optString("clusterStyle", ClusterStyle.DUAL_SIDE_BY_SIDE.name))
                        }.getOrDefault(ClusterStyle.DUAL_SIDE_BY_SIDE),
                        metrics = metrics
                    )
                )
            }
            val integratedDefault = DashboardTemplate.defaults().firstOrNull { it.id == "painel_integrado" }
            if (integratedDefault != null && list.none { it.id == "painel_integrado" }) {
                list.add(1.coerceAtMost(list.size), integratedDefault)
            }
            list.ifEmpty { DashboardTemplate.defaults() }
        }.getOrElse { DashboardTemplate.defaults() }
    }

    fun setActiveTemplate(id: String) {
        prefs.edit().putString(KEY_ACTIVE_TEMPLATE, id).apply()
        _activeTemplateId.value = id
    }

    fun saveTemplates(list: List<DashboardTemplate>) {
        val arr = JSONArray()
        list.forEach { tpl ->
            val obj = JSONObject().apply {
                put("id", tpl.id)
                put("name", tpl.name)
                put("showTachometerCluster", tpl.showTachometerCluster)
                put("clusterStyle", tpl.clusterStyle.name)
                put("metrics", JSONArray(tpl.metrics.map { it.name }))
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_TEMPLATES_JSON, arr.toString()).apply()
        _templates.value = list
    }

    companion object {
        private const val CURRENT_PREFS_VERSION = 2
        private const val KEY_PREFS_VERSION = "prefs_version"
        private const val KEY_TEMPLATES_JSON = "dashboard_templates_json"
        private const val KEY_ACTIVE_TEMPLATE = "active_dashboard_template"
        private const val KEY_MODEL_NAME = "model_name"
        private const val KEY_DISPLACEMENT = "displacement_liters"
        private const val KEY_VE_PCT = "volumetric_efficiency_pct"
        private const val KEY_FUEL_TYPE = "fuel_type"
        private const val KEY_FLEX_RATIO = "flex_ethanol_ratio"
        private const val KEY_FUEL_PRICE = "fuel_price_per_liter"
        private const val KEY_CALC_MODE = "consumption_calc_mode"
        private const val KEY_POLLING_RATE = "polling_rate"
        private const val KEY_ADAPTER_ADDR = "adapter_address"
        private const val KEY_ADAPTER_NAME = "adapter_name"
        private const val KEY_THEME_MODE = "app_theme_mode"
    }
}

