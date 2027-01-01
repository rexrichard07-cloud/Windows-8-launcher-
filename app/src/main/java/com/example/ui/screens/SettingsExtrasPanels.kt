package com.example.ui.screens

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.LocaleList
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.AllHubConfigs
import com.example.data.BackupManager
import com.example.data.HubRoute
import com.example.data.LauncherSettings
import com.example.data.NotificationCenterHelper
import com.example.data.SecurityManager
import com.example.data.SettingsStore
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.MetroSectionHeading
import com.example.ui.components.MetroToggleRow
import com.example.ui.theme.LocalMetroExtras
import kotlinx.coroutines.launch
import java.util.Locale

data class SupportedLanguage(val code: String, val nativeName: String, val englishName: String, val rtl: Boolean = false)

val supportedLanguages = listOf(
    SupportedLanguage("", "System default", "Follow phone language"),
    SupportedLanguage("en", "English", "English"),
    SupportedLanguage("fr", "Français", "French"),
    SupportedLanguage("pt", "Português", "Portuguese"),
    SupportedLanguage("es", "Español", "Spanish"),
    SupportedLanguage("ar", "العربية", "Arabic (RTL)", rtl = true),
    SupportedLanguage("zh", "中文", "Chinese"),
    SupportedLanguage("de", "Deutsch", "German"),
    SupportedLanguage("sw", "Kiswahili", "Swahili"),
    SupportedLanguage("ny", "Chichewa", "Chichewa"),
    SupportedLanguage("yo", "Yorùbá", "Yoruba"),
    SupportedLanguage("ha", "Hausa", "Hausa"),
    SupportedLanguage("zu", "isiZulu", "Zulu"),
    SupportedLanguage("af", "Afrikaans", "Afrikaans"),
    SupportedLanguage("am", "አማርኛ", "Amharic"),
)

fun applyAppLocale(context: Context, code: String) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val lm = context.getSystemService(LocaleManager::class.java)
            lm?.applicationLocales = if (code.isBlank()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(code)
        } else {
            val locale = if (code.isBlank()) Locale.getDefault() else Locale.forLanguageTag(code)
            Locale.setDefault(locale)
            val res = context.resources
            val cfg = res.configuration
            cfg.setLocale(locale)
            cfg.setLayoutDirection(locale)
            @Suppress("DEPRECATION")
            res.updateConfiguration(cfg, res.displayMetrics)
            (context as? Activity)?.recreate()
        }
    }
}

