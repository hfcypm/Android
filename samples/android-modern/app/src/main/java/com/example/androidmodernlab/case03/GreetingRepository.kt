package com.example.androidmodernlab.case03

import kotlinx.coroutines.delay

interface GreetingRepository {
    suspend fun loadGreeting(): String
}

class DemoGreetingRepository : GreetingRepository {
    override suspend fun loadGreeting(): String {
        delay(300)
        return "Loaded in a coroutine; cancellation follows the caller."
    }
}
