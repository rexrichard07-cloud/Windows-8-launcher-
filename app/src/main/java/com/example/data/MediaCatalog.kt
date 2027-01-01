package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

data class TvChannelItem(
    val id: String,
    val name: String,
    val category: String,
    val streamOrPageUrl: String,
    val isDirectStream: Boolean = false,
    val badge: String = "LIVE",
    val description: String = "",
)

data class RadioStationItem(
    val id: String,
    val frequencyMhz: Float,
    val name: String,
    val genre: String,
    val streamUrl: String,
    val region: String = "International",
)

data class StoreAppItem(
    val id: String,
    val name: String,
    val publisher: String,
    val category: String,
    val packageName: String,
    val description: String,
    val rating: String,
    val accentId: String,
    val playStoreUrl: String = "https://play.google.com/store/apps/details?id=$packageName",
    val altDownloadUrl: String = "",
    val altLabel: String = "",
)

object MediaCatalog {
    /**
     * Strictly official broadcaster live news pages / legal free YouTube Live channels.
     * No pirated IPTV streams. Users can also paste their own legal HTTPS .m3u8/.mp4 stream URL.
     */
    val builtInTvChannels: List<TvChannelItem> = listOf(
        TvChannelItem("bbc", "BBC News", "World News", "https://www.bbc.com/news/live", false, "UK", "Official BBC News live coverage & world updates"),
        TvChannelItem("cnn", "CNN Live", "World News", "https://edition.cnn.com/live-tv", false, "US", "Official CNN international live updates"),
        TvChannelItem("aljazeera", "Al Jazeera English", "World News", "https://www.aljazeera.com/live", false, "QA", "Official 24/7 Al Jazeera English live broadcast"),
        TvChannelItem("foxnews", "Fox News Live", "World News", "https://www.livenowfox.com/live", false, "US", "Official LiveNOW from FOX free news stream"),
        TvChannelItem("dw", "DW News", "World News", "https://www.dw.com/en/live-tv/channel-english", false, "DE", "Deutsche Welle official English live TV"),
        TvChannelItem("france24", "France 24", "World News", "https://www.france24.com/en/live", false, "FR", "France 24 official live English broadcast"),
        TvChannelItem("skynews", "Sky News", "World News", "https://news.sky.com/watch-live", false, "UK", "Sky News official live broadcast"),
        TvChannelItem("abcnews", "ABC News Live", "World News", "https://abcnews.go.com/Live", false, "US", "ABC News official free live stream"),
        TvChannelItem("euronews", "Euronews", "World News", "https://www.euronews.com/live", false, "EU", "Euronews official 24/7 English feed"),
        TvChannelItem("trtworld", "TRT World", "World News", "https://www.trtworld.com/live", false, "TR", "TRT World official live news channel"),
        TvChannelItem("cbc", "CBC News", "World News", "https://www.cbc.ca/news/live", false, "CA", "CBC News Canada official live stream"),
        TvChannelItem("nasa", "NASA+", "Science", "https://plus.nasa.gov/", false, "SPACE", "Official free NASA live missions & Earth views"),
    )

    val tvCategories: List<String> = listOf("All", "World News", "Science", "Custom")

    /**
     * Public HTTPS Internet radio streams paired with classic FM dial frequencies (87.5–108.0 MHz).
     */
    val builtInRadioStations: List<RadioStationItem> = listOf(
        RadioStationItem("fm_bbc_ws", 88.5f, "BBC World Service", "News", "https://stream.live.vc.bbcmedia.co.uk/bbc_world_service", "UK"),
        RadioStationItem("fm_npr", 90.1f, "NPR News", "News", "https://npr-ice.streamguys1.com/live.mp3", "US"),
        RadioStationItem("fm_rfi", 92.3f, "RFI English", "World", "https://live02.rfi.fr/rfianglais-64.mp3", "FR"),
        RadioStationItem("fm_kexp", 94.7f, "KEXP 90.3", "Indie", "https://kexp-mp3-128.streamguys1.com/kexp128.mp3", "US"),
        RadioStationItem("fm_jazz24", 96.5f, "Jazz24", "Jazz", "https://live.wostreaming.net/direct/ppm-jazz24aac-ibc1", "US"),
        RadioStationItem("fm_classic", 99.1f, "Classical KUSC", "Classical", "https://playerservices.streamtheworld.com/api/livestream-redirect/KUSCMP128.mp3", "US"),
        RadioStationItem("fm_somafm_g", 101.7f, "SomaFM Groove Salad", "Ambient", "https://ice1.somafm.com/groovesalad-128-mp3", "Global"),
        RadioStationItem("fm_somafm_d", 104.3f, "SomaFM Drone Zone", "Chill", "https://ice1.somafm.com/dronezone-128-mp3", "Global"),
        RadioStationItem("fm_somafm_l", 106.9f, "SomaFM Lush", "Vocal", "https://ice1.somafm.com/lush-128-mp3", "Global"),
    )