@Composable
fun SettingsLanguageSecurityBackupTab(
    settings: LauncherSettings,
    hubConfigs: AllHubConfigs,
    hubColor: Color,
    onLanguageSelected: (String) -> Unit,
    onPinLockChanged: (Boolean) -> Unit,
    onBiometricChanged: (Boolean) -> Unit,
    onAutoLockChanged: (Boolean) -> Unit,
    onToggleLockedHub: (HubRoute, Boolean) -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val scope = rememberCoroutineScope()
    val store = remember { SettingsStore(context.applicationContext) }

    var pinDialogMode by remember { mutableStateOf<String?>(null) } // "set" | "remove"
    var hasPin by remember { mutableStateOf(SecurityManager.hasPinSet(context)) }
    val bioAvailable = remember { SecurityManager.isBiometricAvailable(context) }

    var backupPassphrase by remember { mutableStateOf("") }
    var backupStatus by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = BackupManager.exportJson(context, settings, hubConfigs, backupPassphrase.trim())
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                    backupStatus = if (backupPassphrase.isNotBlank()) "Encrypted backup saved." else "Backup saved."
                }.onFailure {
                    backupStatus = "Export failed: ${it.message}"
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
                    val payload = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                    val result = BackupManager.importJson(context, store, payload, backupPassphrase.trim())
                    backupStatus = result.getOrElse { "Restore failed: ${it.message}" }
                }.onFailure {
                    backupStatus = "Restore failed: ${it.message}"
                }
            }
        }
    }

    val lockedSet = remember(settings.lockedAppIdsCsv) {
        settings.lockedAppIdsCsv.split(',').filter { it.isNotBlank() }.toSet()
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // --- Notifications Listener ---
        MetroSectionHeading("Notifications")
        val listenerOn = remember { NotificationCenterHelper.isListenerEnabled(context) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, extras.borderColor)
                .clickable { NotificationCenterHelper.openListenerSettings(context) }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = hubColor)
            Column(modifier = Modifier.weight(1f)) {
                Text("App Notification Access", style = MaterialTheme.typography.titleSmall, color = cs.onBackground)
                Text(
                    if (listenerOn) "Enabled — mirroring approved app alerts" else "Tap to grant opt-in access in Android Settings",
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.subtleText,
                )
            }
        }

        // --- Privacy & Security ---
        MetroSectionHeading("Privacy & Security")
        MetroPrimaryButton(
            text = if (hasPin) "Change PIN code" else "Set PIN code",
            icon = Icons.Default.Lock,
            onClick = { pinDialogMode = "set" },
            modifier = Modifier.testTag("settings_set_pin"),
        )
        if (hasPin) {
            TextButton(onClick = { pinDialogMode = "remove" }) {
                Text("REMOVE PIN", color = cs.error)
            }
            MetroToggleRow(
                title = "Enable PIN lock",
                subtitle = "Protect locked hubs and optional app startup lock",
                checked = settings.pinLockEnabled,
                onCheckedChange = onPinLockChanged,
            )
            if (bioAvailable) {
                MetroToggleRow(
                    title = "Biometric unlock",
                    subtitle = "Allow fingerprint / face authentication via Android BiometricPrompt",
                    checked = settings.biometricEnabled,
                    onCheckedChange = onBiometricChanged,
                )
            }
            MetroToggleRow(
                title = "Auto-lock on resume",
                subtitle = "Require PIN/biometric when returning to Windows Phone 1020",
                checked = settings.autoLockOnResume,
                onCheckedChange = onAutoLockChanged,
            )
            Text("Locked built-in hubs", style = MaterialTheme.typography.labelLarge, color = hubColor)
            listOf(HubRoute.SMS, HubRoute.FILES, HubRoute.WHATSAPP, HubRoute.FACEBOOK, HubRoute.CONTACTS).forEach { r ->
                MetroToggleRow(
                    title = "Lock ${r.label}",
                    subtitle = "Prompt for PIN before opening ${r.label}",
                    checked = r.key in lockedSet,
                    onCheckedChange = { onToggleLockedHub(r, it) },
                )
            }
        }

        // --- Backup & Restore ---
        MetroSectionHeading("Backup & Restore")
        Text(
            "Saves theme, wallpaper mode, tile layout, folders, playlists, and blocked numbers. PINs and private messages are never exported.",
            style = MaterialTheme.typography.bodySmall,
            color = extras.subtleText,
        )
        OutlinedTextField(
            value = backupPassphrase,
            onValueChange = { backupPassphrase = it },
            label = { Text("Optional encryption passphrase") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("backup_passphrase"),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                MetroPrimaryButton(
                    text = "Export backup",
                    icon = Icons.Default.FileUpload,
                    onClick = { exportLauncher.launch("wp1020_backup.json") },
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                MetroPrimaryButton(
                    text = "Import backup",
                    icon = Icons.Default.FileDownload,
                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                )
            }
        }
        if (backupStatus.isNotBlank()) {
            Text(backupStatus, style = MaterialTheme.typography.bodySmall, color = hubColor)
        }

        // --- International Languages (14 + System Default) ---
        MetroSectionHeading("Language (14 supported + RTL)")
        supportedLanguages.forEach { lang ->
            val selected = settings.languageCode == lang.code
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (selected) hubColor.copy(alpha = 0.16f) else Color.Transparent)
                    .clickable {
                        onLanguageSelected(lang.code)
                        applyAppLocale(context, lang.code)
                    }
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        lang.nativeName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal),
                        color = cs.onBackground,
                    )
                    Text(lang.englishName, style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                }
                if (selected) Icon(Icons.Default.Check, contentDescription = "Selected", tint = hubColor)
            }
            HorizontalDivider(color = extras.borderColor)
        }

        // --- About Windows Phone 1020 ---
        MetroSectionHeading("About Windows Phone 1020")
        Text(
            "Windows Phone 1020 · Lumia-inspired Metro launcher\n" +
                "• Phone & SMS use real Android Telecom / Telephony APIs and roles.\n" +
                "• Contacts uses Android ContactsContract with vCard backup.\n" +
                "• WhatsApp & Facebook hubs open official HTTPS web sessions (passwords are never collected by this app).\n" +
                "• Cortana runs locally on-device for apps, math, time/date, and device info without hardcoded API keys.",
            style = MaterialTheme.typography.bodySmall,
            color = extras.subtleText,
        )
        Spacer(modifier = Modifier.height(16.dp))
    }

    if (pinDialogMode == "set") {
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { pinDialogMode = null },
            containerColor = cs.surfaceVariant,
            title = { Text("Set 4–8 digit PIN", color = cs.onBackground) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) newPin = it },
                        label = { Text("New PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) confirmPin = it },
                        label = { Text("Confirm PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    err?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error) }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when {
                            newPin.length < 4 -> err = "PIN must be at least 4 digits."
                            newPin != confirmPin -> err = "PINs do not match."
                            else -> {
                                SecurityManager.setPin(context, newPin)
                                hasPin = true
                                onPinLockChanged(true)
                                pinDialogMode = null
                            }
                        }
                    },
                ) { Text("SAVE", color = hubColor) }
            },
            dismissButton = { TextButton(onClick = { pinDialogMode = null }) { Text("CANCEL") } },
        )
    }

    if (pinDialogMode == "remove") {
        AlertDialog(
            onDismissRequest = { pinDialogMode = null },
            containerColor = cs.surfaceVariant,
            title = { Text("Remove PIN?", color = cs.onBackground) },
            text = { Text("App lock protection will be disabled.", color = extras.subtleText) },
            confirmButton = {
                TextButton(
                    onClick = {
                        SecurityManager.clearPin(context)
                        hasPin = false
                        onPinLockChanged(false)
                        onBiometricChanged(false)
                        onAutoLockChanged(false)
                        pinDialogMode = null
                    },
                ) { Text("REMOVE", color = cs.error) }
            },
            dismissButton = { TextButton(onClick = { pinDialogMode = null }) { Text("CANCEL") } },
        )
    }
}
