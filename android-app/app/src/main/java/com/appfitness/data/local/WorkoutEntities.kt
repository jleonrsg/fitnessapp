package com.appfitness.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workout_plans")
data class WorkoutPlanEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String?,
    val level: String,
    val goalType: String,
    val updatedAt: Long
)

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val planId: String,
    val name: String,
    val muscleGroup: String,
    val category: String,
    val sets: Int,
    val reps: String,
    val restSeconds: Int,
    val instructions: String?,
    // Sprint C: URLs de imágenes separadas por coma
    val imageUrlsStr: String = ""
)

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey val id: String,
    val planId: String,
    val date: Long,
    val durationMin: Int,
    val setLogsJson: String? = null,
    val isSynced: Boolean = false
)
