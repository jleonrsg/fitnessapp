package com.appfitness.presentation.screens.nutrition

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.appfitness.domain.model.DailyMealSelection
import com.appfitness.domain.model.RecipeBankItem

private val MEAL_TYPES = listOf("BREAKFAST", "LUNCH", "SNACK", "DINNER")
private val MEAL_LABELS = mapOf(
    "BREAKFAST" to "Desayuno",
    "LUNCH"     to "Comida",
    "SNACK"     to "Snack",
    "DINNER"    to "Cena"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionScreen(
    onNavigateToFoodSearch: () -> Unit,
    viewModel: NutritionViewModel = hiltViewModel()
) {
    val recipeBank     by viewModel.recipeBank.collectAsState()
    val dailySelections by viewModel.dailySelections.collectAsState()
    val selectedIds    by viewModel.selectedRecipeIds.collectAsState()
    val totals         by viewModel.dailyTotals.collectAsState()
    val isLoading      by viewModel.isLoadingBank.collectAsState()

    // Qué sección de banco está abierta en el BottomSheet
    var activeMealType by remember { mutableStateOf<String?>(null) }
    val sheetState     = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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

        // ── BottomSheet con recetas del banco ───────────────────────────────
        activeMealType?.let { mealType ->
            ModalBottomSheet(
                onDismissRequest = { activeMealType = null },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                RecipeBankSheet(
                    mealTypeLabel = MEAL_LABELS[mealType] ?: mealType,
                    recipes       = recipeBank[mealType] ?: emptyList(),
                    selectedIds   = selectedIds,
                    isLoading     = isLoading,
                    onToggle      = { viewModel.toggleSelection(it) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            // ── Resumen calórico del día ─────────────────────────────────
            item {
                DailySummaryCard(totals = totals)
            }

            // ── Secciones por tipo de comida ─────────────────────────────
            MEAL_TYPES.forEach { mealType ->
                val sectionSelections = dailySelections.filter { it.mealType == mealType }
                item {
                    MealTypeSection(
                        mealType   = mealType,
                        label      = MEAL_LABELS[mealType] ?: mealType,
                        selections = sectionSelections,
                        recipeCount = recipeBank[mealType]?.size ?: 0,
                        onBrowse   = { activeMealType = mealType },
                        onRemove   = { viewModel.toggleSelection(it.toRecipeBankItem()) }
                    )
                }
            }
        }
    }
}

// ── Resumen calórico ─────────────────────────────────────────────────────────

@Composable
private fun DailySummaryCard(totals: DailyTotals) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "Ingesta de hoy",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "${totals.calories.toInt()} kcal",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MacroChip(label = "Proteína", value = "${totals.protein.toInt()}g")
                MacroChip(label = "Carbos",   value = "${totals.carbs.toInt()}g")
                MacroChip(label = "Grasas",   value = "${totals.fats.toInt()}g")
            }
        }
    }
}

@Composable
private fun MacroChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

// ── Sección por tipo de comida ───────────────────────────────────────────────

@Composable
private fun MealTypeSection(
    mealType: String,
    label: String,
    selections: List<DailyMealSelection>,
    recipeCount: Int,
    onBrowse: () -> Unit,
    onRemove: (DailyMealSelection) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            // Cabecera de sección
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (recipeCount > 0) "$recipeCount recetas disponibles"
                        else "Sin recetas offline — conecta para cargar",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onBrowse,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Añadir", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Recetas seleccionadas para este tipo
            if (selections.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                selections.forEach { selection ->
                    SelectionRow(selection = selection, onRemove = { onRemove(selection) })
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun SelectionRow(selection: DailyMealSelection, onRemove: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                selection.recipeName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "${selection.calories.toInt()} kcal · P: ${selection.protein.toInt()}g · C: ${selection.carbs.toInt()}g · G: ${selection.fats.toInt()}g",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onRemove) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = "Quitar receta",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

// ── BottomSheet del banco de recetas ────────────────────────────────────────

@Composable
private fun RecipeBankSheet(
    mealTypeLabel: String,
    recipes: List<RecipeBankItem>,
    selectedIds: Set<String>,
    isLoading: Boolean,
    onToggle: (RecipeBankItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            "Banco · $mealTypeLabel",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (isLoading) {
            Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (recipes.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Sin recetas disponibles offline.\nConecta al servidor para cargar el banco.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                items(recipes, key = { it.id }) { recipe ->
                    val isSelected = selectedIds.contains(recipe.id)
                    RecipeBankCard(
                        recipe     = recipe,
                        isSelected = isSelected,
                        onToggle   = { onToggle(recipe) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecipeBankCard(
    recipe: RecipeBankItem,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val hasDetails = recipe.ingredients.isNotEmpty() || recipe.instructions.isNotBlank()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                             else MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 0.dp else 2.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .padding(12.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        recipe.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${recipe.calories.toInt()} kcal · ${recipe.prepTimeMin} min",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "P: ${recipe.protein.toInt()}g · C: ${recipe.carbs.toInt()}g · G: ${recipe.fats.toInt()}g",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hasDetails) {
                        IconButton(onClick = { expanded = !expanded }) {
                            Icon(
                                imageVector = if (expanded) Icons.Default.KeyboardArrowUp
                                              else Icons.Default.KeyboardArrowDown,
                                contentDescription = if (expanded) "Ocultar detalles" else "Ver detalles",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onToggle) {
                        Icon(
                            imageVector = if (isSelected) Icons.Default.CheckCircle
                                          else Icons.Default.RadioButtonUnchecked,
                            contentDescription = if (isSelected) "Quitar del registro" else "Añadir al registro",
                            tint = if (isSelected) MaterialTheme.colorScheme.primary
                                   else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp))

                    if (recipe.ingredients.isNotEmpty()) {
                        Text(
                            "Ingredientes",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        recipe.ingredients.forEach { ingredient ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text("·  ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                Text(ingredient, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    if (recipe.instructions.isNotBlank()) {
                        Text(
                            "Preparación",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            recipe.instructions,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// Convierte DailyMealSelection → RecipeBankItem para poder pasarlo al toggle
private fun DailyMealSelection.toRecipeBankItem() = RecipeBankItem(
    id           = recipeId,
    name         = recipeName,
    mealType     = mealType,
    goalType     = "",
    calories     = calories,
    protein      = protein,
    carbs        = carbs,
    fats         = fats,
    prepTimeMin  = 0,
    instructions = ""
)
