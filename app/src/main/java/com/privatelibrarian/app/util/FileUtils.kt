package com.privatelibrarian.app.util

import com.privatelibrarian.app.domain.model.DocumentType
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

object FileUtils {

    private val INDEXABLE_EXTENSIONS = setOf(
        "pdf", "md", "markdown", "txt", "text", "log", "csv", "note"
    )

    fun isIndexable(file: File): Boolean {
        if (!file.isFile || !file.canRead()) return false
        if (file.length() <= 0L) return false
        val ext = file.extension.lowercase(Locale.US)
        return ext in INDEXABLE_EXTENSIONS
    }

    fun documentTypeOf(file: File): DocumentType =
        DocumentType.fromExtension(file.extension)

    fun titleOf(file: File): String {
        val name = file.nameWithoutExtension.trim()
        return name.ifBlank { file.name }
    }

    /**
     * Stable id derived from absolute path so re-scans update the same row.
     */
    fun documentIdFor(path: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(path.toByteArray(Charsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }.take(32)
    }

    fun snippetIdFor(documentId: String, chunkIndex: Int): String =
        "${documentId}_$chunkIndex"

    fun newId(): String = UUID.randomUUID().toString()

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }

    fun extensionLabel(type: DocumentType): String = when (type) {
        DocumentType.PDF -> "PDF"
        DocumentType.MARKDOWN -> "MD"
        DocumentType.TEXT -> "TXT"
        DocumentType.IMAGE -> "IMG"
        DocumentType.NOTE -> "NOTE"
        DocumentType.UNKNOWN -> "?"
    }
}
