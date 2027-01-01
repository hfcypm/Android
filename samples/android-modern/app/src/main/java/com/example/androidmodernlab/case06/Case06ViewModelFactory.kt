package com.example.androidmodernlab.case06

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class Case06ViewModelFactory(
    private val repository: CatalogRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(Case06ViewModel::class.java)) {
            return Case06ViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
