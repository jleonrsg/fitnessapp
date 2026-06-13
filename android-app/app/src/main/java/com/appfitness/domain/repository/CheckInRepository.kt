package com.appfitness.domain.repository

import com.appfitness.data.remote.CheckInDto

interface CheckInRepository {
    suspend fun submitCheckIn(
        trainingScore: Int, trainingNotes: String?,
        nutritionScore: Int, nutritionNotes: String?,
        fastingWeightKg: Float?, avgDailySteps: Int?, sleepQuality: Int?
    ): Result<Unit>

    suspend fun getCheckIns(): Result<List<CheckInDto>>
}
