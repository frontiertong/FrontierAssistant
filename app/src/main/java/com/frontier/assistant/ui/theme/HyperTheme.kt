package com.frontier.assistant.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

@Immutable
data class HyperColors(
    val canvas: Color,
    val card: Color,
    val cardSubtle: Color,
    val cardBorder: Color,
    val accent: Color,
    val accentSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val divider: Color,
    val navPillSurface: Color,
    val navPillBorder: Color,
    val navActivePill: Color,
    val switchOffTrack: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val isDark: Boolean,
)

private val LightHyperColors = HyperColors(
    canvas = Color(0xFFF6F7F9),
    card = Color(0xFFFFFFFF),
    cardSubtle = Color(0xFFF0F2F6),
    cardBorder = Color(0xFFEAEDF2),
    accent = Color(0xFF0D84FF),
    accentSoft = Color(0xFFE7F2FF),
    textPrimary = Color(0xFF111318),
    textSecondary = Color(0xFF666C78),
    textTertiary = Color(0xFF9AA1AE),
    divider = Color(0xFFECEEF3),
    navPillSurface = Color(0xF5FFFFFF),
    navPillBorder = Color(0xFFE5E8F0),
    navActivePill = Color(0xFFEBF4FF),
    switchOffTrack = Color(0xFFDDE1E8),
    success = Color(0xFF18B566),
    warning = Color(0xFFF59E0B),
    danger = Color(0xFFEF4444),
    isDark = false,
)

private val DarkHyperColors = HyperColors(
    canvas = Color(0xFF000000),
    card = Color(0xFF17191E),
    cardSubtle = Color(0xFF21242B),
    cardBorder = Color(0xFF262A33),
    accent = Color(0xFF2A93FF),
    accentSoft = Color(0xFF132942),
    textPrimary = Color(0xFFF2F4F8),
    textSecondary = Color(0xFF9299A6),
    textTertiary = Color(0xFF626976),
    divider = Color(0xFF23262F),
    navPillSurface = Color(0xEB1A1D24),
    navPillBorder = Color(0xFF2C303B),
    navActivePill = Color(0xFF162C46),
    switchOffTrack = Color(0xFF343944),
    success = Color(0xFF2DD47E),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFF87171),
    isDark = true,
)

val LocalHyperColors = staticCompositionLocalOf { LightHyperColors }

private val HyperTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
    ),
)

@Composable
fun HyperAssistantTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val hyperColors = if (darkTheme) DarkHyperColors else LightHyperColors
    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            primary = hyperColors.accent,
            background = hyperColors.canvas,
            surface = hyperColors.card,
            onPrimary = Color.White,
            onBackground = hyperColors.textPrimary,
            onSurface = hyperColors.textPrimary,
        )
    } else {
        lightColorScheme(
            primary = hyperColors.accent,
            background = hyperColors.canvas,
            surface = hyperColors.card,
            onPrimary = Color.White,
            onBackground = hyperColors.textPrimary,
            onSurface = hyperColors.textPrimary,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalHyperColors provides hyperColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = HyperTypography,
            content = content,
        )
    }
}

object HyperTheme {
    val colors: HyperColors
        @Composable
        get() = LocalHyperColors.current
}
