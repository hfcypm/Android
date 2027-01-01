package com.example.androidmodernlab.case10

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class Case10ViewModelFactory(
    private val repository: PagingProductsRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(Case10ViewModel::class.java)) {
            return Case10ViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
