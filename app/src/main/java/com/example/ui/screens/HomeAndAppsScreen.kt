package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AllHubConfigs
import com.example.data.AndroidSystemSnapshot
import com.example.data.CalendarEvent
import com.example.data.CallRecord
import com.example.data.DevicePhotoItem
import com.example.data.HubRoute
import com.example.data.InstalledApp
import com.example.data.LauncherSettings
import com.example.data.NotificationItem
import com.example.data.PinnedTile
import com.example.data.SmsRecord
import com.example.data.TileSize
import com.example.data.WeatherData
import com.example.data.WeatherRepository
import com.example.ui.components.LumiaHubIcon
import com.example.ui.components.LumiaStatusBar
import com.example.ui.components.contentColorFor
import com.example.ui.components.iconForTileTarget
import com.example.ui.theme.LocalMetroExtras
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun HomeAndAppsPager(
    settings: LauncherSettings,
    hubConfigs: AllHubConfigs,
    androidSnapshot: AndroidSystemSnapshot,
    tiles: List<PinnedTile>,
    apps: List<InstalledApp>,
    smsMessages: List<SmsRecord>,
    callLog: List<CallRecord>,
    events: List<CalendarEvent>,
    notifications: List<NotificationItem> = emptyList(),
    weatherData: WeatherData? = null,
    photoPreviews: List<DevicePhotoItem> = emptyList(),
    onTileClick: (PinnedTile) -> Unit,
    onTileResize: (PinnedTile) -> Unit,
    onTileMove: (PinnedTile, Int) -> Unit,
    onTileUnpin: (PinnedTile) -> Unit,
    onAppClick: (InstalledApp) -> Unit,
    onPinApp: (InstalledApp) -> Unit,
    isPinned: (InstalledApp) -> Boolean,
    onOpenSettings: () -> Unit,
    onRefreshApps: () -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    val missedCalls = remember(callLog) { callLog.count { it.callType == "missed" } }
    val unreadSms = remember(smsMessages) { smsMessages.count { !it.isOutgoing && !it.isRead } }
    val unreadNotifsByPkg = remember(notifications) {
        notifications.filter { !it.isRead }.groupingBy { it.packageName }.eachCount()
    }
    val totalUnreadNotifs = remember(notifications, missedCalls, unreadSms) {
        notifications.count { !it.isRead } + missedCalls + unreadSms
    }

    Box(modifier = Modifier.fillMaxSize().background(cs.background)) {
        val bgAlpha = if (pagerState.currentPage == 0) 1f else 0.16f
        WallpaperLayer(settings = settings, alpha = bgAlpha)

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            if (page == 0) {
                StartScreenPage(
                    settings = settings,
                    hubConfigs = hubConfigs,
                    androidSnapshot = androidSnapshot,
                    tiles = tiles,
                    smsMessages = smsMessages,
                    callLog = callLog,
                    events = events,
                    missedCalls = missedCalls,
                    unreadSms = unreadSms,
                    unreadNotifsByPkg = unreadNotifsByPkg,
                    totalUnreadNotifs = totalUnreadNotifs,
                    weatherData = weatherData,
                    photoPreviews = photoPreviews,
                    onTileClick = onTileClick,
                    onTileResize = onTileResize,
                    onTileMove = onTileMove,
                    onTileUnpin = onTileUnpin,
                    onGoToApps = {
                        onRefreshApps()
                        scope.launch { pagerState.animateScrollToPage(1) }
                    },
                    onOpenSettings = onOpenSettings,
                )
            } else {
                AppListPage(
                    settings = settings,
                    hubConfigs = hubConfigs,
                    apps = apps,
                    missedCalls = missedCalls,
                    unreadSms = unreadSms,
                    unreadNotifsByPkg = unreadNotifsByPkg,
                    totalUnreadNotifs = totalUnreadNotifs,
                    isPinned = isPinned,
                    onAppClick = onAppClick,
                    onPinApp = onPinApp,
                    onBackToStart = {
                        scope.launch { pagerState.animateScrollToPage(0) }
                    },
                )
            }
        }
    }
}

