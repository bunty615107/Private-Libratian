# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.1.0] - 2026-07-28

### Added
- End-to-end on-device RAG pipeline (embed → retrieve → prompt → answer) with streaming UI.
- Room schema v2 with documents, snippets, and embedding tables plus migration from v1.
- Deterministic hash-embedding fallback and extractive answer mode when model weights are absent.
- In-process cosine vector store with Room persistence (ObjectBox-ready interface).
- Document indexer: extract → chunk → embed → persist, with content-hash skip for unchanged files.
- WorkManager one-shot + periodic indexing with foreground notification and battery constraints.
- Full Material 3 app shell: Ask, Library, and Settings tabs with navigation.
- DataStore preferences for library roots, theme mode, top-K, and last index run.
- Manual DI `AppContainer` and `PrivateLibrarianApp` application class.
- Privacy hardening: no backup of index, no cleartext traffic, no `INTERNET` permission.
- Release build type with R8 minify/shrink and optional `keystore.properties` signing.
- Expanded unit tests (chunker, vector math, prompt builder, extractors, embeddings).
- Sample note asset for first-run demos.

### Changed
- Gradle setup modernized (`pluginManagement`, version catalogs-ready structure, Compose BOM 2023.10).
- CI workflow: concurrency control, unit tests, lint, debug + release APK artifacts.
- ProGuard rules expanded for Room, WorkManager, Coroutines, MediaPipe, ObjectBox.
- README and architecture docs aligned with the implemented codebase.

### Fixed
- MainActivity now hosts the real app UI instead of a placeholder greeting.
- Home search is wired to `SearchRepository` instead of simulated delays.
- Indexing worker integrates with the real database and indexer.

## [1.0.1] - Documentation Update

### Added
- Created a comprehensive community promotion guide (`PROMOTION.md`).
- Added social media and community badges to the top of `README.md`.
- Added a `Community & Promotion` section to `README.md`.

## [1.0.0] - Initial Release

### Added
- **100% Offline AI Assistant**: Ask questions and chat with your local documents using the on-device Gemma 4 model via MediaPipe.
- **Semantic Search Engine**: Fast and accurate document retrieval powered by ObjectBox Vector DB.
- **Background Indexing**: Automated scanning and indexing of local documents (PDFs, images, text notes) using WorkManager, optimized for battery life.
- **Search-First UI**: A minimalist, clean user interface built with Kotlin, Jetpack Compose, and Material 3 design principles.
- **Metadata Management**: Efficient storage and management of document metadata using Room (SQLite).
