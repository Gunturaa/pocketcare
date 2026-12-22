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
import com.gunturaa.pocketcare.data.AppLanguage
import com.gunturaa.pocketcare.data.AppThemePreset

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
    val heroStart: Color,
    val heroEnd: Color,
    val glowTop: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val successBg: Color,
    val warningBg: Color,
    val dangerBg: Color,
    val isDark: Boolean
)

val EditorialLightColors = PocketColors(
    bg = Color(0xFFF7F5F0),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEFECE5),
    border = Color(0xFFE8E4DC),
    invertedSurface = Color(0xFF0C0C0E),
    onInvertedPrimary = Color(0xFFFFFFFF),
    onInvertedSecondary = Color(0xFFA09FA6),
    textPrimary = Color(0xFF111113),
    textSecondary = Color(0xFF6B6964),
    accent = Color(0xFF0E0E10),
    onAccent = Color(0xFFFFFFFF),
    heroStart = Color(0xFF0C0C0E),
    heroEnd = Color(0xFF18181C),
    glowTop = Color(0x00000000),
    success = Color(0xFF166534),
    warning = Color(0xFF92400E),
    danger = Color(0xFFB91C1C),
    successBg = Color(0xFFDCFCE7),
    warningBg = Color(0xFFFEF3C7),
    dangerBg = Color(0xFFFEE2E2),
    isDark = false
)

val EditorialDarkColors = PocketColors(
    bg = Color(0xFF08080A),
    surface = Color(0xFF131317),
    surfaceVariant = Color(0xFF1D1D23),
    border = Color(0xFF27272F),
    invertedSurface = Color(0xFFF5F3EE),
    onInvertedPrimary = Color(0xFF111113),
    onInvertedSecondary = Color(0xFF5C5A55),
    textPrimary = Color(0xFFF7F6F2),
    textSecondary = Color(0xFF9A9AA2),
    accent = Color(0xFFF7F6F2),
    onAccent = Color(0xFF0C0C0E),
    heroStart = Color(0xFF141418),
    heroEnd = Color(0xFF1D1D23),
    glowTop = Color(0x00000000),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFF87171),
    successBg = Color(0xFF132F20),
    warningBg = Color(0xFF33260D),
    dangerBg = Color(0xFF351618),
    isDark = true
)

private val VioletLightColors = EditorialLightColors.copy(
    bg = Color(0xFFF5F3FF),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEDE9FE),
    border = Color(0xFFDDD6FE),
    invertedSurface = Color(0xFF24124D),
    onInvertedPrimary = Color(0xFFF9F7FF),
    onInvertedSecondary = Color(0xFFD2C7F2),
    textPrimary = Color(0xFF1A1230),
    textSecondary = Color(0xFF574B7A),
    accent = Color(0xFF6D28D9),
    onAccent = Color(0xFFFFFFFF),
    heroStart = Color(0xFF5B21B6),
    heroEnd = Color(0xFF7C3AED),
    glowTop = Color(0xFFD8B4FE)
)

private val VioletDarkColors = EditorialDarkColors.copy(
    bg = Color(0xFF0B0816),
    surface = Color(0xFF161129),
    surfaceVariant = Color(0xFF221A3D),
    border = Color(0xFF322759),
    invertedSurface = Color(0xFF2D1666),
    onInvertedPrimary = Color(0xFFFFFFFF),
    onInvertedSecondary = Color(0xFFDDD6FE),
    textPrimary = Color(0xFFF7F5FF),
    textSecondary = Color(0xFFB8AEDB),
    accent = Color(0xFF7C3AED),
    onAccent = Color(0xFFFFFFFF),
    heroStart = Color(0xFF4C1D95),
    heroEnd = Color(0xFF7C3AED),
    glowTop = Color(0xFF4C1D95)
)

private val MatchaLightColors = EditorialLightColors.copy(
    bg = Color(0xFFF5F8F4),
    surfaceVariant = Color(0xFFE9F0E8),
    border = Color(0xFFD5E2D4),
    invertedSurface = Color(0xFF163326),
    onInvertedPrimary = Color(0xFFF4FBF6),
    onInvertedSecondary = Color(0xFFB7D4C0),
    textPrimary = Color(0xFF132218),
    textSecondary = Color(0xFF445B4B),
    accent = Color(0xFF1B4332),
    onAccent = Color(0xFFFFFFFF),
    heroStart = Color(0xFF14532D),
    heroEnd = Color(0xFF166534),
    glowTop = Color(0xFFBBF7D0)
)

