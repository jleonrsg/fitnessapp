package com.appfitness.presentation.screens.checkin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appfitness.domain.repository.CheckInRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface CheckInUiState {
    data object Idle : CheckInUiState
    data object Sending : CheckInUiState
    data object Sent : CheckInUiState
    data class Error(val message: String) : CheckInUiState
}

@HiltViewModel
class CheckInViewModel @Inject constructor(
    private val repository: CheckInRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<CheckInUiState>(CheckInUiState.Idle)
    val uiState: StateFlow<CheckInUiState> = _uiState.asStateFlow()

    fun submit(
        trainingScore: Int, trainingNotes: String,
        nutritionScore: Int, nutritionNotes: String,
        fastingWeight: String, avgSteps: String, sleepQuality: Int
    ) {
        viewModelScope.launch {
            _uiState.value = CheckInUiState.Sending
            repository.submitCheckIn(
                trainingScore = trainingScore,
                trainingNotes = trainingNotes.takeIf { it.isNotBlank() },
                nutritionScore = nutritionScore,
                nutritionNotes = nutritionNotes.takeIf { it.isNotBlank() },
                fastingWeightKg = fastingWeight.toFloatOrNull(),
                avgDailySteps = avgSteps.toIntOrNull(),
                sleepQuality = sleepQuality.takeIf { it in 1..5 }
            ).onSuccess { _uiState.value = CheckInUiState.Sent }
                .onFailure { _uiState.value = CheckInUiState.Error(it.message ?: "Error desconocido") }
        }
    }

    fun reset() { _uiState.value = CheckInUiState.Idle }
}
