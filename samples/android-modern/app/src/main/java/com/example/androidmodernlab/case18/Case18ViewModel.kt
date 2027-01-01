package com.example.androidmodernlab.case18

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidmodernlab.case06.ProductEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class Case18ViewModel(
    private val repository: OfflineCatalogRepository
) : ViewModel() {
    val products = repository.observeCatalog()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun refresh() {
        viewModelScope.launch {
            try {
                repository.refresh()
            } catch (cancelled: CancellationException) {
                throw cancelled
            }
        }
    }
}
