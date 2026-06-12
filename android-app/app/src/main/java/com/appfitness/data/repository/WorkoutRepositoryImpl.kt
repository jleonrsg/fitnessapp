package com.appfitness.data.repository

import com.appfitness.data.local.WorkoutDao
import com.appfitness.data.local.ExerciseEntity
import com.appfitness.data.local.WorkoutPlanEntity
import com.appfitness.data.local.WorkoutSessionEntity
import com.appfitness.data.remote.LogSessionRequest
import com.appfitness.data.remote.WorkoutApi
import com.appfitness.domain.model.Exercise
import com.appfitness.domain.model.WorkoutPlan
import com.appfitness.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class WorkoutRepositoryImpl(
    private val dao: WorkoutDao,
    private val api: WorkoutApi
) : WorkoutRepository {

    override fun getWorkoutPlans(): Flow<List<WorkoutPlan>> {
        return dao.getWorkoutPlans().map { plans ->
            plans.map { planEntity ->
                val exercises = dao.getExercisesForPlanSync(planEntity.id).map { it.toDomain() }
                planEntity.toDomain(exercises)
            }
        }
    }

    override suspend fun fetchPlansFromRemote() {
        try {
            val response = api.getWorkoutPlans()
            if (response.success) {
                val planEntities = response.data.map { dto ->
                    WorkoutPlanEntity(
                        id = dto.id, name = dto.name, description = dto.description,
                        level = dto.level, goalType = dto.goalType, updatedAt = System.currentTimeMillis()
                    )
                }
                val exerciseEntities = response.data.flatMap { dto ->
                    dto.exercises?.map { ex ->
                        ExerciseEntity(
                            id = ex.id, planId = ex.workoutPlanId, name = ex.name, muscleGroup = ex.muscleGroup,
                            category = ex.category, sets = ex.sets, reps = ex.reps, restSeconds = ex.restSeconds,
                            instructions = ex.instructions
                        )
                    } ?: emptyList()
                }
                dao.insertPlans(planEntities)
                dao.insertExercises(exerciseEntities)
            }
        } catch (e: Exception) {
            // Ignorar y usar caché local (offline-first)
        }
    }

    override suspend fun getWorkoutPlanById(id: String): WorkoutPlan? {
        val entity = dao.getWorkoutPlanById(id) ?: return null
        val exercises = dao.getExercisesForPlanSync(id).map { it.toDomain() }
        return entity.toDomain(exercises)
    }

    override suspend fun logSession(planId: String, durationMin: Int): Boolean {
        val sessionId = UUID.randomUUID().toString()
        val session = WorkoutSessionEntity(
            id = sessionId, planId = planId, date = System.currentTimeMillis(), durationMin = durationMin
        )
        dao.insertSession(session)

        return try {
            val res = api.logSession(LogSessionRequest(planId, durationMin))
            if (res.success) {
                dao.markSessionSynced(sessionId)
            }
            true
        } catch (e: Exception) {
            // Quedará marcado como isSynced = false para posterior sincronización
            true
        }
    }

    override suspend fun syncOfflineSessions() {
        val unsynced = dao.getUnsyncedSessions()
        for (session in unsynced) {
            try {
                val res = api.logSession(LogSessionRequest(session.planId, session.durationMin))
                if (res.success) {
                    dao.markSessionSynced(session.id)
                }
            } catch (e: Exception) {
                // Falla red, intentarlo en la próxima ejecución
            }
        }
    }
}

// Extension Functions para mapeo
fun WorkoutPlanEntity.toDomain(exercises: List<Exercise>) = WorkoutPlan(
    id = id, name = name, description = description, level = level, goalType = goalType, exercises = exercises
)
fun ExerciseEntity.toDomain() = Exercise(
    id = id, name = name, muscleGroup = muscleGroup, category = category,
    sets = sets, reps = reps, restSeconds = restSeconds, instructions = instructions
)
