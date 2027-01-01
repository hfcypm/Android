package com.example.androidmodernlab.case04

data class CounterUiState(val count: Int = 0, val message: String = "Ready")

sealed interface CounterAction {
    data object Increment : CounterAction
    data object Reset : CounterAction
}
