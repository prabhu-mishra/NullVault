package com.example.nullvault.ui.components

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.nullvault.ui.theme.VaultRed
import kotlinx.coroutines.isActive
import kotlin.math.hypot
import kotlin.math.roundToInt

private data class LogoSegment(val start: Offset, val end: Offset, val length: Float)

private val logoNodes = listOf(
    Offset(25f, 26f), // left upper
    Offset(25f, 55f), // left middle
    Offset(25f, 82f), // left lower
    Offset(46f, 44f), // upper join
    Offset(66f, 63f), // lower join
    Offset(86f, 26f), // red signature node
    Offset(86f, 55f), // right middle
    Offset(86f, 82f)  // right lower
)

private val logoEdges = listOf(
    0 to 1, 1 to 2, 0 to 3, 1 to 3, 3 to 4,
    4 to 6, 4 to 7, 5 to 6, 6 to 7
)

private val travelNodes = listOf(5, 6, 7, 4, 3, 0, 1, 2, 1, 0, 3, 4, 7, 6, 5)
private val travelSegments = travelNodes.zipWithNext().map { (from, to) ->
    val start = logoNodes[from]
    val end = logoNodes[to]
    LogoSegment(start, end, hypot(end.x - start.x, end.y - start.y))
}
private val totalTravelLength = travelSegments.sumOf { it.length.toDouble() }.toFloat()

/** Static connected N geometry with a red point travelling on a fixed connected route. */
@Composable
fun NDotLogo(modifier: Modifier = Modifier, cycleDurationMillis: Int = 5_600) {
    val context = LocalContext.current
    val lifecycleOwner = remember(context) { context.findLifecycleOwner() }
    var visible by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.STARTED) ?: true)
    }

    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner == null) return@DisposableEffect onDispose { }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> visible = true
                Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_PAUSE -> visible = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val progress = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            while (isActive) {
                val remainingDuration = (cycleDurationMillis * (1f - progress.value)).roundToInt().coerceAtLeast(1)
                progress.animateTo(1f, tween(remainingDuration, easing = LinearEasing))
                progress.snapTo(0f)
            }
        }
    }

    val foreground = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    Canvas(modifier) {
        val side = size.minDimension
        val scale = side / 108f
        val left = (size.width - side) / 2f
        val top = (size.height - side) / 2f
        fun position(point: Offset) = Offset(left + point.x * scale, top + point.y * scale)

        logoEdges.forEach { (from, to) ->
            drawLine(
                color = foreground.copy(alpha = .88f),
                start = position(logoNodes[from]),
                end = position(logoNodes[to]),
                strokeWidth = 2.3f * scale,
                cap = StrokeCap.Round
            )
        }
        val nodeRadius = 4f * scale
        logoNodes.forEach { node ->
            drawCircle(color = foreground, radius = nodeRadius, center = position(node))
        }

        var distance = progress.value.coerceIn(0f, 1f) * totalTravelLength
        var movingPoint = travelSegments.last().end
        for (segment in travelSegments) {
            if (distance <= segment.length) {
                val fraction = if (segment.length == 0f) 0f else distance / segment.length
                movingPoint = Offset(
                    segment.start.x + (segment.end.x - segment.start.x) * fraction,
                    segment.start.y + (segment.end.y - segment.start.y) * fraction
                )
                break
            }
            distance -= segment.length
        }
        val redCenter = position(movingPoint)
        drawCircle(VaultRed.copy(alpha = .16f), radius = nodeRadius * 1.65f, center = redCenter)
        drawCircle(VaultRed, radius = nodeRadius, center = redCenter)
    }
}

private fun Context.findLifecycleOwner(): LifecycleOwner? {
    var current: Context? = this
    while (current != null) {
        if (current is LifecycleOwner) return current
        current = (current as? ContextWrapper)?.baseContext
    }
    return null
}
