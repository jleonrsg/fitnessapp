package com.appfitness.presentation.screens.tracking

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appfitness.domain.model.NewProgressPhoto
import com.appfitness.domain.model.TrackingEntry
import com.appfitness.domain.usecase.AddTrackingEntryUseCase
import com.appfitness.domain.usecase.GetTrackingHistoryUseCase
import com.appfitness.domain.usecase.SyncTrackingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class TrackingViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val getTrackingHistoryUseCase: GetTrackingHistoryUseCase,
    private val addTrackingEntryUseCase: AddTrackingEntryUseCase,
    private val syncTrackingUseCase: SyncTrackingUseCase
) : ViewModel() {

    private val _history = MutableStateFlow<List<TrackingEntry>>(emptyList())
    val history: StateFlow<List<TrackingEntry>> = _history.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        viewModelScope.launch {
            getTrackingHistoryUseCase().collect { _history.value = it }
        }
        viewModelScope.launch {
            _isLoading.value = true
            syncTrackingUseCase()                 // subir pendientes offline
            getTrackingHistoryUseCase.refresh()   // y refrescar desde el servidor
            _isLoading.value = false
        }
    }

    /**
     * Envía un nuevo registro. photoUris: mapa tipo (FRONT/BACK/SIDE) → Uri del Photo Picker.
     * Las Uris se copian a ficheros en cacheDir para poder subirlas con multipart.
     */
    fun addEntry(weightKg: Float, note: String?, photoUris: Map<String, Uri>) {
        viewModelScope.launch {
            _isLoading.value = true
            val photos = photoUris.mapNotNull { (type, uri) ->
                copyUriToCache(uri, type)?.let { NewProgressPhoto(it, type) }
            }
            addTrackingEntryUseCase(weightKg, null, note?.takeIf { it.isNotBlank() }, photos)
            _isLoading.value = false
        }
    }

    private fun copyUriToCache(uri: Uri, type: String): File? {
        return try {
            val file = File(appContext.cacheDir, "progress_${type}_${System.currentTimeMillis()}.jpg")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            file
        } catch (e: Exception) {
            null
        }
    }
}
