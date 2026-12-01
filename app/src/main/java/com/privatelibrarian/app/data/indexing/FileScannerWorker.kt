package com.privatelibrarian.app.data.indexing

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.privatelibrarian.app.PrivateLibrarianApp
import com.privatelibrarian.app.R
import com.privatelibrarian.app.util.AppLogger
import java.io.File

/**
 * WorkManager worker that scans configured roots and indexes new/changed files.
 */
class FileScannerWorker(
    private val appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            setForeground(createForegroundInfo("Scanning documents…"))

            val container = (appContext.applicationContext as? PrivateLibrarianApp)?.container
                ?: return Result.retry()

            val prefs = container.userPreferences
            val storedRoots = prefs.getLibraryRoots()
            val indexer = container.documentIndexer

            // Honour explicit input param (immediate scan) plus stored roots.
            val inputRoot = inputData.getString(KEY_ROOT_PATH)?.takeIf { it.isNotBlank() }
            val roots = buildSet {
                if (inputRoot != null) add(inputRoot)
                addAll(storedRoots)
            }.toList()

            if (roots.isEmpty()) {
                AppLogger.i(TAG, "No library roots configured")
                // Still try to process any pending rows
                val pending = indexer.reindexPending()
                val ok = pending.count { it.success }
                return Result.success(
                    workDataOf(
                        KEY_INDEXED to ok,
                        KEY_FAILED to (pending.size - ok)
                    )
                )
            }

            var indexed = 0
            var failed = 0

            roots.forEachIndexed { index, rootPath ->
                setForeground(
                    createForegroundInfo(
                        appContext.getString(
                            R.string.notification_scanning_root,
                            index + 1,
                            roots.size
                        )
                    )
                )
                val root = File(rootPath)
                if (!root.exists()) {
                    AppLogger.w(TAG, "Root missing: $rootPath")
                    failed++
                    return@forEachIndexed
                }
                val results = indexer.scanDirectory(root, recursive = true)
                indexed += results.count { it.success }
                failed += results.count { !it.success }
            }

            // Drain any leftover pending entries
            val pending = indexer.reindexPending()
            indexed += pending.count { it.success }
            failed += pending.count { !it.success }

            prefs.setLastIndexRunAt(System.currentTimeMillis())

            AppLogger.i(TAG, "Scan complete: indexed=$indexed failed=$failed")
            Result.success(
                workDataOf(
                    KEY_INDEXED to indexed,
                    KEY_FAILED to failed
                )
            )
        } catch (e: Exception) {
            AppLogger.e(TAG, "FileScannerWorker failed", e)
            if (runAttemptCount < 3) Result.retry() else Result.failure(
                workDataOf(KEY_ERROR to (e.message ?: "unknown"))
            )
        }
    }

    private fun createForegroundInfo(message: String): ForegroundInfo {
        ensureChannel()
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setContentTitle(appContext.getString(R.string.notification_indexing_title))
            .setContentText(message)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setProgress(0, 0, true)
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = appContext.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            appContext.getString(R.string.notification_channel_indexing),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = appContext.getString(R.string.notification_channel_indexing_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val TAG = "FileScannerWorker"
        const val UNIQUE_WORK_NAME = "document_indexing"
        const val UNIQUE_ONE_SHOT = "document_indexing_once"
        const val KEY_INDEXED = "indexed"
        const val KEY_FAILED = "failed"
        const val KEY_ERROR = "error"
        const val KEY_ROOT_PATH = "root_path"
        private const val CHANNEL_ID = "indexing"
        private const val NOTIFICATION_ID = 42
    }
}
