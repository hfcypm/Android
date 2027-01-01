package com.example.androidmodernlab.case06

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.test.core.app.ApplicationProvider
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

    @Test
    fun migration1To2PreservesRowsAndAddsDefaultCategory() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "catalog-migration-test.db"
        context.deleteDatabase(databaseName)

        val oldDatabase = Room.databaseBuilder(
            context,
            CatalogDatabaseV1::class.java,
            databaseName
        ).allowMainThreadQueries().build()
        oldDatabase.productDao().insert(ProductEntityV1("p-old", "Old keyboard", false))
        oldDatabase.close()

        val migratedDatabase = Room.databaseBuilder(
            context,
            CatalogDatabase::class.java,
            databaseName
        ).addMigrations(MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

        val migrated = migratedDatabase.productDao().observeProducts().first()
        assertEquals(
            listOf(ProductEntity("p-old", "Old keyboard", isFavorite = false, category = "general")),
            migrated
        )
        migratedDatabase.close()
        context.deleteDatabase(databaseName)
    }
}

@Entity(tableName = "products")
private data class ProductEntityV1(
    @PrimaryKey val id: String,
    val title: String,
    val isFavorite: Boolean
)

@Dao
private interface ProductDaoV1 {
    @Insert
    suspend fun insert(product: ProductEntityV1)
}

@Database(entities = [ProductEntityV1::class], version = 1, exportSchema = false)
private abstract class CatalogDatabaseV1 : RoomDatabase() {
    abstract fun productDao(): ProductDaoV1
}
