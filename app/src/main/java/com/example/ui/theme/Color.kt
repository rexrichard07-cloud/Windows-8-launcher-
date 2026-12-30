package com.example.ui.theme

import androidx.compose.ui.graphics.Color

data class MetroAccent(
    val id: String,
    val name: String,
    val color: Color,
)

val MetroAccents: List<MetroAccent> = listOf(
    MetroAccent("cyan", "Cyan", Color(0xFF1BA1E2)),
    MetroAccent("cobalt", "Cobalt", Color(0xFF0050EF)),
    MetroAccent("indigo", "Indigo", Color(0xFF6A00FF)),
    MetroAccent("violet", "Violet", Color(0xFFAA00FF)),
    MetroAccent("magenta", "Magenta", Color(0xFFD80073)),
    MetroAccent("crimson", "Crimson", Color(0xFFA20025)),
    MetroAccent("red", "Red", Color(0xFFE51400)),
    MetroAccent("orange", "Orange", Color(0xFFFA6800)),
    MetroAccent("amber", "Amber", Color(0xFFF0A30A)),
    MetroAccent("yellow", "Yellow", Color(0xFFE3C800)),
    MetroAccent("lime", "Lime", Color(0xFFA4C400)),
    MetroAccent("green", "Green", Color(0xFF60A917)),
    MetroAccent("emerald", "Emerald", Color(0xFF008A00)),
    MetroAccent("teal", "Teal", Color(0xFF00ABA9)),
    MetroAccent("steel", "Steel", Color(0xFF647687)),
    MetroAccent("mauve", "Mauve", Color(0xFF76608A)),
    MetroAccent("sienna", "Sienna", Color(0xFFA0522D)),
    MetroAccent("brown", "Brown", Color(0xFF825A2C)),
    MetroAccent("olive", "Olive", Color(0xFF6D8764)),
    MetroAccent("taupe", "Taupe", Color(0xFF87794E)),
)

fun accentById(id: String): MetroAccent =
    MetroAccents.firstOrNull { it.id == id } ?: MetroAccents.first()

val MetroBlack = Color(0xFF000000)
val MetroCharcoal = Color(0xFF141414)
val MetroDarkSurface = Color(0xFF1F1F1F)
val MetroDarkChrome = Color(0xFF1A1A1A)
val MetroDarkBorder = Color(0xFF333333)
val MetroDarkSubtle = Color(0xFF9E9E9E)

val MetroWhite = Color(0xFFFFFFFF)
val MetroOffWhite = Color(0xFFF2F2F2)
val MetroLightChrome = Color(0xFFEAEAEA)
val MetroLightBorder = Color(0xFFCCCCCC)
val MetroLightSubtle = Color(0xFF5A5A5A)

// Brand tile colors for authentic Metro visual recognition
val BrandFacebookBlue = Color(0xFF3B5998)
val BrandYouTubeRed = Color(0xFFCD201F)
val BrandPhoneGreen = Color(0xFF008A00)
val BrandExplorerBlue = Color(0xFF1BA1E2)
val BrandCalendarPurple = Color(0xFF6A00FF)
val BrandFilesAmber = Color(0xFFF0A30A)
val BrandCalcTeal = Color(0xFF00ABA9)
val BrandSettingsSteel = Color(0xFF647687)
