package com.example.androidmodernlab.case18

import com.example.androidmodernlab.case06.CatalogProductDao
import com.example.androidmodernlab.case06.ProductEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

class OfflineCatalogRepository(
    private val dao: CatalogProductDao
) {
    fun observeCatalog(): Flow<List<ProductEntity>> = dao.observeProducts()

    suspend fun refresh() {
        // Deterministic stand-in for a remote response. Room remains the UI's single source of truth.
        delay(250)
        dao.upsertProducts(
            listOf(
                ProductEntity("offline-1", "Offline-first keyboard", category = "accessories"),
                ProductEntity("offline-2", "Offline-first tablet", category = "devices"),
                ProductEntity("offline-3", "Offline-first dock", category = "accessories")
            )
        )
    }
}
