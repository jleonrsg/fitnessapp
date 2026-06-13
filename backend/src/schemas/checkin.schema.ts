import { z } from 'zod';

export const checkInSchema = z.object({
  trainingScore: z.coerce.number().int().min(1).max(10),
  trainingNotes: z.string().max(1000).optional(),
  nutritionScore: z.coerce.number().int().min(1).max(10),
  nutritionNotes: z.string().max(1000).optional(),
  fastingWeightKg: z.coerce.number().min(20).max(400).optional(),
  avgDailySteps: z.coerce.number().int().min(0).max(100000).optional(),
  sleepQuality: z.coerce.number().int().min(1).max(5).optional()
});
