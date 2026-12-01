package com.privatelibrarian.app.data.indexing

import com.google.common.truth.Truth.assertThat
import com.privatelibrarian.app.domain.model.DocumentType
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PlainTextExtractorTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val extractor = PlainTextExtractor()

    @Test
    fun `supports text like types`() {
        assertThat(extractor.supports(DocumentType.TEXT)).isTrue()
        assertThat(extractor.supports(DocumentType.MARKDOWN)).isTrue()
        assertThat(extractor.supports(DocumentType.PDF)).isFalse()
    }

    @Test
    fun `extracts utf8 content`() {
        val file = tmp.newFile("hello.md")
        file.writeText("# Title\n\nBody text")
        val text = extractor.extractText(file)
        assertThat(text).contains("Title")
        assertThat(text).contains("Body text")
    }
}
