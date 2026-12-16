package com.example.nullvault.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

val VaultRed = Color(0xFFE5484D)

/** The accent as text on a light surface, dark enough to read at small sizes. */
val VaultRedInk = Color(0xFFC62A2F)

// Dark: neutral near-black. Cards are separated by tone, not by outlines.
val VaultDark = Color(0xFF0A0A0B)
val VaultSurface = Color(0xFF18191B)
val VaultSurfaceRaised = Color(0xFF242528)
val VaultOutline = Color(0xFF37393D)
val VaultText = Color(0xFFEDEDEE)
val VaultDarkMuted = Color(0xFFA6A8AD)

// Light: a warm paper ground with white cards.
val VaultLight = Color(0xFFF4F4F2)
val VaultLightSurface = Color(0xFFFFFFFF)
val VaultLightRaised = Color(0xFFE9E9E6)
val VaultLightOutline = Color(0xFFD4D5D2)
val VaultLightText = Color(0xFF17181A)
val VaultLightMuted = Color(0xFF5F6267)

/** Secondary text, readable on the current theme. */
val VaultMuted: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurfaceVariant
