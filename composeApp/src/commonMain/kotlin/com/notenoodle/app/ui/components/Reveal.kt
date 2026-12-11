package com.notenoodle.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.fadeIn as fadeInTransition
import androidx.compose.animation.fadeOut as fadeOutTransition

/** The app's bounce for something that has just appeared: it drops in from a little above and springs into place. */
val BounceEnter: EnterTransition =
    fadeInTransition(tween(160)) +
        scaleIn(spring(dampingRatio = 0.5f, stiffness = 420f), initialScale = 0.85f) +
        slideInVertically(spring(dampingRatio = 0.58f, stiffness = 380f)) { -it / 5 }

/** The quick way out: a small shrink and fade, so leaving never holds anything up. */
val BounceExit: ExitTransition = fadeOutTransition(tween(110)) + scaleOut(tween(140), targetScale = 0.9f)

/**
 * Shows [content] when [visible] is true. It bounces in like everything else in the app, and the
 * space it takes opens and closes smoothly so what sits beside or below slides instead of jumping.
 * [horizontal] is for pieces in a row, which open sideways.
 */
@Composable
fun Reveal(visible: Boolean, modifier: Modifier = Modifier, horizontal: Boolean = false, content: @Composable () -> Unit) {
    val open = spring<IntSize>(dampingRatio = 0.8f, stiffness = 500f)
    AnimatedVisibility(
        visible, modifier,
        enter = (if (horizontal) expandHorizontally(open) else expandVertically(open, expandFrom = Alignment.Top)) + BounceEnter,
        exit = (if (horizontal) shrinkHorizontally(tween(160)) else shrinkVertically(tween(160))) + BounceExit,
    ) { content() }
}

/** Swaps between versions of a piece (a new label, a different hint) with the same bounce. */
@Composable
fun <T> Swap(target: T, modifier: Modifier = Modifier, contentAlignment: Alignment = Alignment.TopStart, content: @Composable (T) -> Unit) {
    AnimatedContent(
        target, modifier,
        transitionSpec = { BounceEnter togetherWith BounceExit },
        contentAlignment = contentAlignment,
        label = "swap",
    ) { content(it) }
}

/** Fades a piece back when it is switched off ([lit] false) and brings it up again, instead of snapping. */
@Composable
fun Modifier.dim(lit: Boolean, faded: Float = 0.4f): Modifier {
    val a by animateFloatAsState(if (lit) 1f else faded, tween(200), label = "dim")
    return graphicsLayer { alpha = a }
}

/**
 * For pop-ups that already bounce in on their own (with popIn and fadeIn): keeps them on screen
 * just long enough to fade and shrink away when [visible] turns false, instead of vanishing.
 */
@Composable
fun Leaving(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible,
        enter = EnterTransition.None,
        exit = fadeOutTransition(tween(170)) + scaleOut(tween(190), targetScale = 0.94f),
    ) { content() }
}
