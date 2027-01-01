package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CallStateBridge
import com.example.data.HubAppConfig
import com.example.data.HubRoute
import com.example.data.HubSettingsDialog
import com.example.data.SecurityManager
import com.example.ui.MetroViewModel
import com.example.ui.components.Wp8ActionCenterShade
import com.example.ui.components.Wp8CapacitiveNavBar
import com.example.ui.components.Wp8UniversalSearchOverlay
import com.example.ui.screens.ActiveCallOverlay
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.CortanaScreen
import com.example.ui.screens.ExplorerBrowserScreen
import com.example.ui.screens.FacebookHubScreen
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.HomeAndAppsPager
import com.example.ui.screens.MusicPlayerScreen
import com.example.ui.screens.NotificationCenterScreen
import com.example.ui.screens.PhoneScreen
import com.example.ui.screens.PhotosScreen
import com.example.ui.screens.PinLockOverlay
import com.example.ui.screens.RadioScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmsScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.screens.TvPlayerScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.WeatherScreen
import com.example.ui.screens.WhatsAppHubScreen
import com.example.ui.screens.YouTubeHubScreen
import com.example.ui.theme.MetroPhoneTheme
import com.example.ui.theme.accentById

class MainActivity : ComponentActivity() {
    private val viewModel: MetroViewModel by viewModels()

    @OptIn(ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val hubConfigs by viewModel.hubConfigs.collectAsStateWithLifecycle()
            val androidSnapshot by viewModel.androidSnapshot.collectAsStateWithLifecycle()
            val tiles by viewModel.tiles.collectAsStateWithLifecycle()
            val apps by viewModel.installedApps.collectAsStateWithLifecycle()
            val callLog by viewModel.callLog.collectAsStateWithLifecycle()
            val smsMessages by viewModel.smsMessages.collectAsStateWithLifecycle()
            val blockedNumbers by viewModel.blockedNumbers.collectAsStateWithLifecycle()
            val musicPlaylists by viewModel.musicPlaylists.collectAsStateWithLifecycle()
            val playlistTracks by viewModel.playlistTracks.collectAsStateWithLifecycle()
            val notifications by viewModel.notifications.collectAsStateWithLifecycle()
            val activeCall by CallStateBridge.activeCall.collectAsStateWithLifecycle()
            val events by viewModel.calendarEvents.collectAsStateWithLifecycle()
            val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
            val browserHistory by viewModel.browserHistory.collectAsStateWithLifecycle()
            val calcHistory by viewModel.calcHistory.collectAsStateWithLifecycle()
            val quickContacts by viewModel.quickContacts.collectAsStateWithLifecycle()
            val deviceContacts by viewModel.deviceContacts.collectAsStateWithLifecycle()
            val currentRoute by viewModel.currentRoute.collectAsStateWithLifecycle()
            val isDefaultLauncher by viewModel.isDefaultLauncher.collectAsStateWithLifecycle()
            val isDefaultDialer by viewModel.isDefaultDialer.collectAsStateWithLifecycle()
            val isDefaultSms by viewModel.isDefaultSms.collectAsStateWithLifecycle()
            val defaultLauncherLabel by viewModel.defaultLauncherLabel.collectAsStateWithLifecycle()
            val smsPrefill by viewModel.smsPrefillNumber.collectAsStateWithLifecycle()
            val phonePrefill by viewModel.phonePrefillNumber.collectAsStateWithLifecycle()
            val lastCallError by viewModel.lastCallError.collectAsStateWithLifecycle()
            val browserPendingUrl by viewModel.browserPendingUrl.collectAsStateWithLifecycle()
            val pendingVideoUrl by viewModel.pendingVideoUrl.collectAsStateWithLifecycle()
            val pendingAudioUri by viewModel.pendingAudioUri.collectAsStateWithLifecycle()
            val pendingCortanaPrompt by viewModel.pendingCortanaPrompt.collectAsStateWithLifecycle()
            val mediaChromeHidden by viewModel.mediaChromeHidden.collectAsStateWithLifecycle()
            val weatherData by viewModel.weatherData.collectAsStateWithLifecycle()
            val photoPreviews by viewModel.photoPreviews.collectAsStateWithLifecycle()

            LaunchedEffect(settings.fullScreenEnabled) {
                applyFullScreen(settings.fullScreenEnabled)
            }

            LaunchedEffect(activeCall != null) {
                val showOverLock = activeCall != null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    setShowWhenLocked(showOverLock)
                    setTurnScreenOn(showOverLock)
                } else {
                    @Suppress("DEPRECATION")
                    if (showOverLock) {
                        window.addFlags(
                            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
                        )
                    } else {
                        window.clearFlags(
                            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
                        )
                    }
                }
            }

