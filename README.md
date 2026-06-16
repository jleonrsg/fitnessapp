# 🏋️ AppFitness

Aplicación móvil Android + Backend REST API para **alcanzar tus objetivos físicos**: volumen, definición o mantenimiento. Combina un banco de rutinas estructuradas por días con registro de series reales e imágenes reales por ejercicio, un banco de recetas adaptadas a tus macros y seguimiento de progreso con fotos y análisis IA.

> ✅ Sprints 0–4 + Sprint A + Sprint B + Sprint C completados. Ver `.agent/agent.md` para el estado detallado y `docs/GUIA_PRUEBAS_LOCAL.md` para probarlo en local.

---

## 🎯 Objetivos de la App

| Objetivo | Descripción |
|----------|-------------|
| **Volumen** (`SURPLUS`) | Rutinas de hipertrofia + dieta hipercalórica con alto contenido en proteína |
| **Definición** (`DEFICIT`) | Rutinas de alta intensidad + dieta hipocalórica manteniendo masa muscular |
| **Mantenimiento** (`MAINTENANCE`) | Rutinas de acondicionamiento + dieta equilibrada |

---

## 🧱 Arquitectura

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

## 📦 Módulos

### 1. 🏃 Entrenamiento
- Planes por **objetivo** y **nivel**, organizados en **días navegables** (Empujes/Tracciones/Piernas) con selector de día y navegación lateral entre ejercicios.
- **Sesión activa** con tabla de series reales (reps × peso), tipos *Top Set / Back Off*, cronómetro, series añadibles, y selector de día integrado.
- **Imágenes reales por ejercicio** (Sprint C): cada ejercicio del seed enlaza con su foto real del catálogo abierto, visible tanto en el detalle como en la sesión activa.
- **Catálogo de ~2148 ejercicios** importado de fuentes abiertas (free-exercise-db + wger) con imágenes, instrucciones y atribución de licencia: `GET /api/exercises`.

### 2. 🥗 Nutrición
- Banco de recetas con macros completos e **ingredientes con cantidades expandibles**, filtrable por objetivo: `GET /api/nutrition/recipes?goal=`.
- Planes nutricionales generados con variedad (selección aleatoria entre las recetas del objetivo).
- **Generador de recetas IA** ajustadas a los macros restantes (Claude + validación Zod): `POST /api/nutrition/recipes/generate`.
- Buscador de alimentos sobre **Open Food Facts** (nombre o código de barras) desde la app.

### 3. 📊 Seguimiento
- Registro de peso + nota + **fotos tipadas FRONT/BACK/SIDE** (galería), con funcionamiento **offline-first**.
- **Gráfica de evolución del peso** y **comparador de fotos por fechas**.
- **Análisis IA real** de cada registro (Claude; fallback a reglas si no hay API key).
- **Revisión quincenal** (check-in): cumplimiento de entrenamiento y dieta, peso en ayunas, pasos y calidad del sueño.
- **Health Connect**: pasos de hoy y último peso en el Dashboard.

---

## 🚀 Inicio Rápido (Backend)

### Requisitos
- Node.js >= 18 · PostgreSQL en local

### Instalación y arranque

```bash
cd backend
npm install
cp .env.example .env       # rellena DATABASE_URL y genera secretos JWT
npm run prisma:migrate     # crea/actualiza el schema
npm run import:exercises   # catálogo de ejercicios (free-exercise-db + wger) — antes del seed
npm run prisma:seed        # 7 planes + 12 recetas base (resuelve imageUrls contra el catálogo)
npm run prisma:seed:extra  # +12 recetas (Sprint 2)
npm run dev                # http://localhost:3000
```

`ANTHROPIC_API_KEY` es opcional: sin ella, el análisis de progreso usa reglas y el generador de recetas IA responde 503.

> ⚠️ Si vas a re-ejecutar `prisma:seed` más de una vez en la misma BD, trunca antes para evitar planes duplicados:
> ```sql
> TRUNCATE "SetLog", "WorkoutSession", "Exercise", "WorkoutPlan" CASCADE;
> ```

