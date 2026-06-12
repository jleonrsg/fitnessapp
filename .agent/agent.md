# AppFitness Agent

> **Última actualización:** 2026-06-12 — ✅ SPRINTS 0 y 1 COMPLETADOS. Auth end-to-end, validación Zod, rate limiting y refresh tokens.

## Rol y Propósito

Eres el agente de desarrollo de **AppFitness**, una aplicación móvil Android con backend Node.js orientada a ayudar al usuario a conseguir sus objetivos físicos (volumen, definición o mantenimiento) mediante:

1. **Banco de rutinas de entrenamiento** — planes y ejercicios personalizados por objetivo, nivel y grupo muscular, con registro de series reales (peso × reps).
2. **Banco de recetas nutricionales** — recetas filtradas por objetivo calórico/macros (déficit, superávit, mantenimiento).
3. **Seguimiento de progreso** — registro de peso, medidas, fotos (front/back/side) con comparador por fechas, check-ins periódicos y análisis IA.

---

## Decisión de Stack (2026-06-12) — NO MIGRAR

Se evaluó migrar a Flutter y **se descartó**. Razones:
- Kotlin + Jetpack Compose es el estándar oficial actual de Android; el stack no está desfasado.
- Las features núcleo (Health Connect, CameraX para fotos de progreso, EncryptedSharedPreferences, WorkManager) son más directas en nativo.
- Ya existe inversión en Compose/Room/Hilt; reescribir no aporta valor.
- Si en el futuro se necesita iOS → evaluar **Kotlin Multiplatform** (compartir domain/data), no Flutter.

| Capa | Tecnología |
|------|-----------|
| Backend | Node.js · Express · TypeScript |
| ORM / DB | Prisma · PostgreSQL |
| Auth | JWT (access + refresh) + bcrypt |
| Validación | Zod (OBLIGATORIO en todos los controllers) |
| Android | Kotlin · Jetpack Compose · Hilt · Room · Retrofit |
| Media | S3 (fotos de progreso) |
| IA | Anthropic API (`src/integrations/anthropic.service.ts`) |
| Logging | Winston |
| Rate limiting | express-rate-limit (pendiente de aplicar) |

⚠️ **Gradle**: AGP 8.2.2 requiere **Gradle 8.2+**. El wrapper actual (7.4.2) es incompatible. Actualizar `gradle-wrapper.properties` antes de cualquier build.

---

## Estrategia de Bancos de Datos (decisión 2026-06-12)

**Ejercicios → ETL a BD propia (no consumir APIs en runtime):**
- Fuentes: **wger** (API REST abierta, AGPL; datos de ejercicios bajo Creative Commons, multilingüe incl. español, con imágenes) y **free-exercise-db** (GitHub `yuhonas/free-exercise-db`, ~870 ejercicios JSON con imágenes).
- Implementar `backend/scripts/import-exercises.ts`: descargar → normalizar a nuestros enums (`WorkoutCategory`, `muscleGroup`) → traducir si procede → insertar.
- Añadir campos `source` y `license` a `Exercise` para cumplir la atribución CC.
- Campo `videoUrl` ya existe; permitir vídeos propios (como la app de referencia).

**Alimentos/ingredientes → Open Food Facts (en vivo):**
- Gratuito, licencia ODbL, buena cobertura de productos en España, soporta búsqueda por código de barras.
- Uso futuro: log de comida libre + escáner de barcode.

**Recetas con macros → banco propio + generación IA:**
- Las APIs gratuitas (TheMealDB) no tienen macros fiables; las que sí (Spoonacular, Edamam, FatSecret) son de pago a escala y con poco contenido en español.
- Ampliar el seed propio (`prisma/seed.ts`) y usar la integración Anthropic para **generar recetas ajustadas a los macros restantes del usuario**, validando la salida con Zod antes de persistir.

---

## Auditoría del Repo (2026-06-12) — Bugs y Deuda Conocida

### 🔴 Bugs que rompen la app (arreglar primero)
1. **`workout.routes.ts`**: `/:id` registrado antes que `/sessions` → `GET /api/workouts/sessions` matchea `/:id`. Mover `router.route('/sessions')` ANTES de `/:id`.
2. **Contrato roto**: `WorkoutDto` (Android) espera `category`; el backend devuelve `goalType` tras la migración del schema. Renombrar en `WorkoutDto`, `WorkoutPlanEntity` y `WorkoutPlan` (domain) a `goalType`.
3. **Hilt incompleto**: no existe módulo DI. Crear `di/AppModule.kt` con `@Provides` para: Room `AppDatabase`, DAOs, OkHttp (+ interceptor auth), Retrofit, APIs, Repositorios y Use Cases.
4. **Sin autenticación en Android**: faltan pantalla Login/Registro, `TokenManager` con `EncryptedSharedPreferences`, e `Interceptor` que añada `Authorization: Bearer`. Sin esto, todo endpoint devuelve 401.
5. **Gradle 7.4.2 vs AGP 8.2.2**: incompatible (ver arriba).

