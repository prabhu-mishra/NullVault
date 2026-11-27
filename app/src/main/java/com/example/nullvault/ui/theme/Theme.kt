package com.example.nullvault.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = VaultRed,
    secondary = VaultMuted,
    tertiary = VaultText,
    background = VaultDark,
    surface = VaultSurface,
    surfaceVariant = VaultSurfaceRaised,
    outline = VaultOutline,
    onBackground = VaultText,
    onSurface = VaultText,
    onPrimary = VaultDark
)

private val LightColorScheme = lightColorScheme(
    primary = VaultRed,
    secondary = VaultLightMuted,
    tertiary = VaultLightText,
    background = VaultLight,
    surface = VaultLightSurface,
    surfaceVariant = VaultLightRaised,
    outline = VaultLightOutline,
    onBackground = VaultLightText,
    onSurface = VaultLightText,
    onPrimary = androidx.compose.ui.graphics.Color.White
)

@Composable
fun NullVaultTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}
