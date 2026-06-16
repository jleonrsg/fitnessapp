package com.appfitness.presentation.screens.nutrition

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
                    containerColor         = MaterialTheme.colorScheme.background,
                    titleContentColor      = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground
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
                // Progreso diario — denominador = suma real de comidas del plan
                val consumed = dailyLog.value?.totalCalories ?: 0f
                val goal = currentPlan.meals.sumOf { it.calories.toDouble() }.toFloat()
                    .takeIf { it > 0f } ?: currentPlan.calorieGoal.toFloat()
                val progress = consumed / goal

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "Progreso Calórico",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0f, 1f) },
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

                Text(
                    "Tus Comidas de Hoy",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val mealsCompleted = dailyLog.value?.mealsCompletedIds ?: emptyList()
                    items(currentPlan.meals) { meal ->
                        val isEaten = mealsCompleted.contains(meal.id)
                        MealCard(
                            meal = meal,
                            isEaten = isEaten,
                            onToggle = { viewModel.toggleMeal(meal.id, meal.calories) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MealCard(meal: Meal, isEaten: Boolean, onToggle: () -> Unit) {
    // Estado de expansión para mostrar ingredientes e instrucciones
    var expanded by remember { mutableStateOf(false) }
    val hasDetails = !meal.recipe?.ingredients.isNullOrEmpty() ||
                     meal.recipe?.instructions?.isNotBlank() == true

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isEaten) MaterialTheme.colorScheme.surfaceVariant
                             else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isEaten) 1.dp else 4.dp)
    ) {
        Column {
            // ── Fila principal (siempre visible)
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = meal.type,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = meal.recipe?.name ?: "Receta",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${meal.calories.toInt()} kcal · ${meal.recipe?.prepTimeMin ?: 0} min",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "P: ${meal.protein}g | C: ${meal.carbs}g | G: ${meal.fats}g",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Botón expandir (solo si hay detalles)
                    if (hasDetails) {
                        IconButton(
                            onClick = { expanded = !expanded }
                        ) {
                            Icon(
                                imageVector = if (expanded) Icons.Default.KeyboardArrowUp
                                              else Icons.Default.KeyboardArrowDown,
                                contentDescription = if (expanded) "Ocultar detalles" else "Ver ingredientes",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Botón toggle comida (siempre habilitado para poder desmarcar)
                    IconButton(onClick = onToggle) {
                        Icon(
                            imageVector = if (isEaten) Icons.Default.CheckCircle
                                          else Icons.Default.AddCircle,
                            contentDescription = if (isEaten) "Desmarcar comida" else "Marcar comida",
                            tint = if (isEaten) MaterialTheme.colorScheme.primary
                                   else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            // ── Panel expandible: ingredientes + instrucciones
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.padding(bottom = 12.dp))

                    // Ingredientes
                    val ingredients = meal.recipe?.ingredients ?: emptyList()
                    if (ingredients.isNotEmpty()) {
                        Text(
                            "Ingredientes",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        ingredients.forEach { ingredient ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    "·  ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    ingredient,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    // Instrucciones
                    val instructions = meal.recipe?.instructions ?: ""
                    if (instructions.isNotBlank()) {
                        Text(
                            "Preparación",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            instructions,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = MaterialTheme.typography.bodySmall.lineHeight
                        )
                    }
                }
            }
        }
    }
}