### 🟠 Seguridad (urgente)
- `.env` está commiteado con secretos (incluida una key de Anthropic). **Sacarlo del repo, rotar credenciales, añadir `.env.example` y `.gitignore`.**
- `JWT_SECRET || 'secret'`: eliminar el fallback; fallar al arrancar si falta la variable.
- Zod declarado pero **no usado**: crear `src/schemas/` y validar el body en TODOS los controllers antes de tocar Prisma.
- `express-rate-limit` instalado pero **no aplicado**: aplicar global + más estricto en `/api/auth`.
- `multer.memoryStorage()` sin límites: añadir `limits: { fileSize: 5MB }` y `fileFilter` de MIME (jpeg/png/webp).
- `PrismaClient` instanciado por controller: centralizar en `src/lib/prisma.ts` (singleton).
- Implementar refresh token (la variable `JWT_REFRESH_SECRET` ya existe pero no se usa).

### 🟡 Incoherencias
- README documenta `/api/workouts/plans` y `/api/nutrition/my-plan|/generate`; las rutas reales son `/`. Unificar (preferible mantener las rutas reales y corregir la doc).
- `TrackingRepositoryImpl.addTrackingEntry` dice "Manejo offline" pero devuelve `null` sin persistir. Implementar patrón offline-first como en workouts (guardar local con `isSynced=false` + `syncOfflineEntries`).
- `TrackingScreen` FAB envía datos hardcodeados: implementar formulario real + cámara/galería.
- `JSONObject(map as Map<*, *>)` en Kotlin es frágil: usar Gson para serializar measurements.

---

## API Endpoints (estado real del código)

### Auth — `/api/auth` *(rate limit 10 req/15min)*
- `POST /register` — Registro → `{ token (1h), refreshToken (30d), user }`
- `POST /login` — Login → `{ token, refreshToken, user }`
- `POST /refresh` — Renovar tokens con el refreshToken
- `GET /me` — Usuario actual *(auth)*

