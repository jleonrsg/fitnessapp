package com.appfitness.presentation.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appfitness.data.health.HealthConnectManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HealthUiState(
    val available: Boolean = false,
    val permissionsGranted: Boolean = false,
    val todaySteps: Long? = null,
    val latestWeightKg: Double? = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    val healthConnectManager: HealthConnectManager
) : ViewModel() {

    private val _healthState = MutableStateFlow(HealthUiState())
    val healthState: StateFlow<HealthUiState> = _healthState.asStateFlow()

    init {
        refreshHealthData()
    }

    fun refreshHealthData() {
        viewModelScope.launch {
            val available = healthConnectManager.isAvailable()
            if (!available) {
                _healthState.value = HealthUiState(available = false)
                return@launch
            }
            val granted = healthConnectManager.hasAllPermissions()
            _healthState.value = HealthUiState(
                available = true,
                permissionsGranted = granted,
                todaySteps = if (granted) healthConnectManager.readTodaySteps() else null,
                latestWeightKg = if (granted) healthConnectManager.readLatestWeightKg() else null
            )
        }
    }
}
