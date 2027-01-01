package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CortanaReply(
    val text: String,
    val launchHub: HubRoute? = null,
    val launchPackage: String? = null,
)

/**
 * Real on-device Cortana skill engine.
 * Handles time, date, math (via CalculatorEngine), live device telemetry (via AndroidSystemReader),
 * hub/app launching, and honest offline/cloud-AI notices (never fakes LLM replies).
 */
class LocalCortanaEngine(private val context: Context) {
    fun answer(rawPrompt: String, installedApps: List<InstalledApp> = emptyList()): CortanaReply {
        val q = rawPrompt.trim()
        val lower = q.lowercase(Locale.getDefault())

        // 1. Launch app or built-in hub
        if (lower.startsWith("open ") || lower.startsWith("launch ") || lower.startsWith("start ")) {
            val target = lower
                .removePrefix("open ")
                .removePrefix("launch ")
                .removePrefix("start ")
                .trim()
            val hubMatch = HubRoute.entries.firstOrNull {
                it != HubRoute.HOME && (it.label.lowercase() == target || it.key == target)
            } ?: when {
                target.contains("message") || target.contains("sms") || target.contains("text") -> HubRoute.SMS
                target.contains("contact") || target.contains("people") -> HubRoute.CONTACTS
                target.contains("browser") || target.contains("internet") || target.contains("web") -> HubRoute.BROWSER
                target.contains("notif") -> HubRoute.NOTIFICATIONS
                else -> null
            }
            if (hubMatch != null) {
                return CortanaReply("Opening ${hubMatch.label}...", launchHub = hubMatch)
            }
            val appMatch = installedApps.firstOrNull { it.label.lowercase().contains(target) }
            if (appMatch != null) {
                return if (appMatch.isBuiltInHub && appMatch.hubRoute != null) {
                    CortanaReply("Opening ${appMatch.label}...", launchHub = appMatch.hubRoute)
                } else {
                    CortanaReply("Launching ${appMatch.label}...", launchPackage = appMatch.packageName)
                }
            }
            return CortanaReply("I couldn't find an app matching \"$target\". Check the Apps list to confirm it's installed.")
        }

        // 2. Time / date
        if (lower.contains("time") && !lower.contains("timer")) {
            val now = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
            return CortanaReply("It is currently $now.")
        }
        if (lower.contains("date") || lower.contains("today") || lower.contains("what day")) {
            val today = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault()))
            return CortanaReply("Today is $today.")
        }

        // 3. Math evaluation using real CalculatorEngine
        val mathCandidate = lower
            .removePrefix("calculate ")
            .removePrefix("compute ")
            .removePrefix("what is ")
            .removePrefix("what's ")
            .removeSuffix("?")
            .trim()
        if (mathCandidate.any(Char::isDigit) && mathCandidate.any { it in "+-*/^()×÷%√" || it == 's' || it == 'c' || it == 't' }) {
            val eval = CalculatorEngine.evaluate(mathCandidate, useDegrees = true)
            if (eval.isSuccess) {
                return CortanaReply("$mathCandidate = ${CalculatorEngine.formatResult(eval.getOrThrow())}")
            }
        }

        // 4. Device telemetry
        if (lower.contains("battery") || lower.contains("storage") || lower.contains("ram") || lower.contains("memory") || lower.contains("device info") || lower.contains("phone info") || lower.contains("wifi") || lower.contains("network")) {
            val snap = AndroidSystemReader.readSnapshot(context)
            return when {
                lower.contains("battery") -> CortanaReply("Battery is at ${snap.batteryPercent}% (${snap.batteryCharging}, ${snap.batteryTempC}). Power saver is ${if (snap.powerSaveMode) "on" else "off"}.")
                lower.contains("storage") -> CortanaReply("Storage: ${SystemActionsHelper.formatBytes(snap.storageFreeBytes)} free of ${SystemActionsHelper.formatBytes(snap.storageTotalBytes)}.")
                lower.contains("ram") || lower.contains("memory") -> CortanaReply("Memory used: ${SystemActionsHelper.formatBytes(snap.ramUsedBytes)} of ${SystemActionsHelper.formatBytes(snap.ramTotalBytes)}.")
                lower.contains("wifi") || lower.contains("network") -> CortanaReply("Wi-Fi: ${snap.wifiStatus}. Cellular: ${snap.cellularStatus}. Airplane mode: ${if (snap.airplaneMode) "On" else "Off"}.")
                else -> CortanaReply(
                    "${snap.deviceModel}\nAndroid ${snap.androidVersion} (API ${snap.apiLevel})\n" +
                        "Battery: ${snap.batteryPercent}% · Storage free: ${SystemActionsHelper.formatBytes(snap.storageFreeBytes)}\n" +
                        "Display: ${snap.screenMetrics}",
                )
            }
        }

        // 5. Friendly quick help
        if (lower in setOf("hi", "hello", "hey", "help", "what can you do", "commands")) {
            return CortanaReply(
                "I'm your on-device Cortana assistant! I can handle:\n" +
                    "• App launching (e.g. \"open music\", \"launch calculator\")\n" +
                    "• Live time & date (\"what time is it\")\n" +
                    "• Math calculations (\"what is 125 * 8\")\n" +
                    "• Real device info (\"battery\", \"storage\", \"ram\", \"wifi\")\n\n" +
                    "For open-ended cloud AI answers, connect a secure backend or enable Firebase AI Logic.",
            )
        }

        // 6. Connectivity check + honest cloud AI limitation notice
        val online = isOnline()
        return if (!online) {
            CortanaReply("You're currently offline. I can still launch apps, calculate math, and report device stats, battery, time, and date.")
        } else {
            CortanaReply(
                "Online web AI is not connected in this build (no API key is embedded for security).\n" +
                    "Ask me to open an app, calculate math, check battery/storage/RAM/Wi-Fi, or tell the time and date.",
            )
        }
    }

    private fun isOnline(): Boolean = runCatching {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)
}
