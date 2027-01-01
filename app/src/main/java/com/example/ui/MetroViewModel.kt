package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AllHubConfigs
import com.example.data.AndroidSystemReader
import com.example.data.AndroidSystemSnapshot
import com.example.data.AppDatabase
import com.example.data.BrowserBookmark
import com.example.data.BrowserHistoryEntry
import com.example.data.CalcHistoryEntry
import com.example.data.CalendarEvent
import com.example.data.CallRecord
import com.example.data.DefaultLauncherHelper
import com.example.data.HubAppConfig
import com.example.data.HubRoute
import com.example.data.InstalledApp
import com.example.data.InstalledAppsLoader
import com.example.data.LauncherSettings
import com.example.data.PinnedTile
import com.example.data.QuickContact
import com.example.data.SettingsStore
import com.example.data.SmsRecord
import com.example.data.SpeechAnnouncer
import com.example.data.SystemActionsHelper
import com.example.data.TileSize
import com.example.data.defaultBookmarks
import com.example.data.defaultStartTiles
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

class MetroViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val db = AppDatabase.get(appContext)
    private val settingsStore = SettingsStore(appContext)
    private val speechAnnouncer = SpeechAnnouncer(appContext)

    val settings: StateFlow<LauncherSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    val hubConfigs: StateFlow<AllHubConfigs> = settingsStore.hubConfigsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AllHubConfigs())

    private val _androidSnapshot = MutableStateFlow(AndroidSystemReader.readSnapshot(appContext))
    val androidSnapshot: StateFlow<AndroidSystemSnapshot> = _androidSnapshot.asStateFlow()

    val tiles: StateFlow<List<PinnedTile>> = db.tileDao().observeTiles()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val callLog: StateFlow<List<CallRecord>> = db.callDao().observeCalls()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val smsMessages: StateFlow<List<SmsRecord>> = db.smsDao().observeMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calendarEvents: StateFlow<List<CalendarEvent>> = db.calendarDao().observeEvents()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val bookmarks: StateFlow<List<BrowserBookmark>> = db.browserDao().observeBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val browserHistory: StateFlow<List<BrowserHistoryEntry>> = db.browserDao().observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calcHistory: StateFlow<List<CalcHistoryEntry>> = db.calcDao().observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quickContacts: StateFlow<List<QuickContact>> = db.quickContactDao().observeContacts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blockedNumbers: StateFlow<List<com.example.data.BlockedNumber>> = db.blockedNumberDao().observeBlocked()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val musicPlaylists: StateFlow<List<com.example.data.MusicPlaylist>> = db.playlistDao().observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlistTracks: StateFlow<List<com.example.data.PlaylistTrack>> = db.playlistDao().observeAllTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appFolders: StateFlow<List<com.example.data.AppFolder>> = db.folderDao().observeFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<com.example.data.NotificationItem>> = db.notificationDao().observeNotifications()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _currentRoute = MutableStateFlow(HubRoute.HOME)
    val currentRoute: StateFlow<HubRoute> = _currentRoute.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledApp>>(InstalledAppsLoader.builtInHubApps())
    val installedApps: StateFlow<List<InstalledApp>> = _installedApps.asStateFlow()

    private val _deviceContacts = MutableStateFlow<List<QuickContact>>(emptyList())
    val deviceContacts: StateFlow<List<QuickContact>> = _deviceContacts.asStateFlow()

    private val _isDefaultLauncher = MutableStateFlow(false)
    val isDefaultLauncher: StateFlow<Boolean> = _isDefaultLauncher.asStateFlow()

    private val _isDefaultDialer = MutableStateFlow(false)
    val isDefaultDialer: StateFlow<Boolean> = _isDefaultDialer.asStateFlow()

    private val _isDefaultSms = MutableStateFlow(false)
    val isDefaultSms: StateFlow<Boolean> = _isDefaultSms.asStateFlow()

    private val _defaultLauncherLabel = MutableStateFlow("")
    val defaultLauncherLabel: StateFlow<String> = _defaultLauncherLabel.asStateFlow()

    private val _smsPrefillNumber = MutableStateFlow("")
    val smsPrefillNumber: StateFlow<String> = _smsPrefillNumber.asStateFlow()

    private val _phonePrefillNumber = MutableStateFlow("")
    val phonePrefillNumber: StateFlow<String> = _phonePrefillNumber.asStateFlow()

    private val _lastCallError = MutableStateFlow<com.example.data.DialResult.Error?>(null)
    val lastCallError: StateFlow<com.example.data.DialResult.Error?> = _lastCallError.asStateFlow()

    private val _browserPendingUrl = MutableStateFlow<String?>(null)
    val browserPendingUrl: StateFlow<String?> = _browserPendingUrl.asStateFlow()

    private val _pendingVideoUrl = MutableStateFlow<String?>(null)
    val pendingVideoUrl: StateFlow<String?> = _pendingVideoUrl.asStateFlow()

    private val _pendingAudioUri = MutableStateFlow<Uri?>(null)
    val pendingAudioUri: StateFlow<Uri?> = _pendingAudioUri.asStateFlow()

    private val _pendingCortanaPrompt = MutableStateFlow<String?>(null)
    val pendingCortanaPrompt: StateFlow<String?> = _pendingCortanaPrompt.asStateFlow()

    private val _mediaChromeHidden = MutableStateFlow(false)
    val mediaChromeHidden: StateFlow<Boolean> = _mediaChromeHidden.asStateFlow()

    private val _weatherData = MutableStateFlow<com.example.data.WeatherData?>(null)
    val weatherData: StateFlow<com.example.data.WeatherData?> = _weatherData.asStateFlow()

    private val _photoPreviews = MutableStateFlow<List<com.example.data.DevicePhotoItem>>(emptyList())
    val photoPreviews: StateFlow<List<com.example.data.DevicePhotoItem>> = _photoPreviews.asStateFlow()

    init {
        viewModelScope.launch {
            if (db.tileDao().count() == 0) {
                db.tileDao().upsertAll(defaultStartTiles())
            } else {
                val existing = db.tileDao().getAllOnce()
                val toAdd = defaultStartTiles().filter { def ->
                    def.id in setOf(
                        "hub_cortana", "hub_video", "hub_music", "hub_whatsapp",
                        "hub_contacts", "hub_notifications",
                        "hub_photos", "hub_weather", "hub_tv", "hub_store", "hub_radio",
                    ) && existing.none { it.id == def.id }
                }
                if (toAdd.isNotEmpty()) {
                    db.tileDao().upsertAll(toAdd)
                }
            }
            if (db.browserDao().bookmarkCount() == 0) {
                db.browserDao().insertBookmarks(defaultBookmarks())
            }
        }
        refreshInstalledApps()
        refreshLauncherStatus()
        refreshPhotoPreviews()
        ensureSampleWorkspaceReadme()
    }

    private fun ensureSampleWorkspaceReadme() {
        val dir = SystemActionsHelper.getAppWorkspaceDir(appContext)
        val readme = java.io.File(dir, "Welcome_Metro_Phone.txt")
        if (!readme.exists()) {
            runCatching {
                readme.writeText(
                    "Metro Phone Files\n" +
                        "This is your local Metro workspace folder.\n" +
                        "Create folders or notes here, or tap 'Link folder' to browse any device directory via Android's Storage Access Framework.",
                )
            }
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = InstalledAppsLoader.loadAllApps(appContext)
        }
    }

    fun refreshLauncherStatus() {
        _isDefaultLauncher.value = DefaultLauncherHelper.isDefaultLauncher(appContext)
        _isDefaultDialer.value = DefaultLauncherHelper.isDefaultDialer(appContext)
        _isDefaultSms.value = DefaultLauncherHelper.isDefaultSms(appContext)
        _defaultLauncherLabel.value = DefaultLauncherHelper.getCurrentDefaultLauncherLabel(appContext)
    }

    fun refreshDeviceContacts() {
        viewModelScope.launch {
            _deviceContacts.value = SystemActionsHelper.loadDeviceContacts(appContext)
        }
    }

    fun navigateTo(route: HubRoute) {
        _mediaChromeHidden.value = false
        feedback(route.label)
        _currentRoute.value = route
    }

    fun navigateHome() {
        _mediaChromeHidden.value = false
        feedback("start")
        _currentRoute.value = HubRoute.HOME
    }

    fun setMediaChromeHidden(hidden: Boolean) {
        _mediaChromeHidden.value = hidden
    }

    fun setWeatherData(data: com.example.data.WeatherData) {
        _weatherData.value = data
    }

    fun setPhotoPreviews(list: List<com.example.data.DevicePhotoItem>) {
        _photoPreviews.value = list.take(12)
    }

    fun refreshPhotoPreviews() {
        viewModelScope.launch {
            if (com.example.data.MediaLibraryLoader.hasImagesPermission(appContext)) {
                _photoPreviews.value = com.example.data.MediaLibraryLoader.loadAllPhotos(appContext, limit = 12)
            }
        }
    }

    fun refreshWeatherTileIfPossible() {
        viewModelScope.launch {
            val s = settings.value
            if (s.weatherCityLabel.isNotBlank() && (s.weatherCityLat != 0f || s.weatherCityLon != 0f)) {
                com.example.data.WeatherRepository.fetchWeather(
                    s.weatherCityLat.toDouble(),
                    s.weatherCityLon.toDouble(),
                    s.weatherCityLabel,
                ).onSuccess { _weatherData.value = it }
            } else if (com.example.data.WeatherRepository.hasLocationPermission(appContext)) {
                val loc = com.example.data.WeatherRepository.getBestLocation(appContext)
                if (loc != null) {
                    com.example.data.WeatherRepository.fetchWeather(
                        loc.latitude,
                        loc.longitude,
                        "Current location",
                    ).onSuccess { _weatherData.value = it }
                }
            }
        }
    }

    fun openSmsFor(number: String) {
        _smsPrefillNumber.value = number
        navigateTo(HubRoute.SMS)
    }

    fun clearSmsPrefill() {
        _smsPrefillNumber.value = ""
    }

    fun openDialerFor(number: String) {
        _phonePrefillNumber.value = com.example.data.TelecomDialerHelper.sanitizeForDial(number)
        _lastCallError.value = null
        navigateTo(HubRoute.PHONE)
    }

    fun clearPhonePrefill() {
        _phonePrefillNumber.value = ""
    }

    fun clearLastCallError() {
        _lastCallError.value = null
    }

    fun syncSystemCallLog() {
        viewModelScope.launch {
            com.example.data.TelecomDialerHelper.syncSystemCallLog(appContext)
        }
    }

    fun openBrowserUrl(url: String) {
        _browserPendingUrl.value = url
        navigateTo(HubRoute.BROWSER)
    }

    fun consumeBrowserPendingUrl(): String? {
        val u = _browserPendingUrl.value
        _browserPendingUrl.value = null
        return u
    }

    fun openVideoUrl(url: String) {
        _pendingVideoUrl.value = url
        navigateTo(HubRoute.VIDEO)
    }

    fun consumePendingVideoUrl() {
        _pendingVideoUrl.value = null
    }

    fun openAudioUri(uri: Uri) {
        _pendingAudioUri.value = uri
        navigateTo(HubRoute.MUSIC)
    }

    fun consumePendingAudioUri() {
        _pendingAudioUri.value = null
    }

    fun askCortana(prompt: String) {
        _pendingCortanaPrompt.value = prompt
        navigateTo(HubRoute.CORTANA)
    }

    fun consumePendingCortanaPrompt() {
        _pendingCortanaPrompt.value = null
    }

    fun speakText(text: String) {
        if (text.isNotBlank()) {
            speechAnnouncer.speak(text)
        }
    }

    fun feedback(spokenLabel: String? = null) {
        val s = settings.value
        if (s.hapticsEnabled) {
            triggerHaptic()
        }
        if (s.speakLabels && !spokenLabel.isNullOrBlank()) {
            speechAnnouncer.speak(spokenLabel)
        }
    }

    fun speakIfEnabled(text: String) {
        if (settings.value.speakLabels) {
            speechAnnouncer.speak(text)
        }
    }

    private fun triggerHaptic() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(18)
            }
        }
    }

    // --- Tile Management ---
    fun cycleTileSize(tile: PinnedTile) {
        val next = TileSize.fromCode(tile.sizeCode).next()
        viewModelScope.launch {
            db.tileDao().upsert(tile.copy(sizeCode = next.code))
        }
        feedback("${tile.title} resized to ${next.label}")
    }

    fun moveTile(tile: PinnedTile, direction: Int) {
        val list = tiles.value.toMutableList()
        val idx = list.indexOfFirst { it.id == tile.id }
        val target = idx + direction
        if (idx < 0 || target !in list.indices) return
        val swapped = list[target]
        list[target] = tile
        list[idx] = swapped
        viewModelScope.launch {
            db.tileDao().upsertAll(list.mapIndexed { i, t -> t.copy(position = i) })
        }
        feedback("Moved ${tile.title}")
    }

    fun unpinTile(tile: PinnedTile) {
        viewModelScope.launch { db.tileDao().deleteById(tile.id) }
        feedback("Unpinned ${tile.title}")
    }

    fun pinApp(app: InstalledApp) {
        val id = if (app.isBuiltInHub && app.hubRoute != null) "hub_${app.hubRoute.key}" else "app_${app.packageName}"
        val existing = tiles.value.any { it.id == id }
        if (existing) {
            feedback("${app.label} already pinned")
            return
        }
        val nextPos = (tiles.value.maxOfOrNull { it.position } ?: -1) + 1
        val newTile = PinnedTile(
            id = id,
            title = app.label,
            targetType = if (app.isBuiltInHub) "hub" else "app",
            targetValue = if (app.isBuiltInHub && app.hubRoute != null) app.hubRoute.key else app.packageName,
            sizeCode = TileSize.MEDIUM.code,
            colorKey = app.colorKey,
            position = nextPos,
            isLiveTile = app.isBuiltInHub,
        )
        viewModelScope.launch { db.tileDao().upsert(newTile) }
        feedback("Pinned ${app.label} to start")
    }

    fun isPinned(app: InstalledApp): Boolean {
        val id = if (app.isBuiltInHub && app.hubRoute != null) "hub_${app.hubRoute.key}" else "app_${app.packageName}"
        return tiles.value.any { it.id == id }
    }

    fun resetTilesToDefault() {
        viewModelScope.launch {
            db.tileDao().clearAll()
            db.tileDao().upsertAll(defaultStartTiles())
        }
        feedback("Start tiles reset")
    }

    fun launchTile(tile: PinnedTile) {
        feedback(tile.title)
        if (tile.targetType == "hub") {
            HubRoute.fromKey(tile.targetValue)?.let { navigateTo(it) }
        } else {
            InstalledAppsLoader.launchApp(appContext, tile.targetValue)
        }
    }

    fun launchApp(app: InstalledApp) {
        feedback(app.label)
        if (app.isBuiltInHub && app.hubRoute != null) {
            navigateTo(app.hubRoute)
        } else {
            InstalledAppsLoader.launchApp(appContext, app.packageName)
        }
    }

    // --- Phone & Contacts ---
    fun placeCall(number: String, name: String = "") {
        val cleaned = com.example.data.TelecomDialerHelper.sanitizeForDial(number)
        if (!com.example.data.TelecomDialerHelper.isValidDialNumber(cleaned)) {
            _lastCallError.value = com.example.data.DialResult.Error(
                title = "Invalid phone number",
                message = "Enter a valid number using digits 0-9, optional leading +, *, or #.",
            )
            return
        }
        val normTarget = com.example.data.TelecomDialerHelper.normalizeForMatch(cleaned)
        val displayName = name.ifBlank {
            quickContacts.value.firstOrNull { com.example.data.TelecomDialerHelper.normalizeForMatch(it.number) == normTarget }?.name
                ?: deviceContacts.value.firstOrNull { com.example.data.TelecomDialerHelper.normalizeForMatch(it.number) == normTarget }?.name
                ?: cleaned
        }

        val result = SystemActionsHelper.dialNumber(
            appContext,
            cleaned,
            settings.value.directCallEnabled || DefaultLauncherHelper.isDefaultDialer(appContext),
        )
        when (result) {
            is com.example.data.DialResult.Error -> {
                _lastCallError.value = result
                feedback(result.title)
            }
            com.example.data.DialResult.PlacedDirect -> {
                _lastCallError.value = null
                feedback("Calling $displayName")
                // When NOT default dialer, MetroInCallService won't fire, so record outgoing call here (dedup-safe).
                if (!DefaultLauncherHelper.isDefaultDialer(appContext)) {
                    viewModelScope.launch {
                        com.example.data.TelecomDialerHelper.recordCallDedup(
                            context = appContext,
                            number = cleaned,
                            displayName = displayName,
                            callType = "outgoing",
                            timestamp = System.currentTimeMillis(),
                            durationSec = 0L,
                        )
                    }
                }
            }
            com.example.data.DialResult.OpenedDialer -> {
                _lastCallError.value = null
                feedback("Opening dialer for $displayName")
                viewModelScope.launch {
                    com.example.data.TelecomDialerHelper.recordCallDedup(
                        context = appContext,
                        number = cleaned,
                        displayName = displayName,
                        callType = "outgoing",
                        timestamp = System.currentTimeMillis(),
                        durationSec = 0L,
                    )
                }
            }
        }
    }

    fun deleteCall(id: Long) {
        val target = callLog.value.firstOrNull { it.id == id }
        viewModelScope.launch {
            db.callDao().deleteById(id)
            if (target != null) {
                com.example.data.TelecomDialerHelper.deleteSystemCallLogEntry(
                    appContext,
                    target.number,
                    target.timestamp,
                )
            }
        }
    }

    fun clearCallLog() {
        viewModelScope.launch { db.callDao().clearAll() }
    }

    fun saveQuickContact(name: String, number: String, label: String = "Mobile") {
        if (name.isBlank() || number.isBlank()) return
        viewModelScope.launch {
            db.quickContactDao().upsert(QuickContact(name = name.trim(), number = number.trim(), label = label))
        }
        feedback("Saved contact $name")
    }

    fun deleteQuickContact(id: Long) {
        viewModelScope.launch { db.quickContactDao().deleteById(id) }
    }

    // --- SMS ---
    fun saveAndSendSms(number: String, body: String, recipientName: String = "", directSend: Boolean = false) {
        val cleanNum = number.trim()
        val cleanBody = body.trim()
        if (cleanNum.isEmpty() || cleanBody.isEmpty()) return
        val name = recipientName.ifBlank {
            quickContacts.value.firstOrNull { it.number.filter(Char::isDigit) == cleanNum.filter(Char::isDigit) }?.name
                ?: cleanNum
        }
        viewModelScope.launch {
            val id = db.smsDao().insert(
                SmsRecord(
                    recipientName = name,
                    recipientNumber = cleanNum,
                    body = cleanBody,
                    isOutgoing = true,
                    isDraft = false,
                    isRead = true,
                    deliveryStatus = if (directSend) "sending" else "composer",
                ),
            )
            if (directSend) {
                val sent = com.example.data.RealSmsSender.sendSms(appContext, id, cleanNum, cleanBody)
                if (!sent) {
                    db.smsDao().updateDeliveryStatus(id, "composer")
                    SystemActionsHelper.openSmsComposer(appContext, cleanNum, cleanBody)
                }
            } else {
                SystemActionsHelper.openSmsComposer(appContext, cleanNum, cleanBody)
            }
        }
        feedback("Message sent to $name")
    }

    fun markSmsThreadRead(number: String) {
        viewModelScope.launch { db.smsDao().markThreadRead(number) }
    }

    fun blockNumber(number: String, label: String = "") {
        val norm = number.filter(Char::isDigit).takeLast(10).ifBlank { number.trim() }
        if (norm.isBlank()) return
        viewModelScope.launch {
            db.blockedNumberDao().block(
                com.example.data.BlockedNumber(
                    normalizedNumber = norm,
                    displayNumber = number.trim(),
                    label = label,
                ),
            )
        }
        feedback("Blocked $number")
    }

    fun unblockNumber(normalized: String) {
        viewModelScope.launch { db.blockedNumberDao().unblock(normalized) }
    }

    fun saveSmsDraft(number: String, body: String) {
        if (body.isBlank()) return
        viewModelScope.launch {
            db.smsDao().insert(
                SmsRecord(
                    recipientName = number.ifBlank { "Draft" },
                    recipientNumber = number.trim(),
                    body = body.trim(),
                    isOutgoing = true,
                    isDraft = true,
                    isRead = true,
                    deliveryStatus = "draft",
                ),
            )
        }
        feedback("Draft saved")
    }

    fun deleteSmsRecord(id: Long) {
        viewModelScope.launch { db.smsDao().deleteById(id) }
    }

    fun deleteSmsThread(number: String) {
        viewModelScope.launch { db.smsDao().deleteThread(number) }
    }

    // --- Notifications ---
    fun clearNotification(key: String) {
        viewModelScope.launch { db.notificationDao().deleteByKey(key) }
    }

    fun clearAllNotifications() {
        viewModelScope.launch { db.notificationDao().clearAll() }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { db.notificationDao().markAllRead() }
    }

    // --- Music Playlists ---
    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            db.playlistDao().upsertPlaylist(
                com.example.data.MusicPlaylist(id = newUniqueId(), name = name.trim()),
            )
        }
    }

    fun deletePlaylist(id: String) {
        viewModelScope.launch {
            db.playlistDao().deleteTracksForPlaylist(id)
            db.playlistDao().deletePlaylist(id)
        }
    }

    fun addTrackToPlaylist(playlistId: String, track: com.example.data.DeviceAudioTrack) {
        viewModelScope.launch {
            db.playlistDao().addTrack(
                com.example.data.PlaylistTrack(
                    playlistId = playlistId,
                    trackUri = track.contentUri.toString(),
                    title = track.title,
                    artist = track.artist,
                ),
            )
        }
        feedback("Added to playlist")
    }

    fun removeTrackFromPlaylist(playlistId: String, trackUri: String) {
        viewModelScope.launch { db.playlistDao().removeTrack(playlistId, trackUri) }
    }

    // --- Calendar ---
    fun saveCalendarEvent(
        id: Long = 0,
        title: String,
        dateIso: String,
        startTime: String,
        endTime: String,
        location: String,
        notes: String,
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            db.calendarDao().upsert(
                CalendarEvent(
                    id = id,
                    title = title.trim(),
                    dateIso = dateIso,
                    startTime = startTime,
                    endTime = endTime,
                    location = location.trim(),
                    notes = notes.trim(),
                ),
            )
        }
        feedback("Saved event $title")
    }

    fun deleteCalendarEvent(id: Long) {
        viewModelScope.launch { db.calendarDao().deleteById(id) }
    }

    fun nextUpcomingEvent(): CalendarEvent? {
        val today = LocalDate.now().toString()
        return calendarEvents.value.firstOrNull { it.dateIso >= today }
    }

    // --- Browser ---
    fun addBookmark(title: String, url: String) {
        if (url.isBlank()) return
        viewModelScope.launch {
            db.browserDao().insertBookmark(BrowserBookmark(title = title.ifBlank { url }, url = url))
        }
        feedback("Bookmark added")
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { db.browserDao().deleteBookmarkById(id) }
    }

    fun recordBrowserHistory(title: String, url: String) {
        if (url.isBlank() || url.startsWith("about:")) return
        viewModelScope.launch {
            db.browserDao().insertHistory(BrowserHistoryEntry(title = title.ifBlank { url }, url = url))
        }
    }

    fun clearBrowserHistory() {
        viewModelScope.launch { db.browserDao().clearHistory() }
    }

    // --- Calculator ---
    fun recordCalc(expression: String, result: String) {
        if (expression.isBlank()) return
        viewModelScope.launch {
            db.calcDao().insert(CalcHistoryEntry(expression = expression, result = result))
        }
    }

    fun clearCalcHistory() {
        viewModelScope.launch { db.calcDao().clearAll() }
    }

    // --- Settings ---
    fun setDarkTheme(v: Boolean) = viewModelScope.launch { settingsStore.setDarkTheme(v) }
    fun setAccent(id: String) = viewModelScope.launch { settingsStore.setAccent(id); feedback("Accent $id") }
    fun setFontChoice(id: String) = viewModelScope.launch { settingsStore.setFontChoice(id) }
    fun setFontScale(v: Float) = viewModelScope.launch { settingsStore.setFontScale(v) }
    fun setHighContrast(v: Boolean) = viewModelScope.launch { settingsStore.setHighContrast(v) }
    fun setBoldText(v: Boolean) = viewModelScope.launch { settingsStore.setBoldText(v) }
    fun setReduceMotion(v: Boolean) = viewModelScope.launch { settingsStore.setReduceMotion(v) }
    fun setHaptics(v: Boolean) = viewModelScope.launch { settingsStore.setHaptics(v) }
    fun setSpeakLabels(v: Boolean) = viewModelScope.launch {
        settingsStore.setSpeakLabels(v)
        if (v) speechAnnouncer.speak("Spoken accessibility labels enabled")
    }
    fun setTileOpacity(v: Float) = viewModelScope.launch { settingsStore.setTileOpacity(v) }
    fun setShowMoreTiles(v: Boolean) = viewModelScope.launch { settingsStore.setShowMoreTiles(v) }
    fun setWallpaperMode(mode: String) = viewModelScope.launch { settingsStore.setWallpaperMode(mode) }
    fun setCustomWallpaper(uri: Uri) = viewModelScope.launch {
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        settingsStore.setCustomWallpaperUri(uri.toString())
    }
    fun setDirectCall(v: Boolean) = viewModelScope.launch { settingsStore.setDirectCall(v) }
    fun setDesktopUserAgent(v: Boolean) = viewModelScope.launch { settingsStore.setDesktopUserAgent(v) }
    fun setBrowserHomeUrl(url: String) = viewModelScope.launch { settingsStore.setBrowserHomeUrl(url) }
    fun setSavedFilesTreeUri(uri: String) = viewModelScope.launch { settingsStore.setFilesTreeUri(uri) }
    fun setUnifiedTileColors(v: Boolean) = viewModelScope.launch { settingsStore.setUnifiedTileColors(v) }
    fun setShowBatteryPercent(v: Boolean) = viewModelScope.launch { settingsStore.setShowBatteryPercent(v) }
    fun setFullScreenEnabled(v: Boolean) = viewModelScope.launch { settingsStore.setFullScreenEnabled(v) }
    fun setLanguageCode(code: String) = viewModelScope.launch { settingsStore.setLanguageCode(code) }
    fun setPinLockEnabled(v: Boolean) = viewModelScope.launch { settingsStore.setPinLockEnabled(v) }
    fun setBiometricEnabled(v: Boolean) = viewModelScope.launch { settingsStore.setBiometricEnabled(v) }
    fun setAutoLockOnResume(v: Boolean) = viewModelScope.launch { settingsStore.setAutoLockOnResume(v) }
    fun toggleLockedHub(route: HubRoute, locked: Boolean) = viewModelScope.launch {
        val current = settings.value.lockedAppIdsCsv.split(',').filter { it.isNotBlank() }.toMutableSet()
        if (locked) current.add(route.key) else current.remove(route.key)
        settingsStore.setLockedAppIdsCsv(current.joinToString(","))
    }

    fun updateHubConfig(route: HubRoute, config: HubAppConfig) = viewModelScope.launch {
        settingsStore.saveHubConfig(route, config)
    }

    fun setShowNavBar(v: Boolean) = viewModelScope.launch { settingsStore.setShowNavBar(v) }
    fun setNavBarHeightDp(dp: Int) = viewModelScope.launch { settingsStore.setNavBarHeightDp(dp) }
    fun setNavBarOpacity(opacity: Float) = viewModelScope.launch { settingsStore.setNavBarOpacity(opacity) }
    fun setNavBarSwapButtons(v: Boolean) = viewModelScope.launch { settingsStore.setNavBarSwapButtons(v) }
    fun setNavBarShowSearch(v: Boolean) = viewModelScope.launch { settingsStore.setNavBarShowSearch(v) }
    fun setNavBarIconStyle(style: String) = viewModelScope.launch { settingsStore.setNavBarIconStyle(style) }

    fun setSelectedRingtoneId(id: String) = viewModelScope.launch { settingsStore.setSelectedRingtoneId(id) }
    fun setSelectedNotificationToneId(id: String) = viewModelScope.launch { settingsStore.setSelectedNotificationToneId(id) }

    fun setWeatherUnitF(v: Boolean) = viewModelScope.launch { settingsStore.setWeatherUnitF(v) }
    fun setWeatherCityOverride(label: String, lat: Double, lon: Double) = viewModelScope.launch {
        settingsStore.setWeatherCityOverride(label, lat, lon)
    }
    fun setCustomTvChannelsJson(json: String) = viewModelScope.launch { settingsStore.setCustomTvChannelsJson(json) }
    fun setCustomRadioStationsJson(json: String) = viewModelScope.launch { settingsStore.setCustomRadioStationsJson(json) }

    fun refreshAndroidSnapshot() {
        _androidSnapshot.value = AndroidSystemReader.readSnapshot(appContext)
    }

    fun setStreamVolume(stream: Int, ratio: Float) {
        AndroidSystemReader.setStreamVolumeRatio(appContext, stream, ratio)
        refreshAndroidSnapshot()
    }

    fun newUniqueId(): String = UUID.randomUUID().toString()

    override fun onCleared() {
        super.onCleared()
        speechAnnouncer.shutdown()
    }
}
