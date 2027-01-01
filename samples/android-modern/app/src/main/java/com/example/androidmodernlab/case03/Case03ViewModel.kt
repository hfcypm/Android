package com.example.androidmodernlab.case03

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface GreetingUiState {
    data object Idle : GreetingUiState
    data object Loading : GreetingUiState
    data class Success(val message: String) : GreetingUiState
    data class Error(val message: String) : GreetingUiState
}

class Case03ViewModel(
    private val repository: GreetingRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<GreetingUiState>(GreetingUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null

    fun load() {
        // A new request replaces the previous request instead of running duplicates.
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = GreetingUiState.Loading
            try {
                val message = repository.loadGreeting()
                _uiState.value = GreetingUiState.Success(message)
            } catch (cancelled: CancellationException) {
                // Cancellation is control flow. Never convert it into a UI error.
                throw cancelled
            } catch (error: Exception) {
                _uiState.value = GreetingUiState.Error(
                    error.message ?: "Something went wrong"
                )
            }
        }
    }

    fun cancelLoad() {
        loadJob?.cancel()
        loadJob = null
        _uiState.value = GreetingUiState.Idle
    }
}
