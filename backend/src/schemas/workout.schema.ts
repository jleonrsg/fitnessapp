import { z } from 'zod';
import { goalTypeEnum } from './auth.schema';

export const levelEnum = z.enum(['BEGINNER', 'INTERMEDIATE', 'ADVANCED']);
export const setTypeEnum = z.enum(['NORMAL', 'TOP_SET', 'BACK_OFF']);

export const plansQuerySchema = z.object({
  goal: goalTypeEnum.optional(),
  level: levelEnum.optional()
});

const setLogSchema = z.object({
  exerciseId: z.string().uuid('exerciseId debe ser un UUID'),
  exerciseName: z.string().min(2).max(120),
  setNumber: z.coerce.number().int().min(1).max(20),
  reps: z.coerce.number().int().min(0).max(200),
  weightKg: z.coerce.number().min(0).max(600),
  setType: setTypeEnum.default('NORMAL'),
  completed: z.coerce.boolean().default(true)
});

export const logSessionSchema = z.object({
  planId: z.string().uuid('planId debe ser un UUID'),
  durationMin: z.coerce.number().int().positive().max(600),
  // Sprint 3: series reales registradas durante la sesión (opcional, retrocompatible)
  setLogs: z.array(setLogSchema).max(200).optional()
});

export const planIdParamSchema = z.object({
  id: z.string().uuid('id debe ser un UUID')
});
