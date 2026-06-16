/**
 * Seed adicional — Sprint 2: amplía el banco de recetas (+12, 4 por objetivo).
 * Idempotente por nombre. Ejecución: npm run prisma:seed:extra
 */
import { PrismaClient, GoalType, MealType } from '@prisma/client';
const prisma = new PrismaClient();

type R = [string, GoalType, MealType, string[], string, number, number, number, number, number, string];

const recipes: R[] = [
  // DEFICIT
  ['Revuelto de claras con espinacas y champiñones', GoalType.DEFICIT, MealType.BREAKFAST,
    ['5 claras + 1 huevo', '100g espinacas', '100g champiñones', '1 cdta aceite de oliva', 'Ajo en polvo, sal'],
    'Saltea los champiñones y las espinacas. Añade los huevos batidos y revuelve a fuego medio hasta cuajar.',
    12, 240, 28, 6, 10, 'https://source.unsplash.com/800x500/?scrambled-eggs,spinach,mushrooms&sig=113'],
  ['Merluza al papillote con verduras', GoalType.DEFICIT, MealType.DINNER,
    ['200g merluza', '100g calabacín', '50g zanahoria', '½ limón', '1 cdta aceite de oliva', 'Eneldo, sal'],
    'Envuelve el pescado y las verduras en papel de horno con el aliño. Hornea 15 min a 200°C.',
    25, 290, 38, 12, 9, 'https://source.unsplash.com/800x500/?fish-en-papillote,vegetables&sig=114'],
  ['Crema de calabaza con pavo a la plancha', GoalType.DEFICIT, MealType.LUNCH,
    ['300g calabaza', '150g pechuga de pavo', '50g cebolla', '1 cdta aceite de oliva', 'Nuez moscada, sal'],
    'Cuece la calabaza con la cebolla y tritura. Cocina el pavo a la plancha en tiras y sirve sobre la crema.',
    25, 310, 36, 24, 7, 'https://source.unsplash.com/800x500/?pumpkin-soup,turkey&sig=115'],
  ['Wrap integral de pollo y yogur', GoalType.DEFICIT, MealType.LUNCH,
    ['1 tortilla integral', '120g pollo cocido', '2 cdas yogur griego 0%', 'Lechuga, tomate', 'Mostaza'],
    'Mezcla el pollo desmenuzado con el yogur y la mostaza. Rellena la tortilla con la mezcla y los vegetales.',
    10, 340, 32, 32, 8, 'https://source.unsplash.com/800x500/?chicken-wrap,whole-grain-tortilla&sig=116'],

  // SURPLUS
  ['Bowl de avena nocturna con proteína y frutos secos', GoalType.SURPLUS, MealType.BREAKFAST,
    ['80g avena', '30g proteína de suero', '250ml leche entera', '20g nueces', '1 plátano', '1 cda miel'],
    'Mezcla la avena, la proteína y la leche. Refrigera toda la noche. Sirve con plátano, nueces y miel.',
    8, 690, 45, 80, 20, 'https://source.unsplash.com/800x500/?overnight-oats,banana,nuts&sig=117'],
  ['Salmón teriyaki con arroz y edamame', GoalType.SURPLUS, MealType.DINNER,
    ['200g salmón', '150g arroz', '80g edamame', '2 cdas salsa teriyaki', 'Sésamo'],
    'Cocina el arroz. Marca el salmón y glasea con teriyaki. Sirve con el edamame cocido y sésamo.',
    25, 700, 48, 70, 22, 'https://source.unsplash.com/800x500/?salmon-teriyaki,edamame,rice&sig=118'],
  ['Burrito de ternera con frijoles y queso', GoalType.SURPLUS, MealType.DINNER,
    ['1 tortilla grande', '150g ternera picada', '80g frijoles negros', '40g queso rallado', '50g arroz', 'Pico de gallo'],
    'Dora la ternera. Calienta los frijoles y el arroz. Monta el burrito con todos los ingredientes y el queso.',
    20, 740, 48, 68, 26, 'https://source.unsplash.com/800x500/?beef-burrito,black-beans&sig=119'],
  ['Tortitas de avena y plátano con crema de cacahuete', GoalType.SURPLUS, MealType.BREAKFAST,
    ['100g avena', '2 huevos', '1 plátano', '150ml leche', '2 cdas crema de cacahuete', '1 cda sirope de arce'],
    'Tritura avena, huevos, plátano y leche. Cocina las tortitas en sartén. Sirve con la crema de cacahuete y el sirope.',
    15, 720, 30, 90, 26, 'https://source.unsplash.com/800x500/?oat-pancakes,banana,peanut-butter&sig=120'],

  // MAINTENANCE
  ['Pollo al curry suave con arroz basmati', GoalType.MAINTENANCE, MealType.LUNCH,
    ['180g pollo', '120g arroz basmati', '100ml leche de coco light', '1 cdta curry', '50g cebolla', '1 cdta aceite'],
    'Sofríe la cebolla, añade el pollo en dados y el curry. Incorpora la leche de coco y cocina 10 min. Sirve con arroz.',
    25, 520, 40, 56, 14, 'https://source.unsplash.com/800x500/?chicken-curry,basmati-rice&sig=121'],
  ['Ensalada templada de lentejas con huevo', GoalType.MAINTENANCE, MealType.LUNCH,
    ['150g lentejas cocidas', '1 huevo', '50g pimiento', '50g tomate', '1 cdta aceite de oliva', 'Comino'],
    'Saltea ligeramente las verduras, mezcla con las lentejas y corona con el huevo a la plancha.',
    15, 420, 25, 48, 13, 'https://source.unsplash.com/800x500/?lentil-salad,poached-egg&sig=122'],
  ['Tacos de pescado blanco con col', GoalType.MAINTENANCE, MealType.DINNER,
    ['180g pescado blanco', '2 tortillas de maíz', '80g col morada', '2 cdas yogur', 'Lima, cilantro'],
    'Cocina el pescado a la plancha con lima. Monta los tacos con la col y la salsa de yogur y cilantro.',
    18, 430, 36, 40, 12, 'https://source.unsplash.com/800x500/?fish-tacos,purple-cabbage&sig=123'],
  ['Porridge de avena con manzana y canela', GoalType.MAINTENANCE, MealType.BREAKFAST,
    ['60g avena', '250ml leche semidesnatada', '1 manzana', '1 cdta canela', '10g almendras'],
    'Cuece la avena con la leche. Añade la manzana en dados y la canela. Sirve con las almendras.',
    10, 380, 15, 56, 11, 'https://source.unsplash.com/800x500/?oatmeal-porridge,apple,cinnamon&sig=124'],
];

async function main() {
  console.log('🌱 Seed extra de recetas (Sprint E)...');
  let created = 0;
  for (const [name, goalType, mealType, ingredients, instructions, prepTimeMin, calories, protein, carbs, fats, imageUrl] of recipes) {
    const exists = await prisma.recipe.findFirst({ where: { name } });
    if (exists) {
      await prisma.recipe.update({ where: { id: exists.id }, data: { mealType, imageUrl } });
      continue;
    }
    await prisma.recipe.create({
      data: { name, goalType, mealType, imageUrl, ingredients, instructions, prepTimeMin, calories, protein, carbs, fats, source: 'seed' }
    });
    created++;
  }
  const total = await prisma.recipe.count();
  console.log(`✅ ${created} recetas nuevas insertadas. Total en banco: ${total}`);
}

main()
  .catch((e) => { console.error('❌', e); process.exit(1); })
  .finally(async () => { await prisma.$disconnect(); });
