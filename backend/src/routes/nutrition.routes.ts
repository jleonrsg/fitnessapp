import { Router } from 'express';
import {
  getMyNutritionPlan, generateNutritionPlan, logDailyNutrition, getRecipes, generateAiRecipe
} from '../controllers/nutrition.controller';
import { authenticate } from '../middleware/auth.middleware';
import { validate } from '../middleware/validate.middleware';
import {
  generatePlanSchema, logNutritionSchema, recipesQuerySchema, generateAiRecipeSchema
} from '../schemas/nutrition.schema';

const router = Router();

router.use(authenticate);

// Banco de recetas (rutas estáticas ANTES que cualquier paramétrica)
router.get('/recipes', validate({ query: recipesQuerySchema }), getRecipes);
router.post('/recipes/generate', validate({ body: generateAiRecipeSchema }), generateAiRecipe);

// Registro diario
router.post('/log', validate({ body: logNutritionSchema }), logDailyNutrition);

// Planes
router.route('/')
  .get(getMyNutritionPlan)
  .post(validate({ body: generatePlanSchema }), generateNutritionPlan);

export default router;
