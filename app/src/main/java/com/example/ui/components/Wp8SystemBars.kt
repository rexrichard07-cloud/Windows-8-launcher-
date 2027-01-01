package com.example.ui.components

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AndroidSystemReader
import com.example.data.AndroidSystemSnapshot
import com.example.data.BrowserBookmark
import com.example.data.CalendarEvent
import com.example.data.HubRoute
import com.example.data.InstalledApp
import com.example.data.QuickContact
import com.example.ui.theme.LocalMetroExtras
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Iconic Nokia Lumia 920 Windows Phone 8 bottom capacitive navigation bar:
 * [ ← Back ]   [ ⊞ Windows Start ]   [ 🔍 Universal Search ]
 * Active across the entire launcher and every built-in hub.
 */
@Composable
fun Wp8CapacitiveNavBar(
    onBack: () -> Unit,
    onHome: () -> Unit,
    onSearch: () -> Unit,
    heightDp: Int = 50,
    opacity: Float = 1.0f,
    swapButtons: Boolean = false,
    showSearch: Boolean = true,
    iconStyle: String = "classic",
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val fg = cs.onBackground.copy(alpha = (0.88f * opacity).coerceIn(0.35f, 1f))
    val baseBg = if (extras.isDark) Color.Black else Color(0xFFF3F3F3)
    val barBg = baseBg.copy(alpha = opacity.coerceIn(0.4f, 1f))
    val barH = heightDp.coerceIn(42, 68).dp
    val iconSize = when (iconStyle) {
        "minimal" -> 18.dp
        "outlined" -> 20.dp
        else -> 22.dp
    }

    val backKey: @Composable (Modifier) -> Unit = { m ->
        Box(
            modifier = m
                .height(barH)
                .clickable(role = Role.Button, onClick = onBack)
                .testTag("wp8_nav_back")
                .semantics { contentDescription = "Back" },
            contentAlignment = Alignment.Center,
        ) {
            if (iconStyle == "outlined") {
                Box(
                    modifier = Modifier.size(34.dp).border(1.5.dp, fg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = fg, modifier = Modifier.size(iconSize))
                }
            } else {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = fg, modifier = Modifier.size(iconSize))
            }
        }
    }

    val homeKey: @Composable (Modifier) -> Unit = { m ->
        Box(
            modifier = m
                .height(barH)
                .clickable(role = Role.Button, onClick = onHome)
                .testTag("wp8_nav_start")
                .semantics { contentDescription = "Start screen" },
            contentAlignment = Alignment.Center,
        ) {
            if (iconStyle == "outlined") {
                Box(
                    modifier = Modifier.size(34.dp).border(1.5.dp, fg),
                    contentAlignment = Alignment.Center,
                ) {
                    LumiaStartLogoKey(tint = fg)
                }
            } else {
                LumiaStartLogoKey(tint = fg)
            }
        }
    }

    val searchKey: @Composable (Modifier) -> Unit = { m ->
        Box(
            modifier = m
                .height(barH)
                .clickable(role = Role.Button, onClick = onSearch)
                .testTag("wp8_nav_search")
                .semantics { contentDescription = "Search phone and web" },
            contentAlignment = Alignment.Center,
        ) {
            if (iconStyle == "outlined") {
                Box(
                    modifier = Modifier.size(34.dp).border(1.5.dp, fg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = fg, modifier = Modifier.size(iconSize))
                }
            } else {
                Icon(Icons.Default.Search, contentDescription = null, tint = fg, modifier = Modifier.size(iconSize))
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(barBg)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        HorizontalDivider(
            thickness = if (extras.highContrast) 1.5.dp else 0.5.dp,
            color = extras.borderColor.copy(alpha = (if (extras.highContrast) 1f else 0.5f) * opacity),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barH),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            if (swapButtons) {
                if (showSearch) searchKey(Modifier.weight(1f))
                homeKey(Modifier.weight(1f))
                backKey(Modifier.weight(1f))
            } else {
                backKey(Modifier.weight(1f))
                homeKey(Modifier.weight(1f))
                if (showSearch) searchKey(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LumiaStartLogoKey(tint: Color) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        drawPath(
            Path().apply {
                moveTo(w * 0.08f, h * 0.22f)
                lineTo(w * 0.45f, h * 0.16f)
                lineTo(w * 0.45f, h * 0.47f)
                lineTo(w * 0.08f, h * 0.47f)
                close()
            },
            color = tint,
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.52f, h * 0.15f)
                lineTo(w * 0.92f, h * 0.08f)
                lineTo(w * 0.92f, h * 0.47f)
                lineTo(w * 0.52f, h * 0.47f)
                close()
            },
            color = tint,
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.08f, h * 0.53f)
                lineTo(w * 0.45f, h * 0.53f)
                lineTo(w * 0.45f, h * 0.84f)
                lineTo(w * 0.08f, h * 0.78f)
                close()
            },
            color = tint,
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.52f, h * 0.53f)
                lineTo(w * 0.92f, h * 0.53f)
                lineTo(w * 0.92f, h * 0.92f)
                lineTo(w * 0.52f, h * 0.85f)
                close()
            },
            color = tint,
        )
    }
}

