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
