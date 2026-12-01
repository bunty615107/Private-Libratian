package com.privatelibrarian.app.data.llm

import android.content.Context
import com.privatelibrarian.app.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/**
 * On-device LLM inference service backed by MediaPipe when model weights exist.
 *
 * Without weights the service still streams a grounded extractive answer so the
 * product remains demoable and testable in CI.
 */
class LlmService(
    private val context: Context
) {
    enum class Backend { UNINITIALIZED, MEDIAPIPE, EXTRACTIVE_FALLBACK }

    private val mutex = Mutex()

    @Volatile
    private var backend: Backend = Backend.UNINITIALIZED

    @Volatile
    private var modelPath: String? = null

    val isReady: Boolean get() = backend != Backend.UNINITIALIZED
    val isNeuralModelLoaded: Boolean get() = backend == Backend.MEDIAPIPE
    val activeBackend: Backend get() = backend

    suspend fun initialize(modelPath: String? = null): Boolean = mutex.withLock {
        if (backend != Backend.UNINITIALIZED && modelPath == null) return true

        val resolved = resolveModelPath(modelPath)
        this.modelPath = resolved

        if (resolved != null) {
            // TODO: Initialize MediaPipe LlmInference:
            // val options = LlmInference.LlmInferenceOptions.builder()
            //     .setModelPath(resolved)
            //     .setMaxTokens(512)
            //     .setTopK(40)
            //     .setTemperature(0.7f)
            //     .setRandomSeed(101)
            //     .build()
            // llmInference = LlmInference.createFromOptions(context, options)
            AppLogger.i(TAG, "Gemma model asset detected at $resolved (MediaPipe stub)")
            // Until the dependency is enabled, stay on extractive fallback.
            backend = Backend.EXTRACTIVE_FALLBACK
        } else {
            backend = Backend.EXTRACTIVE_FALLBACK
            AppLogger.i(TAG, "No Gemma weights found — using extractive fallback")
        }
        true
    }

    /**
     * Streams an answer for [prompt]. When [fallbackAnswer] is provided and the
     * neural model is unavailable, that grounded text is streamed token-wise.
     */
    fun generateAnswer(
        prompt: String,
        fallbackAnswer: String? = null
    ): Flow<String> = flow {
        if (backend == Backend.UNINITIALIZED) {
            initialize()
        }

        when (backend) {
            Backend.MEDIAPIPE -> {
                // val result = llmInference.generateResponse(prompt)
                // emit progressively...
                emit(fallbackAnswer ?: "Model response unavailable.")
            }
            Backend.EXTRACTIVE_FALLBACK -> {
                val text = fallbackAnswer
                    ?: "Private Librarian is ready. Place Gemma 4 model weights in " +
                    "app/src/main/assets/ to enable full on-device generation.\n\nPrompt received (${prompt.length} chars)."
                // Stream in small chunks so the UI can animate partial answers.
                val words = text.split(Regex("(?<=\\s)"))
                val builder = StringBuilder()
                for (word in words) {
                    builder.append(word)
                    emit(builder.toString())
                    delay(12)
                }
            }
            Backend.UNINITIALIZED -> {
                emit("Model not initialized.")
            }
        }
    }.flowOn(Dispatchers.Default)

    fun close() {
        backend = Backend.UNINITIALIZED
        modelPath = null
    }

    private fun resolveModelPath(explicit: String?): String? {
        if (!explicit.isNullOrBlank()) {
            val file = File(explicit)
            if (file.exists()) return file.absolutePath
            return assetOrNull(explicit)
        }
        val candidates = listOf(
            "models/gemma-2b-it-gpu-int4.bin",
            "models/gemma4_e2b_it_int4.task",
            "gemma-2b-it-gpu-int4.bin",
            "gemma.task",
            "llm_model.bin"
        )
        return candidates.firstNotNullOfOrNull { assetOrNull(it) }
    }

    private fun assetOrNull(path: String): String? = try {
        context.assets.open(path).close()
        path
    } catch (_: Exception) {
        null
    }

    companion object {
        private const val TAG = "LlmService"
    }
}
