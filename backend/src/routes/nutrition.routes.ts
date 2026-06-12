import { Router } from 'express';
import { getMyNutritionPlan, generateNutritionPlan, logDailyNutrition } from '../controllers/nutrition.controller';
import { authenticate } from '../middleware/auth.middleware';
import { validate } from '../middleware/validate.middleware';
import { generatePlanSchema, logNutritionSchema } from '../schemas/nutrition.schema';

const router = Router();

router.use(authenticate);

// Planes
router.route('/')
  .get(getMyNutritionPlan)
  .post(validate({ body: generatePlanSchema }), generateNutritionPlan);

// Registro diario
router.route('/log')
  .post(validate({ body: logNutritionSchema }), logDailyNutrition);

export default router;
