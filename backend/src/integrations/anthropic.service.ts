import { z } from 'zod';
import { env } from '../config/env';
import { logger } from '../utils/logger';

export interface AIAnalysisResult {
  feedback: string;
  progressScore: number;
  recommendations: string[];
}

const ANTHROPIC_URL = 'https://api.anthropic.com/v1/messages';
const MODEL = 'claude-haiku-4-5';

// ─────────────────────────────────────────────
// Validación Zod de las salidas del modelo
// ─────────────────────────────────────────────
const analysisSchema = z.object({
  feedback: z.string().min(10).max(600),
  progressScore: z.number().int().min(0).max(100),
  recommendations: z.array(z.string().min(3).max(200)).min(1).max(5)
});

export const aiRecipeSchema = z.object({
  name: z.string().min(4).max(120),
  ingredients: z.array(z.string().min(2).max(120)).min(2).max(15),
  instructions: z.string().min(20).max(1200),
  prepTimeMin: z.number().int().min(3).max(120),
  calories: z.number().min(50).max(2000),
  protein: z.number().min(0).max(150),
  carbs: z.number().min(0).max(250),
  fats: z.number().min(0).max(120)
});
export type AIRecipe = z.infer<typeof aiRecipeSchema>;

// ─────────────────────────────────────────────
// Helpers
// ─────────────────────────────────────────────

/** Extrae el primer objeto JSON del texto del modelo (tolera ```json fences). */
function extractJson(text: string): unknown {
  const clean = text.replace(/```json|```/g, '').trim();
  const start = clean.indexOf('{');
  const end = clean.lastIndexOf('}');
  if (start === -1 || end === -1) throw new Error('La respuesta del modelo no contiene JSON');
  return JSON.parse(clean.slice(start, end + 1));
}

async function callClaude(system: string, userPrompt: string): Promise<string> {
  const res = await fetch(ANTHROPIC_URL, {
    method: 'POST',
    headers: {
      'x-api-key': env.ANTHROPIC_API_KEY,
      'anthropic-version': '2023-06-01',
      'content-type': 'application/json'
    },
    body: JSON.stringify({
      model: MODEL,
      max_tokens: 1024,
      system,
      messages: [{ role: 'user', content: userPrompt }]
    })
  });

  if (!res.ok) {
    const body = await res.text();
    throw new Error(`Anthropic API ${res.status}: ${body.slice(0, 200)}`);
  }
  const data: any = await res.json();
  return (data.content || [])
    .filter((b: any) => b.type === 'text')
    .map((b: any) => b.text)
    .join('\n');
}

// ─────────────────────────────────────────────
// Análisis de progreso (fallback: reglas)
// ─────────────────────────────────────────────

function ruleBasedAnalysis(currentWeight: number, previousWeight: number | null, goalType: string): AIAnalysisResult {
  const diff = previousWeight ? +(previousWeight - currentWeight).toFixed(1) : 0;
  let feedback = 'Es tu primer registro, sigue así.';
  let score = 50;

  if (previousWeight) {
    if (goalType === 'DEFICIT') {
      if (diff > 0) { feedback = `¡Excelente progreso! Has bajado ${diff}kg.`; score = 85; }
      else { feedback = 'Tu peso se mantiene. Revisa tu déficit calórico y tu actividad diaria.'; score = 60; }
    } else if (goalType === 'SURPLUS') {
      if (diff < 0) { feedback = `Has subido ${Math.abs(diff)}kg. Buen avance hacia tu objetivo de volumen.`; score = 85; }
      else { feedback = 'Debes aumentar tu ingesta para lograr tu superávit.'; score = 55; }
    } else {
      feedback = Math.abs(diff) <= 0.5
        ? 'Peso estable, perfecto para tu objetivo de mantenimiento.'
        : `Variación de ${Math.abs(diff)}kg. Vigila la tendencia las próximas semanas.`;
      score = Math.abs(diff) <= 0.5 ? 80 : 65;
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
}

export const analyzeProgressWithClaude = async (
  currentWeight: number,
  previousWeight: number | null,
  measurements: any,
  photoUrl: string,
  goalType: string
): Promise<AIAnalysisResult> => {
  if (!env.ANTHROPIC_API_KEY) {
    logger.info('ANTHROPIC_API_KEY no configurada → análisis basado en reglas');
    return ruleBasedAnalysis(currentWeight, previousWeight, goalType);
  }

  try {
    logger.info(`Anthropic API: analizando progreso (objetivo: ${goalType})`);
    const system =
      'Eres un entrenador personal y nutricionista. Analizas el progreso físico de un usuario de una app fitness. ' +
      'Respondes SIEMPRE y ÚNICAMENTE con un objeto JSON válido, sin texto adicional ni markdown, con esta forma exacta: ' +
      '{"feedback": string (es-ES, 2-3 frases, tono motivador y honesto), "progressScore": int 0-100, "recommendations": [3 strings accionables en es-ES]}';

    const user = JSON.stringify({
      objetivo: goalType,
      pesoActualKg: currentWeight,
      pesoAnteriorKg: previousWeight,
      medidasCm: measurements ?? null
    });

    const text = await callClaude(system, `Datos del registro quincenal del usuario: ${user}`);
    const parsed = analysisSchema.parse(extractJson(text));
    return parsed;
  } catch (e) {
    logger.warn(`Fallo en Anthropic API (${(e as Error).message}) → fallback a reglas`);
    return ruleBasedAnalysis(currentWeight, previousWeight, goalType);
  }
};

// ─────────────────────────────────────────────
// Sprint 4: generador de recetas por macros restantes
// ─────────────────────────────────────────────

export interface RecipeTargets {
  goalType: string;
  targetCalories: number;
  targetProtein?: number;
  targetCarbs?: number;
  targetFats?: number;
  preferences?: string;
}

export const generateRecipeWithClaude = async (t: RecipeTargets): Promise<AIRecipe> => {
  if (!env.ANTHROPIC_API_KEY) {
    throw Object.assign(new Error('Generación IA no disponible: configura ANTHROPIC_API_KEY en el backend'), { statusCode: 503 });
  }

  const system =
    'Eres un nutricionista deportivo español. Creas recetas realistas con ingredientes comunes en España, ajustadas a unos macros objetivo. ' +
    'Respondes SIEMPRE y ÚNICAMENTE con un objeto JSON válido, sin texto adicional ni markdown, con esta forma exacta: ' +
    '{"name": string es-ES, "ingredients": [strings con cantidades], "instructions": string es-ES, "prepTimeMin": int, ' +
    '"calories": number, "protein": number (g), "carbs": number (g), "fats": number (g)}. ' +
    'Las calorías y macros declarados deben ser coherentes con los ingredientes y acercarse al objetivo (±10%).';

  const user =
    `Crea una receta para objetivo ${t.goalType} con aproximadamente ${t.targetCalories} kcal` +
    (t.targetProtein ? `, ${t.targetProtein}g de proteína` : '') +
    (t.targetCarbs ? `, ${t.targetCarbs}g de carbohidratos` : '') +
    (t.targetFats ? `, ${t.targetFats}g de grasas` : '') +
    (t.preferences ? `. Preferencias del usuario: ${t.preferences}` : '') + '.';

  const text = await callClaude(system, user);
  return aiRecipeSchema.parse(extractJson(text));
};
