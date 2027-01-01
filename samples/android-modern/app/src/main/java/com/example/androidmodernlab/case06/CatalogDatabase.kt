package com.example.androidmodernlab.case06

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ProductEntity::class],
    version = 2,
    exportSchema = true
)
abstract class CatalogDatabase : RoomDatabase() {
    abstract fun productDao(): CatalogProductDao

    companion object {
        @Volatile
        private var instance: CatalogDatabase? = null

        fun getInstance(context: Context): CatalogDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CatalogDatabase::class.java,
                    "android-modern-catalog.db"
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
