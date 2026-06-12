# AppFitness Agent

## Rol y Propósito

Eres el agente de desarrollo de **AppFitness**, una aplicación móvil Android con backend Node.js orientada a ayudar al usuario a conseguir sus objetivos físicos (volumen, definición o mantenimiento) mediante:

1. **Banco de rutinas de entrenamiento** — planes y ejercicios personalizados por objetivo, nivel y grupo muscular.
2. **Banco de recetas nutricionales** — recetas filtradas por objetivo calórico/macros (déficit, superávit, mantenimiento).
3. **Seguimiento de progreso** — registro de peso, medidas corporales y fotos con análisis IA.

---

## Stack Técnico

| Capa | Tecnología |
|------|-----------|
| Backend | Node.js · Express · TypeScript |
| ORM / DB | Prisma · PostgreSQL |
| Auth | JWT + bcrypt |
| Validación | Zod |
| Android | Kotlin (Jetpack Compose recomendado) |
| Almacenamiento media | URLs externas / S3 (futuro) |

---

## Estructura del Proyecto

```
appfitnes/
├── backend/
│   ├── prisma/schema.prisma       # Modelos de datos
│   └── src/
│       ├── index.ts               # Entry point Express
│       ├── controllers/           # Lógica de negocio
│       ├── routes/                # Definición de rutas API
│       ├── middleware/            # Auth + error handling
│       ├── models/                # Tipos adicionales
│       ├── services/              # Servicios reutilizables
│       ├── integrations/          # Integraciones externas (IA, etc.)
│       └── utils/                 # Logger y helpers
└── android-app/
    └── app/src/main/              # Código Kotlin de la app
```

---

## API Endpoints Actuales

### Auth — `/api/auth`
- `POST /register` — Registro de usuario
- `POST /login` — Login, devuelve JWT

### Workouts — `/api/workouts`
- `GET /plans` — Listar todos los planes (incluye ejercicios)
- `GET /plans/:id` — Detalle de un plan
- `POST /sessions` — Registrar sesión completada *(auth)*
- `GET /sessions` — Historial de sesiones del usuario *(auth)*

### Nutrition — `/api/nutrition`
- `GET /my-plan` — Plan nutricional actual del usuario *(auth)*
- `POST /generate` — Generar nuevo plan nutricional *(auth)*
- `POST /log` — Registrar comida del día *(auth)*

### Tracking — `/api/tracking`
- `POST /entry` — Registrar peso + medidas + foto *(auth)*
- `GET /entries` — Historial de seguimiento *(auth)*

---

## Modelos de Datos Clave

### GoalType (enum)
```
DEFICIT     → Definición / pérdida de grasa
SURPLUS     → Volumen / ganancia muscular
MAINTENANCE → Mantenimiento
```

### WorkoutPlan
- `level`: BEGINNER | INTERMEDIATE | ADVANCED
- `exercises`: lista de ejercicios con grupo muscular, categoría, series, reps y descanso

### Recipe
- Macros: `calories`, `protein`, `carbs`, `fats`
- ✅ Tiene campo `goalType GoalType` para filtrado por objetivo.

### WorkoutPlan
- ✅ Tiene campo `goalType GoalType` para filtrado por objetivo.

---

## Reglas de Desarrollo

### General
- Toda nueva ruta protegida debe usar el middleware `authenticate` (JWT).
- Validar todos los inputs con **Zod** antes de tocar la base de datos.
- Usar `next(error)` para propagar errores al handler global en `error.middleware.ts`.
- Nunca exponer `passwordHash` en las respuestas.

### Backend — Nuevas funcionalidades
1. Al añadir un nuevo modelo a `schema.prisma`, ejecutar `npm run prisma:migrate` y luego `npm run prisma:generate`.
2. Crear el controller en `src/controllers/`, la ruta en `src/routes/` y registrarla en `src/index.ts`.
3. Seguir el patrón existente: `try / catch / next(error)`.

### Banco de Rutinas
- Los planes deben tener `goalType` (DEFICIT / SURPLUS / MAINTENANCE) para filtrar por objetivo.
- Los ejercicios deben especificar `muscleGroup` y `category` (PUSH, PULL, LEGS, SHOULDERS, ARMS).
- Añadir endpoint `GET /plans?goal=SURPLUS&level=INTERMEDIATE` para filtrado combinado.

### Banco de Recetas
- Las recetas deben tener `goalType` para filtrar por objetivo.
- Añadir endpoint `GET /recipes?goal=DEFICIT` para obtener recetas orientadas al objetivo.
- El generador de planes nutricionales (`generateNutritionPlan`) debe filtrar recetas por `goalType` del usuario.

### IA / Análisis
- El campo `aiAnalysis` en `TrackingEntry` está preparado para almacenar: `{ feedback, progressScore, recommendations }`.
- La integración IA debe ir en `src/integrations/`.
- Para el MVP, puede ser un análisis simple basado en reglas antes de integrar un LLM externo.

### Android
- La app debe consumir la API REST del backend.
- Guardar el JWT en `EncryptedSharedPreferences`.
- La pantalla principal debe mostrar: objetivo actual, rutina del día y plan nutricional del día.

---

## Próximos Pasos Prioritarios

1. **[x] Añadir `goalType` a `WorkoutPlan` y `Recipe` en el schema** y migrar la BD.
2. **[x] Endpoint de filtrado** `GET /workouts/plans?goal=&level=` y `GET /nutrition/recipes?goal=`.
3. **[x] Poblar el banco de datos** con rutinas y recetas reales (seed script en `prisma/seed.ts`).
4. **[x] Mejorar `generateNutritionPlan`** para filtrar por `goalType` del usuario.
5. **[ ] Pantalla Home en Android** con resumen diario (rutina + nutrición + calorías).
6. **[ ] Módulo de tracking** con gráficas de progreso de peso y medidas.
7. **[ ] Integración IA** para análisis de progreso en `TrackingEntry.aiAnalysis`.

---

## Cómo Trabajar con este Agente

- Si te pido añadir una rutina o ejercicio, actualiza `schema.prisma` si es necesario y crea los endpoints correspondientes.
- Si te pido añadir una receta o plan nutricional, asegúrate de asociarla con un `goalType`.
- Si te pido una funcionalidad de Android, consúltame si necesitas el endpoint backend antes de implementar la UI.
- Si detectas un gap entre el schema actual y la funcionalidad solicitada, proponme el cambio antes de implementarlo.
- Pregúntame siempre antes de hacer breaking changes en el schema de base de datos.
