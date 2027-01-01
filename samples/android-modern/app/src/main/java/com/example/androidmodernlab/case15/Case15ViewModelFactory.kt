package com.example.androidmodernlab.case15

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class Case15ViewModelFactory(
    private val repository: TestableRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(Case15ViewModel::class.java)) {
            return Case15ViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
