package com.privatelibrarian.app.data.indexing

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

/**
 * Schedules and observes document indexing work.
 */
object WorkManagerHelper {

    fun schedulePeriodicIndexing(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .setRequiresBatteryNotLow(true)
            .setRequiresStorageNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<FileScannerWorker>(12, TimeUnit.HOURS)
            .setConstraints(constraints)
            .addTag(TAG_INDEXING)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            FileScannerWorker.UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    /**
     * Immediate scan — used when the user taps “Index now” or grants permissions.
     */
    fun enqueueImmediateScan(context: Context, rootPath: String? = null) {
        val data = if (rootPath.isNullOrBlank()) {
            workDataOf()
        } else {
            workDataOf(FileScannerWorker.KEY_ROOT_PATH to rootPath)
        }

        val request = OneTimeWorkRequestBuilder<FileScannerWorker>()
            .setInputData(data)
            .addTag(TAG_INDEXING)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            FileScannerWorker.UNIQUE_ONE_SHOT,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelAll(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.cancelUniqueWork(FileScannerWorker.UNIQUE_WORK_NAME)
        wm.cancelUniqueWork(FileScannerWorker.UNIQUE_ONE_SHOT)
        wm.cancelAllWorkByTag(TAG_INDEXING)
    }

    fun observeIndexingActive(context: Context): Flow<Boolean> {
        return WorkManager.getInstance(context)
            .getWorkInfosByTagFlow(TAG_INDEXING)
            .map { infos ->
                infos.any {
                    it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.ENQUEUED
                }
            }
    }

    private const val TAG_INDEXING = "private_librarian_indexing"
}
