package com.appfitness.presentation.screens.activities

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.appfitness.domain.model.Exercise
import com.appfitness.domain.model.WorkoutDay
import com.appfitness.domain.model.groupIntoDays
import com.appfitness.presentation.theme.AccentOrange
import com.appfitness.presentation.theme.BackgroundDark
import com.appfitness.presentation.theme.TextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutDetailScreen(
    planId: String,
    onBackClick: () -> Unit,
    onStartWorkout: (String) -> Unit,
    viewModel: WorkoutViewModel = hiltViewModel()
) {
    val plans by viewModel.plans.collectAsState()
    val plan = plans.find { it.id == planId }

    if (plan == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val days = remember(plan.exercises) { plan.exercises.groupIntoDays() }
    var selectedDayIndex by remember { mutableIntStateOf(0) }
    var selectedExerciseIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(selectedDayIndex) { selectedExerciseIndex = 0 }

    val currentDay = days.getOrNull(selectedDayIndex)
    val currentExercise = currentDay?.exercises?.getOrNull(selectedExerciseIndex)
    val totalExercises = currentDay?.exercises?.size ?: 0

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = plan.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Nivel: ${plan.level}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary.copy(alpha = 0.6f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor             = BackgroundDark,
                    titleContentColor          = TextPrimary,
                    navigationIconContentColor = TextPrimary
                )
            )
        },
        containerColor = BackgroundDark,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick        = { onStartWorkout(plan.id) },
                containerColor = AccentOrange,
                contentColor   = androidx.compose.ui.graphics.Color.White
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Empezar sesión", fontWeight = FontWeight.Bold)
            }
        },
        floatingActionButtonPosition = FabPosition.Center
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // ── Selector de días ──────────────────────────────────────────────
            if (days.size > 1) {
                DaySelector(
                    days = days,
                    selectedIndex = selectedDayIndex,
                    onDaySelected = { selectedDayIndex = it }
                )
            } else if (days.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = days[0].dayName,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // ── Dots de paginación ────────────────────────────────────────────
            ExercisePagination(
                current = selectedExerciseIndex,
                total = totalExercises,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 4.dp)
            )

            // ── Tarjeta del ejercicio con animación ───────────────────────────
            if (currentDay != null && currentExercise != null) {
                AnimatedContent(
                    targetState = selectedExerciseIndex,
                    transitionSpec = {
                        if (targetState > initialState) {
                            (slideInHorizontally(tween(200)) { it } + fadeIn(tween(200))) togetherWith
                                    (slideOutHorizontally(tween(200)) { -it } + fadeOut(tween(200)))
                        } else {
                            (slideInHorizontally(tween(200)) { -it } + fadeIn(tween(200))) togetherWith
                                    (slideOutHorizontally(tween(200)) { it } + fadeOut(tween(200)))
                        }
                    },
                    label = "exercise_slide",
                    modifier = Modifier.weight(1f)
                ) { idx ->
                    val exercise = currentDay.exercises.getOrNull(idx)
                    if (exercise != null) {
                        ExerciseDetailCard(
                            exercise = exercise,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }

                // ── Navegación ← → ────────────────────────────────────────────
                ExerciseNavBar(
                    canPrev = selectedExerciseIndex > 0,
                    canNext = selectedExerciseIndex < totalExercises - 1,
                    currentIndex = selectedExerciseIndex,
                    total = totalExercises,
                    onPrev = { selectedExerciseIndex-- },
                    onNext = { selectedExerciseIndex++ },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No hay ejercicios en este día.")
                }
            }

            // Espacio para no solapar el FAB
            Spacer(Modifier.height(80.dp))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Componentes internos
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DaySelector(
    days: List<WorkoutDay>,
    selectedIndex: Int,
    onDaySelected: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(days) { index, day ->
                val isSelected = index == selectedIndex
                FilterChip(
                    selected = isSelected,
                    onClick = { onDaySelected(index) },
                    label = {
                        Text(
                            text = day.dayName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }
    }
}

@Composable
private fun ExercisePagination(
    current: Int,
    total: Int,
    modifier: Modifier = Modifier
) {
    if (total <= 1) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(total) { i ->
            val isActive = i == current
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .size(if (isActive) 10.dp else 7.dp)
                    .clip(CircleShape)
                    .background(
                        if (isActive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    )
            )
        }
    }
}

/** Tarjeta grande del ejercicio con imagen real via Coil (Sprint C) */
@Composable
private fun ExerciseDetailCard(
    exercise: Exercise,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            // Thumbnail real o placeholder
            ExerciseThumbnail(
                imageUrls = exercise.imageUrls,
                name = exercise.name
            )

            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 28.sp
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = exercise.muscleGroup,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(16.dp))

                // Chips de series / reps / descanso
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetaChip(label = "Series", value = "${exercise.sets}")
                    MetaChip(label = "Reps", value = exercise.reps)
                    MetaChip(label = "Descanso", value = "${exercise.restSeconds}s")
                }

                // Instrucciones
                if (!exercise.instructions.isNullOrBlank()) {
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = exercise.instructions,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sprint C: carga la primera imagen real del ejercicio con Coil.
 * Si no hay imágenes disponibles, muestra el placeholder con ▶.
 */
@Composable
private fun ExerciseThumbnail(
    imageUrls: List<String>,
    name: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (imageUrls.isNotEmpty()) {
            // Imagen real del ejercicio
            AsyncImage(
                model = imageUrls.first(),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Gradiente oscuro inferior para legibilidad
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to androidx.compose.ui.graphics.Color.Transparent,
                                0.6f to androidx.compose.ui.graphics.Color.Transparent,
                                1f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.4f)
                            )
                        )
                    )
            )
        } else {
            // Placeholder cuando no hay imágenes
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                            )
                        )
                    )
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            Icons.Default.FitnessCenter,
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = name.take(28),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun MetaChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun ExerciseNavBar(
    canPrev: Boolean,
    canNext: Boolean,
    currentIndex: Int,
    total: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onPrev,
            enabled = canPrev,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.width(120.dp)
        ) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "Anterior", modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(4.dp))
            Text("Anterior", style = MaterialTheme.typography.labelLarge)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${currentIndex + 1} / $total",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "ejercicio",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Button(
            onClick = onNext,
            enabled = canNext,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.width(120.dp)
        ) {
            Text("Siguiente", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Default.ChevronRight, contentDescription = "Siguiente", modifier = Modifier.size(20.dp))
        }
    }
}
