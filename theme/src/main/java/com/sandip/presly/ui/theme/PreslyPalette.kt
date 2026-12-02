package com.sandip.presly.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/*
 * Presly's own look: a Discord-style interface. Dark surfaces in stepped greys, blurple for actions, green for "on / online",
 * red for danger, grouped rounded cards. These are the colour TOKENS; Material You (wallpaper colours) and a custom seed colour
 * from Settings > Appearance still win, because getColorScheme() checks them first.
 *
 * Only colours, shapes and layout are Discord-like. No Discord logos or wordmarks are used.
 */

val DiscordBlurple = Color(0xFF5865F2)
val DiscordGreen = Color(0xFF23A559)
val DiscordRed = Color(0xFFDA373C)

/** Headline font: the bundled Google Sans Display (Discord's own gg sans is proprietary). */
val PreslyDisplayFont: FontFamily get() = googleSansDisplay

fun preslyDarkColorScheme(): ColorScheme = darkColorScheme(
    primary = DiscordBlurple, onPrimary = Color.White,
    primaryContainer = Color(0xFF3C45A5), onPrimaryContainer = Color(0xFFE0E2FF),
    inversePrimary = DiscordBlurple,
    secondary = DiscordGreen, onSecondary = Color.White,
    secondaryContainer = Color(0xFF1B3A28), onSecondaryContainer = Color(0xFFC6F0D6),
    tertiary = Color(0xFFF0B232), onTertiary = Color(0xFF1E1F22),
    tertiaryContainer = Color(0xFF4A3A12), onTertiaryContainer = Color(0xFFFFE3A3),
    background = Color(0xFF1E1F22), onBackground = Color(0xFFF2F3F5),
    surface = Color(0xFF1E1F22), onSurface = Color(0xFFF2F3F5),
    surfaceVariant = Color(0xFF2B2D31), onSurfaceVariant = Color(0xFFB5BAC1),
    surfaceTint = DiscordBlurple,
    inverseSurface = Color(0xFFF2F3F5), inverseOnSurface = Color(0xFF1E1F22),
    error = Color(0xFFF23F42), onError = Color.White,
    errorContainer = Color(0xFF5C1B1D), onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF80848E), outlineVariant = Color(0xFF3F4147),
    scrim = Color.Black,
    surfaceBright = Color(0xFF383A40), surfaceDim = Color(0xFF1E1F22),
    surfaceContainerLowest = Color(0xFF111214), surfaceContainerLow = Color(0xFF232428),
    surfaceContainer = Color(0xFF2B2D31), surfaceContainerHigh = Color(0xFF313338),
    surfaceContainerHighest = Color(0xFF383A40),
)

fun preslyLightColorScheme(): ColorScheme = lightColorScheme(
    primary = DiscordBlurple, onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E2FF), onPrimaryContainer = Color(0xFF1A1F6B),
    inversePrimary = Color(0xFFB8BDFF),
    secondary = DiscordGreen, onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3F2DF), onSecondaryContainer = Color(0xFF0B3D1B),
    tertiary = Color(0xFFB07A00), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE9B3), onTertiaryContainer = Color(0xFF3B2800),
    background = Color(0xFFF2F3F5), onBackground = Color(0xFF313338),
    surface = Color(0xFFF2F3F5), onSurface = Color(0xFF313338),
    surfaceVariant = Color(0xFFE3E5E8), onSurfaceVariant = Color(0xFF5C5E66),
    surfaceTint = DiscordBlurple,
    inverseSurface = Color(0xFF313338), inverseOnSurface = Color(0xFFF2F3F5),
    error = DiscordRed, onError = Color.White,
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF80848E), outlineVariant = Color(0xFFD7D9DC),
    scrim = Color.Black,
    surfaceBright = Color.White, surfaceDim = Color(0xFFE3E5E8),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFAFAFB),
    surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFEBEDEF),
    surfaceContainerHighest = Color(0xFFE3E5E8),
)

/** Discord's corner sizes: small controls 8dp, grouped cards 12 to 16dp. */
val PreslyShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)
