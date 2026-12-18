package br.com.isol.flexscan.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val timestampMs: Long,
    val distanceKm: Double,
    val durationSeconds: Long,
    val avgSpeedKmh: Double,
    val maxSpeedKmh: Int,
    val maxRpm: Int,
    val avgConsumptionKmL: Double,
    val litersConsumed: Double,
    val totalCostBrl: Double,
    val fuelTypeLabel: String,
    val ecoScore: Int,
    val routeType: String, // "Urbano", "Rodovia", "Misto"
    val originName: String = "",
    val destinationName: String = "",
    val routePointsJson: String = "[]",
    val consumptionSamplesJson: String = "[]"
)

