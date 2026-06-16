package com.appfitness.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NutritionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: NutritionPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeals(meals: List<MealEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipes(recipes: List<RecipeEntity>)

    @Query("SELECT * FROM nutrition_plans ORDER BY createdAt DESC LIMIT 1")
    fun getLatestPlan(): Flow<NutritionPlanEntity?>

    @Query("SELECT * FROM nutrition_plans ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestPlanSync(): NutritionPlanEntity?

    @Query("SELECT * FROM meals WHERE nutritionPlanId = :planId")
    suspend fun getMealsForPlan(planId: String): List<MealEntity>

    @Query("SELECT * FROM recipes WHERE id = :recipeId")
    suspend fun getRecipeById(recipeId: String): RecipeEntity?

    // Sprint E: banco de recetas por tipo de comida
    @Query("SELECT * FROM recipes WHERE mealType = :mealType ORDER BY name ASC")
    fun getRecipesByMealType(mealType: String): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes ORDER BY mealType ASC, name ASC")
    fun getAllBankRecipes(): Flow<List<RecipeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyLog(log: DailyLogEntity)

    @Query("SELECT * FROM daily_logs WHERE date >= :startOfDay AND date < :endOfDay LIMIT 1")
    fun getDailyLog(startOfDay: Long, endOfDay: Long): Flow<DailyLogEntity?>

    @Query("SELECT * FROM daily_logs WHERE date >= :startOfDay AND date < :endOfDay LIMIT 1")
    suspend fun getDailyLogSync(startOfDay: Long, endOfDay: Long): DailyLogEntity?

    @Query("SELECT * FROM daily_logs WHERE isSynced = 0")
    suspend fun getUnsyncedLogs(): List<DailyLogEntity>

    @Query("UPDATE daily_logs SET isSynced = 1 WHERE id = :logId")
    suspend fun markLogSynced(logId: String)

    // Sprint E: selecciones diarias del banco
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailySelection(selection: DailyMealSelectionEntity)

    @Query("DELETE FROM daily_meal_selections WHERE id = :id")
    suspend fun deleteDailySelection(id: String)

    @Query("SELECT * FROM daily_meal_selections WHERE date = :startOfDay ORDER BY mealType ASC")
    fun getDailySelections(startOfDay: Long): Flow<List<DailyMealSelectionEntity>>

    @Query("SELECT * FROM daily_meal_selections WHERE date = :startOfDay")
    suspend fun getDailySelectionsSync(startOfDay: Long): List<DailyMealSelectionEntity>
}
