package com.example.androidmodernlab.case19

import com.example.androidmodernlab.shared.GreetingService
import org.junit.Assert.assertEquals
import org.junit.Test

class GreetingServiceTest {
    @Test
    fun sharedBusinessLogicNormalizesInput() {
        assertEquals(
            "Hello, Android developer. This logic runs in shared Kotlin.",
            GreetingService().greeting(" Android developer ")
        )
    }

    @Test
    fun blankNameUsesSafeFallback() {
        assertEquals(
            "Hello, developer. This logic runs in shared Kotlin.",
            GreetingService().greeting("   ")
        )
    }
}
