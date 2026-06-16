/**
 * Seed script — AppFitness Sprint C (Opcion 2)
 *
 * Cada ejercicio del plan tiene catalogSourceId que referencia el sourceId
 * exacto de free-exercise-db. El campo imageUrls se rellena en este mismo
 * seed consultando ExerciseCatalog (que debe estar importado previamente
 * con npm run import:exercises).
 *
 * Orden de ejecucion obligatorio:
 *   1. npm run import:exercises
 *   2. npm run prisma:seed
 */

import { PrismaClient, GoalType, Level, MealType, WorkoutCategory } from '@prisma/client';
const prisma = new PrismaClient();

type ExerciseInput = {
  name: string;
  muscleGroup: string;
  category: WorkoutCategory;
  sets: number;
  reps: string;
  restSeconds: number;
  instructions?: string;
  catalogSourceId?: string; // sourceId exacto de free-exercise-db
};

const IMG_BASE = 'https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/';

/** Resuelve imageUrls desde ExerciseCatalog por sourceId exacto */
async function resolveImages(catalogSourceId?: string): Promise<string[]> {
  if (!catalogSourceId) return [];
  const entry = await prisma.exerciseCatalog.findFirst({
    where: { sourceId: catalogSourceId, source: 'free-exercise-db' },
    select: { imageUrls: true }
  });
  return entry?.imageUrls ?? [];
}

async function createPlan(
  name: string,
  description: string,
  level: Level,
  goalType: GoalType,
  exercises: ExerciseInput[]
) {
  const exercisesWithImages = await Promise.all(
    exercises.map(async (ex) => ({
      name: ex.name,
      muscleGroup: ex.muscleGroup,
      category: ex.category,
      sets: ex.sets,
      reps: ex.reps,
      restSeconds: ex.restSeconds,
      instructions: ex.instructions,
      catalogSourceId: ex.catalogSourceId ?? null,
      imageUrls: await resolveImages(ex.catalogSourceId),
    }))
  );

  return prisma.workoutPlan.create({
    data: {
      name,
      description,
      level,
      goalType,
      exercises: { create: exercisesWithImages },
    },
  });
}

async function createRecipe(
  name: string, goalType: GoalType, mealType: MealType, ingredients: string[], instructions: string,
  prepTimeMin: number, calories: number, protein: number, carbs: number, fats: number,
  imageUrl?: string
) {
  return prisma.recipe.create({
    data: { name, goalType, mealType, ingredients, instructions, prepTimeMin, calories, protein, carbs, fats, imageUrl },
  });
}

