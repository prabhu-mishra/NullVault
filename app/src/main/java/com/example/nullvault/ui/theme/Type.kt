package com.example.nullvault.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.nullvault.R

/** Inter (SIL Open Font License, see licenses/Inter-OFL.txt). Monospace is only for codes and secrets. */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

private fun style(weight: FontWeight, size: TextUnit, line: TextUnit, spacing: TextUnit = 0.sp) =
    TextStyle(fontFamily = Inter, fontWeight = weight, fontSize = size, lineHeight = line, letterSpacing = spacing)

// Every role is set, so no text falls back to the device font.
val Typography = Typography(
    displayLarge = style(FontWeight.Bold, 48.sp, 54.sp, (-1.2).sp),
    displayMedium = style(FontWeight.Bold, 38.sp, 44.sp, (-.8).sp),
    displaySmall = style(FontWeight.Bold, 32.sp, 38.sp, (-.6).sp),
    headlineLarge = style(FontWeight.Bold, 28.sp, 34.sp, (-.5).sp),
    headlineMedium = style(FontWeight.Bold, 24.sp, 30.sp, (-.3).sp),
    headlineSmall = style(FontWeight.Bold, 22.sp, 28.sp, (-.2).sp),
    titleLarge = style(FontWeight.SemiBold, 20.sp, 26.sp),
    titleMedium = style(FontWeight.SemiBold, 16.sp, 22.sp),
    titleSmall = style(FontWeight.SemiBold, 14.sp, 20.sp),
    bodyLarge = style(FontWeight.Normal, 16.sp, 23.sp),
    bodyMedium = style(FontWeight.Normal, 14.sp, 20.sp),
    bodySmall = style(FontWeight.Normal, 13.sp, 18.sp),
    labelLarge = style(FontWeight.SemiBold, 14.sp, 20.sp),
    labelMedium = style(FontWeight.Medium, 12.sp, 16.sp),
    labelSmall = style(FontWeight.Medium, 11.sp, 15.sp)
)
