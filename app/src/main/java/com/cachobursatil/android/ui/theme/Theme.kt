package com.cachobursatil.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val BgCanvas = Color(0xFF0D1117)
val BgSurface = Color(0xFF161B22)
val BgSurfaceElevated = Color(0xFF21262D)
val BorderSubtle = Color(0xFF30363D)

val TextPrimary = Color(0xFFF0F6FC)
val TextSecondary = Color(0xFF8B949E)

val EmeraldGain = Color(0xFF10B981)
val AmberWarn = Color(0xFFF59E0B)
val CrimsonLoss = Color(0xFFEF4444)
val CyanAccent = Color(0xFF38BDF8)

val TabularNumberStyle = TextStyle(
    fontFeatureSettings = "tnum"
)

private val DarkFintechColors = darkColorScheme(
    primary = EmeraldGain,
    onPrimary = Color(0xFF041C14),
    secondary = CyanAccent,
    onSecondary = Color(0xFF041724),
    tertiary = AmberWarn,
    onTertiary = Color(0xFF1F1400),
    error = CrimsonLoss,
    onError = Color.White,
    background = BgCanvas,
    onBackground = TextPrimary,
    surface = BgSurface,
    onSurface = TextPrimary,
    surfaceVariant = BgSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle
)

private val CachoTypography = Typography(
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, color = TextPrimary),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, color = TextSecondary),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TextPrimary),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TextSecondary)
)

@Composable
fun CachoBursatilTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkFintechColors,
        typography = CachoTypography,
        content = content
    )
}
