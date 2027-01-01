package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MediaCatalog
import com.example.data.StoreAppItem
import com.example.data.SystemActionsHelper
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.contentColorFor
import com.example.ui.theme.LocalMetroExtras
import com.example.ui.theme.accentById

@Composable
fun StoreScreen(
    hubColor: Color,
    showBatteryPercent: Boolean = false,
    onOpenHubSettings: () -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current

    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var refreshKey by remember { mutableIntStateOf(0) }

    val apps = remember(selectedCategory, searchQuery, refreshKey) {
        MediaCatalog.storeApps.filter { item ->
            val catOk = selectedCategory == "All" || item.category == selectedCategory
            val q = searchQuery.trim()
            val qOk = q.isBlank() || item.name.contains(q, true) || item.publisher.contains(q, true) || item.description.contains(q, true)
            catOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "store",
            onBack = onBack,
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
        )

        // Hero banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .background(hubColor)
                .padding(16.dp),
        ) {
            val fg = contentColorFor(hubColor)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.Store, contentDescription = null, tint = fg, modifier = Modifier.size(40.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Marketplace", style = MaterialTheme.typography.headlineSmall, color = fg)
                    Text(
                        "Official Google Play & F-Droid app links. Android verifies every download and install.",
                        style = MaterialTheme.typography.bodySmall,
                        color = fg.copy(alpha = 0.88f),
                    )
                }
            }
        }

        // Search input
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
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
                    Text("search store apps", style = MaterialTheme.typography.bodyMedium, color = extras.subtleText)
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onBackground),
                    cursorBrush = SolidColor(hubColor),
                    modifier = Modifier.fillMaxWidth().testTag("store_search_input"),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MediaCatalog.storeCategories.forEach { cat ->
                val active = cat == selectedCategory
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .background(if (active) hubColor else cs.surfaceVariant)
                        .border(1.dp, if (active) hubColor else extras.borderColor)
                        .clickable { selectedCategory = cat }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(cat, style = MaterialTheme.typography.labelMedium, color = if (active) contentColorFor(hubColor) else cs.onBackground)
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(apps, key = { it.id }) { item ->
                val installed = remember(item.packageName, refreshKey) {
                    MediaCatalog.isPackageInstalled(context, item.packageName)
                }
                StoreAppRow(
                    item = item,
                    installed = installed,
                    hubColor = hubColor,
                    onPrimaryClick = {
                        MediaCatalog.openAppOrStore(context, item)
                        refreshKey++
                    },
                    onAltClick = if (item.altDownloadUrl.isNotBlank()) {
                        { SystemActionsHelper.openExternalUrl(context, item.altDownloadUrl) }
                    } else null,
                )
                HorizontalDivider(color = extras.borderColor)
            }
            item {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Android requires user confirmation and Play Protect verification when installing apps, so Store opens official listings directly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.subtleText,
                    )
                    MetroPrimaryButton(
                        text = "Open Google Play Store",
                        filled = false,
                        icon = Icons.Default.OpenInNew,
                        onClick = { SystemActionsHelper.openExternalUrl(context, "https://play.google.com/store/apps") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun StoreAppRow(
    item: StoreAppItem,
    installed: Boolean,
    hubColor: Color,
    onPrimaryClick: () -> Unit,
    onAltClick: (() -> Unit)?,
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val badgeColor = accentById(item.accentId).color

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(54.dp).background(badgeColor),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = item.name.take(1).uppercase(),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Light),
                    color = contentColorFor(badgeColor),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(item.publisher, style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                    Icon(Icons.Default.Star, contentDescription = null, tint = hubColor, modifier = Modifier.size(14.dp))
                    Text(item.rating, style = MaterialTheme.typography.labelSmall, color = cs.onBackground)
                }
                Text(item.description, style = MaterialTheme.typography.bodySmall, color = extras.subtleText, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MetroPrimaryButton(
                text = if (installed) "Open app" else "Get / Install",
                accentColor = if (installed) hubColor else badgeColor,
                icon = if (installed) Icons.Default.OpenInNew else Icons.Default.Download,
                onClick = onPrimaryClick,
                modifier = Modifier.weight(1f),
                testTag = "store_btn_${item.id}",
            )
            if (onAltClick != null && item.altLabel.isNotBlank()) {
                MetroPrimaryButton(
                    text = item.altLabel,
                    filled = false,
                    onClick = onAltClick,
                )
            }
        }
    }
}
