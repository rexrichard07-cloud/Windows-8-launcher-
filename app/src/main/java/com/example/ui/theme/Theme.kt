package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

private val MetroShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp),
)

@Immutable
data class MetroExtras(
    val isDark: Boolean = true,
    val highContrast: Boolean = false,
    val accent: Color = MetroAccents.first().color,
    val onAccent: Color = Color.White,
    val appBarBg: Color = MetroDarkChrome,
    val borderColor: Color = MetroDarkBorder,
    val subtleText: Color = MetroDarkSubtle,
    val tileOpacity: Float = 0.96f,
    val reduceMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val speakLabels: Boolean = false,
    val fontScale: Float = 1f,
    val boldText: Boolean = false,
)

val LocalMetroExtras = staticCompositionLocalOf { MetroExtras() }

@Composable
fun MetroPhoneTheme(
    isDark: Boolean = true,
    accentId: String = "cyan",
    fontChoice: String = MetroFontChoice.LUMIA_CLASSIC.id,
    fontScale: Float = 1f,
    highContrast: Boolean = false,
    boldText: Boolean = false,
    tileOpacity: Float = 0.96f,
    reduceMotion: Boolean = false,
    hapticsEnabled: Boolean = true,
    speakLabels: Boolean = false,
    content: @Composable () -> Unit,
) {
    val accent = accentById(accentId).color
    val onAccent = if (accent.luminance() > 0.58f) Color.Black else Color.White

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = if (highContrast) MetroBlack else MetroDarkSurface,
            onPrimaryContainer = MetroWhite,
            secondary = accent,
            onSecondary = onAccent,
            secondaryContainer = MetroDarkSurface,
            onSecondaryContainer = MetroWhite,
            background = MetroBlack,
            onBackground = MetroWhite,
            surface = MetroBlack,
            onSurface = MetroWhite,
            surfaceVariant = if (highContrast) MetroBlack else MetroCharcoal,
            onSurfaceVariant = if (highContrast) MetroWhite else MetroDarkSubtle,
            outline = if (highContrast) MetroWhite else MetroDarkBorder,
            outlineVariant = if (highContrast) MetroWhite else MetroDarkSurface,
            error = Color(0xFFFF4B4B),
            onError = MetroBlack,
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = if (highContrast) MetroWhite else MetroOffWhite,
            onPrimaryContainer = MetroBlack,
            secondary = accent,
            onSecondary = onAccent,
            secondaryContainer = MetroOffWhite,
            onSecondaryContainer = MetroBlack,
            background = MetroWhite,
            onBackground = MetroBlack,
            surface = MetroWhite,
            onSurface = MetroBlack,
            surfaceVariant = if (highContrast) MetroWhite else MetroOffWhite,
            onSurfaceVariant = if (highContrast) MetroBlack else MetroLightSubtle,
            outline = if (highContrast) MetroBlack else MetroLightBorder,
            outlineVariant = if (highContrast) MetroBlack else MetroOffWhite,
            error = Color(0xFFB00020),
            onError = MetroWhite,
        )
    }

    val typography = buildMetroTypography(
        fontFamily = fontFamilyFor(fontChoice),
        scale = fontScale,
        boldText = boldText,
    )

    val extras = MetroExtras(
        isDark = isDark,
        highContrast = highContrast,
        accent = accent,
        onAccent = onAccent,
        appBarBg = if (isDark) {
            if (highContrast) MetroBlack else MetroDarkChrome
        } else {
            if (highContrast) MetroWhite else MetroLightChrome
        },
        borderColor = if (isDark) {
            if (highContrast) MetroWhite else MetroDarkBorder
        } else {
            if (highContrast) MetroBlack else MetroLightBorder
        },
        subtleText = if (isDark) {
            if (highContrast) MetroWhite else MetroDarkSubtle
        } else {
            if (highContrast) MetroBlack else MetroLightSubtle
        },
        tileOpacity = if (highContrast) 1f else tileOpacity.coerceIn(0.35f, 1f),
        reduceMotion = reduceMotion,
        hapticsEnabled = hapticsEnabled,
        speakLabels = speakLabels,
        fontScale = fontScale,
        boldText = boldText,
    )

    CompositionLocalProvider(LocalMetroExtras provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = MetroShapes,
            content = content,
        )
    }
}
