package com.appfitness.presentation.screens.tracking

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.appfitness.domain.model.TrackingEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PHOTO_TYPES = listOf("FRONT" to "Frente", "BACK" to "Espalda", "SIDE" to "Lado")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackingScreen(
    onNavigateToCompare: () -> Unit,
    viewModel: TrackingViewModel = hiltViewModel()
) {
    val history = viewModel.history.collectAsState()
    val isLoading = viewModel.isLoading.collectAsState()
    var showForm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi Evolución (IA)") },
                actions = {
                    IconButton(onClick = onNavigateToCompare, enabled = history.value.count { it.photos.isNotEmpty() } >= 2) {
                        Icon(Icons.Default.Compare, contentDescription = "Comparar fotos")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor         = MaterialTheme.colorScheme.background,
                    titleContentColor      = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showForm = true },
                containerColor = MaterialTheme.colorScheme.secondary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Nuevo Registro Quincenal")
            }
        }
    ) { padding ->
        if (isLoading.value && history.value.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (history.value.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No hay registros aún. ¡Añade el primero!")
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Evolución del peso", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            if (history.value.size >= 2) {
                                WeightChart(entries = history.value)
                            } else {
                                Text(
                                    "Añade al menos dos registros para ver la gráfica.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
                items(history.value) { entry ->
                    TrackingCard(entry)
                }
            }
        }
    }

    if (showForm) {
        NewEntrySheet(
            onDismiss = { showForm = false },
            onSubmit = { weight, note, uris ->
                viewModel.addEntry(weight, note, uris)
                showForm = false
            }
        )
    }
}

/** Sprint 3: formulario real de registro (peso + nota + fotos FRONT/BACK/SIDE de la galería) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewEntrySheet(
    onDismiss: () -> Unit,
    onSubmit: (Float, String?, Map<String, Uri>) -> Unit
) {
    var weightText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val photoUris = remember { mutableStateMapOf<String, Uri>() }
    var pickingType by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val type = pickingType
        if (uri != null && type != null) photoUris[type] = uri
        pickingType = null
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text("Nuevo registro", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = weightText,
                onValueChange = { weightText = it },
                label = { Text("Peso en ayunas (kg)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Nota (opcional)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Text("Fotos de progreso", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PHOTO_TYPES.forEach { (type, label) ->
                    OutlinedButton(
                        onClick = {
                            pickingType = type
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        if (photoUris.containsKey(type)) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    val weight = weightText.toFloatOrNull() ?: return@Button
                    onSubmit(weight, note, photoUris.toMap())
                },
                enabled = weightText.toFloatOrNull() != null,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Guardar registro")
            }
        }
    }
}

@Composable
fun TrackingCard(entry: TrackingEntry) {
    val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(dateFmt.format(Date(entry.date)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (!entry.isSynced) {
                        Text("Pendiente de sincronizar", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
                Text("${entry.weightKg} kg", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            }
            if (!entry.note.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Nota: ${entry.note}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))

            if (entry.aiFeedback != null) {
                Text("🤖 Análisis Claude AI", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(entry.aiFeedback.feedback, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Recomendaciones:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                entry.aiFeedback.recommendations.forEach { rec ->
                    Text("• $rec", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Score:", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.width(8.dp))
                    LinearProgressIndicator(
                        progress = { entry.aiFeedback.progressScore / 100f },
                        modifier = Modifier.weight(1f).height(8.dp),
                        color = if (entry.aiFeedback.progressScore >= 70) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
            } else {
                Text("Análisis pendiente...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
