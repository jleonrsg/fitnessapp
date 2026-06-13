# 🧪 Guía de pruebas en local — AppFitness

Cómo levantar el backend, poblar la base de datos y ejecutar la app Android en tu máquina.

---

## 0. Requisitos previos

| Herramienta | Versión | Notas |
|-------------|---------|-------|
| Node.js | ≥ 18 | `node -v` |
| PostgreSQL | ≥ 14 | corriendo en local en el puerto 5432 |
| Android Studio | Hedgehog o superior | con un emulador (API 26+) o dispositivo físico |
| JDK | 17 | lo trae Android Studio |

---

## 1. Backend

### 1.1 Crear la base de datos
```bash
# Con PostgreSQL en local:
createdb appfitness
# (o desde psql)  CREATE DATABASE appfitness;
```

### 1.2 Configurar variables de entorno
```bash
cd backend
cp .env.example .env
```
Edita `.env`:
```env
PORT=3000
NODE_ENV=development
DATABASE_URL="postgresql://postgres:postgres@localhost:5432/appfitness?schema=public"

# Genera secretos fuertes (uno distinto por cada uno):
#   openssl rand -base64 48
JWT_SECRET="<pega-aquí-un-secreto-largo>"
JWT_REFRESH_SECRET="<pega-aquí-OTRO-secreto-largo>"

# Opcional: si la dejas vacía, el análisis IA usa reglas y el generador de recetas IA responde 503
ANTHROPIC_API_KEY=""
```
> El servidor **no arranca** si falta `DATABASE_URL`, `JWT_SECRET` o `JWT_REFRESH_SECRET` (validación en `src/config/env.ts`).

### 1.3 Instalar, migrar y poblar
```bash
npm install
npm run prisma:migrate     # crea las tablas (te pedirá un nombre de migración)
npm run prisma:seed        # 7 planes de entrenamiento + 12 recetas base
npm run prisma:seed:extra  # +12 recetas (total 24)
npm run import:exercises   # catálogo de ejercicios (~870 de free-exercise-db + wger)
```
> El import es **idempotente**: puedes relanzarlo sin duplicar. Solo free-exercise-db:
> `npm run import:exercises -- --source=free`

### 1.4 Arrancar
```bash
npm run dev      # http://localhost:3000
```
Comprobación rápida: `curl http://localhost:3000/health` → `{"status":"OK",...}`

---

## 2. Pruebas del backend con curl

```bash
# 2.1 Registro (guarda el token de la respuesta)
curl -s -X POST http://localhost:3000/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Jony","email":"jony@test.com","password":"password123","goalType":"DEFICIT"}'

# Exporta el access token para reutilizarlo:
TOKEN="<pega-el-token>"

# 2.2 Login (alternativa)
curl -s -X POST http://localhost:3000/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"jony@test.com","password":"password123"}'

# 2.3 Planes filtrados por objetivo y nivel
curl -s "http://localhost:3000/api/workouts?goal=DEFICIT&level=BEGINNER" \
  -H "Authorization: Bearer $TOKEN"

# 2.4 Catálogo de ejercicios (filtros + paginación)
curl -s "http://localhost:3000/api/exercises?category=PUSH&q=press&limit=5" \
  -H "Authorization: Bearer $TOKEN"

# 2.5 Registrar sesión con series reales (SetLog)
#     (sustituye PLAN_ID y EXERCISE_ID por ids reales de /api/workouts)
curl -s -X POST http://localhost:3000/api/workouts/sessions \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"planId":"PLAN_ID","durationMin":45,"setLogs":[
        {"exerciseId":"EXERCISE_ID","exerciseName":"Press banca","setNumber":1,"reps":8,"weightKg":60,"setType":"TOP_SET","completed":true},
        {"exerciseId":"EXERCISE_ID","exerciseName":"Press banca","setNumber":2,"reps":10,"weightKg":50,"setType":"BACK_OFF","completed":true}
      ]}'

# 2.6 Recetas por objetivo y generar plan nutricional
curl -s "http://localhost:3000/api/nutrition/recipes?goal=DEFICIT" -H "Authorization: Bearer $TOKEN"
curl -s -X POST http://localhost:3000/api/nutrition \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"calorieGoal":2000,"goalType":"DEFICIT"}'

# 2.7 Receta IA por macros restantes (requiere ANTHROPIC_API_KEY; si no, da 503)
curl -s -X POST http://localhost:3000/api/nutrition/recipes/generate \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"goalType":"DEFICIT","targetCalories":450,"targetProtein":40}'

# 2.8 Check-in quincenal
curl -s -X POST http://localhost:3000/api/checkins \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"trainingScore":8,"nutritionScore":7,"fastingWeightKg":75.5,"avgDailySteps":8000,"sleepQuality":4}'

# 2.9 Registro de seguimiento con foto (multipart) + tipos
curl -s -X POST http://localhost:3000/api/tracking \
  -H "Authorization: Bearer $TOKEN" \
  -F "weightKg=75.2" -F 'note=Primer registro' \
  -F 'photoTypes=["FRONT"]' \
  -F "photos=@/ruta/a/tu/foto.jpg;type=image/jpeg"

curl -s http://localhost:3000/api/tracking -H "Authorization: Bearer $TOKEN"
```

