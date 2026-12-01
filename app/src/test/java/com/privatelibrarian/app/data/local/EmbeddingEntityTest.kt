package com.privatelibrarian.app.data.local

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class EmbeddingEntityTest {

    @Test
    fun `float array round trips through blob encoding`() {
        val original = floatArrayOf(0.1f, -0.25f, 0.5f, 1f, 0f)
        val entity = EmbeddingEntity.fromFloatArray(
            snippetId = "s1",
            documentId = "d1",
            values = original
        )
        val restored = entity.toFloatArray()
        assertThat(restored).hasLength(original.size)
        original.forEachIndexed { i, v ->
            assertThat(restored[i]).isWithin(1e-6f).of(v)
        }
        assertThat(entity.dimensions).isEqualTo(original.size)
        assertThat(entity.toDomain().snippetId).isEqualTo("s1")
    }
}
