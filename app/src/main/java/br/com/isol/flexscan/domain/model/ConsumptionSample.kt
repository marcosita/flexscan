package br.com.isol.flexscan.domain.model

import org.json.JSONArray
import org.json.JSONObject

data class ConsumptionSample(
    val kmPerLiter: Float,
    val speedKmh: Int,
    val timestampMs: Long = System.currentTimeMillis()
) {
    companion object {
        fun listToJson(samples: List<ConsumptionSample>): String {
            val arr = JSONArray()
            samples.forEach { s ->
                arr.put(
                    JSONObject().apply {
                        put("kml", s.kmPerLiter.toDouble())
                        put("spd", s.speedKmh)
                        put("ts", s.timestampMs)
                    }
                )
            }
            return arr.toString()
        }

        fun listFromJson(raw: String): List<ConsumptionSample> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                val list = ArrayList<ConsumptionSample>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(
                        ConsumptionSample(
                            kmPerLiter = obj.getDouble("kml").toFloat(),
                            speedKmh = obj.optInt("spd", 0),
                            timestampMs = obj.optLong("ts", 0L)
                        )
                    )
                }
                list
            }.getOrDefault(emptyList())
        }
    }
}

