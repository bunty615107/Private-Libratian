package com.privatelibrarian.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.privatelibrarian.app.BuildConfig
import com.privatelibrarian.app.data.embedding.EmbeddingService
import com.privatelibrarian.app.data.indexing.WorkManagerHelper
import com.privatelibrarian.app.data.llm.LlmService
import com.privatelibrarian.app.data.preferences.UserPreferences
import com.privatelibrarian.app.data.repository.DocumentRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val libraryRoots: List<String> = emptyList(),
    val themeMode: UserPreferences.ThemeMode = UserPreferences.ThemeMode.SYSTEM,
    val topK: Int = UserPreferences.DEFAULT_TOP_K,
    val lastIndexRunAt: Long? = null,
    val stats: DocumentRepository.LibraryStats = DocumentRepository.LibraryStats(0, 0, 0),
    val embeddingBackend: String = "—",
    val llmBackend: String = "—",
    val appVersion: String = BuildConfig.VERSION_NAME,
    val message: String? = null,
    val isBusy: Boolean = false
)

class SettingsViewModel(
    private val preferences: UserPreferences,
    private val documentRepository: DocumentRepository,
    private val embeddingService: EmbeddingService,
    private val llmService: LlmService,
    private val appContext: android.content.Context
) : ViewModel() {

    private val message = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    private val busy = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val stats = kotlinx.coroutines.flow.MutableStateFlow(
        DocumentRepository.LibraryStats(0, 0, 0)
    )
    private val backends = kotlinx.coroutines.flow.MutableStateFlow(
        embeddingService.activeBackend.name to llmService.activeBackend.name
    )

    val uiState: StateFlow<SettingsUiState> = combine(
        preferences.libraryRoots,
        preferences.darkThemeMode,
        preferences.topK,
        preferences.lastIndexRunAt,
        combine(stats, backends, message, busy) { s, b, m, bu ->
            Quad(s, b, m, bu)
        }
    ) { roots, theme, topK, lastRun, quad ->
        SettingsUiState(
            libraryRoots = roots.toList().sorted(),
            themeMode = runCatching {
                UserPreferences.ThemeMode.valueOf(theme)
            }.getOrDefault(UserPreferences.ThemeMode.SYSTEM),
            topK = topK,
            lastIndexRunAt = lastRun,
            stats = quad.a,
            embeddingBackend = quad.b.first,
            llmBackend = quad.b.second,
            message = quad.c,
            isBusy = quad.d
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    init {
        refreshStats()
    }

    fun refreshStats() {
        viewModelScope.launch {
            stats.value = documentRepository.libraryStats()
            backends.value =
                embeddingService.activeBackend.name to llmService.activeBackend.name
        }
    }

    fun addRoot(path: String) {
        viewModelScope.launch {
            preferences.addLibraryRoot(path.trim())
            message.value = "Library folder added"
            WorkManagerHelper.enqueueImmediateScan(appContext, path)
        }
    }

    fun removeRoot(path: String) {
        viewModelScope.launch {
            preferences.removeLibraryRoot(path)
            message.value = "Library folder removed"
        }
    }

    fun setTheme(mode: UserPreferences.ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setTopK(value: Int) {
        viewModelScope.launch { preferences.setTopK(value) }
    }

    fun runIndexingNow() {
        WorkManagerHelper.enqueueImmediateScan(appContext)
        message.value = "Background indexing enqueued"
    }

    fun clearLibrary() {
        viewModelScope.launch {
            busy.value = true
            runCatching { documentRepository.clearLibrary() }
                .onSuccess {
                    message.value = "Library cleared"
                    refreshStats()
                }
                .onFailure { message.value = it.message ?: "Failed to clear library" }
            busy.value = false
        }
    }

    fun clearMessage() {
        message.value = null
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    companion object {
        fun factory(
            preferences: UserPreferences,
            documentRepository: DocumentRepository,
            embeddingService: EmbeddingService,
            llmService: LlmService,
            appContext: android.content.Context
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(
                    preferences,
                    documentRepository,
                    embeddingService,
                    llmService,
                    appContext.applicationContext
                ) as T
            }
        }
    }
}
