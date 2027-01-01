package com.example.androidmodernlab.case10

import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class PagingProductsRepositoryTest {
    @Test
    fun loadsItemsAcrossPages() = runTest {
        val firstPage = PagingProductsRepository().products().first()
        val snapshot = firstPage.asSnapshot {
            scrollTo(index = 24)
        }

        assertEquals(57, snapshot.size)
        assertEquals("Product 25", snapshot[24].title)
    }
}
