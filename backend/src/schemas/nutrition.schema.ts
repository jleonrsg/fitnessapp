import { z } from 'zod';
import { goalTypeEnum } from './auth.schema';

export const generatePlanSchema = z.object({
  calorieGoal: z.coerce.number().int().min(800, 'Mínimo 800 kcal').max(6000, 'Máximo 6000 kcal'),
  goalType: goalTypeEnum
});

export const logNutritionSchema = z.object({
  date: z.string().datetime({ message: 'date debe ser ISO 8601' }),
  mealId: z.string().uuid('mealId debe ser un UUID'),
  calories: z.coerce.number().positive().max(5000)
});

// Sprint 2: filtrado del banco de recetas
export const recipesQuerySchema = z.object({
  goal: goalTypeEnum.optional()
});

// Sprint 4: generador de recetas IA por macros restantes
export const generateAiRecipeSchema = z.object({
  goalType: goalTypeEnum,
  targetCalories: z.coerce.number().int().min(100).max(2000),
  targetProtein: z.coerce.number().min(0).max(150).optional(),
  targetCarbs: z.coerce.number().min(0).max(250).optional(),
  targetFats: z.coerce.number().min(0).max(120).optional(),
  preferences: z.string().max(200).optional()
});
