package com.appfitness.domain.repository

import com.appfitness.domain.model.NewProgressPhoto
import com.appfitness.domain.model.TrackingEntry
import kotlinx.coroutines.flow.Flow

interface TrackingRepository {
    fun getTrackingHistory(): Flow<List<TrackingEntry>>
    suspend fun fetchHistoryFromRemote()
    suspend fun addTrackingEntry(
        weightKg: Float,
        measurements: Map<String, Float>?,
        note: String?,
        photos: List<NewProgressPhoto>
    ): TrackingEntry?
    suspend fun syncOfflineEntries()
}
