package com.appfitness.domain.usecase

import com.appfitness.domain.model.TrackingEntry
import com.appfitness.domain.repository.TrackingRepository
import kotlinx.coroutines.flow.Flow
import java.io.File

class GetTrackingHistoryUseCase(
    private val repository: TrackingRepository
) {
    operator fun invoke(): Flow<List<TrackingEntry>> = repository.getTrackingHistory()
}

class AddTrackingEntryUseCase(
    private val repository: TrackingRepository
) {
    suspend operator fun invoke(weightKg: Float, measurements: Map<String, Float>?, note: String?, photos: List<File>): TrackingEntry? {
        return repository.addTrackingEntry(weightKg, measurements, note, photos)
    }
}
