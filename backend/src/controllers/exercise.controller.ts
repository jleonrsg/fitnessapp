import { Request, Response, NextFunction } from 'express';
import { Prisma } from '@prisma/client';
import { prisma } from '../lib/prisma';

// GET /api/exercises?category=&muscle=&level=&q=&page=&limit=
// Catálogo importado de wger / free-exercise-db (query validada por Zod)
export const getCatalog = async (req: Request, res: Response, next: NextFunction) => {
  try {
    const { category, muscle, level, q, page, limit } = req.query as unknown as {
      category?: string; muscle?: string; level?: string; q?: string; page: number; limit: number;
    };

    const where: Prisma.ExerciseCatalogWhereInput = {};
    if (category) where.category = category as any;
    if (level) where.level = level as any;
    if (muscle) where.primaryMuscle = { contains: muscle, mode: 'insensitive' };
    if (q) where.name = { contains: q, mode: 'insensitive' };

    const [total, items] = await Promise.all([
      prisma.exerciseCatalog.count({ where }),
      prisma.exerciseCatalog.findMany({
        where,
        orderBy: { name: 'asc' },
        skip: (page - 1) * limit,
        take: limit
      })
    ]);

    res.status(200).json({ success: true, count: total, page, pageSize: limit, data: items });
  } catch (error) {
    next(error);
  }
};

// GET /api/exercises/:id
export const getCatalogById = async (req: Request, res: Response, next: NextFunction) => {
  try {
    const item = await prisma.exerciseCatalog.findUnique({ where: { id: req.params.id } });
    if (!item) return res.status(404).json({ success: false, message: 'Ejercicio no encontrado' });
    res.status(200).json({ success: true, data: item });
  } catch (error) {
    next(error);
  }
};
