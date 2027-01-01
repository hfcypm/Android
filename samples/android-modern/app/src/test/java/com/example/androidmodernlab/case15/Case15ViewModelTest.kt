package com.example.androidmodernlab.case15

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class Case15ViewModelTest {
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
    fun successRepositoryPublishesItems() = runTest(dispatcher) {
        val viewModel = Case15ViewModel(object : TestableRepository {
            override suspend fun load() = listOf(TestableItem("a", "Alpha"))
        })
        viewModel.load()
        advanceUntilIdle()
        assertEquals(
            TestingUiState.Success(listOf(TestableItem("a", "Alpha"))),
            viewModel.uiState.value
        )
    }

    @Test
    fun failingRepositoryPublishesError() = runTest(dispatcher) {
        val viewModel = Case15ViewModel(object : TestableRepository {
            override suspend fun load(): List<TestableItem> = error("offline")
        })
        viewModel.load()
        advanceUntilIdle()
        assertEquals(TestingUiState.Error("offline"), viewModel.uiState.value)
    }
}
