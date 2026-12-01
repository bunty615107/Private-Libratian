package com.privatelibrarian.app.data.vector

import com.privatelibrarian.app.data.local.EmbeddingDao
import com.privatelibrarian.app.data.local.EmbeddingEntity
import com.privatelibrarian.app.data.local.SnippetDao
import com.privatelibrarian.app.domain.model.SearchHit
import com.privatelibrarian.app.domain.model.Snippet
import com.privatelibrarian.app.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Abstraction over the vector index so ObjectBox can replace the in-process
 * implementation without touching callers.
 */
interface VectorStore {
    suspend fun upsert(documentId: String, embeddings: List<Pair<Snippet, FloatArray>>)
    suspend fun deleteDocument(documentId: String)
    suspend fun search(queryVector: FloatArray, topK: Int = 5): List<SearchHit>
    suspend fun size(): Int
    suspend fun clear()
}

/**
 * Room-backed cosine similarity search.
 *
 * Loads vectors into a process cache after first query for interactive latency
 * on personal-library scale corpora (thousands of chunks).
 */
class InMemoryVectorStore(
    private val embeddingDao: EmbeddingDao,
    private val snippetDao: SnippetDao
) : VectorStore {

    private data class CachedVector(
        val snippetId: String,
        val documentId: String,
        val vector: FloatArray
    )

    private val mutex = Mutex()
    private var cache: MutableList<CachedVector>? = null

    override suspend fun upsert(
        documentId: String,
        embeddings: List<Pair<Snippet, FloatArray>>
    ) = withContext(Dispatchers.IO) {
        val entities = embeddings.map { (snippet, vector) ->
            EmbeddingEntity.fromFloatArray(
                snippetId = snippet.id,
                documentId = documentId,
                values = vector
            )
        }
        embeddingDao.replaceForDocument(documentId, entities)
        invalidateCache()
        AppLogger.d("VectorStore", "Upserted ${entities.size} vectors for $documentId")
    }

    override suspend fun deleteDocument(documentId: String) = withContext(Dispatchers.IO) {
        embeddingDao.deleteForDocument(documentId)
        invalidateCache()
    }

    override suspend fun search(queryVector: FloatArray, topK: Int): List<SearchHit> =
        withContext(Dispatchers.Default) {
            val vectors = ensureCache()
            if (vectors.isEmpty() || topK <= 0) return@withContext emptyList()

            val scored = vectors.map { cached ->
                cached to VectorMath.cosineSimilarity(queryVector, cached.vector)
            }
                .sortedByDescending { it.second }
                .take(topK)
                .filter { it.second > 0.05f }

            if (scored.isEmpty()) return@withContext emptyList()

            val snippetIds = scored.map { it.first.snippetId }
            val snippets = snippetDao.getSnippetsByIds(snippetIds).associateBy { it.id }

            scored.mapNotNull { (cached, score) ->
                val entity = snippets[cached.snippetId] ?: return@mapNotNull null
                SearchHit(
                    snippet = entity.toDomain(),
                    score = score
                )
            }
        }

    override suspend fun size(): Int = withContext(Dispatchers.IO) {
        embeddingDao.count()
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        embeddingDao.deleteAll()
        invalidateCache()
    }

    private suspend fun ensureCache(): List<CachedVector> {
        cache?.let { return it }
        return mutex.withLock {
            cache?.let { return it }
            val loaded = withContext(Dispatchers.IO) {
                embeddingDao.getAllEmbeddings().map { entity ->
                    CachedVector(
                        snippetId = entity.snippetId,
                        documentId = entity.documentId,
                        vector = entity.toFloatArray()
                    )
                }
            }
            cache = loaded.toMutableList()
            loaded
        }
    }

    private suspend fun invalidateCache() {
        mutex.withLock { cache = null }
    }
}