    val storeCategories: List<String> = listOf("All", "Social", "Media", "Tools", "Productivity")

    val storeApps: List<StoreAppItem> = listOf(
        StoreAppItem("whatsapp", "WhatsApp", "WhatsApp LLC", "Social", "com.whatsapp", "Fast, private messaging and voice/video calling worldwide.", "4.3", "emerald"),
        StoreAppItem("facebook", "Facebook", "Meta", "Social", "com.facebook.katana", "Connect with friends, pages, Reels, and local Marketplace.", "4.1", "cobalt"),
        StoreAppItem("telegram", "Telegram", "Telegram FZ-LLC", "Social", "org.telegram.messenger", "Cloud messaging with large groups, channels, and fast media.", "4.4", "cyan", altDownloadUrl = "https://f-droid.org/packages/org.telegram.messenger/", altLabel = "F-Droid"),
        StoreAppItem("youtube", "YouTube", "Google LLC", "Media", "com.google.android.youtube", "Watch videos, live streams, shorts, and music.", "4.2", "crimson"),
        StoreAppItem("spotify", "Spotify", "Spotify AB", "Media", "com.spotify.music", "Stream millions of songs, albums, and podcasts.", "4.5", "emerald"),
        StoreAppItem("vlc", "VLC Media Player", "Videolabs", "Media", "org.videolan.vlc", "Open-source video & audio player supporting every format.", "4.6", "orange", altDownloadUrl = "https://f-droid.org/packages/org.videolan.vlc/", altLabel = "F-Droid"),
        StoreAppItem("firefox", "Firefox", "Mozilla", "Tools", "org.mozilla.firefox", "Fast, privacy-first browser with extensions.", "4.4", "amber", altDownloadUrl = "https://www.mozilla.org/firefox/browsers/mobile/android/", altLabel = "Official"),
        StoreAppItem("fdroid", "F-Droid", "F-Droid Limited", "Tools", "org.fdroid.fdroid", "Open-source Android app catalog with verified builds.", "4.7", "cobalt", playStoreUrl = "https://f-droid.org/", altDownloadUrl = "https://f-droid.org/F-Droid.apk", altLabel = "F-Droid Site"),
        StoreAppItem("osmand", "OsmAnd Maps", "OsmAnd", "Tools", "net.osmand", "Offline OpenStreetMap navigation and hiking maps.", "4.4", "teal", altDownloadUrl = "https://f-droid.org/packages/net.osmand.plus/", altLabel = "F-Droid"),
        StoreAppItem("office", "Microsoft 365", "Microsoft Corp.", "Productivity", "com.microsoft.office.officehubrow", "Word, Excel, PowerPoint, and PDF tools in one app.", "4.5", "crimson"),
        StoreAppItem("onedrive", "OneDrive", "Microsoft Corp.", "Productivity", "com.microsoft.skydrive", "Cloud storage, photo backup, and document sharing.", "4.5", "cobalt"),
        StoreAppItem("outlook", "Microsoft Outlook", "Microsoft Corp.", "Productivity", "com.microsoft.office.outlook", "Email, calendar, and contacts in one inbox.", "4.6", "blue"),
    )

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        }.getOrDefault(false)
    }

    fun openStoreListing(context: Context, item: StoreAppItem) {
        if (item.playStoreUrl.startsWith("https://play.google.com/")) {
            val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${item.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val handled = runCatching { context.startActivity(marketIntent); true }.getOrDefault(false)
            if (handled) return
        }
        SystemActionsHelper.openExternalUrl(context, item.playStoreUrl)
    }

    fun openAppOrStore(context: Context, item: StoreAppItem) {
        if (isPackageInstalled(context, item.packageName)) {
            InstalledAppsLoader.launchApp(context, item.packageName)
        } else {
            openStoreListing(context, item)
        }
    }
}
