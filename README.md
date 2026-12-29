<div align="center">

# Private-Libratian

[![Build Status](https://img.shields.io/github/actions/workflow/status/bunty615107/Private-Libratian/build.yml?style=for-the-badge)](https://github.com/bunty615107/Private-Libratian/actions)
[![License: MIT](https://img.shields.io/github/license/bunty615107/Private-Libratian?style=for-the-badge)](LICENSE)

**An early-stage, privacy-first Android app for asking natural-language questions about your own local documents, with indexing and AI inference designed to run entirely on the device.**

</div>

---

## About the project

Private-Libratian (Private Librarian) is a Kotlin / Jetpack Compose Android project for private, on-device document question answering. The goal is a personal document companion that scans and indexes local files such as PDFs and notes, retrieves the relevant passages with semantic search, and answers questions with a local Gemma model, so that sensitive documents never have to be uploaded to a cloud service.

It is aimed at people who keep sensitive material locally, for example researchers working through PDF archives, students reviewing course material, or professionals handling confidential files.

## Project status

> **Work in progress.** The repository currently contains the app skeleton and the architecture for the pipeline, but several core pieces are stubs. Please read this section before relying on any feature described elsewhere.

| Component | Current state in the code |
| --- | --- |
| App entry point (`MainActivity`) | Shows a placeholder "Hello Private Librarian!" screen. The Compose `HomeScreen` (search bar and results list) exists but is not yet wired into `MainActivity`. |
| Search UI (`HomeScreen`, `HomeViewModel`) | UI is implemented; searching is simulated and returns placeholder results ("Result 1", "Result 2", "Result 3"). |
| Local LLM (`LlmService`) | Stub. Returns a fixed message; the MediaPipe GenAI dependency is commented out in `app/build.gradle`. |
| Embeddings (`EmbeddingService`) | Stub. Returns a dummy 384-dimensional vector. |
| Vector store (`ObjectBoxManager`) | Stub. ObjectBox initialization is skipped. |
| PDF text extraction (`PDFExtractor`) | Stub. PdfBox-Android is not yet added as a dependency. |
| Background indexing (`FileScannerWorker`, `WorkManagerHelper`) | Walks a folder and logs PDF files it finds; results are not yet stored in Room. The helper defines a daily periodic job that runs while charging and idle. |
| Metadata storage (Room) | `DocumentEntity`, `EmbeddingEntity`, and `DocumentDao` are defined. |

The manifest does not request the `INTERNET` permission, which fits the offline design.

## Planned features

These are the design goals of the project. As noted above, most are not fully implemented yet.

- **Offline and private:** documents and queries stay on the device, with no cloud sync.
- **Semantic search:** vector search over document embeddings (ObjectBox is the planned vector store).
- **Local LLM answers:** Gemma via MediaPipe for on-device natural-language answers.
- **Background indexing:** WorkManager jobs for battery-friendly document scanning.
- **Search-first UI:** Material 3 interface built with Jetpack Compose.

## Tech stack

- **Language / UI:** Kotlin 1.9.0, Jetpack Compose (compiler extension 1.5.1), Material 3
- **Storage:** Room 2.6.0 (SQLite)
- **Background work:** WorkManager 2.8.1
- **Planned AI components:** MediaPipe LLM Inference (Gemma), MediaPipe Text Embedder, ObjectBox, PdfBox-Android
- **Build:** Gradle 8.4 (wrapper included), Android Gradle Plugin 8.1.1, compileSdk/targetSdk 34, minSdk 26
- **CI:** GitHub Actions (`build.yml` runs lint, unit tests, and debug/release builds on JDK 17) and a `Jenkinsfile`

## Prerequisites

- Android Studio (a version that supports Android Gradle Plugin 8.1.1)
- JDK 17
- An Android device or emulator running Android 8.0 (API 26) or newer

## Build and run

```bash
git clone https://github.com/bunty615107/Private-Libratian.git
cd Private-Libratian
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`. You can also open the project in Android Studio and run it from there.

Other useful commands:

```bash
./gradlew test           # unit tests
./gradlew lint           # Android lint
./gradlew assembleRelease
```

If Maven Central returns HTTP 429 while downloading dependencies, wait a moment and retry.

When the MediaPipe integration is enabled, the Gemma model files will need to be placed in `app/src/main/assets/`. That folder does not exist yet.

## Project layout

```
app/src/main/java/com/privatelibrarian/app/
├── MainActivity.kt
├── data/
│   ├── embedding/     EmbeddingService (stub)
│   ├── indexing/      FileScannerWorker, PDFExtractor (stub), WorkManagerHelper
│   ├── llm/           LlmService (stub), Gemma4PromptBuilder
│   └── local/         Room database, DAOs, entities, ObjectBoxManager (stub)
├── domain/            Models and SearchRepository
└── ui/                HomeScreen, HomeViewModel, theme
docs/                  Architecture and data model notes, GitHub Pages site
sample_documents/      Sample input
```

## Contributing

Contributions, bug reports, and feature requests are welcome. Good first areas are the stubbed components listed under [Project status](#project-status).

1. Fork the project
2. Create a feature branch (`git checkout -b feature/my-feature`)
3. Commit your changes (`git commit -m 'Add my feature'`)
4. Push the branch (`git push origin feature/my-feature`)
5. Open a pull request

Please read the [Contributing Guidelines](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md). See also the [Changelog](CHANGELOG.md) and the [GitHub Pages documentation](https://bunty615107.github.io/Private-Libratian/).

## License

This project is distributed under the MIT License. See [LICENSE](LICENSE).

## Contact

- **Issues:** [Report a bug or request a feature](https://github.com/bunty615107/Private-Libratian/issues)
- **Author:** [Abhishek Kumar Kushwaha](https://github.com/bunty615107)
