package com.appfitness.presentation.screens.activities

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appfitness.domain.model.SetLogInput
import com.appfitness.domain.model.WorkoutPlan
import com.appfitness.domain.usecase.GetWorkoutPlansUseCase
import com.appfitness.domain.usecase.LogWorkoutSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WorkoutViewModel @Inject constructor(
    private val getWorkoutPlansUseCase: GetWorkoutPlansUseCase,
    private val logWorkoutSessionUseCase: LogWorkoutSessionUseCase
) : ViewModel() {

    private val _plans = MutableStateFlow<List<WorkoutPlan>>(emptyList())
    val plans: StateFlow<List<WorkoutPlan>> = _plans.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _sessionSaved = MutableStateFlow(false)
    val sessionSaved: StateFlow<Boolean> = _sessionSaved.asStateFlow()

    init {
        loadPlans()
        refreshPlans()
    }

    private fun loadPlans() {
        viewModelScope.launch {
            getWorkoutPlansUseCase()
                .catch { /* Manejar error */ }
                .collect { _plans.value = it }
        }
    }

    fun refreshPlans() {
        viewModelScope.launch {
            _isLoading.value = true
            getWorkoutPlansUseCase.refresh()
            _isLoading.value = false
        }
    }

    /** Sprint 3: finalizar sesión activa con las series registradas */
    fun finishSession(planId: String, durationMin: Int, setLogs: List<SetLogInput>) {
        viewModelScope.launch {
            logWorkoutSessionUseCase(planId, durationMin.coerceAtLeast(1), setLogs)
            _sessionSaved.value = true
        }
    }

    fun resetSessionSaved() { _sessionSaved.value = false }
}
