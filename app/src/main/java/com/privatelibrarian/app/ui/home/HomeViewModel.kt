package com.privatelibrarian.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.privatelibrarian.app.data.indexing.WorkManagerHelper
import com.privatelibrarian.app.data.repository.DocumentRepository
import com.privatelibrarian.app.domain.model.Answer
import com.privatelibrarian.app.domain.model.IndexingStatus
import com.privatelibrarian.app.domain.repository.SearchRepository
import com.privatelibrarian.app.domain.repository.SearchResult
import com.privatelibrarian.app.util.AppLogger
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val answer: Answer? = null,
    val errorMessage: String? = null,
    val indexingStatus: IndexingStatus = IndexingStatus(),
    val recentQueries: List<String> = emptyList()
)

class HomeViewModel(
    private val searchRepository: SearchRepository,
    private val documentRepository: DocumentRepository,
    private val indexingActive: kotlinx.coroutines.flow.Flow<Boolean>
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            documentRepository.observeIndexingStatus(indexingActive).collect { status ->
                _uiState.update { it.copy(indexingStatus = status) }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                errorMessage = if (query.isNotBlank()) null else it.errorMessage
            )
        }
    }

    fun onSearchTriggered() {
        val query = _uiState.value.searchQuery.trim()
        if (query.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Enter a question about your documents.") }
            return
        }

        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            searchRepository.askQuestion(query).collect { result ->
                when (result) {
                    SearchResult.Loading -> {
                        _uiState.update {
                            it.copy(
                                isSearching = true,
                                errorMessage = null,
                                answer = null
                            )
                        }
                    }
                    is SearchResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isSearching = result.answer.isPartial,
                                answer = result.answer,
                                errorMessage = null,
                                recentQueries = (listOf(query) + it.recentQueries)
                                    .distinct()
                                    .take(8)
                            )
                        }
                    }
                    is SearchResult.Error -> {
                        AppLogger.w("HomeViewModel", result.message)
                        _uiState.update {
                            it.copy(
                                isSearching = false,
                                errorMessage = result.message
                            )
                        }
                    }
                }
            }
        }
    }

    fun clearAnswer() {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                answer = null,
                isSearching = false,
                errorMessage = null,
                searchQuery = ""
            )
        }
    }

    fun useRecentQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        onSearchTriggered()
    }

    companion object {
        fun factory(
            searchRepository: SearchRepository,
            documentRepository: DocumentRepository,
            appContext: android.content.Context
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HomeViewModel(
                    searchRepository = searchRepository,
                    documentRepository = documentRepository,
                    indexingActive = WorkManagerHelper.observeIndexingActive(appContext)
                ) as T
            }
        }
    }
}
