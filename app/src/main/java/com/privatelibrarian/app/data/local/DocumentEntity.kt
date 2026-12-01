package com.privatelibrarian.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.privatelibrarian.app.domain.model.Document
import com.privatelibrarian.app.domain.model.DocumentType
import com.privatelibrarian.app.domain.model.IndexingState

@Entity(
    tableName = "documents",
    indices = [
        Index(value = ["file_path"], unique = true),
        Index(value = ["indexing_state"]),
        Index(value = ["last_modified"])
    ]
)
data class DocumentEntity(
    @PrimaryKey val id: String,
    val title: String,
    @ColumnInfo(name = "file_path") val filePath: String,
    val type: String,
    val size: Long,
    @ColumnInfo(name = "last_modified") val lastModified: Long,
    @ColumnInfo(name = "indexing_state") val indexingState: String,
    val tags: String = "",
    @ColumnInfo(name = "error_message") val errorMessage: String? = null,
    @ColumnInfo(name = "chunk_count") val chunkCount: Int = 0,
    @ColumnInfo(name = "indexed_at") val indexedAt: Long? = null,
    @ColumnInfo(name = "content_hash") val contentHash: String? = null
) {
    fun toDomain(): Document = Document(
        id = id,
        title = title,
        filePath = filePath,
        type = DocumentType.fromStorage(type),
        size = size,
        lastModified = lastModified,
        indexingState = IndexingState.fromStorage(indexingState),
        tags = if (tags.isBlank()) emptyList() else tags.split(',').map { it.trim() }.filter { it.isNotEmpty() },
        errorMessage = errorMessage,
        chunkCount = chunkCount,
        indexedAt = indexedAt
    )

    companion object {
        fun fromDomain(document: Document, contentHash: String? = null): DocumentEntity =
            DocumentEntity(
                id = document.id,
                title = document.title,
                filePath = document.filePath,
                type = document.type.name,
                size = document.size,
                lastModified = document.lastModified,
                indexingState = document.indexingState.name,
                tags = document.tags.joinToString(","),
                errorMessage = document.errorMessage,
                chunkCount = document.chunkCount,
                indexedAt = document.indexedAt,
                contentHash = contentHash
            )
    }
}
