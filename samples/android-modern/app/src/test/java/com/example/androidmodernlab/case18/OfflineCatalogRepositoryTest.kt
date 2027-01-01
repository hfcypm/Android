package com.example.androidmodernlab.case18

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.androidmodernlab.case06.CatalogDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OfflineCatalogRepositoryTest {
    private lateinit var database: CatalogDatabase
    private lateinit var repository: OfflineCatalogRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            CatalogDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = OfflineCatalogRepository(database.productDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun refreshWritesRemoteSnapshotToLocalSourceOfTruth() = runBlocking<Unit> {
        repository.refresh()
        val products = repository.observeCatalog().first()

        assertEquals(3, products.size)
        assertEquals(
            setOf("Offline-first keyboard", "Offline-first tablet", "Offline-first dock"),
            products.map { it.title }.toSet()
        )
        assertTrue(products.all { it.category != "general" })
    }
}
