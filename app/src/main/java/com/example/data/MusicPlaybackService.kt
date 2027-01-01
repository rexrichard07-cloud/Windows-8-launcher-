package com.example.data

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.MediaMetadata
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.example.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class EqBand(
    val index: Short,
    val centerFreqHz: Int,
    val level: Short,
    val minLevel: Short,
    val maxLevel: Short,
)

data class MusicPlayerState(
    val queue: List<DeviceAudioTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatAll: Boolean = true,
    val eqEnabled: Boolean = false,
    val eqBands: List<EqBand> = emptyList(),
    val eqSupported: Boolean = false,
    val errorMessage: String? = null,
) {
    val currentTrack: DeviceAudioTrack?
        get() = queue.getOrNull(currentIndex)
}

/**
 * Shared singleton controller exposing live music state between [MusicPlaybackService]
 * and [com.example.ui.screens.MusicPlayerScreen] so playback survives screen navigation
 * and shows real Android lock-screen / notification controls via [MediaSession].
 */
object MusicPlaybackController {
    private val _state = MutableStateFlow(MusicPlayerState())
    val state: StateFlow<MusicPlayerState> = _state.asStateFlow()

    @Volatile
    internal var service: MusicPlaybackService? = null

    fun playQueue(context: android.content.Context, tracks: List<DeviceAudioTrack>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, tracks.lastIndex)
        _state.value = _state.value.copy(queue = tracks, currentIndex = safeIdx, errorMessage = null)
        ensureStarted(context)
        service?.playCurrentTrack()
    }

    fun playUri(context: android.content.Context, uri: Uri, title: String = "Audio Track", artist: String = "Local Audio") {
        val temp = DeviceAudioTrack(
            id = uri.toString().hashCode().toLong(),
            title = title,
            artist = artist,
            album = "Opened file",
            durationMs = 0L,
            sizeBytes = 0L,
            contentUri = uri,
            albumId = -1L,
        )
        playQueue(context, listOf(temp), 0)
    }

    fun togglePlayPause() {
        service?.togglePlayPause()
    }

    fun next() {
        service?.playNext()
    }

    fun previous() {
        service?.playPrevious()
    }

    fun seekTo(ms: Long) {
        service?.seekTo(ms)
    }

    fun setShuffle(enabled: Boolean) {
        _state.value = _state.value.copy(shuffle = enabled)
    }

    fun setRepeatAll(enabled: Boolean) {
        _state.value = _state.value.copy(repeatAll = enabled)
    }

    fun setEqEnabled(enabled: Boolean) {
        service?.setEqEnabled(enabled)
    }

    fun setEqBandLevel(band: Short, level: Short) {
        service?.setEqBandLevel(band, level)
    }

    fun stop(context: android.content.Context) {
        service?.stopPlaybackAndSelf()
        _state.value = _state.value.copy(isPlaying = false, positionMs = 0L)
        context.stopService(Intent(context, MusicPlaybackService::class.java))
    }

    internal fun updateState(transform: (MusicPlayerState) -> MusicPlayerState) {
        _state.value = transform(_state.value)
    }

    private fun ensureStarted(context: android.content.Context) {
        val intent = Intent(context.applicationContext, MusicPlaybackService::class.java)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.applicationContext.startForegroundService(intent)
            } else {
                context.applicationContext.startService(intent)
            }
        }
    }
}

