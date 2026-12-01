package com.privatelibrarian.app.ui.documents

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.privatelibrarian.app.domain.model.Document
import com.privatelibrarian.app.ui.components.DocumentRow
import com.privatelibrarian.app.ui.components.EmptyState
import com.privatelibrarian.app.ui.components.IndexingStatusCard
import com.privatelibrarian.app.ui.components.StatusBanner
import java.io.File

@Composable
fun DocumentsScreen(viewModel: DocumentsViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<Document?>(null) }
    var showPermissionHelp by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result.values.any { it }
        if (granted) {
            viewModel.triggerFullScan()
        } else {
            showPermissionHelp = true
        }
    }

    val openDocumentTree = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            // Persist read permission for the tree
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            // Best-effort: if the tree maps to a filesystem path under primary storage
            val path = uri.path
            if (path != null && path.contains(":")) {
                val relative = path.substringAfter(":")
                val root = File(Environment.getExternalStorageDirectory(), relative)
                if (root.exists()) {
                    viewModel.importPath(root.absolutePath, persistRoot = true)
                    return@rememberLauncherForActivityResult
                }
            }
            // Fall back to app-private sample + docs directory if SAF path not resolvable
            val docsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            docsDir?.let { viewModel.importPath(it.absolutePath, persistRoot = true) }
        }
    }

    LaunchedEffect(uiState.message) {
        // auto-clear handled via snackbar-like banner + clear button
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Library",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Documents indexed entirely on this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            IndexingStatusCard(status = uiState.indexingStatus)
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    if (hasStorageAccess(context)) {
                        openDocumentTree.launch(null)
                    } else {
                        requestStorageAccess(permissionLauncher)
                    }
                }) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add folder")
                }
                FilledTonalButton(onClick = {
                    if (hasStorageAccess(context)) {
                        viewModel.triggerFullScan()
                    } else {
                        requestStorageAccess(permissionLauncher)
                    }
                }) {
                    Icon(Icons.Outlined.Sync, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scan now")
                }
            }
        }

        // Import bundled sample for first-run / demos
        item {
            FilledTonalButton(
                onClick = {
                    val sample = copySampleIfNeeded(context)
                    viewModel.importPath(sample.absolutePath)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Import sample note")
            }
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

        if (showPermissionHelp) {
            item {
                StatusBanner(
                    message = "Storage permission is needed to index your files. You can also use the folder picker.",
                    isError = true
                )
                TextButton(onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                }) { Text("Open app settings") }
            }
        }

        item {
            OutlinedTextField(
                value = uiState.filter,
                onValueChange = viewModel::onFilterChanged,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Filter documents") },
                singleLine = true,
                shape = MaterialTheme.shapes.large
            )
        }

        if (uiState.documents.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Outlined.Inventory2,
                    title = "No documents yet",
                    subtitle = "Add a folder or import the sample note to start building your private library."
                )
            }
        } else {
            items(uiState.documents, key = { it.id }) { doc ->
                DocumentRow(
                    document = doc,
                    trailing = {
                        Row {
                            IconButton(onClick = { viewModel.reindexDocument(doc) }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Re-index")
                            }
                            IconButton(onClick = { pendingDelete = doc }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }

    pendingDelete?.let { doc ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove document?") },
            text = {
                Text("“${doc.title}” will be removed from the private index. The original file on disk is not deleted.")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteDocument(doc.id)
                    pendingDelete = null
                }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

private fun hasStorageAccess(context: android.content.Context): Boolean {
    // On API 30+ we primarily use the Storage Access Framework (no all-files access required).
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        return true
    }
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_EXTERNAL_STORAGE
    ) == PackageManager.PERMISSION_GRANTED
}

private fun requestStorageAccess(
    launcher: androidx.activity.result.ActivityResultLauncher<Array<String>>
) {
    val permissions = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
            add(Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }.toTypedArray()
    launcher.launch(permissions)
}

private fun copySampleIfNeeded(context: android.content.Context): File {
    val dir = context.filesDir.resolve("samples").apply { mkdirs() }
    val out = File(dir, "sample_note.md")
    if (!out.exists()) {
        val assetText = runCatching {
            context.assets.open("sample_note.md").bufferedReader().use { it.readText() }
        }.getOrElse {
            """
            # Private Librarian Sample Note

            Welcome to your offline document assistant.

            ## Key ideas
            - All indexing happens on-device.
            - Semantic search finds relevant passages.
            - Gemma can answer using only local context.

            Try asking: "What are the key ideas in the sample note?"
            """.trimIndent()
        }
        out.writeText(assetText)
    }
    return out
}
