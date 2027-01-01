package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.ContactsRepository
import com.example.data.DeviceContact
import com.example.ui.components.MetroEmptyState
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.contentColorFor
import com.example.ui.theme.LocalMetroExtras
import kotlinx.coroutines.launch

@Composable
fun ContactsScreen(
    hubColor: Color,
    showBatteryPercent: Boolean = false,
    onCall: (number: String, name: String) -> Unit,
    onMessage: (number: String) -> Unit,
    onOpenHubSettings: () -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0: all, 1: favorites, 2: import/export
    var query by remember { mutableStateOf("") }
    var contacts by remember { mutableStateOf<List<DeviceContact>>(emptyList()) }
    var statusMessage by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingContact by remember { mutableStateOf<DeviceContact?>(null) }
    var deletingContact by remember { mutableStateOf<DeviceContact?>(null) }

    var hasReadPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var hasWritePerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED,
        )
    }

    fun reload() {
        scope.launch {
            contacts = ContactsRepository.loadContacts(context)
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { res ->
        hasReadPerm = res[Manifest.permission.READ_CONTACTS] == true || hasReadPerm
        hasWritePerm = res[Manifest.permission.WRITE_CONTACTS] == true || hasWritePerm
        if (hasReadPerm) reload()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/vcard"),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val vcf = ContactsRepository.exportVCard(contacts)
                    context.contentResolver.openOutputStream(uri)?.use { it.write(vcf.toByteArray(Charsets.UTF_8)) }
                    statusMessage = "Exported ${contacts.size} contacts to vCard."
                }.onFailure {
                    statusMessage = "Export failed: ${it.message}"
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                    val count = ContactsRepository.importVCard(context, text)
                    statusMessage = "Imported $count contact(s)."
                    reload()
                }.onFailure {
                    statusMessage = "Import failed: ${it.message}"
                }
            }
        }
    }

    LaunchedEffect(hasReadPerm) {
        if (hasReadPerm) reload()
    }

    val filtered = remember(contacts, query, selectedTab) {
        val base = if (selectedTab == 1) contacts.filter { it.isFavorite } else contacts
        if (query.isBlank()) base
        else base.filter { it.name.contains(query, true) || it.number.contains(query, true) }
    }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "people",
            tabs = listOf("all", "favorites", "manage"),
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            onBack = onBack,
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
        )

        if (!hasReadPerm) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MetroEmptyState(
                    icon = Icons.Default.Person,
                    title = "Contacts permission needed",
                    subtitle = "Allow access to view, add, edit, favorite, and call your Android contacts.",
                )
                MetroPrimaryButton(
                    text = "Grant Contacts Permission",
                    onClick = {
                        permLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS))
                    },
                    modifier = Modifier.testTag("contacts_grant_perm"),
                )
            }
        } else if (selectedTab == 2) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Contacts (${contacts.size})", style = MaterialTheme.typography.headlineSmall, color = cs.onBackground)
                if (statusMessage.isNotBlank()) {
                    Text(statusMessage, style = MaterialTheme.typography.bodyMedium, color = hubColor)
                }
                MetroPrimaryButton(
                    text = "Add new contact",
                    icon = Icons.Default.Add,
                    onClick = {
                        if (!hasWritePerm) {
                            permLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS))
                        } else {
                            showAddDialog = true
                        }
                    },
                )
                MetroPrimaryButton(
                    text = "Export contacts (.vcf)",
                    icon = Icons.Default.FileUpload,
                    onClick = { exportLauncher.launch("wp1020_contacts.vcf") },
                )
                MetroPrimaryButton(
                    text = "Import contacts (.vcf)",
                    icon = Icons.Default.FileDownload,
                    onClick = {
                        if (!hasWritePerm) {
                            permLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS))
                        } else {
                            importLauncher.launch(arrayOf("text/vcard", "text/x-vcard", "*/*"))
                        }
                    },
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search people") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("contacts_search"),
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(hubColor)
                        .clickable {
                            if (!hasWritePerm) {
                                permLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS))
                            } else {
                                showAddDialog = true
                            }
                        }
                        .testTag("contacts_add_btn")
                        .semantics { contentDescription = "Add contact" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = contentColorFor(hubColor))
                }
            }

            if (filtered.isEmpty()) {
                MetroEmptyState(
                    icon = Icons.Default.Person,
                    title = if (selectedTab == 1) "No favorites yet" else "No contacts found",
                    subtitle = if (selectedTab == 1) "Tap the star on a contact to pin them here." else "Add a contact or import a .vcf file.",
                )
            } else {
                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    items(filtered, key = { "${it.id}_${it.number}" }) { contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp).background(hubColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (!contact.photoUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = contact.photoUri,
                                        contentDescription = contact.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Text(
                                        text = contact.name.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = contentColorFor(hubColor),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    contact.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    color = cs.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    contact.number,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extras.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        ContactsRepository.setFavorite(context, contact.id, !contact.isFavorite)
                                        reload()
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = if (contact.isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                                    contentDescription = if (contact.isFavorite) "Remove favorite" else "Add favorite",
                                    tint = if (contact.isFavorite) hubColor else extras.subtleText,
                                )
                            }
                            IconButton(onClick = { onCall(contact.number, contact.name) }) {
                                Icon(Icons.Default.Call, contentDescription = "Call ${contact.name}", tint = hubColor)
                            }
                            IconButton(onClick = { onMessage(contact.number) }) {
                                Icon(Icons.Default.Message, contentDescription = "Message ${contact.name}", tint = cs.onBackground)
                            }
                            IconButton(onClick = { editingContact = contact }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit ${contact.name}", tint = extras.subtleText)
                            }
                            IconButton(onClick = { deletingContact = contact }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete ${contact.name}", tint = cs.error)
                            }
                        }
                        HorizontalDivider(color = extras.borderColor)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        ContactEditorDialog(
            title = "New contact",
            initialName = "",
            initialNumber = "",
            onDismiss = { showAddDialog = false },
            onConfirm = { name, number ->
                scope.launch {
                    val ok = ContactsRepository.insertContact(context, name, number)
                    statusMessage = if (ok) "Saved $name" else "Could not save contact (check write permission)."
                    reload()
                }
                showAddDialog = false
            },
        )
    }

    editingContact?.let { c ->
        ContactEditorDialog(
            title = "Edit contact",
            initialName = c.name,
            initialNumber = c.number,
            onDismiss = { editingContact = null },
            onConfirm = { name, number ->
                scope.launch {
                    val ok = ContactsRepository.updateContact(context, c.id, name, number)
                    statusMessage = if (ok) "Updated $name" else "Could not update contact."
                    reload()
                }
                editingContact = null
            },
        )
    }

    deletingContact?.let { c ->
        AlertDialog(
            onDismissRequest = { deletingContact = null },
            containerColor = cs.surfaceVariant,
            title = { Text("Delete contact?", color = cs.onBackground) },
            text = { Text("Remove ${c.name} (${c.number}) from Android Contacts?", color = extras.subtleText) },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            ContactsRepository.deleteContact(context, c.id)
                            reload()
                        }
                        deletingContact = null
                    },
                ) { Text("DELETE", color = cs.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingContact = null }) { Text("CANCEL", color = cs.onBackground) }
            },
        )
    }
}

@Composable
private fun ContactEditorDialog(
    title: String,
    initialName: String,
    initialNumber: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var name by remember { mutableStateOf(initialName) }
    var number by remember { mutableStateOf(initialNumber) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceVariant,
        title = { Text(title, color = cs.onBackground) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it },
                    label = { Text("Phone number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && number.isNotBlank(),
                onClick = { onConfirm(name, number) },
            ) { Text("SAVE") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL") }
        },
    )
}
