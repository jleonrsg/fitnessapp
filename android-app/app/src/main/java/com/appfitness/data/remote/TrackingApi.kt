package com.appfitness.data.remote

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface TrackingApi {
    @GET("/api/tracking")
    suspend fun getTrackingHistory(): TrackingHistoryResponse

    @Multipart
    @POST("/api/tracking")
    suspend fun addTrackingEntry(
        @Part("weightKg") weightKg: RequestBody,
        @Part("measurements") measurements: RequestBody?,
        @Part("note") note: RequestBody?,
        @Part("photoTypes") photoTypes: RequestBody?, // Sprint 3: '["FRONT","BACK","SIDE"]'
        @Part photos: List<MultipartBody.Part>
    ): TrackingEntryResponse
}

data class TrackingHistoryResponse(
    val success: Boolean,
    val data: List<TrackingEntryDto>
)

data class TrackingEntryResponse(
    val success: Boolean,
    val data: TrackingEntryDto
)

data class PhotoMetaDto(
    val url: String,
    val type: String // FRONT | BACK | SIDE | OTHER
)

data class TrackingEntryDto(
    val id: String,
    val date: String,
    val weightKg: Float,
    val photoUrls: List<String>?,
    val photosMeta: List<PhotoMetaDto>?,
    val measurements: Map<String, Float>?,
    val note: String?,
    val aiAnalysis: AIAnalysisDto?
)

data class AIAnalysisDto(
    val feedback: String,
    val progressScore: Int,
    val recommendations: List<String>
)
