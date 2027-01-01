package com.example.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Opt-in Android NotificationListenerService.
 * Only activates after the user explicitly approves Notification Access in Android Settings.
 */
class MetroNotificationListenerService : NotificationListenerService() {
    private val scope = CoroutineScope(Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.isOngoing) return
        if (sbn.packageName == packageName) return
        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().trim()
        if (title.isBlank() && text.isBlank()) return
        val appLabel = runCatching {
            val info = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(sbn.packageName.substringAfterLast('.'))

        scope.launch {
            runCatching {
                AppDatabase.get(applicationContext).notificationDao().upsert(
                    NotificationItem(
                        key = sbn.key ?: "${sbn.packageName}_${sbn.id}",
                        packageName = sbn.packageName,
                        appLabel = appLabel,
                        title = title.ifBlank { appLabel },
                        body = text,
                        category = "app",
                        timestamp = sbn.postTime,
                        isRead = false,
                    ),
                )
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val key = sbn?.key ?: return
        scope.launch {
            runCatching {
                AppDatabase.get(applicationContext).notificationDao().deleteByKey(key)
            }
        }
    }
}

object NotificationCenterHelper {
    const val CHANNEL_MESSAGES = "wp1020_messages"
    const val CHANNEL_CALLS = "wp1020_calls"
    const val CHANNEL_MUSIC = "wp1020_music"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_MESSAGES, "Messages", NotificationManager.IMPORTANCE_HIGH),
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_CALLS, "Calls", NotificationManager.IMPORTANCE_HIGH),
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_MUSIC, "Music Playback", NotificationManager.IMPORTANCE_LOW),
        )
    }

    fun isListenerEnabled(context: Context): Boolean {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            ?: return false
        val expected = ComponentName(context, MetroNotificationListenerService::class.java).flattenToString()
        return flat.split(':').any { it.equals(expected, ignoreCase = true) || it.contains(context.packageName) }
    }

    fun openListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun postSmsNotification(context: Context, sender: String, body: String) {
        ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching {
            val n = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
                .setSmallIcon(android.R.drawable.stat_notify_chat)
                .setContentTitle(sender)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            nm.notify(sender.hashCode(), n)
        }
    }

    const val INCOMING_CALL_NOTIFICATION_ID = 1021

    fun postIncomingCallNotification(context: Context, displayName: String, number: String) {
        ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching {
            val fullScreenIntent = Intent(context, com.example.MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val fullScreenPending = android.app.PendingIntent.getActivity(
                context,
                2001,
                fullScreenIntent,
                android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val answerPending = android.app.PendingIntent.getBroadcast(
                context,
                2002,
                Intent(context, CallActionReceiver::class.java).setAction(CallActionReceiver.ACTION_ANSWER_CALL),
                android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val declinePending = android.app.PendingIntent.getBroadcast(
                context,
                2003,
                Intent(context, CallActionReceiver::class.java).setAction(CallActionReceiver.ACTION_DECLINE_CALL),
                android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val n = NotificationCompat.Builder(context, CHANNEL_CALLS)
                .setSmallIcon(android.R.drawable.sym_call_incoming)
                .setContentTitle(displayName.ifBlank { number.ifBlank { "Incoming call" } })
                .setContentText(if (number.isNotBlank() && number != displayName) "Incoming call · $number" else "Incoming call")
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setOngoing(true)
                .setAutoCancel(false)
                .setContentIntent(fullScreenPending)
                .setFullScreenIntent(fullScreenPending, true)
                .addAction(android.R.drawable.sym_call_incoming, "Answer", answerPending)
                .addAction(android.R.drawable.sym_call_missed, "Decline", declinePending)
                .build()
            nm.notify(INCOMING_CALL_NOTIFICATION_ID, n)
        }
    }

    fun cancelIncomingCallNotification(context: Context) {
        runCatching {
            context.getSystemService(NotificationManager::class.java)?.cancel(INCOMING_CALL_NOTIFICATION_ID)
        }
    }

    fun postMissedCallNotification(context: Context, displayName: String, number: String) {
        ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching {
            val openIntent = Intent(context, com.example.MainActivity::class.java).apply {
                action = Intent.ACTION_DIAL
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openPending = android.app.PendingIntent.getActivity(
                context,
                2004,
                openIntent,
                android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val label = displayName.ifBlank { number.ifBlank { "Unknown" } }
            val n = NotificationCompat.Builder(context, CHANNEL_CALLS)
                .setSmallIcon(android.R.drawable.sym_call_missed)
                .setContentTitle("Missed call")
                .setContentText(label)
                .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(openPending)
                .build()
            nm.notify(("missed_$label").hashCode(), n)
        }
    }
}
