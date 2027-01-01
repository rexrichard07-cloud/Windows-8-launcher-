package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Environment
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
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.SystemActionsHelper
import com.example.ui.components.MetroApplicationBar
import com.example.ui.components.MetroBarAction
import com.example.ui.components.MetroEmptyState
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.theme.BrandFilesAmber
import com.example.ui.theme.LocalMetroExtras
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class SafDocItem(
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isDirectory: Boolean,
)

private enum class FileSortMode(val label: String) {
    NAME("Name"),
    SIZE("Size"),
    DATE("Date");
    fun next(): FileSortMode = entries[(ordinal + 1) % entries.size]
}

@Composable
fun FilesScreen(
    savedTreeUri: String,
    hubColor: Color = BrandFilesAmber,
    showHiddenFiles: Boolean = false,
    showBatteryPercent: Boolean = false,
    onOpenAudioUri: (Uri) -> Unit = {},
    onOpenVideoUrl: (String) -> Unit = {},
    onOpenHubSettings: () -> Unit = {},
    onSaveTreeUri: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0: workspace, 1: device folder (SAF), 2: storage
    val rootWorkspace = remember { SystemActionsHelper.getAppWorkspaceDir(context) }
    var currentDir by remember { mutableStateOf(rootWorkspace) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(FileSortMode.NAME) }
    var clipboardFile by remember { mutableStateOf<Pair<File, Boolean>?>(null) } // (file, isMove)

    var showNewFileDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var renamingFile by remember { mutableStateOf<File?>(null) }
    var deletingFile by remember { mutableStateOf<File?>(null) }
    var viewingFile by remember { mutableStateOf<File?>(null) }
    var viewingImageUri by remember { mutableStateOf<Uri?>(null) }
    var safItems by remember { mutableStateOf<List<SafDocItem>>(emptyList()) }
    val fmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()) }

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
            safItems = runCatching {
                val treeUri = Uri.parse(savedTreeUri)
                val docId = DocumentsContract.getTreeDocumentId(treeUri)
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
                val list = mutableListOf<SafDocItem>()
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
                )?.use { c ->
                    while (c.moveToNext()) {
                        val id = c.getString(0) ?: continue
                        val name = c.getString(1) ?: "Unnamed"
                        val mime = c.getString(2) ?: ""
                        val size = c.getLong(3)
                        val itemUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                        list.add(
                            SafDocItem(
                                uri = itemUri,
                                name = name,
                                mimeType = mime,
                                sizeBytes = size,
                                isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR,
                            ),
                        )
                    }
                }
                list.sortedWith(compareByDescending<SafDocItem> { it.isDirectory }.thenBy { it.name.lowercase() })
            }.getOrDefault(emptyList())
        }
    }

    val files = remember(currentDir, refreshTrigger, showHiddenFiles, searchQuery, sortMode) {
        val raw = currentDir.listFiles().orEmpty()
            .filter { showHiddenFiles || !it.name.startsWith(".") }
            .filter { searchQuery.isBlank() || it.name.contains(searchQuery, true) }
        val sorted = when (sortMode) {
            FileSortMode.NAME -> raw.sortedBy { it.name.lowercase() }
            FileSortMode.SIZE -> raw.sortedByDescending { it.length() }
            FileSortMode.DATE -> raw.sortedByDescending { it.lastModified() }
        }
        sorted.sortedByDescending { it.isDirectory }
    }

    val storage = remember(refreshTrigger) { SystemActionsHelper.readStorageStats() }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "files",
            tabs = listOf("workspace", "device folder", "storage"),
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            onBack = onBack,
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search files") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("files_search"),
                            )
                            IconButton(onClick = { sortMode = sortMode.next() }) {
                                Icon(Icons.Default.Sort, contentDescription = "Sort: ${sortMode.label}", tint = hubColor)
                            }
                        }

                        if (currentDir != rootWorkspace || clipboardFile != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(cs.surfaceVariant)
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (currentDir != rootWorkspace) {
                                        IconButton(onClick = { currentDir = currentDir.parentFile ?: rootWorkspace }) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Up folder", tint = hubColor)
                                        }
                                    }
                                    Text(
                                        "${currentDir.name} · Sort: ${sortMode.label}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.onBackground,
                                    )
                                }
                                clipboardFile?.let { (src, isMove) ->
                                    TextButton(
                                        onClick = {
                                            val dest = File(currentDir, src.name)
                                            if (src.absolutePath != dest.absolutePath) {
                                                runCatching {
                                                    if (isMove) src.renameTo(dest) else src.copyRecursively(dest, overwrite = true)
                                                }
                                                clipboardFile = null
                                                refreshTrigger++
                                            }
                                        },
                                    ) {
                                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isMove) "MOVE HERE" else "PASTE", color = hubColor)
                                    }
                                }
                            }
                        }

                        if (files.isEmpty()) {
                            MetroEmptyState(
                                icon = Icons.Default.Folder,
                                title = "Empty folder",
                                subtitle = "Create a note or folder using the bottom bar, or browse Downloads via Device Folder.",
                            )
                        } else {
                            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                items(files, key = { it.absolutePath }) { f ->
                                    val ext = f.extension.lowercase()
                                    val icon = when {
                                        f.isDirectory -> Icons.Default.Folder
                                        ext in setOf("jpg", "jpeg", "png", "webp", "gif") -> Icons.Default.Image
                                        ext in setOf("mp3", "wav", "m4a", "flac", "ogg") -> Icons.Default.AudioFile
                                        ext in setOf("mp4", "mkv", "webm", "avi", "mov") -> Icons.Default.VideoFile
                                        else -> Icons.Default.Description
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                when {
                                                    f.isDirectory -> currentDir = f
                                                    ext in setOf("jpg", "jpeg", "png", "webp", "gif") -> viewingImageUri = Uri.fromFile(f)
                                                    ext in setOf("mp3", "wav", "m4a", "flac", "ogg") -> onOpenAudioUri(Uri.fromFile(f))
                                                    ext in setOf("mp4", "mkv", "webm", "avi", "mov") -> onOpenVideoUrl(Uri.fromFile(f).toString())
                                                    else -> viewingFile = f
                                                }
                                            }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(icon, contentDescription = null, tint = if (f.isDirectory) hubColor else cs.onBackground, modifier = Modifier.size(26.dp))
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(f.name, style = MaterialTheme.typography.titleMedium, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${if (f.isDirectory) "Folder" else SystemActionsHelper.formatBytes(f.length())} · ${fmt.format(Date(f.lastModified()))}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = extras.subtleText,
                                            )
                                        }
                                        IconButton(onClick = { clipboardFile = f to false }) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = extras.subtleText, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { clipboardFile = f to true }) {
                                            Icon(Icons.Default.DriveFileMove, contentDescription = "Move", tint = extras.subtleText, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { renamingFile = f }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Rename", tint = extras.subtleText, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { deletingFile = f }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = cs.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    HorizontalDivider(color = extras.borderColor)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetroPrimaryButton(
                            text = if (savedTreeUri.isBlank()) "Link Downloads / Device Folder" else "Change Linked Folder",
                            icon = Icons.Default.FolderOpen,
                            onClick = { folderPickerLauncher.launch(null) },
                            modifier = Modifier.testTag("files_link_folder"),
                        )
                        if (safItems.isEmpty()) {
                            MetroEmptyState(
                                icon = Icons.Default.FolderOpen,
                                title = "No folder linked",
                                subtitle = "Use Android's secure Storage Access Framework to browse Downloads or any folder on your phone.",
                            )
                        } else {
                            LazyColumn(modifier = Modifier.weight(1f)) {
                                items(safItems, key = { it.uri.toString() }) { doc ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                when {
                                                    doc.mimeType.startsWith("image/") -> viewingImageUri = doc.uri
                                                    doc.mimeType.startsWith("audio/") -> onOpenAudioUri(doc.uri)
                                                    doc.mimeType.startsWith("video/") -> onOpenVideoUrl(doc.uri.toString())
                                                    else -> runCatching {
                                                        val i = Intent(Intent.ACTION_VIEW, doc.uri).apply {
                                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                        }
                                                        context.startActivity(i)
                                                    }
                                                }
                                            }
                                            .padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            when {
                                                doc.isDirectory -> Icons.Default.Folder
                                                doc.mimeType.startsWith("image/") -> Icons.Default.Image
                                                doc.mimeType.startsWith("audio/") -> Icons.Default.AudioFile
                                                doc.mimeType.startsWith("video/") -> Icons.Default.VideoFile
                                                else -> Icons.Default.Description
                                            },
                                            contentDescription = null,
                                            tint = if (doc.isDirectory) hubColor else cs.onBackground,
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(doc.name, style = MaterialTheme.typography.titleMedium, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(if (doc.isDirectory) "Folder" else SystemActionsHelper.formatBytes(doc.sizeBytes), style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                                        }
                                    }
                                    HorizontalDivider(color = extras.borderColor)
                                }
                            }
                        }
                    }
                }

                else -> {
                    val ratio = (storage.usedBytes.toFloat() / storage.totalBytes.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.Storage, contentDescription = null, tint = hubColor, modifier = Modifier.size(32.dp))
                            Text("Internal Storage", style = MaterialTheme.typography.headlineSmall, color = cs.onBackground)
                        }
                        LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth().height(10.dp), color = hubColor)
                        Text(
                            "${SystemActionsHelper.formatBytes(storage.usedBytes)} used of ${SystemActionsHelper.formatBytes(storage.totalBytes)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onBackground,
                        )
                        Text(
                            "Available: ${SystemActionsHelper.formatBytes(storage.freeBytes)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extras.subtleText,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        MetroPrimaryButton(
                            text = "Open Downloads via Android",
                            icon = Icons.Default.FolderOpen,
                            onClick = {
                                val dlUri = Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADownload")
                                folderPickerLauncher.launch(dlUri)
                            },
                        )
                    }
                }
            }
        }

        MetroApplicationBar(
            primaryActions = listOf(
                MetroBarAction("note", Icons.Default.Add) { showNewFileDialog = true },
                MetroBarAction("folder", Icons.Default.CreateNewFolder) { showNewFolderDialog = true },
                MetroBarAction("open", Icons.Default.FolderOpen) { folderPickerLauncher.launch(null) },
            ),
        )
    }

    if (showNewFileDialog) {
        var name by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            containerColor = cs.surfaceVariant,
            title = { Text("New text note", color = cs.onBackground) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Filename") }, singleLine = true)
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Content") }, minLines = 3)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val safe = name.trim().replace('/', '_').let { if (it.contains('.')) it else "$it.txt" }
                        runCatching { File(currentDir, safe).writeText(content) }
                        refreshTrigger++
                        showNewFileDialog = false
                    },
                ) { Text("CREATE", color = hubColor) }
            },
            dismissButton = { TextButton(onClick = { showNewFileDialog = false }) { Text("CANCEL") } },
        )
    }

    if (showNewFolderDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = cs.surfaceVariant,
            title = { Text("New folder", color = cs.onBackground) },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Folder name") }, singleLine = true) },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        runCatching { File(currentDir, name.trim().replace('/', '_')).mkdirs() }
                        refreshTrigger++
                        showNewFolderDialog = false
                    },
                ) { Text("CREATE", color = hubColor) }
            },
            dismissButton = { TextButton(onClick = { showNewFolderDialog = false }) { Text("CANCEL") } },
        )
    }

    renamingFile?.let { target ->
        var newName by remember { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renamingFile = null },
            containerColor = cs.surfaceVariant,
            title = { Text("Rename", color = cs.onBackground) },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true) },
            confirmButton = {
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        runCatching { target.renameTo(File(target.parentFile, newName.trim().replace('/', '_'))) }
                        refreshTrigger++
                        renamingFile = null
                    },
                ) { Text("RENAME", color = hubColor) }
            },
            dismissButton = { TextButton(onClick = { renamingFile = null }) { Text("CANCEL") } },
        )
    }

    deletingFile?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingFile = null },
            containerColor = cs.surfaceVariant,
            title = { Text("Delete \"${target.name}\"?", color = cs.onBackground) },
            text = { Text("This action cannot be undone.", color = extras.subtleText) },
            confirmButton = {
                TextButton(
                    onClick = {
                        runCatching { target.deleteRecursively() }
                        refreshTrigger++
                        deletingFile = null
                    },
                ) { Text("DELETE", color = cs.error) }
            },
            dismissButton = { TextButton(onClick = { deletingFile = null }) { Text("CANCEL") } },
        )
    }

    viewingFile?.let { target ->
        val text = remember(target) { runCatching { target.readText().take(8000) }.getOrDefault("Unable to preview file.") }
        AlertDialog(
            onDismissRequest = { viewingFile = null },
            containerColor = cs.surfaceVariant,
            title = { Text(target.name, color = cs.onBackground) },
            text = { Text(text, style = MaterialTheme.typography.bodySmall, color = cs.onBackground) },
            confirmButton = {
                TextButton(onClick = { SystemActionsHelper.shareText(context, target.name, text) }) {
                    Text("SHARE", color = hubColor)
                }
            },
            dismissButton = { TextButton(onClick = { viewingFile = null }) { Text("CLOSE") } },
        )
    }

    viewingImageUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { viewingImageUri = null },
            containerColor = Color.Black,
            title = { Text("Image preview", color = Color.White) },
            text = {
                AsyncImage(
                    model = uri,
                    contentDescription = "Image preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(320.dp),
                )
            },
            confirmButton = { TextButton(onClick = { viewingImageUri = null }) { Text("CLOSE", color = hubColor) } },
        )
    }
}
