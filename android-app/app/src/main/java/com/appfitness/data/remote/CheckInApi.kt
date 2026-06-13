package com.appfitness.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface CheckInApi {
    @POST("/api/checkins")
    suspend fun createCheckIn(@Body request: CheckInRequest): CheckInResponse

    @GET("/api/checkins")
    suspend fun getCheckIns(): CheckInListResponse
}

data class CheckInRequest(
    val trainingScore: Int,
    val trainingNotes: String?,
    val nutritionScore: Int,
    val nutritionNotes: String?,
    val fastingWeightKg: Float?,
    val avgDailySteps: Int?,
    val sleepQuality: Int?
)

data class CheckInDto(
    val id: String,
    val date: String,
    val trainingScore: Int,
    val trainingNotes: String?,
    val nutritionScore: Int,
    val nutritionNotes: String?,
    val fastingWeightKg: Float?,
    val avgDailySteps: Int?,
    val sleepQuality: Int?
)

data class CheckInResponse(val success: Boolean, val data: CheckInDto?)
data class CheckInListResponse(val success: Boolean, val data: List<CheckInDto>)
