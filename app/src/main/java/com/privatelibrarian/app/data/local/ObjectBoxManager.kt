package com.privatelibrarian.app.data.local

import android.content.Context
import com.privatelibrarian.app.util.AppLogger

/**
 * Optional ObjectBox vector store manager.
 *
 * Production builds currently use Room + in-process cosine search
 * ([com.privatelibrarian.app.data.vector.InMemoryVectorStore]). When the
 * ObjectBox Gradle plugin and native libs are enabled, wire [BoxStore] here
 * and swap the vector store implementation.
 */
object ObjectBoxManager {
    @Volatile
    private var initialized: Boolean = false

    val isReady: Boolean get() = initialized

    fun init(context: Context) {
        if (initialized) return
        // TODO: When ObjectBox plugin is re-enabled:
        // boxStore = MyObjectBox.builder()
        //     .androidContext(context.applicationContext)
        //     .build()
        AppLogger.d("ObjectBoxManager", "Using Room-backed vector store (ObjectBox optional)")
        initialized = true
    }

    fun close() {
        // boxStore?.close()
        initialized = false
    }
}
