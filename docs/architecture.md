# Architecture Overview — Private Librarian

Private Librarian is an offline-first Android app that indexes local documents and answers natural-language questions entirely on-device.

## Layers

### 1. Presentation (UI)
- **Tech:** Jetpack Compose, Material 3, Navigation Compose
- **Pattern:** MVVM with unidirectional `StateFlow` state
- **Screens:**
  - `HomeScreen` — ask questions, stream answers, show sources
  - `DocumentsScreen` — library list, import, re-index, delete
  - `SettingsScreen` — roots, theme, top-K, stats, clear library
- **Navigation:** bottom bar via `PrivateLibrarianAppRoot`

### 2. Domain
- **Models:** `Document`, `Snippet`, `Embedding`, `SearchHit`, `Answer`, `IndexingStatus`
- **Enums:** `DocumentType`, `IndexingState`
- **Repository contracts / orchestration:** `SearchRepository` (RAG), `DocumentRepository` (library)

### 3. Data
| Concern | Implementation |
|--------|----------------|
| Metadata + chunks + vectors | Room (`AppDatabase` v2) |
| Vector search | `InMemoryVectorStore` (cosine) behind `VectorStore` |
| Embeddings | `EmbeddingService` (MediaPipe-ready, hash fallback) |
| LLM | `LlmService` (MediaPipe-ready, extractive fallback) |
| Prompts | `Gemma4PromptBuilder` |
| Preferences | DataStore (`UserPreferences`) |
| Background work | WorkManager (`FileScannerWorker`) |
| Text extraction | `CompositeTextExtractor` (plain text + lightweight PDF) |
| Chunking | `TextChunker` (overlap + boundary-aware) |

### 4. Composition root
- `PrivateLibrarianApp` owns `AppContainer`
- ViewModels receive dependencies through factories (Hilt-ready later)

## Data flows

### Indexing
```
User adds folder / Scan now
        │
        ▼
WorkManager (FileScannerWorker)
        │
        ▼
DocumentIndexer
  extract → chunk → embed → Room + VectorStore
        │
        ▼
UI observes DocumentDao / IndexingStatus
```

### Query (RAG)
```
User question
        │
        ▼
EmbeddingService.embedText(query)
        │
        ▼
VectorStore.search(topK)  ──fallback──► keyword LIKE search
        │
        ▼
Gemma4PromptBuilder.buildPrompt(query, context)
        │
        ▼
LlmService.generateAnswer (stream)
        │
        ▼
HomeScreen renders Answer + SourceHit cards
```

## Privacy defaults
- No `INTERNET` permission for core features
- `allowBackup=false` + exclusion rules for DB/files
- Network security config denies cleartext
- Logs stripped in release via `AppLogger`

## Optional native AI
Place weights under `app/src/main/assets/` and uncomment MediaPipe / ObjectBox dependencies in `app/build.gradle` to switch from fallback backends to neural inference + HNSW search.