---

## 📡 API Reference

### Autenticación — `/api/auth` *(rate limit 10/15min)*
```
POST /register   → Crear cuenta { token, refreshToken, user }
POST /login      → Login { token, refreshToken, user }
POST /refresh     → Renovar tokens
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
GET  /recipes?goal=DEFICIT   → Banco de recetas filtrable (con ingredientes)
POST /recipes/generate       → Receta IA por macros restantes (requiere ANTHROPIC_API_KEY)
POST /log                    → Registrar comida del día
```

### Seguimiento — `/api/tracking` *(auth)*
```
POST / → multipart: weightKg, note?, measurements?, photoTypes? ('["FRONT","BACK","SIDE"]'), photos (máx 3 × 5MB)
GET  / → Historial (incluye photosMeta y aiAnalysis)
```

### Check-ins — `/api/checkins` *(auth)*
```
POST / → { trainingScore 1-10, trainingNotes?, nutritionScore 1-10, nutritionNotes?, fastingWeightKg?, avgDailySteps?, sleepQuality? 1-5 }
GET  / → Historial de revisiones
```

---

## 🗃️ Fuentes de datos abiertas

| Fuente | Uso | Licencia |
|--------|-----|----------|
| [free-exercise-db](https://github.com/yuhonas/free-exercise-db) | ETL → catálogo de ejercicios con imágenes (873 ejercicios) | Unlicense |
| [wger](https://wger.de) | ETL → catálogo de ejercicios multilingüe (1725 ejercicios) | CC-BY-SA 4.0 |
| [Open Food Facts](https://world.openfoodfacts.org) | Consulta en vivo desde la app (alimentos/barcode) | ODbL |

El catálogo guarda `source`, `sourceId` y `license` por ejercicio para cumplir la atribución. Cada `Exercise` del seed referencia un `catalogSourceId` exacto para resolver sus `imageUrls` reales.

---

## 📁 Estructura del Proyecto

```
appfitnes/
├── README.md
├── .agent/agent.md           ← Especificación del agente de desarrollo
├── docs/GUIA_PRUEBAS_LOCAL.md← Guía paso a paso para probar en local
├── backend/
│   ├── prisma/
│   │   ├── schema.prisma     ← Modelos (User, WorkoutPlan, Exercise+imageUrls, SetLog, CheckIn, ExerciseCatalog…)
│   │   ├── seed.ts           ← Seed base (7 planes + 12 recetas) + resolveImages()
│   │   └── seed-extra-recipes.ts
│   ├── scripts/import-exercises.ts ← ETL de ejercicios
│   └── src/{index.ts, controllers/, routes/, schemas/, middleware/, integrations/, lib/, config/, utils/}
└── android-app/app/src/main/ ← Kotlin · Compose · Hilt · Room · Retrofit
    └── java/com/appfitness/
        ├── domain/model/WorkoutDay.kt    ← Sprint A: agrupación de ejercicios en días
        └── presentation/screens/activities/ ← WorkoutDetailScreen, ActiveWorkoutScreen, ActivitiesScreen
```

---

## 🛠️ Tecnologías

- **Backend**: Node.js · Express · TypeScript · Prisma · PostgreSQL · Zod · JWT (access+refresh) · Winston · express-rate-limit
- **IA**: Anthropic API (claude-haiku-4-5) con salidas validadas por Zod y fallback a reglas
- **Android**: Kotlin · Jetpack Compose · Hilt · Room · Retrofit · Coil · Health Connect · EncryptedSharedPreferences

---

## 🗺️ Próximos pasos

- **Sprint D (siguiente)** — Rediseño visual oscuro tipo MRQ: fondo oscuro, cards más elaboradas, tipografía más grande.
- Deuda técnica antes de release: migraciones Room reales (v1→v4), `BASE_URL` a `BuildConfig`, integración S3 real, escáner de barcode con ML Kit, completar imágenes para los 4 ejercicios sin equivalente exacto en el catálogo. Detalle completo en `.agent/agent.md`.
