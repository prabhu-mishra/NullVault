package com.example.nullvault.ui.components

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.Animatable
import com.example.nullvault.ui.theme.accentFill
import com.example.nullvault.ui.theme.glassEdge
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.nullvault.ui.theme.VaultMuted
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * The tonal building blocks every screen uses: borderless cards told apart by tone, rows joined
 * into one group, icons on soft wavy shapes, and pill buttons. The accent is kept for the one
 * thing that matters on a screen.
 */

// ---- Shapes ----------------------------------------------------------------------------------

private fun wavyPath(size: Size, lobes: Int, depth: Float): Path {
    val radius = minOf(size.width, size.height) / 2f
    val steps = lobes * 16
    return Path().apply {
        for (step in 0 until steps) {
            val angle = 2.0 * PI * step / steps
            val r = radius * (1f - depth + depth * cos(lobes * angle).toFloat())
            val x = size.width / 2f + r * sin(angle).toFloat()
            val y = size.height / 2f - r * cos(angle).toFloat()
            if (step == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

/** A circle with [lobes] soft waves around its edge. */
class WavyShape(private val lobes: Int, private val depth: Float = depthFor(lobes)) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(wavyPath(size, lobes, depth))

    companion object {
        fun depthFor(lobes: Int): Float = when {
            lobes <= 4 -> .11f
            lobes <= 6 -> .075f
            else -> .05f
        }
    }
}

private val iconShapes = listOf(WavyShape(9), WavyShape(6), WavyShape(4), WavyShape(8))
/** Waves of the shape behind each bottom tab, so every tab has its own. */
private val tabShapes = listOf(7, 4, 5)

private val GroupOuter = 22.dp
private val GroupInner = 6.dp
private val GroupGap = 2.dp

/** The shape of row [index] of [count]: round at the group's ends, tight where two rows meet. */
fun groupShape(index: Int, count: Int) = RoundedCornerShape(
    topStart = if (index == 0) GroupOuter else GroupInner,
    topEnd = if (index == 0) GroupOuter else GroupInner,
    bottomStart = if (index == count - 1) GroupOuter else GroupInner,
    bottomEnd = if (index == count - 1) GroupOuter else GroupInner
)

/** The same idea for items side by side. */
fun groupShapeHorizontal(index: Int, count: Int) = RoundedCornerShape(
    topStart = if (index == 0) GroupOuter else GroupInner,
    bottomStart = if (index == 0) GroupOuter else GroupInner,
    topEnd = if (index == count - 1) GroupOuter else GroupInner,
    bottomEnd = if (index == count - 1) GroupOuter else GroupInner
)

/** Shrinks slightly while pressed and springs back. */
fun Modifier.pressScale(source: InteractionSource, pressedScale: Float = .95f): Modifier = composed {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) pressedScale else 1f,
        spring(dampingRatio = .6f, stiffness = Spring.StiffnessMedium),
        label = "press"
    )
    graphicsLayer { scaleX = scale; scaleY = scale }
}

// ---- Headers ---------------------------------------------------------------------------------

/** A screen's title, with an optional back button before it and actions after it. */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier.fillMaxWidth().padding(top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (onBack != null) {
            ShapeIconButton(VaultIcons.Back, "Back", onBack, lobes = 8)
            Spacer(Modifier.width(2.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                Modifier.semantics { heading() },
                style = if (onBack == null) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = VaultMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        actions()
    }
}

/** The label above a group of rows. */
@Composable
fun GroupTitle(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 40.dp).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (action != null) {
            Text(
                action,
                Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// ---- Buttons ---------------------------------------------------------------------------------

/** An icon button on a wavy tonal shape. */
@Composable
fun ShapeIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    lobes: Int = 6,
    size: Dp = 44.dp,
    container: Color = MaterialTheme.colorScheme.surface,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .pressScale(source, .88f)
            .size(size)
            .clip(remember(lobes) { WavyShape(lobes) })
            .background(container)
            .clickable(interactionSource = source, indication = androidx.compose.material3.ripple(), role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, Modifier.size(size * .48f), tint = tint)
    }
}

/** A small borderless icon button for use inside a row. */
@Composable
fun RowIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, tint: Color = VaultMuted) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription, Modifier.size(20.dp), tint = tint) }
}

