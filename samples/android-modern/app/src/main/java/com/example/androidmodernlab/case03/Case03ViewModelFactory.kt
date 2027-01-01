package com.example.androidmodernlab.case03

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class Case03ViewModelFactory(
    private val repository: GreetingRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(Case03ViewModel::class.java)) {
            return Case03ViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
