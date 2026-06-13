package com.appfitness.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        WorkoutPlanEntity::class,
        ExerciseEntity::class,
        WorkoutSessionEntity::class,
        NutritionPlanEntity::class,
        MealEntity::class,
        RecipeEntity::class,
        DailyLogEntity::class,
        TrackingEntryEntity::class
    ],
    // v3 (Sprint 3): workout_sessions.setLogsJson + tracking_entries.photoTypesStr.
    // En desarrollo usamos fallbackToDestructiveMigration (ver AppModule);
    // antes de release habrá que escribir migraciones reales.
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract val workoutDao: WorkoutDao
    abstract val nutritionDao: NutritionDao
    abstract val trackingDao: TrackingDao
}
