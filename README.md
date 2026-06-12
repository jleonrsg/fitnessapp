# 🏋️ AppFitness

Aplicación móvil Android + Backend REST API para **alcanzar tus objetivos físicos**: volumen, definición o mantenimiento. Combina un banco de rutinas de entrenamiento personalizado con un banco de recetas adaptadas a tus macros.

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
│   (Kotlin)          │  REST  │   (Node.js / Express)   │
└─────────────────────┘        └──────────┬─────────────┘
                                           │
                                           ▼
                                   ┌───────────────┐
                                   │  PostgreSQL    │
                                   │  (via Prisma)  │
                                   └───────────────┘
```

---

## 📦 Módulos

### 1. 🏃 Banco de Rutinas
- Planes de entrenamiento por **objetivo** (volumen / definición / mantenimiento) y **nivel** (principiante, intermedio, avanzado).
- Ejercicios categorizados por **grupo muscular** (Push, Pull, Pierna, Hombro, Brazos).
- Registro de sesiones completadas con historial.

### 2. 🥗 Banco de Recetas y Nutrición
- Recetas con información nutricional completa (calorías, proteína, carbohidratos, grasas).
- Planes nutricionales **personalizados por objetivo** (generados automáticamente).
- Registro diario de comidas y calorías consumidas.

### 3. 📊 Seguimiento de Progreso
- Registro de peso y medidas corporales (cintura, cadera, pecho, brazos, piernas).
- Galería de fotos de progreso.
- Análisis IA de evolución (`aiAnalysis`: feedback + score + recomendaciones).

---

## 🚀 Inicio Rápido (Backend)

### Requisitos
- Node.js >= 18
- PostgreSQL corriendo localmente

### Instalación

```bash
cd backend
npm install
```

### Configurar variables de entorno

Edita el archivo `.env`:

```env
DATABASE_URL="postgresql://usuario:password@localhost:5432/appfitness"
JWT_SECRET="tu_secreto_jwt"
PORT=3000
```

### Migrar base de datos y arrancar

```bash
npm run prisma:migrate   # Aplica las migraciones
npm run prisma:generate  # Genera el cliente Prisma
npm run dev              # Servidor en http://localhost:3000
```

---

## 📡 API Reference

### Autenticación
```
POST /api/auth/register    → Crear cuenta
POST /api/auth/login       → Obtener JWT
```

### Rutinas
```
GET  /api/workouts/plans              → Listar planes (+ ejercicios)
GET  /api/workouts/plans/:id          → Detalle de plan
POST /api/workouts/sessions  [auth]   → Registrar sesión completada
GET  /api/workouts/sessions  [auth]   → Historial de sesiones
```

### Nutrición
```
GET  /api/nutrition/my-plan  [auth]   → Plan nutricional actual
POST /api/nutrition/generate [auth]   → Generar nuevo plan
POST /api/nutrition/log      [auth]   → Registrar comida del día
```

### Seguimiento
```
POST /api/tracking/entry     [auth]   → Registrar peso + medidas
GET  /api/tracking/entries   [auth]   → Historial de seguimiento
```

---

## ⚠️ Gaps Actuales / Trabajo Pendiente

- [ ] Añadir `goalType` a `WorkoutPlan` y `Recipe` (filtrado por objetivo).
- [ ] Endpoints de filtrado: `?goal=SURPLUS&level=INTERMEDIATE`.
- [ ] Seed script con banco de rutinas y recetas reales.
- [ ] Mejorar generador de planes nutricionales (filtrar por objetivo del usuario).
- [ ] App Android: pantalla Home con resumen diario.
- [ ] App Android: módulo de tracking con gráficas.
- [ ] Integración IA para análisis de progreso.

---

## 📁 Estructura del Proyecto

```
appfitnes/
├── README.md
├── .agent/
│   └── agent.md              ← Especificación del agente de desarrollo
├── backend/
│   ├── .env
│   ├── package.json
│   ├── tsconfig.json
│   ├── prisma/
│   │   └── schema.prisma     ← Modelos de datos
│   └── src/
│       ├── index.ts
│       ├── controllers/
│       ├── routes/
│       ├── middleware/
│       ├── services/
│       ├── integrations/
│       └── utils/
└── android-app/
    └── app/
        └── src/main/         ← Código Kotlin
```

---

## 🛠️ Tecnologías

- **Backend**: Node.js · Express · TypeScript · Prisma · PostgreSQL
- **Auth**: JWT + bcrypt
- **Validación**: Zod
- **Android**: Kotlin
- **Logging**: Winston
- **Rate limiting**: express-rate-limit
