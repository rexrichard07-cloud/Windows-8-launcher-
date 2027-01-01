package com.example.data

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.components.MetroSectionHeading
import com.example.ui.components.MetroToggleRow
import com.example.ui.components.contentColorFor
import com.example.ui.theme.LocalMetroExtras
import com.example.ui.theme.MetroAccents
import com.example.ui.theme.accentById

/**
 * Per-hub customizable appearance & behavior options.
 * Every built-in app stores its own accent color plus app-specific toggles.
 */
data class HubAppConfig(
    val colorId: String = "", // empty string = inherit unified Lumia Start accent color
    val optionA: Boolean = true,
    val optionB: Boolean = false,
    val optionC: Boolean = false,
    val choice: String = "default",
)

data class AllHubConfigs(
    val phone: HubAppConfig = HubAppConfig(optionA = true /* DTMF tones */, optionB = false /* Show SIM text */, optionC = false /* Direct call */),
    val sms: HubAppConfig = HubAppConfig(optionA = true /* Show timestamps */, optionB = false /* Outlined bubbles */, choice = "24h"),
    val contacts: HubAppConfig = HubAppConfig(optionA = true /* Show favorites first */, optionB = true /* Show photos */),
    val browser: HubAppConfig = HubAppConfig(optionA = true /* JavaScript */, optionB = false /* Desktop UA */, optionC = true /* Progress bar */),
    val facebook: HubAppConfig = HubAppConfig(optionA = true /* Show nav bar */, optionB = false /* Compact header */),
    val youtube: HubAppConfig = HubAppConfig(optionA = true /* Autoplay */, optionB = false /* Compact header */, choice = "home"),
    val calendar: HubAppConfig = HubAppConfig(optionA = true /* Live tile preview */, optionB = false /* Week starts Monday */),
    val files: HubAppConfig = HubAppConfig(optionA = false /* Show hidden files */, optionB = true /* Sort folders first */),
    val calculator: HubAppConfig = HubAppConfig(optionA = true /* Save history */, optionB = true /* Vibrate on key */, optionC = true /* DEG mode */),
    val settings: HubAppConfig = HubAppConfig(),
    val cortana: HubAppConfig = HubAppConfig(optionA = true /* Auto-speak replies */, optionB = true /* Show pulsing ring */, optionC = true /* Voice input enabled */),
    val video: HubAppConfig = HubAppConfig(optionA = true /* Auto-play on load */, optionB = false /* Loop video */, optionC = false /* Start muted */),
    val music: HubAppConfig = HubAppConfig(optionA = true /* Auto-play next track */, optionB = false /* Shuffle */, optionC = false /* Repeat all */),
    val whatsapp: HubAppConfig = HubAppConfig(optionA = true /* Show nav bar */, optionB = true /* Desktop Web mode */),
    val notifications: HubAppConfig = HubAppConfig(optionA = true /* Show timestamps */),
    val photos: HubAppConfig = HubAppConfig(optionA = true /* Live tile slideshow */),
    val weather: HubAppConfig = HubAppConfig(optionA = false /* Use Fahrenheit */),
    val tv: HubAppConfig = HubAppConfig(optionA = true /* Auto-hide controls */),
    val store: HubAppConfig = HubAppConfig(optionA = true /* Show installed badges */),
    val radio: HubAppConfig = HubAppConfig(optionA = true /* Background stream */),
) {
    fun forHub(route: HubRoute): HubAppConfig = when (route) {
        HubRoute.PHONE -> phone
        HubRoute.SMS -> sms
        HubRoute.CONTACTS -> contacts
        HubRoute.BROWSER -> browser
        HubRoute.FACEBOOK -> facebook
        HubRoute.YOUTUBE -> youtube
        HubRoute.CALENDAR -> calendar
        HubRoute.FILES -> files
        HubRoute.CALCULATOR -> calculator
        HubRoute.SETTINGS -> settings
        HubRoute.CORTANA -> cortana
        HubRoute.VIDEO -> video
        HubRoute.MUSIC -> music
        HubRoute.WHATSAPP -> whatsapp
        HubRoute.NOTIFICATIONS -> notifications
        HubRoute.PHOTOS -> photos
        HubRoute.WEATHER -> weather
        HubRoute.TV -> tv
        HubRoute.STORE -> store
        HubRoute.RADIO -> radio
        HubRoute.HOME -> HubAppConfig()
    }

    fun resolvedColor(route: HubRoute, unifiedAccentId: String, useUnified: Boolean): Color {
        val cfg = forHub(route)
        return when {
            cfg.colorId.isNotBlank() -> accentById(cfg.colorId).color
            useUnified -> accentById(unifiedAccentId).color
            else -> accentById(defaultColorIdFor(route)).color
        }
    }

    fun withHub(route: HubRoute, config: HubAppConfig): AllHubConfigs = when (route) {
        HubRoute.PHONE -> copy(phone = config)
        HubRoute.SMS -> copy(sms = config)
        HubRoute.CONTACTS -> copy(contacts = config)
        HubRoute.BROWSER -> copy(browser = config)
        HubRoute.FACEBOOK -> copy(facebook = config)
        HubRoute.YOUTUBE -> copy(youtube = config)
        HubRoute.CALENDAR -> copy(calendar = config)
        HubRoute.FILES -> copy(files = config)
        HubRoute.CALCULATOR -> copy(calculator = config)
        HubRoute.SETTINGS -> copy(settings = config)
        HubRoute.CORTANA -> copy(cortana = config)
        HubRoute.VIDEO -> copy(video = config)
        HubRoute.MUSIC -> copy(music = config)
        HubRoute.WHATSAPP -> copy(whatsapp = config)
        HubRoute.NOTIFICATIONS -> copy(notifications = config)
        HubRoute.PHOTOS -> copy(photos = config)
        HubRoute.WEATHER -> copy(weather = config)
        HubRoute.TV -> copy(tv = config)
        HubRoute.STORE -> copy(store = config)
        HubRoute.RADIO -> copy(radio = config)
        HubRoute.HOME -> this
    }

    companion object {
        fun defaultColorIdFor(route: HubRoute): String = when (route) {
            HubRoute.PHONE -> "red"
            HubRoute.SMS -> "red"
            HubRoute.CONTACTS -> "amber"
            HubRoute.BROWSER -> "red"
            HubRoute.FACEBOOK -> "cobalt"
            HubRoute.YOUTUBE -> "crimson"
            HubRoute.CALENDAR -> "red"
            HubRoute.FILES -> "amber"
            HubRoute.CALCULATOR -> "teal"
            HubRoute.SETTINGS -> "steel"
            HubRoute.CORTANA -> "cobalt"
            HubRoute.VIDEO -> "crimson"
            HubRoute.MUSIC -> "magenta"
            HubRoute.WHATSAPP -> "emerald"
            HubRoute.NOTIFICATIONS -> "teal"
            HubRoute.PHOTOS -> "magenta"
            HubRoute.WEATHER -> "cyan"
            HubRoute.TV -> "crimson"
            HubRoute.STORE -> "emerald"
            HubRoute.RADIO -> "orange"
            HubRoute.HOME -> "red"
        }
    }
}

