package com.privatelibrarian.app.data.vector

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.math.abs

class VectorMathTest {

    @Test
    fun `identical vectors have cosine similarity 1`() {
        val v = floatArrayOf(1f, 2f, 3f)
        assertThat(VectorMath.cosineSimilarity(v, v)).isWithin(1e-5f).of(1f)
    }

    @Test
    fun `orthogonal vectors have cosine similarity 0`() {
        val a = floatArrayOf(1f, 0f)
        val b = floatArrayOf(0f, 1f)
        assertThat(abs(VectorMath.cosineSimilarity(a, b))).isLessThan(1e-5f)
    }

    @Test
    fun `opposite vectors have cosine similarity -1`() {
        val a = floatArrayOf(1f, 0f)
        val b = floatArrayOf(-1f, 0f)
        assertThat(VectorMath.cosineSimilarity(a, b)).isWithin(1e-5f).of(-1f)
    }

    @Test
    fun `hash embed is deterministic and normalized`() {
        val a = VectorMath.hashEmbed("private librarian privacy", 64)
        val b = VectorMath.hashEmbed("private librarian privacy", 64)
        assertThat(a.toList()).isEqualTo(b.toList())

        var norm = 0.0
        for (v in a) norm += v * v
        assertThat(kotlin.math.sqrt(norm)).isWithin(1e-4).of(1.0)
    }

    @Test
    fun `similar texts rank higher than unrelated`() {
        val q = VectorMath.hashEmbed("battery aware background indexing")
        val related = VectorMath.hashEmbed("WorkManager battery-aware background indexing of documents")
        val unrelated = VectorMath.hashEmbed("chocolate cake recipe with frosting")
        val s1 = VectorMath.cosineSimilarity(q, related)
        val s2 = VectorMath.cosineSimilarity(q, unrelated)
        assertThat(s1).isGreaterThan(s2)
    }
}
