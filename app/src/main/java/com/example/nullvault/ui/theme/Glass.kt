package com.example.nullvault.ui.theme

import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.border
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/*
 * The glass look: a still, softly colored backdrop with see-through cards on it. The backdrop is
 * already smooth, so nothing has to be blurred live; it costs no battery and works on every
 * Android version.
 */

/** A backdrop: the ground color and three glows, for each theme. Accent follows the accent color. */
enum class GlassStyle(
    val label: String,
    private val darkBase: Color, private val darkGlows: List<Color>,
    private val lightBase: Color, private val lightGlows: List<Color>
) {
    Accent("Accent", VaultDark, emptyList(), Color(0xFFF1F1F0), emptyList()),
    Ocean(
        "Ocean", Color(0xFF060B12), listOf(Color(0xFF0E3A52), Color(0xFF15295C), Color(0xFF0B3D40)),
        Color(0xFFEAF1F6), listOf(Color(0xFFBFE0F0), Color(0xFFC9D5F7), Color(0xFFC4EBE8))
    ),
    Forest(
        "Forest", Color(0xFF070D09), listOf(Color(0xFF17402A), Color(0xFF33401A), Color(0xFF0E3A38)),
        Color(0xFFEDF3EC), listOf(Color(0xFFC6E6CC), Color(0xFFE1E9BD), Color(0xFFC2E6DF))
    ),
    Dusk(
        "Dusk", Color(0xFF0C0813), listOf(Color(0xFF3B2160), Color(0xFF54203F), Color(0xFF1F2A66)),
        Color(0xFFF3EFF7), listOf(Color(0xFFDCCDF5), Color(0xFFF5CFDF), Color(0xFFCFD6F8))
    ),
    Ember(
        "Ember", Color(0xFF100907), listOf(Color(0xFF562419), Color(0xFF4F3511), Color(0xFF4A1830)),
        Color(0xFFF8F1EC), listOf(Color(0xFFF8D2C4), Color(0xFFF6E2B8), Color(0xFFF5CDD6))
    ),
    Slate(
        "Slate", Color(0xFF090A0C), listOf(Color(0xFF2A3038), Color(0xFF22262E), Color(0xFF30313A)),
        Color(0xFFEFF0F2), listOf(Color(0xFFD5DAE1), Color(0xFFDFE1E8), Color(0xFFD9D8E2))
    );

    fun base(dark: Boolean): Color = if (dark) darkBase else lightBase

    fun glows(dark: Boolean, accent: AccentColor): List<Color> = when {
        this != Accent -> if (dark) darkGlows.map { lerp(darkBase, it, .68f) } else lightGlows
        dark -> listOf(.19f, .12f, .15f).map { lerp(darkBase, accent.onDark, it) }
        else -> listOf(.24f, .14f, .19f).map { lerp(lightBase, accent.onLight, it) }
    }

    companion object {
        fun fromName(name: String?): GlassStyle = entries.firstOrNull { it.name == name } ?: Accent
    }
}

/** The glass style in use, or null when the effect is off. */
val LocalGlass = staticCompositionLocalOf<GlassStyle?> { null }

/** Contrast ratio of two opaque colors, as WCAG defines it. */
internal fun contrast(a: Color, b: Color): Float {
    val high = maxOf(a.luminance(), b.luminance())
    val low = minOf(a.luminance(), b.luminance())
    return (high + .05f) / (low + .05f)
}

/** The grounds text can end up on: bare backdrop, a card, and a field or button inside a card. */
internal fun glassGrounds(scheme: ColorScheme, style: GlassStyle, dark: Boolean, accent: AccentColor): List<Color> =
    (style.glows(dark, accent) + style.base(dark)).flatMap { ground ->
        val card = scheme.surface.compositeOver(ground)
        listOf(ground, card, scheme.surfaceVariant.compositeOver(card), scheme.surfaceVariant.compositeOver(ground))
    }

/** Moves [color] toward white or black just far enough to read on every one of [grounds]. */
private fun readable(color: Color, grounds: List<Color>, dark: Boolean): Color {
    val end = if (dark) Color.White else Color.Black
    return (0..20).map { lerp(color, end, it / 20f) }.firstOrNull { candidate -> grounds.all { contrast(candidate, it) >= 4.55f } } ?: end
}

/** [scheme] with see-through cards, and every text color checked against what shows through. */
internal fun glassColors(scheme: ColorScheme, style: GlassStyle, dark: Boolean, accent: AccentColor): ColorScheme {
    val glass = scheme.copy(
        surface = Color.White.copy(alpha = if (dark) .055f else .55f),
        surfaceVariant = if (dark) Color.White.copy(alpha = .07f) else Color.Black.copy(alpha = .055f)
    )
    val grounds = glassGrounds(glass, style, dark, accent)
    // Dialogs and menus float over other content, so they stay solid, in the backdrop's color.
    val solid = glass.surface.compositeOver(lerp(style.base(dark), style.glows(dark, accent).first(), .5f))
    val muted = readable(scheme.onSurfaceVariant, grounds, dark)
    return glass.copy(
        background = style.base(dark),
        primary = readable(scheme.primary, grounds, dark),
        error = readable(scheme.error, grounds, dark),
        secondary = muted,
        onSurfaceVariant = muted,
        surfaceContainerLowest = solid, surfaceContainerLow = solid, surfaceContainer = solid,
        surfaceContainerHigh = solid, surfaceContainerHighest = glass.surfaceVariant.compositeOver(solid)
    )
}

/**
 * Paints the backdrop: the ground color with a glow at the top, the side and the bottom. By
 * default it fills this element. Given [canvas], the whole window, and [shift], this element's
 * place in it, it paints only its part of the window's backdrop, so a screen lines up exactly
 * with the backdrop behind it.
 */
fun Modifier.glassBackdrop(
    style: GlassStyle,
    dark: Boolean,
    accent: AccentColor,
    canvas: Size = Size.Unspecified,
    shift: Offset = Offset.Zero
): Modifier = drawWithCache {
    val area = if (canvas.isSpecified && canvas.minDimension > 0f) canvas else size
    val base = style.base(dark)
    val reach = maxOf(area.width, area.height)
    val places = listOf(Offset(area.width * .1f, area.height * .02f), Offset(area.width * 1.02f, area.height * .42f), Offset(area.width * .2f, area.height))
    val glows = style.glows(dark, accent).zip(places) { color, place ->
        Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = place, radius = reach * .58f)
    }
    onDrawBehind {
        drawRect(base)
        translate(-shift.x, -shift.y) { glows.forEach { drawRect(it, size = area) } }
    }
}

/** The thin lit edge of a glass card. Draws nothing when the effect is off. */
fun Modifier.glassEdge(shape: Shape): Modifier = composed {
    if (LocalGlass.current == null) return@composed Modifier
    Modifier.border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = .16f), Color.White.copy(alpha = .03f))), shape)
}
