package com.notenoodle.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.notenoodle.app.model.MIDDLE_C
import com.notenoodle.app.model.SEMIS
import com.notenoodle.app.ui.theme.Brand
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * One floating bubble, in the design's drawing units (a 342-wide strip). [listens] are scale
 * degrees (0..7) that make it swell; [inside] names a bigger bubble it overlaps, and the lens
 * between them takes [insideFill].
 */
data class Bubble(
    val color: Color, val r: Float, val cx: Float, val cy: Float, val listens: Set<Int>,
    val inside: Int? = null, val insideFill: Color = color,
)

/** The Home hero's cluster. */
val HERO_BUBBLES: List<Bubble> = listOf(
    Bubble(Brand.Sunshine, 32f, 62f, 52f, setOf(1, 5)),
    Bubble(Brand.Sky, 18f, 96f, 38f, setOf(0, 7), inside = 0, insideFill = Brand.Mint),
    Bubble(Brand.Coral, 9f, 140f, 66f, setOf(3)),
    Bubble(Brand.Mint, 6f, 170f, 34f, setOf(6)),
    Bubble(Brand.Sky, 30f, 272f, 46f, setOf(2, 4, 7)),
    Bubble(Brand.Coral, 18f, 240f, 66f, setOf(0, 3), inside = 4, insideFill = Brand.Grape),
)

/** Which scale-degree bar (0..7) a sounding note maps to, so bubbles can listen for it. */
fun degreeOf(midi: Int): Int {
    val pc = midi.mod(12)
    if (pc == 0 && midi >= MIDDLE_C + 12) return 7
    return DEGREE_OF_PC[pc]
}

private val DEGREE_OF_PC = intArrayOf(0, 0, 1, 1, 2, 3, 3, 4, 4, 5, 5, 6)

/**
 * Draws [bubbles] scaled to the canvas: x by width/342, y and radii by [scaleY] (1 = the design's
 * 100-tall strip). They breathe and wander slowly on a clock that never wraps, swell and brighten
 * when a listened note is sounding, and a tap on one plays its first listened degree.
 */
@Composable
fun FloatingBubbles(
    sounding: Set<Int>,
    modifier: Modifier = Modifier,
    bubbles: List<Bubble> = HERO_BUBBLES,
    scaleY: Float = 1f,
    /** How much the bubbles themselves grow; by default the same as [scaleY]. */
    radiusScale: Float = scaleY,
    wanderDp: Float = 3f,
    onNote: ((Int) -> Unit)? = null,
) {
    val lit = remember(sounding) { sounding.map { degreeOf(it) }.toSet() }
    // The clock and glows are read only while drawing, so the frame loop redraws the canvas without recomposing.
    val clock = remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        val t0 = withFrameNanos { it }
        while (true) withFrameNanos { now -> clock.value = (now - t0) / 1e9f }
    }
    val glowStates = bubbles.map { b ->
        animateFloatAsState(if (b.listens.any { it in lit }) 1f else 0f, spring(dampingRatio = 0.45f, stiffness = 420f), label = "bubble")
    }
    val hits = remember { ArrayList<Triple<Offset, Float, Int>>() }
    Canvas(
        modifier.then(
            if (onNote != null) Modifier.pointerInput(Unit) {
                detectTapGestures { pos -> hits.firstOrNull { (c0, r0, _) -> (pos - c0).getDistance() <= r0 }?.let { (_, _, deg) -> onNote(MIDDLE_C + SEMIS[deg]) } }
            } else Modifier,
        ),
    ) {
        val ph = clock.value / 12f * 2f * PI.toFloat()
        hits.clear()
        val sx = size.width / 342f
        val ky = scaleY * density
        fun pulse(i: Int) = 1f + 0.045f * sin(ph * (1f + i * 0.37f) + i)
        fun wander(i: Int) = Offset(sin(ph * (0.8f + i * 0.21f) + i * 1.3f) * wanderDp.dp.toPx(), cos(ph * (0.6f + i * 0.17f) + i * 0.7f) * (wanderDp * 0.8f).dp.toPx())
        fun centre(i: Int) = Offset(bubbles[i].cx * sx, bubbles[i].cy * ky) + wander(i)
        fun radius(i: Int) = bubbles[i].r * radiusScale * density * (1f + 0.18f * glowStates[i].value) * pulse(i)
        bubbles.forEachIndexed { i, b ->
            val g = glowStates[i].value
            val fill = lerp(b.color, Brand.White, 0.35f * g)
            val host = b.inside
            val insidePair = host?.let { centre(it) to radius(it) }
            drawLensCircle(centre(i), radius(i), fill, insidePair, if (host != null) lerp(b.insideFill, Brand.White, 0.35f * g) else fill)
            if (onNote != null) hits.add(0, Triple(centre(i), radius(i), b.listens.first()))
        }
    }
}
