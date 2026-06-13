package com.appfitness.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracking_entries")
data class TrackingEntryEntity(
    @PrimaryKey val id: String,
    val date: Long,
    val weightKg: Float,
    val photoUrlsStr: String,   // URLs remotas o rutas locales (si isSynced=false), separadas por coma
    val photoTypesStr: String?, // Sprint 3: tipos FRONT/BACK/SIDE alineados por orden, separados por coma
    val measurementsJson: String?,
    val note: String?,
    val aiFeedback: String?,
    val progressScore: Int?,
    val recommendationsStr: String?,
    val isSynced: Boolean = false
)
