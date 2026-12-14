package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = SunburstGold,
    onPrimary = MidnightNavy,
    primaryContainer = NightHighlight,
    onPrimaryContainer = SunburstGold,
    secondary = TropicalTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF0A3A3A),
    onSecondaryContainer = Color(0xFF7CE8D8),
    tertiary = KatipunanCrimson,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF4C1414),
    onTertiaryContainer = Color(0xFFFFB4AB),
    background = NightSurface,
    onBackground = SampaguitaCream,
    surface = NightCard,
    onSurface = SampaguitaCream,
    surfaceVariant = NightHighlight,
    onSurfaceVariant = Color(0xFFBFC7D5),
    outline = Color(0xFF394B6A)
)

private val LightColorScheme = lightColorScheme(
    primary = MidnightNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE6A7),
    onPrimaryContainer = MidnightNavy,
    secondary = KatipunanCrimson,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDAD6),
    onSecondaryContainer = Color(0xFF690005),
    tertiary = TropicalTeal,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD2F5EE),
    onTertiaryContainer = Color(0xFF003730),
    background = SampaguitaCream,
    onBackground = CharcoalInk,
    surface = Color.White,
    onSurface = CharcoalInk,
    surfaceVariant = SoftParchment,
    onSurfaceVariant = MutedSlate,
    outline = Color(0xFFD9CDB8)
)

val BayaniShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BayaniDashTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = BayaniTypography,
        shapes = BayaniShapes,
        content = content
    )
}