class MusicPlaybackService : Service() {
    companion object {
        const val ACTION_PLAY_PAUSE = "com.example.music.PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.music.NEXT"
        const val ACTION_PREV = "com.example.music.PREV"
        const val ACTION_STOP = "com.example.music.STOP"
        private const val NOTIFICATION_ID = 1020
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private var player: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private var mediaSession: MediaSession? = null

    override fun onBind(intent: Intent?): IBinder = Binder()

    override fun onCreate() {
        super.onCreate()
        NotificationCenterHelper.ensureChannels(this)
        MusicPlaybackController.service = this
        mediaSession = MediaSession(this, "WP1020Music").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = togglePlayPause()
                override fun onPause() = togglePlayPause()
                override fun onSkipToNext() = playNext()
                override fun onSkipToPrevious() = playPrevious()
                override fun onStop() = stopPlaybackAndSelf()
                override fun onSeekTo(pos: Long) = seekTo(pos)
            })
            isActive = true
        }
        startTicker()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> togglePlayPause()
            ACTION_NEXT -> playNext()
            ACTION_PREV -> playPrevious()
            ACTION_STOP -> stopPlaybackAndSelf()
            else -> {
                if (MusicPlaybackController.state.value.currentTrack != null && player == null) {
                    playCurrentTrack()
                }
            }
        }
        return START_NOT_STICKY
    }

    fun playCurrentTrack() {
        val track = MusicPlaybackController.state.value.currentTrack ?: return
        releasePlayer()
        runCatching {
            val mp = MediaPlayer().apply {
                setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build(),
                )
                setDataSource(applicationContext, track.contentUri)
                setOnPreparedListener { ready ->
                    ready.start()
                    attachEqualizer(ready.audioSessionId)
                    MusicPlaybackController.updateState {
                        it.copy(
                            isPlaying = true,
                            durationMs = ready.duration.toLong().coerceAtLeast(track.durationMs),
                            positionMs = 0L,
                            errorMessage = null,
                        )
                    }
                    updateSessionAndNotification()
                }
                setOnCompletionListener {
                    playNext(fromCompletion = true)
                }
                setOnErrorListener { _, _, _ ->
                    MusicPlaybackController.updateState {
                        it.copy(isPlaying = false, errorMessage = "Unable to play ${track.title}")
                    }
                    updateSessionAndNotification()
                    true
                }
                prepareAsync()
            }
            player = mp
        }.onFailure { err ->
            MusicPlaybackController.updateState {
                it.copy(isPlaying = false, errorMessage = err.message ?: "Playback error")
            }
        }
        promoteForeground()
    }

    fun togglePlayPause() {
        val mp = player ?: run {
            playCurrentTrack()
            return
        }
        if (mp.isPlaying) {
            mp.pause()
            MusicPlaybackController.updateState { it.copy(isPlaying = false) }
        } else {
            mp.start()
            MusicPlaybackController.updateState { it.copy(isPlaying = true) }
        }
        updateSessionAndNotification()
    }

    fun playNext(fromCompletion: Boolean = false) {
        val s = MusicPlaybackController.state.value
        if (s.queue.isEmpty()) return
        val nextIdx = if (s.shuffle && s.queue.size > 1) {
            val candidates = s.queue.indices.filter { it != s.currentIndex }
            candidates.random()
        } else if (s.currentIndex + 1 < s.queue.size) {
            s.currentIndex + 1
        } else if (s.repeatAll || !fromCompletion) {
            0
        } else {
            MusicPlaybackController.updateState { it.copy(isPlaying = false, positionMs = 0L) }
            updateSessionAndNotification()
            return
        }
        MusicPlaybackController.updateState { it.copy(currentIndex = nextIdx, positionMs = 0L) }
        playCurrentTrack()
    }

    fun playPrevious() {
        val s = MusicPlaybackController.state.value
        if (s.queue.isEmpty()) return
        if (s.positionMs > 4000L) {
            seekTo(0L)
            return
        }
        val prevIdx = if (s.currentIndex - 1 >= 0) s.currentIndex - 1 else s.queue.lastIndex
        MusicPlaybackController.updateState { it.copy(currentIndex = prevIdx, positionMs = 0L) }
        playCurrentTrack()
    }

    fun seekTo(ms: Long) {
        runCatching {
            player?.seekTo(ms.toInt().coerceAtLeast(0))
            MusicPlaybackController.updateState { it.copy(positionMs = ms.coerceAtLeast(0L)) }
            updateSessionAndNotification()
        }
    }

    private fun attachEqualizer(sessionId: Int) {
        runCatching { equalizer?.release() }
        runCatching {
            val eq = Equalizer(0, sessionId)
            val cur = MusicPlaybackController.state.value
            eq.enabled = cur.eqEnabled
            val range = eq.bandLevelRange
            val bands = (0 until eq.numberOfBands).map { i ->
                val idx = i.toShort()
                val existingLevel = cur.eqBands.firstOrNull { it.index == idx }?.level ?: eq.getBandLevel(idx)
                eq.setBandLevel(idx, existingLevel.coerceIn(range[0], range[1]))
                EqBand(
                    index = idx,
                    centerFreqHz = eq.getCenterFreq(idx) / 1000,
                    level = eq.getBandLevel(idx),
                    minLevel = range[0],
                    maxLevel = range[1],
                )
            }
            equalizer = eq
            MusicPlaybackController.updateState { it.copy(eqSupported = true, eqBands = bands) }
        }.onFailure {
            MusicPlaybackController.updateState { it.copy(eqSupported = false) }
        }
    }

    fun setEqEnabled(enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
        MusicPlaybackController.updateState { it.copy(eqEnabled = enabled) }
    }

    fun setEqBandLevel(band: Short, level: Short) {
        runCatching {
            equalizer?.setBandLevel(band, level)
            MusicPlaybackController.updateState { s ->
                s.copy(
                    eqBands = s.eqBands.map { if (it.index == band) it.copy(level = level) else it },
                )
            }
        }
    }

    fun stopPlaybackAndSelf() {
        releasePlayer()
        MusicPlaybackController.updateState { it.copy(isPlaying = false, positionMs = 0L) }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun releasePlayer() {
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching {
            player?.stop()
            player?.reset()
            player?.release()
        }
        player = null
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val mp = player
                if (mp != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
                    MusicPlaybackController.updateState {
                        it.copy(
                            positionMs = mp.currentPosition.toLong(),
                            durationMs = mp.duration.toLong().coerceAtLeast(it.durationMs),
                        )
                    }
                }
                delay(500)
            }
        }
    }

    private fun promoteForeground() {
        val notif = buildNotification()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIFICATION_ID, notif)
            }
        }
    }

    private fun updateSessionAndNotification() {
        val s = MusicPlaybackController.state.value
        val track = s.currentTrack
        mediaSession?.let { session ->
            session.setMetadata(
                MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, track?.title ?: "Music")
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, track?.artist ?: "Windows Phone 1020")
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, s.durationMs)
                    .build(),
            )
            session.setPlaybackState(
                PlaybackState.Builder()
                    .setActions(
                        PlaybackState.ACTION_PLAY_PAUSE or
                            PlaybackState.ACTION_PLAY or
                            PlaybackState.ACTION_PAUSE or
                            PlaybackState.ACTION_SKIP_TO_NEXT or
                            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                            PlaybackState.ACTION_SEEK_TO or
                            PlaybackState.ACTION_STOP,
                    )
                    .setState(
                        if (s.isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                        s.positionMs,
                        if (s.isPlaying) 1f else 0f,
                    )
                    .build(),
            )
        }
        val nm = getSystemService(android.app.NotificationManager::class.java)
        nm?.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val s = MusicPlaybackController.state.value
        val track = s.currentTrack
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        fun actionPending(action: String, code: Int) = PendingIntent.getService(
            this,
            code,
            Intent(this, MusicPlaybackService::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, NotificationCenterHelper.CHANNEL_MUSIC)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(track?.title ?: "Windows Phone 1020 Music")
            .setContentText(track?.artist ?: "Ready to play")
            .setContentIntent(openIntent)
            .setOngoing(s.isPlaying)
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_previous, "Prev", actionPending(ACTION_PREV, 1)).build())
            .addAction(
                Notification.Action.Builder(
                    if (s.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                    if (s.isPlaying) "Pause" else "Play",
                    actionPending(ACTION_PLAY_PAUSE, 2),
                ).build(),
            )
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_next, "Next", actionPending(ACTION_NEXT, 3)).build())
            .addAction(Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "Stop", actionPending(ACTION_STOP, 4)).build())
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(mediaSession?.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2),
            )
            .build()
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        releasePlayer()
        runCatching {
            mediaSession?.isActive = false
            mediaSession?.release()
        }
        mediaSession = null
        if (MusicPlaybackController.service === this) {
            MusicPlaybackController.service = null
        }
        super.onDestroy()
    }
}
