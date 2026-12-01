package com.privatelibrarian.app.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DocumentDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var documentDao: DocumentDao
    private lateinit var snippetDao: SnippetDao
    private lateinit var embeddingDao: EmbeddingDao

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        documentDao = database.documentDao()
        snippetDao = database.snippetDao()
        embeddingDao = database.embeddingDao()
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun insertAndGetDocument() = runBlocking {
        val document = DocumentEntity(
            id = "1",
            title = "Test Doc",
            filePath = "/path/to/doc",
            type = "PDF",
            size = 100,
            lastModified = System.currentTimeMillis(),
            indexingState = "COMPLETED",
            tags = "test,doc"
        )
        documentDao.insertDocument(document)

        val allDocs = documentDao.observeAllDocuments().first()
        assertEquals(1, allDocs.size)
        assertEquals("Test Doc", allDocs[0].title)
        assertEquals(listOf("test", "doc"), allDocs[0].toDomain().tags)
    }

    @Test
    fun cascadeDeletesSnippetsAndEmbeddings() = runBlocking {
        documentDao.insertDocument(
            DocumentEntity(
                id = "d1",
                title = "Doc",
                filePath = "/tmp/d1.md",
                type = "MARKDOWN",
                size = 10,
                lastModified = 1L,
                indexingState = "COMPLETED"
            )
        )
        snippetDao.insertSnippet(
            SnippetEntity(
                id = "s1",
                documentId = "d1",
                content = "hello world",
                chunkIndex = 0
            )
        )
        embeddingDao.insertEmbedding(
            EmbeddingEntity.fromFloatArray(
                snippetId = "s1",
                documentId = "d1",
                values = FloatArray(8) { it.toFloat() }
            )
        )

        assertEquals(1, snippetDao.count())
        assertEquals(1, embeddingDao.count())

        documentDao.deleteById("d1")

        assertEquals(0, snippetDao.count())
        assertEquals(0, embeddingDao.count())
        assertTrue(documentDao.getAllDocuments().isEmpty())
    }

    @Test
    fun updateIndexingState() = runBlocking {
        documentDao.insertDocument(
            DocumentEntity(
                id = "d2",
                title = "Doc2",
                filePath = "/tmp/d2.md",
                type = "TEXT",
                size = 1,
                lastModified = 1L,
                indexingState = "PENDING"
            )
        )
        documentDao.updateIndexingState(
            id = "d2",
            state = "COMPLETED",
            chunkCount = 4,
            indexedAt = 123L
        )
        val updated = documentDao.getDocumentById("d2")!!
        assertEquals("COMPLETED", updated.indexingState)
        assertEquals(4, updated.chunkCount)
        assertEquals(123L, updated.indexedAt)
    }
}
