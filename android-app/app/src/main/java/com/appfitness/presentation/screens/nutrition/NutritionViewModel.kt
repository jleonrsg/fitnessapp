package com.appfitness.presentation.screens.nutrition

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appfitness.domain.model.DailyMealSelection
import com.appfitness.domain.model.RecipeBankItem
import com.appfitness.domain.usecase.GetDailySelectionsUseCase
import com.appfitness.domain.usecase.GetRecipesBankUseCase
import com.appfitness.domain.usecase.ToggleMealSelectionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NutritionViewModel @Inject constructor(
    private val getRecipesBankUseCase: GetRecipesBankUseCase,
    private val getDailySelectionsUseCase: GetDailySelectionsUseCase,
    private val toggleMealSelectionUseCase: ToggleMealSelectionUseCase
) : ViewModel() {

    private val todayMillis = System.currentTimeMillis()

    private val _isLoadingBank = MutableStateFlow(false)
    val isLoadingBank: StateFlow<Boolean> = _isLoadingBank.asStateFlow()

    // Banco de recetas agrupado por tipo de comida
    val recipeBank: StateFlow<Map<String, List<RecipeBankItem>>> =
        getRecipesBankUseCase().map { list ->
            list.groupBy { it.mealType }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Selecciones del día actual
    val dailySelections: StateFlow<List<DailyMealSelection>> =
        getDailySelectionsUseCase(todayMillis)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // IDs de recetas ya seleccionadas hoy (para marcar estado en la UI)
    val selectedRecipeIds: StateFlow<Set<String>> =
        dailySelections.map { list -> list.map { it.recipeId }.toSet() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    // Totales del día derivados de las selecciones
    val dailyTotals: StateFlow<DailyTotals> =
        dailySelections.map { list ->
            DailyTotals(
                calories = list.sumOf { it.calories.toDouble() }.toFloat(),
                protein  = list.sumOf { it.protein.toDouble() }.toFloat(),
                carbs    = list.sumOf { it.carbs.toDouble() }.toFloat(),
                fats     = list.sumOf { it.fats.toDouble() }.toFloat()
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyTotals())

    init {
        fetchBank()
    }

    fun fetchBank() {
        viewModelScope.launch {
            _isLoadingBank.value = true
            getRecipesBankUseCase.refresh()
            _isLoadingBank.value = false
        }
    }

    fun toggleSelection(recipe: RecipeBankItem) {
        viewModelScope.launch {
            toggleMealSelectionUseCase(recipe, todayMillis)
        }
    }
}

data class DailyTotals(
    val calories: Float = 0f,
    val protein: Float  = 0f,
    val carbs: Float    = 0f,
    val fats: Float     = 0f
)
