package com.appfitness.domain.repository

import com.appfitness.domain.model.DailyLog
import com.appfitness.domain.model.NutritionPlan
import kotlinx.coroutines.flow.Flow

interface NutritionRepository {
    fun getLatestPlan(): Flow<NutritionPlan?>
    suspend fun fetchPlanFromRemote()
    suspend fun generatePlan(calorieGoal: Int, goalType: String)
    fun getDailyLog(dateMillis: Long): Flow<DailyLog?>
    suspend fun logMeal(mealId: String, calories: Float, dateMillis: Long)
    suspend fun unlogMeal(mealId: String, calories: Float, dateMillis: Long)
    suspend fun syncOfflineLogs()
}
