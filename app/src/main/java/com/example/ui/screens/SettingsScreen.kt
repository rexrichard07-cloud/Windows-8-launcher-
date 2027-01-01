package com.example.ui.screens

import android.media.AudioManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.AndroidSystemReader
import com.example.data.AndroidSystemSnapshot
import com.example.data.DefaultLauncherHelper
import com.example.data.LauncherSettings
import com.example.data.SystemActionsHelper
import com.example.ui.components.LumiaBatteryIcon
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.MetroSectionHeading
import com.example.ui.components.MetroToggleRow
import com.example.ui.components.contentColorFor
import com.example.ui.theme.LocalMetroExtras
import com.example.ui.theme.MetroAccents
import com.example.ui.theme.MetroFontChoice

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    hubColor: Color,
    androidSnapshot: AndroidSystemSnapshot,
    isDefaultLauncher: Boolean,
    isDefaultDialer: Boolean,
    isDefaultSms: Boolean,
    currentDefaultLauncherLabel: String,
    onRefreshLauncherStatus: () -> Unit,
    onRefreshAndroidSnapshot: () -> Unit,
    onSetStreamVolume: (Int, Float) -> Unit,
    onDarkTheme: (Boolean) -> Unit,
    onAccent: (String) -> Unit,
    onUnifiedTileColors: (Boolean) -> Unit,
    onShowBatteryPercent: (Boolean) -> Unit,
    onFullScreenEnabled: (Boolean) -> Unit,
    onFontChoice: (String) -> Unit,
    onFontScale: (Float) -> Unit,
    onHighContrast: (Boolean) -> Unit,
    onBoldText: (Boolean) -> Unit,
    onReduceMotion: (Boolean) -> Unit,
    onHaptics: (Boolean) -> Unit,
    onSpeakLabels: (Boolean) -> Unit,
    onTileOpacity: (Float) -> Unit,
    onShowMoreTiles: (Boolean) -> Unit,
    onWallpaperMode: (String) -> Unit,
    onPickCustomWallpaper: (android.net.Uri) -> Unit,
    onDirectCall: (Boolean) -> Unit,
    onDesktopUa: (Boolean) -> Unit,
    onResetTiles: () -> Unit,
    onOpenHubSettings: () -> Unit,
    hubConfigs: com.example.data.AllHubConfigs = com.example.data.AllHubConfigs(),
    onLanguageSelected: (String) -> Unit = {},
    onPinLockChanged: (Boolean) -> Unit = {},
    onBiometricChanged: (Boolean) -> Unit = {},
    onAutoLockChanged: (Boolean) -> Unit = {},
    onToggleLockedHub: (com.example.data.HubRoute, Boolean) -> Unit = { _, _ -> },
    onShowNavBar: (Boolean) -> Unit = {},
    onNavBarHeightDp: (Int) -> Unit = {},
    onNavBarOpacity: (Float) -> Unit = {},
    onNavBarSwapButtons: (Boolean) -> Unit = {},
    onNavBarShowSearch: (Boolean) -> Unit = {},
    onNavBarIconStyle: (String) -> Unit = {},
    onSelectedRingtoneId: (String) -> Unit = {},
    onSelectedNotificationToneId: (String) -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var playingToneId by remember { mutableStateOf<String?>(null) }
    var toneStatusMsg by remember { mutableStateOf<String?>(null) }

    val homeRoleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        onRefreshLauncherStatus()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onPickCustomWallpaper(uri)
    }

    LaunchedEffect(Unit) {
        onRefreshLauncherStatus()
        onRefreshAndroidSnapshot()
    }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "settings",
            tabs = listOf("android", "start+theme", "accessibility", "launcher", "system", "security+"),
            selectedTab = selectedTab,
            onTabSelected = {
                selectedTab = it
                if (it == 0) onRefreshAndroidSnapshot()
            },
            onBack = onBack,
            accentOverride = hubColor,
            showBatteryPercent = settings.showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            when (selectedTab) {
                0 -> {
                    // Authentic Windows Phone 8 interface reading REAL Android System Settings!
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MetroSectionHeading("System (live Android)")
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(onClick = onRefreshAndroidSnapshot)
                                .semantics { contentDescription = "Refresh Android system status" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = hubColor)
                        }
                    }

                    Wp8AndroidSettingRow(
                        title = "airplane mode",
                        value = if (androidSnapshot.airplaneMode) "On" else "Off",
                        accent = hubColor,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_AIRPLANE_MODE_SETTINGS) },
                    )
                    Wp8AndroidSettingRow(
                        title = "Wi-Fi",
                        value = androidSnapshot.wifiStatus,
                        accent = hubColor,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_WIFI_SETTINGS) },
                    )
                    Wp8AndroidSettingRow(
                        title = "cellular + SIM (4G)",
                        value = "${androidSnapshot.cellularStatus} · ${androidSnapshot.simState}",
                        accent = hubColor,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_WIRELESS_SETTINGS) },
                    )
                    Wp8AndroidSettingRow(
                        title = "Bluetooth",
                        value = androidSnapshot.bluetoothStatus,
                        accent = hubColor,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_BLUETOOTH_SETTINGS) },
                    )
                    Wp8AndroidSettingRow(
                        title = "display & brightness",
                        value = "${androidSnapshot.brightnessPercent}% · timeout ${androidSnapshot.screenTimeoutLabel} · rotate ${if (androidSnapshot.autoRotate) "On" else "Off"}",
                        accent = hubColor,
                        progress = androidSnapshot.brightnessPercent / 100f,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_DISPLAY_SETTINGS) },
                    )

                    // Real WP8 Battery reading with original Nokia Lumia WP8 battery icon
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { AndroidSystemReader.openSystemSettings(context, android.content.Intent.ACTION_POWER_USAGE_SUMMARY) }
                            .padding(vertical = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("battery saver", style = MaterialTheme.typography.headlineSmall, color = cs.onBackground)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LumiaBatteryIcon(
                                    percent = androidSnapshot.batteryPercent,
                                    isCharging = androidSnapshot.batteryCharging.startsWith("Charging"),
                                    tint = cs.onBackground,
                                )
                                Text("${androidSnapshot.batteryPercent}%", style = MaterialTheme.typography.titleMedium, color = hubColor)
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${androidSnapshot.batteryCharging} · ${androidSnapshot.batteryTempC} · Saver ${if (androidSnapshot.powerSaveMode) "On" else "Off"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.subtleText,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Wp8FlatMeter(ratio = androidSnapshot.batteryPercent / 100f, color = hubColor)
                    }
                    HorizontalDivider(color = extras.borderColor)

                    // Live interactive Android Volume sliders inside WP8 UI
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_SOUND_SETTINGS) },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("ringtones + sounds", style = MaterialTheme.typography.headlineSmall, color = cs.onBackground)
                            Text(androidSnapshot.ringerMode, style = MaterialTheme.typography.bodyMedium, color = hubColor)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Media volume (${(androidSnapshot.mediaVolumeRatio * 100).toInt()}%)", style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                        Slider(
                            value = androidSnapshot.mediaVolumeRatio,
                            onValueChange = { onSetStreamVolume(AudioManager.STREAM_MUSIC, it) },
                            colors = SliderDefaults.colors(thumbColor = hubColor, activeTrackColor = hubColor),
                        )
                        Text("Alarm volume (${(androidSnapshot.alarmVolumeRatio * 100).toInt()}%)", style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                        Slider(
                            value = androidSnapshot.alarmVolumeRatio,
                            onValueChange = { onSetStreamVolume(AudioManager.STREAM_ALARM, it) },
                            colors = SliderDefaults.colors(thumbColor = hubColor, activeTrackColor = hubColor),
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        MetroSectionHeading("Built-in Lumia ringtones")
                        if (!toneStatusMsg.isNullOrBlank()) {
                            Text(
                                text = toneStatusMsg.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = hubColor,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }
                        com.example.data.LumiaRingtones.allTones.forEach { tone ->
                            val isSelected = if (tone.isNotification) {
                                settings.selectedNotificationToneId == tone.id
                            } else {
                                settings.selectedRingtoneId == tone.id
                            }
                            val isPlaying = playingToneId == tone.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isSelected) hubColor.copy(alpha = 0.14f) else Color.Transparent)
                                    .border(0.5.dp, if (isSelected) hubColor else extras.borderColor)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${tone.title} · ${if (tone.isNotification) "SMS/Alert" else "Ringtone"}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = cs.onBackground,
                                    )
                                    Text(tone.subtitle, style = MaterialTheme.typography.labelSmall, color = extras.subtleText)
                                }
                                Text(
                                    text = if (isPlaying) "STOP" else "PLAY",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = hubColor,
                                    modifier = Modifier
                                        .clickable {
                                            if (isPlaying) {
                                                com.example.data.LumiaRingtones.stopPreview()
                                                playingToneId = null
                                            } else {
                                                playingToneId = tone.id
                                                com.example.data.LumiaRingtones.preview(context, tone) {
                                                    playingToneId = null
                                                }
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 12.dp),
                                )
                                Text(
                                    text = if (isSelected) "SET" else "USE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) cs.onBackground else hubColor,
                                    modifier = Modifier
                                        .clickable {
                                            if (!com.example.data.LumiaRingtones.canWriteSystemSettings(context)) {
                                                toneStatusMsg = "Grant 'Modify system settings' then tap USE again."
                                                runCatching { context.startActivity(com.example.data.LumiaRingtones.writeSettingsIntent(context)) }
                                            } else {
                                                scope.launch {
                                                    com.example.data.LumiaRingtones.setAsSystemTone(context, tone)
                                                        .onSuccess { msg ->
                                                            toneStatusMsg = msg
                                                            if (tone.isNotification) onSelectedNotificationToneId(tone.id)
                                                            else onSelectedRingtoneId(tone.id)
                                                        }
                                                        .onFailure { err ->
                                                            toneStatusMsg = err.message ?: "Could not set tone."
                                                        }
                                                }
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 12.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                    HorizontalDivider(color = extras.borderColor)

                    val storageRatio = (androidSnapshot.storageUsedBytes.toFloat() / androidSnapshot.storageTotalBytes.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                    Wp8AndroidSettingRow(
                        title = "storage sense",
                        value = "${SystemActionsHelper.formatBytes(androidSnapshot.storageUsedBytes)} of ${SystemActionsHelper.formatBytes(androidSnapshot.storageTotalBytes)} (${SystemActionsHelper.formatBytes(androidSnapshot.storageFreeBytes)} free)",
                        accent = hubColor,
                        progress = storageRatio,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_INTERNAL_STORAGE_SETTINGS) },
                    )
                    val ramRatio = (androidSnapshot.ramUsedBytes.toFloat() / androidSnapshot.ramTotalBytes.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                    Wp8AndroidSettingRow(
                        title = "memory (RAM)",
                        value = "${SystemActionsHelper.formatBytes(androidSnapshot.ramUsedBytes)} / ${SystemActionsHelper.formatBytes(androidSnapshot.ramTotalBytes)} in use",
                        accent = hubColor,
                        progress = ramRatio,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_MEMORY_CARD_SETTINGS) },
                    )
                    Wp8AndroidSettingRow(
                        title = "location",
                        value = if (androidSnapshot.locationEnabled) "On (GPS/Network)" else "Off",
                        accent = hubColor,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_LOCATION_SOURCE_SETTINGS) },
                    )
                    Wp8AndroidSettingRow(
                        title = "date + time",
                        value = "${androidSnapshot.timeZoneName} · ${if (androidSnapshot.is24Hour) "24-hour" else "12-hour"} · Auto ${if (androidSnapshot.autoTime) "On" else "Off"}",
                        accent = hubColor,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_DATE_SETTINGS) },
                    )
                    Wp8AndroidSettingRow(
                        title = "about",
                        value = "${androidSnapshot.deviceModel}\nAndroid ${androidSnapshot.androidVersion} (API ${androidSnapshot.apiLevel}) · Patch ${androidSnapshot.securityPatch}\nDisplay ${androidSnapshot.screenMetrics}",
                        accent = hubColor,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_DEVICE_INFO_SETTINGS) },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    MetroPrimaryButton(
                        text = "open full android settings",
                        filled = false,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_SETTINGS) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                1 -> {
                    MetroSectionHeading("Background theme")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetroPrimaryButton(
                            text = "dark (black)",
                            filled = settings.isDarkTheme,
                            accentColor = hubColor,
                            onClick = { onDarkTheme(true) },
                            modifier = Modifier.weight(1f),
                            testTag = "theme_dark_button",
                        )
                        MetroPrimaryButton(
                            text = "light (white)",
                            filled = !settings.isDarkTheme,
                            accentColor = hubColor,
                            onClick = { onDarkTheme(false) },
                            modifier = Modifier.weight(1f),
                            testTag = "theme_light_button",
                        )
                    }

                    MetroSectionHeading("Accent color (20 classic WP8)")
                    MetroAccents.chunked(5).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { accent ->
                                val selected = accent.id == settings.accentId
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .background(accent.color)
                                        .border(
                                            width = if (selected) 3.dp else 0.dp,
                                            color = if (selected) cs.onBackground else Color.Transparent,
                                        )
                                        .clickable { onAccent(accent.id) }
                                        .semantics { contentDescription = "${accent.name} accent color${if (selected) ", selected" else ""}" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = contentColorFor(accent.color), modifier = Modifier.size(22.dp))
                                    }
                                }
                            }
                        }
                    }

                    MetroToggleRow(
                        title = "Unified Lumia tile color",
                        subtitle = "All core Start tiles share your accent color like Nokia Lumia 920 (individual app overrides always apply)",
                        checked = settings.unifiedTileColors,
                        onCheckedChange = onUnifiedTileColors,
                        testTag = "toggle_unified_tiles",
                    )
                    HorizontalDivider(color = extras.borderColor)
                    MetroToggleRow(
                        title = "Show battery percentage",
                        subtitle = "Displays numeric % next to the original Lumia WP8 battery icon",
                        checked = settings.showBatteryPercent,
                        onCheckedChange = onShowBatteryPercent,
                    )

                    MetroSectionHeading("Nokia Lumia typography")
                    MetroFontChoice.entries.forEach { choice ->
                        val active = settings.fontChoice == choice.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, if (active) hubColor else extras.borderColor)
                                .background(if (active) hubColor.copy(alpha = 0.14f) else Color.Transparent)
                                .clickable { onFontChoice(choice.id) }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(choice.label, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                                Text(choice.subtitle, style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                            }
                            if (active) Icon(Icons.Default.Check, contentDescription = null, tint = hubColor)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    MetroSectionHeading("Start background")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetroPrimaryButton(
                            text = "solid",
                            filled = settings.wallpaperMode == "solid",
                            accentColor = hubColor,
                            onClick = { onWallpaperMode("solid") },
                            modifier = Modifier.weight(1f),
                        )
                        MetroPrimaryButton(
                            text = "lumia",
                            filled = settings.wallpaperMode == "lumia",
                            accentColor = hubColor,
                            onClick = { onWallpaperMode("lumia") },
                            modifier = Modifier.weight(1f),
                        )
                        MetroPrimaryButton(
                            text = "photo",
                            filled = settings.wallpaperMode == "custom",
                            accentColor = hubColor,
                            onClick = {
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Tile opacity: ${(settings.tileOpacity * 100).toInt()}%", style = MaterialTheme.typography.titleSmall, color = cs.onBackground)
                    Slider(
                        value = settings.tileOpacity,
                        onValueChange = onTileOpacity,
                        valueRange = 0.35f..1.0f,
                        colors = SliderDefaults.colors(thumbColor = hubColor, activeTrackColor = hubColor),
                    )
                    MetroToggleRow(
                        title = "Show more tiles",
                        subtitle = "Denser 6-unit Nokia Lumia grid layout on Start",
                        checked = settings.showMoreTiles,
                        onCheckedChange = onShowMoreTiles,
                        testTag = "toggle_show_more_tiles",
                    )
                    HorizontalDivider(color = extras.borderColor)
                    MetroToggleRow(
                        title = "Full screen immersive mode",
                        subtitle = "Hides Android system bars so Metro Phone uses the entire display (swipe edge to reveal)",
                        checked = settings.fullScreenEnabled,
                        onCheckedChange = onFullScreenEnabled,
                        testTag = "toggle_full_screen",
                    )

                    MetroSectionHeading("Bottom navigation bar")
                    Text(
                        text = "Applies inside Windows Phone 1020 and all built-in hubs without overlays. Android does not allow replacing the system navigation bar inside Android Settings or other apps without an overlay or AccessibilityService.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.subtleText,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    MetroToggleRow(
                        title = "Show bottom navigation bar",
                        subtitle = "Classic Lumia Back · Start · Search bar at the very bottom",
                        checked = settings.showNavBar,
                        onCheckedChange = onShowNavBar,
                    )
                    HorizontalDivider(color = extras.borderColor)
                    MetroToggleRow(
                        title = "Show Search key",
                        subtitle = "Toggle the magnifying glass key on the navigation bar",
                        checked = settings.navBarShowSearch,
                        onCheckedChange = onNavBarShowSearch,
                    )
                    HorizontalDivider(color = extras.borderColor)
                    MetroToggleRow(
                        title = "Swap Back & Search positions",
                        subtitle = "Move Back to the right side for left-handed or Android-style reach",
                        checked = settings.navBarSwapButtons,
                        onCheckedChange = onNavBarSwapButtons,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Bar height: ${settings.navBarHeightDp} dp", style = MaterialTheme.typography.titleSmall, color = cs.onBackground)
                    Slider(
                        value = settings.navBarHeightDp.toFloat(),
                        valueRange = 42f..68f,
                        onValueChange = { onNavBarHeightDp(it.toInt()) },
                        colors = SliderDefaults.colors(thumbColor = hubColor, activeTrackColor = hubColor),
                    )
                    Text("Bar opacity: ${(settings.navBarOpacity * 100).toInt()}%", style = MaterialTheme.typography.titleSmall, color = cs.onBackground)
                    Slider(
                        value = settings.navBarOpacity,
                        valueRange = 0.4f..1.0f,
                        onValueChange = onNavBarOpacity,
                        colors = SliderDefaults.colors(thumbColor = hubColor, activeTrackColor = hubColor),
                    )
                    Text("Icon style", style = MaterialTheme.typography.titleSmall, color = cs.onBackground, modifier = Modifier.padding(top = 6.dp, bottom = 6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("classic" to "Classic", "outlined" to "Framed", "minimal" to "Minimal").forEach { (id, label) ->
                            MetroPrimaryButton(
                                text = label,
                                filled = settings.navBarIconStyle == id,
                                accentColor = hubColor,
                                onClick = { onNavBarIconStyle(id) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                2 -> {
                    MetroSectionHeading("Ease of access")
                    Text("Text scaling: ${(settings.fontScale * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                    Text("Adjusts font sizes across Start tiles, App List, and all built-in hubs.", style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                    Slider(
                        value = settings.fontScale,
                        onValueChange = onFontScale,
                        valueRange = 0.85f..1.45f,
                        steps = 5,
                        colors = SliderDefaults.colors(thumbColor = hubColor, activeTrackColor = hubColor),
                    )
                    HorizontalDivider(color = extras.borderColor)
                    MetroToggleRow("High contrast mode", "Sharp 100% opaque tiles with strong borders", settings.highContrast, onHighContrast, "toggle_high_contrast")
                    HorizontalDivider(color = extras.borderColor)
                    MetroToggleRow("Bold display text", "Increases font weight for better readability", settings.boldText, onBoldText)
                    HorizontalDivider(color = extras.borderColor)
                    MetroToggleRow("Reduce motion", "Disables live tile animations and crossfade flips", settings.reduceMotion, onReduceMotion)
                    HorizontalDivider(color = extras.borderColor)
                    MetroToggleRow("Haptic feedback", "Subtle tactile vibration on tile and keypad taps", settings.hapticsEnabled, onHaptics)
                    HorizontalDivider(color = extras.borderColor)
                    MetroToggleRow("Speak tile labels (TTS)", "Reads tapped tiles, hubs, and calculator results aloud", settings.speakLabels, onSpeakLabels, "toggle_speak_labels")
                    Spacer(modifier = Modifier.height(14.dp))
                    MetroPrimaryButton(
                        text = "open android accessibility settings",
                        filled = false,
                        onClick = { runCatching { context.startActivity(DefaultLauncherHelper.createAccessibilitySettingsIntent()) } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                3 -> {
                    MetroSectionHeading("Default launcher status")
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isDefaultLauncher) hubColor else cs.surfaceVariant)
                            .border(1.dp, if (isDefaultLauncher) hubColor else extras.borderColor)
                            .padding(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isDefaultLauncher) "active default home launcher" else "not set as default yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isDefaultLauncher) contentColorFor(hubColor) else cs.onBackground,
                            )
                            Text(
                                text = "Current default: $currentDefaultLauncherLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isDefaultLauncher) contentColorFor(hubColor).copy(alpha = 0.85f) else extras.subtleText,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    MetroPrimaryButton(
                        text = "set metro phone as default",
                        accentColor = hubColor,
                        onClick = { runCatching { homeRoleLauncher.launch(DefaultLauncherHelper.createRequestDefaultIntent(context)) } },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "set_default_launcher_button",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MetroPrimaryButton(
                        text = "choose / reset default home app",
                        filled = false,
                        onClick = { runCatching { homeRoleLauncher.launch(DefaultLauncherHelper.createHomeSettingsIntent()) } },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    MetroSectionHeading("Default phone, SMS & music access")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (isDefaultDialer) hubColor else cs.surfaceVariant)
                                .border(1.dp, if (isDefaultDialer) hubColor else extras.borderColor)
                                .padding(12.dp),
                        ) {
                            Column {
                                Text("PHONE", style = MaterialTheme.typography.labelSmall, color = if (isDefaultDialer) contentColorFor(hubColor) else hubColor)
                                Text(
                                    if (isDefaultDialer) "Default" else "Not default",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isDefaultDialer) contentColorFor(hubColor) else cs.onBackground,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (isDefaultSms) hubColor else cs.surfaceVariant)
                                .border(1.dp, if (isDefaultSms) hubColor else extras.borderColor)
                                .padding(12.dp),
                        ) {
                            Column {
                                Text("SMS", style = MaterialTheme.typography.labelSmall, color = if (isDefaultSms) contentColorFor(hubColor) else hubColor)
                                Text(
                                    if (isDefaultSms) "Default" else "Not default",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isDefaultSms) contentColorFor(hubColor) else cs.onBackground,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    MetroPrimaryButton(
                        text = if (isDefaultDialer) "phone app is default" else "set as default phone app",
                        accentColor = hubColor,
                        onClick = { runCatching { homeRoleLauncher.launch(DefaultLauncherHelper.createRequestDialerIntent(context)) } },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "set_default_phone_button",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MetroPrimaryButton(
                        text = if (isDefaultSms) "sms app is default" else "set as default sms app",
                        accentColor = hubColor,
                        onClick = { runCatching { homeRoleLauncher.launch(DefaultLauncherHelper.createRequestSmsIntent(context)) } },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "set_default_sms_button",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MetroPrimaryButton(
                        text = "open android default apps (music)",
                        filled = false,
                        onClick = { runCatching { homeRoleLauncher.launch(DefaultLauncherHelper.createDefaultAppsSettingsIntent()) } },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "open_default_apps_button",
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tip for default Music: open any audio file in Files or a browser and choose Metro Phone → Always.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.subtleText,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    MetroPrimaryButton(
                        text = "reset start tiles to WP8 default",
                        filled = false,
                        onClick = onResetTiles,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                4 -> {
                    MetroSectionHeading("Hub behavior")
                    MetroToggleRow("Direct phone calling", "Places calls immediately (requests CALL_PHONE) instead of opening the system dialer", settings.directCallEnabled, onDirectCall)
                    HorizontalDivider(color = extras.borderColor)
                    MetroToggleRow("Explorer desktop mode", "Requests desktop websites in the built-in browser", settings.desktopUserAgent, onDesktopUa)
                    MetroSectionHeading("About Windows Phone 1020")
                    Column(
                        modifier = Modifier.fillMaxWidth().border(1.dp, extras.borderColor).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("Windows Phone 1020 · Lumia WP8 Edition", style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                        Text("Version 3.0 · Live tiles, Telecom calls, real SMS, Contacts CRUD, Notification Centre, Quick Settings, PIN/Biometric lock, Files, Music & Video players, on-device Cortana, backup/restore, and 14 languages.", style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                    }
                }

                5 -> {
                    SettingsLanguageSecurityBackupTab(
                        settings = settings,
                        hubConfigs = hubConfigs,
                        hubColor = hubColor,
                        onLanguageSelected = onLanguageSelected,
                        onPinLockChanged = onPinLockChanged,
                        onBiometricChanged = onBiometricChanged,
                        onAutoLockChanged = onAutoLockChanged,
                        onToggleLockedHub = onToggleLockedHub,
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun Wp8AndroidSettingRow(
    title: String,
    value: String,
    accent: Color,
    progress: Float? = null,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = cs.onBackground)
                Text(value, style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = extras.subtleText, modifier = Modifier.size(20.dp))
        }
        if (progress != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Wp8FlatMeter(ratio = progress, color = accent)
        }
    }
    HorizontalDivider(color = extras.borderColor)
}

@Composable
private fun Wp8FlatMeter(ratio: Float, color: Color) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .background(cs.surfaceVariant),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(ratio.coerceIn(0f, 1f))
                .height(6.dp)
                .background(color),
        )
    }
}
