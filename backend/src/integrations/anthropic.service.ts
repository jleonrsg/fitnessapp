import { logger } from '../utils/logger';

export interface AIAnalysisResult {
  feedback: string;
  progressScore: number;
  recommendations: string[];
}

export const analyzeProgressWithClaude = async (
  currentWeight: number,
  previousWeight: number | null,
  measurements: any,
  photoUrl: string,
  goalType: string
): Promise<AIAnalysisResult> => {
  logger.info(`Llamando a Anthropic API para analizar progreso (Obj: ${goalType})`);
  
  // Aquí se usaría @anthropic-ai/sdk y se le pasarían las imágenes en base64 o url
  // a Claude-3-Haiku o Sonnet con system prompts específicos.
  // Simularemos la respuesta para el prototipo.
  
  const diff = previousWeight ? previousWeight - currentWeight : 0;
  let feedback = 'Es tu primer registro, sigue así.';
  let score = 50;
  
  if (previousWeight) {
    if (goalType === 'DEFICIT') {
      if (diff > 0) {
        feedback = `¡Excelente progreso! Has bajado ${diff}kg. Tus medidas se ven más ajustadas.`;
        score = 85;
      } else {
        feedback = `Tu peso se mantiene. Recuerda ajustar tu déficit calórico y mantenerte activo.`;
        score = 60;
      }
    } else if (goalType === 'SURPLUS') {
      if (diff < 0) {
        feedback = `Has subido ${Math.abs(diff)}kg. Observo mayor volumen en tu desarrollo muscular.`;
        score = 85;
      } else {
        feedback = `Debes aumentar tu ingesta para lograr tu superávit.`;
        score = 55;
      }
    }
  }

  return {
    feedback,
    progressScore: score,
    recommendations: [
      'Mantén tu hidratación por encima de 2L',
      'Asegúrate de dormir 7-8h',
      'No olvides registrar todas tus comidas'
    ]
  };
};
