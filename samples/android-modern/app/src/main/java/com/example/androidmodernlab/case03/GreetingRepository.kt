package com.example.androidmodernlab.case03

import kotlinx.coroutines.delay

interface GreetingRepository {
    suspend fun loadGreeting(): String
}

class DemoGreetingRepository : GreetingRepository {
    override suspend fun loadGreeting(): String {
        // Simulates a cancellable asynchronous operation without blocking a thread.
        delay(1_500)
        return "Loaded by a suspend function in viewModelScope."
    }
}
