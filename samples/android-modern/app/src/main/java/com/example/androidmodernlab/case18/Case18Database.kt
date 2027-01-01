package com.example.androidmodernlab.case18
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.androidmodernlab.case06.CatalogProductDao
import com.example.androidmodernlab.case06.ProductEntity
/** Separate on-disk database prevents Case 18 experiments leaking into Case 06. */
@Database(entities = [ProductEntity::class], version = 1, exportSchema = false)
abstract class Case18Database : RoomDatabase() {
 abstract fun productDao(): CatalogProductDao
 companion object {
  @Volatile private var instance: Case18Database? = null
  fun getInstance(context: Context): Case18Database = instance ?: synchronized(this) {
   instance ?: Room.databaseBuilder(context.applicationContext, Case18Database::class.java, "android-modern-case18-offline.db")
    .build().also { instance = it }
  }
 }
}
