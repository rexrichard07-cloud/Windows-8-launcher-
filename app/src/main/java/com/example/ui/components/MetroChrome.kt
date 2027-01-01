package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HubRoute
import com.example.ui.theme.BrandCalcTeal
import com.example.ui.theme.BrandCalendarPurple
import com.example.ui.theme.BrandExplorerBlue
import com.example.ui.theme.BrandFacebookBlue
import com.example.ui.theme.BrandFilesAmber
import com.example.ui.theme.BrandPhoneGreen
import com.example.ui.theme.BrandSettingsSteel
import com.example.ui.theme.BrandYouTubeRed
import com.example.ui.theme.LocalMetroExtras

fun colorForTileKey(key: String, accent: Color): Color = when (key) {
    "phone" -> BrandPhoneGreen
    "explorer" -> BrandExplorerBlue
    "facebook" -> BrandFacebookBlue
    "youtube" -> BrandYouTubeRed
    "calendar" -> BrandCalendarPurple
    "files" -> BrandFilesAmber
    "calc" -> BrandCalcTeal
    "settings" -> BrandSettingsSteel
    else -> accent
}

fun contentColorFor(bg: Color): Color =
    if (bg.luminance() > 0.58f) Color.Black else Color.White

fun iconForHub(route: HubRoute): ImageVector = when (route) {
    HubRoute.HOME -> Icons.Default.Home
    HubRoute.PHONE -> Icons.Default.Call
    HubRoute.SMS -> Icons.Default.Message
    HubRoute.BROWSER -> Icons.Default.Public
    HubRoute.FACEBOOK -> Icons.Default.ThumbUp
    HubRoute.YOUTUBE -> Icons.Default.PlayArrow
    HubRoute.CALENDAR -> Icons.Default.CalendarMonth
    HubRoute.FILES -> Icons.Default.Folder
    HubRoute.CALCULATOR -> Icons.Default.Calculate
    HubRoute.SETTINGS -> Icons.Default.Settings
    HubRoute.CORTANA -> Icons.Default.Mic
    HubRoute.VIDEO -> Icons.Default.Videocam
    HubRoute.MUSIC -> Icons.Default.MusicNote
    HubRoute.WHATSAPP -> Icons.Default.Chat
    HubRoute.CONTACTS -> Icons.Default.People
    HubRoute.NOTIFICATIONS -> Icons.Default.Notifications
    HubRoute.PHOTOS -> Icons.Default.PhotoLibrary
    HubRoute.WEATHER -> Icons.Default.Cloud
    HubRoute.TV -> Icons.Default.LiveTv
    HubRoute.STORE -> Icons.Default.Store
    HubRoute.RADIO -> Icons.Default.Radio
}

fun iconForTileTarget(targetType: String, targetValue: String): ImageVector {
    if (targetType == "hub") {
        val route = HubRoute.fromKey(targetValue)
        if (route != null) return iconForHub(route)
    }
    return Icons.Default.Apps
}

@Composable
fun MetroHubHeader(
    appTitle: String,
    tabs: List<String> = emptyList(),
    selectedTab: Int = 0,
    onTabSelected: (Int) -> Unit = {},
    onBack: () -> Unit,
    accentOverride: Color? = null,
    showBatteryPercent: Boolean = false,
    onOpenHubSettings: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val extras = LocalMetroExtras.current
    val cs = MaterialTheme.colorScheme
    val titleAccent = accentOverride ?: cs.onBackground

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(cs.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        LumiaStatusBar(
            tint = cs.onBackground,
            showBatteryPercent = showBatteryPercent,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(role = Role.Button, onClick = onBack)
                    .testTag("hub_back_button")
                    .semantics { contentDescription = "Back to start screen" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = cs.onBackground,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = appTitle.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.6.sp),
                color = titleAccent,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            trailing()
            if (onOpenHubSettings != null) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(role = Role.Button, onClick = onOpenHubSettings)
                        .testTag("hub_settings_button")
                        .semantics { contentDescription = "Customize $appTitle color and settings" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = titleAccent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        if (tabs.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                tabs.forEachIndexed { idx, label ->
                    val active = idx == selectedTab
                    Box(
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .clickable(role = Role.Tab) { onTabSelected(idx) }
                            .testTag("pivot_tab_${label.lowercase().replace(' ', '_')}")
                            .padding(vertical = 6.dp),
                    ) {
                        Text(
                            text = label.lowercase(),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontWeight = if (active) FontWeight.Normal else FontWeight.Light,
                            ),
                            color = if (active) cs.onBackground else extras.subtleText.copy(alpha = 0.65f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (extras.highContrast) {
            HorizontalDivider(thickness = 2.dp, color = extras.borderColor)
        }
    }
}

data class MetroBarAction(
    val label: String,
    val icon: ImageVector,
    val testTag: String = "",
    val onClick: () -> Unit,
)

@Composable
fun MetroApplicationBar(
    primaryActions: List<MetroBarAction>,
    menuActions: List<Pair<String, () -> Unit>> = emptyList(),
) {
    val extras = LocalMetroExtras.current
    val cs = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(extras.appBarBg)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        if (extras.highContrast) {
            HorizontalDivider(thickness = 2.dp, color = extras.borderColor)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(modifier = Modifier.weight(1f))
            primaryActions.forEach { action ->
                Column(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .clickable(role = Role.Button, onClick = action.onClick)
                        .let { if (action.testTag.isNotEmpty()) it.testTag(action.testTag) else it }
                        .semantics { contentDescription = action.label }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .border(2.dp, cs.onBackground, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = null,
                            tint = cs.onBackground,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = action.label.lowercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onBackground,
                        maxLines = 1,
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            if (menuActions.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(role = Role.Button) { expanded = !expanded }
                        .testTag("app_bar_more_button")
                        .semantics { contentDescription = "More options" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = null,
                        tint = cs.onBackground,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = expanded && menuActions.isNotEmpty(),
            enter = expandVertically(),
            exit = shrinkVertically(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extras.appBarBg)
                    .padding(horizontal = 24.dp, vertical = 8.dp),
            ) {
                menuActions.forEach { (label, onClick) ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable {
                                expanded = false
                                onClick()
                            },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = label.lowercase(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = cs.onBackground,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MetroPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    enabled: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    testTag: String = "",
    icon: ImageVector? = null,
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val bg = when {
        !enabled -> cs.surfaceVariant
        filled -> accentColor
        else -> Color.Transparent
    }
    val fg = when {
        !enabled -> extras.subtleText
        filled -> contentColorFor(accentColor)
        else -> cs.onBackground
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(0.dp),
        color = bg,
        border = if (filled && !extras.highContrast) null else BorderStroke(2.dp, if (enabled) cs.onBackground else extras.borderColor),
        modifier = modifier
            .height(48.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text.lowercase(),
                style = MaterialTheme.typography.titleMedium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun MetroToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String = "",
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = cs.onBackground,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = extras.subtleText,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = cs.onPrimary,
                checkedTrackColor = cs.primary,
                uncheckedThumbColor = cs.onBackground,
                uncheckedTrackColor = Color.Transparent,
                uncheckedBorderColor = cs.onBackground,
            ),
        )
    }
}

@Composable
fun MetroSectionHeading(text: String, modifier: Modifier = Modifier) {
    val extras = LocalMetroExtras.current
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
        color = extras.accent,
        modifier = modifier
            .padding(top = 18.dp, bottom = 8.dp)
            .semantics { heading() },
    )
}

@Composable
fun MetroEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val extras = LocalMetroExtras.current
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = extras.subtleText,
            modifier = Modifier.size(48.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = cs.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = extras.subtleText,
        )
    }
}