private fun toggleDeviceFlashlight(context: Context, enable: Boolean): Boolean {
    return runCatching {
        val cm = context.getSystemService(CameraManager::class.java) ?: return false
        val backCam = cm.cameraIdList.firstOrNull { id ->
            val chars = cm.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        } ?: cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return false
        cm.setTorchMode(backCam, enable)
        true
    }.getOrDefault(false)
}

/**
 * Swipeable Windows Phone 8.1 Action Center pull-down shade from the top status bar.
 * Displays horizontal swipeable quick action icons (Wi-Fi, 4G, Bluetooth, Real Torch,
 * Airplane, Auto-Rotate, Location, Sound, Display, Settings), live volume slider,
 * Lumia battery status, and quick-launch hub icons.
 */
@Composable
fun Wp8ActionCenterShade(
    visible: Boolean,
    androidSnapshot: AndroidSystemSnapshot,
    showBatteryPercent: Boolean,
    unreadNotificationCount: Int = 0,
    onRefreshSnapshot: () -> Unit,
    onSetStreamVolume: (Int, Float) -> Unit,
    onOpenHub: (HubRoute) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    var torchOn by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (visible) onRefreshSnapshot()
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { -it },
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        ) + fadeIn(),
        exit = slideOutVertically(
            targetOffsetY = { -it },
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
        ) + fadeOut(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(onClick = onDismiss),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (extras.isDark) Color(0xFF0A0A0A) else Color.White)
                    .border(1.dp, extras.accent)
                    .clickable(enabled = false) {}
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                LumiaStatusBar(
                    tint = cs.onBackground,
                    showBatteryPercent = showBatteryPercent,
                    modifier = Modifier.padding(horizontal = 0.dp),
                )

                // Date + Battery summary header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column {
                        Text(
                            text = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                            color = extras.accent,
                        )
                        Text(
                            text = LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault())).lowercase(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = cs.onBackground,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LumiaBatteryIcon(
                            percent = androidSnapshot.batteryPercent,
                            isCharging = androidSnapshot.batteryCharging.startsWith("Charging"),
                            tint = cs.onBackground,
                        )
                        Text(
                            text = "${androidSnapshot.batteryPercent}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onBackground,
                        )
                    }
                }

                // Swipeable horizontal row of crisp WP8 Quick Toggle Icon Squares
                Text(
                    text = "QUICK ACTIONS · SWIPE",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                    color = extras.subtleText,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ActionCenterTile(
                        icon = Icons.Default.Wifi,
                        label = "Wi-Fi",
                        sub = if (androidSnapshot.wifiStatus == "Connected") "On" else "Off",
                        active = androidSnapshot.wifiStatus == "Connected",
                        accent = extras.accent,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_WIFI_SETTINGS); onDismiss() },
                    )
                    ActionCenterTile(
                        icon = Icons.Default.CellTower,
                        label = "4G Data",
                        sub = androidSnapshot.simState,
                        active = androidSnapshot.cellularStatus.startsWith("4G Connected"),
                        accent = extras.accent,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_WIRELESS_SETTINGS); onDismiss() },
                    )
                    ActionCenterTile(
                        icon = if (torchOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                        label = "Flashlight",
                        sub = if (torchOn) "On" else "Off",
                        active = torchOn,
                        accent = extras.accent,
                        onClick = {
                            val next = !torchOn
                            if (toggleDeviceFlashlight(context, next)) {
                                torchOn = next
                            }
                        },
                    )
                    ActionCenterTile(
                        icon = Icons.Default.Bluetooth,
                        label = "Bluetooth",
                        sub = androidSnapshot.bluetoothStatus,
                        active = androidSnapshot.bluetoothStatus == "On",
                        accent = extras.accent,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_BLUETOOTH_SETTINGS); onDismiss() },
                    )
                    ActionCenterTile(
                        icon = Icons.Default.AirplanemodeActive,
                        label = "Airplane",
                        sub = if (androidSnapshot.airplaneMode) "On" else "Off",
                        active = androidSnapshot.airplaneMode,
                        accent = extras.accent,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_AIRPLANE_MODE_SETTINGS); onDismiss() },
                    )
                    ActionCenterTile(
                        icon = Icons.Default.ScreenRotation,
                        label = "Rotate",
                        sub = if (androidSnapshot.autoRotate) "Auto" else "Lock",
                        active = androidSnapshot.autoRotate,
                        accent = extras.accent,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_DISPLAY_SETTINGS); onDismiss() },
                    )
                    ActionCenterTile(
                        icon = Icons.Default.LocationOn,
                        label = "Location",
                        sub = if (androidSnapshot.locationEnabled) "On" else "Off",
                        active = androidSnapshot.locationEnabled,
                        accent = extras.accent,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_LOCATION_SOURCE_SETTINGS); onDismiss() },
                    )
                    ActionCenterTile(
                        icon = Icons.Default.BrightnessHigh,
                        label = "Display",
                        sub = "${androidSnapshot.brightnessPercent}%",
                        active = false,
                        accent = extras.accent,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_DISPLAY_SETTINGS); onDismiss() },
                    )
                    ActionCenterTile(
                        icon = if (androidSnapshot.ringerMode == "Silent") Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                        label = "Sound",
                        sub = androidSnapshot.ringerMode,
                        active = androidSnapshot.ringerMode == "Normal",
                        accent = extras.accent,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_SOUND_SETTINGS); onDismiss() },
                    )
                    ActionCenterTile(
                        icon = Icons.Default.BrightnessHigh,
                        label = "Battery Saver",
                        sub = if (androidSnapshot.powerSaveMode) "On" else "Off",
                        active = androidSnapshot.powerSaveMode,
                        accent = extras.accent,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_BATTERY_SAVER_SETTINGS); onDismiss() },
                    )
                    ActionCenterTile(
                        icon = Icons.Default.CellTower,
                        label = "Mobile",
                        sub = "Network",
                        active = androidSnapshot.cellularStatus.startsWith("4G Connected"),
                        accent = extras.accent,
                        onClick = { AndroidSystemReader.openSystemSettings(context, Settings.ACTION_DATA_ROAMING_SETTINGS); onDismiss() },
                    )
                    ActionCenterTile(
                        icon = Icons.Default.Settings,
                        label = "Settings",
                        sub = "All",
                        active = false,
                        accent = extras.accent,
                        onClick = { onOpenHub(HubRoute.SETTINGS); onDismiss() },
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(cs.surfaceVariant)
                        .border(1.dp, if (unreadNotificationCount > 0) extras.accent else extras.borderColor)
                        .clickable {
                            onOpenHub(HubRoute.NOTIFICATIONS)
                            onDismiss()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (unreadNotificationCount > 0) "$unreadNotificationCount unread notification(s)" else "Open Notification Centre",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onBackground,
                    )
                    Text("VIEW ALL", style = MaterialTheme.typography.labelSmall, color = extras.accent)
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quick live media volume bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.VolumeUp, contentDescription = null, tint = extras.accent, modifier = Modifier.size(18.dp))
                    Slider(
                        value = androidSnapshot.mediaVolumeRatio,
                        onValueChange = { onSetStreamVolume(AudioManager.STREAM_MUSIC, it) },
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = extras.accent, activeTrackColor = extras.accent),
                    )
                    Text("${(androidSnapshot.mediaVolumeRatio * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = cs.onBackground)
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Swipeable Built-in Hubs shortcut strip
                Text(
                    text = "QUICK HUBS · SWIPE",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                    color = extras.subtleText,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        HubRoute.CORTANA,
                        HubRoute.NOTIFICATIONS,
                        HubRoute.PHONE,
                        HubRoute.SMS,
                        HubRoute.CONTACTS,
                        HubRoute.PHOTOS,
                        HubRoute.WEATHER,
                        HubRoute.TV,
                        HubRoute.RADIO,
                        HubRoute.STORE,
                        HubRoute.BROWSER,
                        HubRoute.MUSIC,
                        HubRoute.VIDEO,
                        HubRoute.WHATSAPP,
                        HubRoute.FACEBOOK,
                        HubRoute.YOUTUBE,
                        HubRoute.CALENDAR,
                        HubRoute.FILES,
                        HubRoute.CALCULATOR,
                        HubRoute.SETTINGS,
                    ).forEach { route ->
                        Column(
                            modifier = Modifier
                                .width(64.dp)
                                .clickable {
                                    onOpenHub(route)
                                    onDismiss()
                                }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .background(extras.accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                LumiaHubIcon(
                                    route = route,
                                    tint = contentColorFor(extras.accent),
                                    cutoutColor = extras.accent,
                                    size = 28.dp,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = route.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Bottom drag/close handle
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 4.dp)
                        .clickable(onClick = onDismiss)
                        .semantics { contentDescription = "Close quick actions bar" },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(4.dp)
                            .background(extras.subtleText.copy(alpha = 0.7f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionCenterTile(
    icon: ImageVector,
    label: String,
    sub: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val bg = if (active) accent else cs.surfaceVariant
    val fg = if (active) contentColorFor(accent) else cs.onBackground
    Column(
        modifier = Modifier
            .width(76.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "$label, $sub" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .background(bg)
                .border(1.dp, if (active) accent else extras.borderColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(26.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(sub, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = if (active) accent else extras.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Universal WP8 Search overlay launched from the bottom Search capacitive key on ANY screen.
 * Searches built-in hubs, installed Android apps, quick contacts, calendar events, bookmarks,
 * and allows direct web search inside Explorer.
 */
@Composable
fun Wp8UniversalSearchOverlay(
    visible: Boolean,
    apps: List<InstalledApp>,
    contacts: List<QuickContact>,
    events: List<CalendarEvent>,
    bookmarks: List<BrowserBookmark>,
    onLaunchApp: (InstalledApp) -> Unit,
    onCallNumber: (String, String) -> Unit,
    onSearchWeb: (String) -> Unit,
    onOpenHub: (HubRoute) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    var query by remember { mutableStateOf("") }

    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(cs.background.copy(alpha = 0.98f))
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("search", style = MaterialTheme.typography.displaySmall, color = cs.onBackground)
                Box(
                    modifier = Modifier.size(48.dp).clickable(onClick = onDismiss)
                        .semantics { contentDescription = "Close search" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = cs.onBackground)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .background(cs.surfaceVariant)
                    .border(2.dp, extras.accent)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = extras.accent)
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text("search apps, contacts, events, or web", style = MaterialTheme.typography.bodyLarge, color = extras.subtleText)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onBackground),
                        cursorBrush = SolidColor(extras.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            if (query.isNotBlank()) {
                                onSearchWeb(query)
                                onDismiss()
                            }
                        }),
                        modifier = Modifier.fillMaxWidth().testTag("universal_search_input"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val q = query.trim()
            val matchedApps = remember(apps, q) {
                if (q.isEmpty()) apps.filter { it.isBuiltInHub }
                else apps.filter { it.label.contains(q, ignoreCase = true) }.take(12)
            }
            val matchedContacts = remember(contacts, q) {
                if (q.isEmpty()) emptyList()
                else contacts.filter { it.name.contains(q, true) || it.number.contains(q, true) }.take(5)
            }
            val matchedEvents = remember(events, q) {
                if (q.isEmpty()) emptyList()
                else events.filter { it.title.contains(q, true) }.take(5)
            }
            val matchedBookmarks = remember(bookmarks, q) {
                if (q.isEmpty()) emptyList()
                else bookmarks.filter { it.title.contains(q, true) || it.url.contains(q, true) }.take(5)
            }

            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (q.isNotBlank()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(extras.accent)
                                .clickable {
                                    onSearchWeb(q)
                                    onDismiss()
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.Public, contentDescription = null, tint = contentColorFor(extras.accent))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Search the web for \"$q\"", style = MaterialTheme.typography.titleMedium, color = contentColorFor(extras.accent))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                if (matchedApps.isNotEmpty()) {
                    item { MetroSectionHeading(if (q.isEmpty()) "Built-in hubs" else "Apps & hubs") }
                    items(matchedApps, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onLaunchApp(app)
                                    onDismiss()
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(38.dp).background(extras.accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (app.hubRoute != null) {
                                    LumiaHubIcon(app.hubRoute, tint = contentColorFor(extras.accent), cutoutColor = extras.accent, size = 24.dp)
                                } else {
                                    Text(app.label.take(1).uppercase(), color = contentColorFor(extras.accent), style = MaterialTheme.typography.titleMedium)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(app.label, style = MaterialTheme.typography.titleLarge, color = cs.onBackground)
                        }
                        HorizontalDivider(color = extras.borderColor)
                    }
                }

                if (matchedContacts.isNotEmpty()) {
                    item { MetroSectionHeading("Contacts") }
                    items(matchedContacts, key = { "c_${it.id}" }) { c ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onCallNumber(c.number, c.name)
                                    onDismiss()
                                }
                                .padding(vertical = 10.dp),
                        ) {
                            Text(c.name, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                            Text("Tap to call · ${c.number}", style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                        }
                        HorizontalDivider(color = extras.borderColor)
                    }
                }

                if (matchedEvents.isNotEmpty()) {
                    item { MetroSectionHeading("Calendar events") }
                    items(matchedEvents, key = { "e_${it.id}" }) { ev ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onOpenHub(HubRoute.CALENDAR)
                                    onDismiss()
                                }
                                .padding(vertical = 10.dp),
                        ) {
                            Text(ev.title, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                            Text("${ev.dateIso} · ${ev.startTime}", style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                        }
                        HorizontalDivider(color = extras.borderColor)
                    }
                }

                if (matchedBookmarks.isNotEmpty()) {
                    item { MetroSectionHeading("Bookmarks") }
                    items(matchedBookmarks, key = { "b_${it.id}" }) { bm ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSearchWeb(bm.url)
                                    onDismiss()
                                }
                                .padding(vertical = 10.dp),
                        ) {
                            Text(bm.title, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                            Text(bm.url, style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                        }
                        HorizontalDivider(color = extras.borderColor)
                    }
                }
            }
        }
    }
}
