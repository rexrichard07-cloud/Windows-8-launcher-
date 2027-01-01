package com.example.data

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Exports and imports launcher configuration (appearance, tiles, hub configs, folders,
 * playlists, blocked numbers) as JSON via Android Storage Access Framework.
 * Intentionally EXCLUDES PIN hashes, app lock secrets, and private messages/call logs.
 */
object BackupManager {
    private const val BACKUP_MAGIC = "WP1020ENC1:"
    private const val SCHEMA_VERSION = 1

    suspend fun exportJson(
        context: Context,
        settings: LauncherSettings,
        hubConfigs: AllHubConfigs,
        passphrase: String = "",
    ): String = withContext(Dispatchers.IO) {
        val db = AppDatabase.get(context)
        val tiles = db.tileDao().getAllOnce()
        val folders = db.folderDao().getAllOnce()
        val blocked = db.blockedNumberDao().getAllOnce()
        val playlists = db.playlistDao().getPlaylistsOnce()
        val tracks = db.playlistDao().getTracksOnce()

        val root = JSONObject().apply {
            put("app", "Windows Phone 1020")
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("settings", JSONObject().apply {
                put("isDarkTheme", settings.isDarkTheme)
                put("accentId", settings.accentId)
                put("unifiedTileColors", settings.unifiedTileColors)
                put("showBatteryPercent", settings.showBatteryPercent)
                put("fontChoice", settings.fontChoice)
                put("fontScale", settings.fontScale.toDouble())
                put("highContrast", settings.highContrast)
                put("boldText", settings.boldText)
                put("reduceMotion", settings.reduceMotion)
                put("hapticsEnabled", settings.hapticsEnabled)
                put("speakLabels", settings.speakLabels)
                put("tileOpacity", settings.tileOpacity.toDouble())
                put("showMoreTiles", settings.showMoreTiles)
                put("wallpaperMode", settings.wallpaperMode)
                put("directCallEnabled", settings.directCallEnabled)
                put("desktopUserAgent", settings.desktopUserAgent)
                put("browserHomeUrl", settings.browserHomeUrl)
                put("fullScreenEnabled", settings.fullScreenEnabled)
                put("languageCode", settings.languageCode)
            })
            put("hubConfigs", JSONObject().apply {
                HubRoute.entries.filter { it != HubRoute.HOME }.forEach { r ->
                    val cfg = hubConfigs.forHub(r)
                    put(r.key, JSONObject().apply {
                        put("colorId", cfg.colorId)
                        put("optionA", cfg.optionA)
                        put("optionB", cfg.optionB)
                        put("optionC", cfg.optionC)
                        put("choice", cfg.choice)
                    })
                }
            })
            put("tiles", JSONArray().apply {
                tiles.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("targetType", t.targetType)
                        put("targetValue", t.targetValue)
                        put("sizeCode", t.sizeCode)
                        put("colorKey", t.colorKey)
                        put("position", t.position)
                        put("isLiveTile", t.isLiveTile)
                    })
                }
            })
            put("folders", JSONArray().apply {
                folders.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("name", f.name)
                        put("colorKey", f.colorKey)
                        put("memberIdsCsv", f.memberIdsCsv)
                    })
                }
            })
            put("blockedNumbers", JSONArray().apply {
                blocked.forEach { b ->
                    put(JSONObject().apply {
                        put("normalizedNumber", b.normalizedNumber)
                        put("displayNumber", b.displayNumber)
                        put("label", b.label)
                    })
                }
            })
            put("playlists", JSONArray().apply {
                playlists.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                    })
                }
            })
            put("playlistTracks", JSONArray().apply {
                tracks.forEach { t ->
                    put(JSONObject().apply {
                        put("playlistId", t.playlistId)
                        put("trackUri", t.trackUri)
                        put("title", t.title)
                        put("artist", t.artist)
                    })
                }
            })
        }

        val raw = root.toString(2)
        if (passphrase.isNotBlank()) encryptWithPassphrase(raw, passphrase) else raw
    }

    suspend fun importJson(
        context: Context,
        settingsStore: SettingsStore,
        payload: String,
        passphrase: String = "",
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val jsonStr = if (payload.trimStart().startsWith(BACKUP_MAGIC)) {
                require(passphrase.isNotBlank()) { "Passphrase required for encrypted backup" }
                decryptWithPassphrase(payload.trim(), passphrase)
            } else {
                payload
            }
            val root = JSONObject(jsonStr)
            val db = AppDatabase.get(context)

            root.optJSONObject("settings")?.let { s ->
                settingsStore.applyBackupSettings(s)
            }

            root.optJSONObject("hubConfigs")?.let { hcs ->
                HubRoute.entries.filter { it != HubRoute.HOME }.forEach { r ->
                    hcs.optJSONObject(r.key)?.let { hc ->
                        settingsStore.saveHubConfig(
                            r,
                            HubAppConfig(
                                colorId = hc.optString("colorId", ""),
                                optionA = hc.optBoolean("optionA", true),
                                optionB = hc.optBoolean("optionB", false),
                                optionC = hc.optBoolean("optionC", false),
                                choice = hc.optString("choice", "default"),
                            ),
                        )
                    }
                }
            }

            var restoredTiles = 0
            root.optJSONArray("tiles")?.let { arr ->
                val list = mutableListOf<PinnedTile>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        PinnedTile(
                            id = o.getString("id"),
                            title = o.optString("title", "Tile"),
                            targetType = o.optString("targetType", "hub"),
                            targetValue = o.optString("targetValue", "home"),
                            sizeCode = o.optInt("sizeCode", TileSize.MEDIUM.code),
                            colorKey = o.optString("colorKey", "accent"),
                            position = o.optInt("position", i),
                            isLiveTile = o.optBoolean("isLiveTile", false),
                        ),
                    )
                }
                if (list.isNotEmpty()) {
                    db.tileDao().clearAll()
                    db.tileDao().upsertAll(list)
                    restoredTiles = list.size
                }
            }

            root.optJSONArray("folders")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.folderDao().upsert(
                        AppFolder(
                            id = o.getString("id"),
                            name = o.optString("name", "Folder"),
                            colorKey = o.optString("colorKey", "accent"),
                            memberIdsCsv = o.optString("memberIdsCsv", ""),
                        ),
                    )
                }
            }

            root.optJSONArray("blockedNumbers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.blockedNumberDao().block(
                        BlockedNumber(
                            normalizedNumber = o.getString("normalizedNumber"),
                            displayNumber = o.optString("displayNumber", ""),
                            label = o.optString("label", ""),
                        ),
                    )
                }
            }

            root.optJSONArray("playlists")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.playlistDao().upsertPlaylist(
                        MusicPlaylist(id = o.getString("id"), name = o.optString("name", "Playlist")),
                    )
                }
            }
            root.optJSONArray("playlistTracks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.playlistDao().addTrack(
                        PlaylistTrack(
                            playlistId = o.getString("playlistId"),
                            trackUri = o.getString("trackUri"),
                            title = o.optString("title", "Track"),
                            artist = o.optString("artist", "Unknown"),
                        ),
                    )
                }
            }

            "Restored settings and $restoredTiles tiles."
        }
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 20_000, 256)
        val encoded = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } catch (_: Exception) {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        return SecretKeySpec(encoded, "AES")
    }

    private fun encryptWithPassphrase(plainText: String, passphrase: String): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val ct = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        return BACKUP_MAGIC +
            Base64.encodeToString(salt, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(ct, Base64.NO_WRAP)
    }

    private fun decryptWithPassphrase(encoded: String, passphrase: String): String {
        val parts = encoded.removePrefix(BACKUP_MAGIC).split(":")
        require(parts.size == 3) { "Corrupted encrypted backup" }
        val salt = Base64.decode(parts[0], Base64.NO_WRAP)
        val iv = Base64.decode(parts[1], Base64.NO_WRAP)
        val ct = Base64.decode(parts[2], Base64.NO_WRAP)
        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ct), Charsets.UTF_8)
    }
}
