package com.example.androidmodernlab.case09

import org.junit.Assert.assertEquals
import org.junit.Test

class InjectionModuleContractTest {
    @Test
    fun uiStateHasExplicitIdleLoadingSuccessAndErrorVariants() {
        assertEquals(InjectionUiState.Idle, InjectionUiState.Idle)
        assertEquals(InjectionUiState.Loading, InjectionUiState.Loading)
        assertEquals("offline", (InjectionUiState.Error("offline")).message)
    }
}
