package com.appfitness.presentation.screens.activities

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.appfitness.domain.model.Exercise
import com.appfitness.domain.model.SetLogInput
import kotlinx.coroutines.delay

/** Estado editable de una serie en la tabla (reps × peso, como la app de referencia) */
data class EditableSet(
    val setNumber: Int,
    val reps: String = "",
    val weight: String = "",
    val setType: String = "NORMAL", // NORMAL | TOP_SET | BACK_OFF
    val done: Boolean = false
)

/**
 * Sprint 3: pantalla de sesión activa. Por cada ejercicio del plan muestra
 * la tabla de series (# / repeticiones / peso) con check de completada,
 * añadir/eliminar serie y cronómetro de la sesión.
 */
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

    // Cronómetro de sesión
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) { delay(1000); elapsedSeconds++ }
    }

    // Series editables por ejercicio. La primera serie se marca TOP_SET y el resto BACK_OFF
    // siguiendo el patrón TS/BO de la app de referencia.
    val setsByExercise = remember(plan?.id) {
        mutableStateMapOf<String, List<EditableSet>>().apply {
            plan?.exercises?.forEach { ex ->
                this[ex.id] = List(ex.sets) { i ->
                    EditableSet(setNumber = i + 1, setType = if (i == 0) "TOP_SET" else "BACK_OFF")
                }
            }
        }
    }

    LaunchedEffect(sessionSaved) {
        if (sessionSaved) {
            viewModel.resetSessionSaved()
            onFinish()
        }
    }

    if (plan == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Plan no encontrado") }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(plan.name) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    val min = elapsedSeconds / 60
                    val sec = elapsedSeconds % 60
                    Text(
                        text = "%02d:%02d".format(min, sec),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(end = 16.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        bottomBar = {
            Button(
                onClick = {
                    val logs = mutableListOf<SetLogInput>()
                    plan.exercises.forEach { ex ->
                        setsByExercise[ex.id]?.forEach { s ->
                            val reps = s.reps.toIntOrNull()
                            val weight = s.weight.toFloatOrNull()
                            if (reps != null && weight != null) {
                                logs.add(
                                    SetLogInput(
                                        exerciseId = ex.id, exerciseName = ex.name,
                                        setNumber = s.setNumber, reps = reps, weightKg = weight,
                                        setType = s.setType, completed = s.done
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
                Text("Finalizar sesión")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            items(plan.exercises) { exercise ->
                ExerciseSetCard(
                    exercise = exercise,
                    sets = setsByExercise[exercise.id] ?: emptyList(),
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
            Text(exercise.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Objetivo: ${exercise.sets} series × ${exercise.reps} · descanso ${exercise.restSeconds}s",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
                    Text("${set.setNumber}.", Modifier.width(28.dp), style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = set.reps,
                        onValueChange = { v ->
                            onSetsChange(sets.toMutableList().also { it[index] = set.copy(reps = v.filter(Char::isDigit)) })
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    OutlinedTextField(
                        value = set.weight,
                        onValueChange = { v ->
                            onSetsChange(sets.toMutableList().also { it[index] = set.copy(weight = v) })
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    IconToggleButton(
                        checked = set.done,
                        onCheckedChange = { checked ->
                            onSetsChange(sets.toMutableList().also { it[index] = set.copy(done = checked) })
                        }
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Serie completada",
                            tint = if (set.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    }
                }
                AssistChip(
                    onClick = {
                        val next = when (set.setType) {
                            "TOP_SET" -> "BACK_OFF"; "BACK_OFF" -> "NORMAL"; else -> "TOP_SET"
                        }
                        onSetsChange(sets.toMutableList().also { it[index] = set.copy(setType = next) })
                    },
                    label = {
                        Text(
                            when (set.setType) {
                                "TOP_SET" -> "TS · Top Set"
                                "BACK_OFF" -> "BO · Back Off"
                                else -> "Normal"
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
                    Spacer(Modifier.width(4.dp)); Text("Quitar serie")
                }
                TextButton(onClick = {
                    onSetsChange(sets + EditableSet(setNumber = sets.size + 1, setType = "BACK_OFF"))
                }) {
                    Icon(Icons.Default.Add, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp)); Text("Añadir serie")
                }
            }
        }
    }
}
