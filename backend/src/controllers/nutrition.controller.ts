import { Request, Response, NextFunction } from 'express';
import { PrismaClient, GoalType } from '@prisma/client';
import { AuthRequest } from '../middleware/auth.middleware';

const prisma = new PrismaClient();

// Obtener plan nutricional actual del usuario
export const getMyNutritionPlan = async (req: AuthRequest, res: Response, next: NextFunction) => {
  try {
    const userId = req.user?.id;
    if (!userId) return res.status(401).json({ success: false, message: 'No autorizado' });

    let plan = await prisma.nutritionPlan.findFirst({
      where: { userId },
      include: {
        meals: {
          include: { recipe: true }
        }
      },
      orderBy: { createdAt: 'desc' }
    });

    if (!plan) return res.status(404).json({ success: false, message: 'Plan nutricional no encontrado' });

    res.status(200).json({ success: true, data: plan });
  } catch (error) {
    next(error);
  }
};

// Generar un nuevo plan filtrado por goalType del usuario
export const generateNutritionPlan = async (req: AuthRequest, res: Response, next: NextFunction) => {
  try {
    const userId = req.user?.id;
    if (!userId) return res.status(401).json({ success: false, message: 'No autorizado' });

    const { calorieGoal, goalType } = req.body;

    // Filtrar recetas por el objetivo del usuario
    const recipes = await prisma.recipe.findMany({
      where: { goalType: goalType as GoalType },
      take: 4
    });

    if (recipes.length < 4) {
      return res.status(400).json({
        success: false,
        message: `No hay suficientes recetas para el objetivo "${goalType}". Se necesitan al menos 4.`
      });
    }

    const newPlan = await prisma.nutritionPlan.create({
      data: {
        userId,
        calorieGoal,
        goalType: goalType as GoalType,
        meals: {
          create: [
            { type: 'BREAKFAST', recipeId: recipes[0].id, calories: recipes[0].calories, protein: recipes[0].protein, carbs: recipes[0].carbs, fats: recipes[0].fats },
            { type: 'LUNCH',     recipeId: recipes[1].id, calories: recipes[1].calories, protein: recipes[1].protein, carbs: recipes[1].carbs, fats: recipes[1].fats },
            { type: 'SNACK',     recipeId: recipes[2].id, calories: recipes[2].calories, protein: recipes[2].protein, carbs: recipes[2].carbs, fats: recipes[2].fats },
            { type: 'DINNER',    recipeId: recipes[3].id, calories: recipes[3].calories, protein: recipes[3].protein, carbs: recipes[3].carbs, fats: recipes[3].fats },
          ]
        }
      },
      include: { meals: { include: { recipe: true } } }
    });

    res.status(201).json({ success: true, data: newPlan });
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
        data: {
          userId,
          date: logDate,
          mealsCompleted: [mealId],
          totalCalories: calories
        }
      });
    } else {
      if (!dailyLog.mealsCompleted.includes(mealId)) {
        dailyLog = await prisma.dailyLog.update({
          where: { id: dailyLog.id },
          data: {
            mealsCompleted: { push: mealId },
            totalCalories: { increment: calories }
          }
        });
      }
    }

    res.status(200).json({ success: true, data: dailyLog });
  } catch (error) {
    next(error);
  }
};
