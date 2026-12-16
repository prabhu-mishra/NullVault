package com.example.nullvault.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * The app's accent. [onDark] is used on the dark theme with dark text on top; [onLight] on the
 * light theme with white text on top. AccentColorTest checks that every pair stays readable.
 */
enum class AccentColor(val label: String, val onDark: Color, val onLight: Color) {
    // One shade above the logo red, which falls just short of 4.5:1 on dark cards.
    Red("Red", Color(0xFFE64F54), VaultRedInk),
    Orange("Orange", Color(0xFFFF8A3D), Color(0xFFA84300)),
    Amber("Amber", Color(0xFFFFC53D), Color(0xFF7A5600)),
    Green("Green", Color(0xFF3DD68C), Color(0xFF18794E)),
    Teal("Teal", Color(0xFF2CC5B0), Color(0xFF0B7468)),
    Cyan("Cyan", Color(0xFF22B8CF), Color(0xFF0B7285)),
    Blue("Blue", Color(0xFF6A97F7), Color(0xFF2456C9)),
    Violet("Violet", Color(0xFFA48AF9), Color(0xFF6D3FD6)),
    Pink("Pink", Color(0xFFF06595), Color(0xFFB8285F)),
    Mono("Black and white", Color(0xFFE6E6E8), Color(0xFF17181A));

    companion object {
        fun fromName(name: String?): AccentColor = entries.firstOrNull { it.name == name } ?: Red
    }
}
