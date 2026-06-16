# AppFitness Agent

> **Última actualización:** 2026-06-16 — ✅ SPRINTS 0–4 + SPRINT A + SPRINT B + SPRINT C + SPRINT D COMPLETADOS. Auth, validación, banco de datos real, paridad con la app de referencia (series, fotos, check-ins), IA real, ingredientes con cantidades en recetas, planes estructurados por días, imágenes reales de ejercicios, y rediseño visual oscuro (Montserrat, paleta energy orange, dashboard hero, cards elaboradas).

## Rol y Propósito

Eres el agente de desarrollo de **AppFitness**, una app Android (Kotlin/Compose) con backend Node.js que ayuda al usuario a conseguir sus objetivos físicos (volumen, definición o mantenimiento) mediante:

1. **Banco de rutinas** — planes y ejercicios por objetivo/nivel/grupo muscular, estructurados en **días navegables** (Empujes/Tracciones/Piernas), con **registro de series reales (peso × reps)**, **imágenes reales por ejercicio** y un **catálogo importado de ~2148 ejercicios**.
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
- **free-exercise-db** (Unlicense, 873 ejercicios con imágenes) — verificado: 873/873 mapeados, 0 sin categoría.
- **wger** (CC-BY-SA, multilingüe, 1725 ejercicios) — verificado en local con red.
- Catálogo total: **2148 ejercicios** en `ExerciseCatalog`, con `source`, `sourceId`, `license` para atribución. Endpoint `GET /api/exercises` con filtros + paginación.
- **Vinculación seed↔catálogo (Sprint C)**: cada ejercicio del seed (`Exercise`) referencia un `catalogSourceId` exacto del catálogo; el seed resuelve `imageUrls` en el momento de sembrar (`resolveImages()`), con red de seguridad adicional en el controller (`enrichExercises()`).

**Alimentos → Open Food Facts en vivo** (ODbL): `OpenFoodFactsApi` (Retrofit `@Named("offRetrofit")`, sin Bearer). Búsqueda por nombre o código de barras. Escáner de cámara con ML Kit = mejora futura.

**Recetas con macros → banco propio + IA**: seed ampliado (24 recetas) + `generateRecipeWithClaude` validado con Zod, persistido con `source:'ai-generated'`.

---

## Estado del Schema (Prisma) — modelos clave

- `User`, `WorkoutPlan`, `WorkoutSession` (sin cambios de Sprint 0/1).
- **`Exercise`** (Sprint A/C): mantiene `category` (PUSH/PULL/LEGS/SHOULDERS/ARMS) usado para agrupar en días virtuales; añade **`catalogSourceId String?`** y **`imageUrls String[] @default([])`** (Sprint C).
- **`SetLog`** (Sprint 3): series reales por sesión (`exerciseName` denormalizado, `setType` NORMAL/TOP_SET/BACK_OFF, `reps`, `weightKg`, `completed`).
- **`ExerciseCatalog`** (Sprint 2): banco importado (imágenes, instrucciones, equipment, level, source/license). Añadido **`@@index([sourceId])`** (Sprint C) para lookup rápido en seed/controller.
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
Sprint C: la respuesta de ejercicios incluye `imageUrls: string[]` (resueltas en seed; `enrichExercises()` como fallback si llegan vacías).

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
- **Reseed limpio**: si se re-ejecuta `prisma:seed` varias veces sin truncar antes, se duplican `WorkoutPlan`. Antes de resembrar en local: `TRUNCATE "SetLog", "WorkoutSession", "Exercise", "WorkoutPlan" CASCADE;` vía psql, y luego solo `npm run prisma:seed` (no hace falta repetir migrate/generate/import:exercises si el catálogo ya está poblado).