---

## 3. App Android

### 3.1 Abrir el proyecto
1. Android Studio → **Open** → carpeta `android-app/`.
2. Espera al **Gradle sync** (descarga dependencias; Health Connect, Coil, etc.).
   - Si el sync falla por Gradle, confirma que `gradle/wrapper/gradle-wrapper.properties` apunta a **8.4**.

### 3.2 Apuntar la app a tu backend
- **Emulador**: ya está configurado. `AppModule.BASE_URL = http://10.0.2.2:3000/` (10.0.2.2 es el `localhost` de tu PC visto desde el emulador).
- **Dispositivo físico** (mismo WiFi): cambia `BASE_URL` en
  `android-app/app/src/main/java/com/appfitness/di/AppModule.kt`
  por la IP local de tu PC, p.ej. `http://192.168.1.50:3000/`.
  (El backend ya permite tráfico en claro: `usesCleartextTraffic="true"`.)

### 3.3 Ejecutar
- Selecciona un emulador (API 26+) o tu dispositivo y pulsa **Run ▶**.

### 3.4 Flujo de prueba en la app
1. **Registro/Login** → crea una cuenta con un objetivo (Definición/Volumen/Mantenimiento).
2. **Entrenos** → abre un plan → **Empezar sesión** → rellena reps/peso, marca series, cambia TS/BO, **Finalizar sesión**.
3. **Nutrición** → *Generar plan* → marca comidas; icono 🔍 → busca un alimento (p.ej. "yogur" o un código de barras) en Open Food Facts.
4. **Evolución** → botón **+** → introduce peso, nota y selecciona fotos *Frente/Espalda/Lado* → guardar. Con ≥2 registros verás la **gráfica** y podrás abrir el **comparador** (icono superior).
   - Prueba **offline**: apaga el backend, crea un registro → aparece "Pendiente de sincronizar"; vuelve a encender el backend y reabre la pantalla → se sincroniza.
5. **Dashboard → Revisión Quincenal** → completa el formulario y envía.
6. **Dashboard → Health Connect** → *Conectar* (si el dispositivo lo soporta) para ver pasos y peso.

---

## 4. Problemas frecuentes

| Síntoma | Causa / solución |
|---------|------------------|
| El servidor no arranca y muestra `[FATAL] Falta la variable...` | Falta `JWT_SECRET`/`JWT_REFRESH_SECRET`/`DATABASE_URL` en `.env`. |
| `401` en todas las llamadas Android | Token caducado o backend reiniciado con otro secreto → vuelve a iniciar sesión. |
| La app no conecta en dispositivo físico | `BASE_URL` con la IP correcta y PC + móvil en la misma red. |
| `import:exercises` se queda en wger | wger puede ir lento/caído; usa `-- --source=free` (free-exercise-db basta). |
| Generador de recetas IA da 503 | Falta `ANTHROPIC_API_KEY` en el `.env` del backend. |
| Health Connect "No disponible" | El emulador/dispositivo no tiene la app Health Connect instalada. |
