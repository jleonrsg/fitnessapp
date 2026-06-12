import { z } from 'zod';
import { goalTypeEnum } from './auth.schema';

export const levelEnum = z.enum(['BEGINNER', 'INTERMEDIATE', 'ADVANCED']);

export const plansQuerySchema = z.object({
  goal: goalTypeEnum.optional(),
  level: levelEnum.optional()
});

export const logSessionSchema = z.object({
  planId: z.string().uuid('planId debe ser un UUID'),
  durationMin: z.coerce.number().int().positive().max(600)
});

export const planIdParamSchema = z.object({
  id: z.string().uuid('id debe ser un UUID')
});