### Android
- DI completo vía Hilt (`di/AppModule.kt`). JWT en EncryptedSharedPreferences + AuthInterceptor.
- **Offline-first**: tracking guarda local con `isSynced=false` (rutas de archivo) y reenvía con `syncOfflineEntries`; sesiones serializan `setLogsJson`.
- Fotos: Photo Picker (`PickVisualMedia`), copia Uri→cache antes de subir, tipos FRONT/BACK/SIDE.
- Open Food Facts en `@Named("offRetrofit")` (sin token). Health Connect con degradación segura si no está disponible.
- **Ingredientes en recetas** (Sprint B): `RecipeEntity.ingredientsStr` usa separador `|` para serialización local. `Recipe.ingredients` en dominio es `List<String>`. `MealCard` expandible con `AnimatedVisibility`.
- **Planes por días** (Sprint A): `WorkoutDay.kt` agrupa `List<Exercise>` por `category` con `groupIntoDays()`; no requiere cambios de schema backend ni Room. `WorkoutDetailScreen` y `ActiveWorkoutScreen` añaden selector de día (FilterChips) que filtra los ejercicios mostrados.
- **Imágenes de ejercicios** (Sprint C): `Exercise.imageUrls: List<String>`; en Room se serializa como `imageUrlsStr` (CSV) en `ExerciseEntity` — **Room en v4** por este cambio de schema local. `ExerciseThumbnail` (detalle) y `ExerciseSmallThumbnail` (sesión activa) usan Coil `AsyncImage` con fallback a icono `FitnessCenter` si no hay imágenes.
- **Room destructivo**: se mantiene `fallbackToDestructiveMigration` (sin datos reales de usuario todavía). Si tras un bump de versión persisten datos viejos sin el campo nuevo, borrar datos de la app manualmente (Ajustes → Apps → AppFitness → Almacenamiento → Borrar datos) para forzar recreación limpia.
- **BASE_URL en dispositivo físico**: debe apuntar a la IP LAN del backend (ej. `192.168.1.47:3000`), nunca a `10.0.2.2` (esa IP es solo válida en emulador). Tras cambiar `BASE_URL` en `AppModule.kt`, hacer Build → Clean Project → Rebuild Project antes de Run, o el APK puede quedarse con la URL antigua.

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

**Sprint A — Reestructurar planes por días — ✅ COMPLETADO (2026-06-16)**
- [x] `WorkoutDay.kt`: agrupación de ejercicios por `category` en días virtuales (PUSH/PULL/LEGS/SHOULDERS/ARMS), sin cambios de schema.
- [x] `WorkoutDetailScreen`: selector de días (FilterChips), card grande de ejercicio con paginación por puntos, `AnimatedContent` deslizante, navegación Anterior/Siguiente, FAB "Empezar sesión".
- [x] `ActiveWorkoutScreen`: selector de día bajo TopAppBar, filtra ejercicios por día activo.
- [x] `ActivitiesScreen`: `WorkoutPlanCard` con badge "X días" y chips de días.
- Validado visualmente por el usuario (capturas de pantalla): navegación ←→ y contador X/Y funcionando.

**Sprint C — Fotos/vídeos en ejercicios — ✅ COMPLETADO Y VERIFICADO (2026-06-16)**
- [x] Schema: `Exercise.catalogSourceId` + `Exercise.imageUrls`; índice `@@index([sourceId])` en `ExerciseCatalog`.
- [x] Seed: cada ejercicio mapeado manualmente a su `sourceId` exacto de free-exercise-db; `resolveImages()` resuelve `imageUrls` en el momento del seed (30/34 ejercicios con imágenes; 4 sin equivalente exacto en el catálogo, ej. Burpees).
- [x] Controller: `enrichExercises()` como red de seguridad adicional si `imageUrls` llega vacío.
- [x] Android: `Exercise.imageUrls`, `ExerciseEntity.imageUrlsStr` (Room v4), `ExerciseDto.imageUrls`, serialización en `WorkoutRepositoryImpl`.
- [x] UI: `ExerciseThumbnail` (detalle, con gradiente) y `ExerciseSmallThumbnail` (sesión activa, 64×64dp) con Coil `AsyncImage`.
- Validado end-to-end por el usuario en dispositivo físico tras resolver: (a) duplicados de seed por reseed sin truncar, (b) caché de Room con schema antiguo (solucionado borrando datos de la app), (c) `BASE_URL` apuntando a IP de emulador en vez de IP LAN (solucionado con Clean+Rebuild).

