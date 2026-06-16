package com.appfitness.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "nutrition_plans")
data class NutritionPlanEntity(
    @PrimaryKey val id: String,
    val calorieGoal: Int,
    val goalType: String,
    val createdAt: Long
)

@Entity(tableName = "meals")
data class MealEntity(
    @PrimaryKey val id: String,
    val nutritionPlanId: String,
    val type: String,
    val recipeId: String,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fats: Float
)

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val mealType: String = "LUNCH",
    val goalType: String = "",
    val imageUrl: String? = null,
    val ingredientsStr: String,
    val instructions: String,
    val prepTimeMin: Int,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fats: Float
)

@Entity(tableName = "daily_logs")
data class DailyLogEntity(
    @PrimaryKey val id: String,
    val date: Long,
    val mealsCompletedStr: String,
    val totalCalories: Float,
    val isSynced: Boolean = false
)

// Sprint E: selección diaria de recetas del banco de recetas
@Entity(tableName = "daily_meal_selections")
data class DailyMealSelectionEntity(
    @PrimaryKey val id: String,         // "${recipeId}_${startOfDay}"
    val recipeId: String,
    val recipeName: String,
    val mealType: String,
    val imageUrl: String? = null,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fats: Float,
    val date: Long                      // startOfDay en millis
)
