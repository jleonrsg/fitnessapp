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
    // v4 (Sprint C): ExerciseEntity añade imageUrlsStr.
    // fallbackToDestructiveMigration activo hasta release (no hay datos reales que conservar).
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract val workoutDao: WorkoutDao
    abstract val nutritionDao: NutritionDao
    abstract val trackingDao: TrackingDao
}
