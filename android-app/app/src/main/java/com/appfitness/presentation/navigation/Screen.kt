package com.appfitness.presentation.navigation

sealed class Screen(val route: String) {
    object Dashboard : Screen("dashboard")
    object Activities : Screen("activities")
    object WorkoutDetail : Screen("workout_detail/{planId}") {
        fun createRoute(planId: String) = "workout_detail/$planId"
    }
    object Nutrition : Screen("nutrition")
    object Tracking : Screen("tracking")
}
