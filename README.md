<div align="center">

# 📚 Private Librarian

[![Build Status](https://img.shields.io/github/actions/workflow/status/bunty615107/Private-Libratian/build.yml?style=for-the-badge)](https://github.com/bunty615107/Private-Libratian/actions)
[![Release Status](https://img.shields.io/github/actions/workflow/status/bunty615107/Private-Libratian/release.yml?style=for-the-badge&label=Release)](https://github.com/bunty615107/Private-Libratian/actions/workflows/release.yml)
[![Version](https://img.shields.io/github/v/release/bunty615107/Private-Libratian?style=for-the-badge)](https://github.com/bunty615107/Private-Libratian/releases)
[![License](https://img.shields.io/github/license/bunty615107/Private-Libratian?style=for-the-badge)](https://github.com/bunty615107/Private-Libratian/blob/main/LICENSE)
[![Stars](https://img.shields.io/github/stars/bunty615107/Private-Libratian?style=for-the-badge)](https://github.com/bunty615107/Private-Libratian/stargazers)

**A privacy-first, on-device document AI for Android.**  
Index local files and ask natural-language questions — nothing leaves your phone.

</div>

---

## About

**Private Librarian** scans PDFs, Markdown, and plain-text notes on your device, builds a private search index, and answers questions using retrieval-augmented generation (RAG). When Gemma model weights are present it generates answers via MediaPipe; without weights it still retrieves and presents grounded excerpts so the full product path works offline and in CI.

---

## Key features

- 🔒 **Offline by default** — no `INTERNET` permission for core features; backups exclude the private index
- 🔍 **Semantic search** — chunk embeddings + cosine retrieval (ObjectBox-ready interface)
- 🧠 **Local LLM path** — Gemma via MediaPipe when weights are installed; extractive fallback otherwise
- ⚙️ **Battery-aware indexing** — WorkManager with storage/battery constraints and foreground progress
- 🎨 **Material 3 UI** — Ask, Library, and Settings tabs built with Jetpack Compose
- 🧪 **Tested core** — unit tests for chunking, vectors, prompts, extractors, and Room DAOs

---

## Tech stack

| Area | Choice |
|------|--------|
| UI | Kotlin, Jetpack Compose, Material 3, Navigation |
| Async | Coroutines, Flow, StateFlow |
| Metadata / chunks | Room (SQLite) |
| Vectors | Room blobs + in-process cosine (`VectorStore` API) |
| Preferences | DataStore |
| Background | WorkManager |
| AI (optional) | MediaPipe LLM / Text Embedder, ObjectBox HNSW |
| CI | GitHub Actions, Jenkins |

---

## Prerequisites

- Android Studio Iguana+ (or command-line SDK)
- JDK 17
- Android 8.0+ device/emulator (API 26)
- Optional: Gemma 4-bit weights for full generation

---

## Quick start

```bash
git clone https://github.com/bunty615107/Private-Libratian.git
cd Private-Libratian
chmod +x gradlew
./gradlew assembleDebug
```

Install the debug APK, open **Library → Import sample note**, wait for indexing, then ask on the **Ask** tab:

> What are the key ideas in the sample note?

### Optional model weights

Place files under `app/src/main/assets/` (gitignored patterns cover binaries):

```text
app/src/main/assets/models/gemma-2b-it-gpu-int4.bin
app/src/main/assets/models/embedder.tflite
```

Then uncomment the MediaPipe / ObjectBox dependencies in `app/build.gradle`.

### Release signing

```bash
cp keystore.properties.example keystore.properties
# edit storeFile / passwords / alias
./gradlew assembleRelease
```

---

## Project structure

```text
app/src/main/java/com/privatelibrarian/app/
├── PrivateLibrarianApp.kt      # Application + WorkManager config
├── MainActivity.kt
├── di/AppContainer.kt          # Composition root
├── data/
│   ├── local/                  # Room DB, DAOs, entities
│   ├── embedding/              # EmbeddingService
│   ├── llm/                    # LlmService, Gemma4PromptBuilder
│   ├── vector/                 # VectorStore + math
│   ├── indexing/               # Extractors, indexer, workers
│   ├── preferences/            # DataStore
│   └── repository/             # DocumentRepository
├── domain/model|repository
├── ui/ home | documents | settings | navigation | theme | components
└── util/                       # Logger, chunker, file helpers
```

Architecture details: [docs/architecture.md](docs/architecture.md) · [docs/data_models.md](docs/data_models.md)

---

## Development

```bash
./gradlew testDebugUnitTest   # unit tests
./gradlew lintDebug           # Android lint
./gradlew assembleRelease     # minified release APK
```

### Code style
- Official Kotlin coding conventions
- MVVM + repository boundaries
- No network calls in the AI path

See [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).

---

## Privacy

| Control | Default |
|---------|---------|
| Internet permission | Not requested |
| Auto-backup of index | Disabled |
| Cleartext traffic | Denied |
| Analytics / ads IDs | Disabled |
| Release logging | Debug-only via `AppLogger` |

---

## Changelog

See [CHANGELOG.md](CHANGELOG.md).

---

## License

MIT — see [LICENSE](LICENSE).

---

## Contact

- Issues: https://github.com/bunty615107/Private-Libratian/issues
- Author: [Abhishek Kumar Kushwaha](https://github.com/bunty615107)

<div align="center">
  <i>Built for absolute privacy and practical on-device AI.</i>
</div>
