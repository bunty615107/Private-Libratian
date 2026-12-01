package com.privatelibrarian.app.data.indexing

import com.privatelibrarian.app.domain.model.DocumentType
import com.privatelibrarian.app.util.AppLogger
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.nio.charset.Charset

interface TextExtractor {
    fun supports(type: DocumentType): Boolean
    fun extractText(file: File): String
}

/**
 * Plain-text / markdown extractor with charset fallback.
 */
class PlainTextExtractor : TextExtractor {
    override fun supports(type: DocumentType): Boolean =
        type == DocumentType.TEXT || type == DocumentType.MARKDOWN || type == DocumentType.NOTE

    override fun extractText(file: File): String {
        // Cap very large files to protect memory during indexing.
        val maxBytes = 5L * 1024L * 1024L
        if (file.length() > maxBytes) {
            AppLogger.w(TAG, "Truncating large text file ${file.name} (${file.length()} bytes)")
        }
        return FileInputStream(file).use { input ->
            val limit = minOf(file.length(), maxBytes).toInt()
            val buffer = ByteArray(limit)
            var offset = 0
            while (offset < limit) {
                val read = input.read(buffer, offset, limit - offset)
                if (read <= 0) break
                offset += read
            }
            decode(if (offset == buffer.size) buffer else buffer.copyOf(offset))
        }
    }

    private fun decode(bytes: ByteArray): String {
        val charsets = listOf(
            Charsets.UTF_8,
            Charset.forName("UTF-16"),
            Charset.forName("ISO-8859-1")
        )
        for (charset in charsets) {
            try {
                val text = String(bytes, charset)
                // Heuristic: if too many replacement chars, try next charset
                val bad = text.count { it == '\uFFFD' }
                if (bad < text.length / 50) return text
            } catch (_: Exception) {
                // try next
            }
        }
        return String(bytes, Charsets.UTF_8)
    }

    companion object {
        private const val TAG = "PlainTextExtractor"
    }
}

/**
 * Lightweight PDF text extractor.
 *
 * Uses a best-effort raw stream parse so the app has no mandatory native PDF
 * dependency for CI. When PdfBox-Android is added, swap the implementation body.
 */
class PDFExtractor : TextExtractor {
    override fun supports(type: DocumentType): Boolean = type == DocumentType.PDF

    override fun extractText(file: File): String {
        return try {
            extractViaPdfStreams(file).ifBlank {
                AppLogger.w(TAG, "No extractable text in ${file.name}")
                ""
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to extract PDF ${file.name}", e)
            ""
        }
    }

    /**
     * Reads PDF as a zip-like binary and pulls printable text from stream objects.
     * Not a full PDF parser — good enough for many text-based PDFs and tests.
     */
    private fun extractViaPdfStreams(file: File): String {
        // Limit scan size to protect memory on large binaries.
        val max = minOf(file.length(), 8L * 1024L * 1024L).toInt()
        val content = ByteArray(max)
        FileInputStream(file).use { input ->
            var offset = 0
            while (offset < max) {
                val read = input.read(content, offset, max - offset)
                if (read <= 0) break
                offset += read
            }
        }
        val asLatin = String(content, Charsets.ISO_8859_1)

        val builder = StringBuilder()
        // Extract text between BT ... ET blocks (PDF text objects)
        val btEt = Regex("BT(.*?)ET", setOf(RegexOption.DOT_MATCHES_ALL))
        btEt.findAll(asLatin).forEach { match ->
            val block = match.groupValues[1]
            // Strings in parentheses or angle hex
            val paren = Regex("\\((?:\\\\.|[^\\\\)])*\\)")
            paren.findAll(block).forEach { m ->
                val rawStr = m.value.removePrefix("(").removeSuffix(")")
                builder.append(unescapePdf(rawStr))
                builder.append(' ')
            }
            val hex = Regex("<([0-9A-Fa-f\\s]+)>")
            hex.findAll(block).forEach { m ->
                val hexBody = m.groupValues[1].replace("\\s".toRegex(), "")
                if (hexBody.length % 2 == 0 && hexBody.length <= 400) {
                    val bytes = hexBody.chunked(2).mapNotNull { it.toIntOrNull(16)?.toByte() }.toByteArray()
                    builder.append(String(bytes, Charsets.ISO_8859_1))
                    builder.append(' ')
                }
            }
            builder.append('\n')
        }

        // Also harvest Tj / TJ operators loosely
        if (builder.length < 40) {
            val tj = Regex("\\((?:\\\\.|[^\\\\)])*\\)\\s*Tj")
            tj.findAll(asLatin).forEach { m ->
                val inner = m.value.substringAfter('(').substringBeforeLast(")")
                builder.append(unescapePdf(inner)).append(' ')
            }
        }

        return builder.toString()
            .replace(Regex("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]"), " ")
            .replace(Regex("[ \\t]{2,}"), " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    private fun unescapePdf(value: String): String {
        return buildString(value.length) {
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '\\' && i + 1 < value.length) {
                    when (val n = value[i + 1]) {
                        'n' -> append('\n')
                        'r' -> append('\r')
                        't' -> append('\t')
                        'b' -> append('\b')
                        'f' -> append('\u000C')
                        '(', ')', '\\' -> append(n)
                        else -> {
                            // octal escape \ddd
                            val oct = value.substring(i + 1).takeWhile { it in '0'..'7' }.take(3)
                            if (oct.isNotEmpty()) {
                                append(oct.toInt(8).toChar())
                                i += oct.length
                            } else {
                                append(n)
                            }
                        }
                    }
                    i += 2
                } else {
                    append(c)
                    i++
                }
            }
        }
    }

    companion object {
        private const val TAG = "PDFExtractor"
    }
}

/**
 * Dispatches to the correct extractor based on file type.
 */
class CompositeTextExtractor(
    private val extractors: List<TextExtractor> = listOf(
        PlainTextExtractor(),
        PDFExtractor()
    )
) : TextExtractor {

    override fun supports(type: DocumentType): Boolean =
        extractors.any { it.supports(type) }

    override fun extractText(file: File): String {
        val type = DocumentType.fromExtension(file.extension)
        val extractor = extractors.firstOrNull { it.supports(type) }
            ?: PlainTextExtractor()
        return try {
            extractor.extractText(file)
        } catch (e: Exception) {
            AppLogger.e("CompositeTextExtractor", "Extraction failed for ${file.name}", e)
            ""
        }
    }

    /** Read text with an explicit buffered reader (for unit tests / streams). */
    fun readUtf8(file: File): String =
        BufferedReader(InputStreamReader(FileInputStream(file), Charsets.UTF_8)).use { it.readText() }
}
