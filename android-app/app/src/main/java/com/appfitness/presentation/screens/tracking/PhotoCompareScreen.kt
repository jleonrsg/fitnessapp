package com.appfitness.presentation.screens.tracking

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.appfitness.domain.model.TrackingEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Sprint 3: comparador de fotos por fechas (pestaña "Comparación" de la app de referencia).
 * Una fila por tipo (Frente / Espalda / Lado) con dos fechas seleccionables mediante flechas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoCompareScreen(
    onBackClick: () -> Unit,
    viewModel: TrackingViewModel = hiltViewModel()
) {
    val history by viewModel.history.collectAsState()
    // Solo entradas con fotos, ordenadas de más antigua a más reciente
    val entries = remember(history) { history.filter { it.photos.isNotEmpty() }.sortedBy { it.date } }

    var leftIndex by remember(entries.size) { mutableIntStateOf(0) }
    var rightIndex by remember(entries.size) { mutableIntStateOf((entries.size - 1).coerceAtLeast(0)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Comparación") },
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
        if (entries.size < 2) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Necesitas al menos dos registros con fotos para comparar.")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            listOf("FRONT" to "Frente", "BACK" to "Espalda", "SIDE" to "Lado").forEach { (type, label) ->
                item {
                    CompareRow(
                        label = label,
                        type = type,
                        left = entries[leftIndex],
                        right = entries[rightIndex],
                        canLeftPrev = leftIndex > 0,
                        canLeftNext = leftIndex < entries.size - 1,
                        canRightPrev = rightIndex > 0,
                        canRightNext = rightIndex < entries.size - 1,
                        onLeftPrev = { leftIndex-- }, onLeftNext = { leftIndex++ },
                        onRightPrev = { rightIndex-- }, onRightNext = { rightIndex++ }
                    )
                }
            }
        }
    }
}

@Composable
private fun CompareRow(
    label: String, type: String,
    left: TrackingEntry, right: TrackingEntry,
    canLeftPrev: Boolean, canLeftNext: Boolean,
    canRightPrev: Boolean, canRightNext: Boolean,
    onLeftPrev: () -> Unit, onLeftNext: () -> Unit,
    onRightPrev: () -> Unit, onRightNext: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    Column {
        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ComparePane(
                url = left.photos.firstOrNull { it.type == type }?.url,
                date = dateFmt.format(Date(left.date)),
                canPrev = canLeftPrev, canNext = canLeftNext,
                onPrev = onLeftPrev, onNext = onLeftNext,
                modifier = Modifier.weight(1f)
            )
            ComparePane(
                url = right.photos.firstOrNull { it.type == type }?.url,
                date = dateFmt.format(Date(right.date)),
                canPrev = canRightPrev, canNext = canRightNext,
                onPrev = onRightPrev, onNext = onRightNext,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ComparePane(
    url: String?, date: String,
    canPrev: Boolean, canNext: Boolean,
    onPrev: () -> Unit, onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            )
        } else {
            Box(
                Modifier.fillMaxWidth().height(220.dp),
                contentAlignment = Alignment.Center
            ) { Text("Sin foto", style = MaterialTheme.typography.bodySmall) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrev, enabled = canPrev) {
                Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Anterior")
            }
            Text(date, style = MaterialTheme.typography.labelMedium)
            IconButton(onClick = onNext, enabled = canNext) {
                Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Siguiente")
            }
        }
    }
}
