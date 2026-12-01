package com.privatelibrarian.app.data.repository

import com.privatelibrarian.app.data.indexing.DocumentIndexer
import com.privatelibrarian.app.data.local.DocumentDao
import com.privatelibrarian.app.data.local.DocumentEntity
import com.privatelibrarian.app.data.local.SnippetDao
import com.privatelibrarian.app.data.vector.VectorStore
import com.privatelibrarian.app.domain.model.Document
import com.privatelibrarian.app.domain.model.IndexingState
import com.privatelibrarian.app.domain.model.IndexingStatus
import com.privatelibrarian.app.domain.model.Snippet
import com.privatelibrarian.app.util.FileUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.io.File

/**
 * Document metadata + library management repository.
 */
class DocumentRepository(
    private val documentDao: DocumentDao,
    private val snippetDao: SnippetDao,
    private val vectorStore: VectorStore,
    private val indexer: DocumentIndexer
) {

    fun observeDocuments(): Flow<List<Document>> =
        documentDao.observeAllDocuments().map { list -> list.map { it.toDomain() } }

    fun searchDocuments(query: String): Flow<List<Document>> =
        documentDao.searchDocuments(query).map { list -> list.map { it.toDomain() } }

    fun observeIndexingStatus(isRunning: Flow<Boolean>): Flow<IndexingStatus> {
        val counts = combine(
            documentDao.observeDocumentCount(),
            documentDao.observeCountByState(IndexingState.PENDING.name),
            documentDao.observeCountByState(IndexingState.IN_PROGRESS.name),
            documentDao.observeCountByState(IndexingState.COMPLETED.name),
            documentDao.observeCountByState(IndexingState.FAILED.name)
        ) { total, pending, inProgress, completed, failed ->
            IndexingCounts(total, pending, inProgress, completed, failed)
        }

        return combine(counts, isRunning) { c, running ->
            IndexingStatus(
                totalDocuments = c.total,
                pending = c.pending,
                inProgress = c.inProgress,
                completed = c.completed,
                failed = c.failed,
                isRunning = running
            )
        }
    }

    suspend fun getDocument(id: String): Document? =
        documentDao.getDocumentById(id)?.toDomain()

    suspend fun getSnippets(documentId: String): List<Snippet> =
        snippetDao.getSnippetsForDocument(documentId).map { it.toDomain() }

    suspend fun registerFile(file: File): Document {
        val id = FileUtils.documentIdFor(file.absolutePath)
        val entity = DocumentEntity(
            id = id,
            title = FileUtils.titleOf(file),
            filePath = file.absolutePath,
            type = FileUtils.documentTypeOf(file).name,
            size = file.length(),
            lastModified = file.lastModified(),
            indexingState = IndexingState.PENDING.name
        )
        documentDao.insertDocument(entity)
        return entity.toDomain()
    }

    suspend fun indexFile(file: File, force: Boolean = false) =
        indexer.indexFile(file, force)

    suspend fun deleteDocument(documentId: String) {
        indexer.removeDocument(documentId)
    }

    suspend fun clearLibrary() {
        vectorStore.clear()
        snippetDao.deleteAll()
        documentDao.deleteAll()
    }

    suspend fun libraryStats(): LibraryStats {
        return LibraryStats(
            documents = documentDao.getAllDocuments().size,
            snippets = snippetDao.count(),
            embeddings = vectorStore.size()
        )
    }

    private data class IndexingCounts(
        val total: Int,
        val pending: Int,
        val inProgress: Int,
        val completed: Int,
        val failed: Int
    )

    data class LibraryStats(
        val documents: Int,
        val snippets: Int,
        val embeddings: Int
    )
}
