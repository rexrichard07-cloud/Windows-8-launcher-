package com.example.data

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.Settings
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class InstalledApp(
    val label: String,
    val packageName: String,
    val isBuiltInHub: Boolean = false,
    val hubRoute: HubRoute? = null,
    val colorKey: String = "accent",
    val iconBitmap: Bitmap? = null,
)

object DefaultLauncherHelper {
    fun isDefaultLauncher(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
        } else {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            resolved?.activityInfo?.packageName == context.packageName
        }
    }

    fun getCurrentDefaultLauncherLabel(context: Context): String {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        val pkg = resolved?.activityInfo?.packageName ?: return "None selected"
        if (pkg == context.packageName) return "Metro Phone (this app)"
        return try {
            val info = context.packageManager.getApplicationInfo(pkg, 0)
            context.packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            pkg
        }
    }

    fun createRequestDefaultIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            } else {
                Intent(Settings.ACTION_HOME_SETTINGS)
            }
        } else {
            Intent(Settings.ACTION_HOME_SETTINGS)
        }
    }

    fun isDefaultDialer(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        } else {
            val telecom = context.getSystemService(android.telecom.TelecomManager::class.java)
            telecom?.defaultDialerPackage == context.packageName
        }
    }

    fun isDefaultSms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_SMS) == true
        } else {
            android.provider.Telephony.Sms.getDefaultSmsPackage(context) == context.packageName
        }
    }

    fun createRequestDialerIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
            } else {
                Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
            }
        } else {
            Intent(android.telecom.TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
                putExtra(android.telecom.TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
            }
        }
    }

    fun createRequestSmsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_SMS)) {
                roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS)
            } else {
                Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
            }
        } else {
            Intent(android.provider.Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT).apply {
                putExtra(android.provider.Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, context.packageName)
            }
        }
    }

    fun createDefaultAppsSettingsIntent(): Intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)

    fun createHomeSettingsIntent(): Intent = Intent(Settings.ACTION_HOME_SETTINGS)

    fun createAccessibilitySettingsIntent(): Intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
}

object InstalledAppsLoader {
    fun builtInHubApps(): List<InstalledApp> = listOf(
        InstalledApp("Calculator", "hub:calculator", true, HubRoute.CALCULATOR, "calc"),
        InstalledApp("Calendar", "hub:calendar", true, HubRoute.CALENDAR, "calendar"),
        InstalledApp("Cortana", "hub:cortana", true, HubRoute.CORTANA, "cortana"),
        InstalledApp("Explorer", "hub:browser", true, HubRoute.BROWSER, "explorer"),
        InstalledApp("Facebook", "hub:facebook", true, HubRoute.FACEBOOK, "facebook"),
        InstalledApp("Files", "hub:files", true, HubRoute.FILES, "files"),
        InstalledApp("FM Radio", "hub:radio", true, HubRoute.RADIO, "orange"),
        InstalledApp("Live TV", "hub:tv", true, HubRoute.TV, "crimson"),
        InstalledApp("Messaging", "hub:sms", true, HubRoute.SMS, "accent"),
        InstalledApp("Music", "hub:music", true, HubRoute.MUSIC, "music"),
        InstalledApp("Notifications", "hub:notifications", true, HubRoute.NOTIFICATIONS, "teal"),
        InstalledApp("People", "hub:contacts", true, HubRoute.CONTACTS, "amber"),
        InstalledApp("Phone", "hub:phone", true, HubRoute.PHONE, "phone"),
        InstalledApp("Photos", "hub:photos", true, HubRoute.PHOTOS, "magenta"),
        InstalledApp("Settings", "hub:settings", true, HubRoute.SETTINGS, "settings"),
        InstalledApp("Store", "hub:store", true, HubRoute.STORE, "emerald"),
        InstalledApp("Video", "hub:video", true, HubRoute.VIDEO, "video"),
        InstalledApp("Weather", "hub:weather", true, HubRoute.WEATHER, "cyan"),
        InstalledApp("WhatsApp", "hub:whatsapp", true, HubRoute.WHATSAPP, "whatsapp"),
        InstalledApp("YouTube", "hub:youtube", true, HubRoute.YOUTUBE, "youtube"),
    )

    suspend fun loadAllApps(context: Context): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val deviceApps = resolved
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val label = info.loadLabel(pm).toString()
                val drawable = try {
                    info.loadIcon(pm)
                } catch (_: Exception) {
                    null
                }
                InstalledApp(
                    label = label,
                    packageName = info.activityInfo.packageName,
                    isBuiltInHub = false,
                    iconBitmap = drawable?.toSafeBitmap(96),
                )
            }

        (builtInHubApps() + deviceApps).sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    fun launchApp(context: Context, packageName: String): Boolean {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent != null) {
                context.startActivity(intent)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun Drawable.toSafeBitmap(sizePx: Int): Bitmap? {
        return try {
            if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
                return bitmap
            }
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            setBounds(0, 0, canvas.width, canvas.height)
            draw(canvas)
            bmp
        } catch (_: Exception) {
            null
        }
    }
}

object SystemActionsHelper {
    fun dialNumber(context: Context, number: String, directCall: Boolean): DialResult {
        return TelecomDialerHelper.placeCall(context, number, directCall)
    }

    fun openSmsComposer(context: Context, number: String, body: String) {
        val uri = Uri.parse("smsto:${Uri.encode(number.trim())}")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openExternalUrl(context: Context, url: String) {
        val safeUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun exportCalendarEvent(context: Context, event: CalendarEvent) {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, event.title)
            putExtra(CalendarContract.Events.EVENT_LOCATION, event.location)
            putExtra(CalendarContract.Events.DESCRIPTION, "${event.dateIso} ${event.startTime}-${event.endTime}\n${event.notes}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun shareText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(chooser) }
    }

    suspend fun loadDeviceContacts(context: Context): List<QuickContact> = withContext(Dispatchers.IO) {
        val result = mutableListOf<QuickContact>()
        try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                ),
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
            )
            cursor?.use {
                val nameIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                var count = 0
                while (it.moveToNext() && count < 150) {
                    val name = if (nameIdx >= 0) it.getString(nameIdx).orEmpty() else ""
                    val num = if (numIdx >= 0) it.getString(numIdx).orEmpty() else ""
                    if (name.isNotBlank() && num.isNotBlank()) {
                        result.add(QuickContact(id = -(count + 1L), name = name, number = num, label = "Device"))
                        count++
                    }
                }
            }
        } catch (_: Exception) {
            // Permission not granted or unavailable
        }
        result
    }

    data class StorageStats(val usedBytes: Long, val totalBytes: Long, val freeBytes: Long)

    fun readStorageStats(): StorageStats {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes
            val free = stat.availableBytes
            StorageStats(usedBytes = (total - free).coerceAtLeast(0L), totalBytes = total, freeBytes = free)
        } catch (_: Exception) {
            StorageStats(0L, 1L, 1L)
        }
    }

    fun getAppWorkspaceDir(context: Context): File {
        val dir = File(context.filesDir, "metro_files")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }
}

class SpeechAnnouncer(context: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                ready = true
            }
        }
    }

    fun speak(text: String) {
        if (ready && text.isNotBlank()) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "metro_tts_${System.nanoTime()}")
        }
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ready = false
    }
}
