package com.example.androidmodernlab.case06

import kotlinx.coroutines.flow.Flow

class CatalogRepository(
    private val dao: CatalogProductDao
) {
    fun observeProducts(): Flow<List<ProductEntity>> = dao.observeProducts()

    suspend fun seedIfEmpty() {
        if (dao.observeProductsOnceIsEmpty()) {
            dao.upsertProducts(
                listOf(
                    ProductEntity("p-1", "Mechanical Keyboard"),
                    ProductEntity("p-2", "Android Tablet"),
                    ProductEntity("p-3", "USB-C Dock")
                )
            )
        }
    }

    suspend fun setFavorite(id: String, favorite: Boolean) {
        dao.setFavorite(id, favorite)
    }
}
