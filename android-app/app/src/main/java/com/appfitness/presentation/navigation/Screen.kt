package com.appfitness.presentation.navigation

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Register : Screen("register")
    object Dashboard : Screen("dashboard")
    object Activities : Screen("activities")
    object WorkoutDetail : Screen("workout_detail/{planId}") {
        fun createRoute(planId: String) = "workout_detail/$planId"
    }
    object ActiveWorkout : Screen("active_workout/{planId}") {
        fun createRoute(planId: String) = "active_workout/$planId"
    }
    object Nutrition : Screen("nutrition")
    object FoodSearch : Screen("food_search")
    object Tracking : Screen("tracking")
    object PhotoCompare : Screen("photo_compare")
    object CheckIn : Screen("check_in")
}
