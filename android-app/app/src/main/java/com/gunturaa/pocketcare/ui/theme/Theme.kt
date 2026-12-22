package com.gunturaa.pocketcare.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

data class PocketColors(
    val bg: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val border: Color,
    val shadow: Color,
    val heroBg: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentText: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val successBg: Color,
    val warningBg: Color,
    val dangerBg: Color,
    val inkOnStamp: Color,
    val isDark: Boolean
)

val BrutalLightColors = PocketColors(
    bg = Color(0xFFFAF6ED),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEFE7D3),
    border = Color(0xFF111111),
    shadow = Color(0xFF111111),
    heroBg = Color(0xFFFFF4CC),
    textPrimary = Color(0xFF111111),
    textSecondary = Color(0xFF3F3D38),
    accent = Color(0xFFFFD23F),
    onAccent = Color(0xFF111111),
    accentText = Color(0xFF1446A0),
    success = Color(0xFF0E5A2F),
    warning = Color(0xFF7A4B00),
    danger = Color(0xFFB01E26),
    successBg = Color(0xFF7BF1A8),
    warningBg = Color(0xFFFFD23F),
    dangerBg = Color(0xFFFF6B6B),
    inkOnStamp = Color(0xFF111111),
    isDark = false
)

val BrutalDarkColors = PocketColors(
    bg = Color(0xFF141417),
    surface = Color(0xFF1F1F24),
    surfaceVariant = Color(0xFF2B2B32),
    border = Color(0xFFF5F2EB),
    shadow = Color(0xFF000000),
    heroBg = Color(0xFF25242B),
    textPrimary = Color(0xFFF5F2EB),
    textSecondary = Color(0xFFC4C0B6),
    accent = Color(0xFFFFD23F),
    onAccent = Color(0xFF111111),
    accentText = Color(0xFFFFD23F),
    success = Color(0xFF7BF1A8),
    warning = Color(0xFFFFD23F),
    danger = Color(0xFFFF7A7A),
    successBg = Color(0xFF7BF1A8),
    warningBg = Color(0xFFFFD23F),
    dangerBg = Color(0xFFFF6B6B),
    inkOnStamp = Color(0xFF111111),
    isDark = true
)

val LocalPocketColors = staticCompositionLocalOf { BrutalLightColors }

private val PocketTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun PocketCareTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) BrutalDarkColors else BrutalLightColors
    val materialColors = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.bg,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.danger
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.bg,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.danger
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = palette.bg.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = palette.surface.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalPocketColors provides palette) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = PocketTypography,
            content = content
        )
    }
}
