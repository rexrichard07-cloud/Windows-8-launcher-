package com.example.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.Settings
import android.telecom.TelecomManager
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

sealed class DialResult {
    data object PlacedDirect : DialResult()
    data object OpenedDialer : DialResult()
    data class Error(val title: String, val message: String, val needsPermission: Boolean = false) : DialResult()
}

/**
 * Production Android Telecom, Telephony, Contacts lookup, and CallLog sync helper.
 * Never simulates fake calls — always reports real SIM, network, permission, or number errors.
 */
object TelecomDialerHelper {

    private val emergencyNumbers = setOf("911", "112", "999", "000", "110", "119", "100", "101", "102", "118")

    fun sanitizeForDial(raw: String): String {
        val trimmed = raw.trim()
        val sb = StringBuilder()
        trimmed.forEachIndexed { idx, ch ->
            when {
                ch.isDigit() || ch == '*' || ch == '#' || ch == ',' || ch == ';' -> sb.append(ch)
                ch == '+' && idx == 0 -> sb.append(ch)
                ch == '+' && sb.isEmpty() -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeForMatch(raw: String): String {
        val digits = raw.filter(Char::isDigit)
        return if (digits.length > 10) digits.takeLast(10) else digits.ifBlank { raw.trim() }
    }

    fun isValidDialNumber(cleaned: String): Boolean {
        if (cleaned.isBlank()) return false
        val hasDialableChar = cleaned.any { it.isDigit() || it == '*' || it == '#' }
        if (!hasDialableChar) return false
        if (cleaned == "+" || cleaned == ",") return false
        return cleaned.length <= 32
    }

    fun isEmergencyNumber(cleaned: String): Boolean {
        val digits = cleaned.filter(Char::isDigit)
        return digits in emergencyNumbers || runCatching {
            PhoneNumberUtils.isEmergencyNumber(digits)
        }.getOrDefault(false)
    }

    fun formatDuration(seconds: Long): String {
        if (seconds <= 0L) return "0:00"
        val hrs = seconds / 3600
        val mins = (seconds % 3600) / 60
        val secs = seconds % 60
        return if (hrs > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%d:%02d", mins, secs)
        }
    }

    fun checkTelephonyReadiness(context: Context, cleanedNumber: String): DialResult.Error? {
        if (isEmergencyNumber(cleanedNumber)) return null

        val hasTelephony = context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
        if (!hasTelephony) {
            return DialResult.Error(
                title = "No cellular radio",
                message = "This device does not support mobile voice calls (no telephony hardware detected).",
            )
        }

        val airplane = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)
        if (airplane) {
            return DialResult.Error(
                title = "Airplane mode is on",
                message = "Turn off Airplane mode in Quick Settings or Android Settings before placing a call.",
            )
        }

        val tm = context.getSystemService(TelephonyManager::class.java)
        if (tm != null) {
            when (tm.simState) {
                TelephonyManager.SIM_STATE_ABSENT -> {
                    return DialResult.Error(
                        title = "No SIM card",
                        message = "Insert an active SIM card (or enable eSIM) to place mobile calls.",
                    )
                }
                TelephonyManager.SIM_STATE_PIN_REQUIRED,
                TelephonyManager.SIM_STATE_PUK_REQUIRED,
                TelephonyManager.SIM_STATE_NETWORK_LOCKED,
                -> {
                    return DialResult.Error(
                        title = "SIM card locked",
                        message = "Unlock your SIM card before placing calls.",
                    )
                }
            }
        }
        return null
    }

    /**
     * Places a real call via [TelecomManager.placeCall] when possible (avoiding ACTION_DIAL self-loop
     * when Metro Phone is the default dialer). Falls back to ACTION_DIAL only when Metro Phone is
     * NOT the default dialer and direct calling is disabled/not granted.
     */
    fun placeCall(context: Context, rawNumber: String, preferDirectCall: Boolean): DialResult {
        val cleaned = sanitizeForDial(rawNumber)
        if (!isValidDialNumber(cleaned)) {
            return DialResult.Error(
                title = "Invalid phone number",
                message = "Enter a valid number using digits 0-9, optional leading +, *, or #.",
            )
        }

        val isDefault = DefaultLauncherHelper.isDefaultDialer(context)
        val hasCallPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE,
        ) == PackageManager.PERMISSION_GRANTED

        // Check SIM / Airplane mode / hardware readiness before dialing
        checkTelephonyReadiness(context, cleaned)?.let { return it }

        val telUri = Uri.fromParts("tel", cleaned, null)

        // Direct Telecom API path: mandatory when Metro Phone holds ROLE_DIALER (prevents self-loop)
        if (isDefault || (preferDirectCall && hasCallPerm)) {
            if (!hasCallPerm) {
                return DialResult.Error(
                    title = "Phone permission needed",
                    message = "Grant the Phone (CALL_PHONE) permission to place calls directly from Metro Phone.",
                    needsPermission = true,
                )
            }
            val telecom = context.getSystemService(TelecomManager::class.java)
            if (telecom != null) {
                return try {
                    telecom.placeCall(telUri, Bundle())
                    DialResult.PlacedDirect
                } catch (se: SecurityException) {
                    DialResult.Error(
                        title = "Call permission denied",
                        message = "Android blocked the call request. Grant Phone permission in App Settings.",
                        needsPermission = true,
                    )
                } catch (e: Exception) {
                    DialResult.Error(
                        title = "Unable to place call",
                        message = e.message ?: "The mobile network or dialer could not start the call.",
                    )
                }
            }
            return try {
                val intent = Intent(Intent.ACTION_CALL, telUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                DialResult.PlacedDirect
            } catch (e: Exception) {
                DialResult.Error(
                    title = "Call failed",
                    message = e.message ?: "Unable to launch the Android call service.",
                )
            }
        }

        // Non-default fallback: hand off to the device's default Phone app
        return try {
            val intent = Intent(Intent.ACTION_DIAL, telUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            DialResult.OpenedDialer
        } catch (e: Exception) {
            DialResult.Error(
                title = "No dialer available",
                message = "No phone app could handle this number. Set Metro Phone as the default Phone app.",
            )
        }
    }

    suspend fun lookupContactName(context: Context, number: String): String? = withContext(Dispatchers.IO) {
        if (number.isBlank()) return@withContext null
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return@withContext null
        }
        runCatching {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.takeIf { it.isNotBlank() } else null
            }
        }.getOrNull()
    }

    suspend fun recordCallDedup(
        context: Context,
        number: String,
        displayName: String,
        callType: String,
        timestamp: Long,
        durationSec: Long,
        callKey: String = "",
    ) = withContext(Dispatchers.IO) {
        val cleanNum = number.trim().ifBlank { "Unknown" }
        val db = AppDatabase.get(context.applicationContext)
        val dao = db.callDao()
        if (callKey.isNotBlank() && dao.findByCallKey(callKey) != null) return@withContext

        val existingNear = dao.findNearbyByNumber(
            number = cleanNum,
            minTime = timestamp - 20_000L,
            maxTime = timestamp + 20_000L,
        )
        val resolvedName = displayName.ifBlank {
            lookupContactName(context, cleanNum) ?: cleanNum
        }
        if (existingNear != null) {
            // Update duration/type if a more authoritative record arrives (e.g. from InCallService or system CallLog)
            dao.updateCall(
                id = existingNear.id,
                name = resolvedName.ifBlank { existingNear.name },
                callType = callType,
                durationSec = maxOf(existingNear.durationSec, durationSec),
            )
            return@withContext
        }

        dao.insert(
            CallRecord(
                name = resolvedName,
                number = cleanNum,
                callType = callType,
                timestamp = timestamp,
                durationSec = durationSec.coerceAtLeast(0L),
                callKey = callKey,
            ),
        )
    }

    suspend fun syncSystemCallLog(context: Context): Int = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) {
            return@withContext 0
        }
        var imported = 0
        val db = AppDatabase.get(context.applicationContext)
        val dao = db.callDao()
        runCatching {
            val projection = arrayOf(
                CallLog.Calls._ID,
                CallLog.Calls.NUMBER,
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE,
                CallLog.Calls.DURATION,
            )
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC",
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
                val numIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
                val nameIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
                val typeIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
                val dateIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
                val durIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)
                var count = 0
                while (cursor.moveToNext() && count < 150) {
                    count++
                    val sysId = cursor.getLong(idIdx)
                    val key = "sys_$sysId"
                    if (dao.findByCallKey(key) != null) continue
                    val number = cursor.getString(numIdx).orEmpty().ifBlank { "Unknown" }
                    val cachedName = cursor.getString(nameIdx).orEmpty()
                    val type = when (cursor.getInt(typeIdx)) {
                        CallLog.Calls.INCOMING_TYPE -> "incoming"
                        CallLog.Calls.OUTGOING_TYPE -> "outgoing"
                        CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE, CallLog.Calls.BLOCKED_TYPE -> "missed"
                        else -> "incoming"
                    }
                    val ts = cursor.getLong(dateIdx)
                    val dur = cursor.getLong(durIdx).coerceAtLeast(0L)
                    recordCallDedup(
                        context = context,
                        number = number,
                        displayName = cachedName,
                        callType = type,
                        timestamp = ts,
                        durationSec = dur,
                        callKey = key,
                    )
                    imported++
                }
            }
        }
        imported
    }

    suspend fun deleteSystemCallLogEntry(context: Context, number: String, timestamp: Long) = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALL_LOG) != PackageManager.PERMISSION_GRANTED) {
            return@withContext
        }
        runCatching {
            val selection = "${CallLog.Calls.NUMBER} = ? AND ${CallLog.Calls.DATE} BETWEEN ? AND ?"
            val args = arrayOf(number, (timestamp - 2000L).toString(), (timestamp + 2000L).toString())
            context.contentResolver.delete(CallLog.Calls.CONTENT_URI, selection, args)
        }
    }
}