enum class PillStyle { Primary, Tonal, Danger }

/** A full pill: the accent for the main action, a quiet tone for everything else. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: PillStyle = PillStyle.Tonal,
    enabled: Boolean = true
) {
    val source = remember { MutableInteractionSource() }
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.pressScale(source).heightIn(min = 52.dp).alpha(if (enabled) 1f else .45f),
        shape = CircleShape,
        color = if (style == PillStyle.Primary) colors.accentFill else colors.surfaceVariant,
        contentColor = when (style) {
            PillStyle.Primary -> colors.onPrimary
            PillStyle.Tonal -> colors.onSurface
            PillStyle.Danger -> colors.error
        },
        interactionSource = source
    ) {
        Row(
            Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, null, Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

data class BarAction(val icon: ImageVector, val label: String, val danger: Boolean = false, val onClick: () -> Unit)

/** Actions for one item, side by side as a joined bar. */
@Composable
fun ActionBar(actions: List<BarAction>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(GroupGap)) {
        actions.forEachIndexed { index, action ->
            val tint = if (action.danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            Column(
                Modifier
                    .weight(1f)
                    .clip(groupShapeHorizontal(index, actions.size))
                    .background(MaterialTheme.colorScheme.surface)
                    .glassEdge(groupShapeHorizontal(index, actions.size))
                    .clickable(role = Role.Button, onClick = action.onClick)
                    .padding(vertical = 13.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(action.icon, null, Modifier.size(21.dp), tint = tint)
                Text(action.label, style = MaterialTheme.typography.labelMedium, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** A filter chip with no outline. The chosen one inverts and becomes a pill. */
@Composable
fun TonalChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    container: Color = MaterialTheme.colorScheme.surface
) {
    val colors = MaterialTheme.colorScheme
    val ink = if (selected) colors.background else colors.onSurface
    Row(
        modifier
            .heightIn(min = 40.dp)
            .clip(if (selected) CircleShape else RoundedCornerShape(12.dp))
            .background(if (selected) colors.onBackground else container)
            .selectable(selected = selected, role = Role.Checkbox, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(16.dp), tint = ink)
            Spacer(Modifier.width(6.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge, color = ink, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}

/** One choice out of a few, as joined tabs. */
@Composable
fun <T> SegmentedTabs(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(GroupGap)) {
        options.forEachIndexed { index, (value, label) ->
            val chosen = value == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 46.dp)
                    .clip(if (chosen) CircleShape else groupShapeHorizontal(index, options.size))
                    .background(if (chosen) colors.onBackground else colors.surfaceVariant)
                    .selectable(selected = chosen, role = Role.RadioButton, onClick = { onSelect(value) })
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (chosen) colors.background else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ---- Rows ------------------------------------------------------------------------------------

/** Rows as one joined group. Null entries are skipped, so a row can be conditional in place. */
@Composable
fun ConnectedRows(rows: List<(@Composable () -> Unit)?>, modifier: Modifier = Modifier) {
    val shown = rows.filterNotNull()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(GroupGap)) {
        shown.forEachIndexed { index, row ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(groupShape(index, shown.size))
                    .background(MaterialTheme.colorScheme.surface)
                    .glassEdge(groupShape(index, shown.size))
            ) { row() }
        }
    }
}

/** An icon on a wavy tonal shape; which shape follows from its place in the list. */
@Composable
fun ShapeIcon(
    icon: ImageVector,
    shape: Int = 0,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    container: Color = MaterialTheme.colorScheme.surfaceVariant
) {
    Box(
        Modifier
            .size(40.dp)
            .clip(iconShapes[shape.mod(iconShapes.size)])
            .background(container),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, Modifier.size(20.dp), tint = tint) }
}

/** A setting or fact: icon, title, a line under it, and something at the end. */
@Composable
fun VaultRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    iconShape: Int = 0,
    danger: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val ink = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = 64.dp)
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .alpha(if (enabled) 1f else .45f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            val accent = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            ShapeIcon(icon, iconShape, accent, accent.copy(alpha = .15f))
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = ink)
            if (!summary.isNullOrBlank()) Text(summary, style = MaterialTheme.typography.bodySmall, color = VaultMuted)
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

/** An on/off setting. The whole row toggles it. */
@Composable
fun SwitchRow(
    title: String,
    summary: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector? = null,
    iconShape: Int = 0,
    enabled: Boolean = true
) {
    VaultRow(
        title = title,
        summary = summary,
        icon = icon,
        iconShape = iconShape,
        enabled = enabled,
        modifier = Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
    ) { VaultSwitch(checked, null, enabled) }
}

@Composable
fun VaultSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, enabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedTrackColor = colors.accentFill,
            checkedThumbColor = Color.White,
            uncheckedTrackColor = colors.surfaceVariant,
            uncheckedThumbColor = colors.onSurfaceVariant,
            uncheckedBorderColor = Color.Transparent
        )
    )
}

/** A compact on/off option for dialogs and cards. */
@Composable
fun OptionSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        VaultSwitch(checked, null)
    }
}

