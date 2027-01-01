package com.example.androidmodernlab.case18
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
sealed interface CatalogRefreshState {
 data object Idle : CatalogRefreshState
 data object Refreshing : CatalogRefreshState
 data object Success : CatalogRefreshState
 data class Error(val message: String) : CatalogRefreshState
}
class Case18ViewModel(
 private val repository: OfflineCatalogRepository,
 private val refreshSnapshot: suspend () -> Unit
) : ViewModel() {
 val products = repository.observeCatalog().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
 private val _refreshState = MutableStateFlow<CatalogRefreshState>(CatalogRefreshState.Idle)
 val refreshState: StateFlow<CatalogRefreshState> = _refreshState.asStateFlow()
 fun refresh() {
  if (_refreshState.value == CatalogRefreshState.Refreshing) return
  viewModelScope.launch {
   _refreshState.value = CatalogRefreshState.Refreshing
   try { refreshSnapshot(); _refreshState.value = CatalogRefreshState.Success }
   catch (cancelled: CancellationException) { throw cancelled }
   catch (error: Exception) { _refreshState.value = CatalogRefreshState.Error(error.message ?: "Catalog refresh failed") }
  }
 }
 fun reset() { viewModelScope.launch { repository.reset(); _refreshState.value = CatalogRefreshState.Idle } }
}
