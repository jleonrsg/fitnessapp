import { Router } from 'express';
import { getWorkoutPlans, getWorkoutPlanById, logWorkoutSession, getUserSessions } from '../controllers/workout.controller';
import { authenticate } from '../middleware/auth.middleware';

const router = Router();

// Rutas de planes (Públicas o protegidas, asumimos protegidas)
router.use(authenticate);

router.route('/')
  .get(getWorkoutPlans);

router.route('/:id')
  .get(getWorkoutPlanById);

// Rutas de sesiones
router.route('/sessions')
  .post(logWorkoutSession)
  .get(getUserSessions);

export default router;
