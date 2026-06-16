# AppFitness

Aplicación móvil Android + Backend REST API para **alcanzar tus objetivos físicos**: volumen, definición o mantenimiento. Combina un banco de rutinas estructuradas por días con registro de series reales e imágenes reales por ejercicio, un banco de recetas adaptadas a tus macros y seguimiento de progreso con fotos y análisis IA.

> ✅ Sprints 0–4 + A + B + C + D completados (~70% hacia release). Ver `.agent/agent.md` para estado detallado y sprints propuestos. Ver `docs/GUIA_PRUEBAS_LOCAL.md` para probarlo en local.

---

## Objetivos de la App

| Objetivo | Descripción |
|----------|-------------|
| **Volumen** (`SURPLUS`) | Rutinas de hipertrofia + dieta hipercalórica con alto contenido en proteína |
| **Definición** (`DEFICIT`) | Rutinas de alta intensidad + dieta hipocalórica manteniendo masa muscular |
| **Mantenimiento** (`MAINTENANCE`) | Rutinas de acondicionamiento + dieta equilibrada |

---

## Arquitectura

```
┌─────────────────────┐        ┌────────────────────────┐
│   Android App       │◄──────►│   Backend API           │
│ Kotlin · Compose    │  REST  │ Node.js · Express · TS  │
│ Hilt · Room · Coil  │        └──────────┬─────────────┘
│ Health Connect      │                   │
└─────────┬───────────┘                   ▼
          │                       ┌───────────────┐
          ▼                       │  PostgreSQL    │
  Open Food Facts (vivo)          │  (via Prisma)  │
                                  └───────────────┘
          Anthropic API (análisis de progreso + recetas IA)
```

---

## Módulos

### 1. Entrenamiento
- Planes por **objetivo** y **nivel**, organizados en **días navegables** (Empujes/Tracciones/Piernas) con selector de día y navegación lateral entre ejercicios.
- **Sesión activa** con tabla de series reales (reps × peso), tipos *Top Set / Back Off*, cronómetro, series añadibles y selector de día integrado.
- **Imágenes reales por ejercicio** (Sprint C): cada ejercicio del seed enlaza con su foto real del catálogo abierto, visible en el detalle y en la sesión activa.
- **Catálogo de ~2148 ejercicios** importado de fuentes abiertas (free-exercise-db + wger): `GET /api/exercises`.

### 2. Nutrición
- Plan nutricional diario con comidas del objetivo. Barra de progreso calórico basada en la suma real de las comidas del plan (no un objetivo hardcodeado).
- **Toggle de comidas**: marca y desmarca comidas consumidas; las calorías se suman y restan en tiempo real.
- **Ingredientes expandibles** por receta con cantidades (`AnimatedVisibility`).
- **Generador de recetas IA** ajustadas a macros restantes (Claude + Zod): `POST /api/nutrition/recipes/generate` — *pendiente de UI Android (Sprint E)*.
- Buscador de alimentos en **Open Food Facts** (nombre o código de barras).

### 3. Seguimiento
- Registro de peso + nota + **fotos tipadas FRONT/BACK/SIDE** (galería), con funcionamiento **offline-first** (`isSynced` flag).
- **Gráfica de evolución del peso** y **comparador de fotos por fechas**.
- **Análisis IA real** de cada registro (Claude; fallback a reglas si no hay API key).
- **Revisión quincenal** (check-in): 7 campos — cumplimiento training/dieta (1-10), peso en ayunas, pasos y calidad del sueño.
- **Health Connect**: pasos de hoy y último peso en el Dashboard.

> ⚠️ Las fotos se seleccionan correctamente desde la galería pero el backend usa un S3 mock. Las URLs son placeholder hasta integrar AWS SDK real (Sprint F).

---

## Inicio Rápido (Backend)

### Requisitos
- Node.js >= 18 · PostgreSQL en local

### Instalación y arranque

```bash
cd backend
npm install
cp .env.example .env       # rellena DATABASE_URL, JWT_SECRET, JWT_REFRESH_SECRET
npm run prisma:migrate     # crea/actualiza el schema
npm run import:exercises   # catálogo de ejercicios — DEBE ejecutarse ANTES del seed
npm run prisma:seed        # 7 planes + 24 recetas base (resuelve imageUrls contra el catálogo)
npm run dev                # http://localhost:3000
```

`ANTHROPIC_API_KEY` es opcional: sin ella el análisis de progreso usa reglas y el generador de recetas IA responde 503.

> ⚠️ Si re-ejecutas `prisma:seed` en la misma BD, trunca antes para evitar planes duplicados:
> ```sql
> TRUNCATE "SetLog", "WorkoutSession", "Exercise", "WorkoutPlan" CASCADE;
> ```

---

## API Reference

### Autenticación — `/api/auth` *(rate limit 10/15min)*
```
POST /register   → Crear cuenta { token, refreshToken, user }
POST /login      → Login { token, refreshToken, user }
POST /refresh    → Renovar tokens
GET  /me [auth]  → Usuario actual
```

