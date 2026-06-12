import { Request, Response, NextFunction } from 'express';
import bcrypt from 'bcrypt';
import jwt from 'jsonwebtoken';
import { prisma } from '../lib/prisma';
import { env } from '../config/env';

/**
 * Estrategia de tokens (Sprint 1):
 * - Access token:  1h, firmado con JWT_SECRET
 * - Refresh token: 30d, firmado con JWT_REFRESH_SECRET (stateless)
 * El cliente renueva vía POST /api/auth/refresh cuando recibe 401.
 */
const generateAccessToken = (id: string, email: string) =>
  jwt.sign({ id, email }, env.JWT_SECRET, { expiresIn: '1h' });

const generateRefreshToken = (id: string, email: string) =>
  jwt.sign({ id, email, type: 'refresh' }, env.JWT_REFRESH_SECRET, { expiresIn: '30d' });

export const register = async (req: Request, res: Response, next: NextFunction) => {
  try {
    const { email, password, name, age, heightCm, targetWeightKg, goalType } = req.body;

    const existingUser = await prisma.user.findUnique({ where: { email } });
    if (existingUser) {
      return res.status(400).json({ success: false, message: 'El usuario ya existe' });
    }

    const salt = await bcrypt.genSalt(10);
    const passwordHash = await bcrypt.hash(password, salt);

    const user = await prisma.user.create({
      data: {
        email,
        passwordHash,
        name,
        age,
        heightCm,
        targetWeightKg,
        goalType: goalType || 'MAINTENANCE'
      }
    });

    res.status(201).json({
      success: true,
      token: generateAccessToken(user.id, user.email),
      refreshToken: generateRefreshToken(user.id, user.email),
      user: { id: user.id, name: user.name, email: user.email, goalType: user.goalType }
    });
  } catch (error) {
    next(error);
  }
};

export const login = async (req: Request, res: Response, next: NextFunction) => {
  try {
    const { email, password } = req.body;
    const user = await prisma.user.findUnique({ where: { email } });

    if (!user) {
      return res.status(401).json({ success: false, message: 'Credenciales inválidas' });
    }

    const isMatch = await bcrypt.compare(password, user.passwordHash);
    if (!isMatch) {
      return res.status(401).json({ success: false, message: 'Credenciales inválidas' });
    }

    res.status(200).json({
      success: true,
      token: generateAccessToken(user.id, user.email),
      refreshToken: generateRefreshToken(user.id, user.email),
      user: { id: user.id, name: user.name, email: user.email, goalType: user.goalType }
    });
  } catch (error) {
    next(error);
  }
};

export const refresh = async (req: Request, res: Response, next: NextFunction) => {
  try {
    const { refreshToken } = req.body;

    let decoded: { id: string; email: string; type?: string };
    try {
      decoded = jwt.verify(refreshToken, env.JWT_REFRESH_SECRET) as typeof decoded;
    } catch {
      return res.status(401).json({ success: false, message: 'Refresh token inválido o expirado' });
    }

    if (decoded.type !== 'refresh') {
      return res.status(401).json({ success: false, message: 'Token no válido para refresco' });
    }

    // Comprobar que el usuario sigue existiendo
    const user = await prisma.user.findUnique({ where: { id: decoded.id } });
    if (!user) {
      return res.status(401).json({ success: false, message: 'Usuario no encontrado' });
    }

    res.status(200).json({
      success: true,
      token: generateAccessToken(user.id, user.email),
      refreshToken: generateRefreshToken(user.id, user.email)
    });
  } catch (error) {
    next(error);
  }
};
