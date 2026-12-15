package br.com.isol.flexscan.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dtc_records")
data class DtcEntity(
    @PrimaryKey val code: String,
    val title: String,
    val description: String,
    val probableCause: String,
    val severity: String, // "ACTIVE" ou "PENDING"
    val detectedAtMs: Long
)

