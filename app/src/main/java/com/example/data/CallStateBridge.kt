package com.example.data

import android.content.Context
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ActiveCallState(
    val number: String = "",
    val displayName: String = "",
    val state: Int = Call.STATE_NEW,
    val connectTimeMillis: Long = 0L,
    val isMuted: Boolean = false,
    val isSpeaker: Boolean = false,
    val isBluetooth: Boolean = false,
    val bluetoothAvailable: Boolean = false,
    val isOnHold: Boolean = false,
    val hasWaitingCall: Boolean = false,
    val waitingCallLabel: String = "",
    val audioRouteLabel: String = "earpiece",
)

private class TrackedCallMeta(
    val startedAt: Long = System.currentTimeMillis(),
    var wasRinging: Boolean = false,
    var wasActive: Boolean = false,
    var userDeclined: Boolean = false,
    var connectedAt: Long = 0L,
    var resolvedName: String = "",
    var logged: Boolean = false,
)

/**
 * Live bridge between Android Telecom's [MetroInCallService] and Compose UI.
 * Strictly driven by real Telecom [Call] objects — resolves contact names, manages
 * incoming/missed notifications, logs real call durations with deduplication, and
 * safely routes audio to earpiece, speaker, or Bluetooth.
 */
object CallStateBridge {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _activeCall = MutableStateFlow<ActiveCallState?>(null)
    val activeCall: StateFlow<ActiveCallState?> = _activeCall.asStateFlow()

    @Volatile
    private var serviceRef: InCallService? = null

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var currentCall: Call? = null

    @Volatile
    private var secondaryCall: Call? = null

