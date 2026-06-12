package com.appfitness.domain.repository

import com.appfitness.domain.model.WorkoutPlan
import kotlinx.coroutines.flow.Flow

interface WorkoutRepository {
    fun getWorkoutPlans(): Flow<List<WorkoutPlan>>
    suspend fun fetchPlansFromRemote()
    suspend fun getWorkoutPlanById(id: String): WorkoutPlan?
    suspend fun logSession(planId: String, durationMin: Int): Boolean
    suspend fun syncOfflineSessions()
}
