package com.example.nullvault.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Container tones are named one by one: Material's defaults are violet-tinted, which showed in
// dialogs and menus next to the neutral cards.
internal val VaultDarkColors: ColorScheme = darkColorScheme(
    primary = VaultRed,
    onPrimary = VaultDark,
    primaryContainer = Color(0xFF3B1719),
    onPrimaryContainer = Color(0xFFFFB3B5),
    secondary = VaultDarkMuted,
    onSecondary = VaultDark,
    secondaryContainer = Color(0xFF3B1719),
    onSecondaryContainer = Color(0xFFFFB3B5),
    tertiary = VaultText,
    background = VaultDark,
    onBackground = VaultText,
    surface = VaultSurface,
    onSurface = VaultText,
    surfaceVariant = VaultSurfaceRaised,
    onSurfaceVariant = VaultDarkMuted,
    surfaceContainerLowest = VaultDark,
    surfaceContainerLow = Color(0xFF121314),
    surfaceContainer = Color(0xFF1D1E20),
    surfaceContainerHigh = Color(0xFF1D1E20),
    surfaceContainerHighest = VaultSurfaceRaised,
    outline = VaultOutline,
    outlineVariant = Color(0xFF2A2B2E),
    error = Color(0xFFFF6B6F)
)

internal val VaultLightColors: ColorScheme = lightColorScheme(
    primary = VaultRedInk,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFCE4E4),
    onPrimaryContainer = Color(0xFF8E1B20),
    secondary = VaultLightMuted,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFCE4E4),
    onSecondaryContainer = Color(0xFF8E1B20),
    tertiary = VaultLightText,
    background = VaultLight,
    onBackground = VaultLightText,
    surface = VaultLightSurface,
    onSurface = VaultLightText,
    surfaceVariant = VaultLightRaised,
    onSurfaceVariant = VaultLightMuted,
    surfaceContainerLowest = VaultLightSurface,
    surfaceContainerLow = Color(0xFFFAFAF8),
    surfaceContainer = VaultLightSurface,
    surfaceContainerHigh = VaultLightSurface,
    surfaceContainerHighest = VaultLightRaised,
    outline = VaultLightOutline,
    outlineVariant = VaultLightRaised,
    error = Color(0xFFB3261E)
)
