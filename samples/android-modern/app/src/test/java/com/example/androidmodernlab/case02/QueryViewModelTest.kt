package com.example.androidmodernlab.case02

import androidx.lifecycle.SavedStateHandle
import org.junit.Assert.assertEquals
import org.junit.Test

class QueryViewModelTest {
    @Test
    fun queryIsExposedAndUpdatedThroughSavedStateHandle() {
        val handle = SavedStateHandle(mapOf("query" to "android"))
        val viewModel = QueryViewModel(handle)

        assertEquals("android", viewModel.query.value)
        viewModel.onQueryChanged("kotlin")
        assertEquals("kotlin", viewModel.query.value)
        assertEquals("kotlin", handle.get<String>("query"))
    }
}
