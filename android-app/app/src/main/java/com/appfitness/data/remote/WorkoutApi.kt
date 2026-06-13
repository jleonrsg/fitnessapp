package com.appfitness.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface WorkoutApi {
    @GET("/api/workouts")
    suspend fun getWorkoutPlans(
        @Query("goal") goal: String? = null,
        @Query("level") level: String? = null
    ): WorkoutListResponse

    @GET("/api/workouts/{id}")
    suspend fun getWorkoutPlanById(@Path("id") id: String): WorkoutResponse

    @POST("/api/workouts/sessions")
    suspend fun logSession(@Body request: LogSessionRequest): SessionResponse
}

data class WorkoutListResponse(
    val success: Boolean,
    val data: List<WorkoutDto>
)

data class WorkoutResponse(
    val success: Boolean,
    val data: WorkoutDto
)

data class WorkoutDto(
    val id: String,
    val name: String,
    val description: String?,
    val level: String,
    val goalType: String,
    val updatedAt: String,
    val exercises: List<ExerciseDto>?
)

data class ExerciseDto(
    val id: String,
    val workoutPlanId: String,
    val name: String,
    val muscleGroup: String,
    val category: String,
    val sets: Int,
    val reps: String,
    val restSeconds: Int,
    val instructions: String?
)

// Sprint 3: serie real registrada durante la sesión (tabla reps × peso)
data class SetLogDto(
    val exerciseId: String,
    val exerciseName: String,
    val setNumber: Int,
    val reps: Int,
    val weightKg: Float,
    val setType: String, // NORMAL | TOP_SET | BACK_OFF
    val completed: Boolean = true
)

data class LogSessionRequest(
    val planId: String,
    val durationMin: Int,
    val setLogs: List<SetLogDto>? = null
)

data class SessionResponse(
    val success: Boolean
)
