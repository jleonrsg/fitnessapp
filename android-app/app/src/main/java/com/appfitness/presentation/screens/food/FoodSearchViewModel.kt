package com.appfitness.presentation.screens.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appfitness.data.remote.OffProduct
import com.appfitness.data.remote.OpenFoodFactsApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface FoodSearchUiState {
    data object Idle : FoodSearchUiState
    data object Loading : FoodSearchUiState
    data class Results(val products: List<OffProduct>) : FoodSearchUiState
    data class Error(val message: String) : FoodSearchUiState
}

@HiltViewModel
class FoodSearchViewModel @Inject constructor(
    private val api: OpenFoodFactsApi
) : ViewModel() {

    private val _uiState = MutableStateFlow<FoodSearchUiState>(FoodSearchUiState.Idle)
    val uiState: StateFlow<FoodSearchUiState> = _uiState.asStateFlow()

    /** Si la consulta son solo dígitos (8-14) la tratamos como código de barras */
    fun search(query: String) {
        val q = query.trim()
        if (q.length < 3) return
        viewModelScope.launch {
            _uiState.value = FoodSearchUiState.Loading
            try {
                val isBarcode = q.all(Char::isDigit) && q.length in 8..14
                val products: List<OffProduct> = if (isBarcode) {
                    val res = api.getProductByBarcode(q)
                    if (res.status == 1 && res.product != null) listOf(res.product) else emptyList()
                } else {
                    api.searchProducts(q).products
                }
                _uiState.value = FoodSearchUiState.Results(
                    products.filter { !it.productName.isNullOrBlank() && it.nutriments?.kcalPer100g != null }
                )
            } catch (e: Exception) {
                _uiState.value = FoodSearchUiState.Error("No se pudo consultar Open Food Facts")
            }
        }
    }
}
