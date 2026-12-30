package com.example

import android.os.Bundle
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.HubAppConfig
import com.example.data.HubRoute
import com.example.data.HubSettingsDialog
import com.example.ui.MetroViewModel
import com.example.ui.components.Wp8ActionCenterShade
import com.example.ui.components.Wp8CapacitiveNavBar
import com.example.ui.components.Wp8UniversalSearchOverlay
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CortanaScreen
import com.example.ui.screens.ExplorerBrowserScreen
import com.example.ui.screens.FacebookHubScreen
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.HomeAndAppsPager
import com.example.ui.screens.PhoneScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmsScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.YouTubeHubScreen
import com.example.ui.theme.MetroPhoneTheme
import com.example.ui.theme.accentById

class MainActivity : ComponentActivity() {
    private val viewModel: MetroViewModel by viewModels()

    @OptIn(ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val hubConfigs by viewModel.hubConfigs.collectAsStateWithLifecycle()
            val androidSnapshot by viewModel.androidSnapshot.collectAsStateWithLifecycle()
            val tiles by viewModel.tiles.collectAsStateWithLifecycle()
            val apps by viewModel.installedApps.collectAsStateWithLifecycle()
            val callLog by viewModel.callLog.collectAsStateWithLifecycle()
            val smsMessages by viewModel.smsMessages.collectAsStateWithLifecycle()
            val events by viewModel.calendarEvents.collectAsStateWithLifecycle()
            val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
            val browserHistory by viewModel.browserHistory.collectAsStateWithLifecycle()
            val calcHistory by viewModel.calcHistory.collectAsStateWithLifecycle()
            val quickContacts by viewModel.quickContacts.collectAsStateWithLifecycle()
            val deviceContacts by viewModel.deviceContacts.collectAsStateWithLifecycle()
            val currentRoute by viewModel.currentRoute.collectAsStateWithLifecycle()
            val isDefaultLauncher by viewModel.isDefaultLauncher.collectAsStateWithLifecycle()
            val defaultLauncherLabel by viewModel.defaultLauncherLabel.collectAsStateWithLifecycle()
            val smsPrefill by viewModel.smsPrefillNumber.collectAsStateWithLifecycle()
            val browserPendingUrl by viewModel.browserPendingUrl.collectAsStateWithLifecycle()
            val pendingVideoUrl by viewModel.pendingVideoUrl.collectAsStateWithLifecycle()
            val pendingCortanaPrompt by viewModel.pendingCortanaPrompt.collectAsStateWithLifecycle()

            var editingHubSettings by remember { mutableStateOf<HubRoute?>(null) }
            var showActionCenter by remember { mutableStateOf(false) }
            var showUniversalSearch by remember { mutableStateOf(false) }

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
                                            hubColor = hubConfigs.resolvedColor(HubRoute.PHONE, settings.accentId, settings.unifiedTileColors),
                                            playDtmf = hubConfigs.phone.optionA,
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onOpenHubSettings = { editingHubSettings = HubRoute.PHONE },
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
                                            prefillNumber = smsPrefill,
                                            hubColor = hubConfigs.resolvedColor(HubRoute.SMS, settings.accentId, settings.unifiedTileColors),
                                            outlinedBubbles = hubConfigs.sms.optionB,
                                            showBatteryPercent = settings.showBatteryPercent,
                                            onOpenHubSettings = { editingHubSettings = HubRoute.SMS },
                                            onConsumePrefill = { viewModel.clearSmsPrefill() },
                                            onSendSms = { num, body, name -> viewModel.saveAndSendSms(num, body, name) },
                                            onSaveDraft = { num, body -> viewModel.saveSmsDraft(num, body) },
                                            onDeleteRecord = { viewModel.deleteSmsRecord(it) },
                                            onDeleteThread = { viewModel.deleteSmsThread(it) },
                                            onCallNumber = { num -> viewModel.placeCall(num) },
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
                                            currentDefaultLauncherLabel = defaultLauncherLabel,
                                            onRefreshLauncherStatus = { viewModel.refreshLauncherStatus() },
                                            onRefreshAndroidSnapshot = { viewModel.refreshAndroidSnapshot() },
                                            onSetStreamVolume = { stream, ratio -> viewModel.setStreamVolume(stream, ratio) },
                                            onDarkTheme = { viewModel.setDarkTheme(it) },
                                            onAccent = { viewModel.setAccent(it) },
                                            onUnifiedTileColors = { viewModel.setUnifiedTileColors(it) },
                                            onShowBatteryPercent = { viewModel.setShowBatteryPercent(it) },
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
                                            onBack = { viewModel.navigateHome() },
                                        )

                                        HubRoute.CORTANA -> CortanaScreen(
                                            hubColor = hubConfigs.resolvedColor(HubRoute.CORTANA, settings.accentId, settings.unifiedTileColors),
                                            autoSpeak = hubConfigs.cortana.optionA,
                                            showAnimatedRing = hubConfigs.cortana.optionB,
                                            voiceEnabled = hubConfigs.cortana.optionC,
                                            showBatteryPercent = settings.showBatteryPercent,
                                            pendingPrompt = pendingCortanaPrompt,
                                            onConsumePendingPrompt = { viewModel.consumePendingCortanaPrompt() },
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
                                            onOpenHubSettings = { editingHubSettings = HubRoute.VIDEO },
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

                            // Persistent Nokia Lumia Windows Phone 8 Capacitive Navigation Bar (Back | Start | Search)
                            Wp8CapacitiveNavBar(
                                onBack = {
                                    viewModel.feedback("back")
                                    when {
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
                            )
                        }

                        // Pull-down swipeable WP8 Action Center / Quick Icons Bar
                        Wp8ActionCenterShade(
                            visible = showActionCenter,
                            androidSnapshot = androidSnapshot,
                            showBatteryPercent = settings.showBatteryPercent,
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
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshLauncherStatus()
        viewModel.refreshInstalledApps()
        viewModel.refreshAndroidSnapshot()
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
    HubRoute.HOME -> emptyList()
}
