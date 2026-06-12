import { Response, NextFunction } from 'express';
import { prisma } from '../lib/prisma';
import { AuthRequest } from '../middleware/auth.middleware';
import { uploadToS3 } from '../integrations/s3.service';
import { analyzeProgressWithClaude } from '../integrations/anthropic.service';

export const addTrackingEntry = async (req: AuthRequest, res: Response, next: NextFunction) => {
  try {
    const userId = req.user?.id;
    if (!userId) return res.status(401).json({ success: false, message: 'No autorizado' });

    // Body ya validado y coercido por Zod (weightKg es number; measurements es JSON parseable)
    const { weightKg, measurements, note } = req.body as {
      weightKg: number;
      measurements?: string;
      note?: string;
    };
    const parsedMeasurements = measurements ? JSON.parse(measurements) : null;
    let photoUrls: string[] = [];

    // Subir fotos a S3
    if (req.files && Array.isArray(req.files)) {
      for (const file of req.files) {
        const url = await uploadToS3(file);
        photoUrls.push(url);
      }
    }

    // Obtener usuario para conocer objetivo
    const user = await prisma.user.findUnique({ where: { id: userId } });

    // Obtener entrada anterior para comparar
    const previousEntry = await prisma.trackingEntry.findFirst({
      where: { userId },
      orderBy: { date: 'desc' }
    });

    const prevWeight = previousEntry ? previousEntry.weightKg : null;

    // Llamar a IA para análisis
    const aiAnalysis = await analyzeProgressWithClaude(
      weightKg,
      prevWeight,
      parsedMeasurements,
      photoUrls[0] || '',
      user?.goalType || 'MAINTENANCE'
    );

    const newEntry = await prisma.trackingEntry.create({
      data: {
        userId,
        weightKg,
        photoUrls,
        measurements: parsedMeasurements,
        note,
        aiAnalysis: aiAnalysis as any
      }
    });

    res.status(201).json({ success: true, data: newEntry });
  } catch (error) {
    next(error);
  }
};

export const getTrackingHistory = async (req: AuthRequest, res: Response, next: NextFunction) => {
  try {
    const userId = req.user?.id;
    if (!userId) return res.status(401).json({ success: false, message: 'No autorizado' });

    const entries = await prisma.trackingEntry.findMany({
      where: { userId },
      orderBy: { date: 'desc' }
    });

    res.status(200).json({ success: true, count: entries.length, data: entries });
  } catch (error) {
    next(error);
  }
};
