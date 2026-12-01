package com.privatelibrarian.app.util

import com.google.common.truth.Truth.assertThat
import com.privatelibrarian.app.domain.model.DocumentType
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FileUtilsTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun `document id is stable for same path`() {
        val a = FileUtils.documentIdFor("/data/notes/a.md")
        val b = FileUtils.documentIdFor("/data/notes/a.md")
        val c = FileUtils.documentIdFor("/data/notes/b.md")
        assertThat(a).isEqualTo(b)
        assertThat(a).isNotEqualTo(c)
        assertThat(a).hasLength(32)
    }

    @Test
    fun `indexable detects supported extensions`() {
        val md = tmp.newFile("note.md")
        md.writeText("hello")
        val bin = tmp.newFile("image.bin")
        bin.writeBytes(byteArrayOf(1, 2, 3))

        assertThat(FileUtils.isIndexable(md)).isTrue()
        assertThat(FileUtils.isIndexable(bin)).isFalse()
        assertThat(FileUtils.documentTypeOf(md)).isEqualTo(DocumentType.MARKDOWN)
    }

    @Test
    fun `formatBytes scales units`() {
        assertThat(FileUtils.formatBytes(500)).isEqualTo("500 B")
        assertThat(FileUtils.formatBytes(2048)).contains("KB")
        assertThat(FileUtils.formatBytes(5L * 1024 * 1024)).contains("MB")
    }

    @Test
    fun `snippet ids include document and index`() {
        assertThat(FileUtils.snippetIdFor("abc", 3)).isEqualTo("abc_3")
    }
}
