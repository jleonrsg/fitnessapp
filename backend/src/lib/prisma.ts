import { PrismaClient } from '@prisma/client';

/**
 * Instancia única de PrismaClient para toda la aplicación.
 * Antes cada controller creaba la suya (4 pools de conexión).
 * Importar siempre desde aquí: `import { prisma } from '../lib/prisma';`
 */
export const prisma = new PrismaClient();
