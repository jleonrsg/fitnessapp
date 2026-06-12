import { Router } from 'express';
import { getMyNutritionPlan, generateNutritionPlan, logDailyNutrition } from '../controllers/nutrition.controller';
import { authenticate } from '../middleware/auth.middleware';

const router = Router();

router.use(authenticate);

// Planes
router.route('/')
  .get(getMyNutritionPlan)
  .post(generateNutritionPlan);

// Registro diario
router.route('/log')
  .post(logDailyNutrition);

export default router;
