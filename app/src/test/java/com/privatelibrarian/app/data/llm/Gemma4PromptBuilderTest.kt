package com.privatelibrarian.app.data.llm

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class Gemma4PromptBuilderTest {

    private val builder = Gemma4PromptBuilder()

    @Test
    fun `buildPrompt includes query context and gemma turn markers`() {
        val query = "What is the capital of France?"
        val context = listOf("Paris is the capital of France.", "France is in Europe.")

        val actual = builder.buildPrompt(query, context)

        assertThat(actual).contains("<start_of_turn>user")
        assertThat(actual).contains("<end_of_turn>")
        assertThat(actual).contains("<start_of_turn>model")
        assertThat(actual).contains("Question: What is the capital of France?")
        assertThat(actual).contains("Paris is the capital of France.")
        assertThat(actual).contains("France is in Europe.")
        assertThat(actual).contains("Private Librarian")
    }

    @Test
    fun `buildPrompt handles empty context`() {
        val actual = builder.buildPrompt("Hello", emptyList())
        assertThat(actual).contains("No specific context found")
        assertThat(actual).contains("Question: Hello")
    }

    @Test
    fun `buildPrompt trims blank query`() {
        val actual = builder.buildPrompt("   ", listOf("ctx"))
        assertThat(actual).contains("Question: Summarize the available context.")
    }

    @Test
    fun `fallback answer mentions missing model when context present`() {
        val answer = builder.buildKeywordFallbackAnswer(
            query = "battery",
            context = listOf("WorkManager keeps indexing polite.")
        )
        assertThat(answer).contains("WorkManager")
        assertThat(answer).contains("Gemma")
    }

    @Test
    fun `fallback answer explains empty library`() {
        val answer = builder.buildKeywordFallbackAnswer("missing", emptyList())
        assertThat(answer).contains("could not find")
    }
}
