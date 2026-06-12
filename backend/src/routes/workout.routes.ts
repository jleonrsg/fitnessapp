import { Router } from 'express';
import { getWorkoutPlans, getWorkoutPlanById, logWorkoutSession, getUserSessions } from '../controllers/workout.controller';
import { authenticate } from '../middleware/auth.middleware';
import { validate } from '../middleware/validate.middleware';
import { plansQuerySchema, logSessionSchema, planIdParamSchema } from '../schemas/workout.schema';

const router = Router();

router.use(authenticate);

// ⚠️ IMPORTANTE: las rutas estáticas (/sessions) deben registrarse ANTES
// que las paramétricas (/:id).
router.route('/sessions')
  .post(validate({ body: logSessionSchema }), logWorkoutSession)
  .get(getUserSessions);

router.route('/')
  .get(validate({ query: plansQuerySchema }), getWorkoutPlans);

router.route('/:id')
  .get(validate({ params: planIdParamSchema }), getWorkoutPlanById);

export default router;
