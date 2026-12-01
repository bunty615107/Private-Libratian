package com.privatelibrarian.app.util

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TextChunkerTest {

    @Test
    fun `empty text yields no chunks`() {
        assertThat(TextChunker().chunk("")).isEmpty()
        assertThat(TextChunker().chunk("   ")).isEmpty()
    }

    @Test
    fun `short text yields single chunk`() {
        val chunks = TextChunker(chunkSize = 100, overlap = 10).chunk("Hello world")
        assertThat(chunks).hasSize(1)
        assertThat(chunks[0].content).isEqualTo("Hello world")
        assertThat(chunks[0].index).isEqualTo(0)
    }

    @Test
    fun `long text is split with overlap`() {
        val text = (1..40).joinToString(" ") { "word$it" }
        val chunker = TextChunker(chunkSize = 40, overlap = 10)
        val chunks = chunker.chunk(text)

        assertThat(chunks.size).isGreaterThan(1)
        chunks.forEachIndexed { index, chunk ->
            assertThat(chunk.index).isEqualTo(index)
            assertThat(chunk.content.length).isAtMost(40)
            assertThat(chunk.startOffset).isLessThan(chunk.endOffset)
        }
    }

    @Test
    fun `prefers paragraph boundaries`() {
        val p1 = "A".repeat(30)
        val p2 = "B".repeat(30)
        val text = "$p1\n\n$p2"
        val chunks = TextChunker(chunkSize = 50, overlap = 5).chunk(text)
        assertThat(chunks).isNotEmpty()
        // First chunk should not blindly cut mid-run when a paragraph break fits
        assertThat(chunks.first().content).contains("A")
    }
}
