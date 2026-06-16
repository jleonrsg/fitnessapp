# AppFitness Agent

> **Última actualización:** 2026-06-16 — ✅ SPRINTS 0–4 + A + B + C + D COMPLETADOS + HOTFIXES (Google Fonts, meal toggle, barra calórica). Estado real: ~70% hacia release. Ver sección Roadmap para sprints propuestos E–H.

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
- **`CheckIn`** (Sprint 3): revisión periódica (scores 1-10, notas, peso ayunas, pasos, sueño 1-5). Campo `photos Json?` existe pero no se usa todavía desde Android.
- `TrackingEntry` + **`photosMeta`** Json `[{url, type FRONT|BACK|SIDE|OTHER}]` (Sprint 3). URLs actualmente son dummy (S3 mock).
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
**Brechas Android**: `GET /recipes` y `POST /recipes/generate` existen en backend pero no tienen UI en la app.

### Tracking `/api/tracking` *(auth)*
`POST /` (multipart con `photoTypes`) · `GET /`
⚠️ Las URLs de fotos son dummy (S3 mock activo). `measurements` JSON acepta medidas corporales pero la app no las envía todavía.

### Check-ins `/api/checkins` *(auth, Sprint 3)*
`POST /` · `GET /`
**Brecha Android**: el historial de check-ins se puede obtener con `GET /` pero no hay pantalla de historial en la app.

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
- **Imágenes de ejercicios** (Sprint C): `Exercise.imageUrls: List<String>`; en Room se serializa como `imageUrlsStr` (CSV) en `ExerciseEntity` — **Room en v4** por este cambio de schema local. `ExerciseThumbnail` (detalle, con gradiente) y `ExerciseSmallThumbnail` (sesión activa, 64×64dp) usan Coil `AsyncImage` con fallback a icono `FitnessCenter` si no hay imágenes.
- **Room destructivo**: se mantiene `fallbackToDestructiveMigration` (v4, antes v3 por Sprint C). Si tras un bump de versión persisten datos viejos sin el campo nuevo, borrar datos de la app manualmente (Ajustes → Apps → AppFitness → Almacenamiento → Borrar datos) para forzar recreación limpia.
- **BASE_URL en dispositivo físico**: debe apuntar a la IP LAN del backend (ej. `192.168.1.47:3000`), nunca a `10.0.2.2` (esa IP es solo válida en emulador). Tras cambiar `BASE_URL` en `AppModule.kt`, hacer Build → Clean Project → Rebuild Project antes de Run, o el APK puede quedarse con la URL antigua.
- **Google Fonts (Sprint D)**: `Type.kt` usa `GoogleFont.Provider` con `certificates = listOf<List<ByteArray>>()` (sin validación de cert = válido para desarrollo). La librería `ui-text-google-fonts:1.6.1` (BOM 2024.02.00) no bundlea `font_certs.xml`; si en producción se necesita validación, crear `res/values/font_certs.xml` con los certs oficiales de GMS.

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
- [x] `Type.kt`: tipografía Montserrat via Google Fonts (`ui-text-google-fonts`), escala completa M3 (display, headline, title, body, label) con pesos bold/black. Fix build error: usa `certificates = listOf<List<ByteArray>>()` para evitar `R.array` inexistente.
- [x] `build.gradle.kts`: añadida dependencia `androidx.compose.ui:ui-text-google-fonts` (versión gestionada por BOM).
- [x] `NavGraph.kt`: `NavigationBar` dark (`SurfaceDark`), items con acento naranja, icono `DirectionsRun` y `Restaurant` más descriptivos.
- [x] `DashboardScreen.kt`: rediseño completo — TopAppBar flat (sin azul), hero banner con gradiente naranja, grid 2×2 de `QuickActionCard` (icon badge + título + subtítulo), `HealthStatsRow` con `StatChip`.
- [x] `ActivitiesScreen.kt`: cards con strip de color izquierdo según objetivo (naranja/teal/gold), chips de días y tags de nivel más elaborados.
- [x] `WorkoutDetailScreen.kt`, `ActiveWorkoutScreen.kt`, `NutritionScreen.kt`, `TrackingScreen.kt`, `PhotoCompareScreen.kt`, `CheckInScreen.kt`, `FoodSearchScreen.kt`: TopAppBars dark, fix `ArrowBack` → `AutoMirrored`.
- [x] `WorkoutRepositoryImpl.kt`: eliminados logs de debug de Sprint C.
- Nota build: tras aplicar Sprint D hacer **Build → Clean Project → Rebuild Project** en Android Studio (nueva dependencia Gradle + cambio de tema rompe caché incremental).