**Sprint D — Rediseño visual oscuro — ✅ COMPLETADO (2026-06-16)**
- [x] `Color.kt`: paleta dark energy — `BackgroundDark #0D0D14`, `CardDark #1A1A2C`, `AccentOrange #FF6B35`, `AccentGold`, `AccentTeal`, `TextPrimary/Secondary`.
- [x] `Theme.kt`: tema oscuro forzado siempre (`AppColorScheme` único con `darkColorScheme`), barra de estado oscura.
- [x] `Type.kt`: tipografía Montserrat via Google Fonts (`ui-text-google-fonts`), escala completa M3 (display, headline, title, body, label) con pesos bold/black.
- [x] `build.gradle.kts`: añadida dependencia `androidx.compose.ui:ui-text-google-fonts` (versión gestionada por BOM).
- [x] `NavGraph.kt`: `NavigationBar` dark (`SurfaceDark`), items con acento naranja, icono `DirectionsRun` y `Restaurant` más descriptivos.
- [x] `DashboardScreen.kt`: rediseño completo — TopAppBar flat (sin azul), hero banner con gradiente naranja, grid 2×2 de `QuickActionCard` (icon badge + título + subtítulo), `HealthStatsRow` con `StatChip`.
- [x] `ActivitiesScreen.kt`: cards con strip de color izquierdo según objetivo (naranja/teal/gold), chips de días y tags de nivel más elaborados.
- [x] `WorkoutDetailScreen.kt`: TopAppBar dark, FAB naranja (`AccentOrange`), fix `ArrowBack` → `AutoMirrored`.
- [x] `ActiveWorkoutScreen.kt`: TopAppBar dark, fix `ArrowBack` → `AutoMirrored`.
- [x] `NutritionScreen.kt`, `TrackingScreen.kt`, `PhotoCompareScreen.kt`, `CheckInScreen.kt`, `FoodSearchScreen.kt`: TopAppBars dark, fix `ArrowBack` → `AutoMirrored`.
- [x] `WorkoutRepositoryImpl.kt`: eliminados logs de debug de Sprint C (`Log.d("SprintC", ...)`).
- Nota build: tras aplicar Sprint D hacer **Build → Clean Project → Rebuild Project** en Android Studio (nueva dependencia Gradle + cambio de tema rompe caché incremental).

---

## Deuda Técnica Pendiente (antes de release)
- **Migraciones Room reales**: ahora `fallbackToDestructiveMigration` (v4, antes v3 por Sprint C). Escribir `Migration` v1→v2→v3→v4 antes de publicar.
- **BASE_URL a BuildConfig** por buildType (ahora hardcodeada `192.168.1.47:3000`).
- **S3 real**: `s3.service.ts` es un mock; integrar AWS SDK.
- **Escáner de barcode** con CameraX + ML Kit (ahora código manual en el buscador OFF).
- **4 ejercicios del seed sin imagen** (Sprint C): Burpees y otros sin equivalente exacto en free-exercise-db; valorar mapeo aproximado adicional o ilustración propia.
- **Rotar** la API key de Anthropic y los secretos JWT que estuvieron en el `.env` histórico.
- Acción manual: `git rm --cached backend/.env` si aún estuviera trackeado.

---

## Cómo Trabajar con este Agente
- Rutina/ejercicio: actualiza `schema.prisma` si hace falta; respeta `source`/`license` si viene de wger/free-exercise-db. Si añades un ejercicio nuevo al seed, recuerda mapear su `catalogSourceId` contra el catálogo real (no asumir nombre en inglés 1:1).
- Receta/plan: asóciala a un `goalType`.
- UI Android: confirma que el endpoint backend existe antes de implementar.
- Gap schema↔funcionalidad o breaking change: **propónlo antes** de implementarlo.
- **Mantén este fichero actualizado** tras cada cambio relevante.
