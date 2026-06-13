package com.appfitness.presentation.screens.nutrition

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.appfitness.domain.model.Meal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionScreen(
    onNavigateToFoodSearch: () -> Unit,
    viewModel: NutritionViewModel = hiltViewModel()
) {
    val plan = viewModel.plan.collectAsState()
    val dailyLog = viewModel.dailyLog.collectAsState()
    val isLoading = viewModel.isLoading.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi Nutrición") },
                actions = {
                    IconButton(onClick = onNavigateToFoodSearch) {
                        Icon(Icons.Default.Search, contentDescription = "Buscar alimentos")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        val currentPlan = plan.value
        if (currentPlan == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (isLoading.value) {
                    CircularProgressIndicator()
                } else {
                    Button(onClick = { viewModel.generatePlan(2000, "DEFICIT") }) {
                        Text("Generar Plan de Ejemplo (2000 kcal)")
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
            ) {
                // Progreso diario
                val consumed = dailyLog.value?.totalCalories ?: 0f
                val goal = currentPlan.calorieGoal.toFloat()
                val progress = if (goal > 0) consumed / goal else 0f

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Progreso Calórico", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(12.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${consumed.toInt()} / ${goal.toInt()} kcal",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }

                Text("Tus Comidas de Hoy", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val mealsCompleted = dailyLog.value?.mealsCompletedIds ?: emptyList()
                    items(currentPlan.meals) { meal ->
                        val isEaten = mealsCompleted.contains(meal.id)
                        MealCard(meal = meal, isEaten = isEaten, onLog = { viewModel.logMeal(meal.id, meal.calories) })
                    }
                }
            }
        }
    }
}

@Composable
fun MealCard(meal: Meal, isEaten: Boolean, onLog: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isEaten) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isEaten) 1.dp else 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = meal.type, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(text = meal.recipe?.name ?: "Receta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(text = "${meal.calories.toInt()} kcal", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "P: ${meal.protein}g | C: ${meal.carbs}g | G: ${meal.fats}g",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onLog, enabled = !isEaten) {
                Icon(
                    imageVector = if (isEaten) Icons.Default.CheckCircle else Icons.Default.AddCircle,
                    contentDescription = "Registrar Comida",
                    tint = if (isEaten) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}