private val MatchaDarkColors = EditorialDarkColors.copy(
    bg = Color(0xFF0A100C),
    surface = Color(0xFF141E17),
    surfaceVariant = Color(0xFF1E2D23),
    border = Color(0xFF2B3F31),
    invertedSurface = Color(0xFF143322),
    onInvertedPrimary = Color(0xFFECFDF3),
    onInvertedSecondary = Color(0xFFB7E4C7),
    textPrimary = Color(0xFFECFDF3),
    textSecondary = Color(0xFF9BB5A3),
    accent = Color(0xFF86EFAC),
    onAccent = Color(0xFF0A1A10),
    heroStart = Color(0xFF14532D),
    heroEnd = Color(0xFF15803D),
    glowTop = Color(0xFF14532D)
)

private val SamudraLightColors = EditorialLightColors.copy(
    bg = Color(0xFFF3F7FC),
    surfaceVariant = Color(0xFFE6EEF8),
    border = Color(0xFFD0DEEE),
    invertedSurface = Color(0xFF102447),
    onInvertedPrimary = Color(0xFFF3F8FF),
    onInvertedSecondary = Color(0xFFB3C7E6),
    textPrimary = Color(0xFF0F1B2D),
    textSecondary = Color(0xFF475970),
    accent = Color(0xFF1D4ED8),
    onAccent = Color(0xFFFFFFFF),
    heroStart = Color(0xFF1E3A8A),
    heroEnd = Color(0xFF1D4ED8),
    glowTop = Color(0xFFBFDBFE)
)

private val SamudraDarkColors = EditorialDarkColors.copy(
    bg = Color(0xFF080D16),
    surface = Color(0xFF121B2B),
    surfaceVariant = Color(0xFF1C2940),
    border = Color(0xFF2A3B59),
    invertedSurface = Color(0xFF172B54),
    onInvertedPrimary = Color(0xFFEFF6FF),
    onInvertedSecondary = Color(0xFFBFDBFE),
    textPrimary = Color(0xFFEFF6FF),
    textSecondary = Color(0xFF9AB0CE),
    accent = Color(0xFF93C5FD),
    onAccent = Color(0xFF0B182E),
    heroStart = Color(0xFF1E3A8A),
    heroEnd = Color(0xFF2563EB),
    glowTop = Color(0xFF1E3A8A)
)

private val SenjaLightColors = EditorialLightColors.copy(
    bg = Color(0xFFFBF7F4),
    surfaceVariant = Color(0xFFF2E8E2),
    border = Color(0xFFE4D5CC),
    invertedSurface = Color(0xFF2C1810),
    onInvertedPrimary = Color(0xFFFFF7F2),
    onInvertedSecondary = Color(0xFFD9BEB2),
    textPrimary = Color(0xFF241612),
    textSecondary = Color(0xFF634B43),
    accent = Color(0xFF9A3412),
    onAccent = Color(0xFFFFFFFF),
    heroStart = Color(0xFF7C2D12),
    heroEnd = Color(0xFF9A3412),
    glowTop = Color(0xFFFED7AA)
)

private val SenjaDarkColors = EditorialDarkColors.copy(
    bg = Color(0xFF120C0A),
    surface = Color(0xFF1E1512),
    surfaceVariant = Color(0xFF2C201C),
    border = Color(0xFF3E2E28),
    invertedSurface = Color(0xFF431C10),
    onInvertedPrimary = Color(0xFFFFF7F2),
    onInvertedSecondary = Color(0xFFFED7AA),
    textPrimary = Color(0xFFFFF7F2),
    textSecondary = Color(0xFFC4AAA0),
    accent = Color(0xFFFDBA74),
    onAccent = Color(0xFF24120A),
    heroStart = Color(0xFF7C2D12),
    heroEnd = Color(0xFFC2410C),
    glowTop = Color(0xFF7C2D12)
)

fun resolvePocketColors(preset: AppThemePreset, darkTheme: Boolean): PocketColors {
    return when (preset) {
        AppThemePreset.VIOLET -> if (darkTheme) VioletDarkColors else VioletLightColors
        AppThemePreset.MONOKROM -> if (darkTheme) EditorialDarkColors else EditorialLightColors
        AppThemePreset.MATCHA -> if (darkTheme) MatchaDarkColors else MatchaLightColors
        AppThemePreset.SAMUDRA -> if (darkTheme) SamudraDarkColors else SamudraLightColors
        AppThemePreset.SENJA -> if (darkTheme) SenjaDarkColors else SenjaLightColors
    }
}

val LocalPocketColors = staticCompositionLocalOf { EditorialLightColors }

private val PocketTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-1.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.7).sp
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
    themePreset: AppThemePreset = AppThemePreset.VIOLET,
    appLanguage: AppLanguage = AppLanguage.ID,
    content: @Composable () -> Unit
) {
    val palette = resolvePocketColors(themePreset, darkTheme)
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
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = palette.bg.toArgb()
                window.navigationBarColor = palette.bg.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalPocketColors provides palette,
        LocalAppLang provides appLanguage
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = PocketTypography,
            content = content
        )
    }
}
