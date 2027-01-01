package com.example.androidmodernlab.shared

import kotlin.test.Test
import kotlin.test.assertEquals

class GreetingServiceTest {
    @Test
    fun trimsNameBeforeGreeting() {
        assertEquals(
            "Hello, Android. This logic runs in shared Kotlin.",
            GreetingService().greeting(" Android ")
        )
    }

    @Test
    fun usesFallbackForBlankName() {
        assertEquals(
            "Hello, developer. This logic runs in shared Kotlin.",
            GreetingService().greeting("  ")
        )
    }
}
