package com.example.androidmodernlab.case04

import org.junit.Assert.assertEquals
import org.junit.Test

class CounterViewModelTest {
    @Test
    fun actionsProduceImmutableUiStateSnapshots() {
        val viewModel = CounterViewModel()

        viewModel.onAction(CounterAction.Increment)
        assertEquals(CounterUiState(1, "Count updated from an Action."), viewModel.uiState.value)

        viewModel.onAction(CounterAction.Reset)
        assertEquals(CounterUiState(0, "Counter reset."), viewModel.uiState.value)
    }
}
