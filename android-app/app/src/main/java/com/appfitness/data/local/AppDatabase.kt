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
    // v2: renombrado workout_plans.category → goalType.
    // En fase de desarrollo usamos fallbackToDestructiveMigration (ver AppModule);
    // antes de release habrá que escribir migraciones reales.
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract val workoutDao: WorkoutDao
    abstract val nutritionDao: NutritionDao
    abstract val trackingDao: TrackingDao
}
