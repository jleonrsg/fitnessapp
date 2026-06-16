package com.appfitness.presentation.screens.checkin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlin.math.roundToInt

/**
 * Sprint 3: formulario de revisión quincenal — réplica funcional del
 * formulario "Revisión / 8 questions" de la app de referencia.
 * (Las fotos de progreso se registran en la pestaña Evolución.)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckInScreen(
    onBackClick: () -> Unit,
    onSent: () -> Unit,
    viewModel: CheckInViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    var trainingScore by remember { mutableFloatStateOf(5f) }
    var trainingNotes by remember { mutableStateOf("") }
    var nutritionScore by remember { mutableFloatStateOf(5f) }
    var nutritionNotes by remember { mutableStateOf("") }
    var fastingWeight by remember { mutableStateOf("") }
    var avgSteps by remember { mutableStateOf("") }
    var sleepQuality by remember { mutableIntStateOf(0) }

    LaunchedEffect(uiState) {
        if (uiState is CheckInUiState.Sent) {
            viewModel.reset()
            onSent()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Revisión quincenal") },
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
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            QuestionCard("1. De 1 al 10, ¿cuánto has podido cumplir el entrenamiento estas 2 semanas?") {
                ScoreSlider(value = trainingScore, onChange = { trainingScore = it })
            }
            QuestionCard("2. Algo que quieras cambiar o hacerme saber del entrenamiento") {
                OutlinedTextField(
                    value = trainingNotes, onValueChange = { trainingNotes = it },
                    placeholder = { Text("Introduce tu respuesta aquí") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            QuestionCard("3. Del 1 al 10, ¿cuánto has podido cumplir con la alimentación estas 2 semanas?") {
                ScoreSlider(value = nutritionScore, onChange = { nutritionScore = it })
            }
            QuestionCard("4. Algo que quieras cambiar o hacerme saber de la alimentación") {
                OutlinedTextField(
                    value = nutritionNotes, onValueChange = { nutritionNotes = it },
                    placeholder = { Text("Introduce tu respuesta aquí") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            QuestionCard("5. Peso en ayunas hoy (kg)") {
                OutlinedTextField(
                    value = fastingWeight, onValueChange = { fastingWeight = it },
                    placeholder = { Text("Introduce tu respuesta aquí (número)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            QuestionCard("6. ¿Cuál ha sido tu media de pasos diaria durante estas 2 semanas?") {
                OutlinedTextField(
                    value = avgSteps, onValueChange = { avgSteps = it.filter(Char::isDigit) },
                    placeholder = { Text("Introduce tu respuesta aquí (número)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            QuestionCard("7. Calidad del sueño estas 2 semanas") {
                Row {
                    (1..5).forEach { star ->
                        IconButton(onClick = { sleepQuality = star }) {
                            Icon(
                                imageVector = if (star <= sleepQuality) Icons.Filled.Star else Icons.Outlined.Star,
                                contentDescription = "Estrella $star",
                                tint = if (star <= sleepQuality) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }

            if (uiState is CheckInUiState.Error) {
                Text(
                    (uiState as CheckInUiState.Error).message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    viewModel.submit(
                        trainingScore.roundToInt(), trainingNotes,
                        nutritionScore.roundToInt(), nutritionNotes,
                        fastingWeight, avgSteps, sleepQuality
                    )
                },
                enabled = uiState !is CheckInUiState.Sending,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (uiState is CheckInUiState.Sending) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Text("Enviar")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun QuestionCard(question: String, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ScoreSlider(value: Float, onChange: (Float) -> Unit) {
    Column {
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 1f..10f,
            steps = 8
        )
        Text(
            "Valor: ${value.roundToInt()}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
