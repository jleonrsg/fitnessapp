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
    // v5 (Sprint E): DailyMealSelectionEntity + mealType/goalType en RecipeEntity.
    // fallbackToDestructiveMigration activo hasta release.
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract val workoutDao: WorkoutDao
    abstract val nutritionDao: NutritionDao
    abstract val trackingDao: TrackingDao
}
