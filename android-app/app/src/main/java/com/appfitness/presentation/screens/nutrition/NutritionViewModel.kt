package com.appfitness.presentation.screens.nutrition

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appfitness.domain.model.DailyLog
import com.appfitness.domain.model.NutritionPlan
import com.appfitness.domain.usecase.GenerateNutritionPlanUseCase
import com.appfitness.domain.usecase.GetDailyNutritionLogUseCase
import com.appfitness.domain.usecase.GetNutritionPlanUseCase
import com.appfitness.domain.usecase.LogMealUseCase
import com.appfitness.domain.usecase.UnlogMealUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NutritionViewModel @Inject constructor(
    private val getNutritionPlanUseCase: GetNutritionPlanUseCase,
    private val generateNutritionPlanUseCase: GenerateNutritionPlanUseCase,
    private val getDailyNutritionLogUseCase: GetDailyNutritionLogUseCase,
    private val logMealUseCase: LogMealUseCase,
    private val unlogMealUseCase: UnlogMealUseCase
) : ViewModel() {

    private val _plan = MutableStateFlow<NutritionPlan?>(null)
    val plan: StateFlow<NutritionPlan?> = _plan.asStateFlow()

    private val _dailyLog = MutableStateFlow<DailyLog?>(null)
    val dailyLog: StateFlow<DailyLog?> = _dailyLog.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        val todayMillis = System.currentTimeMillis()
        viewModelScope.launch {
            getNutritionPlanUseCase().collect { _plan.value = it }
        }
        viewModelScope.launch {
            getDailyNutritionLogUseCase(todayMillis).collect { _dailyLog.value = it }
        }
        refreshData()
    }

    fun refreshData() {
        viewModelScope.launch {
            _isLoading.value = true
            getNutritionPlanUseCase.refresh()
            _isLoading.value = false
        }
    }

    fun generatePlan(calorieGoal: Int, goalType: String) {
        viewModelScope.launch {
            _isLoading.value = true
            generateNutritionPlanUseCase(calorieGoal, goalType)
            refreshData()
        }
    }

    fun toggleMeal(mealId: String, calories: Float) {
        viewModelScope.launch {
            val alreadyLogged = _dailyLog.value?.mealsCompletedIds?.contains(mealId) == true
            if (alreadyLogged) {
                unlogMealUseCase(mealId, calories, System.currentTimeMillis())
            } else {
                logMealUseCase(mealId, calories, System.currentTimeMillis())
            }
        }
    }
}
