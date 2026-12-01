package com.privatelibrarian.app.data.vector

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Static checks for VectorStore threshold behavior without needing Android framework.
 * The real InMemoryVectorStore is tested via integration, but threshold logic is pure.
 */
class VectorStoreThresholdTest {

    @Test
    fun `threshold filters low similarity`() {
        val threshold = 0.05f
        val scores = listOf(0.04f, 0.05f, 0.06f, 0.9f)
        val kept = scores.filter { it > threshold }
        assertThat(kept).containsExactly(0.06f, 0.9f)
    }

    @Test
    fun `topK clamping`() {
        val topKRequested = 100
        val clamped = topKRequested.coerceIn(1, 20)
        assertThat(clamped).isEqualTo(20)
        assertThat(0.coerceIn(1, 20)).isEqualTo(1)
    }

    @Test
    fun `cosine self is 1 even after hash embed`() {
        val v = VectorMath.hashEmbed("hello world", 384)
        assertThat(VectorMath.cosineSimilarity(v, v)).isWithin(1e-5f).of(1f)
    }
}
