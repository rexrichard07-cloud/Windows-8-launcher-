package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val LumiaClassicFont = FontFamily(
    Font(R.font.open_sans, FontWeight.Light),
    Font(R.font.open_sans, FontWeight.Normal),
    Font(R.font.open_sans, FontWeight.Medium),
    Font(R.font.open_sans, FontWeight.SemiBold),
    Font(R.font.open_sans, FontWeight.Bold),
)

val LumiaModernFont = FontFamily(
    Font(R.font.source_sans_3, FontWeight.Light),
    Font(R.font.source_sans_3, FontWeight.Normal),
    Font(R.font.source_sans_3, FontWeight.Medium),
    Font(R.font.source_sans_3, FontWeight.SemiBold),
    Font(R.font.source_sans_3, FontWeight.Bold),
)

enum class MetroFontChoice(val id: String, val label: String, val subtitle: String) {
    LUMIA_CLASSIC("lumia_classic", "Lumia Classic", "Open Sans · Segoe WP inspired"),
    LUMIA_MODERN("lumia_modern", "Lumia Modern", "Source Sans 3 · Clean humanist"),
    SYSTEM_CLEAN("system_clean", "System Sans", "Device default sans-serif"),
}

fun fontFamilyFor(choice: String): FontFamily = when (choice) {
    MetroFontChoice.LUMIA_MODERN.id -> LumiaModernFont
    MetroFontChoice.SYSTEM_CLEAN.id -> FontFamily.SansSerif
    else -> LumiaClassicFont
}

fun buildMetroTypography(
    fontFamily: FontFamily,
    scale: Float = 1f,
    boldText: Boolean = false,
): Typography {
    val s = scale.coerceIn(0.85f, 1.45f)
    val baseWeight = if (boldText) FontWeight.SemiBold else FontWeight.Normal
    val lightWeight = if (boldText) FontWeight.Medium else FontWeight.Light
    val mediumWeight = if (boldText) FontWeight.Bold else FontWeight.Medium
    val strongWeight = FontWeight.Bold

    return Typography(
        displayLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = lightWeight,
            fontSize = (56f * s).sp,
            lineHeight = (60f * s).sp,
            letterSpacing = (-1.5).sp,
        ),
        displayMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = lightWeight,
            fontSize = (42f * s).sp,
            lineHeight = (46f * s).sp,
            letterSpacing = (-1.0).sp,
        ),
        displaySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = lightWeight,
            fontSize = (32f * s).sp,
            lineHeight = (36f * s).sp,
            letterSpacing = (-0.5).sp,
        ),
        headlineLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = lightWeight,
            fontSize = (28f * s).sp,
            lineHeight = (34f * s).sp,
            letterSpacing = (-0.3).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = baseWeight,
            fontSize = (22f * s).sp,
            lineHeight = (28f * s).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = mediumWeight,
            fontSize = (19f * s).sp,
            lineHeight = (24f * s).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = baseWeight,
            fontSize = (20f * s).sp,
            lineHeight = (26f * s).sp,
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = mediumWeight,
            fontSize = (16f * s).sp,
            lineHeight = (22f * s).sp,
        ),
        titleSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = mediumWeight,
            fontSize = (14f * s).sp,
            lineHeight = (19f * s).sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = baseWeight,
            fontSize = (16f * s).sp,
            lineHeight = (22f * s).sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = baseWeight,
            fontSize = (14f * s).sp,
            lineHeight = (20f * s).sp,
        ),
        bodySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = baseWeight,
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp,
        ),
        labelLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = mediumWeight,
            fontSize = (14f * s).sp,
            lineHeight = (18f * s).sp,
        ),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = strongWeight,
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp,
            letterSpacing = 0.2.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = mediumWeight,
            fontSize = (11f * s).sp,
            lineHeight = (14f * s).sp,
        ),
    )
}
