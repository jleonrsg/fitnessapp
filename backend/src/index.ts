// Archivo principal del Backend
// ⚠️ env debe importarse PRIMERO: valida variables obligatorias y aborta si faltan
import { env } from './config/env';
import express from 'express';
import cors from 'cors';
import authRoutes from './routes/auth.routes';
import { errorHandler } from './middleware/error.middleware';
import { logger } from './utils/logger';

import workoutRoutes from './routes/workout.routes';
import nutritionRoutes from './routes/nutrition.routes';
import trackingRoutes from './routes/tracking.routes';

const app = express();
const PORT = env.PORT;

// Middleware
app.use(cors());
app.use(express.json());
app.use(express.urlencoded({ extended: true }));

// Rutas
app.use('/api/auth', authRoutes);
app.use('/api/workouts', workoutRoutes);
app.use('/api/nutrition', nutritionRoutes);
app.use('/api/tracking', trackingRoutes);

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
