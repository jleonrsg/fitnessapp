package com.appfitness.domain.model

data class WorkoutPlan(
    val id: String,
    val name: String,
    val description: String?,
    val level: String,
    // Renombrado de `category` a `goalType` (DEFICIT | SURPLUS | MAINTENANCE)
    val goalType: String,
    val exercises: List<Exercise>
)

data class Exercise(
    val id: String,
    val name: String,
    val muscleGroup: String,
    val category: String,
    val sets: Int,
    val reps: String,
    val restSeconds: Int,
    val instructions: String?
)

data class WorkoutSession(
    val id: String,
    val planId: String,
    val date: Long,
    val durationMin: Int
)
