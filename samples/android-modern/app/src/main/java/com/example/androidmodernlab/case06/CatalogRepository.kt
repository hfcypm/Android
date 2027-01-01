package com.example.androidmodernlab.case06

import kotlinx.coroutines.flow.Flow

class CatalogRepository(
    private val dao: CatalogProductDao
) {
    fun observeProducts(): Flow<List<ProductEntity>> = dao.observeProducts()

    suspend fun seedIfEmpty() {
        if (dao.countProducts() == 0) {
            dao.upsertProducts(
                listOf(
                    ProductEntity("p-1", "Mechanical Keyboard", category = "accessories"),
                    ProductEntity("p-2", "Android Tablet", category = "devices"),
                    ProductEntity("p-3", "USB-C Dock", category = "accessories")
                )
            )
        }
    }

    suspend fun setFavorite(id: String, favorite: Boolean) {
        dao.setFavorite(id, favorite)
    }
}
