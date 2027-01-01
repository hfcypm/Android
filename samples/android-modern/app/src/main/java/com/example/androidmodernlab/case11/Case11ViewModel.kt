package com.example.androidmodernlab.case11

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf

class Case11ViewModel(application: Application) : AndroidViewModel(application) {
    private val workManager = WorkManager.getInstance(application)

    val workInfo = workManager.getWorkInfosForUniqueWorkLiveData(
        CatalogSyncWorker.UNIQUE_WORK_NAME
    )

    fun enqueueSync() {
        val request = OneTimeWorkRequestBuilder<CatalogSyncWorker>()
            .setInputData(workDataOf(CatalogSyncWorker.KEY_SYNC_ID to "catalog-demo"))
            .build()
        workManager.enqueueUniqueWork(
            CatalogSyncWorker.UNIQUE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
    }
}
