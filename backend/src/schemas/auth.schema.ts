import { z } from 'zod';

export const goalTypeEnum = z.enum(['DEFICIT', 'SURPLUS', 'MAINTENANCE']);

export const registerSchema = z.object({
  email: z.string().email('Email inválido'),
  password: z.string().min(8, 'La contraseña debe tener al menos 8 caracteres').max(72),
  name: z.string().min(2, 'Nombre demasiado corto').max(80),
  age: z.coerce.number().int().min(14).max(100).optional(),
  heightCm: z.coerce.number().min(100).max(250).optional(),
  targetWeightKg: z.coerce.number().min(30).max(300).optional(),
  goalType: goalTypeEnum.optional()
});

export const loginSchema = z.object({
  email: z.string().email('Email inválido'),
  password: z.string().min(1, 'Contraseña requerida')
});

export const refreshSchema = z.object({
  refreshToken: z.string().min(10, 'Refresh token requerido')
});
