package com.example.androidmodernlab.case05

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class Case05ViewModelFactory(
    private val repository: PostsRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(Case05ViewModel::class.java)) {
            return Case05ViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
