package com.example.androidmodernlab.case06

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class Case06ViewModel(
    private val repository: CatalogRepository
) : ViewModel() {
    val products = repository.observeProducts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun seedProducts() {
        viewModelScope.launch { repository.seedIfEmpty() }
    }

    fun toggleFavorite(product: ProductEntity) {
        viewModelScope.launch {
            repository.setFavorite(product.id, !product.isFavorite)
        }
    }
}
