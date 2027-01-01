package com.example.androidmodernlab.case07

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class Case07ViewModelFactory(
    private val repository: SettingsRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(Case07ViewModel::class.java)) {
            return Case07ViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
