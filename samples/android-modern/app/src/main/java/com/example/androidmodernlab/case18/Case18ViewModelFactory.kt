package com.example.androidmodernlab.case18

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class Case18ViewModelFactory(
    private val repository: OfflineCatalogRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(Case18ViewModel::class.java)) {
            return Case18ViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