### Workouts — `/api/workouts` *(auth)*
- `GET /?goal=SURPLUS&level=INTERMEDIATE` — Listar planes con filtros
- `GET /:id` — Detalle de plan
- `POST /sessions` — Registrar sesión · `GET /sessions` — Historial
  ⚠️ Recolocar `/sessions` antes de `/:id` (bug #1)

### Nutrition — `/api/nutrition` *(auth)*
- `GET /` — Plan actual · `POST /` — Generar plan (filtra recetas por goalType)
- `POST /log` — Registrar comida del día

### Tracking — `/api/tracking` *(auth)*
- `POST /` — Peso + medidas + hasta 3 fotos (multipart) + análisis IA
- `GET /` — Historial

---

## Modelos de Datos Clave

### GoalType (enum)
```
DEFICIT → Definición · SURPLUS → Volumen · MAINTENANCE → Mantenimiento
```

### Extensiones de schema planificadas (inspiradas en la app de referencia)
```prisma
// Registro de series reales por ejercicio (pantalla "Día 1 - Empujes")
model SetLog {
  id          String  @id @default(uuid())
  sessionId   String
  exerciseId  String
  setNumber   Int
  reps        Int
  weightKg    Float
  setType     SetType @default(NORMAL) // NORMAL | TOP_SET | BACK_OFF
  completed   Boolean @default(true)
}

// Check-ins periódicos (formulario "Revisión - 8 questions")
model CheckIn {
  id              String   @id @default(uuid())
  userId          String
  date            DateTime @default(now())
  trainingScore   Int      // 1-10 cumplimiento entrenamiento
  trainingNotes   String?
  nutritionScore  Int      // 1-10 cumplimiento alimentación
  nutritionNotes  String?
  fastingWeightKg Float?
  avgDailySteps   Int?
  sleepQuality    Int?     // 1-5
  photos          Json?    // { front, back, side } URLs S3
}

// TrackingEntry: añadir photoType a las fotos para el comparador
// photoUrls: [{ url, type: FRONT|BACK|SIDE }]
```

---

## Reglas de Desarrollo

### General
- Toda ruta protegida usa `authenticate` (JWT).
- **Validar TODOS los inputs con Zod** (`src/schemas/`) vía `validate({ body/query/params })` en la definición de la ruta — los controllers asumen datos ya validados/coercidos.
- Tokens: access 1h + refresh 30d. El cliente Android refresca automáticamente en 401 (TokenAuthenticator).
- `try / catch / next(error)` → handler global.
- Nunca exponer `passwordHash`.
- `PrismaClient` solo desde `src/lib/prisma.ts`.
- Nunca commitear `.env`; mantener `.env.example` actualizado.

### Backend — Nuevas funcionalidades
1. Cambio en `schema.prisma` → `npm run prisma:migrate` + `npm run prisma:generate`.
2. Controller en `src/controllers/`, schema Zod en `src/schemas/`, ruta en `src/routes/`, registrar en `src/index.ts`.
3. En routers, registrar rutas estáticas (`/sessions`) ANTES que paramétricas (`/:id`).

### Android
- DI completo vía Hilt (`di/AppModule.kt`); use cases con `@Inject constructor` o `@Provides`.
- JWT en `EncryptedSharedPreferences` + `AuthInterceptor` en OkHttp.
- Offline-first en todos los repos: escribir local con `isSynced=false`, sincronizar con WorkManager.
- Fotos de progreso: CameraX/galería, tipos FRONT/BACK/SIDE, compresión antes de subir.
- Health Connect para pasos y peso (ver pantalla Perfil de referencia).

### IA / Análisis
- `aiAnalysis` en `TrackingEntry`: `{ feedback, progressScore, recommendations }`.
- Integraciones en `src/integrations/`. El servicio actual es un mock basado en reglas; al integrar Claude real, enviar fotos por URL/base64 y validar la respuesta con Zod.
- Generador de recetas IA: prompt con macros objetivo restantes + goalType; salida JSON estricta validada antes de persistir.

---

## Roadmap Priorizado

**Sprint 0 — Hacer que compile y sea seguro — ✅ COMPLETADO (2026-06-12)**
1. [x] Fix orden de rutas `/sessions` vs `/:id` (`workout.routes.ts`).
2. [x] Renombrado `category` → `goalType` en `WorkoutDto`, `WorkoutPlanEntity`, `WorkoutPlan` y UI. `ExerciseDto.planId` → `workoutPlanId` (campo real de Prisma). Room v1→v2 con `fallbackToDestructiveMigration` (escribir Migration real antes de release).
3. [x] Gradle wrapper → 8.4 (`gradle/wrapper/gradle-wrapper.properties`).
4. [x] `di/AppModule.kt` completo: Room, DAOs, OkHttp+logging, Retrofit (base URL `10.0.2.2:3000`), APIs, repos y use cases.
5. [x] `.env.example` + `.gitignore` raíz + `src/config/env.ts` (falla al arrancar si faltan vars; eliminado fallback `'secret'` en middleware y auth.controller). Creado `src/lib/prisma.ts` (singleton; auth.controller migrado — ⚠️ pendiente migrar workout/nutrition/tracking controllers en Sprint 1).
   ⚠️ ACCIÓN MANUAL: `git rm --cached backend/.env` y ROTAR la API key de Anthropic y secretos JWT expuestos.

**Sprint 1 — Auth end-to-end — ✅ COMPLETADO (2026-06-12)**
6. [x] `LoginScreen`/`RegisterScreen` + `AuthViewModel` + `AuthRepository`. `TokenManager` (EncryptedSharedPreferences AES-256). `AuthInterceptor` (Bearer en todo excepto login/register/refresh) + `TokenAuthenticator` (refresh automático en 401, con Retrofit separado `@Named("authRetrofit")` para evitar dependencia circular). Navegación: arranque en Dashboard si hay sesión, Login si no. Dependencia añadida: `androidx.security:security-crypto:1.1.0-alpha06`.
7. [x] `validate.middleware.ts` + schemas en `src/schemas/` (auth, workout, nutrition, tracking) aplicados a TODAS las rutas. Rate limit global 300/15min + auth 10/15min. Multer: 5MB/foto, máx 3, MIME jpeg/png/webp. Controllers workout/nutrition/tracking migrados a `src/lib/prisma.ts`.
8. [x] Refresh tokens stateless: access 1h (JWT_SECRET) + refresh 30d (JWT_REFRESH_SECRET, claim `type:'refresh'`). Nuevo endpoint `POST /api/auth/refresh`. Login/register devuelven `{ token, refreshToken, user }`.

**Sprint 2 — Banco de datos real**
9. [ ] ETL de ejercicios (wger + free-exercise-db) → `scripts/import-exercises.ts`.
10. [ ] Ampliar seed de recetas; endpoint `GET /api/nutrition/recipes?goal=`.

**Sprint 3 — Paridad con app de referencia**
11. [ ] Modelo `SetLog` + UI de registro de series (tabla reps × peso, TopSet/BackOff, timer de descanso).
12. [ ] Tracking real: formulario + cámara, fotos FRONT/BACK/SIDE, offline-first.
13. [ ] Comparador de fotos por fechas + gráfica de evolución de peso.
14. [ ] Modelo `CheckIn` + formulario de revisión quincenal (8 preguntas).

**Sprint 4 — Diferenciadores**
15. [ ] Análisis IA real con Claude (fotos + métricas).
16. [ ] Generador de recetas IA por macros restantes.
17. [ ] Health Connect (pasos, peso) + Open Food Facts (barcode).

---

## Cómo Trabajar con este Agente

- Si te pido una rutina/ejercicio: actualiza `schema.prisma` si hace falta y crea los endpoints; respeta `source`/`license` si el dato viene de wger.
- Si te pido una receta/plan nutricional: asóciala siempre a un `goalType`.
- Si te pido UI Android: consulta si falta el endpoint backend antes de implementar.
- Si detectas un gap entre schema y funcionalidad: proponme el cambio antes de implementarlo.
- Pregúntame siempre antes de breaking changes en el schema.
- **Mantén este fichero actualizado** tras cada cambio relevante (secciones: Auditoría, Endpoints, Roadmap).
