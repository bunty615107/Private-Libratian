package com.privatelibrarian.app.util

import com.google.common.truth.Truth.assertThat
import com.privatelibrarian.app.domain.model.DocumentType
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FileUtilsEdgeTest {

    @get:Rule val tmp = TemporaryFolder()

    @Test
    fun `unknown extension maps to UNKNOWN`() {
        val f = tmp.newFile("archive.zip")
        f.writeText("x")
        assertThat(FileUtils.documentTypeOf(f)).isEqualTo(DocumentType.UNKNOWN)
        assertThat(FileUtils.isIndexable(f)).isFalse()
    }

    @Test
    fun `empty file not indexable`() {
        val f = tmp.newFile("empty.txt")
        f.writeText("")
        assertThat(FileUtils.isIndexable(f)).isFalse()
    }

    @Test
    fun `titleOf handles blank name without extension`() {
        val f = tmp.newFile(".note")
        f.writeText("hi")
        // File without nameWithoutExtension blank should fallback to file.name
        assertThat(FileUtils.titleOf(f)).isNotEmpty()
    }

    @Test
    fun `formatBytes edge cases`() {
        assertThat(FileUtils.formatBytes(0)).isEqualTo("0 B")
        assertThat(FileUtils.formatBytes(1023)).isEqualTo("1023 B")
        assertThat(FileUtils.formatBytes(1024)).contains("KB")
        assertThat(FileUtils.formatBytes(1024L * 1024 * 1024 * 2)).contains("GB")
    }

    @Test
    fun `csv is indexable`() {
        val f = tmp.newFile("data.csv")
        f.writeText("a,b\n1,2")
        assertThat(FileUtils.isIndexable(f)).isTrue()
        assertThat(FileUtils.documentTypeOf(f)).isEqualTo(DocumentType.TEXT)
    }
}
