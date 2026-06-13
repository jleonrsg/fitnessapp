/**
 * ETL de ejercicios — AppFitness (Sprint 2)
 *
 * Importa el banco de ejercicios a la tabla ExerciseCatalog desde:
 *   - free-exercise-db (GitHub yuhonas/free-exercise-db): ~873 ejercicios, JSON + imágenes. Licencia abierta.
 *   - wger (https://wger.de): API REST abierta, datos CC-BY-SA.
 *
 * Idempotente: upsert por (source, sourceId). Se puede relanzar sin duplicar.
 *
 * Uso:
 *   npx ts-node scripts/import-exercises.ts                 # ambas fuentes
 *   npx ts-node scripts/import-exercises.ts --source=free   # solo free-exercise-db
 *   npx ts-node scripts/import-exercises.ts --source=wger   # solo wger
 */

import { PrismaClient, WorkoutCategory, Level } from '@prisma/client';

const prisma = new PrismaClient();

const FREE_DB_URL = 'https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/dist/exercises.json';
const FREE_DB_IMG_BASE = 'https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/';
const FREE_DB_LICENSE = 'Unlicense (free-exercise-db, github.com/yuhonas/free-exercise-db)';

const WGER_BASE = 'https://wger.de/api/v2';
const WGER_LICENSE = 'CC-BY-SA 4.0 (wger.de)';

// ─────────────────────────────────────────────
// Mapeos a nuestros enums
// ─────────────────────────────────────────────

/** primaryMuscle (free-exercise-db) → WorkoutCategory */
export function mapMuscleToCategory(muscle: string): WorkoutCategory {
  switch (muscle) {
    case 'chest':
    case 'abdominals':
      return WorkoutCategory.PUSH;
    case 'lats':
    case 'middle back':
    case 'lower back':
    case 'traps':
    case 'neck':
      return WorkoutCategory.PULL;
    case 'quadriceps':
    case 'hamstrings':
    case 'glutes':
    case 'calves':
    case 'abductors':
    case 'adductors':
      return WorkoutCategory.LEGS;
    case 'shoulders':
      return WorkoutCategory.SHOULDERS;
    case 'biceps':
    case 'triceps':
    case 'forearms':
      return WorkoutCategory.ARMS;
    default:
      return WorkoutCategory.PUSH;
  }
}

export function mapLevel(level: string | null | undefined): Level {
  switch ((level || '').toLowerCase()) {
    case 'beginner': return Level.BEGINNER;
    case 'intermediate': return Level.INTERMEDIATE;
    case 'expert':
    case 'advanced': return Level.ADVANCED;
    default: return Level.BEGINNER;
  }
}

/** Categoría wger ("Abs", "Arms", "Back", "Calves", "Chest", "Legs", "Shoulders", "Cardio") → WorkoutCategory */
function mapWgerCategory(name: string): WorkoutCategory {
  switch (name) {
    case 'Chest': case 'Abs': case 'Cardio': return WorkoutCategory.PUSH;
    case 'Back': return WorkoutCategory.PULL;
    case 'Legs': case 'Calves': return WorkoutCategory.LEGS;
    case 'Shoulders': return WorkoutCategory.SHOULDERS;
    case 'Arms': return WorkoutCategory.ARMS;
    default: return WorkoutCategory.PUSH;
  }
}

// ─────────────────────────────────────────────
// Fuente 1: free-exercise-db
// ─────────────────────────────────────────────

interface FreeDbExercise {
  id: string;
  name: string;
  level?: string;
  mechanic?: string | null;
  equipment?: string | null;
  primaryMuscles: string[];
  secondaryMuscles: string[];
  instructions: string[];
  category?: string;
  images: string[];
}

