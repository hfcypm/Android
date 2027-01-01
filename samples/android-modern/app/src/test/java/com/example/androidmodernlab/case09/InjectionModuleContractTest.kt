package com.example.androidmodernlab.case09

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.androidmodernlab.case05.Post
import com.example.androidmodernlab.case05.PostsRepository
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
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InjectionModuleContractTest {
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
    fun viewModelUsesInjectedRepositoryAndPublishesSuccess() = runTest(dispatcher) {
        val repository = object : PostsRepository {
            override suspend fun getPost(id: Int) = Post(id, "Injected title", "Injected body")
        }
        val viewModel = Case09ViewModel(repository)

        viewModel.load()
        advanceUntilIdle()

        assertEquals(
            InjectionUiState.Success(Post(1, "Injected title", "Injected body")),
            viewModel.uiState.value
        )
    }
}
