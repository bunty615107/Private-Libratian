package com.privatelibrarian.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {

    @Query("SELECT * FROM documents ORDER BY last_modified DESC")
    fun observeAllDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents ORDER BY last_modified DESC")
    suspend fun getAllDocuments(): List<DocumentEntity>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun getDocumentById(id: String): DocumentEntity?

    @Query("SELECT * FROM documents WHERE file_path = :path LIMIT 1")
    suspend fun getDocumentByPath(path: String): DocumentEntity?

    @Query(
        """
        SELECT * FROM documents
        WHERE title LIKE '%' || :query || '%'
           OR tags LIKE '%' || :query || '%'
           OR file_path LIKE '%' || :query || '%'
        ORDER BY last_modified DESC
        """
    )
    fun searchDocuments(query: String): Flow<List<DocumentEntity>>

    @Query("SELECT COUNT(*) FROM documents")
    fun observeDocumentCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM documents WHERE indexing_state = :state")
    fun observeCountByState(state: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM documents WHERE indexing_state = :state")
    suspend fun countByState(state: String): Int

    @Query("SELECT * FROM documents WHERE indexing_state IN (:states) ORDER BY last_modified ASC")
    suspend fun getDocumentsByStates(states: List<String>): List<DocumentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: DocumentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocuments(documents: List<DocumentEntity>)

    @Update
    suspend fun updateDocument(document: DocumentEntity)

    @Delete
    suspend fun deleteDocument(document: DocumentEntity)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM documents")
    suspend fun deleteAll()

    @Query(
        """
        UPDATE documents
        SET indexing_state = :state,
            error_message = :errorMessage,
            chunk_count = :chunkCount,
            indexed_at = :indexedAt
        WHERE id = :id
        """
    )
    suspend fun updateIndexingState(
        id: String,
        state: String,
        errorMessage: String? = null,
        chunkCount: Int = 0,
        indexedAt: Long? = null
    )
}

@Dao
interface SnippetDao {

    @Query("SELECT * FROM snippets WHERE document_id = :documentId ORDER BY chunk_index ASC")
    suspend fun getSnippetsForDocument(documentId: String): List<SnippetEntity>

    @Query("SELECT * FROM snippets WHERE id = :id LIMIT 1")
    suspend fun getSnippetById(id: String): SnippetEntity?

    @Query("SELECT * FROM snippets WHERE id IN (:ids)")
    suspend fun getSnippetsByIds(ids: List<String>): List<SnippetEntity>

    @Query(
        """
        SELECT * FROM snippets
        WHERE content LIKE '%' || :query || '%'
        LIMIT :limit
        """
    )
    suspend fun keywordSearch(query: String, limit: Int = 20): List<SnippetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnippet(snippet: SnippetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnippets(snippets: List<SnippetEntity>)

    @Query("DELETE FROM snippets WHERE document_id = :documentId")
    suspend fun deleteForDocument(documentId: String)

    @Query("DELETE FROM snippets")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM snippets")
    suspend fun count(): Int
}

@Dao
interface EmbeddingDao {

    @Query("SELECT * FROM embeddings")
    suspend fun getAllEmbeddings(): List<EmbeddingEntity>

    @Query("SELECT * FROM embeddings WHERE document_id = :documentId")
    suspend fun getEmbeddingsForDocument(documentId: String): List<EmbeddingEntity>

    @Query("SELECT * FROM embeddings WHERE snippet_id = :snippetId LIMIT 1")
    suspend fun getEmbeddingForSnippet(snippetId: String): EmbeddingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmbedding(embedding: EmbeddingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmbeddings(embeddings: List<EmbeddingEntity>)

    @Query("DELETE FROM embeddings WHERE document_id = :documentId")
    suspend fun deleteForDocument(documentId: String)

    @Query("DELETE FROM embeddings")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM embeddings")
    suspend fun count(): Int

    @Transaction
    suspend fun replaceForDocument(documentId: String, embeddings: List<EmbeddingEntity>) {
        deleteForDocument(documentId)
        if (embeddings.isNotEmpty()) {
            insertEmbeddings(embeddings)
        }
    }
}
