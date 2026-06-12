/**
 * Seed script — AppFitness
 * Pobla la BD con WorkoutPlans, Exercises y Recipes reales
 * para los tres objetivos: DEFICIT, SURPLUS y MAINTENANCE.
 *
 * Ejecución:
 *   npx prisma db seed
 *   (requiere "prisma.seed" en package.json — ver abajo)
 *
 * Añadir a package.json:
 *   "prisma": { "seed": "ts-node prisma/seed.ts" }
 */

import { PrismaClient, GoalType, Level, WorkoutCategory, MealType } from '@prisma/client';
const prisma = new PrismaClient();

// ─────────────────────────────────────────────
// HELPERS
// ─────────────────────────────────────────────
type ExerciseInput = {
  name: string;
  muscleGroup: string;
  category: WorkoutCategory;
  sets: number;
  reps: string;
  restSeconds: number;
  instructions?: string;
};

async function createPlan(
  name: string,
  description: string,
  level: Level,
  goalType: GoalType,
  exercises: ExerciseInput[]
) {
  return prisma.workoutPlan.create({
    data: {
      name,
      description,
      level,
      goalType,
      exercises: { create: exercises },
    },
  });
}

async function createRecipe(
  name: string,
  goalType: GoalType,
  ingredients: string[],
  instructions: string,
  prepTimeMin: number,
  calories: number,
  protein: number,
  carbs: number,
  fats: number
) {
  return prisma.recipe.create({
    data: { name, goalType, ingredients, instructions, prepTimeMin, calories, protein, carbs, fats },
  });
}

