package com.example.androidmodernlab.case18
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import com.example.androidmodernlab.case06.CatalogProductDao
import com.example.androidmodernlab.case06.ProductEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
class OfflineCatalogRepository(
 private val database: RoomDatabase,
 private val dao: CatalogProductDao,
 private val fetchSnapshot: suspend () -> List<ProductEntity> = {
  delay(250)
  listOf(
   ProductEntity("offline-1", "Offline-first keyboard", category = "accessories"),
   ProductEntity("offline-2", "Offline-first tablet", category = "devices"),
   ProductEntity("offline-3", "Offline-first dock", category = "accessories")
  )
 }
) {
 fun observeCatalog(): Flow<List<ProductEntity>> = dao.observeProducts()
 /** Fetch first, then atomically replace the complete snapshot; failed fetch keeps old cache. */
 suspend fun refresh() {
  val snapshot = fetchSnapshot()
  require(snapshot.map { it.id }.distinct().size == snapshot.size) { "Remote snapshot contains duplicate product IDs" }
  database.withTransaction {
   dao.deleteAll()
   dao.upsertProducts(snapshot)
  }
 }
 suspend fun reset() { dao.deleteAll() }
}
