package com.vinodsakala.firebaseagent.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Core Brand Palette: Royal Blue & Sunset Orange
val RoyalBlueDark = Color(0xFF071120)
val DeepNavySurface = Color(0xFF0F2038)
val ElevatedBlueCard = Color(0xFF162D4D)
val ElectricBluePrimary = Color(0xFF2563EB)
val SkyBlueAccent = Color(0xFF60A5FA)

val SunsetOrange = Color(0xFFFF6B00)
val VibrantOrangeLight = Color(0xFFFF914D)
val AmberGlow = Color(0xFFFFB703)

val LightCloudBackground = Color(0xFFF4F7FC)
val PureWhiteSurface = Color(0xFFFFFFFF)

val BrandHeroGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF1D4ED8), Color(0xFF2563EB), Color(0xFFFF6B00))
)

val OrangeFabGradient = Brush.radialGradient(
    colors = listOf(Color(0xFFFF8A3D), Color(0xFFFF6B00), Color(0xFFD94E00))
)

private val DarkColorScheme = darkColorScheme(
    primary = ElectricBluePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = SunsetOrange,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF4A1D00),
    onSecondaryContainer = Color(0xFFFFEDD5),
    tertiary = AmberGlow,
    background = RoyalBlueDark,
    onBackground = Color(0xFFF1F5F9),
    surface = DeepNavySurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = ElevatedBlueCard,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = SunsetOrange,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEDD5),
    onSecondaryContainer = Color(0xFF7C2D12),
    tertiary = Color(0xFF0284C7),
    background = LightCloudBackground,
    onBackground = Color(0xFF0F172A),
    surface = PureWhiteSurface,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

val AppTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 19.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 0.4.sp)
)

@Composable
fun NexusAITheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}