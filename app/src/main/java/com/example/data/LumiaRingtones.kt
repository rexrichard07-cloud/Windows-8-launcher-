package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LumiaTone(
    val id: String,
    val title: String,
    val subtitle: String,
    val rawResId: Int,
    val isNotification: Boolean,
)

object LumiaRingtones {
    val allTones: List<LumiaTone> = listOf(
        LumiaTone("lumia_chime", "Lumia Chime", "Bright airy cyan arpeggio", R.raw.tone_lumia_chime, false),
        LumiaTone("metro_pulse", "Metro Pulse", "Crisp rhythmic marimba-bell", R.raw.tone_metro_pulse, false),
        LumiaTone("cyan_breeze", "Cyan Breeze", "Warm major-7th glassy chords", R.raw.tone_cyan_breeze, false),
        LumiaTone("sunrise_bells", "Sunrise Bells", "Uplifting pentatonic chime", R.raw.tone_sunrise_bells, false),
        LumiaTone("classic_ring", "Classic Ring", "Crisp retro double electric bell", R.raw.tone_classic_ring, false),
        LumiaTone("message_pop", "Message Pop", "Short WP8 SMS chime", R.raw.tone_message_pop, true),
        LumiaTone("tile_alert", "Tile Alert", "Clean 2-note alert drop", R.raw.tone_tile_alert, true),
    )

    val ringtones: List<LumiaTone> get() = allTones.filter { !it.isNotification }
    val notificationTones: List<LumiaTone> get() = allTones.filter { it.isNotification }

    private var previewPlayer: MediaPlayer? = null
    private var playingId: String? = null

    fun currentPlayingId(): String? = playingId

    fun preview(context: Context, tone: LumiaTone, onFinished: () -> Unit = {}) {
        stopPreview()
        runCatching {
            val afd = context.resources.openRawResourceFd(tone.rawResId) ?: return
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(if (tone.isNotification) AudioAttributes.USAGE_NOTIFICATION else AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setOnCompletionListener {
                    playingId = null
                    stopPreview()
                    onFinished()
                }
                prepare()
                start()
            }
            previewPlayer = player
            playingId = tone.id
        }.onFailure {
            playingId = null
            onFinished()
        }
    }

    fun stopPreview() {
        runCatching {
            previewPlayer?.stop()
            previewPlayer?.release()
        }
        previewPlayer = null
        playingId = null
    }

    fun canWriteSystemSettings(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.System.canWrite(context)
        } else {
            true
        }

    fun writeSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    suspend fun setAsSystemTone(context: Context, tone: LumiaTone): Result<String> = withContext(Dispatchers.IO) {
        if (!canWriteSystemSettings(context)) {
            return@withContext Result.failure(
                SecurityException("Allow 'Modify system settings' for Windows Phone 1020 to set Android ringtones."),
            )
        }
        runCatching {
            val resolver = context.contentResolver
            val folder = if (tone.isNotification) Environment.DIRECTORY_NOTIFICATIONS else Environment.DIRECTORY_RINGTONES
            val fileName = "${tone.id}_wp1020.wav"
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.TITLE, tone.title)
                put(MediaStore.MediaColumns.MIME_TYPE, "audio/wav")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "$folder/WindowsPhone1020")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                put(MediaStore.Audio.Media.IS_RINGTONE, !tone.isNotification)
                put(MediaStore.Audio.Media.IS_NOTIFICATION, tone.isNotification)
                put(MediaStore.Audio.Media.IS_ALARM, false)
                put(MediaStore.Audio.Media.IS_MUSIC, false)
            }

            // Delete prior copy with same title to avoid duplicates
            runCatching {
                resolver.delete(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                    arrayOf(fileName),
                )
            }

            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not save tone to MediaStore.")

            resolver.openOutputStream(uri)?.use { out ->
                context.resources.openRawResource(tone.rawResId).use { input ->
                    input.copyTo(out)
                }
            } ?: error("Could not write audio data.")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
            }

            val type = if (tone.isNotification) RingtoneManager.TYPE_NOTIFICATION else RingtoneManager.TYPE_RINGTONE
            RingtoneManager.setActualDefaultRingtoneUri(context, type, uri)
            if (tone.isNotification) {
                "Set '${tone.title}' as default notification tone."
            } else {
                "Set '${tone.title}' as default phone ringtone."
            }
        }
    }
}
