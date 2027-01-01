package com.example.androidmodernlab.case04

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProductSearchViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun queryPublishesSuccessWithMatchingProducts() = runTest(dispatcher) {
        val viewModel = ProductSearchViewModel(DemoProductSearchRepository())
        val collection = backgroundScope.launch { viewModel.uiState.collect() }

        advanceUntilIdle()
        viewModel.onQueryChanged("Kotlin")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is ProductSearchUiState.Success)
        assertEquals(
            listOf("Kotlin Coroutines Handbook"),
            (state as ProductSearchUiState.Success).products.map(Product::name)
        )
        collection.cancel()
    }

    @Test
    fun repositoryFailureBecomesErrorUiState() = runTest(dispatcher) {
        val repository = object : ProductSearchRepository {
            override suspend fun search(query: String): List<Product> {
                error("offline")
            }
        }
        val viewModel = ProductSearchViewModel(repository)
        val collection = backgroundScope.launch { viewModel.uiState.collect() }

        advanceUntilIdle()
        viewModel.onQueryChanged("anything")
        advanceUntilIdle()

        assertEquals(
            ProductSearchUiState.Error("anything", "offline"),
            viewModel.uiState.value
        )
        collection.cancel()
    }

    @Test
    fun latestQueryCancelsPreviousSearch() = runTest(dispatcher) {
        val started = mutableListOf<String>()
        val repository = object : ProductSearchRepository {
            override suspend fun search(query: String): List<Product> {
                started += query
                if (query == "old") delay(5_000)
                return listOf(Product(9, query))
            }
        }
        val viewModel = ProductSearchViewModel(repository)
        val collection = backgroundScope.launch { viewModel.uiState.collect() }

        advanceUntilIdle()
        viewModel.onQueryChanged("old")
        runCurrent()
        viewModel.onQueryChanged("new")
        advanceUntilIdle()

        assertEquals("new", (viewModel.uiState.value as ProductSearchUiState.Success).query)
        assertTrue(started.contains("old"))
        assertTrue(started.contains("new"))
        collection.cancel()
    }
}
