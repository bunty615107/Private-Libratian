package com.privatelibrarian.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "private_librarian_prefs"
)

/**
 * Typed access to user/settings preferences via DataStore.
 */
class UserPreferences(private val context: Context) {

    val libraryRoots: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.LIBRARY_ROOTS] ?: emptySet()
    }

    val onboardingComplete: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_COMPLETE] ?: false
    }

    val darkThemeMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
    }

    val lastIndexRunAt: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_INDEX_RUN]
    }

    val topK: Flow<Int> = context.dataStore.data.map { prefs ->
        (prefs[Keys.TOP_K] ?: DEFAULT_TOP_K.toString()).toIntOrNull() ?: DEFAULT_TOP_K
    }

    suspend fun getLibraryRoots(): Set<String> = libraryRoots.first()

    suspend fun addLibraryRoot(path: String) {
        if (path.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.LIBRARY_ROOTS] ?: emptySet()
            prefs[Keys.LIBRARY_ROOTS] = current + path
        }
    }

    suspend fun removeLibraryRoot(path: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.LIBRARY_ROOTS] ?: emptySet()
            prefs[Keys.LIBRARY_ROOTS] = current - path
        }
    }

    suspend fun setLibraryRoots(paths: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LIBRARY_ROOTS] = paths
        }
    }

    suspend fun setOnboardingComplete(complete: Boolean = true) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETE] = complete
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setLastIndexRunAt(timestamp: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_INDEX_RUN] = timestamp
        }
    }

    suspend fun setTopK(value: Int) {
        val clamped = value.coerceIn(1, 20)
        context.dataStore.edit { prefs ->
            prefs[Keys.TOP_K] = clamped.toString()
        }
    }

    enum class ThemeMode { SYSTEM, LIGHT, DARK }

    private object Keys {
        val LIBRARY_ROOTS = stringSetPreferencesKey("library_roots")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_INDEX_RUN = longPreferencesKey("last_index_run")
        val TOP_K = stringPreferencesKey("top_k")
    }

    companion object {
        const val DEFAULT_TOP_K = 5
    }
}
