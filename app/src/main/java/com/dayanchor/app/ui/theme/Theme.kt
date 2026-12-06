package com.dayanchor.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val AnchorTeal = Color(0xFF1E5C54)
val AnchorTealLight = Color(0xFF5CB8A9)
val AnchorWarmAccent = Color(0xFFD4653B)
val AnchorWarmAccentLight = Color(0xFFE8845C)

val LightBg = Color(0xFFF7F5F0)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFECE8DF)
val LightInk = Color(0xFF162326)
val LightMuted = Color(0xFF526063)
val LightOutline = Color(0xFFDCD7CC)

val DarkBg = Color(0xFF10191B)
val DarkSurface = Color(0xFF172427)
val DarkSurfaceVariant = Color(0xFF203034)
val DarkInk = Color(0xFFF2EFE9)
val DarkMuted = Color(0xFF9BA9AC)
val DarkOutline = Color(0xFF283A3F)

val StatusSuccess = Color(0xFF2A7B62)
val StatusWarning = Color(0xFFC87A28)
val StatusError = Color(0xFFB8433E)

private val LightColorScheme = lightColorScheme(
    primary = AnchorTeal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD4EAE5),
    onPrimaryContainer = Color(0xFF0E332E),
    secondary = AnchorWarmAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF9E1D7),
    onSecondaryContainer = Color(0xFF4A1D0C),
    background = LightBg,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightMuted,
    outline = LightOutline,
    error = StatusError,
)

private val DarkColorScheme = darkColorScheme(
    primary = AnchorTealLight,
    onPrimary = Color(0xFF092420),
    primaryContainer = Color(0xFF17443E),
    onPrimaryContainer = Color(0xFFD4EAE5),
    secondary = AnchorWarmAccentLight,
    onSecondary = Color(0xFF3A1406),
    secondaryContainer = Color(0xFF562514),
    onSecondaryContainer = Color(0xFFF9E1D7),
    background = DarkBg,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    outline = DarkOutline,
    error = Color(0xFFE5736E),
)

val DayAnchorTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 52.sp,
        lineHeight = 58.sp,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
)

@Composable
fun DayAnchorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = DayAnchorTypography,
        content = content,
    )
}

