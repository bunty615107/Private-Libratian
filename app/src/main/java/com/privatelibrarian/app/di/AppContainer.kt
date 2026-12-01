package com.privatelibrarian.app.di

import android.content.Context
import com.privatelibrarian.app.data.embedding.EmbeddingService
import com.privatelibrarian.app.data.indexing.CompositeTextExtractor
import com.privatelibrarian.app.data.indexing.DocumentIndexer
import com.privatelibrarian.app.data.llm.Gemma4PromptBuilder
import com.privatelibrarian.app.data.llm.LlmService
import com.privatelibrarian.app.data.local.AppDatabase
import com.privatelibrarian.app.data.local.ObjectBoxManager
import com.privatelibrarian.app.data.preferences.UserPreferences
import com.privatelibrarian.app.data.repository.DocumentRepository
import com.privatelibrarian.app.data.vector.InMemoryVectorStore
import com.privatelibrarian.app.data.vector.VectorStore
import com.privatelibrarian.app.domain.repository.SearchRepository
import com.privatelibrarian.app.util.TextChunker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Manual dependency container — keeps the app free of a heavy DI framework
 * while remaining easy to swap for Hilt later.
 */
class AppContainer(private val appContext: Context) {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }

    val userPreferences: UserPreferences by lazy { UserPreferences(appContext) }

    val embeddingService: EmbeddingService by lazy { EmbeddingService(appContext) }

    val llmService: LlmService by lazy { LlmService(appContext) }

    val promptBuilder: Gemma4PromptBuilder by lazy { Gemma4PromptBuilder() }

    val vectorStore: VectorStore by lazy {
        InMemoryVectorStore(
            embeddingDao = database.embeddingDao(),
            snippetDao = database.snippetDao()
        )
    }

    val documentIndexer: DocumentIndexer by lazy {
        DocumentIndexer(
            documentDao = database.documentDao(),
            snippetDao = database.snippetDao(),
            embeddingService = embeddingService,
            vectorStore = vectorStore,
            textExtractor = CompositeTextExtractor(),
            chunker = TextChunker()
        )
    }

    val documentRepository: DocumentRepository by lazy {
        DocumentRepository(
            documentDao = database.documentDao(),
            snippetDao = database.snippetDao(),
            vectorStore = vectorStore,
            indexer = documentIndexer
        )
    }

    val searchRepository: SearchRepository by lazy {
        SearchRepository(
            embeddingService = embeddingService,
            llmService = llmService,
            promptBuilder = promptBuilder,
            vectorStore = vectorStore,
            snippetDao = database.snippetDao(),
            documentDao = database.documentDao()
        )
    }

    fun initialize() {
        ObjectBoxManager.init(appContext)
        applicationScope.launch {
            runCatching { embeddingService.initialize() }
            runCatching { llmService.initialize() }
        }
    }

    fun close() {
        embeddingService.close()
        llmService.close()
        ObjectBoxManager.close()
    }
}
