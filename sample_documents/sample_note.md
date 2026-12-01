# Private Librarian Sample Note

Welcome to your offline document assistant.

## Mission

Private Librarian keeps every byte of your personal knowledge on the device.
It scans local files, builds a private search index, and answers natural-language
questions without calling the cloud.

## Key ideas

1. **Local indexing** — PDFs, Markdown, and plain text are chunked and embedded on-device.
2. **Semantic search** — Questions are matched to the most relevant passages by vector similarity.
3. **Grounded answers** — The on-device model (Gemma) is instructed to answer only from retrieved context.
4. **Battery-aware workers** — Background scans use WorkManager constraints so indexing stays polite.

## Quick start

- Open the **Library** tab and import this sample (or add your own folder).
- Wait for indexing to finish (status appears on the home screen).
- Ask: *What are the key ideas in the sample note?*

## Privacy promise

- No analytics SDKs.
- No internet permission required for core features.
- Backups exclude the private index by default.

Try asking about battery-aware workers or the privacy promise next.
