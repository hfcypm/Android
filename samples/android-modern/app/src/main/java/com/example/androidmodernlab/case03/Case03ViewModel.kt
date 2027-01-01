package com.example.androidmodernlab.case03

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class Case03ViewModel(
    private val repository: GreetingRepository = DemoGreetingRepository()
) : ViewModel() {
    private val _message = MutableStateFlow("Tap to start a coroutine.")
    val message = _message.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _message.value = "Loading…"
            try {
                _message.value = repository.loadGreeting()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _message.value = "Load failed: ${error.message ?: "unknown error"}"
            }
        }
    }
}
