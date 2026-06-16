import { Response, NextFunction } from 'express';
import { GoalType, MealType, Recipe } from '@prisma/client';
import { prisma } from '../lib/prisma';
import { AuthRequest } from '../middleware/auth.middleware';
import { generateRecipeWithClaude } from '../integrations/anthropic.service';

// Obtener plan nutricional actual del usuario
export const getMyNutritionPlan = async (req: AuthRequest, res: Response, next: NextFunction) => {
  try {
    const userId = req.user?.id;
    if (!userId) return res.status(401).json({ success: false, message: 'No autorizado' });

    const plan = await prisma.nutritionPlan.findFirst({
      where: { userId },
      include: { meals: { include: { recipe: true } } },
      orderBy: { createdAt: 'desc' }
    });

    if (!plan) return res.status(404).json({ success: false, message: 'Plan nutricional no encontrado' });

    res.status(200).json({ success: true, data: plan });
  } catch (error) {
    next(error);
  }
};

// Generar un nuevo plan: filtra recetas por goalType y las baraja para dar variedad (Sprint 2)
export const generateNutritionPlan = async (req: AuthRequest, res: Response, next: NextFunction) => {
  try {
    const userId = req.user?.id;
    if (!userId) return res.status(401).json({ success: false, message: 'No autorizado' });

    const { calorieGoal, goalType } = req.body;

    // Sprint E: una receta aleatoria por tipo de comida → plan coherente
    const mealSlots = ['BREAKFAST', 'LUNCH', 'SNACK', 'DINNER'] as const;
    const pickedMeals: { type: typeof mealSlots[number]; recipe: Recipe }[] = [];

    for (const slot of mealSlots) {
      const candidates = await prisma.recipe.findMany({
        where: { goalType: goalType as GoalType, mealType: slot as MealType }
      });
      if (candidates.length === 0) continue;
      const chosen = candidates[Math.floor(Math.random() * candidates.length)];
      pickedMeals.push({ type: slot, recipe: chosen });
    }

    if (pickedMeals.length < 2) {
      return res.status(400).json({
        success: false,
        message: `No hay suficientes recetas para el objetivo "${goalType}". Ejecuta el seed primero.`
      });
    }

    const newPlan = await prisma.nutritionPlan.create({
      data: {
        userId,
        calorieGoal,
        goalType: goalType as GoalType,
        meals: {
          create: pickedMeals.map(({ type, recipe: r }) => ({
            type,
            recipeId: r.id,
            calories: r.calories,
            protein: r.protein,
            carbs: r.carbs,
            fats: r.fats
          }))
        }
      },
      include: { meals: { include: { recipe: true } } }
    });

    res.status(201).json({ success: true, data: newPlan });
  } catch (error) {
    next(error);
  }
};

// Sprint E: GET /api/nutrition/recipes?goal=&mealType= — banco de recetas filtrable por objetivo y tipo de comida
export const getRecipes = async (req: AuthRequest, res: Response, next: NextFunction) => {
  try {
    const { goal, mealType } = req.query;
    const where: { goalType?: GoalType; mealType?: MealType } = {};
    if (goal) where.goalType = goal as GoalType;
    if (mealType) where.mealType = mealType as MealType;
    const recipes = await prisma.recipe.findMany({ where, orderBy: { name: 'asc' } });
    res.status(200).json({ success: true, count: recipes.length, data: recipes });
  } catch (error) {
    next(error);
  }
};

// Sprint 4: POST /api/nutrition/recipes/generate — receta IA por macros restantes
export const generateAiRecipe = async (req: AuthRequest, res: Response, next: NextFunction) => {
  try {
    const userId = req.user?.id;
    if (!userId) return res.status(401).json({ success: false, message: 'No autorizado' });

    const { goalType, mealType, targetCalories, targetProtein, targetCarbs, targetFats, preferences } = req.body;

    const aiRecipe = await generateRecipeWithClaude({
      goalType, targetCalories, targetProtein, targetCarbs, targetFats, preferences
    });

    const saved = await prisma.recipe.create({
      data: {
        name: aiRecipe.name,
        goalType: goalType as GoalType,
        mealType: (mealType as MealType) ?? MealType.LUNCH,
        ingredients: aiRecipe.ingredients,
        instructions: aiRecipe.instructions,
        prepTimeMin: aiRecipe.prepTimeMin,
        calories: aiRecipe.calories,
        protein: aiRecipe.protein,
        carbs: aiRecipe.carbs,
        fats: aiRecipe.fats,
        source: 'ai-generated'
      }
    });

    res.status(201).json({ success: true, data: saved });
  } catch (error) {
    next(error);
  }
};

// Registrar progreso diario
export const logDailyNutrition = async (req: AuthRequest, res: Response, next: NextFunction) => {
  try {
    const userId = req.user?.id;
    if (!userId) return res.status(401).json({ success: false, message: 'No autorizado' });

    const { date, mealId, calories } = req.body; // ISO String Date
    const logDate = new Date(date);

    let dailyLog = await prisma.dailyLog.findUnique({
      where: { userId_date: { userId, date: logDate } }
    });

    if (!dailyLog) {
      dailyLog = await prisma.dailyLog.create({
        data: { userId, date: logDate, mealsCompleted: [mealId], totalCalories: calories }
      });
    } else {
      if (!dailyLog.mealsCompleted.includes(mealId)) {
        dailyLog = await prisma.dailyLog.update({
          where: { id: dailyLog.id },
          data: { mealsCompleted: { push: mealId }, totalCalories: { increment: calories } }
        });
      }
    }

    res.status(200).json({ success: true, data: dailyLog });
  } catch (error) {
    next(error);
  }
};
