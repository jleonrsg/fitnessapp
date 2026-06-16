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
    val ingredients: List<String> = emptyList()
)

data class DailyLog(
    val id: String,
    val date: Long,
    val mealsCompletedIds: List<String>,
    val totalCalories: Float
)

// Sprint E: banco de recetas por tipo de comida
data class RecipeBankItem(
    val id: String,
    val name: String,
    val mealType: String,
    val goalType: String,
    val imageUrl: String? = null,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fats: Float,
    val prepTimeMin: Int,
    val instructions: String,
    val ingredients: List<String> = emptyList()
)

// Sprint E: selección diaria de recetas del banco
data class DailyMealSelection(
    val id: String,
    val recipeId: String,
    val recipeName: String,
    val mealType: String,
    val imageUrl: String? = null,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fats: Float,
    val date: Long
)
