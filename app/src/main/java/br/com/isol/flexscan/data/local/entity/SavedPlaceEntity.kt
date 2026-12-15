package br.com.isol.flexscan.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_places")
data class SavedPlaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String, // "HOME", "WORK", "OTHER"
    val addressText: String,
    val latitude: Double,
    val longitude: Double,
    val createdAtMs: Long = System.currentTimeMillis()
)

