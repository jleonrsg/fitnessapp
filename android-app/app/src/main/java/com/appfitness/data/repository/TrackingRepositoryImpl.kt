package com.appfitness.data.repository

import com.appfitness.data.local.TrackingDao
import com.appfitness.data.local.TrackingEntryEntity
import com.appfitness.data.remote.TrackingApi
import com.appfitness.domain.model.AIAnalysis
import com.appfitness.domain.model.TrackingEntry
import com.appfitness.domain.repository.TrackingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class TrackingRepositoryImpl(
    private val dao: TrackingDao,
    private val api: TrackingApi
) : TrackingRepository {

    override fun getTrackingHistory(): Flow<List<TrackingEntry>> {
        return dao.getAllEntries().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun addTrackingEntry(weightKg: Float, measurements: Map<String, Float>?, note: String?, photos: List<File>): TrackingEntry? {
        val weightBody = weightKg.toString().toRequestBody("text/plain".toMediaTypeOrNull())
        val noteBody = note?.toRequestBody("text/plain".toMediaTypeOrNull())
        
        val measBody = measurements?.let {
            JSONObject(it as Map<*, *>).toString().toRequestBody("application/json".toMediaTypeOrNull())
        }

        val photoParts = photos.map { file ->
            val requestFile = file.asRequestBody("image/jpeg".toMediaTypeOrNull())
            MultipartBody.Part.createFormData("photos", file.name, requestFile)
        }

        return try {
            val response = api.addTrackingEntry(weightBody, measBody, noteBody, photoParts)
            if (response.success) {
                val dto = response.data
                val recArray = JSONArray(dto.aiAnalysis?.recommendations ?: emptyList<String>())
                
                val entity = TrackingEntryEntity(
                    id = dto.id, date = System.currentTimeMillis(), weightKg = dto.weightKg,
                    photoUrlsStr = dto.photoUrls?.joinToString(",") ?: "",
                    measurementsJson = dto.measurements?.let { JSONObject(it as Map<*, *>).toString() },
                    note = dto.note,
                    aiFeedback = dto.aiAnalysis?.feedback,
                    progressScore = dto.aiAnalysis?.progressScore,
                    recommendationsStr = recArray.toString(),
                    isSynced = true
                )
                dao.insertTrackingEntry(entity)
                entity.toDomain()
            } else null
        } catch (e: Exception) {
            // Manejo offline
            null
        }
    }

    override suspend fun syncOfflineEntries() {
        // Mock sync
    }
}

fun TrackingEntryEntity.toDomain(): TrackingEntry {
    val recs = try {
        val arr = JSONArray(recommendationsStr ?: "[]")
        List(arr.length()) { arr.getString(it) }
    } catch (e: Exception) { emptyList() }
    
    val aiAnalysis = if (aiFeedback != null && progressScore != null) {
        AIAnalysis(aiFeedback, progressScore, recs)
    } else null

    return TrackingEntry(
        id = id, date = date, weightKg = weightKg,
        photoUrls = photoUrlsStr.split(",").filter { it.isNotEmpty() },
        measurements = null, // Parsing json if needed
        note = note, aiFeedback = aiAnalysis
    )
}
