package com.appfitness.presentation.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.appfitness.presentation.screens.activities.ActivitiesScreen
import com.appfitness.presentation.screens.activities.WorkoutDetailScreen
import com.appfitness.presentation.screens.dashboard.DashboardScreen
import com.appfitness.presentation.screens.nutrition.NutritionScreen
import com.appfitness.presentation.screens.tracking.TrackingScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route

            if (currentRoute in listOf(Screen.Dashboard.route, Screen.Activities.route, Screen.Nutrition.route, Screen.Tracking.route)) {
                NavigationBar {
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Home, contentDescription = "Inicio") },
                        label = { Text("Inicio") },
                        selected = currentRoute == Screen.Dashboard.route,
                        onClick = {
                            navController.navigate(Screen.Dashboard.route) {
                                popUpTo(navController.graph.startDestinationId)
                                launchSingleTop = true
                            }
                        }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.List, contentDescription = "Actividades") },
                        label = { Text("Entrenos") },
                        selected = currentRoute == Screen.Activities.route,
                        onClick = {
                            navController.navigate(Screen.Activities.route) {
                                popUpTo(navController.graph.startDestinationId)
                                launchSingleTop = true
                            }
                        }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.DateRange, contentDescription = "Nutrición") },
                        label = { Text("Nutrición") },
                        selected = currentRoute == Screen.Nutrition.route,
                        onClick = {
                            navController.navigate(Screen.Nutrition.route) {
                                popUpTo(navController.graph.startDestinationId)
                                launchSingleTop = true
                            }
                        }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Person, contentDescription = "Evolución") },
                        label = { Text("Evolución") },
                        selected = currentRoute == Screen.Tracking.route,
                        onClick = {
                            navController.navigate(Screen.Tracking.route) {
                                popUpTo(navController.graph.startDestinationId)
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Dashboard.route) {
                DashboardScreen(
                    onNavigateToActivities = { navController.navigate(Screen.Activities.route) },
                    onNavigateToNutrition = { navController.navigate(Screen.Nutrition.route) },
                    onNavigateToTracking = { navController.navigate(Screen.Tracking.route) }
                )
            }
            
            composable(Screen.Activities.route) {
                ActivitiesScreen(onNavigateToDetail = { planId ->
                    navController.navigate(Screen.WorkoutDetail.createRoute(planId))
                })
            }
            
            composable(
                route = Screen.WorkoutDetail.route,
                arguments = listOf(navArgument("planId") { type = NavType.StringType })
            ) { backStackEntry ->
                val planId = backStackEntry.arguments?.getString("planId") ?: ""
                WorkoutDetailScreen(
                    planId = planId,
                    onBackClick = { navController.popBackStack() }
                )
            }
            
            composable(Screen.Nutrition.route) {
                NutritionScreen()
            }
            
            composable(Screen.Tracking.route) {
                TrackingScreen()
            }
        }
    }
}
