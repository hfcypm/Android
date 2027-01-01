package com.example.androidmodernlab.case09

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidmodernlab.case05.Post
import com.example.androidmodernlab.case05.PostsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface InjectionUiState {
    data object Idle : InjectionUiState
    data object Loading : InjectionUiState
    data class Success(val post: Post) : InjectionUiState
    data class Error(val message: String) : InjectionUiState
}

@HiltViewModel
class Case09ViewModel @Inject constructor(
    private val repository: PostsRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<InjectionUiState>(InjectionUiState.Idle)
    val uiState = _uiState.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _uiState.value = InjectionUiState.Loading
            try {
                _uiState.value = InjectionUiState.Success(repository.getPost(1))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.value = InjectionUiState.Error(error.message ?: "Request failed")
            }
        }
    }
}