@Composable
private fun WallpaperLayer(settings: LauncherSettings, alpha: Float) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_lumia_wallpaper_1798643220967)
    } else {
        null
    }

    when (settings.wallpaperMode) {
        "lumia" -> {
            AsyncImage(
                model = R.drawable.img_lumia_wallpaper_1798643220967,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                alpha = if (settings.isDarkTheme) alpha * 0.85f else alpha * 0.28f,
                modifier = Modifier.fillMaxSize(),
            )
        }
        "custom" -> {
            if (settings.customWallpaperUri.isNotBlank()) {
                AsyncImage(
                    model = Uri.parse(settings.customWallpaperUri),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = alpha * 0.85f,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

private data class PackedTile(val tile: PinnedTile, val xUnits: Int, val yUnits: Int, val wUnits: Int, val hUnits: Int)

private fun packTiles(tiles: List<PinnedTile>, columns: Int): Pair<List<PackedTile>, Int> {
    val occupied = mutableSetOf<Pair<Int, Int>>()
    val packed = mutableListOf<PackedTile>()
    var maxRow = 0

    for (tile in tiles) {
        val rawSize = TileSize.fromCode(tile.sizeCode)
        val w = rawSize.spanUnits.coerceAtMost(columns)
        val h = rawSize.rowUnits

        var placed = false
        var row = 0
        while (!placed && row < 200) {
            for (col in 0..(columns - w)) {
                var fits = true
                for (dx in 0 until w) {
                    for (dy in 0 until h) {
                        if (occupied.contains((col + dx) to (row + dy))) {
                            fits = false
                            break
                        }
                    }
                    if (!fits) break
                }
                if (fits) {
                    for (dx in 0 until w) {
                        for (dy in 0 until h) {
                            occupied.add((col + dx) to (row + dy))
                        }
                    }
                    packed.add(PackedTile(tile, col, row, w, h))
                    if (row + h > maxRow) maxRow = row + h
                    placed = true
                    break
                }
            }
            row++
        }
    }
    return packed to maxRow
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StartScreenPage(
    settings: LauncherSettings,
    hubConfigs: AllHubConfigs,
    androidSnapshot: AndroidSystemSnapshot,
    tiles: List<PinnedTile>,
    smsMessages: List<SmsRecord>,
    callLog: List<CallRecord>,
    events: List<CalendarEvent>,
    missedCalls: Int,
    unreadSms: Int,
    unreadNotifsByPkg: Map<String, Int>,
    totalUnreadNotifs: Int,
    weatherData: WeatherData?,
    photoPreviews: List<DevicePhotoItem>,
    onTileClick: (PinnedTile) -> Unit,
    onTileResize: (PinnedTile) -> Unit,
    onTileMove: (PinnedTile, Int) -> Unit,
    onTileUnpin: (PinnedTile) -> Unit,
    onGoToApps: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val extras = LocalMetroExtras.current
    val cs = MaterialTheme.colorScheme
    var editMode by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    var today by remember { mutableStateOf(LocalDate.now()) }

    LaunchedEffect(extras.reduceMotion) {
        while (true) {
            delay(4500)
            today = LocalDate.now()
            if (!extras.reduceMotion) tick++
        }
    }

    val columns = if (settings.showMoreTiles) 6 else 4
    val spacing = if (settings.showMoreTiles) 8.dp else 10.dp
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        // Authentic Nokia Lumia 920 Windows Phone 8 Status Bar (4G + WP8 battery + signal + clock)
        LumiaStatusBar(
            tint = cs.onBackground,
            showBatteryPercent = settings.showBatteryPercent,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp),
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            AnimatedVisibility(visible = editMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .background(extras.accent)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "editing start tiles · tap icons to resize, move, or unpin",
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColorFor(extras.accent),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "DONE",
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColorFor(extras.accent),
                        modifier = Modifier
                            .clickable { editMode = false }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Tile Grid
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val totalSpacing = spacing * (columns - 1)
                val unitSize: Dp = (maxWidth - totalSpacing) / columns
                val (packed, rowCount) = remember(tiles, columns) { packTiles(tiles, columns) }
                val gridHeight = if (rowCount == 0) 0.dp else unitSize * rowCount + spacing * (rowCount - 1)

                Box(modifier = Modifier.fillMaxWidth().height(gridHeight)) {
                    packed.forEach { item ->
                        val tile = item.tile
                        val tileWidth = unitSize * item.wUnits + spacing * (item.wUnits - 1)
                        val tileHeight = unitSize * item.hUnits + spacing * (item.hUnits - 1)
                        val offsetX = (unitSize + spacing) * item.xUnits
                        val offsetY = (unitSize + spacing) * item.yUnits

                        val route = if (tile.targetType == "hub") HubRoute.fromKey(tile.targetValue) else null
                        val rawBg = if (route != null) {
                            hubConfigs.resolvedColor(route, settings.accentId, settings.unifiedTileColors)
                        } else {
                            extras.accent
                        }
                        val tileBg = if (settings.wallpaperMode == "solid" || extras.highContrast) {
                            rawBg
                        } else {
                            rawBg.copy(alpha = extras.tileOpacity)
                        }
                        val fg = contentColorFor(rawBg)
                        val sizeEnum = TileSize.fromCode(tile.sizeCode)
                        val liveFace = (tick + tile.position) % 2

                        Box(
                            modifier = Modifier
                                .padding(start = offsetX, top = offsetY)
                                .width(tileWidth)
                                .height(tileHeight)
                                .background(tileBg)
                                .then(
                                    if (extras.highContrast || editMode) {
                                        Modifier.border(
                                            width = if (editMode) 2.dp else 1.5.dp,
                                            color = if (editMode) cs.onBackground else cs.onBackground.copy(alpha = 0.9f),
                                        )
                                    } else {
                                        Modifier
                                    },
                                )
                                .combinedClickable(
                                    role = Role.Button,
                                    onClick = { if (editMode) onTileResize(tile) else onTileClick(tile) },
                                    onLongClick = { editMode = !editMode },
                                )
                                .testTag("tile_${tile.id}")
                                .semantics { contentDescription = "${tile.title} tile, ${sizeEnum.label}" },
                        ) {
                            val tileBadgeCount = when {
                                route == HubRoute.PHONE -> missedCalls
                                route == HubRoute.SMS -> unreadSms
                                route == HubRoute.NOTIFICATIONS -> totalUnreadNotifs
                                tile.targetType == "app" -> unreadNotifsByPkg[tile.targetValue] ?: 0
                                else -> 0
                            }
                            TileInnerContent(
                                tile = tile,
                                route = route,
                                size = sizeEnum,
                                fg = fg,
                                tileBg = rawBg,
                                liveFace = liveFace,
                                tick = tick,
                                reduceMotion = extras.reduceMotion,
                                showPhoneSim = hubConfigs.phone.optionB,
                                simState = androidSnapshot.simState,
                                badgeCount = tileBadgeCount,
                                latestSms = smsMessages.firstOrNull { !it.isDraft },
                                latestCall = callLog.firstOrNull(),
                                nextEvent = events.firstOrNull { it.dateIso >= today.toString() },
                                weatherData = weatherData,
                                useFahrenheit = settings.weatherUnitF,
                                photoPreviews = photoPreviews,
                                today = today,
                            )

                            if (editMode) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(32.dp)
                                        .background(Color.Black.copy(alpha = 0.78f))
                                        .clickable { onTileUnpin(tile) }
                                        .semantics { contentDescription = "Unpin ${tile.title}" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(32.dp)
                                        .background(Color.Black.copy(alpha = 0.78f))
                                        .clickable { onTileResize(tile) }
                                        .semantics { contentDescription = "Resize ${tile.title}" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Default.OpenInFull, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                Row(modifier = Modifier.align(Alignment.BottomStart)) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .background(Color.Black.copy(alpha = 0.78f))
                                            .clickable { onTileMove(tile, -1) }
                                            .semantics { contentDescription = "Move ${tile.title} earlier" },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .background(Color.Black.copy(alpha = 0.78f))
                                            .clickable { onTileMove(tile, 1) }
                                            .semantics { contentDescription = "Move ${tile.title} later" },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Classic WP8 Bottom Bar (Edit + Settings + All Apps Arrow Circle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(role = Role.Button) { editMode = !editMode }
                            .testTag("toggle_edit_tiles_button")
                            .semantics { contentDescription = if (editMode) "Done editing tiles" else "Customize start tiles" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (editMode) Icons.Default.Check else Icons.Default.Edit,
                            contentDescription = null,
                            tint = if (editMode) extras.accent else extras.subtleText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(role = Role.Button, onClick = onOpenSettings)
                            .testTag("start_settings_button")
                            .semantics { contentDescription = "Open settings" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = extras.subtleText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(role = Role.Button, onClick = onGoToApps)
                        .testTag("go_to_all_apps_button")
                        .semantics { contentDescription = "Open all apps list" },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(2.dp, cs.onBackground, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = cs.onBackground,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TileInnerContent(
    tile: PinnedTile,
    route: HubRoute?,
    size: TileSize,
    fg: Color,
    tileBg: Color,
    liveFace: Int,
    tick: Int,
    reduceMotion: Boolean,
    showPhoneSim: Boolean,
    simState: String,
    badgeCount: Int,
    latestSms: SmsRecord?,
    latestCall: CallRecord?,
    nextEvent: CalendarEvent?,
    weatherData: WeatherData?,
    useFahrenheit: Boolean,
    photoPreviews: List<DevicePhotoItem>,
    today: LocalDate,
) {
    if (size == TileSize.SMALL) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (route != null) {
                LumiaHubIcon(route = route, tint = fg, cutoutColor = tileBg, size = 34.dp, modifier = Modifier.align(Alignment.Center))
            } else {
                Icon(
                    imageVector = iconForTileTarget(tile.targetType, tile.targetValue),
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(26.dp).align(Alignment.Center),
                )
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .background(Color.White)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                        color = Color.Black,
                    )
                }
            }
        }
        return
    }

    // Photos Live Tile: cycles real device photos across the entire tile!
    if (route == HubRoute.PHOTOS && photoPreviews.isNotEmpty()) {
        val activePhoto = photoPreviews[tick % photoPreviews.size]
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = activePhoto.contentUri,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "photos_live_tile",
            ) { uri ->
                AsyncImage(
                    model = uri,
                    contentDescription = activePhoto.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Normal),
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
        return
    }

    val showLiveText = tile.isLiveTile && !reduceMotion && liveFace == 1

    Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        if (route == HubRoute.CALENDAR) {
            if (size == TileSize.WIDE) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.padding(end = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = today.dayOfMonth.toString(),
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 46.sp),
                            color = fg,
                        )
                        Text(
                            text = today.dayOfWeek.name.take(3).lowercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = fg.copy(alpha = 0.88f),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = nextEvent?.title ?: "Calendar",
                            style = MaterialTheme.typography.headlineSmall,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (nextEvent != null) {
                                "${nextEvent.dateIso} · ${nextEvent.startTime}"
                            } else {
                                today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM"))
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = fg.copy(alpha = 0.85f),
                            maxLines = 1,
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Text(today.dayOfMonth.toString(), style = MaterialTheme.typography.displayMedium, color = fg)
                    Text(
                        nextEvent?.title ?: today.format(DateTimeFormatter.ofPattern("EEE, MMM")),
                        style = MaterialTheme.typography.labelMedium,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            return
        }

        AnimatedContent(
            targetState = showLiveText,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "live_tile_${tile.id}",
        ) { altFace ->
            if (altFace && route == HubRoute.SMS && latestSms != null) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Text(latestSms.recipientName, style = MaterialTheme.typography.titleSmall, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(latestSms.body, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.9f), maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Text(tile.title, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.85f))
                }
            } else if (altFace && route == HubRoute.PHONE && latestCall != null) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Text("recent call", style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.85f))
                    Text(latestCall.name, style = MaterialTheme.typography.titleMedium, color = fg, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(latestCall.number, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.85f), maxLines = 1)
                }
            } else if (altFace && route == HubRoute.YOUTUBE && size == TileSize.WIDE) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    LumiaHubIcon(route = HubRoute.YOUTUBE, tint = fg, cutoutColor = tileBg, size = 48.dp)
                    Column {
                        Text("YouTube", style = MaterialTheme.typography.headlineSmall, color = fg)
                        Text("Full-screen video hub", style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.85f))
                    }
                }
            } else if (route == HubRoute.WEATHER && weatherData != null) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = WeatherRepository.formatTemp(weatherData.tempC, useFahrenheit),
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Light),
                            color = fg,
                        )
                        LumiaHubIcon(route = HubRoute.WEATHER, tint = fg, cutoutColor = tileBg, size = 36.dp)
                    }
                    Column {
                        Text(weatherData.conditionText, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.92f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(weatherData.locationLabel, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (route != null) {
                        LumiaHubIcon(
                            route = route,
                            tint = fg,
                            cutoutColor = tileBg,
                            size = if (size == TileSize.WIDE) 62.dp else 56.dp,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    } else {
                        Icon(
                            imageVector = iconForTileTarget(tile.targetType, tile.targetValue),
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(44.dp).align(Alignment.Center),
                        )
                    }
                    if (badgeCount > 0) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .background(Color.Black.copy(alpha = 0.35f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color.White))
                            Text(
                                text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = fg,
                            )
                        }
                    }
                    // Authentic Lumia 920 bottom-left label (Phone can display "No SIM" or carrier name!)
                    val labelText = if (route == HubRoute.PHONE && showPhoneSim) simState else tile.title
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Normal),
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.BottomStart),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppListPage(
    settings: LauncherSettings,
    hubConfigs: AllHubConfigs,
    apps: List<InstalledApp>,
    missedCalls: Int,
    unreadSms: Int,
    unreadNotifsByPkg: Map<String, Int>,
    totalUnreadNotifs: Int,
    isPinned: (InstalledApp) -> Boolean,
    onAppClick: (InstalledApp) -> Unit,
    onPinApp: (InstalledApp) -> Unit,
    onBackToStart: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    var searchQuery by remember { mutableStateOf("") }
    var showJumpGrid by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val filtered = remember(apps, searchQuery) {
        if (searchQuery.isBlank()) apps
        else apps.filter { it.label.contains(searchQuery.trim(), ignoreCase = true) }
    }

    val grouped = remember(filtered) {
        filtered.groupBy { app ->
            val first = app.label.firstOrNull()?.uppercaseChar() ?: '#'
            if (first in 'A'..'Z') first.toString() else "#"
        }.toSortedMap()
    }

    val flatItems = remember(grouped) {
        buildList<Any> {
            grouped.forEach { (letter, list) ->
                add(letter)
                addAll(list)
            }
        }
    }

    val availableLetters = remember(grouped) { grouped.keys.toSet() }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            LumiaStatusBar(tint = cs.onBackground, showBatteryPercent = settings.showBatteryPercent)

            Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(role = Role.Button, onClick = onBackToStart)
                            .testTag("apps_back_to_start")
                            .semantics { contentDescription = "Back to start screen" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(22.dp))
                    }
                    Text(
                        text = "apps",
                        style = MaterialTheme.typography.displaySmall,
                        color = cs.onBackground,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(cs.surfaceVariant)
                        .border(1.5.dp, extras.borderColor)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = extras.subtleText, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text("search apps & hubs", style = MaterialTheme.typography.bodyLarge, color = extras.subtleText)
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onBackground),
                            cursorBrush = SolidColor(extras.accent),
                            modifier = Modifier.fillMaxWidth().testTag("apps_search_input"),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier.size(40.dp).clickable { searchQuery = "" }.semantics { contentDescription = "Clear search" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    itemsIndexed(flatItems) { _, item ->
                        if (item is String) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 12.dp, bottom = 6.dp)
                                    .size(48.dp)
                                    .border(2.dp, extras.accent)
                                    .clickable(role = Role.Button) { showJumpGrid = true }
                                    .semantics { contentDescription = "Jump to letter, currently $item" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(item.lowercase(), style = MaterialTheme.typography.headlineMedium, color = extras.accent)
                            }
                        } else if (item is InstalledApp) {
                            val pinned = isPinned(item)
                            val tileColor = if (item.hubRoute != null) {
                                hubConfigs.resolvedColor(item.hubRoute, settings.accentId, settings.unifiedTileColors)
                            } else {
                                extras.accent
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button) { onAppClick(item) }
                                    .testTag("app_item_${item.packageName}")
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val appBadge = when {
                                    item.hubRoute == HubRoute.PHONE -> missedCalls
                                    item.hubRoute == HubRoute.SMS -> unreadSms
                                    item.hubRoute == HubRoute.NOTIFICATIONS -> totalUnreadNotifs
                                    !item.isBuiltInHub -> unreadNotifsByPkg[item.packageName] ?: 0
                                    else -> 0
                                }
                                Box(modifier = Modifier.size(48.dp)) {
                                    Box(
                                        modifier = Modifier.fillMaxSize().background(tileColor),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (item.isBuiltInHub && item.hubRoute != null) {
                                            LumiaHubIcon(
                                                route = item.hubRoute,
                                                tint = contentColorFor(tileColor),
                                                cutoutColor = tileColor,
                                                size = 32.dp,
                                            )
                                        } else if (item.iconBitmap != null) {
                                            Image(
                                                bitmap = item.iconBitmap.asImageBitmap(),
                                                contentDescription = null,
                                                modifier = Modifier.size(38.dp),
                                                contentScale = ContentScale.Fit,
                                            )
                                        } else {
                                            Text(
                                                text = item.label.take(1).uppercase(),
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = contentColorFor(tileColor),
                                            )
                                        }
                                    }
                                    if (appBadge > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .background(extras.accent)
                                                .border(1.dp, cs.background)
                                                .padding(horizontal = 4.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                text = if (appBadge > 99) "99+" else appBadge.toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                color = contentColorFor(extras.accent),
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.label, style = MaterialTheme.typography.titleLarge, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (item.isBuiltInHub) {
                                        Text("metro hub", style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clickable(role = Role.Button, enabled = !pinned) { onPinApp(item) }
                                        .semantics { contentDescription = if (pinned) "${item.label} pinned" else "Pin ${item.label} to start" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (pinned) Icons.Default.Check else Icons.Default.PushPin,
                                        contentDescription = null,
                                        tint = if (pinned) extras.accent else extras.subtleText,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = showJumpGrid, enter = fadeIn(), exit = fadeOut()) {
            val allKeys = listOf("#") + ('a'..'z').map { it.toString() }
            Surface(
                modifier = Modifier.fillMaxSize().clickable { showJumpGrid = false },
                color = cs.background.copy(alpha = 0.96f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text("jump to", style = MaterialTheme.typography.displaySmall, color = cs.onBackground, modifier = Modifier.padding(bottom = 16.dp))
                    allKeys.chunked(4).forEach { rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowKeys.forEach { key ->
                                val hasItems = availableLetters.contains(key.uppercase())
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .background(if (hasItems) extras.accent else cs.surfaceVariant)
                                        .clickable(enabled = hasItems) {
                                            showJumpGrid = false
                                            val targetIdx = flatItems.indexOfFirst { it is String && it.equals(key, ignoreCase = true) }
                                            if (targetIdx >= 0) scope.launch { listState.animateScrollToItem(targetIdx) }
                                        },
                                    contentAlignment = Alignment.BottomStart,
                                ) {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = if (hasItems) contentColorFor(extras.accent) else extras.subtleText.copy(alpha = 0.4f),
                                        modifier = Modifier.padding(8.dp),
                                    )
                                }
                            }
                            repeat(4 - rowKeys.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}
