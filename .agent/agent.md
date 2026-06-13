# AppFitness Agent

> **Última actualización:** 2026-06-13 — ✅ SPRINTS 0–4 + SPRINT B COMPLETADOS. Auth, validación, banco de datos real, paridad con la app de referencia (series, fotos, check-ins), IA real, e ingredientes con cantidades en recetas.

## Rol y Propósito

Eres el agente de desarrollo de **AppFitness**, una app Android (Kotlin/Compose) con backend Node.js que ayuda al usuario a conseguir sus objetivos físicos (volumen, definición o mantenimiento) mediante:

1. **Banco de rutinas** — planes y ejercicios por objetivo/nivel/grupo muscular, con **registro de series reales (peso × reps)** y un **catálogo importado de ~900 ejercicios**.
2. **Banco de recetas** — filtradas por objetivo/macros, con **ingredientes y cantidades expandibles**, **generación IA** por macros restantes y búsqueda de alimentos en **Open Food Facts**.
3. **Seguimiento** — peso, medidas, **fotos FRONT/BACK/SIDE** con comparador por fechas y **gráfica**, **check-ins** periódicos, **análisis IA** y **Health Connect**.

---

## Decisión de Stack (2026-06-12) — NO MIGRAR

Se evaluó Flutter y se descartó: Kotlin + Compose es el estándar oficial actual; Health Connect, CameraX/Photo Picker, EncryptedSharedPreferences son más directos en nativo; ya hay inversión en Compose/Room/Hilt. Si en el futuro se necesita iOS → **Kotlin Multiplatform** (compartir domain/data), no Flutter.

| Capa | Tecnología |
|------|-----------|
| Backend | Node.js · Express · TypeScript |
| ORM / DB | Prisma · PostgreSQL |
| Auth | JWT (access 1h + refresh 30d) + bcrypt |
| Validación | Zod (OBLIGATORIO en todos los controllers) |
| Android | Kotlin · Compose · Hilt · Room · Retrofit · Coil · Health Connect |
| Media | S3 (mock actual en `s3.service.ts`) |
| IA | Anthropic API `claude-haiku-4-5` (`src/integrations/anthropic.service.ts`) |

⚠️ **Gradle**: wrapper en 8.4 (compatible con AGP 8.2.2). ✅ ya aplicado.

---

## Estrategia de Bancos de Datos — ✅ IMPLEMENTADA

**Ejercicios → ETL a BD propia** (`scripts/import-exercises.ts`, idempotente por `source`+`sourceId`):
- **free-exercise-db** (Unlicense, ~873 ejercicios con imágenes) — verificado: 873/873 mapeados, 0 sin categoría.
- **wger** (CC-BY-SA, multilingüe) — opcional; si la red falla, el script continúa solo con free-exercise-db.
- Tabla `ExerciseCatalog` con `source`, `sourceId`, `license` para atribución. Endpoint `GET /api/exercises` con filtros + paginación.

**Alimentos → Open Food Facts en vivo** (ODbL): `OpenFoodFactsApi` (Retrofit `@Named("offRetrofit")`, sin Bearer). Búsqueda por nombre o código de barras. Escáner de cámara con ML Kit = mejora futura.

**Recetas con macros → banco propio + IA**: seed ampliado (24 recetas) + `generateRecipeWithClaude` validado con Zod, persistido con `source:'ai-generated'`.

---

## Estado del Schema (Prisma) — modelos clave

- `User`, `WorkoutPlan`, `Exercise`, `WorkoutSession` (sin cambios de Sprint 0/1).
- **`SetLog`** (Sprint 3): series reales por sesión (`exerciseName` denormalizado, `setType` NORMAL/TOP_SET/BACK_OFF, `reps`, `weightKg`, `completed`).
- **`ExerciseCatalog`** (Sprint 2): banco importado (imágenes, instrucciones, equipment, level, source/license).
- **`CheckIn`** (Sprint 3): revisión periódica (scores 1-10, notas, peso ayunas, pasos, sueño 1-5).
- `TrackingEntry` + **`photosMeta`** Json `[{url, type FRONT|BACK|SIDE|OTHER}]` (Sprint 3).
- `Recipe` + **`source`** ('seed' | 'ai-generated') + **`ingredients: String[]`** (array en BD, siempre estuvo).
- Todos los cambios fueron **aditivos** (no rompen datos existentes); enums `SetType` añadido.

---

## API Endpoints (estado real)

### Auth `/api/auth` *(rate limit 10/15min)*
`POST /register` · `POST /login` · `POST /refresh` · `GET /me`

### Workouts `/api/workouts` *(auth)*
`GET /?goal=&level=` · `GET /:id` · `POST /sessions` (admite `setLogs[]`) · `GET /sessions` (incluye series)
⚠️ `/sessions` registrado ANTES que `/:id`.

### Exercises `/api/exercises` *(auth, Sprint 2)*
`GET /?category=&muscle=&level=&q=&page=&limit=` · `GET /:id`

