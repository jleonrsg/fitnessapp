package com.appfitness.domain.usecase

import com.appfitness.domain.model.SetLogInput
import com.appfitness.domain.model.WorkoutPlan
import com.appfitness.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow

class GetWorkoutPlansUseCase(
    private val repository: WorkoutRepository
) {
    operator fun invoke(): Flow<List<WorkoutPlan>> {
        return repository.getWorkoutPlans()
    }

    suspend fun refresh() {
        repository.fetchPlansFromRemote()
    }
}

class LogWorkoutSessionUseCase(
    private val repository: WorkoutRepository
) {
    suspend operator fun invoke(planId: String, durationMin: Int, setLogs: List<SetLogInput> = emptyList()): Boolean {
        return repository.logSession(planId, durationMin, setLogs)
    }
}