### Rutinas — `/api/workouts` *(auth)*
```
GET  /?goal=SURPLUS&level=INTERMEDIATE → Planes con filtros (+ ejercicios + imageUrls)
GET  /:id                              → Detalle de plan
POST /sessions                         → Registrar sesión (admite setLogs[]: series reales)
GET  /sessions                         → Historial con series
```

### Catálogo de ejercicios — `/api/exercises` *(auth)*
```
GET /?category=PUSH&muscle=chest&level=BEGINNER&q=press&page=1&limit=20
GET /:id
```

### Nutrición — `/api/nutrition` *(auth)*
```
GET  /                       → Plan actual
POST /                       → Generar plan (recetas del objetivo, con variedad)
GET  /recipes?goal=DEFICIT   → Banco de recetas filtrable (con ingredientes)  ← sin UI Android aún
POST /recipes/generate       → Receta IA por macros restantes (requiere ANTHROPIC_API_KEY)  ← sin UI Android aún
POST /log                    → Registrar/desregistrar comida del día
```

### Seguimiento — `/api/tracking` *(auth)*
```
POST / → multipart: weightKg, note?, measurements?, photoTypes? ('["FRONT","BACK","SIDE"]'), photos (máx 3 × 5MB)
GET  / → Historial (incluye photosMeta y aiAnalysis)
```
> `measurements` JSON acepta medidas corporales pero la app no las envía todavía (Sprint F).

### Check-ins — `/api/checkins` *(auth)*
```
POST / → { trainingScore 1-10, trainingNotes?, nutritionScore 1-10, nutritionNotes?, fastingWeightKg?, avgDailySteps?, sleepQuality? 1-5 }
GET  / → Historial de revisiones  ← sin pantalla Android aún (Sprint F)
```

---

## Fuentes de datos abiertas

| Fuente | Uso | Licencia |
|--------|-----|----------|
| [free-exercise-db](https://github.com/yuhonas/free-exercise-db) | ETL → catálogo de ejercicios con imágenes (873 ejercicios) | Unlicense |
| [wger](https://wger.de) | ETL → catálogo de ejercicios multilingüe (1725 ejercicios) | CC-BY-SA 4.0 |
| [Open Food Facts](https://world.openfoodfacts.org) | Consulta en vivo desde la app (alimentos/barcode) | ODbL |

El catálogo guarda `source`, `sourceId` y `license` por ejercicio para cumplir la atribución. Cada `Exercise` del seed referencia un `catalogSourceId` exacto para resolver sus `imageUrls` reales.

---

## Estructura del Proyecto

```
appfitness/
├── README.md
├── .agent/agent.md              ← Especificación del agente + roadmap
├── docs/GUIA_PRUEBAS_LOCAL.md   ← Guía paso a paso para probar en local
├── backend/
│   ├── prisma/
│   │   ├── schema.prisma        ← 11 modelos (User, WorkoutPlan, Exercise+imageUrls, SetLog, CheckIn, ExerciseCatalog…)
│   │   ├── seed.ts              ← 7 planes + 24 recetas + resolveImages()
│   │   └── seed-extra-recipes.ts
│   ├── scripts/import-exercises.ts  ← ETL de ejercicios (free-exercise-db + wger)
│   └── src/{index.ts, controllers/, routes/, schemas/, middleware/, integrations/, lib/}
└── android-app/app/src/main/
    └── java/com/appfitness/
        ├── di/AppModule.kt                      ← Hilt DI
        ├── domain/model/WorkoutDay.kt            ← Sprint A: agrupación de ejercicios en días
        ├── presentation/theme/                   ← Sprint D: paleta dark + Montserrat
        └── presentation/screens/
            ├── dashboard/DashboardScreen.kt      ← Hero banner + Health Connect + QuickActions
            ├── activities/                       ← ActivitiesScreen + WorkoutDetail + ActiveWorkout
            ├── nutrition/NutritionScreen.kt      ← Toggle comidas + barra calórica real
            ├── tracking/                         ← TrackingScreen + WeightChart + PhotoCompare
            ├── checkin/CheckInScreen.kt          ← Formulario biweekly
            └── food/FoodSearchScreen.kt          ← Open Food Facts search
```

---

## Tecnologías

- **Backend**: Node.js · Express · TypeScript · Prisma · PostgreSQL · Zod · JWT (access+refresh) · Winston · express-rate-limit
- **IA**: Anthropic API (claude-haiku-4-5) con salidas validadas por Zod y fallback a reglas
- **Android**: Kotlin · Jetpack Compose · Material3 (dark theme) · Montserrat (Google Fonts) · Hilt · Room v4 · Retrofit · Coil · Health Connect · EncryptedSharedPreferences

---

## Próximos pasos

| Sprint | Área | Descripción |
|--------|------|-------------|
| **E** | Nutrición | Banco de recetas navegable + UI para generador IA + resumen semanal de macros |
| **F** | Tracking | Medidas corporales en formulario + historial de check-ins con gráfica + S3 real |
| **G** | Workout | Temporizador de descanso + galería de imágenes + historial de sesiones |
| **H** | Release | Migraciones Room reales + BASE_URL a BuildConfig + barcode scanner + secretos rotados |

Detalle completo de cada sprint y deuda técnica en `.agent/agent.md`.
