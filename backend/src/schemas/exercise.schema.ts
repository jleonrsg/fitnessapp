import { z } from 'zod';
import { levelEnum } from './workout.schema';

export const workoutCategoryEnum = z.enum(['PUSH', 'PULL', 'LEGS', 'SHOULDERS', 'ARMS']);

export const catalogQuerySchema = z.object({
  category: workoutCategoryEnum.optional(),
  muscle: z.string().min(2).max(40).optional(),
  level: levelEnum.optional(),
  q: z.string().min(2).max(60).optional(),
  page: z.coerce.number().int().min(1).default(1),
  limit: z.coerce.number().int().min(1).max(50).default(20)
});

export const catalogIdParamSchema = z.object({
  id: z.string().uuid('id debe ser un UUID')
});
