import { Request, Response, NextFunction } from 'express';
import { PrismaClient } from '@prisma/client';
import { AuthRequest } from '../middleware/auth.middleware';

const prisma = new PrismaClient();

// Obtener todos los planes — soporta filtrado por ?goal=SURPLUS&level=INTERMEDIATE
export const getWorkoutPlans = async (req: Request, res: Response, next: NextFunction) => {
  try {
    const { goal, level } = req.query;

    const where: Record<string, unknown> = {};
    if (goal) where.goalType = goal;
    if (level) where.level = level;

    const plans = await prisma.workoutPlan.findMany({
      where,
      include: { exercises: true }
    });
    res.status(200).json({ success: true, count: plans.length, data: plans });
  } catch (error) {
    next(error);
  }
};

// Obtener un plan de entrenamiento específico
export const getWorkoutPlanById = async (req: Request, res: Response, next: NextFunction) => {
  try {
    const { id } = req.params;
    const plan = await prisma.workoutPlan.findUnique({
      where: { id },
      include: { exercises: true }
    });

    if (!plan) return res.status(404).json({ success: false, message: 'Plan no encontrado' });

    res.status(200).json({ success: true, data: plan });
  } catch (error) {
    next(error);
  }
};

// Registrar una sesión de entrenamiento completada
export const logWorkoutSession = async (req: AuthRequest, res: Response, next: NextFunction) => {
  try {
    const userId = req.user?.id;
    if (!userId) return res.status(401).json({ success: false, message: 'No autorizado' });

    const { planId, durationMin } = req.body;

    const session = await prisma.workoutSession.create({
      data: {
        userId,
        planId,
        durationMin
      }
    });

    res.status(201).json({ success: true, data: session });
  } catch (error) {
    next(error);
  }
};

// Obtener el historial de sesiones del usuario
export const getUserSessions = async (req: AuthRequest, res: Response, next: NextFunction) => {
  try {
    const userId = req.user?.id;
    if (!userId) return res.status(401).json({ success: false, message: 'No autorizado' });

    const sessions = await prisma.workoutSession.findMany({
      where: { userId },
      include: {
        plan: true
      },
      orderBy: { date: 'desc' }
    });

    res.status(200).json({ success: true, count: sessions.length, data: sessions });
  } catch (error) {
    next(error);
  }
};