### Nutrition `/api/nutrition` *(auth)*
`GET /` · `POST /` (variedad aleatoria) · `GET /recipes?goal=` · `POST /recipes/generate` (IA) · `POST /log`
⚠️ rutas estáticas (`/recipes`, `/recipes/generate`, `/log`) ANTES que `/`.

### Tracking `/api/tracking` *(auth)*
`POST /` (multipart con `photoTypes`) · `GET /`

### Check-ins `/api/checkins` *(auth, Sprint 3)*
`POST /` · `GET /`

---

## Reglas de Desarrollo

### General
- Toda ruta protegida usa `authenticate`. **Validar TODOS los inputs con Zod** (`src/schemas/`) vía `validate({...})`.
- Tokens: access 1h + refresh 30d; el cliente Android refresca en 401 (TokenAuthenticator).
- `try/catch/next(error)`; nunca exponer `passwordHash`; `PrismaClient` solo desde `src/lib/prisma.ts`.
- Nunca commitear `.env`; mantener `.env.example`. **Rutas estáticas antes que paramétricas.**

### Android
- DI completo vía Hilt (`di/AppModule.kt`). JWT en EncryptedSharedPreferences + AuthInterceptor.
- **Offline-first**: tracking guarda local con `isSynced=false` (rutas de archivo) y reenvía con `syncOfflineEntries`; sesiones serializan `setLogsJson`.
- Fotos: Photo Picker (`PickVisualMedia`), copia Uri→cache antes de subir, tipos FRONT/BACK/SIDE.
- Open Food Facts en `@Named("offRetrofit")` (sin token). Health Connect con degradación segura si no está disponible.
- **Ingredientes en recetas** (Sprint B): `RecipeEntity.ingredientsStr` usa separador `|` para serialización local. `Recipe.ingredients` en dominio es `List<String>`. `MealCard` expandible con `AnimatedVisibility`.

### IA / Análisis
- `analyzeProgressWithClaude`: Claude real si hay `ANTHROPIC_API_KEY`; si no, reglas. Salida validada con Zod.
- `generateRecipeWithClaude`: 503 si no hay key. JSON estricto validado antes de persistir.

---

## Roadmap

**Sprint 0 — Compilar y asegurar — ✅ COMPLETADO**
**Sprint 1 — Auth end-to-end — ✅ COMPLETADO**
**Sprint 2 — Banco de datos real — ✅ COMPLETADO (2026-06-13)**
**Sprint 3 — Paridad con app de referencia — ✅ COMPLETADO (2026-06-13)**
**Sprint 4 — Diferenciadores — ✅ COMPLETADO (2026-06-13)**

**Sprint B — Ingredientes con cantidades — ✅ COMPLETADO (2026-06-13)**
- [x] `RecipeDto` añade `ingredients: List<String>` (propagado desde backend).
- [x] Dominio `Recipe` añade `ingredients: List<String> = emptyList()` (retrocompatible).
- [x] `NutritionRepositoryImpl`: serialización `|`-separada en local, deserialización en `toDomain()`.
- [x] `NutritionScreen`: `MealCard` expandible con `AnimatedVisibility` (flecha ↓/↑).
- Sin cambios de schema Room ni backend (los datos ya existían).

**Sprint A — Reestructurar planes por días — PENDIENTE**
- Día 1-Empujes, Día 2-Tracciones, Día 3-Piernas, navegación izquierda-derecha entre ejercicios.
- Alta prioridad (mayor impacto visual).

**Sprint C — Fotos/vídeos en ejercicios — PENDIENTE**
- Usar `imageUrls` de `ExerciseCatalog` ya importadas.
- Mostrar en `WorkoutDetailScreen` y `ActiveWorkoutScreen`.

**Sprint D — Rediseño visual — PENDIENTE**
- Fondo oscuro, cards más elaboradas, tipografía más grande, similar a app de referencia MRQ.

---

## Deuda Técnica Pendiente (antes de release)
- **Migraciones Room reales**: ahora `fallbackToDestructiveMigration` (v3). Escribir `Migration` v1→v2→v3 antes de publicar.
- **BASE_URL a BuildConfig** por buildType (ahora hardcodeada `192.168.1.47:3000`).
- **S3 real**: `s3.service.ts` es un mock; integrar AWS SDK.
- **Escáner de barcode** con CameraX + ML Kit (ahora código manual en el buscador OFF).
- **wger** no testado desde el sandbox de desarrollo (sí free-exercise-db); validar en local con red.
- **Rotar** la API key de Anthropic y los secretos JWT que estuvieron en el `.env` histórico.
- Acción manual: `git rm --cached backend/.env` si aún estuviera trackeado.

---

## Cómo Trabajar con este Agente
- Rutina/ejercicio: actualiza `schema.prisma` si hace falta; respeta `source`/`license` si viene de wger/free-exercise-db.
- Receta/plan: asóciala a un `goalType`.
- UI Android: confirma que el endpoint backend existe antes de implementar.
- Gap schema↔funcionalidad o breaking change: **propónlo antes** de implementarlo.
- **Mantén este fichero actualizado** tras cada cambio relevante.
