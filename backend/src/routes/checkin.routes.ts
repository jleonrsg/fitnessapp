import { Router } from 'express';
import { createCheckIn, getCheckIns } from '../controllers/checkin.controller';
import { authenticate } from '../middleware/auth.middleware';
import { validate } from '../middleware/validate.middleware';
import { checkInSchema } from '../schemas/checkin.schema';

const router = Router();

router.use(authenticate);

router.route('/')
  .post(validate({ body: checkInSchema }), createCheckIn)
  .get(getCheckIns);

export default router;
