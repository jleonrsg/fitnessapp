package com.appfitness.data.repository

import com.appfitness.data.remote.CheckInApi
import com.appfitness.data.remote.CheckInDto
import com.appfitness.data.remote.CheckInRequest
import com.appfitness.domain.repository.CheckInRepository
import java.io.IOException

class CheckInRepositoryImpl(
    private val api: CheckInApi
) : CheckInRepository {

    override suspend fun submitCheckIn(
        trainingScore: Int, trainingNotes: String?,
        nutritionScore: Int, nutritionNotes: String?,
        fastingWeightKg: Float?, avgDailySteps: Int?, sleepQuality: Int?
    ): Result<Unit> {
        return try {
            val res = api.createCheckIn(
                CheckInRequest(trainingScore, trainingNotes, nutritionScore, nutritionNotes, fastingWeightKg, avgDailySteps, sleepQuality)
            )
            if (res.success) Result.success(Unit)
            else Result.failure(Exception("No se pudo guardar la revisión"))
        } catch (e: IOException) {
            Result.failure(Exception("Sin conexión con el servidor"))
        } catch (e: Exception) {
            Result.failure(Exception("Error al enviar la revisión"))
        }
    }

    override suspend fun getCheckIns(): Result<List<CheckInDto>> {
        return try {
            val res = api.getCheckIns()
            if (res.success) Result.success(res.data) else Result.failure(Exception("Error al cargar revisiones"))
        } catch (e: Exception) {
            Result.failure(Exception("Sin conexión con el servidor"))
        }
    }
}
