package com.appfitness.domain.model

data class NutritionPlan(
    val id: String,
    val calorieGoal: Int,
    val goalType: String,
    val meals: List<Meal>
)

data class Meal(
    val id: String,
    val type: String,
    val recipe: Recipe?,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fats: Float
)

data class Recipe(
    val id: String,
    val name: String,
    val instructions: String,
    val prepTimeMin: Int,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fats: Float,
    // Sprint B: ingredientes con cantidades
    val ingredients: List<String> = emptyList()
)

data class DailyLog(
    val id: String,
    val date: Long,
    val mealsCompletedIds: List<String>,
    val totalCalories: Float
)
