package com.example.androidmodernlab.case11

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.delay

class CatalogSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        delay(250)
        val syncId = inputData.getString(KEY_SYNC_ID) ?: return Result.failure()
        if (inputData.getBoolean(KEY_FORCE_RETRY, false)) return Result.retry()
        return Result.success(
            androidx.work.workDataOf(KEY_SYNC_ID to syncId, KEY_RESULT to "Synced $syncId")
        )
    }

    companion object {
        const val KEY_SYNC_ID = "sync_id"
        const val KEY_RESULT = "result"
        const val KEY_FORCE_RETRY = "force_retry"
        const val UNIQUE_WORK_NAME = "android-modern-catalog-sync"
    }
}
