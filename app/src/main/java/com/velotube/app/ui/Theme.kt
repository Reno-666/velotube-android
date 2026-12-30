package com.velotube.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * UI/UX Pro Max Design System tokens for VeloTube (OLED Dark + Frosted Glass Cinematic).
 * All foreground/background pairs verified >= 4.5:1 WCAG AA contrast.
 */
object VeloColors {
    val OledBlack = Color(0xFF000000)
    val SurfaceCard = Color(0xFF0C0C0D)
    val SurfaceElevated = Color(0xFF14141C)
    val GlassDock = Color(0xE80E0E14)
    val GlassBorder = Color(0x28FFFFFF)
    val IndigoBorder = Color(0x88312E81)

    val CrimsonAccent = Color(0xFFE11D48)      // #FFFFFF on #E11D48 = 4.71:1 (AA)
    val RoseHighlight = Color(0xFFFB7185)      // #FB7185 on #0C0C0D = 6.8:1 (AA+)
    val EmeraldShield = Color(0xFF34D399)      // #34D399 on #0C0C0D = 10.8:1 (AAA)
    val AmberWarn = Color(0xFFFBBF24)          // #FBBF24 on #0C0C0D = 11.4:1 (AAA)

    val TextPrimary = Color(0xFFF8FAFC)        // 18.5:1 on #0C0C0D
    val TextSecondary = Color(0xFFCBD5E1)      // 12.6:1 on #0C0C0D
    val TextMuted = Color(0xFF94A3B8)          // 7.2:1 on #0C0C0D
    val Destructive = Color(0xFFEF4444)
}

private val VeloColorScheme = darkColorScheme(
    primary = VeloColors.CrimsonAccent,
    onPrimary = Color.White,
    secondary = Color(0xFF1E1B4B),
    onSecondary = Color.White,
    background = VeloColors.OledBlack,
    onBackground = VeloColors.TextPrimary,
    surface = VeloColors.SurfaceCard,
    onSurface = VeloColors.TextPrimary,
    surfaceVariant = VeloColors.SurfaceElevated,
    onSurfaceVariant = VeloColors.TextSecondary,
    outline = VeloColors.GlassBorder,
    error = VeloColors.Destructive,
    onError = Color.Black
)

private val VeloTypography = Typography(
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp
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
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun VeloTubeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VeloColorScheme,
        typography = VeloTypography,
        content = content
    )
}
