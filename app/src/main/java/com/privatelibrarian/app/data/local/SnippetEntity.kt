package com.privatelibrarian.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.privatelibrarian.app.domain.model.Snippet

@Entity(
    tableName = "snippets",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["document_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["document_id"]),
        Index(value = ["chunk_index"])
    ]
)
data class SnippetEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "document_id") val documentId: String,
    val content: String,
    @ColumnInfo(name = "page_number") val pageNumber: Int? = null,
    @ColumnInfo(name = "chunk_index") val chunkIndex: Int = 0,
    @ColumnInfo(name = "start_offset") val startOffset: Int = 0,
    @ColumnInfo(name = "end_offset") val endOffset: Int = 0
) {
    fun toDomain(): Snippet = Snippet(
        id = id,
        documentId = documentId,
        content = content,
        pageNumber = pageNumber,
        chunkIndex = chunkIndex,
        startOffset = startOffset,
        endOffset = endOffset
    )

    companion object {
        fun fromDomain(snippet: Snippet): SnippetEntity = SnippetEntity(
            id = snippet.id,
            documentId = snippet.documentId,
            content = snippet.content,
            pageNumber = snippet.pageNumber,
            chunkIndex = snippet.chunkIndex,
            startOffset = snippet.startOffset,
            endOffset = snippet.endOffset
        )
    }
}
