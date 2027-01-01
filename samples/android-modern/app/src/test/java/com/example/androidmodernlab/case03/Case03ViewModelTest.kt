package com.example.androidmodernlab.case03

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class Case03ViewModelTest {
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
    fun loadPublishesLoadingThenSuccess() = runTest(dispatcher) {
        val repository = object : GreetingRepository {
            override suspend fun loadGreeting(): String {
                kotlinx.coroutines.delay(1_000)
                return "Hello from fake repository"
            }
        }
        val viewModel = Case03ViewModel(repository)

        viewModel.load()
        runCurrent()
        assertEquals(GreetingUiState.Loading, viewModel.uiState.value)

        advanceUntilIdle()
        assertEquals(
            GreetingUiState.Success("Hello from fake repository"),
            viewModel.uiState.value
        )
    }

    @Test
    fun loadPublishesErrorForRepositoryFailure() = runTest(dispatcher) {
        val viewModel = Case03ViewModel(object : GreetingRepository {
            override suspend fun loadGreeting(): String {
                error("network unavailable")
            }
        })

        viewModel.load()
        advanceUntilIdle()

        assertEquals(
            GreetingUiState.Error("network unavailable"),
            viewModel.uiState.value
        )
    }

    @Test
    fun cancelLoadCancelsRepositoryAndDoesNotPublishError() = runTest(dispatcher) {
        var cancellationObserved = false
        val viewModel = Case03ViewModel(object : GreetingRepository {
            override suspend fun loadGreeting(): String {
                try {
                    awaitCancellation()
                } catch (cancelled: CancellationException) {
                    cancellationObserved = true
                    throw cancelled
                }
            }
        })

        viewModel.load()
        runCurrent()
        assertEquals(GreetingUiState.Loading, viewModel.uiState.value)

        viewModel.cancelLoad()
        runCurrent()

        assertTrue(cancellationObserved)
        assertFalse(viewModel.uiState.value is GreetingUiState.Error)
        assertEquals(GreetingUiState.Idle, viewModel.uiState.value)
    }
}
