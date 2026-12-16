package com.indiabuilds.atlas.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Saffron = Color(0xFFFF9F43)
val Emerald = Color(0xFF34D399)
val Indigo = Color(0xFF818CF8)

private val Dark = darkColorScheme(
    primary = Saffron, onPrimary = Color(0xFF1A1004),
    secondary = Indigo, onSecondary = Color(0xFF0B0F14),
    background = Color(0xFF07090D), onBackground = Color(0xFFF1F4F9),
    surface = Color(0xFF121823), onSurface = Color(0xFFF1F4F9),
    surfaceVariant = Color(0xFF1D2431), onSurfaceVariant = Color(0xFFA3AEBF),
    outline = Color(0xFF2D3646),
    secondaryContainer = Color(0xFF2A2417), onSecondaryContainer = Color(0xFFFFD9A8)
)
private val Light = lightColorScheme(
    primary = Color(0xFFD9730D), onPrimary = Color.White,
    secondary = Color(0xFF4F46E5), onSecondary = Color.White,
    background = Color(0xFFF3F4F9), onBackground = Color(0xFF0E1218),
    surface = Color.White, onSurface = Color(0xFF0E1218),
    surfaceVariant = Color(0xFFEBEDF4), onSurfaceVariant = Color(0xFF586274),
    outline = Color(0xFFDDE1EA),
    secondaryContainer = Color(0xFFFFE9CF), onSecondaryContainer = Color(0xFF3A2200)
)

private val AppTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 56.sp, lineHeight = 60.sp, letterSpacing = (-2).sp),
    displayMedium = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 44.sp, lineHeight = 48.sp, letterSpacing = (-1.5).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.8).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = (-0.2).sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.3.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 0.6.sp)
)

@Composable
fun isDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun AtlasTheme(dark: Boolean, content: @Composable () -> Unit) {
    val scheme = if (dark) Dark else Light
    MaterialTheme(colorScheme = scheme, typography = AppTypography) {
        // default text/icon colour for everything not inside a Material Surface
        CompositionLocalProvider(LocalContentColor provides scheme.onBackground, content = content)
    }
}
