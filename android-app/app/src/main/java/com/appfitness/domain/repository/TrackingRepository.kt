package com.appfitness.domain.repository

import com.appfitness.domain.model.TrackingEntry
import kotlinx.coroutines.flow.Flow
import java.io.File

interface TrackingRepository {
    fun getTrackingHistory(): Flow<List<TrackingEntry>>
    suspend fun addTrackingEntry(weightKg: Float, measurements: Map<String, Float>?, note: String?, photos: List<File>): TrackingEntry?
    suspend fun syncOfflineEntries()
}
