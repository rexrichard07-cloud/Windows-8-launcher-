package com.example.data

import android.app.Activity
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.provider.Telephony
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telephony.SmsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Real Android Telecom InCallService wired to [CallStateBridge].
 * Displays authentic incoming/outgoing/active calls when this app holds ROLE_DIALER.
 */
class MetroInCallService : InCallService() {
    override fun onCreate() {
        super.onCreate()
        CallStateBridge.attachService(this)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallStateBridge.onCallAdded(call)
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        CallStateBridge.onCallRemoved(call)
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        CallStateBridge.onAudioStateChanged(audioState)
    }

    override fun onDestroy() {
        CallStateBridge.detachService(this)
        super.onDestroy()
    }
}

/**
 * Receives Answer / Decline / End Call actions from incoming call notifications.
 */
class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_ANSWER_CALL -> CallStateBridge.answer()
            ACTION_DECLINE_CALL -> CallStateBridge.decline()
            ACTION_END_CALL -> CallStateBridge.hangUp()
        }
    }

    companion object {
        const val ACTION_ANSWER_CALL = "com.example.ACTION_CALL_ANSWER"
        const val ACTION_DECLINE_CALL = "com.example.ACTION_CALL_DECLINE"
        const val ACTION_END_CALL = "com.example.ACTION_CALL_END"
    }
}

/**
 * Real SMS delivery receiver for ROLE_SMS.
 * Filters blocked numbers, persists incoming messages as unread, and posts a notification.
 */
class SmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return
        val sender = messages.firstOrNull()?.displayOriginatingAddress ?: "Unknown"
        val body = messages.joinToString(separator = "") { it.displayMessageBody.orEmpty() }
        if (body.isBlank()) return

        val normalized = sender.filter(Char::isDigit).takeLast(10).ifBlank { sender }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val db = AppDatabase.get(context.applicationContext)
                if (db.blockedNumberDao().isBlockedCount(normalized) > 0) {
                    return@runCatching
                }
                val ts = System.currentTimeMillis()
                db.smsDao().insert(
                    SmsRecord(
                        recipientName = sender,
                        recipientNumber = sender,
                        body = body,
                        isOutgoing = false,
                        isDraft = false,
                        timestamp = ts,
                        isRead = false,
                        deliveryStatus = "received",
                    ),
                )
                db.notificationDao().upsert(
                    NotificationItem(
                        key = "sms_${normalized}_$ts",
                        packageName = context.packageName,
                        appLabel = "Messaging",
                        title = sender,
                        body = body,
                        category = "sms",
                        timestamp = ts,
                        isRead = false,
                    ),
                )
                NotificationCenterHelper.postSmsNotification(context.applicationContext, sender, body)
            }
            pending.finish()
        }
    }
}

/**
 * Handles real SMS sent & delivery confirmation broadcasts from [SmsManager].
 */
class SmsStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val smsId = intent.getLongExtra(EXTRA_SMS_ID, -1L)
        if (smsId <= 0L) return
        val newStatus = when (intent.action) {
            ACTION_SMS_SENT -> if (resultCode == Activity.RESULT_OK) "sent" else "failed"
            ACTION_SMS_DELIVERED -> if (resultCode == Activity.RESULT_OK) "delivered" else "sent"
            else -> return
        }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                AppDatabase.get(context.applicationContext).smsDao().updateDeliveryStatus(smsId, newStatus)
            }
            pending.finish()
        }
    }

    companion object {
        const val ACTION_SMS_SENT = "com.example.SMS_SENT"
        const val ACTION_SMS_DELIVERED = "com.example.SMS_DELIVERED"
        const val EXTRA_SMS_ID = "sms_record_id"
    }
}

/**
 * Helper to send real SMS messages via Android [SmsManager] with sent/delivered intents.
 */
object RealSmsSender {
    fun sendSms(context: Context, smsId: Long, number: String, body: String): Boolean {
        return runCatching {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            } ?: return false
            val sentIntent = PendingIntent.getBroadcast(
                context,
                smsId.toInt(),
                Intent(context, SmsStatusReceiver::class.java)
                    .setAction(SmsStatusReceiver.ACTION_SMS_SENT)
                    .putExtra(SmsStatusReceiver.EXTRA_SMS_ID, smsId),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val deliveredIntent = PendingIntent.getBroadcast(
                context,
                (smsId + 10_000).toInt(),
                Intent(context, SmsStatusReceiver::class.java)
                    .setAction(SmsStatusReceiver.ACTION_SMS_DELIVERED)
                    .putExtra(SmsStatusReceiver.EXTRA_SMS_ID, smsId),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val parts = smsManager.divideMessage(body)
            if (parts.size > 1) {
                val sentIntents = ArrayList<PendingIntent?>(parts.size)
                val deliveredIntents = ArrayList<PendingIntent?>(parts.size)
                for (i in parts.indices) {
                    sentIntents.add(if (i == parts.lastIndex) sentIntent else null)
                    deliveredIntents.add(if (i == parts.lastIndex) deliveredIntent else null)
                }
                smsManager.sendMultipartTextMessage(
                    number,
                    null,
                    parts,
                    sentIntents,
                    deliveredIntents,
                )
            } else {
                smsManager.sendTextMessage(number, null, body, sentIntent, deliveredIntent)
            }
            true
        }.getOrDefault(false)
    }
}

/**
 * BroadcastReceiver required by Android RoleManager for Default SMS app (ROLE_SMS).
 */
class MmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Logs receipt of MMS WAP push so Android recognizes ROLE_SMS eligibility.
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val ts = System.currentTimeMillis()
                AppDatabase.get(context.applicationContext).notificationDao().upsert(
                    NotificationItem(
                        key = "mms_$ts",
                        packageName = context.packageName,
                        appLabel = "Messaging",
                        title = "MMS message received",
                        body = "Open your carrier messaging app if rich media attachment cannot be decoded.",
                        category = "sms",
                        timestamp = ts,
                        isRead = false,
                    ),
                )
            }
            pending.finish()
        }
    }
}

/**
 * Service required by Android RoleManager for Default SMS app (ROLE_SMS).
 */
class HeadlessSmsSendService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "android.intent.action.RESPOND_VIA_MESSAGE") {
            val number = intent.data?.schemeSpecificPart?.substringBefore('?').orEmpty()
            val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            if (number.isNotBlank() && text.isNotBlank()) {
                CoroutineScope(Dispatchers.IO).launch {
                    runCatching {
                        val id = AppDatabase.get(applicationContext).smsDao().insert(
                            SmsRecord(
                                recipientName = number,
                                recipientNumber = number,
                                body = text,
                                isOutgoing = true,
                                isDraft = false,
                                timestamp = System.currentTimeMillis(),
                                isRead = true,
                                deliveryStatus = "sending",
                            ),
                        )
                        RealSmsSender.sendSms(applicationContext, id, number, text)
                    }
                    stopSelf(startId)
                }
                return START_NOT_STICKY
            }
        }
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