async function importFreeExerciseDb(): Promise<number> {
  console.log('⬇️  Descargando free-exercise-db...');
  const res = await fetch(FREE_DB_URL);
  if (!res.ok) throw new Error(`free-exercise-db HTTP ${res.status}`);
  const exercises = (await res.json()) as FreeDbExercise[];
  console.log(`   ${exercises.length} ejercicios recibidos`);

  let count = 0;
  for (const ex of exercises) {
    const primary = ex.primaryMuscles[0] || 'chest';
    await prisma.exerciseCatalog.upsert({
      where: { source_sourceId: { source: 'free-exercise-db', sourceId: ex.id } },
      create: {
        name: ex.name,
        category: mapMuscleToCategory(primary),
        primaryMuscle: primary,
        secondaryMuscles: ex.secondaryMuscles ?? [],
        equipment: ex.equipment ?? null,
        level: mapLevel(ex.level),
        mechanic: ex.mechanic ?? null,
        instructions: (ex.instructions ?? []).join(' '),
        imageUrls: (ex.images ?? []).map(img => FREE_DB_IMG_BASE + img),
        source: 'free-exercise-db',
        sourceId: ex.id,
        license: FREE_DB_LICENSE
      },
      update: {
        name: ex.name,
        category: mapMuscleToCategory(primary),
        primaryMuscle: primary,
        secondaryMuscles: ex.secondaryMuscles ?? [],
        equipment: ex.equipment ?? null,
        level: mapLevel(ex.level),
        instructions: (ex.instructions ?? []).join(' '),
        imageUrls: (ex.images ?? []).map(img => FREE_DB_IMG_BASE + img)
      }
    });
    count++;
    if (count % 100 === 0) console.log(`   ...${count} procesados`);
  }
  return count;
}

// ─────────────────────────────────────────────
// Fuente 2: wger (paginada)
// ─────────────────────────────────────────────

async function importWger(): Promise<number> {
  console.log('⬇️  Descargando wger (exerciseinfo, EN)...');
  let url: string | null = `${WGER_BASE}/exerciseinfo/?language=2&limit=100&format=json`;
  let count = 0;

  while (url) {
    const res = await fetch(url);
    if (!res.ok) throw new Error(`wger HTTP ${res.status}`);
    const page: any = await res.json();

    for (const ex of page.results as any[]) {
      // En wger, nombre/descnum vienen en "translations" por idioma
      const translation = (ex.translations || []).find((t: any) => t.language === 2) || (ex.translations || [])[0];
      const name: string | undefined = translation?.name || ex.name;
      if (!name) continue;

      const primary = ex.muscles?.[0]?.name_en || ex.muscles?.[0]?.name || ex.category?.name || 'chest';
      const images: string[] = (ex.images || []).map((i: any) => i.image).filter(Boolean);

      await prisma.exerciseCatalog.upsert({
        where: { source_sourceId: { source: 'wger', sourceId: String(ex.id) } },
        create: {
          name,
          category: mapWgerCategory(ex.category?.name || ''),
          primaryMuscle: String(primary).toLowerCase(),
          secondaryMuscles: (ex.muscles_secondary || []).map((m: any) => String(m.name_en || m.name).toLowerCase()),
          equipment: ex.equipment?.[0]?.name ?? null,
          level: Level.BEGINNER,
          instructions: translation?.description?.replace(/<[^>]+>/g, ' ').trim() || null,
          imageUrls: images,
          source: 'wger',
          sourceId: String(ex.id),
          license: WGER_LICENSE
        },
        update: { name, imageUrls: images }
      });
      count++;
    }
    console.log(`   ...${count} procesados`);
    url = page.next;
  }
  return count;
}

// ─────────────────────────────────────────────
// MAIN
// ─────────────────────────────────────────────

async function main() {
  const arg = process.argv.find(a => a.startsWith('--source='));
  const source = arg ? arg.split('=')[1] : 'all';

  console.log(`🏋️  Import de ejercicios — fuente: ${source}\n`);

  let total = 0;
  if (source === 'free' || source === 'all') {
    total += await importFreeExerciseDb();
  }
  if (source === 'wger' || source === 'all') {
    try {
      total += await importWger();
    } catch (e) {
      console.warn(`⚠️  wger no disponible (${(e as Error).message}). Continuando solo con free-exercise-db.`);
    }
  }

  const inDb = await prisma.exerciseCatalog.count();
  console.log(`\n✅ Importación completada: ${total} procesados en esta ejecución. Total en catálogo: ${inDb}`);
}

main()
  .catch((e) => { console.error('❌ Error en la importación:', e); process.exit(1); })
  .finally(async () => { await prisma.$disconnect(); });
