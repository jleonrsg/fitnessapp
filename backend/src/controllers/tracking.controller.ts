import { Response, NextFunction } from 'express';
import { prisma } from '../lib/prisma';
import { AuthRequest } from '../middleware/auth.middleware';
import { uploadToS3 } from '../integrations/s3.service';
import { analyzeProgressWithClaude } from '../integrations/anthropic.service';

export const addTrackingEntry = async (req: AuthRequest, res: Response, next: NextFunction) => {
  try {
    const userId = req.user?.id;
    if (!userId) return res.status(401).json({ success: false, message: 'No autorizado' });

    // Body ya validado y coercido por Zod
    const { weightKg, measurements, note, photoTypes } = req.body as {
      weightKg: number;
      measurements?: string;
      note?: string;
      photoTypes?: string;
    };
    const parsedMeasurements = measurements ? JSON.parse(measurements) : null;
    const types: string[] = photoTypes ? JSON.parse(photoTypes) : [];

    // Subir fotos a S3
    const photoUrls: string[] = [];
    if (req.files && Array.isArray(req.files)) {
      for (const file of req.files) {
        const url = await uploadToS3(file);
        photoUrls.push(url);
      }
    }

    // Sprint 3: metadatos de fotos para el comparador (tipo alineado por orden; OTHER si falta)
    const photosMeta = photoUrls.map((url, i) => ({ url, type: types[i] ?? 'OTHER' }));

    // Obtener usuario para conocer objetivo
    const user = await prisma.user.findUnique({ where: { id: userId } });

    // Obtener entrada anterior para comparar
    const previousEntry = await prisma.trackingEntry.findFirst({
      where: { userId },
      orderBy: { date: 'desc' }
    });

    const prevWeight = previousEntry ? previousEntry.weightKg : null;

    // Análisis IA (Claude real si hay API key; reglas si no)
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
        photosMeta: photosMeta.length > 0 ? photosMeta : undefined,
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
