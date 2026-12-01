package com.privatelibrarian.app.util

/**
 * Splits raw document text into overlapping chunks suitable for embedding + RAG.
 *
 * Chunking prefers paragraph / sentence boundaries when possible so retrieval
 * returns coherent passages rather than mid-sentence fragments.
 */
class TextChunker(
    private val chunkSize: Int = DEFAULT_CHUNK_SIZE,
    private val overlap: Int = DEFAULT_OVERLAP
) {

    init {
        require(chunkSize > 0) { "chunkSize must be > 0" }
        require(overlap >= 0) { "overlap must be >= 0" }
        require(overlap < chunkSize) { "overlap must be < chunkSize" }
    }

    data class Chunk(
        val content: String,
        val index: Int,
        val startOffset: Int,
        val endOffset: Int
    )

    fun chunk(text: String): List<Chunk> {
        val normalized = text
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .trim()

        if (normalized.isEmpty()) return emptyList()
        if (normalized.length <= chunkSize) {
            return listOf(
                Chunk(
                    content = normalized,
                    index = 0,
                    startOffset = 0,
                    endOffset = normalized.length
                )
            )
        }

        val chunks = mutableListOf<Chunk>()
        var start = 0
        var index = 0

        while (start < normalized.length) {
            var end = minOf(start + chunkSize, normalized.length)

            if (end < normalized.length) {
                val window = normalized.substring(start, end)
                val breakAt = findBreak(window)
                if (breakAt > chunkSize / 3) {
                    end = start + breakAt
                }
            }

            val content = normalized.substring(start, end).trim()
            if (content.isNotEmpty()) {
                chunks += Chunk(
                    content = content,
                    index = index++,
                    startOffset = start,
                    endOffset = end
                )
            }

            if (end >= normalized.length) break
            start = maxOf(end - overlap, start + 1)
        }

        return chunks
    }

    private fun findBreak(window: String): Int {
        val paragraph = window.lastIndexOf("\n\n")
        if (paragraph >= 0) return paragraph + 2

        val newline = window.lastIndexOf('\n')
        if (newline >= 0) return newline + 1

        val sentenceEnds = charArrayOf('.', '!', '?')
        val sentence = window.lastIndexOfAny(sentenceEnds)
        if (sentence >= 0 && sentence + 1 < window.length) return sentence + 1

        val space = window.lastIndexOf(' ')
        if (space >= 0) return space + 1

        return window.length
    }

    companion object {
        const val DEFAULT_CHUNK_SIZE = 800
        const val DEFAULT_OVERLAP = 100
    }
}
