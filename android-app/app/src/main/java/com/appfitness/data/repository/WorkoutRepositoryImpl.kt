package com.appfitness.data.repository

import com.appfitness.data.local.ExerciseEntity
import com.appfitness.data.local.WorkoutDao
import com.appfitness.data.local.WorkoutPlanEntity
import com.appfitness.data.local.WorkoutSessionEntity
import com.appfitness.data.remote.LogSessionRequest
import com.appfitness.data.remote.SetLogDto
import com.appfitness.data.remote.WorkoutApi
import com.appfitness.domain.model.Exercise
import com.appfitness.domain.model.SetLogInput
import com.appfitness.domain.model.WorkoutPlan
import com.appfitness.domain.repository.WorkoutRepository
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class WorkoutRepositoryImpl(
    private val dao: WorkoutDao,
    private val api: WorkoutApi
) : WorkoutRepository {

    private val gson = Gson()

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

    override suspend fun logSession(planId: String, durationMin: Int, setLogs: List<SetLogInput>): Boolean {
        val sessionId = UUID.randomUUID().toString()
        val session = WorkoutSessionEntity(
            id = sessionId,
            planId = planId,
            date = System.currentTimeMillis(),
            durationMin = durationMin,
            setLogsJson = if (setLogs.isEmpty()) null else gson.toJson(setLogs)
        )
        dao.insertSession(session)

        return try {
            val res = api.logSession(LogSessionRequest(planId, durationMin, setLogs.toDto()))
            if (res.success) {
                dao.markSessionSynced(sessionId)
            }
            true
        } catch (e: Exception) {
            // Quedará isSynced = false para sincronización posterior
            true
        }
    }

    override suspend fun syncOfflineSessions() {
        val unsynced = dao.getUnsyncedSessions()
        for (session in unsynced) {
            try {
                val setLogs: List<SetLogInput> = session.setLogsJson?.let {
                    gson.fromJson(it, Array<SetLogInput>::class.java).toList()
                } ?: emptyList()
                val res = api.logSession(LogSessionRequest(session.planId, session.durationMin, setLogs.toDto()))
                if (res.success) {
                    dao.markSessionSynced(session.id)
                }
            } catch (e: Exception) {
                // Falla red, intentarlo en la próxima ejecución
            }
        }
    }

    private fun List<SetLogInput>.toDto(): List<SetLogDto>? =
        if (isEmpty()) null else map {
            SetLogDto(it.exerciseId, it.exerciseName, it.setNumber, it.reps, it.weightKg, it.setType, it.completed)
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
