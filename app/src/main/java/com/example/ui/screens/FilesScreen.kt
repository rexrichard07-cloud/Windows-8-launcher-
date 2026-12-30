package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SystemActionsHelper
import com.example.ui.components.MetroApplicationBar
import com.example.ui.components.MetroBarAction
import com.example.ui.components.MetroEmptyState
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.MetroSectionHeading
import com.example.ui.theme.BrandFilesAmber
import com.example.ui.theme.LocalMetroExtras
import java.io.File

private data class SafDocItem(
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isDirectory: Boolean,
)

@Composable
fun FilesScreen(
    savedTreeUri: String,
    hubColor: Color = BrandFilesAmber,
    showHiddenFiles: Boolean = false,
    showBatteryPercent: Boolean = false,
    onOpenHubSettings: () -> Unit = {},
    onSaveTreeUri: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current

    var selectedTab by remember { mutableIntStateOf(0) }
    val rootWorkspace = remember { SystemActionsHelper.getAppWorkspaceDir(context) }
    var currentDir by remember { mutableStateOf(rootWorkspace) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    var showNewFileDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var viewingFile by remember { mutableStateOf<File?>(null) }

    var safItems by remember { mutableStateOf<List<SafDocItem>>(emptyList()) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            onSaveTreeUri(uri.toString())
            selectedTab = 1
        }
    }

    LaunchedEffect(savedTreeUri) {
        if (savedTreeUri.isNotBlank()) {
            val treeUri = Uri.parse(savedTreeUri)
            val result = mutableListOf<SafDocItem>()
            runCatching {
                val docId = DocumentsContract.getTreeDocumentId(treeUri)
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
                context.contentResolver.query(
                    childrenUri,
                    arrayOf(
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE,
                        DocumentsContract.Document.COLUMN_SIZE,
                    ),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getString(0) ?: continue
                        val name = cursor.getString(1) ?: "Unnamed"
                        val mime = cursor.getString(2) ?: "application/octet-stream"
                        val size = if (cursor.isNull(3)) 0L else cursor.getLong(3)
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                        result.add(
                            SafDocItem(
                                uri = docUri,
                                name = name,
                                mimeType = mime,
                                sizeBytes = size,
                                isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR,
                            ),
                        )
                    }
                }
            }
            safItems = result.sortedWith(compareByDescending<SafDocItem> { it.isDirectory }.thenBy { it.name.lowercase() })
        }
    }

    val localFiles = remember(currentDir, refreshTrigger, showHiddenFiles) {
        (currentDir.listFiles()?.toList() ?: emptyList())
            .filter { showHiddenFiles || !it.name.startsWith(".") }
            .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    val storageStats = remember { SystemActionsHelper.readStorageStats() }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "files",
            tabs = listOf("workspace", "device", "storage"),
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            onBack = {
                if (selectedTab == 0 && currentDir != rootWorkspace) {
                    currentDir = currentDir.parentFile ?: rootWorkspace
                } else {
                    onBack()
                }
            },
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> {
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (currentDir != rootWorkspace) {
                                Box(
                                    modifier = Modifier.size(48.dp).clickable {
                                        currentDir = currentDir.parentFile ?: rootWorkspace
                                    }.semantics { contentDescription = "Parent folder" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = cs.onBackground)
                                }
                            }
                            Text(
                                text = currentDir.relativeToOrNull(rootWorkspace)?.path?.ifBlank { "metro_files/" } ?: "metro_files/",
                                style = MaterialTheme.typography.titleSmall,
                                color = BrandFilesAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (localFiles.isEmpty()) {
                            MetroEmptyState(
                                icon = Icons.Default.FolderOpen,
                                title = "Empty folder",
                                subtitle = "Create a note or folder using the app bar below.",
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 16.dp),
                            ) {
                                items(localFiles, key = { it.absolutePath }) { file ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (file.isDirectory) {
                                                    currentDir = file
                                                } else {
                                                    viewingFile = file
                                                }
                                            }
                                            .padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier.size(44.dp).background(if (file.isDirectory) BrandFilesAmber else cs.surfaceVariant),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = if (file.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                                                contentDescription = null,
                                                tint = if (file.isDirectory) Color.Black else cs.onBackground,
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(file.name, style = MaterialTheme.typography.titleMedium, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                if (file.isDirectory) "${file.listFiles()?.size ?: 0} items" else SystemActionsHelper.formatBytes(file.length()),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = extras.subtleText,
                                            )
                                        }
                                        if (!file.isDirectory) {
                                            Box(
                                                modifier = Modifier.size(48.dp).clickable {
                                                    val text = runCatching { file.readText() }.getOrDefault("")
                                                    SystemActionsHelper.shareText(context, file.name, text)
                                                }.semantics { contentDescription = "Share ${file.name}" },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(Icons.Default.Share, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                        Box(
                                            modifier = Modifier.size(48.dp).clickable {
                                                runCatching { file.deleteRecursively() }
                                                refreshTrigger++
                                            }.semantics { contentDescription = "Delete ${file.name}" },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = extras.subtleText, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    HorizontalDivider(color = extras.borderColor)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
                        MetroPrimaryButton(
                            text = if (savedTreeUri.isBlank()) "link device folder" else "change linked folder",
                            onClick = { folderPickerLauncher.launch(null) },
                            accentColor = BrandFilesAmber,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        )
                        if (savedTreeUri.isBlank()) {
                            MetroEmptyState(
                                icon = Icons.Default.FolderOpen,
                                title = "No folder linked",
                                subtitle = "Link Downloads, Documents, or any folder safely using Android's zero-permission folder picker.",
                            )
                        } else if (safItems.isEmpty()) {
                            MetroEmptyState(
                                icon = Icons.Default.Folder,
                                title = "No items in folder",
                                subtitle = "The linked folder appears empty or permission expired.",
                            )
                        } else {
                            LazyColumn {
                                items(safItems, key = { it.uri.toString() }) { doc ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (!doc.isDirectory) {
                                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                                        setDataAndType(doc.uri, doc.mimeType)
                                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                    runCatching { context.startActivity(intent) }
                                                }
                                            }
                                            .padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier.size(44.dp).background(if (doc.isDirectory) BrandFilesAmber else cs.surfaceVariant),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = if (doc.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                                                contentDescription = null,
                                                tint = if (doc.isDirectory) Color.Black else cs.onBackground,
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(doc.name, style = MaterialTheme.typography.titleMedium, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                if (doc.isDirectory) "Folder" else "${SystemActionsHelper.formatBytes(doc.sizeBytes)} · ${doc.mimeType.substringAfter("/")}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = extras.subtleText,
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = extras.borderColor)
                                }
                            }
                        }
                    }
                }

                2 -> {
                    val ratio = (storageStats.usedBytes.toFloat() / storageStats.totalBytes.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MetroSectionHeading("Internal storage")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Storage, contentDescription = null, tint = BrandFilesAmber, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "${SystemActionsHelper.formatBytes(storageStats.usedBytes)} used",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = cs.onBackground,
                                )
                                Text(
                                    "${SystemActionsHelper.formatBytes(storageStats.freeBytes)} free of ${SystemActionsHelper.formatBytes(storageStats.totalBytes)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = extras.subtleText,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(18.dp)
                                .background(cs.surfaceVariant)
                                .border(1.dp, extras.borderColor),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(ratio)
                                    .height(18.dp)
                                    .background(BrandFilesAmber),
                            )
                        }
                        Text(
                            text = "${(ratio * 100).toInt()}% utilized",
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.onBackground,
                        )
                    }
                }
            }
        }

        MetroApplicationBar(
            primaryActions = listOf(
                MetroBarAction("new note", Icons.Default.Add) { showNewFileDialog = true },
                MetroBarAction("folder", Icons.Default.CreateNewFolder) { showNewFolderDialog = true },
            ),
        )
    }

    if (showNewFileDialog) {
        var name by remember { mutableStateOf("Note_${System.currentTimeMillis() % 10000}.txt") }
        var content by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            containerColor = cs.surfaceVariant,
            title = { Text("new text file", color = cs.onBackground) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("File name") }, singleLine = true)
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Content") }, minLines = 4)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val safeName = name.trim().replace('/', '_').ifBlank { "note.txt" }
                    runCatching { File(currentDir, safeName).writeText(content) }
                    refreshTrigger++
                    showNewFileDialog = false
                }) { Text("SAVE", color = BrandFilesAmber) }
            },
            dismissButton = { TextButton(onClick = { showNewFileDialog = false }) { Text("CANCEL", color = cs.onBackground) } },
        )
    }

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = cs.surfaceVariant,
            title = { Text("new folder", color = cs.onBackground) },
            text = {
                OutlinedTextField(value = folderName, onValueChange = { folderName = it }, label = { Text("Folder name") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    val safe = folderName.trim().replace('/', '_')
                    if (safe.isNotBlank()) {
                        runCatching { File(currentDir, safe).mkdirs() }
                        refreshTrigger++
                    }
                    showNewFolderDialog = false
                }) { Text("CREATE", color = BrandFilesAmber) }
            },
            dismissButton = { TextButton(onClick = { showNewFolderDialog = false }) { Text("CANCEL", color = cs.onBackground) } },
        )
    }

    viewingFile?.let { file ->
        var text by remember(file) { mutableStateOf(runCatching { file.readText() }.getOrDefault("")) }
        AlertDialog(
            onDismissRequest = { viewingFile = null },
            containerColor = cs.surfaceVariant,
            title = { Text(file.name, color = cs.onBackground) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    minLines = 6,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    runCatching { file.writeText(text) }
                    refreshTrigger++
                    viewingFile = null
                }) { Text("SAVE", color = BrandFilesAmber) }
            },
            dismissButton = { TextButton(onClick = { viewingFile = null }) { Text("CLOSE", color = cs.onBackground) } },
        )
    }
}
