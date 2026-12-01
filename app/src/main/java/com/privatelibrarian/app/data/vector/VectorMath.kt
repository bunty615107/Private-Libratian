package com.privatelibrarian.app.data.vector

import kotlin.math.sqrt

/**
 * Vector similarity helpers shared by embedding + retrieval code paths.
 */
object VectorMath {

    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        val n = minOf(a.size, b.size)
        if (n == 0) return 0f

        var dot = 0.0
        var normA = 0.0
        var normB = 0.0
        for (i in 0 until n) {
            val av = a[i].toDouble()
            val bv = b[i].toDouble()
            dot += av * bv
            normA += av * av
            normB += bv * bv
        }
        if (normA == 0.0 || normB == 0.0) return 0f
        return (dot / (sqrt(normA) * sqrt(normB))).toFloat()
    }

    fun l2Normalize(vector: FloatArray): FloatArray {
        var sumSquares = 0.0
        for (v in vector) {
            sumSquares += v.toDouble() * v.toDouble()
        }
        if (sumSquares == 0.0) return vector.copyOf()
        val norm = sqrt(sumSquares).toFloat()
        return FloatArray(vector.size) { vector[it] / norm }
    }

    /**
     * Deterministic bag-of-characters hashing trick embedding.
     * Used as a local fallback when MediaPipe embedder weights are absent so
     * semantic search still returns useful ranked results offline.
     */
    fun hashEmbed(text: String, dimensions: Int = 384): FloatArray {
        val vector = FloatArray(dimensions)
        if (text.isBlank()) return vector

        val tokens = text.lowercase()
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.isNotBlank() }

        if (tokens.isEmpty()) {
            // Character n-grams fallback
            val normalized = text.lowercase()
            for (i in normalized.indices) {
                val tri = normalized.substring(i, minOf(i + 3, normalized.length))
                val bucket = (tri.hashCode() and Int.MAX_VALUE) % dimensions
                vector[bucket] += 1f
            }
        } else {
            for (token in tokens) {
                val h1 = token.hashCode()
                val h2 = token.reversed().hashCode()
                val i1 = (h1 and Int.MAX_VALUE) % dimensions
                val i2 = (h2 and Int.MAX_VALUE) % dimensions
                vector[i1] += 1f
                vector[i2] += 0.5f
                // Simple bigram boost
                if (token.length > 3) {
                    val prefix = token.take(3)
                    val i3 = (prefix.hashCode() and Int.MAX_VALUE) % dimensions
                    vector[i3] += 0.25f
                }
            }
        }
        return l2Normalize(vector)
    }
}
