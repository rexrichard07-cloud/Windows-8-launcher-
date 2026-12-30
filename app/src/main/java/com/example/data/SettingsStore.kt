package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.MetroFontChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.metroDataStore: DataStore<Preferences> by preferencesDataStore(name = "metro_settings")

data class LauncherSettings(
    val isDarkTheme: Boolean = true,
    val accentId: String = "red", // Iconic Nokia Lumia 920 Red matching user's photo!
    val unifiedTileColors: Boolean = true, // Matches Lumia 920 unified accent tile style
    val showBatteryPercent: Boolean = false,
    val fontChoice: String = MetroFontChoice.LUMIA_CLASSIC.id,
    val fontScale: Float = 1.0f,
    val highContrast: Boolean = false,
    val boldText: Boolean = false,
    val reduceMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val speakLabels: Boolean = false,
    val tileOpacity: Float = 1.0f,
    val showMoreTiles: Boolean = false,
    val wallpaperMode: String = "solid", // Crisp pure black #000000 matching Lumia 920 photo
    val customWallpaperUri: String = "",
    val directCallEnabled: Boolean = false,
    val desktopUserAgent: Boolean = false,
    val browserHomeUrl: String = "https://duckduckgo.com",
    val savedFilesTreeUri: String = "",
    val fullScreenEnabled: Boolean = true,
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val IS_DARK = booleanPreferencesKey("is_dark")
        val ACCENT_ID = stringPreferencesKey("accent_id")
        val UNIFIED_TILES = booleanPreferencesKey("unified_tiles")
        val SHOW_BATTERY_PCT = booleanPreferencesKey("show_battery_pct")
        val FONT_CHOICE = stringPreferencesKey("font_choice")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val BOLD_TEXT = booleanPreferencesKey("bold_text")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val SPEAK_LABELS = booleanPreferencesKey("speak_labels")
        val TILE_OPACITY = floatPreferencesKey("tile_opacity")
        val SHOW_MORE_TILES = booleanPreferencesKey("show_more_tiles")
        val WALLPAPER_MODE = stringPreferencesKey("wallpaper_mode")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val DIRECT_CALL = booleanPreferencesKey("direct_call")
        val DESKTOP_UA = booleanPreferencesKey("desktop_ua")
        val BROWSER_HOME = stringPreferencesKey("browser_home")
        val FILES_TREE_URI = stringPreferencesKey("files_tree_uri")
        val FULL_SCREEN = booleanPreferencesKey("full_screen_enabled")

        fun hubColor(routeKey: String) = stringPreferencesKey("hub_color_$routeKey")
        fun hubOptA(routeKey: String) = booleanPreferencesKey("hub_optA_$routeKey")
        fun hubOptB(routeKey: String) = booleanPreferencesKey("hub_optB_$routeKey")
        fun hubOptC(routeKey: String) = booleanPreferencesKey("hub_optC_$routeKey")
    }

    val settingsFlow: Flow<LauncherSettings> = context.metroDataStore.data.map { prefs ->
        LauncherSettings(
            isDarkTheme = prefs[Keys.IS_DARK] ?: true,
            accentId = prefs[Keys.ACCENT_ID] ?: "red",
            unifiedTileColors = prefs[Keys.UNIFIED_TILES] ?: true,
            showBatteryPercent = prefs[Keys.SHOW_BATTERY_PCT] ?: false,
            fontChoice = prefs[Keys.FONT_CHOICE] ?: MetroFontChoice.LUMIA_CLASSIC.id,
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            highContrast = prefs[Keys.HIGH_CONTRAST] ?: false,
            boldText = prefs[Keys.BOLD_TEXT] ?: false,
            reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            speakLabels = prefs[Keys.SPEAK_LABELS] ?: false,
            tileOpacity = prefs[Keys.TILE_OPACITY] ?: 1.0f,
            showMoreTiles = prefs[Keys.SHOW_MORE_TILES] ?: false,
            wallpaperMode = prefs[Keys.WALLPAPER_MODE] ?: "solid",
            customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI] ?: "",
            directCallEnabled = prefs[Keys.DIRECT_CALL] ?: false,
            desktopUserAgent = prefs[Keys.DESKTOP_UA] ?: false,
            browserHomeUrl = prefs[Keys.BROWSER_HOME] ?: "https://duckduckgo.com",
            savedFilesTreeUri = prefs[Keys.FILES_TREE_URI] ?: "",
            fullScreenEnabled = prefs[Keys.FULL_SCREEN] ?: true,
        )
    }

    val hubConfigsFlow: Flow<AllHubConfigs> = context.metroDataStore.data.map { prefs ->
        fun load(route: HubRoute, def: HubAppConfig): HubAppConfig {
            val k = route.key
            return HubAppConfig(
                colorId = prefs[Keys.hubColor(k)] ?: def.colorId,
                optionA = prefs[Keys.hubOptA(k)] ?: def.optionA,
                optionB = prefs[Keys.hubOptB(k)] ?: def.optionB,
                optionC = prefs[Keys.hubOptC(k)] ?: def.optionC,
            )
        }
        val d = AllHubConfigs()
        AllHubConfigs(
            phone = load(HubRoute.PHONE, d.phone),
            sms = load(HubRoute.SMS, d.sms),
            browser = load(HubRoute.BROWSER, d.browser),
            facebook = load(HubRoute.FACEBOOK, d.facebook),
            youtube = load(HubRoute.YOUTUBE, d.youtube),
            calendar = load(HubRoute.CALENDAR, d.calendar),
            files = load(HubRoute.FILES, d.files),
            calculator = load(HubRoute.CALCULATOR, d.calculator),
            settings = load(HubRoute.SETTINGS, d.settings),
            cortana = load(HubRoute.CORTANA, d.cortana),
            video = load(HubRoute.VIDEO, d.video),
            music = load(HubRoute.MUSIC, d.music),
            whatsapp = load(HubRoute.WHATSAPP, d.whatsapp),
        )
    }

    suspend fun saveHubConfig(route: HubRoute, config: HubAppConfig) {
        val k = route.key
        context.metroDataStore.edit {
            it[Keys.hubColor(k)] = config.colorId
            it[Keys.hubOptA(k)] = config.optionA
            it[Keys.hubOptB(k)] = config.optionB
            it[Keys.hubOptC(k)] = config.optionC
        }
    }

    suspend fun setDarkTheme(value: Boolean) { context.metroDataStore.edit { it[Keys.IS_DARK] = value } }
    suspend fun setAccent(id: String) { context.metroDataStore.edit { it[Keys.ACCENT_ID] = id } }
    suspend fun setUnifiedTileColors(value: Boolean) { context.metroDataStore.edit { it[Keys.UNIFIED_TILES] = value } }
    suspend fun setShowBatteryPercent(value: Boolean) { context.metroDataStore.edit { it[Keys.SHOW_BATTERY_PCT] = value } }
    suspend fun setFontChoice(id: String) { context.metroDataStore.edit { it[Keys.FONT_CHOICE] = id } }
    suspend fun setFontScale(scale: Float) { context.metroDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.45f) } }
    suspend fun setHighContrast(value: Boolean) { context.metroDataStore.edit { it[Keys.HIGH_CONTRAST] = value } }
    suspend fun setBoldText(value: Boolean) { context.metroDataStore.edit { it[Keys.BOLD_TEXT] = value } }
    suspend fun setReduceMotion(value: Boolean) { context.metroDataStore.edit { it[Keys.REDUCE_MOTION] = value } }
    suspend fun setHaptics(value: Boolean) { context.metroDataStore.edit { it[Keys.HAPTICS] = value } }
    suspend fun setSpeakLabels(value: Boolean) { context.metroDataStore.edit { it[Keys.SPEAK_LABELS] = value } }
    suspend fun setTileOpacity(value: Float) { context.metroDataStore.edit { it[Keys.TILE_OPACITY] = value.coerceIn(0.35f, 1f) } }
    suspend fun setShowMoreTiles(value: Boolean) { context.metroDataStore.edit { it[Keys.SHOW_MORE_TILES] = value } }
    suspend fun setWallpaperMode(mode: String) { context.metroDataStore.edit { it[Keys.WALLPAPER_MODE] = mode } }
    suspend fun setCustomWallpaperUri(uri: String) {
        context.metroDataStore.edit {
            it[Keys.CUSTOM_WALLPAPER_URI] = uri
            it[Keys.WALLPAPER_MODE] = "custom"
        }
    }
    suspend fun setDirectCall(value: Boolean) { context.metroDataStore.edit { it[Keys.DIRECT_CALL] = value } }
    suspend fun setDesktopUserAgent(value: Boolean) { context.metroDataStore.edit { it[Keys.DESKTOP_UA] = value } }
    suspend fun setBrowserHomeUrl(url: String) { context.metroDataStore.edit { it[Keys.BROWSER_HOME] = url } }
    suspend fun setFilesTreeUri(uri: String) { context.metroDataStore.edit { it[Keys.FILES_TREE_URI] = uri } }
    suspend fun setFullScreenEnabled(value: Boolean) { context.metroDataStore.edit { it[Keys.FULL_SCREEN] = value } }
}
