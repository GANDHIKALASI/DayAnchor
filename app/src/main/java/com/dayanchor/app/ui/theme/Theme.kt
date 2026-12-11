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
import com.dayanchor.app.domain.media.StudyThemeId

val AnchorTeal = Color(0xFF2F54EB)
val AnchorTealLight = Color(0xFF6C8CFF)
val AnchorWarmAccent = Color(0xFF0D9488)
val AnchorWarmAccentLight = Color(0xFF38D3BE)
val AnchorCoralAccent = Color(0xFFE85D3F)

val LightBg = Color(0xFFF5F7FC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEAEFF8)
val LightInk = Color(0xFF111827)
val LightMuted = Color(0xFF525E75)
val LightOutline = Color(0xFFDCE3F0)

val DarkBg = Color(0xFF0B101E)
val DarkSurface = Color(0xFF131B2E)
val DarkSurfaceVariant = Color(0xFF1C2742)
val DarkInk = Color(0xFFF1F5FF)
val DarkMuted = Color(0xFF94A3C4)
val DarkOutline = Color(0xFF263454)

val StatusSuccess = Color(0xFF109E75)
val StatusWarning = Color(0xFFD97706)
val StatusError = Color(0xFFDC2626)

private val LightColorScheme = lightColorScheme(
    primary = AnchorTeal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6EDFF),
    onPrimaryContainer = Color(0xFF0E2166),
    secondary = AnchorWarmAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7F5F1),
    onSecondaryContainer = Color(0xFF073B36),
    tertiary = AnchorCoralAccent,
    onTertiary = Color.White,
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
    onPrimary = Color(0xFF081749),
    primaryContainer = Color(0xFF1B2D6B),
    onPrimaryContainer = Color(0xFFDCE5FF),
    secondary = AnchorWarmAccentLight,
    onSecondary = Color(0xFF052924),
    secondaryContainer = Color(0xFF113D38),
    onSecondaryContainer = Color(0xFFCFF7F1),
    tertiary = Color(0xFFFF7E62),
    onTertiary = Color(0xFF3E1107),
    background = DarkBg,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    outline = DarkOutline,
    error = Color(0xFFF87171),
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

private val AuroraColorScheme = darkColorScheme(
    primary = Color(0xFF5CE1B5),
    onPrimary = Color(0xFF06261D),
    primaryContainer = Color(0xFF134538),
    onPrimaryContainer = Color(0xFFCFF7E8),
    secondary = Color(0xFF83D5F0),
    onSecondary = Color(0xFF08242E),
    secondaryContainer = Color(0xFF163D4B),
    onSecondaryContainer = Color(0xFFD4F2FC),
    background = Color(0xFF091A18),
    onBackground = Color(0xFFECF7F3),
    surface = Color(0xFF102724),
    onSurface = Color(0xFFECF7F3),
    surfaceVariant = Color(0xFF173632),
    onSurfaceVariant = Color(0xFF9AC2B7),
    outline = Color(0xFF254B45),
    error = Color(0xFFE5736E),
)

private val TerracottaLightScheme = lightColorScheme(
    primary = Color(0xFFC84B28),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFCE3DA),
    onPrimaryContainer = Color(0xFF431508),
    secondary = Color(0xFF2F54EB),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6EDFF),
    onSecondaryContainer = Color(0xFF0E2166),
    background = Color(0xFFFCF7F2),
    onBackground = Color(0xFF241A15),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF241A15),
    surfaceVariant = Color(0xFFF3E7DC),
    onSurfaceVariant = Color(0xFF6B584E),
    outline = Color(0xFFE6D6C7),
    error = StatusError,
)

@Composable
fun DayAnchorTheme(
    themeId: StudyThemeId = StudyThemeId.DAYLIGHT_PAPER,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = when (themeId) {
        StudyThemeId.DAYLIGHT_PAPER -> if (darkTheme) DarkColorScheme else LightColorScheme
        StudyThemeId.AURORA_FOREST -> AuroraColorScheme
        StudyThemeId.MIDNIGHT_SLATE -> DarkColorScheme
        StudyThemeId.WARM_TERRACOTTA -> if (darkTheme) DarkColorScheme else TerracottaLightScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = DayAnchorTypography,
        content = content,
    )
}

