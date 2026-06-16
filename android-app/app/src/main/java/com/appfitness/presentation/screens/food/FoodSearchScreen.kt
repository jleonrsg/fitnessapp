package com.appfitness.presentation.screens.food

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.appfitness.data.remote.OffProduct

/**
 * Sprint 4: buscador de alimentos sobre Open Food Facts (nombre o código de barras
 * introducido manualmente; el escáner de cámara queda como mejora futura).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodSearchScreen(
    onBackClick: () -> Unit,
    viewModel: FoodSearchViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var query by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Buscar alimentos") },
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
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Nombre o código de barras") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(onClick = { viewModel.search(query) }) {
                    Icon(Icons.Default.Search, contentDescription = "Buscar")
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Datos de Open Food Facts (ODbL) · valores por 100 g",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))

            when (val state = uiState) {
                is FoodSearchUiState.Idle ->
                    Text("Busca un producto para ver sus macros.", style = MaterialTheme.typography.bodyMedium)
                is FoodSearchUiState.Loading ->
                    Box(Modifier.fillMaxWidth().padding(top = 32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                is FoodSearchUiState.Error ->
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                is FoodSearchUiState.Results -> {
                    if (state.products.isEmpty()) {
                        Text("Sin resultados. Prueba con otro término.")
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(state.products) { product -> FoodCard(product) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodCard(product: OffProduct) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(product.productName ?: "—", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (!product.brands.isNullOrBlank()) {
                Text(product.brands, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            val n = product.nutriments
            Text("${n?.kcalPer100g?.toInt() ?: 0} kcal", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
            Text(
                "P: ${n?.proteinPer100g ?: 0f}g · C: ${n?.carbsPer100g ?: 0f}g · G: ${n?.fatPer100g ?: 0f}g",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
