package com.appfitness.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracking_entries")
data class TrackingEntryEntity(
    @PrimaryKey val id: String,
    val date: Long,
    val weightKg: Float,
    val photoUrlsStr: String, // URLs separadas por coma
    val measurementsJson: String?, // JSON con cintura, cadera, etc.
    val note: String?,
    val aiFeedback: String?,
    val progressScore: Int?,
    val recommendationsStr: String?, // Array en JSON o separadas por coma
    val isSynced: Boolean = false
)
