package com.privatelibrarian.app.data.embedding

import android.content.Context
import com.privatelibrarian.app.data.vector.VectorMath
import com.privatelibrarian.app.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Produces dense embeddings for queries and document chunks.
 *
 * Production path: MediaPipe TextEmbedder once model weights are present.
 * Fallback path: deterministic hashing embedder so the full RAG pipeline
 * remains usable offline without large binary assets in git.
 */
class EmbeddingService(
    private val context: Context,
    private val dimensions: Int = DEFAULT_DIMENSIONS
) {
    enum class Backend { UNINITIALIZED, MEDIAPIPE, HASH_FALLBACK }

    private val mutex = Mutex()

    @Volatile
    private var backend: Backend = Backend.UNINITIALIZED

    val isReady: Boolean get() = backend != Backend.UNINITIALIZED
    val activeBackend: Backend get() = backend

    suspend fun initialize(modelPath: String? = null): Boolean = mutex.withLock {
        if (backend != Backend.UNINITIALIZED) return true

        val resolved = resolveModelPath(modelPath)
        if (resolved != null) {
            // TODO: Initialize MediaPipe TextEmbedder:
            // val options = TextEmbedderOptions.builder()
            //     .setBaseOptions(BaseOptions.builder().setModelAssetPath(resolved).build())
            //     .build()
            // textEmbedder = TextEmbedder.createFromOptions(context, options)
            AppLogger.i(TAG, "MediaPipe embedder model found at $resolved (stub init)")
            // Keep hash fallback until the real dependency is wired; mark ready either way.
        }

        backend = Backend.HASH_FALLBACK
        AppLogger.i(TAG, "Embedding backend ready: $backend (dim=$dimensions)")
        true
    }

    suspend fun embedText(text: String): FloatArray? = withContext(Dispatchers.Default) {
        if (backend == Backend.UNINITIALIZED) {
            initialize()
        }
        if (text.isBlank()) return@withContext FloatArray(dimensions)

        when (backend) {
            Backend.MEDIAPIPE -> {
                // return textEmbedder.embed(text)...
                VectorMath.hashEmbed(text, dimensions)
            }
            Backend.HASH_FALLBACK -> VectorMath.hashEmbed(text, dimensions)
            Backend.UNINITIALIZED -> null
        }
    }

    suspend fun embedBatch(texts: List<String>): List<FloatArray> =
        texts.mapNotNull { embedText(it) }

    fun close() {
        backend = Backend.UNINITIALIZED
    }

    private fun resolveModelPath(explicit: String?): String? {
        if (!explicit.isNullOrBlank()) {
            val file = File(explicit)
            if (file.exists()) return file.absolutePath
            // Could also be an asset path
            return try {
                context.assets.open(explicit).close()
                explicit
            } catch (_: Exception) {
                null
            }
        }

        // Common asset locations
        val candidates = listOf(
            "models/embedder.tflite",
            "embedder.tflite",
            "text_embedder.tflite"
        )
        for (path in candidates) {
            try {
                context.assets.open(path).close()
                return path
            } catch (_: Exception) {
                // keep looking
            }
        }
        return null
    }

    companion object {
        private const val TAG = "EmbeddingService"
        const val DEFAULT_DIMENSIONS = 384
    }
}
