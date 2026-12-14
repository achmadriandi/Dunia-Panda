package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = BambooGreen,
    onPrimary = Color.White,
    primaryContainer = BambooLight,
    onPrimaryContainer = BambooDark,
    secondary = HoneyGold,
    onSecondary = Color.White,
    secondaryContainer = HoneyWarm,
    onSecondaryContainer = Color(0xFF6B3E00),
    tertiary = BerryCoral,
    onTertiary = Color.White,
    tertiaryContainer = BerrySoft,
    onTertiaryContainer = Color(0xFF7D1138),
    background = CreamBackground,
    onBackground = InkDark,
    surface = CreamSurface,
    onSurface = InkDark,
    surfaceVariant = SoftMintSurface,
    onSurfaceVariant = InkMuted,
    outline = OutlineSoft
)

private val DarkColorScheme = darkColorScheme(
    primary = BambooNight,
    onPrimary = Color(0xFF063914),
    primaryContainer = Color(0xFF145224),
    onPrimaryContainer = BambooLight,
    secondary = HoneyNight,
    onSecondary = Color(0xFF472A00),
    secondaryContainer = Color(0xFF633E00),
    onSecondaryContainer = HoneyWarm,
    tertiary = BerryNight,
    onTertiary = Color(0xFF5C0A29),
    tertiaryContainer = Color(0xFF78153B),
    onTertiaryContainer = BerrySoft,
    background = DarkCanvas,
    onBackground = Color(0xFFEAF4EC),
    surface = DarkSurface,
    onSurface = Color(0xFFEAF4EC),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB8C9BB),
    outline = Color(0xFF3E5242)
)

@Composable
fun DuniaPandaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DuniaPandaTypography,
        shapes = DuniaPandaShapes,
        content = content
    )
}