    private val callMeta = java.util.WeakHashMap<Call, TrackedCallMeta>()

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            val meta = synchronized(callMeta) { callMeta.getOrPut(call) { TrackedCallMeta() } }
            when (state) {
                Call.STATE_RINGING -> {
                    meta.wasRinging = true
                    appContext?.let { ctx ->
                        val num = call.details?.handle?.schemeSpecificPart.orEmpty()
                        val name = meta.resolvedName.ifBlank { call.details?.callerDisplayName.orEmpty() }
                        NotificationCenterHelper.postIncomingCallNotification(ctx, name, num)
                    }
                }
                Call.STATE_ACTIVE -> {
                    meta.wasActive = true
                    if (meta.connectedAt == 0L) {
                        meta.connectedAt = call.details?.connectTimeMillis?.takeIf { it > 0L }
                            ?: System.currentTimeMillis()
                    }
                    appContext?.let { NotificationCenterHelper.cancelIncomingCallNotification(it) }
                }
                Call.STATE_DISCONNECTED -> {
                    appContext?.let { NotificationCenterHelper.cancelIncomingCallNotification(it) }
                    finalizeAndLogCall(call, meta)
                }
            }
            publish()
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            if (details.connectTimeMillis > 0L) {
                synchronized(callMeta) {
                    callMeta.getOrPut(call) { TrackedCallMeta() }.connectedAt = details.connectTimeMillis
                }
            }
            publish()
        }
    }

    fun attachService(service: InCallService) {
        serviceRef = service
        appContext = service.applicationContext
    }

    fun detachService(service: InCallService) {
        if (serviceRef === service) {
            serviceRef = null
        }
    }

    private fun readCallState(call: Call): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            call.details?.state ?: Call.STATE_NEW
        } else {
            @Suppress("DEPRECATION")
            call.state
        }

    fun onCallAdded(call: Call) {
        val state = readCallState(call)
        val meta = TrackedCallMeta(
            wasRinging = state == Call.STATE_RINGING,
            wasActive = state == Call.STATE_ACTIVE,
        )
        synchronized(callMeta) { callMeta[call] = meta }
        call.registerCallback(callback)

        if (currentCall == null) {
            currentCall = call
        } else if (secondaryCall == null && currentCall !== call) {
            secondaryCall = call
        }

        val num = call.details?.handle?.schemeSpecificPart.orEmpty()
        val ctx = appContext
        if (ctx != null && num.isNotBlank()) {
            scope.launch {
                val foundName = TelecomDialerHelper.lookupContactName(ctx, num)
                if (!foundName.isNullOrBlank()) {
                    synchronized(callMeta) { callMeta[call]?.resolvedName = foundName }
                    publish()
                }
                if (readCallState(call) == Call.STATE_RINGING) {
                    val label = foundName ?: call.details?.callerDisplayName.orEmpty().ifBlank { num }
                    NotificationCenterHelper.postIncomingCallNotification(ctx, label, num)
                }
            }
        } else if (ctx != null && state == Call.STATE_RINGING) {
            NotificationCenterHelper.postIncomingCallNotification(
                ctx,
                call.details?.callerDisplayName.orEmpty(),
                num,
            )
        }
        publish()
    }

    fun onCallRemoved(call: Call) {
        runCatching { call.unregisterCallback(callback) }
        val meta = synchronized(callMeta) { callMeta.remove(call) }
        if (meta != null) {
            finalizeAndLogCall(call, meta)
        }
        appContext?.let { NotificationCenterHelper.cancelIncomingCallNotification(it) }

        if (currentCall === call) {
            currentCall = secondaryCall
            secondaryCall = null
        } else if (secondaryCall === call) {
            secondaryCall = null
        }
        publish()
    }

    fun onAudioStateChanged(audioState: CallAudioState?) {
        publish(audioState)
    }

    private fun finalizeAndLogCall(call: Call, meta: TrackedCallMeta) {
        if (meta.logged) return
        meta.logged = true
        val ctx = appContext ?: return
        val num = call.details?.handle?.schemeSpecificPart.orEmpty().ifBlank { "Unknown" }
        val display = meta.resolvedName.ifBlank { call.details?.callerDisplayName.orEmpty() }
        val callType = when {
            meta.wasRinging && !meta.wasActive && !meta.userDeclined -> "missed"
            meta.wasRinging -> "incoming"
            else -> "outgoing"
        }
        val connectTime = call.details?.connectTimeMillis?.takeIf { it > 0L } ?: meta.connectedAt
        val durationSec = if (meta.wasActive && connectTime > 0L) {
            ((System.currentTimeMillis() - connectTime) / 1000L).coerceAtLeast(0L)
        } else {
            0L
        }

        scope.launch {
            runCatching {
                TelecomDialerHelper.recordCallDedup(
                    context = ctx,
                    number = num,
                    displayName = display,
                    callType = callType,
                    timestamp = meta.startedAt,
                    durationSec = durationSec,
                    callKey = "tc_${meta.startedAt}_${TelecomDialerHelper.normalizeForMatch(num)}",
                )
                if (callType == "missed") {
                    val label = display.ifBlank { num }
                    AppDatabase.get(ctx).notificationDao().upsert(
                        NotificationItem(
                            key = "missed_${meta.startedAt}_${TelecomDialerHelper.normalizeForMatch(num)}",
                            packageName = ctx.packageName,
                            appLabel = "Phone",
                            title = "Missed call",
                            body = label,
                            category = "call",
                            timestamp = meta.startedAt,
                            isRead = false,
                        ),
                    )
                    NotificationCenterHelper.postMissedCallNotification(ctx, display, num)
                }
            }
        }
    }

    private fun publish(audioOverride: CallAudioState? = null) {
        val call = currentCall
        if (call == null) {
            _activeCall.value = null
            return
        }
        val meta = synchronized(callMeta) { callMeta[call] }
        val details = call.details
        val handle = details?.handle?.schemeSpecificPart.orEmpty()
        val displayName = meta?.resolvedName.orEmpty()
            .ifBlank { details?.callerDisplayName.orEmpty() }
            .ifBlank { handle.ifBlank { "Unknown" } }
        val state = readCallState(call)
        val connectTime = details?.connectTimeMillis?.takeIf { it > 0L } ?: meta?.connectedAt ?: 0L
        val audio = audioOverride ?: runCatching { serviceRef?.callAudioState }.getOrNull()
        val route = audio?.route ?: CallAudioState.ROUTE_EARPIECE
        val supported = audio?.supportedRouteMask ?: 0
        val waiting = secondaryCall
        val waitingMeta = waiting?.let { w -> synchronized(callMeta) { callMeta[w] } }
        val waitingName = waitingMeta?.resolvedName.orEmpty()
            .ifBlank { waiting?.details?.callerDisplayName.orEmpty() }
            .ifBlank { waiting?.details?.handle?.schemeSpecificPart.orEmpty() }

        val routeLabel = when (route) {
            CallAudioState.ROUTE_SPEAKER -> "speaker"
            CallAudioState.ROUTE_BLUETOOTH -> "bluetooth"
            CallAudioState.ROUTE_WIRED_HEADSET -> "headset"
            else -> "earpiece"
        }

        _activeCall.value = ActiveCallState(
            number = handle,
            displayName = displayName,
            state = state,
            connectTimeMillis = connectTime,
            isMuted = audio?.isMuted == true,
            isSpeaker = route == CallAudioState.ROUTE_SPEAKER,
            isBluetooth = route == CallAudioState.ROUTE_BLUETOOTH,
            bluetoothAvailable = (supported and CallAudioState.ROUTE_BLUETOOTH) != 0,
            isOnHold = state == Call.STATE_HOLDING,
            hasWaitingCall = waiting != null,
            waitingCallLabel = waitingName,
            audioRouteLabel = routeLabel,
        )
    }

    fun answer() {
        runCatching {
            currentCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
            appContext?.let { NotificationCenterHelper.cancelIncomingCallNotification(it) }
        }
    }

    fun decline() {
        val call = currentCall ?: return
        synchronized(callMeta) { callMeta[call]?.userDeclined = true }
        runCatching {
            call.reject(false, null)
            appContext?.let { NotificationCenterHelper.cancelIncomingCallNotification(it) }
        }
    }

    fun hangUp() {
        val call = currentCall ?: return
        val state = readCallState(call)
        runCatching {
            if (state == Call.STATE_RINGING) {
                synchronized(callMeta) { callMeta[call]?.userDeclined = true }
                call.reject(false, null)
            } else {
                call.disconnect()
            }
            appContext?.let { NotificationCenterHelper.cancelIncomingCallNotification(it) }
        }
    }

    fun toggleHold() {
        val call = currentCall ?: return
        val state = readCallState(call)
        runCatching {
            if (state == Call.STATE_HOLDING) call.unhold() else call.hold()
        }
    }

    fun swapWaitingCall() {
        val primary = currentCall ?: return
        val waiting = secondaryCall ?: return
        val waitingState = readCallState(waiting)
        runCatching {
            if (waitingState == Call.STATE_RINGING) {
                primary.hold()
                waiting.answer(VideoProfile.STATE_AUDIO_ONLY)
            } else {
                primary.hold()
                waiting.unhold()
            }
        }
        currentCall = waiting
        secondaryCall = primary
        publish()
    }

    fun toggleMute() {
        val svc = serviceRef ?: return
        runCatching {
            val cur = svc.callAudioState?.isMuted == true
            svc.setMuted(!cur)
        }
    }

    fun toggleSpeaker() {
        val svc = serviceRef ?: return
        runCatching {
            val route = svc.callAudioState?.route ?: CallAudioState.ROUTE_EARPIECE
            svc.setAudioRoute(
                if (route == CallAudioState.ROUTE_SPEAKER) {
                    CallAudioState.ROUTE_WIRED_OR_EARPIECE
                } else {
                    CallAudioState.ROUTE_SPEAKER
                },
            )
        }
    }

    fun toggleBluetooth() {
        val svc = serviceRef ?: return
        runCatching {
            val route = svc.callAudioState?.route ?: CallAudioState.ROUTE_EARPIECE
            svc.setAudioRoute(
                if (route == CallAudioState.ROUTE_BLUETOOTH) {
                    CallAudioState.ROUTE_WIRED_OR_EARPIECE
                } else {
                    CallAudioState.ROUTE_BLUETOOTH
                },
            )
        }
    }

    fun sendDtmf(digit: Char) {
        val call = currentCall ?: return
        scope.launch {
            runCatching {
                call.playDtmfTone(digit)
                delay(140L)
                call.stopDtmfTone()
            }
        }
    }
}
