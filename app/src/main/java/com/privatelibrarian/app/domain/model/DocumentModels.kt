package com.privatelibrarian.app.domain.model

/**
 * Supported local document kinds that the indexer can process.
 */
enum class DocumentType {
    PDF,
    MARKDOWN,
    TEXT,
    IMAGE,
    NOTE,
    UNKNOWN;

    companion object {
        fun fromExtension(extension: String): DocumentType = when (extension.lowercase()) {
            "pdf" -> PDF
            "md", "markdown" -> MARKDOWN
            "txt", "text", "log", "csv" -> TEXT
            "png", "jpg", "jpeg", "webp", "gif" -> IMAGE
            else -> UNKNOWN
        }

        fun fromStorage(value: String): DocumentType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: UNKNOWN
    }
}

/**
 * Lifecycle state of a document inside the indexing pipeline.
 */
enum class IndexingState {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    FAILED,
    SKIPPED;

    companion object {
        fun fromStorage(value: String): IndexingState =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PENDING
    }
}

/**
 * Domain representation of an indexed local file.
 */
data class Document(
    val id: String,
    val title: String,
    val filePath: String,
    val type: DocumentType,
    val size: Long,
    val lastModified: Long,
    val indexingState: IndexingState,
    val tags: List<String> = emptyList(),
    val errorMessage: String? = null,
    val chunkCount: Int = 0,
    val indexedAt: Long? = null
)

/**
 * A text chunk extracted from a document, used for retrieval.
 */
data class Snippet(
    val id: String,
    val documentId: String,
    val content: String,
    val pageNumber: Int? = null,
    val chunkIndex: Int = 0,
    val startOffset: Int = 0,
    val endOffset: Int = 0,
    val metadata: Map<String, String> = emptyMap()
)

/**
 * An embedding vector tied to a snippet.
 */
data class Embedding(
    val id: Long = 0,
    val snippetId: String,
    val documentId: String,
    val vector: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as Embedding
        return id == other.id &&
            snippetId == other.snippetId &&
            documentId == other.documentId &&
            vector.contentEquals(other.vector)
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + snippetId.hashCode()
        result = 31 * result + documentId.hashCode()
        result = 31 * result + vector.contentHashCode()
        return result
    }
}

/**
 * A retrieval hit combining snippet text with similarity score.
 */
data class SearchHit(
    val snippet: Snippet,
    val score: Float,
    val documentTitle: String = ""
)

/**
 * Final answer produced by the RAG pipeline.
 */
data class Answer(
    val query: String,
    val text: String,
    val sourceSnippets: List<SearchHit> = emptyList(),
    val timestamp: Long = System.currentTimeMillis(),
    val isPartial: Boolean = false,
    val modelReady: Boolean = true
)

/**
 * Aggregate indexing status shown in the UI.
 */
data class IndexingStatus(
    val totalDocuments: Int = 0,
    val pending: Int = 0,
    val inProgress: Int = 0,
    val completed: Int = 0,
    val failed: Int = 0,
    val lastRunAt: Long? = null,
    val isRunning: Boolean = false
)
