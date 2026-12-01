package com.privatelibrarian.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.work.Configuration
import com.privatelibrarian.app.data.indexing.WorkManagerHelper
import com.privatelibrarian.app.di.AppContainer
import com.privatelibrarian.app.util.AppLogger

/**
 * Application entry point. Owns the composition root and global init.
 */
class PrivateLibrarianApp : Application(), Configuration.Provider {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        container = AppContainer(this)
        container.initialize()
        createNotificationChannels()
        WorkManagerHelper.schedulePeriodicIndexing(this)
        AppLogger.i(TAG, "Private Librarian started (version=${BuildConfig.VERSION_NAME})")
    }

    override fun onTerminate() {
        container.close()
        super.onTerminate()
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(
                if (BuildConfig.DEBUG) android.util.Log.DEBUG else android.util.Log.INFO
            )
            .build()

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val indexing = NotificationChannel(
            CHANNEL_INDEXING,
            getString(R.string.notification_channel_indexing),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_indexing_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(indexing)
    }

    companion object {
        private const val TAG = "PrivateLibrarianApp"
        const val CHANNEL_INDEXING = "indexing"

        @Volatile
        private var instance: PrivateLibrarianApp? = null

        fun get(): PrivateLibrarianApp =
            instance ?: throw IllegalStateException("Application not initialized")
    }
}
