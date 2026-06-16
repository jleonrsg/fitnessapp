package com.appfitness.domain.usecase

import com.appfitness.domain.model.DailyLog
import com.appfitness.domain.model.DailyMealSelection
import com.appfitness.domain.model.NutritionPlan
import com.appfitness.domain.model.RecipeBankItem
import com.appfitness.domain.repository.NutritionRepository
import kotlinx.coroutines.flow.Flow

class GetNutritionPlanUseCase(
    private val repository: NutritionRepository
) {
    operator fun invoke(): Flow<NutritionPlan?> = repository.getLatestPlan()
    suspend fun refresh() { repository.fetchPlanFromRemote() }
}

class GenerateNutritionPlanUseCase(
    private val repository: NutritionRepository
) {
    suspend operator fun invoke(calorieGoal: Int, goalType: String) {
        repository.generatePlan(calorieGoal, goalType)
    }
}

class GetDailyNutritionLogUseCase(
    private val repository: NutritionRepository
) {
    operator fun invoke(dateMillis: Long): Flow<DailyLog?> = repository.getDailyLog(dateMillis)
}

class LogMealUseCase(
    private val repository: NutritionRepository
) {
    suspend operator fun invoke(mealId: String, calories: Float, dateMillis: Long) {
        repository.logMeal(mealId, calories, dateMillis)
    }
}

class UnlogMealUseCase(
    private val repository: NutritionRepository
) {
    suspend operator fun invoke(mealId: String, calories: Float, dateMillis: Long) {
        repository.unlogMeal(mealId, calories, dateMillis)
    }
}

// Sprint E: banco de recetas y selecciones diarias
class GetRecipesBankUseCase(
    private val repository: NutritionRepository
) {
    operator fun invoke(): Flow<List<RecipeBankItem>> = repository.getAllBankRecipes()
    suspend fun refresh() { repository.fetchAndCacheRecipesBank() }
}

class GetDailySelectionsUseCase(
    private val repository: NutritionRepository
) {
    operator fun invoke(dateMillis: Long): Flow<List<DailyMealSelection>> =
        repository.getDailySelections(dateMillis)
}

class ToggleMealSelectionUseCase(
    private val repository: NutritionRepository
) {
    suspend operator fun invoke(recipe: RecipeBankItem, dateMillis: Long) {
        repository.toggleMealSelection(recipe, dateMillis)
    }
}
