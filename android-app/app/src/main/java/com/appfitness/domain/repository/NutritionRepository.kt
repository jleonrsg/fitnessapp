package com.appfitness.domain.repository

import com.appfitness.domain.model.DailyLog
import com.appfitness.domain.model.DailyMealSelection
import com.appfitness.domain.model.NutritionPlan
import com.appfitness.domain.model.RecipeBankItem
import kotlinx.coroutines.flow.Flow

interface NutritionRepository {
    fun getLatestPlan(): Flow<NutritionPlan?>
    suspend fun fetchPlanFromRemote()
    suspend fun generatePlan(calorieGoal: Int, goalType: String)
    fun getDailyLog(dateMillis: Long): Flow<DailyLog?>
    suspend fun logMeal(mealId: String, calories: Float, dateMillis: Long)
    suspend fun unlogMeal(mealId: String, calories: Float, dateMillis: Long)
    suspend fun syncOfflineLogs()

    // Sprint E: banco de recetas + selecciones diarias
    fun getAllBankRecipes(): Flow<List<RecipeBankItem>>
    suspend fun fetchAndCacheRecipesBank()
    fun getDailySelections(dateMillis: Long): Flow<List<DailyMealSelection>>
    suspend fun toggleMealSelection(recipe: RecipeBankItem, dateMillis: Long)
}
