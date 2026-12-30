package com.example.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.telephony.TelephonyManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class LumiaStatusInfo(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val isWifiConnected: Boolean = false,
    val isCellularConnected: Boolean = false,
    val networkBadge: String = "4G", // Explicitly uses "4G", never "LTE"
    val signalBars: Int = 4, // 0..5
    val simStateText: String = "Ready",
)

fun readLumiaStatus(context: Context): LumiaStatusInfo {
    var batteryPct = 100
    var charging = false
    runCatching {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (intent != null) {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            if (level >= 0) batteryPct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        }
    }

    var wifi = false
    var cellular = false
    var bars = 4
    var badge = "4G"
    runCatching {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val network = cm?.activeNetwork
        val caps = cm?.getNetworkCapabilities(network)
        if (caps != null) {
            wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            cellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
            val strength = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                caps.signalStrength
            } else -65
            bars = when {
                strength == Int.MIN_VALUE -> 4
                strength >= -60 -> 5
                strength >= -72 -> 4
                strength >= -85 -> 3
                strength >= -98 -> 2
                else -> 1
            }
            if (cellular) {
                // User requirement: always show classic WP8 "4G" instead of "LTE"
                badge = "4G"
            }
        }
    }

    var simText = "SIM Ready"
    runCatching {
        val tm = context.getSystemService(TelephonyManager::class.java)
        simText = when (tm?.simState) {
            TelephonyManager.SIM_STATE_ABSENT -> "No SIM"
            TelephonyManager.SIM_STATE_READY -> tm.networkOperatorName.ifBlank { "4G" }
            else -> "No SIM"
        }
    }

    return LumiaStatusInfo(
        batteryPercent = batteryPct,
        isCharging = charging,
        isWifiConnected = wifi,
        isCellularConnected = cellular,
        networkBadge = badge,
        signalBars = if (wifi || cellular) bars else 0,
        simStateText = simText,
    )
}

/**
 * Authentic Nokia Lumia Windows Phone 8 Status Bar:
 * - 5 ascending vertical signal staircase bars
 * - Bold "4G" network badge (never "LTE")
 * - Classic WP8 Wi-Fi arc fan
 * - Original Nokia Lumia horizontal battery icon with terminal nub & charging bolt
 * - Crisp thin right-aligned clock (e.g., 11:35)
 */
@Composable
fun LumiaStatusBar(
    tint: Color,
    showBatteryPercent: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var status by remember { mutableStateOf(readLumiaStatus(context)) }
    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    var refreshTick by remember { mutableIntStateOf(0) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                status = readLumiaStatus(context)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        runCatching { context.registerReceiver(receiver, filter) }
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    LaunchedEffect(refreshTick) {
        delay(10_000)
        nowTime = LocalTime.now()
        status = readLumiaStatus(context)
        refreshTick++
    }

    val clockText = nowTime.format(DateTimeFormatter.ofPattern("H:mm"))
    val netLabel = if (status.isCellularConnected || status.simStateText != "No SIM") {
        status.networkBadge // Always "4G"
    } else {
        "4G"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .padding(horizontal = 16.dp)
            .semantics {
                contentDescription = "Signal ${status.signalBars} of 5, $netLabel, Wi-Fi ${if (status.isWifiConnected) "connected" else "off"}, Battery ${status.batteryPercent} percent${if (status.isCharging) ", charging" else ""}, time $clockText"
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Classic 5-bar WP8 ascending signal staircase
            LumiaSignalBars(bars = status.signalBars.coerceAtLeast(if (status.simStateText == "No SIM") 1 else 4), tint = tint)

            // Explicitly displays "4G" (never "LTE")
            Text(
                text = netLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp,
                ),
                color = tint,
            )

            // Crisp WP8 Wi-Fi arc fan
            if (status.isWifiConnected) {
                LumiaWifiIcon(tint = tint)
            }

            // Original Nokia Lumia Windows Phone 8 horizontal battery icon
            LumiaBatteryIcon(
                percent = status.batteryPercent,
                isCharging = status.isCharging,
                tint = tint,
            )

            if (showBatteryPercent) {
                Text(
                    text = "${status.batteryPercent}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = tint.copy(alpha = 0.85f),
                )
            }
        }

        // Right-aligned classic Nokia Lumia top-right clock (just like 11:35 in the reference photo)
        Text(
            text = clockText,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = tint,
        )
    }
}