async function main() {
  console.log('Iniciando seed Sprint C (con imagenes del catalogo)...');

  const catalogCount = await prisma.exerciseCatalog.count();
  if (catalogCount === 0) {
    console.warn('AVISO: ExerciseCatalog esta vacio. Ejecuta primero: npm run import:exercises');
    console.warn('Se continuara el seed pero los ejercicios no tendran imagenes.');
  } else {
    console.log(`ExerciseCatalog tiene ${catalogCount} ejercicios. Cruzando imagenes...`);
  }

  // ── DEFICIT — Principiante ─────────────────────────────────────────────────
  await createPlan(
    'Circuito Quema Grasa - Principiante',
    'Entrenamiento en circuito de cuerpo completo orientado a la perdida de grasa. Alta densidad metabolica con descansos cortos.',
    Level.BEGINNER, GoalType.DEFICIT,
    [
      {
        name: 'Sentadilla con salto',
        muscleGroup: 'Cuadriceps / Gluteos',
        category: WorkoutCategory.LEGS,
        sets: 3, reps: '15', restSeconds: 30,
        instructions: 'Baja en sentadilla y salta explosivamente. Aterriza con rodillas suaves.',
        catalogSourceId: 'Freehand_Jump_Squat',
      },
      {
        name: 'Flexiones de rodillas',
        muscleGroup: 'Pectoral / Triceps',
        category: WorkoutCategory.PUSH,
        sets: 3, reps: '12', restSeconds: 30,
        instructions: 'Manten el core tenso. Baja hasta casi tocar el suelo.',
        catalogSourceId: 'Push-Up', // push-up estandar como fallback
      },
      {
        name: 'Remo con mancuerna',
        muscleGroup: 'Dorsal / Biceps',
        category: WorkoutCategory.PULL,
        sets: 3, reps: '12', restSeconds: 30,
        instructions: 'Apoya una mano en un banco. Lleva la mancuerna al costado del pecho.',
        catalogSourceId: 'Bent_Over_Two-Dumbbell_Row',
      },
      {
        name: 'Mountain Climbers',
        muscleGroup: 'Core / Cardio',
        category: WorkoutCategory.PUSH,
        sets: 3, reps: '20 (c/pierna)', restSeconds: 30,
        instructions: 'Posicion de plancha. Alterna rodillas hacia el pecho rapido.',
        catalogSourceId: 'Mountain_Climbers',
      },
      {
        name: 'Peso muerto rumano',
        muscleGroup: 'Isquiotibiales / Gluteos',
        category: WorkoutCategory.LEGS,
        sets: 3, reps: '15', restSeconds: 30,
        instructions: 'Caderas atras, espalda recta. Baja hasta sentir el estiramiento.',
        catalogSourceId: 'Romanian_Deadlift',
      },
    ]
  );

  // ── DEFICIT — Intermedio ───────────────────────────────────────────────────
  await createPlan(
    'HIIT de Fuerza - Intermedio',
    'Combina ejercicios de fuerza compuestos con bloques de alta intensidad para maximizar el gasto calorico manteniendo masa muscular.',
    Level.INTERMEDIATE, GoalType.DEFICIT,
    [
      {
        name: 'Sentadilla bulgara',
        muscleGroup: 'Cuadriceps / Gluteos',
        category: WorkoutCategory.LEGS,
        sets: 4, reps: '10', restSeconds: 45,
        instructions: 'Pie trasero elevado. Baja hasta 90 grados de rodilla delantera.',
        catalogSourceId: 'Barbell_Side_Split_Squat',
      },
      {
        name: 'Press banca mancuernas',
        muscleGroup: 'Pectoral mayor',
        category: WorkoutCategory.PUSH,
        sets: 4, reps: '10', restSeconds: 45,
        instructions: 'Baja controlado 3 segundos. Sube explosivo.',
        catalogSourceId: 'Dumbbell_Bench_Press',
      },
      {
        name: 'Dominadas asistidas',
        muscleGroup: 'Dorsal / Biceps',
        category: WorkoutCategory.PULL,
        sets: 4, reps: '8', restSeconds: 45,
        instructions: 'Agarre prono, hombros anchos. Baja completamente.',
        catalogSourceId: 'Band_Assisted_Pull-Up',
      },
      {
        name: 'Burpees',
        muscleGroup: 'Cuerpo completo',
        category: WorkoutCategory.PUSH,
        sets: 4, reps: '12', restSeconds: 45,
        instructions: 'Flexion al suelo + salto con manos en alto.',
        catalogSourceId: undefined, // no existe en free-exercise-db
      },
      {
        name: 'Plancha lateral',
        muscleGroup: 'Oblicuos / Core',
        category: WorkoutCategory.PUSH,
        sets: 3, reps: '30 seg', restSeconds: 30,
        instructions: 'Caderas arriba. Cuerpo en linea recta.',
        catalogSourceId: 'Side_Plank',
      },
    ]
  );

  // ── DEFICIT — Avanzado ─────────────────────────────────────────────────────
  await createPlan(
    'Definicion Avanzada - Full Body',
    'Protocolo avanzado de definicion con superseries y descansos minimos. Ideal para atletas con base solida.',
    Level.ADVANCED, GoalType.DEFICIT,
    [
      {
        name: 'Sentadilla frontal',
        muscleGroup: 'Cuadriceps / Core',
        category: WorkoutCategory.LEGS,
        sets: 5, reps: '8', restSeconds: 60,
        instructions: 'Codos altos, espalda vertical. Control total en la bajada.',
        catalogSourceId: 'Front_Squat_Clean_Grip',
      },
      {
        name: 'Press de hombro en pie',
        muscleGroup: 'Deltoides',
        category: WorkoutCategory.SHOULDERS,
        sets: 4, reps: '10', restSeconds: 45,
        instructions: 'Core activo. Evita hiperextender la lumbar.',
        catalogSourceId: 'Barbell_Shoulder_Press',
      },
      {
        name: 'Peso muerto convencional',
        muscleGroup: 'Cadena posterior',
        category: WorkoutCategory.PULL,
        sets: 4, reps: '8', restSeconds: 60,
        instructions: 'Barra pegada al cuerpo. Empuja el suelo con los pies.',
        catalogSourceId: 'Barbell_Deadlift',
      },
      {
        name: 'Curl martillo',
        muscleGroup: 'Biceps / Braquial',
        category: WorkoutCategory.ARMS,
        sets: 3, reps: '12', restSeconds: 30,
        instructions: 'Codos fijos. Agarre neutro.',
        catalogSourceId: 'Alternate_Hammer_Curl',
      },
      {
        name: 'Fondos en paralelas',
        muscleGroup: 'Triceps / Pectoral',
        category: WorkoutCategory.PUSH,
        sets: 4, reps: '12', restSeconds: 45,
        instructions: 'Inclinate ligeramente hacia adelante para mas pectoral.',
        catalogSourceId: 'Dips_-_Chest_Version',
      },
    ]
  );

  // ── SURPLUS — Principiante ─────────────────────────────────────────────────
  await createPlan(
    'Volumen Base - Principiante',
    'Programa de hipertrofia para principiantes. Enfasis en tecnica y progresion de cargas semanales.',
    Level.BEGINNER, GoalType.SURPLUS,
    [
      {
        name: 'Sentadilla goblet',
        muscleGroup: 'Cuadriceps / Gluteos',
        category: WorkoutCategory.LEGS,
        sets: 3, reps: '10-12', restSeconds: 90,
        instructions: 'Mancuerna en el pecho. Gran profundidad.',
        catalogSourceId: 'Goblet_Squat',
      },
      {
        name: 'Press banca con barra',
        muscleGroup: 'Pectoral / Triceps',
        category: WorkoutCategory.PUSH,
        sets: 3, reps: '10-12', restSeconds: 90,
        instructions: 'Agarre ligeramente mas ancho que hombros. Bajada controlada.',
        catalogSourceId: 'Barbell_Bench_Press_-_Medium_Grip',
      },
      {
        name: 'Jalon al pecho',
        muscleGroup: 'Dorsal',
        category: WorkoutCategory.PULL,
        sets: 3, reps: '10-12', restSeconds: 90,
        instructions: 'Tira con los codos, no con las manos.',
        catalogSourceId: 'Close-Grip_Front_Lat_Pulldown',
      },
      {
        name: 'Elevaciones laterales',
        muscleGroup: 'Deltoides lateral',
        category: WorkoutCategory.SHOULDERS,
        sets: 3, reps: '15', restSeconds: 60,
        instructions: 'Codos ligeramente flexionados. Sube hasta hombros.',
        catalogSourceId: 'Seated_Side_Lateral_Raise',
      },
      {
        name: 'Curl biceps barra',
        muscleGroup: 'Biceps',
        category: WorkoutCategory.ARMS,
        sets: 3, reps: '12', restSeconds: 60,
        instructions: 'Codos pegados al cuerpo. Supinacion completa.',
        catalogSourceId: 'Barbell_Curl',
      },
    ]
  );

  // ── SURPLUS — Intermedio (PPL Push) ───────────────────────────────────────
  await createPlan(
    'Push - Volumen Intermedio (PPL)',
    'Dia de empuje del programa Push-Pull-Legs para hipertrofia intermedia. Foco en pectoral, hombro y triceps.',
    Level.INTERMEDIATE, GoalType.SURPLUS,
    [
      {
        name: 'Press banca inclinado mancuernas',
        muscleGroup: 'Pectoral superior',
        category: WorkoutCategory.PUSH,
        sets: 4, reps: '8-10', restSeconds: 90,
        instructions: '30-45 grados de inclinacion. Rango completo.',
        catalogSourceId: 'Incline_Dumbbell_Bench_With_Palms_Facing_In',
      },
      {
        name: 'Press militar barra',
        muscleGroup: 'Deltoides anterior',
        category: WorkoutCategory.SHOULDERS,
        sets: 4, reps: '8', restSeconds: 90,
        instructions: 'De pie o sentado. Core ultra tenso.',
        catalogSourceId: 'Barbell_Shoulder_Press',
      },
      {
        name: 'Aperturas polea alta',
        muscleGroup: 'Pectoral',
        category: WorkoutCategory.PUSH,
        sets: 3, reps: '12-15', restSeconds: 60,
        instructions: 'Estira completamente en la apertura.',
        catalogSourceId: 'Cable_Crossover',
      },
      {
        name: 'Elevaciones frontales',
        muscleGroup: 'Deltoides anterior',
        category: WorkoutCategory.SHOULDERS,
        sets: 3, reps: '12', restSeconds: 60,
        instructions: 'Alterna brazos. Sube hasta la horizontal.',
        catalogSourceId: 'Front_Raise_And_Pullover',
      },
      {
        name: 'Extension triceps polea',
        muscleGroup: 'Triceps',
        category: WorkoutCategory.ARMS,
        sets: 4, reps: '12', restSeconds: 60,
        instructions: 'Codos fijos. Extiende completamente.',
        catalogSourceId: 'Reverse_Grip_Triceps_Pushdown',
      },
    ]
  );

  // ── SURPLUS — Avanzado (PPL Legs) ─────────────────────────────────────────
  await createPlan(
    'Legs - Volumen Avanzado (PPL)',
    'Dia de pierna avanzado con volumen alto para maxima hipertrofia de cuadriceps, isquios y gluteos.',
    Level.ADVANCED, GoalType.SURPLUS,
    [
      {
        name: 'Sentadilla con barra (back squat)',
        muscleGroup: 'Cuadriceps / Gluteos',
        category: WorkoutCategory.LEGS,
        sets: 5, reps: '6-8', restSeconds: 180,
        instructions: 'Profundidad completa. Control excentrico 3 seg.',
        catalogSourceId: 'Barbell_Full_Squat',
      },
      {
        name: 'Prensa de piernas',
        muscleGroup: 'Cuadriceps',
        category: WorkoutCategory.LEGS,
        sets: 4, reps: '10-12', restSeconds: 120,
        instructions: 'Pies en la parte alta de la plataforma para mas gluteo.',
        catalogSourceId: 'Leg_Press',
      },
      {
        name: 'Curl femoral tumbado',
        muscleGroup: 'Isquiotibiales',
        category: WorkoutCategory.LEGS,
        sets: 4, reps: '10-12', restSeconds: 90,
        instructions: 'Caderas pegadas al banco. Flexion completa.',
        catalogSourceId: 'Lying_Leg_Curls',
      },
      {
        name: 'Extension de cuadriceps',
        muscleGroup: 'Cuadriceps',
        category: WorkoutCategory.LEGS,
        sets: 3, reps: '15', restSeconds: 60,
        instructions: 'Pausa 1 seg arriba. Bajada 3 seg.',
        catalogSourceId: 'Leg_Extensions',
      },
      {
        name: 'Elevacion de gemelos de pie',
        muscleGroup: 'Gemelos',
        category: WorkoutCategory.LEGS,
        sets: 4, reps: '20', restSeconds: 60,
        instructions: 'Rango completo. Pausa en punta de pies.',
        catalogSourceId: 'Standing_Calf_Raises',
      },
    ]
  );

  // ── MAINTENANCE — Principiante ─────────────────────────────────────────────
  await createPlan(
    'Acondicionamiento General - Principiante',
    'Rutina equilibrada de mantenimiento de fuerza y condicion fisica. Perfecta para mantener el peso y la salud.',
    Level.BEGINNER, GoalType.MAINTENANCE,
    [
      {
        name: 'Sentadilla con peso corporal',
        muscleGroup: 'Pierna completa',
        category: WorkoutCategory.LEGS,
        sets: 3, reps: '15', restSeconds: 60,
        instructions: 'Pies a anchura de hombros. Talones en suelo.',
        catalogSourceId: 'Bodyweight_Squat',
      },
      {
        name: 'Flexiones estandar',
        muscleGroup: 'Pectoral / Triceps',
        category: WorkoutCategory.PUSH,
        sets: 3, reps: '12', restSeconds: 60,
        instructions: 'Cuerpo en tabla. Codos a 45 grados.',
        catalogSourceId: 'Push-Up',
      },
      {
        name: 'Remo invertido en barra',
        muscleGroup: 'Dorsal / Biceps',
        category: WorkoutCategory.PULL,
        sets: 3, reps: '12', restSeconds: 60,
        instructions: 'Cuerpo recto. Lleva el pecho a la barra.',
        catalogSourceId: 'Inverted_Row',
      },
      {
        name: 'Plancha abdominal',
        muscleGroup: 'Core',
        category: WorkoutCategory.PUSH,
        sets: 3, reps: '40 seg', restSeconds: 45,
        instructions: 'Caderas neutras. Respira con control.',
        catalogSourceId: 'Plank',
      },
    ]
  );

  // ── RECIPES ────────────────────────────────────────────────────────────────
  // imageUrl: source.unsplash.com con keywords específicos + sig fijo → misma foto siempre
  await createRecipe('Bowl de pollo a la plancha con verduras', GoalType.DEFICIT, MealType.LUNCH,
    ['200g pechuga de pollo', '100g brocoli', '100g pimiento rojo', '50g cebolla', '1 cdta aceite de oliva', 'Sal, pimienta, pimenton'],
    'Corta el pollo en tiras y cocina a la plancha con las especias. Saltea las verduras con el aceite. Combina en un bowl.',
    20, 380, 42, 22, 9, 'https://source.unsplash.com/800x500/?grilled-chicken-bowl,vegetables&sig=101');
  await createRecipe('Ensalada de atun con garbanzos', GoalType.DEFICIT, MealType.LUNCH,
    ['180g atun en agua', '150g garbanzos cocidos', '1 tomate', '1/2 pepino', '1/2 limon', '1 cdta aceite de oliva', 'Perejil'],
    'Escurre el atun y los garbanzos. Trocea el tomate y el pepino. Mezcla todo con el aceite y el zumo de limon. Anade perejil.',
    10, 390, 38, 34, 8, 'https://source.unsplash.com/800x500/?tuna-salad,chickpeas&sig=102');
  await createRecipe('Tortilla de avena y claras', GoalType.DEFICIT, MealType.BREAKFAST,
    ['4 claras de huevo', '30g avena', '1/2 platano', '1 cdta canela'],
    'Bate las claras con la avena previamente hidratada y la canela. Cocina en sarten antiadherente. Sirve con platano.',
    10, 280, 28, 38, 3, 'https://source.unsplash.com/800x500/?oat-pancakes,egg-white&sig=103');
  await createRecipe('Snack proteico: yogur griego con frutos rojos', GoalType.DEFICIT, MealType.SNACK,
    ['200g yogur griego 0%', '80g frutos rojos mixtos', '1 cda semillas de chia'],
    'Sirve el yogur en un bol. Anade los frutos rojos y las semillas de chia. Consume inmediatamente.',
    5, 180, 18, 20, 2, 'https://source.unsplash.com/800x500/?greek-yogurt,berries&sig=104');
  await createRecipe('Arroz con pollo y aguacate', GoalType.SURPLUS, MealType.LUNCH,
    ['200g pechuga de pollo', '150g arroz basmati', '1/2 aguacate', '1 cdta aceite de oliva', 'Sal, ajo en polvo, curcuma'],
    'Cocina el arroz. Sazona el pollo con ajo y curcuma y cocina a la plancha. Sirve sobre el arroz con el aguacate en laminas.',
    25, 680, 52, 72, 18, 'https://source.unsplash.com/800x500/?chicken-rice-avocado,bowl&sig=105');
  await createRecipe('Batido hipercalorico de platano y mantequilla de cacahuete', GoalType.SURPLUS, MealType.BREAKFAST,
    ['2 platanos maduros', '2 cdas mantequilla de cacahuete', '300ml leche entera', '30g proteina de suero (vainilla)', '1 cda miel'],
    'Bate todos los ingredientes juntos hasta obtener una textura homogenea. Consume tras el entrenamiento.',
    5, 720, 42, 88, 20, 'https://source.unsplash.com/800x500/?banana-peanut-butter-smoothie&sig=106');
  await createRecipe('Pasta integral con carne picada y tomate', GoalType.SURPLUS, MealType.DINNER,
    ['150g pasta integral', '200g carne picada magra', '200g tomate triturado', '1 cebolla', '2 dientes de ajo', '1 cdta aceite de oliva', 'Oregano, sal'],
    'Sofrie la cebolla y el ajo. Anade la carne y dora. Incorpora el tomate y cocina 15 min. Sirve con la pasta al dente.',
    30, 730, 55, 78, 18, 'https://source.unsplash.com/800x500/?pasta-bolognese,meat-sauce&sig=107');
  await createRecipe('Tostadas de pan integral con huevos revueltos y salmon', GoalType.SURPLUS, MealType.BREAKFAST,
    ['3 huevos enteros', '80g salmon ahumado', '2 rebanadas pan integral', '1 cdta mantequilla', 'Eneldo, pimienta'],
    'Revuelve los huevos con la mantequilla a fuego suave. Tuesta el pan. Sirve los huevos sobre el pan y anade el salmon.',
    10, 550, 40, 42, 20, 'https://source.unsplash.com/800x500/?toast-scrambled-eggs,smoked-salmon&sig=108');
  await createRecipe('Salmon al horno con patata y esparragos', GoalType.MAINTENANCE, MealType.DINNER,
    ['200g salmon fresco', '150g patata', '100g esparragos', '1 cdta aceite de oliva', 'Limon, eneldo, sal'],
    'Precalienta el horno a 200C. Coloca el salmon y las verduras en la bandeja. Alina con aceite, limon y eneldo. Hornea 20 min.',
    25, 520, 40, 38, 16, 'https://source.unsplash.com/800x500/?baked-salmon,asparagus&sig=109');
  await createRecipe('Bol de quinoa con garbanzos y verduras asadas', GoalType.MAINTENANCE, MealType.LUNCH,
    ['150g quinoa', '120g garbanzos cocidos', '100g calabacin', '100g berenjena', '1 cdta aceite de oliva', 'Comino, pimenton, sal'],
    'Cuece la quinoa. Asa las verduras con aceite y especias 20 min a 200C. Mezcla todo en el bol con los garbanzos.',
    30, 490, 22, 72, 10, 'https://source.unsplash.com/800x500/?quinoa-bowl,roasted-vegetables&sig=110');
  await createRecipe('Pechuga de pavo con pure de boniato', GoalType.MAINTENANCE, MealType.DINNER,
    ['200g pechuga de pavo', '200g boniato', '1 cdta aceite de oliva', 'Sal, romero, ajo'],
    'Cuece el boniato y haz pure. Cocina el pavo a la plancha con ajo y romero. Sirve juntos.',
    25, 470, 42, 50, 8, 'https://source.unsplash.com/800x500/?turkey-breast,sweet-potato&sig=111');
  await createRecipe('Snack equilibrado: manzana con queso cottage', GoalType.MAINTENANCE, MealType.SNACK,
    ['1 manzana mediana', '150g queso cottage', '1 cda nueces troceadas'],
    'Lamina la manzana. Sirve con el queso cottage y las nueces por encima.',
    5, 270, 18, 30, 7, 'https://source.unsplash.com/800x500/?apple,cottage-cheese,healthy-snack&sig=112');

  const exercisesWithImages = await prisma.exercise.count({ where: { NOT: { imageUrls: { isEmpty: true } } } });
  const totalExercises = await prisma.exercise.count();
  console.log(`Seed completado: 7 WorkoutPlans, 12 Recipes.`);
  console.log(`Ejercicios con imagenes: ${exercisesWithImages} / ${totalExercises}`);
}

main()
  .catch((e) => { console.error('Error en el seed:', e); process.exit(1); })
  .finally(async () => { await prisma.$disconnect(); });