// ─────────────────────────────────────────────
// MAIN
// ─────────────────────────────────────────────
async function main() {
  console.log('🌱 Iniciando seed...');

  // ── WORKOUT PLANS ──────────────────────────

  // DEFICIT — Principiante (circuito quema grasa)
  await createPlan(
    'Circuito Quema Grasa — Principiante',
    'Entrenamiento en circuito de cuerpo completo orientado a la pérdida de grasa. Alta densidad metabólica con descansos cortos.',
    Level.BEGINNER,
    GoalType.DEFICIT,
    [
      { name: 'Sentadilla con salto', muscleGroup: 'Cuádriceps / Glúteos', category: WorkoutCategory.LEGS, sets: 3, reps: '15', restSeconds: 30, instructions: 'Baja en sentadilla y salta explosivamente. Aterriza con rodillas suaves.' },
      { name: 'Flexiones de rodillas', muscleGroup: 'Pectoral / Tríceps', category: WorkoutCategory.PUSH, sets: 3, reps: '12', restSeconds: 30, instructions: 'Mantén el core tenso. Baja hasta casi tocar el suelo.' },
      { name: 'Remo con mancuerna', muscleGroup: 'Dorsal / Bíceps', category: WorkoutCategory.PULL, sets: 3, reps: '12', restSeconds: 30, instructions: 'Apoya una mano en un banco. Lleva la mancuerna al costado del pecho.' },
      { name: 'Mountain Climbers', muscleGroup: 'Core / Cardio', category: WorkoutCategory.PUSH, sets: 3, reps: '20 (c/pierna)', restSeconds: 30, instructions: 'Posición de plancha. Alterna rodillas hacia el pecho rápido.' },
      { name: 'Peso muerto rumano', muscleGroup: 'Isquiotibiales / Glúteos', category: WorkoutCategory.LEGS, sets: 3, reps: '15', restSeconds: 30, instructions: 'Caderas atrás, espalda recta. Baja hasta sentir el estiramiento.' },
    ]
  );

  // DEFICIT — Intermedio (HIIT fuerza)
  await createPlan(
    'HIIT de Fuerza — Intermedio',
    'Combina ejercicios de fuerza compuestos con bloques de alta intensidad para maximizar el gasto calórico manteniendo masa muscular.',
    Level.INTERMEDIATE,
    GoalType.DEFICIT,
    [
      { name: 'Sentadilla búlgara', muscleGroup: 'Cuádriceps / Glúteos', category: WorkoutCategory.LEGS, sets: 4, reps: '10', restSeconds: 45, instructions: 'Pie trasero elevado. Baja hasta 90° de rodilla delantera.' },
      { name: 'Press banca mancuernas', muscleGroup: 'Pectoral mayor', category: WorkoutCategory.PUSH, sets: 4, reps: '10', restSeconds: 45, instructions: 'Baja controlado 3 segundos. Sube explosivo.' },
      { name: 'Dominadas asistidas', muscleGroup: 'Dorsal / Bíceps', category: WorkoutCategory.PULL, sets: 4, reps: '8', restSeconds: 45, instructions: 'Agarre prono, hombros anchos. Baja completamente.' },
      { name: 'Burpees', muscleGroup: 'Cuerpo completo', category: WorkoutCategory.PUSH, sets: 4, reps: '12', restSeconds: 45, instructions: 'Flexión al suelo + salto con manos en alto.' },
      { name: 'Plancha lateral', muscleGroup: 'Oblicuos / Core', category: WorkoutCategory.PUSH, sets: 3, reps: '30 seg', restSeconds: 30, instructions: 'Caderas arriba. Cuerpo en línea recta.' },
    ]
  );

  // DEFICIT — Avanzado (fuerza / densidad máxima)
  await createPlan(
    'Definición Avanzada — Full Body',
    'Protocolo avanzado de definición con superseries y descansos mínimos. Ideal para atletas con base sólida.',
    Level.ADVANCED,
    GoalType.DEFICIT,
    [
      { name: 'Sentadilla frontal', muscleGroup: 'Cuádriceps / Core', category: WorkoutCategory.LEGS, sets: 5, reps: '8', restSeconds: 60, instructions: 'Codos altos, espalda vertical. Control total en la bajada.' },
      { name: 'Press de hombro en pie', muscleGroup: 'Deltoides', category: WorkoutCategory.SHOULDERS, sets: 4, reps: '10', restSeconds: 45, instructions: 'Core activo. Evita hiperextender la lumbar.' },
      { name: 'Peso muerto convencional', muscleGroup: 'Cadena posterior', category: WorkoutCategory.PULL, sets: 4, reps: '8', restSeconds: 60, instructions: 'Barra pegada al cuerpo. Empuja el suelo con los pies.' },
      { name: 'Curl martillo', muscleGroup: 'Bíceps / Braquial', category: WorkoutCategory.ARMS, sets: 3, reps: '12', restSeconds: 30, instructions: 'Codos fijos. Agarre neutro.' },
      { name: 'Fondos en paralelas', muscleGroup: 'Tríceps / Pectoral', category: WorkoutCategory.PUSH, sets: 4, reps: '12', restSeconds: 45, instructions: 'Inclínate ligeramente hacia adelante para más pectoral.' },
    ]
  );

  // SURPLUS — Principiante (volumen básico)
  await createPlan(
    'Volumen Base — Principiante',
    'Programa de hipertrofia para principiantes. Énfasis en técnica y progresión de cargas semanales.',
    Level.BEGINNER,
    GoalType.SURPLUS,
    [
      { name: 'Sentadilla goblet', muscleGroup: 'Cuádriceps / Glúteos', category: WorkoutCategory.LEGS, sets: 3, reps: '10-12', restSeconds: 90, instructions: 'Mancuerna en el pecho. Gran profundidad.' },
      { name: 'Press banca con barra', muscleGroup: 'Pectoral / Tríceps', category: WorkoutCategory.PUSH, sets: 3, reps: '10-12', restSeconds: 90, instructions: 'Agarre ligeramente más ancho que hombros. Bajada controlada.' },
      { name: 'Jalón al pecho', muscleGroup: 'Dorsal', category: WorkoutCategory.PULL, sets: 3, reps: '10-12', restSeconds: 90, instructions: 'Tira con los codos, no con las manos.' },
      { name: 'Elevaciones laterales', muscleGroup: 'Deltoides lateral', category: WorkoutCategory.SHOULDERS, sets: 3, reps: '15', restSeconds: 60, instructions: 'Codos ligeramente flexionados. Sube hasta hombros.' },
      { name: 'Curl bíceps barra', muscleGroup: 'Bíceps', category: WorkoutCategory.ARMS, sets: 3, reps: '12', restSeconds: 60, instructions: 'Codos pegados al cuerpo. Supinación completa.' },
    ]
  );

  // SURPLUS — Intermedio (PPL Push)
  await createPlan(
    'Push — Volumen Intermedio (PPL)',
    'Día de empuje del programa Push-Pull-Legs para hipertrofia intermedia. Foco en pectoral, hombro y tríceps.',
    Level.INTERMEDIATE,
    GoalType.SURPLUS,
    [
      { name: 'Press banca inclinado mancuernas', muscleGroup: 'Pectoral superior', category: WorkoutCategory.PUSH, sets: 4, reps: '8-10', restSeconds: 90, instructions: '30-45° de inclinación. Rango completo.' },
      { name: 'Press militar barra', muscleGroup: 'Deltoides anterior', category: WorkoutCategory.SHOULDERS, sets: 4, reps: '8', restSeconds: 90, instructions: 'De pie o sentado. Core ultra tenso.' },
      { name: 'Aperturas polea alta', muscleGroup: 'Pectoral', category: WorkoutCategory.PUSH, sets: 3, reps: '12-15', restSeconds: 60, instructions: 'Estira completamente en la apertura.' },
      { name: 'Elevaciones frontales', muscleGroup: 'Deltoides anterior', category: WorkoutCategory.SHOULDERS, sets: 3, reps: '12', restSeconds: 60, instructions: 'Alterna brazos. Sube hasta la horizontal.' },
      { name: 'Extensión tríceps polea', muscleGroup: 'Tríceps', category: WorkoutCategory.ARMS, sets: 4, reps: '12', restSeconds: 60, instructions: 'Codos fijos. Extiende completamente.' },
    ]
  );

  // SURPLUS — Avanzado (Legs)
  await createPlan(
    'Legs — Volumen Avanzado (PPL)',
    'Día de pierna avanzado con volumen alto para máxima hipertrofia de cuádriceps, isquios y glúteos.',
    Level.ADVANCED,
    GoalType.SURPLUS,
    [
      { name: 'Sentadilla con barra (back squat)', muscleGroup: 'Cuádriceps / Glúteos', category: WorkoutCategory.LEGS, sets: 5, reps: '6-8', restSeconds: 180, instructions: 'Profundidad completa. Control excéntrico 3 seg.' },
      { name: 'Prensa de piernas', muscleGroup: 'Cuádriceps', category: WorkoutCategory.LEGS, sets: 4, reps: '10-12', restSeconds: 120, instructions: 'Pies en la parte alta de la plataforma para más glúteo.' },
      { name: 'Curl femoral tumbado', muscleGroup: 'Isquiotibiales', category: WorkoutCategory.LEGS, sets: 4, reps: '10-12', restSeconds: 90, instructions: 'Caderas pegadas al banco. Flexión completa.' },
      { name: 'Extensión de cuádriceps', muscleGroup: 'Cuádriceps', category: WorkoutCategory.LEGS, sets: 3, reps: '15', restSeconds: 60, instructions: 'Pausa 1 seg arriba. Bajada 3 seg.' },
      { name: 'Elevación de gemelos de pie', muscleGroup: 'Gemelos', category: WorkoutCategory.LEGS, sets: 4, reps: '20', restSeconds: 60, instructions: 'Rango completo. Pausa en punta de pies.' },
    ]
  );

  // MAINTENANCE — Principiante
  await createPlan(
    'Acondicionamiento General — Principiante',
    'Rutina equilibrada de mantenimiento de fuerza y condición física. Perfecta para mantener el peso y la salud.',
    Level.BEGINNER,
    GoalType.MAINTENANCE,
    [
      { name: 'Sentadilla con peso corporal', muscleGroup: 'Pierna completa', category: WorkoutCategory.LEGS, sets: 3, reps: '15', restSeconds: 60, instructions: 'Pies a anchura de hombros. Talones en suelo.' },
      { name: 'Flexiones estándar', muscleGroup: 'Pectoral / Tríceps', category: WorkoutCategory.PUSH, sets: 3, reps: '12', restSeconds: 60, instructions: 'Cuerpo en tabla. Codos a 45°.' },
      { name: 'Remo invertido en barra', muscleGroup: 'Dorsal / Bíceps', category: WorkoutCategory.PULL, sets: 3, reps: '12', restSeconds: 60, instructions: 'Cuerpo recto. Lleva el pecho a la barra.' },
      { name: 'Plancha abdominal', muscleGroup: 'Core', category: WorkoutCategory.PUSH, sets: 3, reps: '40 seg', restSeconds: 45, instructions: 'Caderas neutras. Respira con control.' },
    ]
  );

  // ── RECIPES ────────────────────────────────

  // DEFICIT (4 recetas)
  await createRecipe(
    'Bowl de pollo a la plancha con verduras',
    GoalType.DEFICIT,
    ['200g pechuga de pollo', '100g brócoli', '100g pimiento rojo', '50g cebolla', '1 cdta aceite de oliva', 'Sal, pimienta, pimentón'],
    'Corta el pollo en tiras y cocina a la plancha con las especias. Saltea las verduras con el aceite. Combina en un bowl.',
    20, 380, 42, 22, 9
  );
  await createRecipe(
    'Ensalada de atún con garbanzos',
    GoalType.DEFICIT,
    ['180g atún en agua', '150g garbanzos cocidos', '1 tomate', '½ pepino', '½ limón', '1 cdta aceite de oliva', 'Perejil'],
    'Escurre el atún y los garbanzos. Trocea el tomate y el pepino. Mezcla todo con el aceite y el zumo de limón. Añade perejil.',
    10, 390, 38, 34, 8
  );
  await createRecipe(
    'Tortilla de avena y claras',
    GoalType.DEFICIT,
    ['4 claras de huevo', '30g avena', '½ plátano', '1 cdta canela'],
    'Bate las claras con la avena previamente hidratada y la canela. Cocina en sartén antiadherente. Sirve con plátano.',
    10, 280, 28, 38, 3
  );
  await createRecipe(
    'Snack proteico: yogur griego con frutos rojos',
    GoalType.DEFICIT,
    ['200g yogur griego 0%', '80g frutos rojos mixtos', '1 cda semillas de chía'],
    'Sirve el yogur en un bol. Añade los frutos rojos y las semillas de chía. Consume inmediatamente.',
    5, 180, 18, 20, 2
  );

  // SURPLUS (4 recetas)
  await createRecipe(
    'Arroz con pollo y aguacate',
    GoalType.SURPLUS,
    ['200g pechuga de pollo', '150g arroz basmati', '½ aguacate', '1 cdta aceite de oliva', 'Sal, ajo en polvo, cúrcuma'],
    'Cocina el arroz. Sazona el pollo con ajo y cúrcuma y cocina a la plancha. Sirve sobre el arroz con el aguacate en láminas.',
    25, 680, 52, 72, 18
  );
  await createRecipe(
    'Batido hipercalórico de plátano y mantequilla de cacahuete',
    GoalType.SURPLUS,
    ['2 plátanos maduros', '2 cdas mantequilla de cacahuete', '300ml leche entera', '30g proteína de suero (vainilla)', '1 cda miel'],
    'Bate todos los ingredientes juntos hasta obtener una textura homogénea. Consume tras el entrenamiento.',
    5, 720, 42, 88, 20
  );
  await createRecipe(
    'Pasta integral con carne picada y tomate',
    GoalType.SURPLUS,
    ['150g pasta integral', '200g carne picada magra', '200g tomate triturado', '1 cebolla', '2 dientes de ajo', '1 cdta aceite de oliva', 'Orégano, sal'],
    'Sofríe la cebolla y el ajo. Añade la carne y dora. Incorpora el tomate y cocina 15 min. Sirve con la pasta al dente.',
    30, 730, 55, 78, 18
  );
  await createRecipe(
    'Tostadas de pan integral con huevos revueltos y salmón',
    GoalType.SURPLUS,
    ['3 huevos enteros', '80g salmón ahumado', '2 rebanadas pan integral', '1 cdta mantequilla', 'Eneldo, pimienta'],
    'Revuelve los huevos con la mantequilla a fuego suave. Tuesta el pan. Sirve los huevos sobre el pan y añade el salmón.',
    10, 550, 40, 42, 20
  );

  // MAINTENANCE (4 recetas)
  await createRecipe(
    'Salmón al horno con patata y espárragos',
    GoalType.MAINTENANCE,
    ['200g salmón fresco', '150g patata', '100g espárragos', '1 cdta aceite de oliva', 'Limón, eneldo, sal'],
    'Precalienta el horno a 200°C. Coloca el salmón y las verduras en la bandeja. Aliña con aceite, limón y eneldo. Hornea 20 min.',
    25, 520, 40, 38, 16
  );
  await createRecipe(
    'Bol de quinoa con garbanzos y verduras asadas',
    GoalType.MAINTENANCE,
    ['150g quinoa', '120g garbanzos cocidos', '100g calabacín', '100g berenjena', '1 cdta aceite de oliva', 'Comino, pimentón, sal'],
    'Cuece la quinoa. Asa las verduras con aceite y especias 20 min a 200°C. Mezcla todo en el bol con los garbanzos.',
    30, 490, 22, 72, 10
  );
  await createRecipe(
    'Pechuga de pavo con puré de boniato',
    GoalType.MAINTENANCE,
    ['200g pechuga de pavo', '200g boniato', '1 cdta aceite de oliva', 'Sal, romero, ajo'],
    'Cuece el boniato y haz puré. Cocina el pavo a la plancha con ajo y romero. Sirve juntos.',
    25, 470, 42, 50, 8
  );
  await createRecipe(
    'Snack equilibrado: manzana con queso cottage',
    GoalType.MAINTENANCE,
    ['1 manzana mediana', '150g queso cottage', '1 cda nueces troceadas'],
    'Lamina la manzana. Sirve con el queso cottage y las nueces por encima.',
    5, 270, 18, 30, 7
  );

  console.log('✅ Seed completado. Datos insertados:');
  console.log('   → 7 WorkoutPlans (DEFICIT x3, SURPLUS x3, MAINTENANCE x1)');
  console.log('   → 12 Recipes (DEFICIT x4, SURPLUS x4, MAINTENANCE x4)');
}

main()
  .catch((e) => {
    console.error('❌ Error en el seed:', e);
    process.exit(1);
  })
  .finally(async () => {
    await prisma.$disconnect();
  });
