package com.example.nullvault.navigation

import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

/*
 * Screen changes are a shared axis: the new screen moves in a short way from the right as it fades
 * up, while the old one drifts left as it fades out; back plays the same motion in reverse. The
 * screens overlap throughout, so no frame is empty, and nothing scales. During Android's predictive
 * back gesture the same motion follows the finger, with the fades spread over the whole swipe so
 * both screens stay visible while it can still be cancelled. Bottom tabs are peers rather than a
 * step deeper, so switching them is a plain crossfade.
 */

private const val Duration = 300
private val Decelerate = CubicBezierEasing(.05f, .7f, .1f, 1f)
private val FadeIn = CubicBezierEasing(0f, 0f, .2f, 1f)
private val FadeOut = CubicBezierEasing(.4f, 0f, 1f, 1f)

/** How far a screen travels, as a fraction of its width. */
private const val Shift = 10

private fun axisEnter(from: Int): EnterTransition =
    slideInHorizontally(tween(Duration, easing = Decelerate)) { from * it / Shift } +
        fadeIn(tween(220, delayMillis = 50, easing = FadeIn))

private fun axisExit(to: Int): ExitTransition =
    slideOutHorizontally(tween(Duration, easing = Decelerate)) { to * it / Shift } +
        fadeOut(tween(140, easing = FadeOut))

private val tabEnter = fadeIn(tween(200, delayMillis = 40, easing = FadeIn))
private val tabExit = fadeOut(tween(110, easing = FadeOut))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.betweenTabs(tabs: Set<String>) =
    initialState.destination.route in tabs && targetState.destination.route in tabs

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.pushEnter(tabs: Set<String>): EnterTransition =
    if (betweenTabs(tabs)) tabEnter else axisEnter(1)

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.pushExit(tabs: Set<String>): ExitTransition =
    if (betweenTabs(tabs)) tabExit else axisExit(-1)

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.popEnter(tabs: Set<String>): EnterTransition =
    if (betweenTabs(tabs)) tabEnter else axisEnter(-1)

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.popExit(tabs: Set<String>): ExitTransition =
    if (betweenTabs(tabs)) tabExit else axisExit(1)

// Linear, so each screen is exactly as far along as the finger.
internal fun AnimatedContentTransitionScope<NavBackStackEntry>.predictivePopEnter(tabs: Set<String>): EnterTransition =
    if (betweenTabs(tabs)) tabEnter
    else slideInHorizontally(tween(Duration, easing = LinearEasing)) { -it / Shift } +
        fadeIn(tween(Duration, easing = LinearEasing), initialAlpha = .3f)

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.predictivePopExit(tabs: Set<String>): ExitTransition =
    if (betweenTabs(tabs)) tabExit
    else slideOutHorizontally(tween(Duration, easing = LinearEasing)) { it / Shift } +
        fadeOut(tween(Duration, easing = LinearEasing))

/**
 * What every screen is painted on. Screens cross over each other, so each needs its own opaque
 * background: the theme color, or the glass backdrop lined up with the one behind the whole app.
 */
internal val LocalPageBackground = staticCompositionLocalOf<Modifier> { Modifier }

/**
 * The bottom bar for a route, or nothing for routes without one. The bar belongs to the tab's
 * screen, so it leaves and comes back with that screen.
 */
internal val LocalTabBar = staticCompositionLocalOf<@Composable (route: String) -> Boolean> { { false } }

/** A destination with an opaque, full-width page; its content keeps a readable width on tablets. */
internal fun NavGraphBuilder.page(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable (NavBackStackEntry) -> Unit
) = composable(route, arguments) { entry -> Page(route) { content(entry) } }

@Composable
private fun Page(route: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().then(LocalPageBackground.current)) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = 720.dp).fillMaxWidth()) { content() }
        }
        // Screens without the bar keep clear of the system navigation buttons themselves.
        if (!LocalTabBar.current(route)) Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

/** Solid pages: the theme background. */
internal fun solidPage(background: Color): Modifier = Modifier.drawBehind { drawRect(background) }

