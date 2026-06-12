import { Router } from 'express';
import multer from 'multer';
import { addTrackingEntry, getTrackingHistory } from '../controllers/tracking.controller';
import { authenticate } from '../middleware/auth.middleware';
import { validate } from '../middleware/validate.middleware';
import { trackingEntrySchema } from '../schemas/tracking.schema';

const router = Router();

// Multer endurecido (Sprint 1): límite de tamaño y filtro de MIME.
// Antes: memoryStorage sin límites → riesgo de DoS por subida de archivos enormes.
const ALLOWED_MIME = new Set(['image/jpeg', 'image/png', 'image/webp']);

const upload = multer({
  storage: multer.memoryStorage(),
  limits: {
    fileSize: 5 * 1024 * 1024, // 5 MB por foto
    files: 3
  },
  fileFilter: (_req, file, cb) => {
    if (ALLOWED_MIME.has(file.mimetype)) {
      cb(null, true);
    } else {
      cb(new Error(`Tipo de archivo no permitido: ${file.mimetype}. Usa JPEG, PNG o WebP.`));
    }
  }
});

router.use(authenticate);

router.route('/')
  // Orden: multer parsea el multipart → Zod valida el body → controller
  .post(upload.array('photos', 3), validate({ body: trackingEntrySchema }), addTrackingEntry)
  .get(getTrackingHistory);

export default router;
