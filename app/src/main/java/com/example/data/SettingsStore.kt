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
import org.json.JSONObject

private val Context.metroDataStore: DataStore<Preferences> by preferencesDataStore(name = "metro_settings")

data class LauncherSettings(
    val isDarkTheme: Boolean = true,
    val accentId: String = "red",
    val unifiedTileColors: Boolean = true,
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
    val wallpaperMode: String = "solid",
    val customWallpaperUri: String = "",
    val directCallEnabled: Boolean = false,
    val desktopUserAgent: Boolean = false,
    val browserHomeUrl: String = "https://duckduckgo.com",
    val savedFilesTreeUri: String = "",
    val fullScreenEnabled: Boolean = true,
    val languageCode: String = "",
    val pinLockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val autoLockOnResume: Boolean = false,
    val lockedAppIdsCsv: String = "",
    val hiddenAppIdsCsv: String = "",
    // Customizable bottom WP8 navigation bar
    val showNavBar: Boolean = true,
    val navBarHeightDp: Int = 50,
    val navBarOpacity: Float = 1.0f,
    val navBarSwapButtons: Boolean = false,
    val navBarShowSearch: Boolean = true,
    val navBarIconStyle: String = "classic", // "classic", "outlined", "minimal"
    // Built-in Lumia ringtones
    val selectedRingtoneId: String = "lumia_chime",
    val selectedNotificationToneId: String = "message_pop",
    // Weather preferences
    val weatherUnitF: Boolean = false,
    val weatherCityLabel: String = "",
    val weatherCityLat: Float = 0f,
    val weatherCityLon: Float = 0f,
    // Custom TV & Radio JSON arrays
    val customTvChannelsJson: String = "[]",
    val customRadioStationsJson: String = "[]",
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
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val PIN_LOCK = booleanPreferencesKey("pin_lock_enabled")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val AUTO_LOCK = booleanPreferencesKey("auto_lock_resume")
        val LOCKED_APPS = stringPreferencesKey("locked_app_ids")
        val HIDDEN_APPS = stringPreferencesKey("hidden_app_ids")

        val SHOW_NAV_BAR = booleanPreferencesKey("show_nav_bar")
        val NAV_BAR_HEIGHT = androidx.datastore.preferences.core.intPreferencesKey("nav_bar_height_dp")
        val NAV_BAR_OPACITY = floatPreferencesKey("nav_bar_opacity")
        val NAV_BAR_SWAP = booleanPreferencesKey("nav_bar_swap")
        val NAV_BAR_SEARCH = booleanPreferencesKey("nav_bar_search")
        val NAV_BAR_STYLE = stringPreferencesKey("nav_bar_style")

        val RINGTONE_ID = stringPreferencesKey("selected_ringtone_id")
        val NOTIF_TONE_ID = stringPreferencesKey("selected_notif_tone_id")

        val WEATHER_UNIT_F = booleanPreferencesKey("weather_unit_f")
        val WEATHER_CITY_LABEL = stringPreferencesKey("weather_city_label")
        val WEATHER_CITY_LAT = floatPreferencesKey("weather_city_lat")
        val WEATHER_CITY_LON = floatPreferencesKey("weather_city_lon")

        val CUSTOM_TV_JSON = stringPreferencesKey("custom_tv_channels_json")
        val CUSTOM_RADIO_JSON = stringPreferencesKey("custom_radio_stations_json")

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
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "",
            pinLockEnabled = prefs[Keys.PIN_LOCK] ?: false,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            autoLockOnResume = prefs[Keys.AUTO_LOCK] ?: false,
            lockedAppIdsCsv = prefs[Keys.LOCKED_APPS] ?: "",
            hiddenAppIdsCsv = prefs[Keys.HIDDEN_APPS] ?: "",
            showNavBar = prefs[Keys.SHOW_NAV_BAR] ?: true,
            navBarHeightDp = prefs[Keys.NAV_BAR_HEIGHT] ?: 50,
            navBarOpacity = prefs[Keys.NAV_BAR_OPACITY] ?: 1.0f,
            navBarSwapButtons = prefs[Keys.NAV_BAR_SWAP] ?: false,
            navBarShowSearch = prefs[Keys.NAV_BAR_SEARCH] ?: true,
            navBarIconStyle = prefs[Keys.NAV_BAR_STYLE] ?: "classic",
            selectedRingtoneId = prefs[Keys.RINGTONE_ID] ?: "lumia_chime",
            selectedNotificationToneId = prefs[Keys.NOTIF_TONE_ID] ?: "message_pop",
            weatherUnitF = prefs[Keys.WEATHER_UNIT_F] ?: false,
            weatherCityLabel = prefs[Keys.WEATHER_CITY_LABEL] ?: "",
            weatherCityLat = prefs[Keys.WEATHER_CITY_LAT] ?: 0f,
            weatherCityLon = prefs[Keys.WEATHER_CITY_LON] ?: 0f,
            customTvChannelsJson = prefs[Keys.CUSTOM_TV_JSON] ?: "[]",
            customRadioStationsJson = prefs[Keys.CUSTOM_RADIO_JSON] ?: "[]",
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
            contacts = load(HubRoute.CONTACTS, d.contacts),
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
            notifications = load(HubRoute.NOTIFICATIONS, d.notifications),
            photos = load(HubRoute.PHOTOS, d.photos),
            weather = load(HubRoute.WEATHER, d.weather),
            tv = load(HubRoute.TV, d.tv),
            store = load(HubRoute.STORE, d.store),
            radio = load(HubRoute.RADIO, d.radio),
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

    suspend fun applyBackupSettings(s: JSONObject) {
        context.metroDataStore.edit {
            if (s.has("isDarkTheme")) it[Keys.IS_DARK] = s.getBoolean("isDarkTheme")
            if (s.has("accentId")) it[Keys.ACCENT_ID] = s.getString("accentId")
            if (s.has("unifiedTileColors")) it[Keys.UNIFIED_TILES] = s.getBoolean("unifiedTileColors")
            if (s.has("showBatteryPercent")) it[Keys.SHOW_BATTERY_PCT] = s.getBoolean("showBatteryPercent")
            if (s.has("fontChoice")) it[Keys.FONT_CHOICE] = s.getString("fontChoice")
            if (s.has("fontScale")) it[Keys.FONT_SCALE] = s.getDouble("fontScale").toFloat().coerceIn(0.85f, 1.45f)
            if (s.has("highContrast")) it[Keys.HIGH_CONTRAST] = s.getBoolean("highContrast")
            if (s.has("boldText")) it[Keys.BOLD_TEXT] = s.getBoolean("boldText")
            if (s.has("reduceMotion")) it[Keys.REDUCE_MOTION] = s.getBoolean("reduceMotion")
            if (s.has("hapticsEnabled")) it[Keys.HAPTICS] = s.getBoolean("hapticsEnabled")
            if (s.has("speakLabels")) it[Keys.SPEAK_LABELS] = s.getBoolean("speakLabels")
            if (s.has("tileOpacity")) it[Keys.TILE_OPACITY] = s.getDouble("tileOpacity").toFloat().coerceIn(0.35f, 1f)
            if (s.has("showMoreTiles")) it[Keys.SHOW_MORE_TILES] = s.getBoolean("showMoreTiles")
            if (s.has("wallpaperMode")) it[Keys.WALLPAPER_MODE] = s.getString("wallpaperMode")
            if (s.has("directCallEnabled")) it[Keys.DIRECT_CALL] = s.getBoolean("directCallEnabled")
            if (s.has("desktopUserAgent")) it[Keys.DESKTOP_UA] = s.getBoolean("desktopUserAgent")
            if (s.has("browserHomeUrl")) it[Keys.BROWSER_HOME] = s.getString("browserHomeUrl")
            if (s.has("fullScreenEnabled")) it[Keys.FULL_SCREEN] = s.getBoolean("fullScreenEnabled")
            if (s.has("languageCode")) it[Keys.LANGUAGE_CODE] = s.getString("languageCode")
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
    suspend fun setLanguageCode(code: String) { context.metroDataStore.edit { it[Keys.LANGUAGE_CODE] = code } }
    suspend fun setPinLockEnabled(value: Boolean) { context.metroDataStore.edit { it[Keys.PIN_LOCK] = value } }
    suspend fun setBiometricEnabled(value: Boolean) { context.metroDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = value } }
    suspend fun setAutoLockOnResume(value: Boolean) { context.metroDataStore.edit { it[Keys.AUTO_LOCK] = value } }
    suspend fun setLockedAppIdsCsv(csv: String) { context.metroDataStore.edit { it[Keys.LOCKED_APPS] = csv } }
    suspend fun setHiddenAppIdsCsv(csv: String) { context.metroDataStore.edit { it[Keys.HIDDEN_APPS] = csv } }

    suspend fun setShowNavBar(value: Boolean) { context.metroDataStore.edit { it[Keys.SHOW_NAV_BAR] = value } }
    suspend fun setNavBarHeightDp(dp: Int) { context.metroDataStore.edit { it[Keys.NAV_BAR_HEIGHT] = dp.coerceIn(42, 68) } }
    suspend fun setNavBarOpacity(opacity: Float) { context.metroDataStore.edit { it[Keys.NAV_BAR_OPACITY] = opacity.coerceIn(0.4f, 1.0f) } }
    suspend fun setNavBarSwapButtons(value: Boolean) { context.metroDataStore.edit { it[Keys.NAV_BAR_SWAP] = value } }
    suspend fun setNavBarShowSearch(value: Boolean) { context.metroDataStore.edit { it[Keys.NAV_BAR_SEARCH] = value } }
    suspend fun setNavBarIconStyle(style: String) { context.metroDataStore.edit { it[Keys.NAV_BAR_STYLE] = style } }

    suspend fun setSelectedRingtoneId(id: String) { context.metroDataStore.edit { it[Keys.RINGTONE_ID] = id } }
    suspend fun setSelectedNotificationToneId(id: String) { context.metroDataStore.edit { it[Keys.NOTIF_TONE_ID] = id } }

    suspend fun setWeatherUnitF(value: Boolean) { context.metroDataStore.edit { it[Keys.WEATHER_UNIT_F] = value } }
    suspend fun setWeatherCityOverride(label: String, lat: Double, lon: Double) {
        context.metroDataStore.edit {
            it[Keys.WEATHER_CITY_LABEL] = label
            it[Keys.WEATHER_CITY_LAT] = lat.toFloat()
            it[Keys.WEATHER_CITY_LON] = lon.toFloat()
        }
    }
    suspend fun setCustomTvChannelsJson(json: String) { context.metroDataStore.edit { it[Keys.CUSTOM_TV_JSON] = json } }
    suspend fun setCustomRadioStationsJson(json: String) { context.metroDataStore.edit { it[Keys.CUSTOM_RADIO_JSON] = json } }
}
