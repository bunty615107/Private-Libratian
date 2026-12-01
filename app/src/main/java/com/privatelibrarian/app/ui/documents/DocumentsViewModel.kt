package com.privatelibrarian.app.ui.documents

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.privatelibrarian.app.PrivateLibrarianApp
import com.privatelibrarian.app.data.indexing.WorkManagerHelper
import com.privatelibrarian.app.data.repository.DocumentRepository
import com.privatelibrarian.app.domain.model.Document
import com.privatelibrarian.app.domain.model.IndexingStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class DocumentsUiState(
    val documents: List<Document> = emptyList(),
    val filter: String = "",
    val indexingStatus: IndexingStatus = IndexingStatus(),
    val isBusy: Boolean = false,
    val message: String? = null
)

class DocumentsViewModel(
    private val documentRepository: DocumentRepository,
    private val appContext: Context
) : ViewModel() {

    private val filter = MutableStateFlow("")
    private val busy = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    private val documentsFlow = combine(
        documentRepository.observeDocuments(),
        filter
    ) { docs, query ->
        if (query.isBlank()) docs
        else docs.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.filePath.contains(query, ignoreCase = true) ||
                it.tags.any { tag -> tag.contains(query, ignoreCase = true) }
        }
    }

    private val statusFlow = documentRepository.observeIndexingStatus(
        WorkManagerHelper.observeIndexingActive(appContext)
    )

    val uiState: StateFlow<DocumentsUiState> = combine(
        documentsFlow,
        filter,
        statusFlow,
        busy,
        message
    ) { docs, q, status, isBusy, msg ->
        DocumentsUiState(
            documents = docs,
            filter = q,
            indexingStatus = status,
            isBusy = isBusy,
            message = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DocumentsUiState()
    )

    fun onFilterChanged(value: String) {
        filter.value = value
    }

    fun clearMessage() {
        message.value = null
    }

    fun deleteDocument(documentId: String) {
        viewModelScope.launch {
            busy.value = true
            runCatching { documentRepository.deleteDocument(documentId) }
                .onSuccess { message.value = "Document removed from library" }
                .onFailure { message.value = it.message ?: "Failed to delete" }
            busy.value = false
        }
    }

    fun reindexDocument(document: Document) {
        viewModelScope.launch {
            busy.value = true
            val file = File(document.filePath)
            if (!file.exists()) {
                message.value = "File no longer exists on disk"
                busy.value = false
                return@launch
            }
            val result = documentRepository.indexFile(file, force = true)
            message.value = if (result.success) {
                "Re-indexed “${document.title}” (${result.chunkCount} chunks)"
            } else {
                result.errorMessage ?: "Re-index failed"
            }
            busy.value = false
        }
    }

    fun triggerFullScan() {
        WorkManagerHelper.enqueueImmediateScan(appContext)
        message.value = "Indexing started in the background"
    }

    fun importPath(path: String, persistRoot: Boolean = false) {
        viewModelScope.launch {
            busy.value = true
            val file = File(path)
            if (!file.exists()) {
                message.value = "Path not found"
                busy.value = false
                return@launch
            }
            if (persistRoot && file.isDirectory) {
                runCatching {
                    PrivateLibrarianApp.get().container.userPreferences.addLibraryRoot(file.absolutePath)
                }
            }
            val results = if (file.isDirectory) {
                PrivateLibrarianApp.get().container.documentIndexer.scanDirectory(file)
            } else {
                listOf(documentRepository.indexFile(file))
            }
            val ok = results.count { it.success }
            message.value = "Indexed $ok / ${results.size} item(s)"
            busy.value = false
        }
    }

    companion object {
        fun factory(
            documentRepository: DocumentRepository,
            appContext: Context
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DocumentsViewModel(documentRepository, appContext.applicationContext) as T
            }
        }
    }
}
