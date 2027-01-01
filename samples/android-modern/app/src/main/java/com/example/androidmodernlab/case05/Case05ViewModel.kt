package com.example.androidmodernlab.case05

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface PostUiState {
    data object Idle : PostUiState
    data object Loading : PostUiState
    data class Success(val post: Post) : PostUiState
    data class Error(val message: String) : PostUiState
}

class Case05ViewModel(
    private val repository: PostsRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<PostUiState>(PostUiState.Idle)
    val uiState = _uiState.asStateFlow()

    fun loadPost() {
        viewModelScope.launch {
            _uiState.value = PostUiState.Loading
            try {
                _uiState.value = PostUiState.Success(repository.getPost(1))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.value = PostUiState.Error(error.message ?: "Request failed")
            }
        }
    }
}
