package com.golda.veniceseedream.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Palet mengikuti BananaGen: emas lembut di atas gelap kebiruan.
val VeniceGold = Color(0xFFFFD54F)
val OnVeniceGold = Color(0xFF1F1600)
val VeniceGoldContainer = Color(0xFF3A2F0D)
val OnVeniceGoldContainer = Color(0xFFFFE68A)
val ActiveGreen = Color(0xFF4ADE80)

val DarkBackground = Color(0xFF111318)
val DarkSurface = Color(0xFF191C24)
val DarkSurfaceVariant = Color(0xFF232834)
val TextPrimary = Color(0xFFF2F4F8)
val TextMuted = Color(0xFFA0A8B8)
val OutlineDark = Color(0xFF343B4C)
val ErrorRed = Color(0xFFFF6B6B)

private val VeniceShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

private val VeniceColorScheme = darkColorScheme(
    primary = VeniceGold,
    onPrimary = OnVeniceGold,
    primaryContainer = VeniceGoldContainer,
    onPrimaryContainer = OnVeniceGoldContainer,
    secondary = VeniceGold,
    onSecondary = OnVeniceGold,
    secondaryContainer = VeniceGoldContainer,
    onSecondaryContainer = OnVeniceGoldContainer,
    background = DarkBackground,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextMuted,
    outline = OutlineDark,
    error = ErrorRed
)

@Composable
fun VeniceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VeniceColorScheme,
        shapes = VeniceShapes,
        content = content
    )
}
