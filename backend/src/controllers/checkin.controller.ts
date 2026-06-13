import { Response, NextFunction } from 'express';
import { prisma } from '../lib/prisma';
import { AuthRequest } from '../middleware/auth.middleware';

// POST /api/checkins — formulario de revisión periódica (Sprint 3)
export const createCheckIn = async (req: AuthRequest, res: Response, next: NextFunction) => {
  try {
    const userId = req.user?.id;
    if (!userId) return res.status(401).json({ success: false, message: 'No autorizado' });

    const { trainingScore, trainingNotes, nutritionScore, nutritionNotes, fastingWeightKg, avgDailySteps, sleepQuality } = req.body;

    const checkIn = await prisma.checkIn.create({
      data: { userId, trainingScore, trainingNotes, nutritionScore, nutritionNotes, fastingWeightKg, avgDailySteps, sleepQuality }
    });

    res.status(201).json({ success: true, data: checkIn });
  } catch (error) {
    next(error);
  }
};

// GET /api/checkins — historial de revisiones del usuario
export const getCheckIns = async (req: AuthRequest, res: Response, next: NextFunction) => {
  try {
    const userId = req.user?.id;
    if (!userId) return res.status(401).json({ success: false, message: 'No autorizado' });

    const checkIns = await prisma.checkIn.findMany({
      where: { userId },
      orderBy: { date: 'desc' }
    });

    res.status(200).json({ success: true, count: checkIns.length, data: checkIns });
  } catch (error) {
    next(error);
  }
};
