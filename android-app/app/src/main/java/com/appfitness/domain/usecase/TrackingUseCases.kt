package com.appfitness.domain.usecase

import com.appfitness.domain.model.NewProgressPhoto
import com.appfitness.domain.model.TrackingEntry
import com.appfitness.domain.repository.TrackingRepository
import kotlinx.coroutines.flow.Flow

class GetTrackingHistoryUseCase(
    private val repository: TrackingRepository
) {
    operator fun invoke(): Flow<List<TrackingEntry>> = repository.getTrackingHistory()

    suspend fun refresh() {
        repository.fetchHistoryFromRemote()
    }
}

class AddTrackingEntryUseCase(
    private val repository: TrackingRepository
) {
    suspend operator fun invoke(
        weightKg: Float,
        measurements: Map<String, Float>?,
        note: String?,
        photos: List<NewProgressPhoto>
    ): TrackingEntry? {
        return repository.addTrackingEntry(weightKg, measurements, note, photos)
    }
}

class SyncTrackingUseCase(
    private val repository: TrackingRepository
) {
    suspend operator fun invoke() = repository.syncOfflineEntries()
}
