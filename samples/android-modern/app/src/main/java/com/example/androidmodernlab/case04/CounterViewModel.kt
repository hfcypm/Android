package com.example.androidmodernlab.case04

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CounterViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CounterUiState())
    val uiState = _uiState.asStateFlow()

    fun onAction(action: CounterAction) {
        _uiState.update { current ->
            when (action) {
                CounterAction.Increment -> current.copy(
                    count = current.count + 1,
                    message = "Count updated from an Action."
                )
                CounterAction.Reset -> CounterUiState(message = "Counter reset.")
            }
        }
    }
}
