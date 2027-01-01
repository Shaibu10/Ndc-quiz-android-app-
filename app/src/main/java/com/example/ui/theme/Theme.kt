package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R

val OutfitFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold),
    Font(R.font.outfit, FontWeight.ExtraBold)
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        letterSpacing = 0.2.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        letterSpacing = 0.5.sp
    )
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Immutable
data class AppExtraColors(
    val isDark: Boolean,
    val brandGreen: Color,
    val brandRed: Color,
    val brandGold: Color,
    val onGold: Color,
    val mutedText: Color,
    val subtleText: Color,
    val heroGlowPrimary: Color,
    val heroGlowAccent: Color
)

private val LightExtraColors = AppExtraColors(
    isDark = false,
    brandGreen = Color(0xFF007A33),        // Rich Civic Emerald
    brandRed = Color(0xFFC81E28),          // Crisp NDC Crimson
    brandGold = Color(0xFFB57C00),         // High-contrast Heritage Gold for light surfaces
    onGold = Color.White,
    mutedText = Color(0xFF475569),         // Slate 600 — readable on white & alabaster
    subtleText = Color(0xFF64748B),        // Slate 500
    heroGlowPrimary = Color(0xFF008F3C).copy(alpha = 0.08f),
    heroGlowAccent = Color(0xFFF5C518).copy(alpha = 0.12f)
)

private val DarkExtraColors = AppExtraColors(
    isDark = true,
    brandGreen = Color(0xFF10B956),        // Luminous Emerald for dark surfaces
    brandRed = Color(0xFFEF4444),          // Bright NDC Crimson
    brandGold = Color(0xFFF5C518),         // Victory Gold
    onGold = Color(0xFF1A1400),
    mutedText = Color(0xFF94A3B8),         // Slate 400
    subtleText = Color(0xFFCBD5E1),        // Slate 300
    heroGlowPrimary = Color(0xFF00A847).copy(alpha = 0.20f),
    heroGlowAccent = Color(0xFFF5C518).copy(alpha = 0.11f)
)

val LocalAppExtraColors = staticCompositionLocalOf { LightExtraColors }

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF10B956),         // Vibrant Luminous Emerald
    onPrimary = Color.White,
    primaryContainer = Color(0xFF09361E),
    onPrimaryContainer = Color(0xFFA7F3C4),
    secondary = Color(0xFFEF4444),       // Crisp NDC Crimson
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF3E1216),
    onSecondaryContainer = Color(0xFFFECACA),
    tertiary = Color(0xFFF5C518),        // Victory Gold
    onTertiary = Color(0xFF1A1400),
    tertiaryContainer = Color(0xFF382C00),
    onTertiaryContainer = Color(0xFFFDE68A),
    background = Color(0xFF09101D),      // Deep Midnight Navy
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF121C2E),         // Elevated Slate Card
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1B2942),  // Elevated Input / Chip Surface
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF060B14),
    surfaceContainerLow = Color(0xFF0E1626),
    surfaceContainer = Color(0xFF121C2E),
    surfaceContainerHigh = Color(0xFF18243A),
    surfaceContainerHighest = Color(0xFF21314D),
    outline = Color(0xFF2B3E5E),
    outlineVariant = Color(0xFF1D2B44),
    error = Color(0xFFEF4444),
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF007A33),         // Rich Civic NDC Emerald
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F5E1),
    onPrimaryContainer = Color(0xFF003314),
    secondary = Color(0xFFC81E28),       // Bold NDC Crimson
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFDE2E4),
    onSecondaryContainer = Color(0xFF5C0A10),
    tertiary = Color(0xFFB57C00),        // Heritage Gold (strong legibility on light)
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF4A3200),
    background = Color(0xFFF3F6F9),      // Crisp soft alabaster canvas
    onBackground = Color(0xFF0F172A),    // Deep Slate Ink
    surface = Color(0xFFFFFFFF),         // Pure elevated card surface
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE9EEF5),  // Soft input / pill surface
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE8EEF5),
    surfaceContainerHighest = Color(0xFFDCE4EE),
    outline = Color(0xFFD0DAE6),         // Crisp light border
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFC81E28),
    onError = Color.White
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalAppExtraColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
