package com.example.androidmodernlab.case07
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
class Case07ViewModel(private val repository: SettingsRepository) : ViewModel() {
 val theme = repository.theme.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "system")
 fun selectTheme(value: String) { viewModelScope.launch { repository.setTheme(value) } }
 fun reset() { viewModelScope.launch { repository.reset() } }
}
