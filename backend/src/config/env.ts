import dotenv from 'dotenv';

dotenv.config();

/**
 * Configuración de entorno validada al arrancar.
 * Si falta una variable crítica, el servidor NO arranca.
 * Esto elimina el fallback inseguro `process.env.JWT_SECRET || 'secret'`.
 */
const required = (name: string): string => {
  const value = process.env[name];
  if (!value || value.trim() === '') {
    // eslint-disable-next-line no-console
    console.error(`[FATAL] Falta la variable de entorno obligatoria: ${name}`);
    process.exit(1);
  }
  return value;
};

export const env = {
  NODE_ENV: process.env.NODE_ENV || 'development',
  PORT: parseInt(process.env.PORT || '3000', 10),
  DATABASE_URL: required('DATABASE_URL'),
  JWT_SECRET: required('JWT_SECRET'),
  JWT_REFRESH_SECRET: required('JWT_REFRESH_SECRET'),
  // Opcionales (integraciones aún simuladas)
  ANTHROPIC_API_KEY: process.env.ANTHROPIC_API_KEY || '',
  AWS_S3_BUCKET: process.env.AWS_S3_BUCKET || '',
};
