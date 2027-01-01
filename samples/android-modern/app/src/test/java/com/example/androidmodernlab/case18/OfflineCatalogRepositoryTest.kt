package com.example.androidmodernlab.case18
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.androidmodernlab.case06.CatalogDatabase
import com.example.androidmodernlab.case06.ProductEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
@RunWith(RobolectricTestRunner::class)
class OfflineCatalogRepositoryTest {
 private val database by lazy {
  Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), CatalogDatabase::class.java)
   .allowMainThreadQueries().build()
 }
 @After fun tearDown() { if (database.isOpen) database.close() }
 @Test fun refreshReplacesCompleteSnapshotInRoomTransaction() = runBlocking<Unit> {
  val repository = OfflineCatalogRepository(database.productDao())
  repository.refresh(database)
  val rows = repository.observeCatalog().first()
  assertEquals(3, rows.size)
  assertEquals(setOf("Offline-first keyboard", "Offline-first tablet", "Offline-first dock"), rows.map { it.title }.toSet())
 }
 @Test fun failedFetchKeepsPreviouslyCachedRows() = runBlocking<Unit> {
  val dao = database.productDao()
  dao.upsertProducts(listOf(ProductEntity("cached", "Cached row", category = "local")))
  val repository = OfflineCatalogRepository(dao) { error("simulated offline failure") }
  runCatching { repository.refresh(database) }
  assertEquals(listOf("Cached row"), repository.observeCatalog().first().map { it.title })
 }
 @Test fun resetClearsOnlyTheRepositoryDatabase() = runBlocking<Unit> {
  val repository = OfflineCatalogRepository(database.productDao())
  repository.refresh(database)
  repository.reset()
  assertTrue(repository.observeCatalog().first().isEmpty())
 }
}
