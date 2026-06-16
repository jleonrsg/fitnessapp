package com.appfitness.data.repository

import com.appfitness.data.local.*
import com.appfitness.data.remote.LogNutritionRequest
import com.appfitness.data.remote.NutritionApi
import com.appfitness.domain.model.DailyLog
import com.appfitness.domain.model.DailyMealSelection
import com.appfitness.domain.model.Meal
import com.appfitness.domain.model.NutritionPlan
import com.appfitness.domain.model.Recipe
import com.appfitness.domain.model.RecipeBankItem
import com.appfitness.domain.repository.NutritionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.*

class NutritionRepositoryImpl(
    private val dao: NutritionDao,
    private val api: NutritionApi
) : NutritionRepository {

    override fun getLatestPlan(): Flow<NutritionPlan?> {
        return dao.getLatestPlan().map { entity ->
            entity?.let {
                val meals = dao.getMealsForPlan(it.id).map { mealEntity ->
                    val recipeEntity = dao.getRecipeById(mealEntity.recipeId)
                    val recipe = recipeEntity?.toDomain()
                    mealEntity.toDomain(recipe)
                }
                it.toDomain(meals)
            }
        }
    }

    override suspend fun fetchPlanFromRemote() {
        try {
            val response = api.getMyNutritionPlan()
            if (response.success) savePlanDtoToLocal(response.data)
        } catch (e: Exception) {
            // Error red, usar caché
        }
    }

    override suspend fun generatePlan(calorieGoal: Int, goalType: String) {
        try {
            val req = com.appfitness.data.remote.GeneratePlanRequest(calorieGoal, goalType)
            val response = api.generateNutritionPlan(req)
            if (response.success) savePlanDtoToLocal(response.data)
        } catch (e: Exception) {
            // Manejar error en capa superior
        }
    }

    private suspend fun savePlanDtoToLocal(dto: com.appfitness.data.remote.NutritionPlanDto) {
        val planEntity = NutritionPlanEntity(dto.id, dto.calorieGoal, dto.goalType, System.currentTimeMillis())
        val meals = mutableListOf<MealEntity>()
        val recipes = mutableListOf<RecipeEntity>()

        dto.meals?.forEach { m ->
            meals.add(MealEntity(m.id, planEntity.id, m.type, m.recipeId, m.calories, m.protein, m.carbs, m.fats))
            m.recipe?.let { r ->
                val ingredientsCsv = r.ingredients.joinToString("|")
                recipes.add(
                    RecipeEntity(
                        r.id, r.name,
                        mealType = m.type,
                        goalType = dto.goalType,
                        ingredientsStr = ingredientsCsv,
                        instructions = r.instructions,
                        prepTimeMin = r.prepTimeMin,
                        calories = r.calories,
                        protein = r.protein,
                        carbs = r.carbs,
                        fats = r.fats
                    )
                )
            }
        }
        dao.insertPlan(planEntity)
        dao.insertRecipes(recipes)
        dao.insertMeals(meals)
    }

    override fun getDailyLog(dateMillis: Long): Flow<DailyLog?> {
        val (start, end) = getDayBounds(dateMillis)
        return dao.getDailyLog(start, end).map { it?.toDomain() }
    }

    override suspend fun logMeal(mealId: String, calories: Float, dateMillis: Long) {
        val (start, end) = getDayBounds(dateMillis)
        var log = dao.getDailyLogSync(start, end)
        if (log == null) {
            log = DailyLogEntity(UUID.randomUUID().toString(), dateMillis, mealId, calories)
            dao.insertDailyLog(log)
        } else {
            val meals = log.mealsCompletedStr.split(",").filter { it.isNotEmpty() }.toMutableSet()
            if (!meals.contains(mealId)) {
                meals.add(mealId)
                dao.insertDailyLog(
                    log.copy(
                        mealsCompletedStr = meals.joinToString(","),
                        totalCalories = log.totalCalories + calories,
                        isSynced = false
                    )
                )
            }
        }
        try {
            val dateStr = java.time.Instant.ofEpochMilli(dateMillis).toString()
            api.logDailyNutrition(LogNutritionRequest(dateStr, mealId, calories))
            dao.markLogSynced(log.id)
        } catch (e: Exception) {
            // Queda offline
        }
    }

    override suspend fun unlogMeal(mealId: String, calories: Float, dateMillis: Long) {
        val (start, end) = getDayBounds(dateMillis)
        val log = dao.getDailyLogSync(start, end) ?: return
        val meals = log.mealsCompletedStr.split(",").filter { it.isNotEmpty() }.toMutableSet()
        if (meals.remove(mealId)) {
            dao.insertDailyLog(
                log.copy(
                    mealsCompletedStr = meals.joinToString(","),
                    totalCalories = (log.totalCalories - calories).coerceAtLeast(0f),
                    isSynced = false
                )
            )
        }
    }

    override suspend fun syncOfflineLogs() {
        val logs = dao.getUnsyncedLogs()
        for (log in logs) {
            try { dao.markLogSynced(log.id) } catch (e: Exception) {}
        }
    }

    // ── Sprint E: banco de recetas ─────────────────────────────────────────────

    override fun getAllBankRecipes(): Flow<List<RecipeBankItem>> =
        dao.getAllBankRecipes().map { list -> list.map { it.toBankItem() } }

    override suspend fun fetchAndCacheRecipesBank() {
        try {
            val response = api.getRecipesBank()
            if (response.success) {
                val entities = response.data.map { dto ->
                    RecipeEntity(
                        id = dto.id,
                        name = dto.name,
                        mealType = dto.mealType,
                        goalType = dto.goalType,
                        imageUrl = dto.imageUrl,
                        ingredientsStr = dto.ingredients.joinToString("|"),
                        instructions = dto.instructions,
                        prepTimeMin = dto.prepTimeMin,
                        calories = dto.calories,
                        protein = dto.protein,
                        carbs = dto.carbs,
                        fats = dto.fats
                    )
                }
                dao.insertRecipes(entities)
            }
        } catch (e: Exception) {
            // Usar caché local si hay
        }
    }

    override fun getDailySelections(dateMillis: Long): Flow<List<DailyMealSelection>> {
        val (start, _) = getDayBounds(dateMillis)
        return dao.getDailySelections(start).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun toggleMealSelection(recipe: RecipeBankItem, dateMillis: Long) {
        val (start, _) = getDayBounds(dateMillis)
        val selectionId = "${recipe.id}_${start}"
        val existing = dao.getDailySelectionsSync(start).find { it.recipeId == recipe.id }
        if (existing != null) {
            dao.deleteDailySelection(existing.id)
        } else {
            dao.insertDailySelection(
                DailyMealSelectionEntity(
                    id = selectionId,
                    recipeId = recipe.id,
                    recipeName = recipe.name,
                    mealType = recipe.mealType,
                    imageUrl = recipe.imageUrl,
                    calories = recipe.calories,
                    protein = recipe.protein,
                    carbs = recipe.carbs,
                    fats = recipe.fats,
                    date = start
                )
            )
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun getDayBounds(time: Long): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = time
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        val end = cal.timeInMillis
        return Pair(start, end)
    }
}

// Mappers
fun NutritionPlanEntity.toDomain(meals: List<Meal>) = NutritionPlan(id, calorieGoal, goalType, meals)

fun MealEntity.toDomain(recipe: Recipe?) = Meal(id, type, recipe, calories, protein, carbs, fats)

fun RecipeEntity.toDomain(): Recipe {
    val ingredientsList = if (ingredientsStr.isBlank()) emptyList()
                          else ingredientsStr.split("|").filter { it.isNotEmpty() }
    return Recipe(id, name, instructions, prepTimeMin, calories, protein, carbs, fats, ingredientsList)
}

fun RecipeEntity.toBankItem(): RecipeBankItem {
    val ingredientsList = if (ingredientsStr.isBlank()) emptyList()
                          else ingredientsStr.split("|").filter { it.isNotEmpty() }
    return RecipeBankItem(id, name, mealType, goalType, imageUrl, calories, protein, carbs, fats, prepTimeMin, instructions, ingredientsList)
}

fun DailyLogEntity.toDomain() = DailyLog(
    id, date,
    mealsCompletedStr.split(",").filter { it.isNotEmpty() },
    totalCalories
)

fun DailyMealSelectionEntity.toDomain() = DailyMealSelection(
    id, recipeId, recipeName, mealType, imageUrl, calories, protein, carbs, fats, date
)
