package com.aarush.localtally.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aarush.localtally.data.AppearanceMode

@Immutable
data class MonoColors(
    val canvas: Color,
    val card: Color,
    val elevated: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val separator: Color,
    val creditAccent: Color,
    val otpAccent: Color,
    val otpWarning: Color,
    val dangerAccent: Color
)

private val LightMonoColors = MonoColors(
    canvas = Color(0xFFF2F2F7),
    card = Color(0xFFFFFFFF),
    elevated = Color(0xFFEFEFF4),
    inkPrimary = Color(0xFF000000),
    inkSecondary = Color(0xFF636366),
    separator = Color(0xFFC6C6C8),
    creditAccent = Color(0xFF1E8E3E),
    otpAccent = Color(0xFF007AFF),
    otpWarning = Color(0xFFD97706),
    dangerAccent = Color(0xFFD70015)
)

private val DarkMonoColors = MonoColors(
    canvas = Color(0xFF000000),
    card = Color(0xFF1C1C1E),
    elevated = Color(0xFF2C2C2E),
    inkPrimary = Color(0xFFFFFFFF),
    inkSecondary = Color(0xFF8E8E93),
    separator = Color(0xFF38383A),
    creditAccent = Color(0xFF30D158),
    otpAccent = Color(0xFF0A84FF),
    otpWarning = Color(0xFFFF9F0A),
    dangerAccent = Color(0xFFFF453A)
)

val LocalMonoColors = staticCompositionLocalOf { LightMonoColors }

val MonoTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun LocalTallyTheme(
    appearance: AppearanceMode,
    content: @Composable () -> Unit
) {
    val isDark = when (appearance) {
        AppearanceMode.SYSTEM -> isSystemInDarkTheme()
        AppearanceMode.LIGHT -> false
        AppearanceMode.DARK -> true
    }
    val mono = if (isDark) DarkMonoColors else LightMonoColors
    val m3 = if (isDark) {
        darkColorScheme(
            primary = mono.inkPrimary,
            onPrimary = mono.canvas,
            background = mono.canvas,
            onBackground = mono.inkPrimary,
            surface = mono.card,
            onSurface = mono.inkPrimary,
            surfaceVariant = mono.elevated,
            onSurfaceVariant = mono.inkSecondary,
            outline = mono.separator,
            error = mono.dangerAccent
        )
    } else {
        lightColorScheme(
            primary = mono.inkPrimary,
            onPrimary = mono.card,
            background = mono.canvas,
            onBackground = mono.inkPrimary,
            surface = mono.card,
            onSurface = mono.inkPrimary,
            surfaceVariant = mono.elevated,
            onSurfaceVariant = mono.inkSecondary,
            outline = mono.separator,
            error = mono.dangerAccent
        )
    }

    CompositionLocalProvider(LocalMonoColors provides mono) {
        MaterialTheme(
            colorScheme = m3,
            typography = MonoTypography,
            content = content
        )
    }
}
