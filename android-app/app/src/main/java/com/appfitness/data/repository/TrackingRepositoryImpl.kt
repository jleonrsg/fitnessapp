package com.appfitness.data.repository

import com.appfitness.data.local.TrackingDao
import com.appfitness.data.local.TrackingEntryEntity
import com.appfitness.data.remote.TrackingApi
import com.appfitness.data.remote.TrackingEntryDto
import com.appfitness.domain.model.AIAnalysis
import com.appfitness.domain.model.NewProgressPhoto
import com.appfitness.domain.model.ProgressPhoto
import com.appfitness.domain.model.TrackingEntry
import com.appfitness.domain.repository.TrackingRepository
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.UUID

class TrackingRepositoryImpl(
    private val dao: TrackingDao,
    private val api: TrackingApi
) : TrackingRepository {

    private val gson = Gson()

    override fun getTrackingHistory(): Flow<List<TrackingEntry>> {
        return dao.getAllEntries().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun fetchHistoryFromRemote() {
        try {
            val response = api.getTrackingHistory()
            if (response.success) {
                val entities = response.data.map { it.toEntity() }
                dao.insertTrackingEntries(entities)
            }
        } catch (e: Exception) {
            // Sin red: usar caché local (offline-first)
        }
    }

    override suspend fun addTrackingEntry(
        weightKg: Float,
        measurements: Map<String, Float>?,
        note: String?,
        photos: List<NewProgressPhoto>
    ): TrackingEntry? {
        return try {
            val response = api.addTrackingEntry(
                weightKg = weightKg.toString().toRequestBody("text/plain".toMediaTypeOrNull()),
                measurements = measurements?.let { gson.toJson(it).toRequestBody("text/plain".toMediaTypeOrNull()) },
                note = note?.toRequestBody("text/plain".toMediaTypeOrNull()),
                photoTypes = buildPhotoTypesBody(photos),
                photos = buildPhotoParts(photos)
            )
            if (response.success) {
                val entity = response.data.toEntity()
                dao.insertTrackingEntry(entity)
                entity.toDomain()
            } else null
        } catch (e: Exception) {
            // OFFLINE-FIRST (Sprint 3): guardar local con rutas de archivo e isSynced=false
            val local = TrackingEntryEntity(
                id = "local-" + UUID.randomUUID().toString(),
                date = System.currentTimeMillis(),
                weightKg = weightKg,
                photoUrlsStr = photos.joinToString(",") { it.file.absolutePath },
                photoTypesStr = photos.joinToString(",") { it.type },
                measurementsJson = measurements?.let { gson.toJson(it) },
                note = note,
                aiFeedback = null,
                progressScore = null,
                recommendationsStr = null,
                isSynced = false
            )
            dao.insertTrackingEntry(local)
            local.toDomain()
        }
    }

    override suspend fun syncOfflineEntries() {
        val unsynced = dao.getUnsyncedEntries()
        for (entry in unsynced) {
            try {
                val paths = entry.photoUrlsStr.split(",").filter { it.isNotEmpty() }
                val types = entry.photoTypesStr?.split(",")?.filter { it.isNotEmpty() } ?: emptyList()
                val photos = paths.mapIndexedNotNull { i, path ->
                    val f = File(path)
                    if (f.exists()) NewProgressPhoto(f, types.getOrElse(i) { "OTHER" }) else null
                }
                val measurements: Map<String, Float>? = entry.measurementsJson?.let {
                    @Suppress("UNCHECKED_CAST")
                    gson.fromJson(it, Map::class.java) as? Map<String, Float>
                }
                val response = api.addTrackingEntry(
                    weightKg = entry.weightKg.toString().toRequestBody("text/plain".toMediaTypeOrNull()),
                    measurements = entry.measurementsJson?.toRequestBody("text/plain".toMediaTypeOrNull()),
                    note = entry.note?.toRequestBody("text/plain".toMediaTypeOrNull()),
                    photoTypes = buildPhotoTypesBody(photos),
                    photos = buildPhotoParts(photos)
                )
                if (response.success) {
                    dao.deleteEntry(entry.id) // reemplazar la local por la del servidor
                    dao.insertTrackingEntry(response.data.toEntity())
                }
            } catch (e: Exception) {
                // Sigue sin red: reintentar en la próxima ejecución
            }
        }
    }

    private fun buildPhotoTypesBody(photos: List<NewProgressPhoto>): RequestBody? {
        if (photos.isEmpty()) return null
        return gson.toJson(photos.map { it.type }).toRequestBody("text/plain".toMediaTypeOrNull())
    }

    private fun buildPhotoParts(photos: List<NewProgressPhoto>): List<MultipartBody.Part> {
        return photos.map { p ->
            val requestFile = p.file.asRequestBody("image/jpeg".toMediaTypeOrNull())
            MultipartBody.Part.createFormData("photos", p.file.name, requestFile)
        }
    }

    private fun TrackingEntryDto.toEntity(): TrackingEntryEntity {
        val urls = photosMeta?.map { it.url } ?: photoUrls ?: emptyList()
        val types = photosMeta?.map { it.type } ?: urls.map { "OTHER" }
        return TrackingEntryEntity(
            id = id,
            date = System.currentTimeMillis(),
            weightKg = weightKg,
            photoUrlsStr = urls.joinToString(","),
            photoTypesStr = types.joinToString(","),
            measurementsJson = measurements?.let { gson.toJson(it) },
            note = note,
            aiFeedback = aiAnalysis?.feedback,
            progressScore = aiAnalysis?.progressScore,
            recommendationsStr = aiAnalysis?.recommendations?.let { gson.toJson(it) },
            isSynced = true
        )
    }
}

fun TrackingEntryEntity.toDomain(): TrackingEntry {
    val gson = Gson()
    val recs: List<String> = try {
        recommendationsStr?.let { gson.fromJson(it, Array<String>::class.java).toList() } ?: emptyList()
    } catch (e: Exception) { emptyList() }

    val aiAnalysis = if (aiFeedback != null && progressScore != null) {
        AIAnalysis(aiFeedback, progressScore, recs)
    } else null

    val urls = photoUrlsStr.split(",").filter { it.isNotEmpty() }
    val types = photoTypesStr?.split(",")?.filter { it.isNotEmpty() } ?: emptyList()
    val photos = urls.mapIndexed { i, url -> ProgressPhoto(url, types.getOrElse(i) { "OTHER" }) }

    val measurements: Map<String, Float>? = try {
        measurementsJson?.let {
            @Suppress("UNCHECKED_CAST")
            gson.fromJson(it, Map::class.java) as? Map<String, Float>
        }
    } catch (e: Exception) { null }

    return TrackingEntry(
        id = id, date = date, weightKg = weightKg,
        photos = photos,
        measurements = measurements,
        note = note, aiFeedback = aiAnalysis,
        isSynced = isSynced
    )
}
