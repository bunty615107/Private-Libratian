package com.privatelibrarian.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DocumentEntity::class,
        SnippetEntity::class,
        EmbeddingEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
    abstract fun snippetDao(): SnippetDao
    abstract fun embeddingDao(): EmbeddingDao

    companion object {
        private const val DB_NAME = "private_librarian.db"

        @Volatile
        private var instance: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // v1 only had documents. Add new columns + tables safely.
                try {
                    db.execSQL("ALTER TABLE documents ADD COLUMN error_message TEXT")
                } catch (_: Exception) { /* already present */ }
                try {
                    db.execSQL("ALTER TABLE documents ADD COLUMN chunk_count INTEGER NOT NULL DEFAULT 0")
                } catch (_: Exception) { /* already present */ }
                try {
                    db.execSQL("ALTER TABLE documents ADD COLUMN indexed_at INTEGER")
                } catch (_: Exception) { /* already present */ }
                try {
                    db.execSQL("ALTER TABLE documents ADD COLUMN content_hash TEXT")
                } catch (_: Exception) { /* already present */ }

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS snippets (
                        id TEXT NOT NULL PRIMARY KEY,
                        document_id TEXT NOT NULL,
                        content TEXT NOT NULL,
                        page_number INTEGER,
                        chunk_index INTEGER NOT NULL DEFAULT 0,
                        start_offset INTEGER NOT NULL DEFAULT 0,
                        end_offset INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY(document_id) REFERENCES documents(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_snippets_document_id ON snippets(document_id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_snippets_chunk_index ON snippets(chunk_index)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS embeddings (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        snippet_id TEXT NOT NULL,
                        document_id TEXT NOT NULL,
                        vector BLOB NOT NULL,
                        dimensions INTEGER NOT NULL DEFAULT 384,
                        FOREIGN KEY(snippet_id) REFERENCES snippets(id) ON DELETE CASCADE,
                        FOREIGN KEY(document_id) REFERENCES documents(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_embeddings_snippet_id ON embeddings(snippet_id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_embeddings_document_id ON embeddings(document_id)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            return Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME)
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigrationOnDowngrade()
                .build()
        }

        /** Visible for tests. */
        fun createInMemory(context: Context): AppDatabase {
            return Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        }
    }
}
