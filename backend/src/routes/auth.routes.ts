import { Router } from 'express';
import { register, login } from '../controllers/auth.controller';
import { authenticate, AuthRequest } from '../middleware/auth.middleware';

const router = Router();

router.post('/register', register);
router.post('/login', login);

// Endpoint de prueba que requiere autenticación
router.get('/me', authenticate, (req: AuthRequest, res) => {
  res.json({ success: true, user: req.user });
});

export default router;
