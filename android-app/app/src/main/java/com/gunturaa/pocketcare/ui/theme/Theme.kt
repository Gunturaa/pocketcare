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
    val invertedSurface: Color,
    val onInvertedPrimary: Color,
    val onInvertedSecondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val successBg: Color,
    val warningBg: Color,
    val dangerBg: Color,
    val isDark: Boolean
)

val EditorialLightColors = PocketColors(
    bg = Color(0xFFFAF9F6),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF0EFEA),
    border = Color(0xFFE4E2DC),
    invertedSurface = Color(0xFF111113),
    onInvertedPrimary = Color(0xFFFAF9F6),
    onInvertedSecondary = Color(0xFFB4B4BC),
    textPrimary = Color(0xFF111113),
    textSecondary = Color(0xFF5E5E66),
    accent = Color(0xFF111113),
    onAccent = Color(0xFFFFFFFF),
    success = Color(0xFF166534),
    warning = Color(0xFF92400E),
    danger = Color(0xFFB91C1C),
    successBg = Color(0xFFDCFCE7),
    warningBg = Color(0xFFFEF3C7),
    dangerBg = Color(0xFFFEE2E2),
    isDark = false
)

val EditorialDarkColors = PocketColors(
    bg = Color(0xFF09090B),
    surface = Color(0xFF161619),
    surfaceVariant = Color(0xFF232328),
    border = Color(0xFF2C2C33),
    invertedSurface = Color(0xFFF5F4F0),
    onInvertedPrimary = Color(0xFF111113),
    onInvertedSecondary = Color(0xFF52525B),
    textPrimary = Color(0xFFF5F4F0),
    textSecondary = Color(0xFFA1A1AA),
    accent = Color(0xFFF5F4F0),
    onAccent = Color(0xFF111113),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFF87171),
    successBg = Color(0xFF132F20),
    warningBg = Color(0xFF33260D),
    dangerBg = Color(0xFF351618),
    isDark = true
)

val LocalPocketColors = staticCompositionLocalOf { EditorialLightColors }

private val PocketTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.5).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    )
)

@Composable
fun PocketCareTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) EditorialDarkColors else EditorialLightColors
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
