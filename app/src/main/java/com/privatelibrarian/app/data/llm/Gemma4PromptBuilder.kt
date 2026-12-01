package com.privatelibrarian.app.data.llm

/**
 * Builds Gemma-style chat prompts for grounded (RAG) answers.
 */
class Gemma4PromptBuilder(
    private val systemPreamble: String = DEFAULT_PREAMBLE
) {

    fun buildPrompt(query: String, context: List<String>): String {
        val safeQuery = query.trim().ifBlank { "Summarize the available context." }
        val contextText = if (context.isEmpty()) {
            "- No specific context found. Say that you could not find relevant local documents."
        } else {
            context.mapIndexed { index, item ->
                val cleaned = item.trim().replace(Regex("\\s+"), " ")
                val truncated = if (cleaned.length > MAX_CONTEXT_SNIPPET) {
                    cleaned.take(MAX_CONTEXT_SNIPPET) + "…"
                } else {
                    cleaned
                }
                "${index + 1}. $truncated"
            }.joinToString("\n")
        }

        return buildString {
            appendLine("<start_of_turn>user")
            appendLine(systemPreamble)
            appendLine()
            appendLine("Context:")
            appendLine(contextText)
            appendLine()
            append("Question: ")
            appendLine(safeQuery)
            appendLine("<end_of_turn>")
            append("<start_of_turn>model")
        }.trim()
    }

    fun buildKeywordFallbackAnswer(query: String, context: List<String>): String {
        if (context.isEmpty()) {
            return "I could not find relevant passages in your local library for “$query”. " +
                "Try indexing more documents or rephrasing the question."
        }
        val bullets = context.take(3).joinToString("\n\n") { "• ${it.trim()}" }
        return buildString {
            appendLine("Based on your local documents:")
            appendLine()
            appendLine(bullets)
            appendLine()
            append(
                "_(On-device Gemma model not loaded — showing retrieved excerpts. " +
                    "Place Gemma 4 weights in assets to enable full answers.)_"
            )
        }.trim()
    }

    companion object {
        private const val MAX_CONTEXT_SNIPPET = 600
        const val DEFAULT_PREAMBLE =
            "You are a helpful Private Librarian. Answer the question based ONLY on the provided context. " +
                "If the context is insufficient, say so clearly. Cite relevant passage numbers when helpful."
    }
}
