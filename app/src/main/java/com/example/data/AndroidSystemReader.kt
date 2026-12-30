package com.example.data

import android.app.ActivityManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.provider.Settings
import android.telephony.TelephonyManager
import android.text.format.DateFormat
import java.util.TimeZone

data class AndroidSettingItem(
    val id: String,
    val title: String,
    val value: String,
    val detail: String,
    val settingsAction: String,
    val progressRatio: Float? = null,
)

data class AndroidSystemSnapshot(
    val wifiStatus: String = "Off",
    val cellularStatus: String = "4G",
    val simState: String = "SIM Ready",
    val bluetoothStatus: String = "Off",
    val airplaneMode: Boolean = false,
    val brightnessPercent: Int = 50,
    val screenTimeoutLabel: String = "1 minute",
    val autoRotate: Boolean = false,
    val batteryPercent: Int = 100,
    val batteryCharging: String = "Discharging",
    val batteryTempC: String = "—",
    val powerSaveMode: Boolean = false,
    val mediaVolumeRatio: Float = 0.5f,
    val ringVolumeRatio: Float = 0.5f,
    val alarmVolumeRatio: Float = 0.5f,
    val ringerMode: String = "Normal",
    val locationEnabled: Boolean = false,
    val storageUsedBytes: Long = 0L,
    val storageTotalBytes: Long = 1L,
    val storageFreeBytes: Long = 0L,
    val ramUsedBytes: Long = 0L,
    val ramTotalBytes: Long = 1L,
    val timeZoneName: String = "",
    val is24Hour: Boolean = false,
    val autoTime: Boolean = true,
    val androidVersion: String = Build.VERSION.RELEASE ?: "—",
    val apiLevel: Int = Build.VERSION.SDK_INT,
    val deviceModel: String = "${Build.MANUFACTURER.replaceFirstChar(Char::uppercase)} ${Build.MODEL}",
    val securityPatch: String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Build.VERSION.SECURITY_PATCH else "—",
    val screenMetrics: String = "",
)

object AndroidSystemReader {
    fun readSnapshot(context: Context): AndroidSystemSnapshot {
        val dm = context.resources.displayMetrics
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        val wifiOn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val cellOn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true

        val tm = context.getSystemService(TelephonyManager::class.java)
        val simState = runCatching {
            when (tm?.simState) {
                TelephonyManager.SIM_STATE_ABSENT -> "No SIM"
                TelephonyManager.SIM_STATE_READY -> tm.networkOperatorName.ifBlank { "SIM Ready" }
                else -> "SIM Unavailable"
            }
        }.getOrDefault("Unknown")

        // Always report classic WP8 "4G" rather than "LTE"
        val cellularLabel = when {
            cellOn -> "4G Connected"
            simState == "No SIM" -> "4G (No SIM)"
            else -> "4G Standby"
        }

        val btEnabled = runCatching {
            val bm = context.getSystemService(BluetoothManager::class.java)
            bm?.adapter?.isEnabled == true
        }.getOrDefault(false)

        val airplane = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)

        val brightnessRaw = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
        }.getOrDefault(128)
        val brightnessPct = ((brightnessRaw / 255f) * 100f).toInt().coerceIn(0, 100)

        val timeoutMs = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 60_000)
        }.getOrDefault(60_000)
        val timeoutLabel = when {
            timeoutMs >= 60_000 -> "${timeoutMs / 60_000} min"
            else -> "${timeoutMs / 1000} sec"
        }

        val autoRotate = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) != 0
        }.getOrDefault(false)

        var batPct = 100
        var batState = "On battery"
        var batTemp = "—"
        runCatching {
            val bIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (bIntent != null) {
                val lvl = bIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val sc = bIntent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                if (lvl >= 0) batPct = ((lvl * 100f) / sc).toInt().coerceIn(0, 100)
                val status = bIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val plugged = bIntent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
                batState = when (status) {
                    BatteryManager.BATTERY_STATUS_CHARGING -> when (plugged) {
                        BatteryManager.BATTERY_PLUGGED_AC -> "Charging (AC)"
                        BatteryManager.BATTERY_PLUGGED_USB -> "Charging (USB)"
                        BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Charging (Wireless)"
                        else -> "Charging"
                    }
                    BatteryManager.BATTERY_STATUS_FULL -> "Fully charged"
                    else -> "Discharging"
                }
                val tempTenths = bIntent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
                if (tempTenths > 0) batTemp = "${tempTenths / 10f}°C"
            }
        }

        val powerSave = runCatching {
            context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
        }.getOrDefault(false)

        val am = context.getSystemService(AudioManager::class.java)
        val mediaRatio = volumeRatio(am, AudioManager.STREAM_MUSIC)
        val ringRatio = volumeRatio(am, AudioManager.STREAM_RING)
        val alarmRatio = volumeRatio(am, AudioManager.STREAM_ALARM)
        val ringerMode = when (am?.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "Silent"
            AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
            else -> "Normal"
        }

        val locationOn = runCatching {
            val lm = context.getSystemService(LocationManager::class.java)
            lm?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
                lm?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
        }.getOrDefault(false)

        val storage = runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            Triple(stat.totalBytes - stat.availableBytes, stat.totalBytes, stat.availableBytes)
        }.getOrDefault(Triple(0L, 1L, 0L))

        val memInfo = ActivityManager.MemoryInfo()
        runCatching {
            context.getSystemService(ActivityManager::class.java)?.getMemoryInfo(memInfo)
        }
        val ramTotal = memInfo.totalMem.coerceAtLeast(1L)
        val ramUsed = (ramTotal - memInfo.availMem).coerceAtLeast(0L)

        val autoTime = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AUTO_TIME, 1) != 0
        }.getOrDefault(true)

        return AndroidSystemSnapshot(
            wifiStatus = if (wifiOn) "Connected" else "Off / Disconnected",
            cellularStatus = cellularLabel,
            simState = simState,
            bluetoothStatus = if (btEnabled) "On" else "Off",
            airplaneMode = airplane,
            brightnessPercent = brightnessPct,
            screenTimeoutLabel = timeoutLabel,
            autoRotate = autoRotate,
            batteryPercent = batPct,
            batteryCharging = batState,
            batteryTempC = batTemp,
            powerSaveMode = powerSave,
            mediaVolumeRatio = mediaRatio,
            ringVolumeRatio = ringRatio,
            alarmVolumeRatio = alarmRatio,
            ringerMode = ringerMode,
            locationEnabled = locationOn,
            storageUsedBytes = storage.first,
            storageTotalBytes = storage.second,
            storageFreeBytes = storage.third,
            ramUsedBytes = ramUsed,
            ramTotalBytes = ramTotal,
            timeZoneName = TimeZone.getDefault().id,
            is24Hour = DateFormat.is24HourFormat(context),
            autoTime = autoTime,
            screenMetrics = "${dm.widthPixels} × ${dm.heightPixels} (${dm.densityDpi} dpi)",
        )
    }

    private fun volumeRatio(am: AudioManager?, stream: Int): Float {
        if (am == null) return 0f
        val max = am.getStreamMaxVolume(stream).coerceAtLeast(1)
        val cur = am.getStreamVolume(stream)
        return (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
    }

    fun setStreamVolumeRatio(context: Context, stream: Int, ratio: Float) {
        runCatching {
            val am = context.getSystemService(AudioManager::class.java) ?: return
            val max = am.getStreamMaxVolume(stream).coerceAtLeast(1)
            val target = (ratio.coerceIn(0f, 1f) * max).toInt()
            am.setStreamVolume(stream, target, 0)
        }
    }

    fun openSystemSettings(context: Context, action: String) {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }
}
