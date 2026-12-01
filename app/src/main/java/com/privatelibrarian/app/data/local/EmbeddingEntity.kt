package com.privatelibrarian.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.privatelibrarian.app.domain.model.Embedding
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Local embedding storage.
 *
 * When ObjectBox is enabled this table can be replaced / mirrored by the HNSW
 * vector collection. Until then we store float vectors as little-endian blobs
 * and perform cosine similarity search in-process (fine for personal libraries).
 */
@Entity(
    tableName = "embeddings",
    foreignKeys = [
        ForeignKey(
            entity = SnippetEntity::class,
            parentColumns = ["id"],
            childColumns = ["snippet_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["document_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["snippet_id"], unique = true),
        Index(value = ["document_id"])
    ]
)
data class EmbeddingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "snippet_id") val snippetId: String,
    @ColumnInfo(name = "document_id") val documentId: String,
    @ColumnInfo(name = "vector", typeAffinity = ColumnInfo.BLOB) val vector: ByteArray,
    @ColumnInfo(name = "dimensions") val dimensions: Int = 384
) {
    fun toFloatArray(): FloatArray {
        val buffer = ByteBuffer.wrap(vector).order(ByteOrder.LITTLE_ENDIAN)
        val floats = FloatArray(dimensions)
        for (i in 0 until dimensions) {
            if (buffer.remaining() < 4) break
            floats[i] = buffer.float
        }
        return floats
    }

    fun toDomain(): Embedding = Embedding(
        id = id,
        snippetId = snippetId,
        documentId = documentId,
        vector = toFloatArray()
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as EmbeddingEntity
        return id == other.id &&
            snippetId == other.snippetId &&
            documentId == other.documentId &&
            dimensions == other.dimensions &&
            vector.contentEquals(other.vector)
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + snippetId.hashCode()
        result = 31 * result + documentId.hashCode()
        result = 31 * result + vector.contentHashCode()
        result = 31 * result + dimensions
        return result
    }

    companion object {
        fun fromFloatArray(
            snippetId: String,
            documentId: String,
            values: FloatArray,
            id: Long = 0
        ): EmbeddingEntity {
            val buffer = ByteBuffer.allocate(values.size * 4).order(ByteOrder.LITTLE_ENDIAN)
            values.forEach { buffer.putFloat(it) }
            return EmbeddingEntity(
                id = id,
                snippetId = snippetId,
                documentId = documentId,
                vector = buffer.array(),
                dimensions = values.size
            )
        }

        fun fromDomain(embedding: Embedding): EmbeddingEntity =
            fromFloatArray(
                snippetId = embedding.snippetId,
                documentId = embedding.documentId,
                values = embedding.vector,
                id = embedding.id
            )
    }
}
