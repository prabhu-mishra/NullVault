package com.example.nullvault.ui.components

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import com.example.nullvault.ui.theme.glassEdge
import kotlin.random.Random
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.PI
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.nullvault.ui.theme.VaultMuted

/** A standalone tonal card. */
@Composable
fun VaultCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.animateContentSize(tween(220)).glassEdge(RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

/** The app's name with its animated mark, which opens the About screen, and the lock button. */
@Composable
fun NullVaultWordmark(onLockVault: () -> Unit, onOpenAbout: () -> Unit, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        val source = remember { MutableInteractionSource() }
        Row(
            Modifier
                .pressScale(source)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .clickable(source, LocalIndication.current, onClickLabel = "Open About", role = Role.Button, onClick = onOpenAbout)
                .heightIn(min = 44.dp)
                .padding(start = 10.dp, end = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NDotLogo(Modifier.size(28.dp))
            Spacer(Modifier.width(8.dp))
            Text("NullVault", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.weight(1f))
        ShapeIconButton(VaultIcons.Lock, "Lock vault", onLockVault, lobes = 8)
    }
}

/** An empty screen: an icon with a few drifting dots around it, and what to do next. */
@Composable
fun EmptyState(title: String, message: String, modifier: Modifier = Modifier, icon: ImageVector = VaultIcons.Items) {
    val dotColor = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    val phase = rememberInfiniteTransition(label = "empty").animateFloat(
        0f, 1f, infiniteRepeatable(tween(14_000, easing = LinearEasing)), label = "dots"
    )
    Column(
        modifier
            .fillMaxWidth()
            .drawBehind {
                emptyDots.forEachIndexed { index, dot ->
                    val turn = 2 * PI.toFloat() * (phase.value + dot.offset)
                    drawCircle(
                        if (index % 6 == 0) accent else dotColor,
                        radius = dot.size.dp.toPx(),
                        center = Offset(size.width * dot.x + sin(turn) * 7.dp.toPx(), size.height * dot.y + cos(turn) * 7.dp.toPx()),
                        alpha = .14f + .2f * (1 + sin(turn)) / 2
                    )
                }
            }
            .padding(horizontal = 24.dp, vertical = 44.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(76.dp).background(MaterialTheme.colorScheme.surface, WavyShape(8)), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(32.dp), tint = VaultMuted)
        }
        Text(title, Modifier.padding(top = 18.dp), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
        Text(message, Modifier.padding(top = 4.dp).widthIn(max = 320.dp), style = MaterialTheme.typography.bodyMedium, color = VaultMuted, textAlign = TextAlign.Center)
    }
}

private class EmptyDot(val x: Float, val y: Float, val size: Float, val offset: Float)

private val emptyDots = Random(7).let { random -> List(30) { EmptyDot(random.nextFloat(), random.nextFloat(), .8f + random.nextFloat(), random.nextFloat()) } }

/** A titled card of form fields. */
@Composable
fun FormSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        GroupTitle(title)
        Surface(Modifier.fillMaxWidth().glassEdge(RoundedCornerShape(22.dp)), shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
        }
    }
}