            var editingHubSettings by remember { mutableStateOf<HubRoute?>(null) }
            var showActionCenter by remember { mutableStateOf(false) }
            var showUniversalSearch by remember { mutableStateOf(false) }
            var unlockedRoutes by remember { mutableStateOf<Set<HubRoute>>(emptySet()) }
            var appUnlockedThisSession by remember { mutableStateOf(true) }

            val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
            androidx.compose.runtime.DisposableEffect(lifecycleOwner, settings.pinLockEnabled, settings.autoLockOnResume) {
                val obs = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP && settings.pinLockEnabled && settings.autoLockOnResume) {
                        appUnlockedThisSession = false
                        unlockedRoutes = emptySet()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
            }

            val lockedRouteSet = remember(settings.lockedAppIdsCsv) {
                settings.lockedAppIdsCsv.split(',').filter { it.isNotBlank() }.mapNotNull { HubRoute.fromKey(it) }.toSet()
            }
            val needsAppUnlock = settings.pinLockEnabled && settings.autoLockOnResume && !appUnlockedThisSession && SecurityManager.hasPinSet(this@MainActivity)
            val needsHubUnlock = settings.pinLockEnabled && currentRoute in lockedRouteSet && currentRoute !in unlockedRoutes && SecurityManager.hasPinSet(this@MainActivity)
            val unreadNotifCount = remember(notifications, callLog, smsMessages) {
                notifications.count { !it.isRead } +
                    callLog.count { it.callType == "missed" } +
                    smsMessages.count { !it.isOutgoing && !it.isRead }
            }

