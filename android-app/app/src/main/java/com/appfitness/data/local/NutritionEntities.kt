package com.appfitness.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters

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
    val type: String, // BREAKFAST, LUNCH...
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
    val ingredientsStr: String, // Comma separated for simplicity offline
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
    val mealsCompletedStr: String, // Comma separated IDs
    val totalCalories: Float,
    val isSynced: Boolean = false
)
