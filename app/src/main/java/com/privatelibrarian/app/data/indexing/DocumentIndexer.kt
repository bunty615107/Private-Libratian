package com.privatelibrarian.app.data.indexing

import com.privatelibrarian.app.data.embedding.EmbeddingService
import com.privatelibrarian.app.data.local.DocumentDao
import com.privatelibrarian.app.data.local.DocumentEntity
import com.privatelibrarian.app.data.local.SnippetDao
import com.privatelibrarian.app.data.local.SnippetEntity
import com.privatelibrarian.app.data.vector.VectorStore
import com.privatelibrarian.app.domain.model.DocumentType
import com.privatelibrarian.app.domain.model.IndexingState
import com.privatelibrarian.app.domain.model.Snippet
import com.privatelibrarian.app.util.AppLogger
import com.privatelibrarian.app.util.FileUtils
import com.privatelibrarian.app.util.TextChunker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/**
 * End-to-end indexer: extract → chunk → embed → persist.
 */
class DocumentIndexer(
    private val documentDao: DocumentDao,
    private val snippetDao: SnippetDao,
    private val embeddingService: EmbeddingService,
    private val vectorStore: VectorStore,
    private val textExtractor: TextExtractor = CompositeTextExtractor(),
    private val chunker: TextChunker = TextChunker()
) {

    data class IndexResult(
        val documentId: String,
        val success: Boolean,
        val chunkCount: Int = 0,
        val errorMessage: String? = null
    )

    suspend fun indexFile(file: File, force: Boolean = false): IndexResult =
        withContext(Dispatchers.IO) {
            if (!FileUtils.isIndexable(file)) {
                return@withContext IndexResult(
                    documentId = "",
                    success = false,
                    errorMessage = "Unsupported or unreadable file"
                )
            }

            val path = file.absolutePath
            val id = FileUtils.documentIdFor(path)
            val type = FileUtils.documentTypeOf(file)
            val contentHash = hashFile(file)
            val existing = documentDao.getDocumentById(id)

            if (!force &&
                existing != null &&
                existing.contentHash == contentHash &&
                existing.indexingState == IndexingState.COMPLETED.name
            ) {
                AppLogger.d(TAG, "Skipping unchanged file ${file.name}")
                return@withContext IndexResult(id, true, existing.chunkCount)
            }

            val entity = DocumentEntity(
                id = id,
                title = FileUtils.titleOf(file),
                filePath = path,
                type = type.name,
                size = file.length(),
                lastModified = file.lastModified(),
                indexingState = IndexingState.IN_PROGRESS.name,
                contentHash = contentHash
            )
            documentDao.insertDocument(entity)

            try {
                if (!embeddingService.isReady) {
                    embeddingService.initialize()
                }

                val text = textExtractor.extractText(file)
                if (text.isBlank()) {
                    documentDao.updateIndexingState(
                        id = id,
                        state = IndexingState.FAILED.name,
                        errorMessage = "No extractable text",
                        chunkCount = 0,
                        indexedAt = System.currentTimeMillis()
                    )
                    return@withContext IndexResult(id, false, 0, "No extractable text")
                }

                val chunks = chunker.chunk(text)
                snippetDao.deleteForDocument(id)

                val snippets = chunks.map { chunk ->
                    Snippet(
                        id = FileUtils.snippetIdFor(id, chunk.index),
                        documentId = id,
                        content = chunk.content,
                        chunkIndex = chunk.index,
                        startOffset = chunk.startOffset,
                        endOffset = chunk.endOffset
                    )
                }
                snippetDao.insertSnippets(snippets.map { SnippetEntity.fromDomain(it) })

                val pairs = mutableListOf<Pair<Snippet, FloatArray>>()
                for (snippet in snippets) {
                    val vector = embeddingService.embedText(snippet.content)
                        ?: continue
                    pairs += snippet to vector
                }
                vectorStore.upsert(id, pairs)

                documentDao.updateIndexingState(
                    id = id,
                    state = IndexingState.COMPLETED.name,
                    errorMessage = null,
                    chunkCount = snippets.size,
                    indexedAt = System.currentTimeMillis()
                )

                AppLogger.i(TAG, "Indexed ${file.name}: ${snippets.size} chunks")
                IndexResult(id, true, snippets.size)
            } catch (e: Exception) {
                AppLogger.e(TAG, "Indexing failed for ${file.name}", e)
                documentDao.updateIndexingState(
                    id = id,
                    state = IndexingState.FAILED.name,
                    errorMessage = e.message ?: "Indexing failed",
                    chunkCount = 0,
                    indexedAt = System.currentTimeMillis()
                )
                IndexResult(id, false, 0, e.message)
            }
        }

    suspend fun removeDocument(documentId: String) = withContext(Dispatchers.IO) {
        vectorStore.deleteDocument(documentId)
        snippetDao.deleteForDocument(documentId)
        documentDao.deleteById(documentId)
    }

    suspend fun scanDirectory(root: File, recursive: Boolean = true): List<IndexResult> =
        withContext(Dispatchers.IO) {
            if (!root.exists()) return@withContext emptyList()

            val files = if (root.isFile) {
                listOf(root)
            } else if (recursive) {
                root.walkTopDown()
                    .filter { FileUtils.isIndexable(it) }
                    .toList()
            } else {
                root.listFiles()?.filter { FileUtils.isIndexable(it) }.orEmpty()
            }

            files.map { indexFile(it) }
        }

    suspend fun reindexPending(limit: Int = 50): List<IndexResult> = withContext(Dispatchers.IO) {
        val pending = documentDao.getDocumentsByStates(
            listOf(IndexingState.PENDING.name, IndexingState.FAILED.name)
        ).take(limit)

        pending.mapNotNull { entity ->
            val file = File(entity.filePath)
            if (!file.exists()) {
                documentDao.updateIndexingState(
                    id = entity.id,
                    state = IndexingState.FAILED.name,
                    errorMessage = "File missing",
                    indexedAt = System.currentTimeMillis()
                )
                IndexResult(entity.id, false, 0, "File missing")
            } else {
                indexFile(file, force = true)
            }
        }
    }

    private fun hashFile(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        // Include size + mtime for quick change detection even if content hash collides
        digest.update(file.length().toString().toByteArray())
        digest.update(file.lastModified().toString().toByteArray())
        return digest.digest().joinToString("") { "%02x".format(it) }.take(32)
    }

    companion object {
        private const val TAG = "DocumentIndexer"
    }
}
