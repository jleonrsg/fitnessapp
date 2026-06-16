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
        DailyMealSelectionEntity::class,
        TrackingEntryEntity::class
    ],
    // v6 (Sprint E+): imageUrl en RecipeEntity para banco de recetas con fotos.
    // fallbackToDestructiveMigration activo hasta release.
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract val workoutDao: WorkoutDao
    abstract val nutritionDao: NutritionDao
    abstract val trackingDao: TrackingDao
}
