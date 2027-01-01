package com.example.androidmodernlab.case04

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

sealed interface ProductSearchUiState {
    data object Loading : ProductSearchUiState
    data class Success(val query: String, val products: List<Product>) : ProductSearchUiState
    data class Error(val query: String, val message: String) : ProductSearchUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProductSearchViewModel(
    private val repository: ProductSearchRepository
) : ViewModel() {
    private val query = MutableStateFlow("")

    val uiState = query
        .distinctUntilChanged()
        .flatMapLatest { currentQuery ->
            flow<ProductSearchUiState> {
                emit(ProductSearchUiState.Loading)
                emit(
                    ProductSearchUiState.Success(
                        query = currentQuery,
                        products = repository.search(currentQuery)
                    )
                )
            }.catch { error ->
                if (error is CancellationException) throw error
                emit(
                    ProductSearchUiState.Error(
                        query = currentQuery,
                        message = error.message ?: "Unknown error"
                    )
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProductSearchUiState.Loading
        )

    fun onQueryChanged(value: String) {
        query.value = value
    }
}
