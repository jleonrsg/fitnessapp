package com.appfitness.presentation.screens.tracking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appfitness.domain.model.TrackingEntry
import com.appfitness.domain.usecase.AddTrackingEntryUseCase
import com.appfitness.domain.usecase.GetTrackingHistoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class TrackingViewModel @Inject constructor(
    private val getTrackingHistoryUseCase: GetTrackingHistoryUseCase,
    private val addTrackingEntryUseCase: AddTrackingEntryUseCase
) : ViewModel() {

    private val _history = MutableStateFlow<List<TrackingEntry>>(emptyList())
    val history: StateFlow<List<TrackingEntry>> = _history.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        viewModelScope.launch {
            getTrackingHistoryUseCase().collect { _history.value = it }
        }
    }

    fun addEntry(weightKg: Float, note: String, photos: List<File>) {
        viewModelScope.launch {
            _isLoading.value = true
            addTrackingEntryUseCase(weightKg, null, note, photos)
            _isLoading.value = false
        }
    }
}
