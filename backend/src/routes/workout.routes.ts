import { Router } from 'express';
import { getWorkoutPlans, getWorkoutPlanById, logWorkoutSession, getUserSessions } from '../controllers/workout.controller';
import { authenticate } from '../middleware/auth.middleware';

const router = Router();

router.use(authenticate);

// ⚠️ IMPORTANTE: las rutas estáticas (/sessions) deben registrarse ANTES
// que las paramétricas (/:id). Si no, Express matchea GET /sessions
// contra /:id con id="sessions" y devuelve 404 (bug corregido en Sprint 0).
router.route('/sessions')
  .post(logWorkoutSession)
  .get(getUserSessions);

router.route('/')
  .get(getWorkoutPlans);

router.route('/:id')
  .get(getWorkoutPlanById);

export default router;
