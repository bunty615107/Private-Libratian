package com.privatelibrarian.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PhonelinkSetup
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.privatelibrarian.app.data.preferences.UserPreferences
import com.privatelibrarian.app.ui.components.SectionCard
import com.privatelibrarian.app.ui.components.StatChip
import com.privatelibrarian.app.ui.components.StatusBanner
import com.privatelibrarian.app.ui.components.formatTimestamp

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Privacy defaults stay on. Tune retrieval and appearance here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (uiState.isBusy) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        uiState.message?.let { msg ->
            item {
                StatusBanner(message = msg)
                TextButton(onClick = viewModel::clearMessage) { Text("Dismiss") }
            }
        }

        item {
            SectionCard(title = "Privacy") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("100% on-device", fontWeight = FontWeight.SemiBold)
                        Text(
                            "No cloud sync, analytics, or network calls for AI. Your documents never leave this phone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            SectionCard(title = "Library roots") {
                if (uiState.libraryRoots.isEmpty()) {
                    Text(
                        "No folders configured yet. Add one from the Library tab.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    uiState.libraryRoots.forEach { root ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                root,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            IconButton(onClick = { viewModel.removeRoot(root) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove")
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = viewModel::runIndexingNow, modifier = Modifier.fillMaxWidth()) {
                    Text("Run indexing now")
                }
            }
        }

        item {
            SectionCard(title = "Retrieval") {
                Text("Results to retrieve: ${uiState.topK}")
                Slider(
                    value = uiState.topK.toFloat(),
                    onValueChange = { viewModel.setTopK(it.toInt()) },
                    valueRange = 1f..10f,
                    steps = 8
                )
                Text(
                    "Higher values give the model more context but use more memory.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SectionCard(title = "Appearance") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeChip(
                        selected = uiState.themeMode == UserPreferences.ThemeMode.SYSTEM,
                        label = "System",
                        icon = Icons.Outlined.PhonelinkSetup,
                        onClick = { viewModel.setTheme(UserPreferences.ThemeMode.SYSTEM) }
                    )
                    ThemeChip(
                        selected = uiState.themeMode == UserPreferences.ThemeMode.LIGHT,
                        label = "Light",
                        icon = Icons.Outlined.LightMode,
                        onClick = { viewModel.setTheme(UserPreferences.ThemeMode.LIGHT) }
                    )
                    ThemeChip(
                        selected = uiState.themeMode == UserPreferences.ThemeMode.DARK,
                        label = "Dark",
                        icon = Icons.Outlined.DarkMode,
                        onClick = { viewModel.setTheme(UserPreferences.ThemeMode.DARK) }
                    )
                }
            }
        }

        item {
            SectionCard(title = "Index statistics") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatChip("Docs", uiState.stats.documents.toString())
                    StatChip("Chunks", uiState.stats.snippets.toString())
                    StatChip("Vectors", uiState.stats.embeddings.toString())
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "Last run: ${formatTimestamp(uiState.lastIndexRunAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Embedder: ${uiState.embeddingBackend}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "LLM: ${uiState.llmBackend}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = viewModel::refreshStats) { Text("Refresh stats") }
            }
        }

        item {
            SectionCard(title = "Danger zone") {
                Text(
                    "Clear removes all indexed metadata, chunks, and vectors. Original files on disk are kept.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { confirmClear = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clear local library")
                }
            }
        }

        item {
            SectionCard(title = "About") {
                Text("Private Librarian ${uiState.appVersion}")
                Text(
                    "Offline-first document AI for Android.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear entire library?") },
            text = { Text("This cannot be undone. You will need to re-index your documents.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    viewModel.clearLibrary()
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ThemeChip(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = {
            Icon(icon, contentDescription = null)
        }
    )
}
