import { Router } from 'express';
import rateLimit from 'express-rate-limit';
import { register, login, refresh } from '../controllers/auth.controller';
import { authenticate, AuthRequest } from '../middleware/auth.middleware';
import { validate } from '../middleware/validate.middleware';
import { registerSchema, loginSchema, refreshSchema } from '../schemas/auth.schema';

const router = Router();

// Rate limit estricto en auth: mitiga fuerza bruta de credenciales
const authLimiter = rateLimit({
  windowMs: 15 * 60 * 1000, // 15 min
  max: 10,
  standardHeaders: true,
  legacyHeaders: false,
  message: { success: false, message: 'Demasiados intentos. Inténtalo de nuevo en 15 minutos.' }
});

router.post('/register', authLimiter, validate({ body: registerSchema }), register);
router.post('/login', authLimiter, validate({ body: loginSchema }), login);
router.post('/refresh', authLimiter, validate({ body: refreshSchema }), refresh);

// Endpoint de prueba que requiere autenticación
router.get('/me', authenticate, (req: AuthRequest, res) => {
  res.json({ success: true, user: req.user });
});

export default router;
