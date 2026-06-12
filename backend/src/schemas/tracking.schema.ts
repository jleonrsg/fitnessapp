import { z } from 'zod';

/**
 * El body llega como multipart/form-data (multer): todos los campos son strings,
 * por eso usamos z.coerce y validamos que measurements sea JSON parseable.
 */
export const trackingEntrySchema = z.object({
  weightKg: z.coerce.number().min(20, 'Peso mínimo 20kg').max(400, 'Peso máximo 400kg'),
  note: z.string().max(500).optional(),
  measurements: z.string().optional().refine(
    (s) => {
      if (!s) return true;
      try { JSON.parse(s); return true; } catch { return false; }
    },
    { message: 'measurements debe ser un JSON válido' }
  )
});