/**
 * Reusable WP8-styled modal allowing users to customize any built-in app's color
 * (live-updating both the hub and its Start tile!) plus app-specific options.
 */
@Composable
fun HubSettingsDialog(
    hubTitle: String,
    route: HubRoute,
    config: HubAppConfig,
    unifiedAccentColor: Color,
    optionLabels: List<Triple<String, String, Boolean>>,
    onToggleOption: (index: Int, value: Boolean) -> Unit,
    onColorSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceVariant,
        title = {
            Text(
                text = "$hubTitle settings",
                style = MaterialTheme.typography.headlineSmall,
                color = cs.onBackground,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                MetroSectionHeading("Hub & tile color")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onColorSelected("") }
                        .border(
                            width = if (config.colorId.isEmpty()) 2.dp else 1.dp,
                            color = if (config.colorId.isEmpty()) cs.onBackground else extras.borderColor,
                        )
                        .background(unifiedAccentColor.copy(alpha = 0.22f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Use Start screen accent",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onBackground,
                    )
                    if (config.colorId.isEmpty()) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                MetroAccents.chunked(5).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        row.forEach { accent ->
                            val selected = config.colorId == accent.id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .background(accent.color)
                                    .border(
                                        width = if (selected) 3.dp else 0.dp,
                                        color = if (selected) cs.onBackground else Color.Transparent,
                                    )
                                    .clickable { onColorSelected(accent.id) }
                                    .semantics { contentDescription = "${accent.name} color for $hubTitle" },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = contentColorFor(accent.color),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (optionLabels.isNotEmpty()) {
                    MetroSectionHeading("App options")
                    optionLabels.forEachIndexed { idx, (title, subtitle, checked) ->
                        MetroToggleRow(
                            title = title,
                            subtitle = subtitle,
                            checked = checked,
                            onCheckedChange = { onToggleOption(idx, it) },
                        )
                        if (idx < optionLabels.lastIndex) {
                            HorizontalDivider(color = extras.borderColor)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("DONE", color = extras.accent)
            }
        },
    )
}
