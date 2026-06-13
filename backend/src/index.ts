// Archivo principal del Backend
// ⚠️ env debe importarse PRIMERO: valida variables obligatorias y aborta si faltan
import { env } from './config/env';
import express from 'express';
import cors from 'cors';
import rateLimit from 'express-rate-limit';
import authRoutes from './routes/auth.routes';
import { errorHandler } from './middleware/error.middleware';
import { logger } from './utils/logger';

import workoutRoutes from './routes/workout.routes';
import nutritionRoutes from './routes/nutrition.routes';
import trackingRoutes from './routes/tracking.routes';
import exerciseRoutes from './routes/exercise.routes';
import checkinRoutes from './routes/checkin.routes';

const app = express();
const PORT = env.PORT;

// Middleware
app.use(cors());
app.use(express.json({ limit: '1mb' }));
app.use(express.urlencoded({ extended: true }));

// Rate limit global: 300 peticiones / 15 min por IP
app.use(rateLimit({
  windowMs: 15 * 60 * 1000,
  max: 300,
  standardHeaders: true,
  legacyHeaders: false,
  message: { success: false, message: 'Demasiadas peticiones, inténtalo más tarde.' }
}));

// Rutas
app.use('/api/auth', authRoutes);
app.use('/api/workouts', workoutRoutes);
app.use('/api/nutrition', nutritionRoutes);
app.use('/api/tracking', trackingRoutes);
app.use('/api/exercises', exerciseRoutes);   // Sprint 2: catálogo importado
app.use('/api/checkins', checkinRoutes);     // Sprint 3: revisiones periódicas

// Endpoint de salud
app.get('/health', (req, res) => {
  res.status(200).json({ status: 'OK', timestamp: new Date() });
});

// Middleware de manejo de errores global (debe ir al final)
app.use(errorHandler);

// Iniciar servidor
app.listen(PORT, () => {
  logger.info(`Servidor ejecutándose en http://localhost:${PORT}`);
});