            MetroPhoneTheme(
                isDark = settings.isDarkTheme,
                accentId = settings.accentId,
                fontChoice = settings.fontChoice,
                fontScale = settings.fontScale,
                highContrast = settings.highContrast,
                boldText = settings.boldText,
                tileOpacity = settings.tileOpacity,
                reduceMotion = settings.reduceMotion,
                hapticsEnabled = settings.hapticsEnabled,
                speakLabels = settings.speakLabels,
            ) {
                val unifiedAccent = accentById(settings.accentId).color

                Surface(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Main hub content area consuming navigation bar inset (owned by WP8 bottom nav bar)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .consumeWindowInsets(WindowInsets.navigationBars),
                            ) {
                                Crossfade(targetState = currentRoute, label = "metro_hub_nav") { route ->
                                    when (route) {
                                        HubRoute.HOME -> HomeAndAppsPager(
                                            settings = settings,
                                            hubConfigs = hubConfigs,
                                            androidSnapshot = androidSnapshot,
                                            tiles = tiles,
                                            apps = apps,
                                            smsMessages = smsMessages,
                                            callLog = callLog,
                                            events = events,
                                            notifications = notifications,
                                            weatherData = weatherData,
                                            photoPreviews = photoPreviews,
                                            onTileClick = { viewModel.launchTile(it) },
                                            onTileResize = { viewModel.cycleTileSize(it) },
                                            onTileMove = { tile, dir -> viewModel.moveTile(tile, dir) },
                                            onTileUnpin = { viewModel.unpinTile(it) },
                                            onAppClick = { viewModel.launchApp(it) },
                                            onPinApp = { viewModel.pinApp(it) },
                                            isPinned = { viewModel.isPinned(it) },
                                            onOpenSettings = { viewModel.navigateTo(HubRoute.SETTINGS) },
                                            onRefreshApps = { viewModel.refreshInstalledApps() },
                                        )

                                        HubRoute.PHONE -> PhoneScreen(
                                            callLog = callLog,
                                            quickContacts = quickContacts,
                                            deviceContacts = deviceContacts,
                                            directCallEnabled = settings.directCallEnabled,
                                            isDefaultDialer = isDefaultDialer,
                                            prefillNumber = phonePrefill,
                                            callError = lastCallError,
                                            hubColor = hubConfigs.resolvedColor(HubRoute.PHONE, settings.accentId, settings.unifiedTileColors),
                                            playDtmf = hubConfigs.phone.optionA,
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onOpenHubSettings = { editingHubSettings = HubRoute.PHONE },
                                            onConsumePrefill = { viewModel.clearPhonePrefill() },
                                            onClearError = { viewModel.clearLastCallError() },
                                            onSyncSystemCallLog = { viewModel.syncSystemCallLog() },
                                            onOpenContactsHub = { viewModel.navigateTo(HubRoute.CONTACTS) },
                                            onRefreshRoleStatus = { viewModel.refreshLauncherStatus() },
                                            onCall = { num, name -> viewModel.placeCall(num, name) },
                                            onMessage = { num -> viewModel.openSmsFor(num) },
                                            onDeleteCall = { viewModel.deleteCall(it) },
                                            onClearHistory = { viewModel.clearCallLog() },
                                            onSaveQuickContact = { name, num, label -> viewModel.saveQuickContact(name, num, label) },
                                            onDeleteQuickContact = { viewModel.deleteQuickContact(it) },
                                            onRefreshDeviceContacts = { viewModel.refreshDeviceContacts() },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.SMS -> SmsScreen(
                                            messages = smsMessages,
                                            blockedNumbers = blockedNumbers,
                                            prefillNumber = smsPrefill,
                                            hubColor = hubConfigs.resolvedColor(HubRoute.SMS, settings.accentId, settings.unifiedTileColors),
                                            outlinedBubbles = hubConfigs.sms.optionB,
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onOpenHubSettings = { editingHubSettings = HubRoute.SMS },
                                            onConsumePrefill = { viewModel.clearSmsPrefill() },
                                            onSendSms = { num, body, name, direct -> viewModel.saveAndSendSms(num, body, name, direct) },
                                            onSaveDraft = { num, body -> viewModel.saveSmsDraft(num, body) },
                                            onMarkThreadRead = { viewModel.markSmsThreadRead(it) },
                                            onBlockNumber = { num, label -> viewModel.blockNumber(num, label) },
                                            onUnblockNumber = { viewModel.unblockNumber(it) },
                                            onDeleteRecord = { viewModel.deleteSmsRecord(it) },
                                            onDeleteThread = { viewModel.deleteSmsThread(it) },
                                            onCallNumber = { num -> viewModel.placeCall(num) },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.CONTACTS -> ContactsScreen(
                                            hubColor = hubConfigs.resolvedColor(HubRoute.CONTACTS, settings.accentId, settings.unifiedTileColors),
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onCall = { num, name -> viewModel.placeCall(num, name) },
                                            onMessage = { num -> viewModel.openSmsFor(num) },
                                            onOpenHubSettings = { editingHubSettings = HubRoute.CONTACTS },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.NOTIFICATIONS -> NotificationCenterScreen(
                                            notifications = notifications,
                                            missedCalls = callLog.filter { it.callType == "missed" },
                                            unreadSms = smsMessages.filter { !it.isOutgoing && !it.isRead },
                                            hubColor = hubConfigs.resolvedColor(HubRoute.NOTIFICATIONS, settings.accentId, settings.unifiedTileColors),
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onClearOne = { viewModel.clearNotification(it) },
                                            onClearAll = { viewModel.clearAllNotifications() },
                                            onMarkAllRead = { viewModel.markAllNotificationsRead() },
                                            onOpenPhone = { viewModel.navigateTo(HubRoute.PHONE) },
                                            onOpenSms = { viewModel.navigateTo(HubRoute.SMS) },
                                            onOpenHubSettings = { editingHubSettings = HubRoute.NOTIFICATIONS },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.BROWSER -> ExplorerBrowserScreen(
                                            bookmarks = bookmarks,
                                            history = browserHistory,
                                            desktopUserAgent = settings.desktopUserAgent || hubConfigs.browser.optionB,
                                            hubColor = hubConfigs.resolvedColor(HubRoute.BROWSER, settings.accentId, settings.unifiedTileColors),
                                            enableJs = hubConfigs.browser.optionA,
                                            showProgressBar = hubConfigs.browser.optionC,
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onOpenHubSettings = { editingHubSettings = HubRoute.BROWSER },
                                            pendingUrl = browserPendingUrl,
                                            onConsumePendingUrl = { viewModel.consumeBrowserPendingUrl() },
                                            onAddBookmark = { title, url -> viewModel.addBookmark(title, url) },
                                            onDeleteBookmark = { viewModel.deleteBookmark(it) },
                                            onRecordHistory = { title, url -> viewModel.recordBrowserHistory(title, url) },
                                            onClearHistory = { viewModel.clearBrowserHistory() },
                                            onToggleDesktopUa = { viewModel.setDesktopUserAgent(it) },
                                            onPlayInVideoPlayer = { url -> viewModel.openVideoUrl(url) },
                                            onMediaChromeHiddenChanged = { viewModel.setMediaChromeHidden(it) },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.FACEBOOK -> FacebookHubScreen(
                                            hubColor = hubConfigs.resolvedColor(HubRoute.FACEBOOK, settings.accentId, settings.unifiedTileColors),
                                            showNavBar = hubConfigs.facebook.optionA,
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onOpenHubSettings = { editingHubSettings = HubRoute.FACEBOOK },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.YOUTUBE -> YouTubeHubScreen(
                                            hubColor = hubConfigs.resolvedColor(HubRoute.YOUTUBE, settings.accentId, settings.unifiedTileColors),
                                            showNavBar = hubConfigs.youtube.optionA,
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onMediaChromeHiddenChanged = { viewModel.setMediaChromeHidden(it) },
                                            onOpenHubSettings = { editingHubSettings = HubRoute.YOUTUBE },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.CALENDAR -> CalendarScreen(
                                            events = events,
                                            hubColor = hubConfigs.resolvedColor(HubRoute.CALENDAR, settings.accentId, settings.unifiedTileColors),
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onOpenHubSettings = { editingHubSettings = HubRoute.CALENDAR },
                                            onSaveEvent = { title, date, start, end, loc, notes ->
                                                viewModel.saveCalendarEvent(0, title, date, start, end, loc, notes)
                                            },
                                            onDeleteEvent = { viewModel.deleteCalendarEvent(it) },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.FILES -> FilesScreen(
                                            savedTreeUri = settings.savedFilesTreeUri,
                                            hubColor = hubConfigs.resolvedColor(HubRoute.FILES, settings.accentId, settings.unifiedTileColors),
                                            showHiddenFiles = hubConfigs.files.optionA,
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onOpenAudioUri = { viewModel.openAudioUri(it) },
                                            onOpenVideoUrl = { viewModel.openVideoUrl(it) },
                                            onOpenHubSettings = { editingHubSettings = HubRoute.FILES },
                                            onSaveTreeUri = { viewModel.setSavedFilesTreeUri(it) },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.CALCULATOR -> CalculatorScreen(
                                            history = calcHistory,
                                            hubColor = hubConfigs.resolvedColor(HubRoute.CALCULATOR, settings.accentId, settings.unifiedTileColors),
                                            saveHistory = hubConfigs.calculator.optionA,
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onOpenHubSettings = { editingHubSettings = HubRoute.CALCULATOR },
                                            onRecordCalc = { expr, res -> viewModel.recordCalc(expr, res) },
                                            onClearHistory = { viewModel.clearCalcHistory() },
                                            onSpeakResult = { viewModel.speakIfEnabled(it) },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.SETTINGS -> SettingsScreen(
                                            settings = settings,
                                            hubColor = hubConfigs.resolvedColor(HubRoute.SETTINGS, settings.accentId, settings.unifiedTileColors),
                                            androidSnapshot = androidSnapshot,
                                            isDefaultLauncher = isDefaultLauncher,
                                            isDefaultDialer = isDefaultDialer,
                                            isDefaultSms = isDefaultSms,
                                            currentDefaultLauncherLabel = defaultLauncherLabel,
                                            onRefreshLauncherStatus = { viewModel.refreshLauncherStatus() },
                                            onRefreshAndroidSnapshot = { viewModel.refreshAndroidSnapshot() },
                                            onSetStreamVolume = { stream, ratio -> viewModel.setStreamVolume(stream, ratio) },
                                            onDarkTheme = { viewModel.setDarkTheme(it) },
                                            onAccent = { viewModel.setAccent(it) },
                                            onUnifiedTileColors = { viewModel.setUnifiedTileColors(it) },
                                            onShowBatteryPercent = { viewModel.setShowBatteryPercent(it) },
                                            onFullScreenEnabled = { viewModel.setFullScreenEnabled(it) },
                                            onFontChoice = { viewModel.setFontChoice(it) },
                                            onFontScale = { viewModel.setFontScale(it) },
                                            onHighContrast = { viewModel.setHighContrast(it) },
                                            onBoldText = { viewModel.setBoldText(it) },
                                            onReduceMotion = { viewModel.setReduceMotion(it) },
                                            onHaptics = { viewModel.setHaptics(it) },
                                            onSpeakLabels = { viewModel.setSpeakLabels(it) },
                                            onTileOpacity = { viewModel.setTileOpacity(it) },
                                            onShowMoreTiles = { viewModel.setShowMoreTiles(it) },
                                            onWallpaperMode = { viewModel.setWallpaperMode(it) },
                                            onPickCustomWallpaper = { viewModel.setCustomWallpaper(it) },
                                            onDirectCall = { viewModel.setDirectCall(it) },
                                            onDesktopUa = { viewModel.setDesktopUserAgent(it) },
                                            onResetTiles = { viewModel.resetTilesToDefault() },
                                            onOpenHubSettings = { editingHubSettings = HubRoute.SETTINGS },
                                            hubConfigs = hubConfigs,
                                            onLanguageSelected = { viewModel.setLanguageCode(it) },
                                            onPinLockChanged = { viewModel.setPinLockEnabled(it) },
                                            onBiometricChanged = { viewModel.setBiometricEnabled(it) },
                                            onAutoLockChanged = { viewModel.setAutoLockOnResume(it) },
                                            onToggleLockedHub = { r, locked -> viewModel.toggleLockedHub(r, locked) },
                                            onShowNavBar = { viewModel.setShowNavBar(it) },
                                            onNavBarHeightDp = { viewModel.setNavBarHeightDp(it) },
                                            onNavBarOpacity = { viewModel.setNavBarOpacity(it) },
                                            onNavBarSwapButtons = { viewModel.setNavBarSwapButtons(it) },
                                            onNavBarShowSearch = { viewModel.setNavBarShowSearch(it) },
                                            onNavBarIconStyle = { viewModel.setNavBarIconStyle(it) },
                                            onSelectedRingtoneId = { viewModel.setSelectedRingtoneId(it) },
                                            onSelectedNotificationToneId = { viewModel.setSelectedNotificationToneId(it) },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.CORTANA -> CortanaScreen(
                                            hubColor = hubConfigs.resolvedColor(HubRoute.CORTANA, settings.accentId, settings.unifiedTileColors),
                                            installedApps = apps,
                                            autoSpeak = hubConfigs.cortana.optionA,
                                            showAnimatedRing = hubConfigs.cortana.optionB,
                                            voiceEnabled = hubConfigs.cortana.optionC,
                                            showBatteryPercent = settings.showBatteryPercent,
                                            pendingPrompt = pendingCortanaPrompt,
                                            onConsumePendingPrompt = { viewModel.consumePendingCortanaPrompt() },
                                            onOpenHub = { viewModel.navigateTo(it) },
                                            onSpeakReply = { viewModel.speakText(it) },
                                            onOpenHubSettings = { editingHubSettings = HubRoute.CORTANA },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.VIDEO -> VideoPlayerScreen(
                                            hubColor = hubConfigs.resolvedColor(HubRoute.VIDEO, settings.accentId, settings.unifiedTileColors),
                                            autoPlay = hubConfigs.video.optionA,
                                            defaultLoop = hubConfigs.video.optionB,
                                            defaultMuted = hubConfigs.video.optionC,
                                            showBatteryPercent = settings.showBatteryPercent,
                                            pendingVideoUrl = pendingVideoUrl,
                                            onConsumePendingVideoUrl = { viewModel.consumePendingVideoUrl() },
                                            onMediaChromeHiddenChanged = { viewModel.setMediaChromeHidden(it) },
                                            onOpenHubSettings = { editingHubSettings = HubRoute.VIDEO },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.MUSIC -> MusicPlayerScreen(
                                            hubColor = hubConfigs.resolvedColor(HubRoute.MUSIC, settings.accentId, settings.unifiedTileColors),
                                            playlists = musicPlaylists,
                                            playlistTracks = playlistTracks,
                                            autoPlayNext = hubConfigs.music.optionA,
                                            defaultShuffle = hubConfigs.music.optionB,
                                            defaultRepeatAll = hubConfigs.music.optionC,
                                            showBatteryPercent = settings.showBatteryPercent,
                                            pendingAudioUri = pendingAudioUri,
                                            onConsumePendingAudioUri = { viewModel.consumePendingAudioUri() },
                                            onCreatePlaylist = { viewModel.createPlaylist(it) },
                                            onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                            onAddTrackToPlaylist = { plId, tr -> viewModel.addTrackToPlaylist(plId, tr) },
                                            onRemoveTrackFromPlaylist = { plId, uri -> viewModel.removeTrackFromPlaylist(plId, uri) },
                                            onOpenHubSettings = { editingHubSettings = HubRoute.MUSIC },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.WHATSAPP -> WhatsAppHubScreen(
                                            hubColor = hubConfigs.resolvedColor(HubRoute.WHATSAPP, settings.accentId, settings.unifiedTileColors),
                                            showNavBar = hubConfigs.whatsapp.optionA,
                                            defaultDesktopMode = hubConfigs.whatsapp.optionB,
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onOpenHubSettings = { editingHubSettings = HubRoute.WHATSAPP },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.PHOTOS -> PhotosScreen(
                                            hubColor = hubConfigs.resolvedColor(HubRoute.PHOTOS, settings.accentId, settings.unifiedTileColors),
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onPhotosLoaded = { viewModel.setPhotoPreviews(it) },
                                            onSetStartWallpaper = { viewModel.setCustomWallpaper(it) },
                                            onOpenHubSettings = { editingHubSettings = HubRoute.PHOTOS },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.WEATHER -> WeatherScreen(
                                            hubColor = hubConfigs.resolvedColor(HubRoute.WEATHER, settings.accentId, settings.unifiedTileColors),
                                            useFahrenheit = settings.weatherUnitF,
                                            weatherData = weatherData,
                                            savedCityLabel = settings.weatherCityLabel,
                                            savedCityLat = settings.weatherCityLat.toDouble(),
                                            savedCityLon = settings.weatherCityLon.toDouble(),
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onToggleUnit = { viewModel.setWeatherUnitF(it) },
                                            onWeatherUpdated = { viewModel.setWeatherData(it) },
                                            onSaveCityOverride = { label, lat, lon -> viewModel.setWeatherCityOverride(label, lat, lon) },
                                            onOpenHubSettings = { editingHubSettings = HubRoute.WEATHER },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.TV -> TvPlayerScreen(
                                            hubColor = hubConfigs.resolvedColor(HubRoute.TV, settings.accentId, settings.unifiedTileColors),
                                            customChannelsJson = settings.customTvChannelsJson,
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onSaveCustomChannelsJson = { viewModel.setCustomTvChannelsJson(it) },
                                            onMediaChromeHiddenChanged = { viewModel.setMediaChromeHidden(it) },
                                            onOpenHubSettings = { editingHubSettings = HubRoute.TV },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.STORE -> StoreScreen(
                                            hubColor = hubConfigs.resolvedColor(HubRoute.STORE, settings.accentId, settings.unifiedTileColors),
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onOpenHubSettings = { editingHubSettings = HubRoute.STORE },
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.RADIO -> RadioScreen(
                                            hubColor = hubConfigs.resolvedColor(HubRoute.RADIO, settings.accentId, settings.unifiedTileColors),
                                            customStationsJson = settings.customRadioStationsJson,
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onSaveCustomStationsJson = { viewModel.setCustomRadioStationsJson(it) },
                                            onOpenHubSettings = { editingHubSettings = HubRoute.RADIO },
                                            onBack = { viewModel.navigateHome() },
                                        )
                                    }
                                }

                                // Top edge pull-down sensor strip to swipe open WP8 Action Center from ANY screen!
                                var dragAccum by remember { mutableFloatStateOf(0f) }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .windowInsetsPadding(WindowInsets.statusBars)
                                        .height(32.dp)
                                        .pointerInput(Unit) {
                                            detectVerticalDragGestures(
                                                onDragStart = { dragAccum = 0f },
                                                onVerticalDrag = { _, dragAmount ->
                                                    dragAccum += dragAmount
                                                    if (dragAccum > 36f && !showActionCenter) {
                                                        showActionCenter = true
                                                        viewModel.feedback("Quick actions")
                                                    }
                                                },
                                            )
                                        },
                                )
                            }

                            // Persistent Nokia Lumia Windows Phone 8 Capacitive Navigation Bar (auto-fades during video playback)
                            androidx.compose.animation.AnimatedVisibility(
                                visible = settings.showNavBar && !mediaChromeHidden,
                                enter = androidx.compose.animation.fadeIn(),
                                exit = androidx.compose.animation.fadeOut(),
                            ) {
                                Wp8CapacitiveNavBar(
                                    onBack = {
                                        viewModel.feedback("back")
                                        when {
                                            activeCall != null -> Unit
                                            showUniversalSearch -> showUniversalSearch = false
                                            showActionCenter -> showActionCenter = false
                                            editingHubSettings != null -> editingHubSettings = null
                                            else -> onBackPressedDispatcher.onBackPressed()
                                        }
                                    },
                                    onHome = {
                                        showUniversalSearch = false
                                        showActionCenter = false
                                        editingHubSettings = null
                                        viewModel.navigateHome()
                                    },
                                    onSearch = {
                                        showActionCenter = false
                                        viewModel.feedback("search")
                                        showUniversalSearch = !showUniversalSearch
                                    },
                                    heightDp = settings.navBarHeightDp,
                                    opacity = settings.navBarOpacity,
                                    swapButtons = settings.navBarSwapButtons,
                                    showSearch = settings.navBarShowSearch,
                                    iconStyle = settings.navBarIconStyle,
                                )
                            }
                        }

                        // Pull-down swipeable WP8 Action Center / Quick Icons Bar
                        Wp8ActionCenterShade(
                            visible = showActionCenter,
                            androidSnapshot = androidSnapshot,
                            showBatteryPercent = settings.showBatteryPercent,
                            unreadNotificationCount = unreadNotifCount,
                            onRefreshSnapshot = { viewModel.refreshAndroidSnapshot() },
                            onSetStreamVolume = { stream, ratio -> viewModel.setStreamVolume(stream, ratio) },
                            onOpenHub = { viewModel.navigateTo(it) },
                            onDismiss = { showActionCenter = false },
                        )

                        // Universal WP8 Search Overlay triggered by bottom Search capacitive key
                        Wp8UniversalSearchOverlay(
                            visible = showUniversalSearch,
                            apps = apps,
                            contacts = quickContacts + deviceContacts,
                            events = events,
                            bookmarks = bookmarks,
                            onLaunchApp = { viewModel.launchApp(it) },
                            onCallNumber = { num, name -> viewModel.placeCall(num, name) },
                            onSearchWeb = { query -> viewModel.openBrowserUrl(query) },
                            onOpenHub = { viewModel.navigateTo(it) },
                            onDismiss = { showUniversalSearch = false },
                        )

                        // Per-app customizable settings & color modal for EVERY built-in hub
                        editingHubSettings?.let { target ->
                            val cfg = hubConfigs.forHub(target)
                            val options = hubOptionsFor(target, cfg)
                            HubSettingsDialog(
                                hubTitle = target.label,
                                route = target,
                                config = cfg,
                                unifiedAccentColor = unifiedAccent,
                                optionLabels = options,
                                onColorSelected = { newColor ->
                                    viewModel.updateHubConfig(target, cfg.copy(colorId = newColor))
                                },
                                onToggleOption = { idx, value ->
                                    val updated = when (idx) {
                                        0 -> cfg.copy(optionA = value)
                                        1 -> cfg.copy(optionB = value)
                                        else -> cfg.copy(optionC = value)
                                    }
                                    viewModel.updateHubConfig(target, updated)
                                    if (target == HubRoute.PHONE && idx == 2) {
                                        viewModel.setDirectCall(value)
                                    } else if (target == HubRoute.BROWSER && idx == 1) {
                                        viewModel.setDesktopUserAgent(value)
                                    }
                                },
                                onDismiss = { editingHubSettings = null },
                            )
                        }

                        // Real Android Telecom Active Call UI (only renders when a live Telecom Call exists)
                        activeCall?.let { liveCall ->
                            ActiveCallOverlay(
                                callState = liveCall,
                                accentColor = unifiedAccent,
                            )
                        }

                        // PIN / Biometric lock overlay for locked hubs or auto-lock on resume
                        if (needsAppUnlock) {
                            PinLockOverlay(
                                title = "Unlock Windows Phone 1020",
                                accentColor = unifiedAccent,
                                biometricEnabled = settings.biometricEnabled,
                                allowCancel = false,
                                onUnlocked = { appUnlockedThisSession = true },
                            )
                        } else if (needsHubUnlock) {
                            PinLockOverlay(
                                title = "Unlock ${currentRoute.label}",
                                accentColor = unifiedAccent,
                                biometricEnabled = settings.biometricEnabled,
                                allowCancel = true,
                                onUnlocked = { unlockedRoutes = unlockedRoutes + currentRoute },
                                onCancel = { viewModel.navigateHome() },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyFullScreen(viewModel.settings.value.fullScreenEnabled)
        }
    }

    private fun applyFullScreen(enabled: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (enabled) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        intent ?: return
        val action = intent.action ?: return
        val data = intent.data
        when {
            action == Intent.ACTION_DIAL || (action == Intent.ACTION_VIEW && data?.scheme == "tel") -> {
                val telNum = data?.schemeSpecificPart.orEmpty()
                if (telNum.isNotBlank()) {
                    viewModel.openDialerFor(telNum)
                } else {
                    viewModel.navigateTo(HubRoute.PHONE)
                }
            }
            (action == Intent.ACTION_SENDTO || action == Intent.ACTION_SEND) &&
                data?.scheme in setOf("sms", "smsto", "mms", "mmsto") -> {
                val number = data?.schemeSpecificPart?.substringBefore('?').orEmpty()
                viewModel.openSmsFor(number)
            }
            action == Intent.ACTION_VIEW && (intent.type?.startsWith("audio/") == true || data?.scheme == "content" && intent.type?.startsWith("audio") == true) -> {
                if (data != null) viewModel.openAudioUri(data)
            }
            action == Intent.ACTION_VIEW && (intent.type?.startsWith("video/") == true || data?.scheme == "content" && intent.type?.startsWith("video") == true) -> {
                if (data != null) viewModel.openVideoUrl(data.toString())
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshLauncherStatus()
        viewModel.refreshInstalledApps()
        viewModel.refreshAndroidSnapshot()
        viewModel.refreshPhotoPreviews()
        viewModel.refreshWeatherTileIfPossible()
        applyFullScreen(viewModel.settings.value.fullScreenEnabled)
    }
}

private fun hubOptionsFor(route: HubRoute, cfg: HubAppConfig): List<Triple<String, String, Boolean>> = when (route) {
    HubRoute.PHONE -> listOf(
        Triple("Dialpad DTMF tones", "Play classic touch-tone sound on keypress", cfg.optionA),
        Triple("Show SIM / carrier on Start tile", "Displays 'No SIM' or carrier name just like Nokia Lumia 920", cfg.optionB),
        Triple("Direct calling", "Immediately dial using CALL_PHONE permission", cfg.optionC),
    )
    HubRoute.SMS -> listOf(
        Triple("Show message timestamps", "Display date and time beneath each bubble", cfg.optionA),
        Triple("Outlined message bubbles", "Minimalist crisp Metro border style", cfg.optionB),
    )
    HubRoute.BROWSER -> listOf(
        Triple("Enable JavaScript", "Required by most interactive websites", cfg.optionA),
        Triple("Desktop site mode", "Request full desktop web pages", cfg.optionB),
        Triple("Show loading progress bar", "Display thin accent progress line while loading", cfg.optionC),
    )
    HubRoute.FACEBOOK -> listOf(
        Triple("Show bottom navigation bar", "Back/Forward controls below built-in Facebook", cfg.optionA),
    )
    HubRoute.YOUTUBE -> listOf(
        Triple("Show bottom navigation bar", "Back/Forward controls below video player", cfg.optionA),
    )
    HubRoute.CALENDAR -> listOf(
        Triple("Live upcoming event preview", "Show next scheduled event on Start tile", cfg.optionA),
        Triple("Start week on Monday", "European calendar grid layout", cfg.optionB),
    )
    HubRoute.FILES -> listOf(
        Triple("Show hidden dotfiles", "Include filenames starting with '.'", cfg.optionA),
        Triple("Keep folders on top", "Group directories above files", cfg.optionB),
    )
    HubRoute.CALCULATOR -> listOf(
        Triple("Auto-save to history", "Record every evaluated expression", cfg.optionA),
        Triple("Haptic keypad taps", "Subtle vibration when tapping keys", cfg.optionB),
    )
    HubRoute.SETTINGS -> emptyList()
    HubRoute.CORTANA -> listOf(
        Triple("Auto-speak replies", "Read Cortana replies aloud with Text-to-Speech", cfg.optionA),
        Triple("Animated ring", "Pulse the assistant ring when idle or listening", cfg.optionB),
        Triple("Voice input", "Enable microphone speech recognition button", cfg.optionC),
    )
    HubRoute.VIDEO -> listOf(
        Triple("Auto-play on open", "Start playback as soon as a video loads", cfg.optionA),
        Triple("Loop playback", "Replay the active video automatically", cfg.optionB),
        Triple("Start muted", "Open videos with audio muted by default", cfg.optionC),
    )
    HubRoute.MUSIC -> listOf(
        Triple("Auto-play next song", "Continue playing through your phone library", cfg.optionA),
        Triple("Shuffle by default", "Play songs in random order", cfg.optionB),
        Triple("Repeat all by default", "Loop the song list after the last track", cfg.optionC),
    )
    HubRoute.WHATSAPP -> listOf(
        Triple("Show bottom navigation bar", "Back/Forward controls below built-in WhatsApp", cfg.optionA),
        Triple("Desktop web mode", "Required for QR code and phone-number login", cfg.optionB),
    )
    HubRoute.CONTACTS -> listOf(
        Triple("Show favorites first", "Pin starred contacts to the top of People", cfg.optionA),
        Triple("Show contact photos", "Display Android contact avatars", cfg.optionB),
    )
    HubRoute.NOTIFICATIONS -> listOf(
        Triple("Show timestamps", "Display time next to each notification", cfg.optionA),
    )
    HubRoute.PHOTOS -> listOf(
        Triple("Live tile slideshow", "Cycle real phone photos on the Start screen tile", cfg.optionA),
    )
    HubRoute.WEATHER -> listOf(
        Triple("Use Fahrenheit (°F)", "Switch between °C and °F", cfg.optionA),
    )
    HubRoute.TV -> listOf(
        Triple("Auto-hide controls", "Fade bars and text 2 seconds after playing", cfg.optionA),
    )
    HubRoute.STORE -> listOf(
        Triple("Show installed badges", "Detect already-installed Android apps", cfg.optionA),
    )
    HubRoute.RADIO -> listOf(
        Triple("Stream in background", "Keep playing radio when browsing stations", cfg.optionA),
    )
    HubRoute.HOME -> emptyList()
}