**Hotfix — Meal Toggle + Calorie Bar (2026-06-16)**
- [x] `NutritionRepository`: añadido `unlogMeal(mealId, calories, dateMillis)`.
- [x] `NutritionRepositoryImpl`: implementado `unlogMeal` (elimina ID del CSV, resta calorías con `coerceAtLeast(0f)`).
- [x] `UnlogMealUseCase` + provisionado en `AppModule`.
- [x] `NutritionViewModel`: `logMeal` reemplazado por `toggleMeal` (decide log/unlog según estado de `dailyLog`).
- [x] `NutritionScreen`: botón de comida siempre habilitado (toggle); barra calórica usa `meals.sumOf { it.calories }` como denominador (no `calorieGoal` hardcodeado).

---

## Sprints Propuestos

### Sprint E — Nutrición Rica *(siguiente)*
Cerrar las brechas de la pantalla de nutrición: dos endpoints del backend sin UI y mejoras de UX sin cambios de schema.

**Scope:**
- [ ] **Banco de recetas**: nuevo bottom-sheet o pantalla `RecipesBankScreen` que llama a `GET /api/nutrition/recipes?goal=` y lista todas las recetas disponibles para el objetivo del usuario (imagen, nombre, macros). Permite ver ingredientes/instrucciones de cualquier receta.
- [ ] **Generador IA**: botón "Generar receta IA" en `NutritionScreen` (o dentro del banco) → dialog que muestra calorías/proteína restantes del día → llama a `POST /api/nutrition/recipes/generate` → muestra la receta generada.
- [ ] **Resumen semanal de macros**: card en `NutritionScreen` con promedio de calorías/proteína/carbs/grasa de los últimos 7 días (calculado desde el historial de `DailyLog` ya disponible en Room).
- [ ] **NutritionApi**: añadir `getRecipes(goal: String?)` y `generateRecipe(request)` a la interfaz Retrofit (endpoints ya existen, faltan los bindings Android).
- Sin cambios de schema Room ni backend.

### Sprint F — Tracking Mejorado
Cerrar brechas de seguimiento: medidas corporales, historial de check-ins y S3 real.

**Scope:**
- [ ] **Medidas corporales**: añadir campos opcionales (pecho, cintura, cadera, brazo, muslo) en `NewEntrySheet`. Backend ya acepta `measurements` JSON en `POST /api/tracking`. Mostrar en `TrackingCard` si existen.
- [ ] **Historial de Check-Ins**: nueva sub-pantalla accesible desde el botón Check-In del dashboard → lista de check-ins pasados con puntuación training/nutrition → gráfica simple de tendencia (últimas 6 semanas).
- [ ] **S3 real**: implementar `uploadToS3()` con AWS SDK v3 (`@aws-sdk/client-s3`). Requiere `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_BUCKET` en `.env`.
- [ ] **Etiquetas de foto**: en `TrackingCard` y `PhotoCompareScreen`, mostrar badge FRENTE/ESPALDA/LADO sobre cada foto.
- Sin cambios de schema Prisma; Room puede necesitar `MeasurementsEntity` o serialización JSON en `TrackingEntryEntity`.

### Sprint G — Workout UX
Mejorar la experiencia de entrenamiento activo sin cambios de schema.

**Scope:**
- [ ] **Temporizador de descanso**: al marcar una serie como completada en `ActiveWorkoutScreen`, mostrar un overlay `CountdownTimer` configurable (60s/90s/120s). Dismiss manual o auto-dismiss al llegar a 0.
- [ ] **Galería de imágenes**: en `WorkoutDetailScreen`, si `exercise.imageUrls.size > 1`, mostrar carrusel deslizable (dots indicator ya existe, ampliar a AsyncImage por página).
- [ ] **Historial de sesiones**: nueva pantalla `SessionHistoryScreen` accesible desde `ActivitiesScreen` → lista de sesiones pasadas con fecha, duración, día entrenado y sets registrados. Endpoint `GET /api/workouts/sessions` ya existe y devuelve sets.
- [ ] **Set por defecto inteligente**: en `ActiveWorkoutScreen`, si el usuario ya tiene sesiones anteriores del mismo ejercicio, pre-rellenar reps/peso con el valor de la última sesión (disponible en historial de sets).
- Sin cambios de schema ni backend.

