import { Request, Response, NextFunction } from 'express';
import { prisma } from '../lib/prisma';
import { AuthRequest } from '../middleware/auth.middleware';

/**
 * Sprint C: al devolver ejercicios, enriquece imageUrls desde ExerciseCatalog
 * usando catalogSourceId como clave de busqueda. Si el ejercicio ya tiene
 * imageUrls en BD (rellenas en el seed) las devuelve directamente sin JOIN.
 */

// GET /api/workouts?goal=&level=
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

    // Enriquecer imageUrls para ejercicios que las tengan vacias
    const plansEnriched = await Promise.all(
      plans.map(async (plan) => ({
        ...plan,
        exercises: await enrichExercises(plan.exercises)
      }))
    );

    res.status(200).json({ success: true, count: plansEnriched.length, data: plansEnriched });
  } catch (error) {
    next(error);
  }
};

// GET /api/workouts/:id
export const getWorkoutPlanById = async (req: Request, res: Response, next: NextFunction) => {
  try {
    const { id } = req.params;
    const plan = await prisma.workoutPlan.findUnique({
      where: { id },
      include: { exercises: true }
    });

    if (!plan) return res.status(404).json({ success: false, message: 'Plan no encontrado' });

    const planEnriched = {
      ...plan,
      exercises: await enrichExercises(plan.exercises)
    };

    res.status(200).json({ success: true, data: planEnriched });
  } catch (error) {
    next(error);
  }
};

// POST /api/workouts/sessions
export const logWorkoutSession = async (req: AuthRequest, res: Response, next: NextFunction) => {
  try {
    const userId = req.user?.id;
    if (!userId) return res.status(401).json({ success: false, message: 'No autorizado' });

    const { planId, durationMin, setLogs } = req.body as {
      planId: string;
      durationMin: number;
      setLogs?: Array<{
        exerciseId: string; exerciseName: string; setNumber: number;
        reps: number; weightKg: number; setType: 'NORMAL' | 'TOP_SET' | 'BACK_OFF'; completed: boolean;
      }>;
    };

    const session = await prisma.workoutSession.create({
      data: {
        userId,
        planId,
        durationMin,
        ...(setLogs && setLogs.length > 0 ? { setLogs: { create: setLogs } } : {})
      },
      include: { setLogs: true }
    });

    res.status(201).json({ success: true, data: session });
  } catch (error) {
    next(error);
  }
};

// GET /api/workouts/sessions
export const getUserSessions = async (req: AuthRequest, res: Response, next: NextFunction) => {
  try {
    const userId = req.user?.id;
    if (!userId) return res.status(401).json({ success: false, message: 'No autorizado' });

    const sessions = await prisma.workoutSession.findMany({
      where: { userId },
      include: {
        plan: true,
        setLogs: { orderBy: [{ exerciseId: 'asc' }, { setNumber: 'asc' }] }
      },
      orderBy: { date: 'desc' }
    });

    res.status(200).json({ success: true, count: sessions.length, data: sessions });
  } catch (error) {
    next(error);
  }
};

// ── Helper ────────────────────────────────────────────────────────────────────

type ExerciseWithImages = {
  id: string;
  catalogSourceId: string | null;
  imageUrls: string[];
  [key: string]: unknown;
};

/**
 * Para cada ejercicio:
 * 1. Si ya tiene imageUrls en BD -> devolverlas directamente (seed las relleno)
 * 2. Si tiene catalogSourceId pero imageUrls vacio -> buscar en ExerciseCatalog
 * 3. Si no tiene nada -> array vacio
 */
async function enrichExercises(exercises: ExerciseWithImages[]) {
  // Recoger los catalogSourceIds que necesiten lookup (imageUrls vacio)
  const needsLookup = exercises.filter(
    (ex) => ex.catalogSourceId && ex.imageUrls.length === 0
  );

  let catalogMap: Record<string, string[]> = {};
  if (needsLookup.length > 0) {
    const sourceIds = needsLookup.map((ex) => ex.catalogSourceId as string);
    const catalogEntries = await prisma.exerciseCatalog.findMany({
      where: { sourceId: { in: sourceIds }, source: 'free-exercise-db' },
      select: { sourceId: true, imageUrls: true }
    });
    catalogMap = Object.fromEntries(catalogEntries.map((e) => [e.sourceId, e.imageUrls]));
  }

  return exercises.map((ex) => ({
    ...ex,
    imageUrls:
      ex.imageUrls.length > 0
        ? ex.imageUrls
        : ex.catalogSourceId
        ? (catalogMap[ex.catalogSourceId] ?? [])
        : []
  }));
}
