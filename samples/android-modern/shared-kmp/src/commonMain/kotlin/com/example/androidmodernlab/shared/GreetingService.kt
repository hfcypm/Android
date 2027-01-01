package com.example.androidmodernlab.shared

/**
 * Pure Kotlin business logic shared by Android and iOS source sets.
 * Platform UI, storage and lifecycle remain in platform-specific modules.
 */
class GreetingService {
    fun greeting(name: String): String {
        val safeName = name.trim().ifEmpty { "developer" }
        return "Hello, $safeName. This logic runs in shared Kotlin."
    }
}
