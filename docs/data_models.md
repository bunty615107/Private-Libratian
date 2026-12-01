# Data Models — Private Librarian

## Domain

### Document
```kotlin
data class Document(
    val id: String,              // SHA-256(path).take(32)
    val title: String,
    val filePath: String,
    val type: DocumentType,      // PDF, MARKDOWN, TEXT, IMAGE, NOTE, UNKNOWN
    val size: Long,
    val lastModified: Long,
    val indexingState: IndexingState,
    val tags: List<String> = emptyList(),
    val errorMessage: String? = null,
    val chunkCount: Int = 0,
    val indexedAt: Long? = null
)
```

### Snippet
```kotlin
data class Snippet(
    val id: String,              // "${documentId}_${chunkIndex}"
    val documentId: String,
    val content: String,
    val pageNumber: Int? = null,
    val chunkIndex: Int = 0,
    val startOffset: Int = 0,
    val endOffset: Int = 0,
    val metadata: Map<String, String> = emptyMap()
)
```

### Embedding
```kotlin
data class Embedding(
    val id: Long = 0,
    val snippetId: String,
    val documentId: String,
    val vector: FloatArray       // default 384-d
)
```

### SearchHit / Answer
```kotlin
data class SearchHit(
    val snippet: Snippet,
    val score: Float,
    val documentTitle: String = ""
)

data class Answer(
    val query: String,
    val text: String,
    val sourceSnippets: List<SearchHit> = emptyList(),
    val timestamp: Long = System.currentTimeMillis(),
    val isPartial: Boolean = false,
    val modelReady: Boolean = true
)
```

## Room schema (v2)

| Table | Purpose |
|-------|---------|
| `documents` | File metadata + indexing state |
| `snippets` | Text chunks (FK → documents, CASCADE) |
| `embeddings` | Little-endian float blobs (FK → snippets/documents) |

Migration `1→2` adds snippet/embedding tables and extra document columns.

## Preferences (DataStore)
- `library_roots` — set of absolute paths
- `theme_mode` — SYSTEM / LIGHT / DARK
- `top_k` — retrieval depth (1–20)
- `last_index_run` — epoch millis
- `onboarding_complete` — reserved
