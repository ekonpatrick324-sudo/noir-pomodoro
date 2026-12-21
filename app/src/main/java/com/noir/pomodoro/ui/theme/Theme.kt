package com.noir.pomodoro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object NoirColors {
    val PureBlack = Color(0xFF000000)

    // Frosted glass surface stops
    val GlassFillTop = Color(0x1CFFFFFF)      // ~11% white
    val GlassFillBottom = Color(0x08FFFFFF)   // ~3% white
    val GlassFillSubtle = Color(0x10FFFFFF)   // ~6% white
    val GlassFillElevated = Color(0x24FFFFFF) // ~14% white

    // Specular rim borders
    val GlassBorderTop = Color(0x38FFFFFF)    // ~22% white
    val GlassBorderBottom = Color(0x0DFFFFFF) // ~5% white
    val GlassBorderSubtle = Color(0x1AFFFFFF) // ~10% white

    // Typography hierarchy
    val TextPrimary = Color(0xFFF5F7FA)
    val TextSecondary = Color(0x9EFFFFFF)     // ~62% white
    val TextMuted = Color(0x5EFFFFFF)         // ~37% white

    // Calm monochrome + delicate phase tints
    val WorkAccent = Color(0xFFEAF0FF)        // Crisp moonlight ice
    val WorkGlow = Color(0xFF6B84C9)          // Subtle deep indigo ambient glow
    val WorkGlowSecondary = Color(0xFF3E4B73)

    val BreakAccent = Color(0xFFD5F5EA)       // Soft frosted sage-mint
    val BreakGlow = Color(0xFF42917B)         // Subtle muted emerald ambient glow
    val BreakGlowSecondary = Color(0xFF284F46)

    val RingTrack = Color(0x1CFFFFFF)
    val DangerMuted = Color(0xFFE58A8A)
}

private val NoirColorScheme = darkColorScheme(
    primary = NoirColors.TextPrimary,
    onPrimary = NoirColors.PureBlack,
    secondary = NoirColors.WorkAccent,
    onSecondary = NoirColors.PureBlack,
    background = NoirColors.PureBlack,
    onBackground = NoirColors.TextPrimary,
    surface = Color(0xFF0D0D0F),
    onSurface = NoirColors.TextPrimary,
    surfaceVariant = Color(0xFF16161A),
    onSurfaceVariant = NoirColors.TextSecondary,
    outline = NoirColors.GlassBorderTop,
    outlineVariant = NoirColors.GlassBorderBottom
)

private val NoirTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 68.sp,
        lineHeight = 72.sp,
        letterSpacing = (-2.0).sp,
        color = NoirColors.TextPrimary
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-1.0).sp,
        color = NoirColors.TextPrimary
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
        color = NoirColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        color = NoirColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = NoirColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.6.sp,
        color = NoirColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
        color = NoirColors.TextMuted
    )
)

@Composable
fun NoirPomodoroTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NoirColorScheme,
        typography = NoirTypography,
        content = content
    )
}
