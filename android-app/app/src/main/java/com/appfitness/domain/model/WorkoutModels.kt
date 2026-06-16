package com.appfitness.domain.model

data class WorkoutPlan(
    val id: String,
    val name: String,
    val description: String?,
    val level: String,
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
    val instructions: String?,
    // Sprint C: imágenes del ejercicio procedentes de ExerciseCatalog
    val imageUrls: List<String> = emptyList()
)

data class WorkoutSession(
    val id: String,
    val planId: String,
    val date: Long,
    val durationMin: Int
)

/** Sprint 3: serie registrada en la pantalla de sesión activa (tabla reps × peso) */
data class SetLogInput(
    val exerciseId: String,
    val exerciseName: String,
    val setNumber: Int,
    val reps: Int,
    val weightKg: Float,
    val setType: String = "NORMAL",
    val completed: Boolean = true
)
