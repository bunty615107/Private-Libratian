package com.privatelibrarian.app.domain.repository

import com.privatelibrarian.app.data.embedding.EmbeddingService
import com.privatelibrarian.app.data.llm.Gemma4PromptBuilder
import com.privatelibrarian.app.data.llm.LlmService
import com.privatelibrarian.app.data.local.DocumentDao
import com.privatelibrarian.app.data.local.SnippetDao
import com.privatelibrarian.app.data.vector.VectorStore
import com.privatelibrarian.app.domain.model.Answer
import com.privatelibrarian.app.domain.model.SearchHit
import com.privatelibrarian.app.util.AppLogger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart

sealed class SearchResult {
    data object Loading : SearchResult()
    data class Success(val answer: Answer) : SearchResult()
    data class Error(val message: String) : SearchResult()
}

/**
 * Orchestrates the RAG pipeline: embed → retrieve → prompt → generate.
 */
class SearchRepository(
    private val embeddingService: EmbeddingService,
    private val llmService: LlmService,
    private val promptBuilder: Gemma4PromptBuilder,
    private val vectorStore: VectorStore,
    private val snippetDao: SnippetDao,
    private val documentDao: DocumentDao,
    private val defaultTopK: Int = 5
) {

    fun askQuestion(query: String, topK: Int = defaultTopK): Flow<SearchResult> = flow {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            emit(SearchResult.Error("Please enter a question."))
            return@flow
        }
        if (trimmed.length > MAX_QUERY_LENGTH) {
            emit(SearchResult.Error("Question is too long (max $MAX_QUERY_LENGTH characters)."))
            return@flow
        }

        if (!embeddingService.isReady) embeddingService.initialize()
        if (!llmService.isReady) llmService.initialize()

        val queryVector = embeddingService.embedText(trimmed)
            ?: throw IllegalStateException("Failed to generate query embedding")

        var hits = vectorStore.search(queryVector, topK = topK)

        // Keyword fallback if vector index is empty / cold
        if (hits.isEmpty()) {
            hits = keywordFallback(trimmed, topK)
        }

        hits = enrichWithTitles(hits)

        val contextTexts = hits.map { hit ->
            val title = hit.documentTitle.ifBlank { "Document" }
            val score = "%.2f".format(hit.score)
            "[$title · relevance $score]\n${hit.snippet.content}"
        }

        val prompt = promptBuilder.buildPrompt(trimmed, contextTexts)
        val fallback = promptBuilder.buildKeywordFallbackAnswer(
            query = trimmed,
            context = hits.map { it.snippet.content }
        )

        var lastText = ""
        llmService.generateAnswer(prompt, fallbackAnswer = fallback).collect { chunk ->
            lastText = chunk
            emit(
                SearchResult.Success(
                    Answer(
                        query = trimmed,
                        text = chunk,
                        sourceSnippets = hits,
                        isPartial = true,
                        modelReady = llmService.isNeuralModelLoaded
                    )
                )
            )
        }

        emit(
            SearchResult.Success(
                Answer(
                    query = trimmed,
                    text = lastText,
                    sourceSnippets = hits,
                    isPartial = false,
                    modelReady = llmService.isNeuralModelLoaded
                )
            )
        )
    }
        .onStart { emit(SearchResult.Loading) }
        .catch { e ->
            AppLogger.e("SearchRepository", "askQuestion failed", e)
            emit(SearchResult.Error(e.message ?: "Something went wrong while searching."))
        }

    private suspend fun keywordFallback(query: String, topK: Int): List<SearchHit> {
        val tokens = query.split(Regex("\\s+")).filter { it.length > 2 }
        val term = tokens.maxByOrNull { it.length } ?: query
        val snippets = snippetDao.keywordSearch(term, limit = topK)
        return snippets.mapIndexed { index, entity ->
            SearchHit(
                snippet = entity.toDomain(),
                score = 1f - (index * 0.05f)
            )
        }
    }

    private suspend fun enrichWithTitles(hits: List<SearchHit>): List<SearchHit> {
        if (hits.isEmpty()) return hits
        val docs = documentDao.getAllDocuments().associateBy { it.id }
        return hits.map { hit ->
            val title = docs[hit.snippet.documentId]?.title.orEmpty()
            hit.copy(documentTitle = title)
        }
    }

    companion object {
        private const val MAX_QUERY_LENGTH = 1000
    }
}
