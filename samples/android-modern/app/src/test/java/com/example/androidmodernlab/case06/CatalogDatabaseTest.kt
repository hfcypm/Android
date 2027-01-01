package com.example.androidmodernlab.case06

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CatalogDatabaseTest {
    private lateinit var database: CatalogDatabase
    private lateinit var dao: CatalogProductDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            CatalogDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.productDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun upsertAndFavoriteUpdateAreObservedAsFlow() = runBlocking {
        dao.upsertProducts(listOf(ProductEntity("p-1", "Keyboard")))

        assertEquals(listOf(ProductEntity("p-1", "Keyboard")), dao.observeProducts().first())

        dao.setFavorite("p-1", true)

        assertEquals(
            listOf(ProductEntity("p-1", "Keyboard", isFavorite = true)),
            dao.observeProducts().first()
        )
    }
}
