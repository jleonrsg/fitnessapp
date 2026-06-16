package com.appfitness.presentation.screens.activities

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.appfitness.domain.model.Exercise
import com.appfitness.domain.model.SetLogInput
import com.appfitness.domain.model.WorkoutDay
import com.appfitness.domain.model.groupIntoDays
import kotlinx.coroutines.delay

/** Estado editable de una serie en la tabla (reps x peso) */
data class EditableSet(
    val setNumber: Int,
    val reps: String = "",
    val weight: String = "",
    val setType: String = "NORMAL",
    val done: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveWorkoutScreen(
    planId: String,
    onFinish: () -> Unit,
    onBackClick: () -> Unit,
    viewModel: WorkoutViewModel = hiltViewModel()
) {
    val plans by viewModel.plans.collectAsState()
    val sessionSaved by viewModel.sessionSaved.collectAsState()
    val plan = plans.find { it.id == planId }

    // Cronometro
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1000); elapsedSeconds++ } }

    // Dias agrupados por categoria (Sprint A)
    val days = remember(plan?.id) { plan?.exercises?.groupIntoDays() ?: emptyList() }
    var selectedDayIndex by remember { mutableIntStateOf(0) }
    val currentDay: WorkoutDay? = days.getOrNull(selectedDayIndex)
    val activeExercises: List<Exercise> = currentDay?.exercises ?: plan?.exercises ?: emptyList()

    // Series editables para todos los ejercicios del plan
    val setsByExercise = remember(plan?.id) {
        mutableStateMapOf<String, List<EditableSet>>().apply {
            plan?.exercises?.forEach { ex ->
                this[ex.id] = List(ex.sets) { i ->
                    EditableSet(
                        setNumber = i + 1,
                        setType = if (i == 0) "TOP_SET" else "BACK_OFF"
                    )
                }
            }
        }
    }

    LaunchedEffect(sessionSaved) {
        if (sessionSaved) { viewModel.resetSessionSaved(); onFinish() }
    }

    if (plan == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Plan no encontrado") }
        return
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = plan.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val min = elapsedSeconds / 60
                            val sec = elapsedSeconds % 60
                            Text(
                                text = "%02d:%02d".format(min, sec),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor             = MaterialTheme.colorScheme.background,
                        titleContentColor          = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )

                // Sub-selector de dia (Sprint A)
                if (days.size > 1) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(days) { index, day ->
                                val isSelected = index == selectedDayIndex
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedDayIndex = index },
                                    label = {
                                        Text(
                                            text = day.dayName,
                                            style = MaterialTheme.typography.labelSmall,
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
            }
        },
        bottomBar = {
            Button(
                onClick = {
                    val logs = mutableListOf<SetLogInput>()
                    activeExercises.forEach { ex ->
                        setsByExercise[ex.id]?.forEach { s ->
                            val reps = s.reps.toIntOrNull()
                            val weight = s.weight.toFloatOrNull()
                            if (reps != null && weight != null) {
                                logs.add(
                                    SetLogInput(
                                        exerciseId   = ex.id,
                                        exerciseName = ex.name,
                                        setNumber    = s.setNumber,
                                        reps         = reps,
                                        weightKg     = weight,
                                        setType      = s.setType,
                                        completed    = s.done
                                    )
                                )
                            }
                        }
                    }
                    viewModel.finishSession(plan.id, elapsedSeconds / 60, logs)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(52.dp)
            ) {
                Text("Finalizar sesion - ${currentDay?.dayName ?: "Completa"}")
            }
        }
    ) { padding ->
        if (activeExercises.isEmpty()) {
            Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { Text("No hay ejercicios en este dia.") }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            items(activeExercises) { exercise ->
                ExerciseSetCard(
                    exercise     = exercise,
                    sets         = setsByExercise[exercise.id] ?: emptyList(),
                    onSetsChange = { setsByExercise[exercise.id] = it }
                )
            }
        }
    }
}

@Composable
fun ExerciseSetCard(
    exercise: Exercise,
    sets: List<EditableSet>,
    onSetsChange: (List<EditableSet>) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {

            // Cabecera con thumbnail (Sprint C)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                ExerciseSmallThumbnail(
                    imageUrls = exercise.imageUrls,
                    name = exercise.name
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Sets: ${exercise.sets}  -  Reps: ${exercise.reps}  -  ${exercise.restSeconds}s",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Cabecera de la tabla
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("#", Modifier.width(28.dp), style = MaterialTheme.typography.labelMedium)
                Text("REPS", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                Text("PESO (KG)", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.width(48.dp))
            }
            Spacer(Modifier.height(4.dp))

            sets.forEachIndexed { index, set ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${set.setNumber}.",
                        Modifier.width(28.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = set.reps,
                        onValueChange = { v ->
                            onSetsChange(sets.toMutableList().also {
                                it[index] = set.copy(reps = v.filter(Char::isDigit))
                            })
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    OutlinedTextField(
                        value = set.weight,
                        onValueChange = { v ->
                            onSetsChange(sets.toMutableList().also {
                                it[index] = set.copy(weight = v)
                            })
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    IconToggleButton(
                        checked = set.done,
                        onCheckedChange = { checked ->
                            onSetsChange(sets.toMutableList().also {
                                it[index] = set.copy(done = checked)
                            })
                        }
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Serie completada",
                            tint = if (set.done) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                    }
                }

                AssistChip(
                    onClick = {
                        val next = when (set.setType) {
                            "TOP_SET"  -> "BACK_OFF"
                            "BACK_OFF" -> "NORMAL"
                            else       -> "TOP_SET"
                        }
                        onSetsChange(sets.toMutableList().also {
                            it[index] = set.copy(setType = next)
                        })
                    },
                    label = {
                        Text(
                            when (set.setType) {
                                "TOP_SET"  -> "TS - Top Set"
                                "BACK_OFF" -> "BO - Back Off"
                                else       -> "Normal"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(
                    onClick = { if (sets.size > 1) onSetsChange(sets.dropLast(1)) },
                    enabled = sets.size > 1
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Quitar serie")
                }
                TextButton(onClick = {
                    onSetsChange(sets + EditableSet(setNumber = sets.size + 1, setType = "BACK_OFF"))
                }) {
                    Icon(Icons.Default.Add, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Anadir serie")
                }
            }
        }
    }
}

/**
 * Sprint C: thumbnail pequeño (64x64) para la cabecera de ExerciseSetCard.
 */
@Composable
private fun ExerciseSmallThumbnail(imageUrls: List<String>, name: String) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (imageUrls.isNotEmpty()) {
            AsyncImage(
                model = imageUrls.first(),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                Icons.Default.FitnessCenter,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
