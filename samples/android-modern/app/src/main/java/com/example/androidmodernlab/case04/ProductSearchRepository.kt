package com.example.androidmodernlab.case04

import kotlinx.coroutines.delay

interface ProductSearchRepository {
    suspend fun search(query: String): List<Product>
}

/**
 * Deterministic fake data source for the learning lab.
 * A query of "error" intentionally exercises the failure state.
 */
class DemoProductSearchRepository : ProductSearchRepository {
    private val products = listOf(
        Product(1, "Android Architecture Guide"),
        Product(2, "Kotlin Coroutines Handbook"),
        Product(3, "Jetpack Compose Cookbook"),
        Product(4, "Room Database Essentials")
    )

    override suspend fun search(query: String): List<Product> {
        delay(350)
        if (query.equals("error", ignoreCase = true)) {
            error("Demo repository failure")
        }
        if (query.isBlank()) return products
        return products.filter { it.name.contains(query, ignoreCase = true) }
    }
}