### Sprint H — Pulido y Release
Deuda técnica y preparación para distribución.

**Scope:**
- [ ] **Migraciones Room reales**: escribir `Migration` v1→v2→v3→v4 (actualmente `fallbackToDestructiveMigration`). Necesario antes de Play Store.
- [ ] **BASE_URL a BuildConfig**: `debug` apunta a IP local, `release` a dominio de producción. Eliminar hardcode en `AppModule.kt`.
- [ ] **Indicador offline**: mostrar banner/chip "Sin conexión — datos locales" cuando no hay red. Flag `isSynced=false` ya existe en `DailyLogEntity` y `TrackingEntryEntity`.
- [ ] **Barcode scanner**: reemplazar campo manual de código en `FoodSearchScreen` por CameraX + ML Kit Barcode Scanning.
- [ ] **Re-request Health Connect**: si el permiso fue denegado o revocado, ofrecer flujo para re-solicitarlo desde `DashboardScreen` sin forzar reinicio.
- [ ] **Rotar secretos**: API key de Anthropic y secretos JWT que estuvieron en el `.env` histórico.
- [ ] `git rm --cached backend/.env` si aún estuviera trackeado.
- [ ] **4 ejercicios del seed sin imagen** (Sprint C): Burpees y otros sin equivalente exacto en free-exercise-db; valorar mapeo aproximado adicional o ilustración propia.

---

## Brechas Conocidas (antes de release)

| Área | Problema | Impacto |
|------|----------|---------|
| S3 | `uploadToS3()` es mock — fotos no persisten | Alto: fotos de progreso se pierden |
| Medidas corporales | Backend acepta `measurements` pero UI no las envía | Medio: dato de seguimiento perdido |
| Recetas IA | `POST /recipes/generate` sin UI Android | Medio: funcionalidad IA invisible |
| CheckIn historial | `GET /checkins` sin pantalla de historial | Medio: check-ins sin visualización |
| Sesiones historial | `GET /sessions` sin pantalla de historial | Medio: progreso de workout sin vista |
| Room migraciones | `fallbackToDestructiveMigration` borra datos en updates | Alto para release |
| Google Fonts certs | Modo desarrollo (lista vacía); en prod necesita `font_certs.xml` | Bajo para dev, medio para release |

---

## Deuda Técnica Pendiente (antes de release)
- **Migraciones Room reales**: ahora `fallbackToDestructiveMigration` (v4). Escribir `Migration` v1→v2→v3→v4 antes de publicar.
- **BASE_URL a BuildConfig** por buildType (ahora hardcodeada `192.168.1.47:3000`).
- **S3 real**: `s3.service.ts` es un mock; integrar `@aws-sdk/client-s3`.
- **Escáner de barcode** con CameraX + ML Kit (ahora código manual en el buscador OFF).
- **4 ejercicios del seed sin imagen** (Sprint C): Burpees y otros sin equivalente exacto en free-exercise-db.
- **Rotar** la API key de Anthropic y los secretos JWT que estuvieron en el `.env` histórico.
- Acción manual: `git rm --cached backend/.env` si aún estuviera trackeado.
- **Google Fonts certs**: `certificates = listOf<List<ByteArray>>()` válido para dev. En producción crear `res/values/font_certs.xml` con certs GMS oficiales del [repositorio de muestras Android](https://github.com/android/user-interface-samples/tree/main/DownloadableFont).

---

## Cómo Trabajar con este Agente
- Rutina/ejercicio: actualiza `schema.prisma` si hace falta; respeta `source`/`license` si viene de wger/free-exercise-db. Si añades un ejercicio nuevo al seed, recuerda mapear su `catalogSourceId` contra el catálogo real (no asumir nombre en inglés 1:1).
- Receta/plan: asóciala a un `goalType`.
- UI Android: confirma que el endpoint backend existe antes de implementar.
- Gap schema↔funcionalidad o breaking change: **propónlo antes** de implementarlo.
- **Mantén este fichero actualizado** tras cada cambio relevante.
