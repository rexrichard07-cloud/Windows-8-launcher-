package com.example.ui.screens

import android.app.Activity
import android.app.WallpaperManager
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DevicePhotoItem
import com.example.data.MediaLibraryLoader
import com.example.data.SystemActionsHelper
import com.example.ui.components.MetroEmptyState
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.contentColorFor
import com.example.ui.theme.LocalMetroExtras
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PhotosScreen(
    hubColor: Color,
    showBatteryPercent: Boolean = false,
    onPhotosLoaded: (List<DevicePhotoItem>) -> Unit = {},
    onSetStartWallpaper: (Uri) -> Unit = {},
    onOpenHubSettings: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val scope = rememberCoroutineScope()

    var hasPermission by remember { mutableStateOf(MediaLibraryLoader.hasImagesPermission(context)) }
    var photos by remember { mutableStateOf<List<DevicePhotoItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0=all, 1=albums
    var selectedFolder by remember { mutableStateOf("All") }
    var viewerPhoto by remember { mutableStateOf<DevicePhotoItem?>(null) }
    var pickedOnlyUri by remember { mutableStateOf<Uri?>(null) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf<DevicePhotoItem?>(null) }

    fun scanPhotos() {
        scope.launch {
            isLoading = true
            val loaded = MediaLibraryLoader.loadAllPhotos(context, limit = 300)
            photos = loaded
            onPhotosLoaded(loaded)
            isLoading = false
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted || MediaLibraryLoader.hasImagesPermission(context)
        if (hasPermission) scanPhotos()
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            pickedOnlyUri = uri
            viewerPhoto = DevicePhotoItem(
                id = -1L,
                title = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected photo",
                folder = "Picked",
                sizeBytes = 0L,
                width = 0,
                height = 0,
                dateModifiedSec = System.currentTimeMillis() / 1000L,
                contentUri = uri,
            )
        }
    }

    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            viewerPhoto = null
            pickedOnlyUri = null
            statusNotice = "Photo deleted."
            scanPhotos()
        }
    }

    LaunchedEffect(Unit) {
        if (hasPermission) scanPhotos()
    }

    BackHandler {
        if (viewerPhoto != null) {
            viewerPhoto = null
            pickedOnlyUri = null
        } else {
            onBack()
        }
    }

    val activeViewer = viewerPhoto
    if (activeViewer != null) {
        PhotoFullScreenViewer(
            photo = activeViewer,
            hubColor = hubColor,
            onClose = {
                viewerPhoto = null
                pickedOnlyUri = null
            },
            onShare = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/*"
                    putExtra(Intent.EXTRA_STREAM, activeViewer.contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching {
                    context.startActivity(Intent.createChooser(intent, "Share photo").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            },
            onSetLauncherWallpaper = {
                onSetStartWallpaper(activeViewer.contentUri)
                statusNotice = "Set as Windows Phone 1020 Start wallpaper."
            },
            onSetSystemWallpaper = {
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        runCatching {
                            val wm = WallpaperManager.getInstance(context)
                            context.contentResolver.openInputStream(activeViewer.contentUri)?.use { input ->
                                wm.setStream(input)
                            }
                            true
                        }.getOrDefault(false)
                    }
                    statusNotice = if (ok) "Device wallpaper updated." else "Could not update device wallpaper."
                }
            },
            onDelete = if (activeViewer.id > 0) {
                { confirmDelete = activeViewer }
            } else null,
            notice = statusNotice,
            onDismissNotice = { statusNotice = null },
        )

        confirmDelete?.let { item ->
            AlertDialog(
                onDismissRequest = { confirmDelete = null },
                containerColor = cs.surfaceVariant,
                title = { Text("Delete photo?", color = cs.onBackground) },
                text = { Text("Remove \"${item.title}\" from your phone gallery?", color = extras.subtleText) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmDelete = null
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                runCatching {
                                    val pi = MediaStore.createDeleteRequest(context.contentResolver, listOf(item.contentUri))
                                    deleteLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                                }.onFailure { statusNotice = "Could not delete photo." }
                            } else {
                                scope.launch {
                                    val rows = withContext(Dispatchers.IO) {
                                        runCatching { context.contentResolver.delete(item.contentUri, null, null) }.getOrDefault(0)
                                    }
                                    if (rows > 0) {
                                        viewerPhoto = null
                                        statusNotice = "Photo deleted."
                                        scanPhotos()
                                    } else {
                                        statusNotice = "Permission needed to delete photo."
                                    }
                                }
                            }
                        },
                    ) { Text("DELETE", color = hubColor) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = null }) { Text("CANCEL", color = cs.onBackground) }
                },
            )
        }
        return
    }

    val folders = remember(photos) { listOf("All") + photos.map { it.folder }.distinct().sorted() }
    val shownPhotos = remember(photos, selectedFolder) {
        if (selectedFolder == "All") photos else photos.filter { it.folder == selectedFolder }
    }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "photos",
            tabs = listOf("camera roll", "albums"),
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            onBack = onBack,
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
            trailing = {
                IconButton(onClick = { scanPhotos() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Rescan photos", tint = hubColor)
                }
                IconButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Pick photo", tint = cs.onBackground)
                }
            },
        )

        if (!statusNotice.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(hubColor.copy(alpha = 0.16f))
                    .border(0.5.dp, hubColor)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(statusNotice.orEmpty(), style = MaterialTheme.typography.bodySmall, color = cs.onBackground, modifier = Modifier.weight(1f))
                Text(
                    "OK",
                    style = MaterialTheme.typography.labelMedium,
                    color = hubColor,
                    modifier = Modifier.clickable { statusNotice = null }.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }

        if (!hasPermission) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetroEmptyState(
                    icon = Icons.Default.PhotoLibrary,
                    title = "Show your phone photos",
                    subtitle = "Allow photo access to browse your camera roll and cycle real images on the Start live tile.",
                )
                MetroPrimaryButton(
                    text = "Allow photo access",
                    accentColor = hubColor,
                    onClick = { permLauncher.launch(MediaLibraryLoader.imagesPermission()) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "photos_grant_permission_btn",
                )
                MetroPrimaryButton(
                    text = "Pick a photo without permission",
                    filled = false,
                    icon = Icons.Default.AddPhotoAlternate,
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else if (isLoading) {
            MetroEmptyState(Icons.Default.PhotoLibrary, "Loading photos...", "Reading images stored on your phone.")
        } else if (photos.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetroEmptyState(Icons.Default.PhotoLibrary, "No photos found", "Take a photo or choose one with the picker button.")
                MetroPrimaryButton(
                    text = "Pick photo",
                    accentColor = hubColor,
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else if (selectedTab == 1) {
            val grouped = remember(photos) { photos.groupBy { it.folder }.toSortedMap() }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                grouped.forEach { (folder, items) ->
                    item(key = "album_$folder") {
                        val cover = items.first()
                        val thumb by produceState<Bitmap?>(initialValue = null, key1 = cover.id) {
                            value = MediaLibraryLoader.loadPhotoThumbnail(context, cover)
                        }
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .background(cs.surfaceVariant)
                                .clickable {
                                    selectedFolder = folder
                                    selectedTab = 0
                                },
                        ) {
                            if (thumb != null) {
                                Image(
                                    bitmap = thumb!!.asImageBitmap(),
                                    contentDescription = folder,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .padding(10.dp),
                            ) {
                                Text(folder, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${items.size} photo(s)", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                            }
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    folders.forEach { folder ->
                        val active = folder == selectedFolder
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .background(if (active) hubColor else cs.surfaceVariant)
                                .border(1.dp, if (active) hubColor else extras.borderColor)
                                .clickable { selectedFolder = folder }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = folder,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) contentColorFor(hubColor) else cs.onBackground,
                                maxLines = 1,
                            )
                        }
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(shownPhotos, key = { it.id }) { item ->
                        val thumb by produceState<Bitmap?>(initialValue = null, key1 = item.id) {
                            value = MediaLibraryLoader.loadPhotoThumbnail(context, item, 260, 260)
                        }
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .background(cs.surfaceVariant)
                                .clickable { viewerPhoto = item }
                                .semantics { contentDescription = "Open photo ${item.title}" },
                        ) {
                            if (thumb != null) {
                                Image(
                                    bitmap = thumb!!.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(
                                    Icons.Default.PhotoLibrary,
                                    contentDescription = null,
                                    tint = extras.subtleText.copy(alpha = 0.45f),
                                    modifier = Modifier.size(28.dp).align(Alignment.Center),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoFullScreenViewer(
    photo: DevicePhotoItem,
    hubColor: Color,
    onClose: () -> Unit,
    onShare: () -> Unit,
    onSetLauncherWallpaper: () -> Unit,
    onSetSystemWallpaper: () -> Unit,
    onDelete: (() -> Unit)?,
    notice: String?,
    onDismissNotice: () -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var chromeVisible by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { chromeVisible = !chromeVisible },
                    onDoubleTap = {
                        if (scale > 1.2f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.4f
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 5f)
                    scale = newScale
                    if (newScale > 1f) {
                        offset = Offset(
                            x = (offset.x + pan.x).coerceIn(-600f, 600f),
                            y = (offset.y + pan.y).coerceIn(-900f, 900f),
                        )
                    } else {
                        offset = Offset.Zero
                    }
                }
            },
    ) {
        AsyncImage(
            model = photo.contentUri,
            contentDescription = photo.title,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y,
                ),
        )

        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close viewer", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(photo.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val meta = buildList {
                        if (photo.width > 0 && photo.height > 0) add("${photo.width}×${photo.height}")
                        if (photo.sizeBytes > 0) add(SystemActionsHelper.formatBytes(photo.sizeBytes))
                    }.joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(meta, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                    }
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Default.Share, contentDescription = "Share", tint = Color.White)
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = hubColor)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.76f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!notice.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(notice, style = MaterialTheme.typography.bodySmall, color = Color.White, modifier = Modifier.weight(1f))
                        Text("OK", style = MaterialTheme.typography.labelMedium, color = hubColor, modifier = Modifier.clickable(onClick = onDismissNotice).padding(8.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MetroPrimaryButton(
                        text = "Start wallpaper",
                        accentColor = hubColor,
                        icon = Icons.Default.Wallpaper,
                        onClick = onSetLauncherWallpaper,
                        modifier = Modifier.weight(1f),
                    )
                    MetroPrimaryButton(
                        text = "Phone wallpaper",
                        filled = false,
                        onClick = onSetSystemWallpaper,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
