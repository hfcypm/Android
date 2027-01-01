package com.example.androidmodernlab.case11
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
@RunWith(RobolectricTestRunner::class)
class CatalogSyncWorkerTest {
 private val context get() = ApplicationProvider.getApplicationContext<Context>()
 @Test fun workerReturnsSyncResultForValidInput() = runBlocking<Unit> {
  val worker = TestListenableWorkerBuilder<CatalogSyncWorker>(context)
   .setInputData(workDataOf(CatalogSyncWorker.KEY_SYNC_ID to "test-sync")).build()
  val result = worker.doWork()
  assertEquals("test-sync", result.outputData.getString(CatalogSyncWorker.KEY_SYNC_ID))
  assertEquals("Synced test-sync", result.outputData.getString(CatalogSyncWorker.KEY_RESULT))
 }
 @Test fun missingSyncIdIsPermanentFailure() = runBlocking<Unit> {
  val worker = TestListenableWorkerBuilder<CatalogSyncWorker>(context).build()
  assertTrue(worker.doWork() is ListenableWorker.Result.Failure)
 }
 @Test fun transientFailureRequestsRetry() = runBlocking<Unit> {
  val worker = TestListenableWorkerBuilder<CatalogSyncWorker>(context)
   .setInputData(workDataOf(CatalogSyncWorker.KEY_SYNC_ID to "retry-me", CatalogSyncWorker.KEY_FORCE_RETRY to true)).build()
  assertTrue(worker.doWork() is ListenableWorker.Result.Retry)
 }
}
