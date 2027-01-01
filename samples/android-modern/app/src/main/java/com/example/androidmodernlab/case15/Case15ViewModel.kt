package com.example.androidmodernlab.case15

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TestableItem(val id: String, val title: String)

interface TestableRepository {
    suspend fun load(): List<TestableItem>
}

sealed interface TestingUiState {
    data object Idle : TestingUiState
    data object Loading : TestingUiState
    data class Success(val items: List<TestableItem>) : TestingUiState
    data class Error(val message: String) : TestingUiState
}

class Case15ViewModel(
    private val repository: TestableRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<TestingUiState>(TestingUiState.Idle)
    val uiState = _uiState.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _uiState.value = TestingUiState.Loading
            try {
                _uiState.value = TestingUiState.Success(repository.load())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.value = TestingUiState.Error(error.message ?: "Unknown error")
            }
        }
    }
}
