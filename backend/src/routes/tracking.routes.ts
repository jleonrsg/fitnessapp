import { Router } from 'express';
import multer from 'multer';
import { addTrackingEntry, getTrackingHistory } from '../controllers/tracking.controller';
import { authenticate } from '../middleware/auth.middleware';

const router = Router();
const upload = multer({ storage: multer.memoryStorage() });

router.use(authenticate);

router.route('/')
  .post(upload.array('photos', 3), addTrackingEntry) // Hasta 3 fotos
  .get(getTrackingHistory);

export default router;