/** The current value of a setting, shown at the end of its row. */
@Composable
fun RowValue(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, maxLines = 1)
}

// ---- Choice dialog ---------------------------------------------------------------------------

/** Pick one value. Tapping it is the choice, so there is no OK button to reach for. */
@Composable
fun <T> ChoiceDialog(title: String, options: List<Pair<T, String>>, selected: T?, onSelect: (T) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(title, Modifier.padding(start = 8.dp, top = 8.dp, bottom = 14.dp), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(GroupGap)
                ) {
                    options.forEachIndexed { index, (value, label) ->
                        val chosen = value == selected
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .clip(groupShape(index, options.size))
                                .background(if (chosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                .selectable(selected = chosen, role = Role.RadioButton, onClick = { onSelect(value) })
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                label,
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (chosen) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---- Bottom bar ------------------------------------------------------------------------------

data class BottomTab(val route: String, val label: String, val icon: ImageVector)

/**
 * A short, icon-only bar. The chosen tab sits on a wavy shape that grows in; the label stays the
 * icon's name for screen readers.
 */
@Composable
fun VaultBottomBar(tabs: List<BottomTab>, selectedRoute: String?, container: Color, onSelect: (BottomTab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .background(container)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(60.dp)
            .selectableGroup()
    ) {
        tabs.forEachIndexed { index, tab ->
            val selected = tab.route == selectedRoute
            // Starts empty, so the shape grows in whenever a tab's screen appears.
            val grow = remember { Animatable(0f) }
            LaunchedEffect(selected) {
                grow.animateTo(if (selected) 1f else 0f, spring(dampingRatio = .75f, stiffness = Spring.StiffnessMediumLow))
            }
            val lobes = tabShapes[index % tabShapes.size]
            val source = remember { MutableInteractionSource() }
            val indicator = colors.primary.copy(alpha = .18f)
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .selectable(selected = selected, interactionSource = source, indication = null, role = Role.Tab, onClick = { onSelect(tab) }),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.pressScale(source, .86f).size(48.dp).drawBehind {
                        val amount = grow.value.coerceIn(0f, 1.1f)
                        if (amount > .01f) {
                            val path = wavyPath(Size(size.width * amount, size.height * amount), lobes, WavyShape.depthFor(lobes) * amount)
                            translate(size.width * (1 - amount) / 2, size.height * (1 - amount) / 2) { drawPath(path, indicator) }
                        }
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(tab.icon, tab.label, Modifier.size(24.dp), tint = if (selected) colors.primary else colors.onSurfaceVariant)
                }
            }
        }
    }
}

/** The round "add" button floating over a list. */
@Composable
fun AddButton(contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ShapeIconButton(
        VaultIcons.Plus, contentDescription, onClick, modifier,
        lobes = 8, size = 62.dp,
        container = MaterialTheme.colorScheme.accentFill, tint = MaterialTheme.colorScheme.onPrimary
    )
}

/** Centered supporting text. */
@Composable
fun FootNote(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.fillMaxWidth().padding(horizontal = 12.dp), style = MaterialTheme.typography.bodySmall, color = VaultMuted, textAlign = TextAlign.Center)
}
