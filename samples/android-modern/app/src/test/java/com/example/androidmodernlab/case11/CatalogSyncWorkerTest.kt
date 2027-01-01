package com.example.androidmodernlab.case11

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CatalogSyncWorkerTest {
    @Test
    fun workerReturnsSyncResultForValidInput() = runBlocking<Unit> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val worker = TestListenableWorkerBuilder<CatalogSyncWorker>(context)
            .setInputData(workDataOf(CatalogSyncWorker.KEY_SYNC_ID to "test-sync"))
            .build()

        val result = worker.doWork()

        assertEquals("test-sync", result.outputData.getString(CatalogSyncWorker.KEY_SYNC_ID))
        assertEquals("Synced test-sync", result.outputData.getString(CatalogSyncWorker.KEY_RESULT))
    }
}
