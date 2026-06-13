import { z } from 'zod';

export const photoTypeEnum = z.enum(['FRONT', 'BACK', 'SIDE', 'OTHER']);

/**
 * El body llega como multipart/form-data (multer): todos los campos son strings,
 * por eso usamos z.coerce y validamos que los JSON sean parseables.
 * photoTypes: JSON array (ej: '["FRONT","BACK","SIDE"]') alineado con el orden de las fotos.
 */
export const trackingEntrySchema = z.object({
  weightKg: z.coerce.number().min(20, 'Peso mínimo 20kg').max(400, 'Peso máximo 400kg'),
  note: z.string().max(500).optional(),
  measurements: z.string().optional().refine(
    (s) => { if (!s) return true; try { JSON.parse(s); return true; } catch { return false; } },
    { message: 'measurements debe ser un JSON válido' }
  ),
  photoTypes: z.string().optional().refine(
    (s) => {
      if (!s) return true;
      try {
        const arr = JSON.parse(s);
        return Array.isArray(arr) && arr.every((t) => photoTypeEnum.safeParse(t).success);
      } catch { return false; }
    },
    { message: 'photoTypes debe ser un JSON array de FRONT|BACK|SIDE|OTHER' }
  )
});
