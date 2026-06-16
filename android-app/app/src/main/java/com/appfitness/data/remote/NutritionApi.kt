package com.appfitness.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface NutritionApi {
    @GET("/api/nutrition")
    suspend fun getMyNutritionPlan(): NutritionPlanResponse

    @POST("/api/nutrition")
    suspend fun generateNutritionPlan(@Body request: GeneratePlanRequest): NutritionPlanResponse

    @POST("/api/nutrition/log")
    suspend fun logDailyNutrition(@Body request: LogNutritionRequest): LogResponse

    // Sprint E: banco de recetas filtrable por objetivo y tipo de comida
    @GET("/api/nutrition/recipes")
    suspend fun getRecipesBank(
        @Query("goal") goal: String? = null,
        @Query("mealType") mealType: String? = null
    ): RecipesBankResponse
}

data class GeneratePlanRequest(val calorieGoal: Int, val goalType: String)
data class LogNutritionRequest(val date: String, val mealId: String, val calories: Float)

data class NutritionPlanResponse(val success: Boolean, val data: NutritionPlanDto)
data class LogResponse(val success: Boolean)

// Sprint E: respuesta del banco de recetas
data class RecipesBankResponse(
    val success: Boolean,
    val count: Int,
    val data: List<RecipeBankDto>
)

data class RecipeBankDto(
    val id: String,
    val name: String,
    val goalType: String,
    val mealType: String,
    val imageUrl: String?,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fats: Float,
    val prepTimeMin: Int,
    val instructions: String,
    val ingredients: List<String> = emptyList()
)

// DTOs plan nutricional existentes
data class NutritionPlanDto(
    val id: String, val calorieGoal: Int, val goalType: String, val createdAt: String, val meals: List<MealDto>?
)
data class MealDto(
    val id: String, val type: String, val recipeId: String,
    val calories: Float, val protein: Float, val carbs: Float, val fats: Float,
    val recipe: RecipeDto?
)
data class RecipeDto(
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
