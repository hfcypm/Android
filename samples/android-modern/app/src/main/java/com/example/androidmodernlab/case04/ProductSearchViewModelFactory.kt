package com.example.androidmodernlab.case04

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class ProductSearchViewModelFactory(
    private val repository: ProductSearchRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProductSearchViewModel::class.java)) {
            return ProductSearchViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
