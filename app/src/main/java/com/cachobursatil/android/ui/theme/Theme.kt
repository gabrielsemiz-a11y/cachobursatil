package com.cachobursatil.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ObsidianBg = Color(0xFF0D1117)
val SlateCard = Color(0xFF161B22)
val SlateSurface = Color(0xFF21262D)
val HairlineBorder = Color(0xFF30363D)
val TextPrimary = Color(0xFFF0F6FC)
val TextSecondary = Color(0xFF8B949E)
val EmeraldPositive = Color(0xFF10B981)
val AmberAlert = Color(0xFFF59E0B)
val CoralNegative = Color(0xFFEF4444)

private val CachoDarkScheme = darkColorScheme(
    primary = EmeraldPositive,
    onPrimary = Color(0xFF042117),
    secondary = AmberAlert,
    onSecondary = Color(0xFF241600),
    error = CoralNegative,
    onError = Color.White,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SlateCard,
    onSurface = TextPrimary,
    surfaceVariant = SlateSurface,
    onSurfaceVariant = TextSecondary,
    outline = HairlineBorder
)

val TabularNumberStyle = TextStyle(
    fontFeatureSettings = "tnum"
)

private val CachoTypography = Typography(
    headlineSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        color = TextPrimary
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = TextPrimary
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = TextPrimary
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = TextSecondary
    )
)

@Composable
fun CachoBursatilTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CachoDarkScheme,
        typography = CachoTypography,
        content = content
    )
}
