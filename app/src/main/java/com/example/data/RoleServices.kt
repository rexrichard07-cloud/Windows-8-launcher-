package com.example.data

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.provider.Telephony
import android.telecom.InCallService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Minimal InCallService required by Android RoleManager to register Metro Phone
 * as an eligible Default Phone app (ROLE_DIALER).
 */
class MetroInCallService : InCallService()

/**
 * BroadcastReceiver required by Android RoleManager for Default SMS app (ROLE_SMS).
 * Persists incoming SMS PDUs directly into Metro Phone's Room database so they appear
 * inside the built-in Messaging hub.
 */
class SmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return
        val sender = messages.firstOrNull()?.displayOriginatingAddress ?: "Unknown"
        val body = messages.joinToString(separator = "") { it.displayMessageBody.orEmpty() }
        if (body.isBlank()) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                AppDatabase.get(context.applicationContext).smsDao().insert(
                    SmsRecord(
                        recipientName = sender,
                        recipientNumber = sender,
                        body = body,
                        isOutgoing = false,
                        isDraft = false,
                        timestamp = System.currentTimeMillis(),
                    ),
                )
            }
            pending.finish()
        }
    }
}

/**
 * BroadcastReceiver required by Android RoleManager for Default SMS app (ROLE_SMS)
 * to handle MMS WAP push deliveries.
 */
class MmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Acknowledges WAP push broadcast so Android considers Metro Phone ROLE_SMS eligible.
    }
}

/**
 * Service required by Android RoleManager for Default SMS app (ROLE_SMS)
 * to handle quick-reply intents from incoming call screens.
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
                        AppDatabase.get(applicationContext).smsDao().insert(
                            SmsRecord(
                                recipientName = number,
                                recipientNumber = number,
                                body = text,
                                isOutgoing = true,
                                isDraft = false,
                                timestamp = System.currentTimeMillis(),
                            ),
                        )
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