@Composable
fun LumiaSignalBars(
    bars: Int,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.width(20.dp).height(12.dp)) {
        val barCount = 5
        val gap = size.width * 0.08f
        val barW = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val hFrac = 0.28f + (i * 0.18f)
            val bh = size.height * hFrac
            val left = i * (barW + gap)
            val top = size.height - bh
            drawRect(
                color = if (i < bars) tint else tint.copy(alpha = 0.28f),
                topLeft = Offset(left, top),
                size = Size(barW, bh),
            )
        }
    }
}

@Composable
fun LumiaWifiIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(14.dp)) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.13f
        // Dot at bottom center
        drawCircle(color = tint, radius = w * 0.11f, center = Offset(w * 0.5f, h * 0.84f))
        // Inner arc
        drawArc(
            color = tint,
            startAngle = 225f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(w * 0.24f, h * 0.42f),
            size = Size(w * 0.52f, h * 0.52f),
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        // Outer arc
        drawArc(
            color = tint,
            startAngle = 225f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(w * 0.02f, h * 0.18f),
            size = Size(w * 0.96f, h * 0.96f),
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
    }
}

/**
 * Original Nokia Lumia Windows Phone 8 battery silhouette:
 * crisp rectangular horizontal shell, right-side terminal nub, inner proportional bar,
 * and clean WP8 charging plug/bolt icon when charging.
 */
@Composable
fun LumiaBatteryIcon(
    percent: Int,
    isCharging: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.width(24.dp).height(12.dp)) {
        val w = size.width
        val h = size.height
        val shellW = w * 0.88f
        val strokeW = h * 0.13f

        // Hollow rectangular outer shell (sharp 90-degree Nokia Lumia WP8 corners)
        drawRect(
            color = tint,
            topLeft = Offset(0f, strokeW * 0.5f),
            size = Size(shellW, h - strokeW),
            style = Stroke(width = strokeW),
        )
        // Right positive terminal nub
        drawRect(
            color = tint,
            topLeft = Offset(shellW, h * 0.27f),
            size = Size(w - shellW, h * 0.46f),
        )
        // Inner charge fill
        val pad = strokeW * 1.45f
        val maxFillW = (shellW - pad * 2f).coerceAtLeast(0f)
        val fillFrac = (percent / 100f).coerceIn(0.04f, 1f)
        val fillColor = when {
            percent <= 15 && !isCharging -> Color(0xFFFF4B4B)
            else -> tint
        }
        drawRect(
            color = fillColor,
            topLeft = Offset(pad, pad + strokeW * 0.1f),
            size = Size(maxFillW * fillFrac, (h - pad * 2f - strokeW * 0.2f).coerceAtLeast(1f)),
        )
        // Subtle crisp charging bolt / plug overlay (original WP8 indicator)
        if (isCharging) {
            val bolt = Path().apply {
                moveTo(shellW * 0.56f, 0f)
                lineTo(shellW * 0.30f, h * 0.56f)
                lineTo(shellW * 0.48f, h * 0.56f)
                lineTo(shellW * 0.40f, h)
                lineTo(shellW * 0.68f, h * 0.42f)
                lineTo(shellW * 0.50f, h * 0.42f)
                close()
            }
            drawPath(bolt, color = Color.Black)
            drawPath(bolt, color = Color.White, style = Stroke(width = 0.8f))
        }
    }
}
