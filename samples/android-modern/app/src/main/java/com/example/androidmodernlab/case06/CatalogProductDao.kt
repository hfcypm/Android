package com.example.androidmodernlab.case06
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
@Dao
interface CatalogProductDao {
 @Query("SELECT * FROM products ORDER BY title") fun observeProducts(): Flow<List<ProductEntity>>
 @Query("SELECT COUNT(*) FROM products") suspend fun countProducts(): Int
 @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertProducts(products: List<ProductEntity>)
 @Query("DELETE FROM products") suspend fun deleteAll()
 @Query("UPDATE products SET isFavorite = :favorite WHERE id = :id") suspend fun setFavorite(id: String, favorite: Boolean)
}
