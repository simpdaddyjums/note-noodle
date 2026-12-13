package com.notenoodle.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Gap between one piece landing and the next starting, so a screen settles top to bottom. */
const val BOUNCE_STAGGER_MS = 45L

/**
 * A light bounce-in for anything that has just appeared: the piece starts a little low and faint,
 * then springs up to its place with a small overshoot, so it lands with some weight. [order]
 * staggers pieces on the same screen. It runs once, when the piece first enters the composition,
 * which is every screen change (and anything wrapped in `key(...)` that changes).
 */
@Composable
fun Modifier.bounceIn(order: Int = 0, distance: Dp = 28.dp): Modifier {
    val v = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        delay(BOUNCE_STAGGER_MS * order)
        v.animateTo(0f, spring(dampingRatio = 0.58f, stiffness = 380f))
    }
    return graphicsLayer {
        val t = v.value
        translationY = t * distance.toPx()
        alpha = (1f - t * 1.4f).coerceIn(0f, 1f)
        val s = 1f - 0.04f * t
        scaleX = s; scaleY = s
    }
}

/** A card that pops in with a springy overshoot: it grows from small, settles with a wobble and fades in. */
@Composable
fun Modifier.popIn(): Modifier {
    val v = remember { Animatable(1f) }
    LaunchedEffect(Unit) { v.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 320f)) }
    return graphicsLayer {
        val t = v.value
        val s = 1f - 0.28f * t
        scaleX = s; scaleY = s
        translationY = t * 60.dp.toPx()
        alpha = (1f - t * 2f).coerceIn(0f, 1f)
    }
}

/** A dim backdrop that fades in. */
@Composable
fun Modifier.fadeIn(): Modifier {
    val v = remember { Animatable(0f) }
    LaunchedEffect(Unit) { v.animateTo(1f, tween(220)) }
    return graphicsLayer { alpha = v.value }
}

/**
 * How many dimmed backdrops are showing. The app dims the edges it doesn't draw in (the status bar
 * and home indicator strips, and the margins beside a width-capped screen) along with them.
 */
object Dimmed {
    var count by androidx.compose.runtime.mutableIntStateOf(0)
}

/** Marks this backdrop as up, so the screen edges dim with it. */
@Composable
fun Modifier.dimsEdges(): Modifier {
    androidx.compose.runtime.DisposableEffect(Unit) { Dimmed.count++; onDispose { Dimmed.count-- } }
    return this
}

/** The grey backdrop behind a popup: fades in, and dims the screen edges too. */
@Composable
fun Modifier.scrim(): Modifier = dimsEdges().fadeIn().background(com.notenoodle.app.ui.theme.colors.scrim)

/**
 * Lays a column out top to bottom with at least [minGap] between its parts, sharing any height left
 * over evenly between them, so a screen fills from top to bottom instead of leaving a gap at the end.
 */
fun spreadOut(minGap: Dp): androidx.compose.foundation.layout.Arrangement.Vertical =
    object : androidx.compose.foundation.layout.Arrangement.Vertical {
        override val spacing: Dp = minGap
        override fun androidx.compose.ui.unit.Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
            if (sizes.isEmpty()) return
            val min = minGap.roundToPx()
            val gap = if (sizes.size > 1) maxOf(min, (totalSize - sizes.sum()) / (sizes.size - 1)) else 0
            var y = 0
            for (i in sizes.indices) { outPositions[i] = y; y += sizes[i] + gap }
        }
    }
