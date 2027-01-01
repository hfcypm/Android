package com.example.androidmodernlab.case03

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class Case03ViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun loadPublishesRepositoryResult() = runTest(dispatcher) {
        val repository = object : GreetingRepository {
            override suspend fun loadGreeting() = "Hello from fake repository"
        }
        val viewModel = Case03ViewModel(repository)

        viewModel.load()
        runCurrent()

        assertEquals("Hello from fake repository", viewModel.message.value)
    }
}
