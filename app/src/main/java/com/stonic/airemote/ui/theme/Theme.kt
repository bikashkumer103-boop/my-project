package com.stonic.airemote.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object StonicColors {
    val Background = Color(0xFF050C0E)
    val GridLine = Color(0xFF0E252A)
    val CardSurface = Color(0xCC0B1619)
    val InnerCardSurface = Color(0xFF132226)
    val CardBorder = Color(0xFF21383E)
    val CyanGlow = Color(0xFF2CE8F5)
    val CyanSoft = Color(0xFF1A8E99)
    val CoralRed = Color(0xFFE05A5A)
    val SilverSlate = Color(0xFFB0BEC5)
    val TextPrimary = Color(0xFFEBF7F8)
    val TextSecondary = Color(0xFF88A4A8)
    val OnlineGreen = Color(0xFF39E5B6)
    val OfflineAmber = Color(0xFFFFB74D)
}

private val DarkScheme = darkColorScheme(
    primary = StonicColors.CyanGlow,
    onPrimary = Color(0xFF041417),
    secondary = StonicColors.CoralRed,
    background = StonicColors.Background,
    surface = StonicColors.CardSurface,
    onBackground = StonicColors.TextPrimary,
    onSurface = StonicColors.TextPrimary
)

@Composable
fun StonicTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        content = content
    )
}
