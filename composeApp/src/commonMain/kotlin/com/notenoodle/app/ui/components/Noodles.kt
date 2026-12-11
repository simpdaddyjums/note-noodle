package com.notenoodle.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import com.notenoodle.app.model.MIDDLE_C
import com.notenoodle.app.ui.theme.Brand
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.launch

/** The colours a noodle can take: the whole palette except grape, which the keyboard below wears. */
private val NOODLE_COLORS = listOf(
    Brand.Coral, Brand.Sunshine, Brand.Mint, Brand.Sky, Brand.Lilac, Brand.Orange, Brand.Pink, Brand.Raspberry, Brand.Teal,
)

/** How many waves of middle C fit across the screen; every other note scales this by its pitch. */
private const val C_CYCLES = 1.5f

/** The calm hum the trace shows while nothing plays, as a share of the full height. */
private const val IDLE_LEVEL = 0.22f

/** How far the screen scrolls each second, in screen widths: slow, so the trace reads as steady. */
private const val SCROLL_SPEED = 0.12f

/** How far behind the front trace the afterglow runs, in screen widths. */
private const val AFTERGLOW_LAG = 0.06f

/**
 * Two noodles drawn as an oscilloscope trace of what the keyboard is playing. While nothing plays
 * the trace hums gently. A note fades in as its own sine wave (higher notes pack in more waves),
 * holds steady like a triggered scope, and fades out when it ends. Notes played together add up,
 * so every interval draws its own shape. The back noodle is the trace's afterglow, a step behind.
 *
 * They start in two random palette colours every time they appear; each note played takes the
 * front noodle to that note's colour ([colorOf]) and passes the old colour to the afterglow.
 */
@Composable
fun NoodleWaves(sounding: Set<Int>, colorOf: (Int) -> Color, modifier: Modifier = Modifier, thickness: Dp) {
    var front by remember { mutableStateOf(NOODLE_COLORS.random()) }
    var back by remember { mutableStateOf(NOODLE_COLORS.filter { it != front }.random()) }
    // Each note's loudness on the screen: up quickly when it starts, down gently when it stops.
    val levels = remember { mutableStateMapOf<Int, Animatable<Float, *>>() }
    val scope = rememberCoroutineScope()
    var heard by remember { mutableStateOf(emptySet<Int>()) }
    LaunchedEffect(sounding) {
        val started = sounding - heard
        val stopped = heard - sounding
        heard = sounding
        started.forEach { m ->
            val level = levels.getOrPut(m) { Animatable(0f) }
            scope.launch { level.animateTo(1f, tween(60, easing = LinearEasing)) }
        }
        stopped.forEach { m ->
            val level = levels[m] ?: return@forEach
            scope.launch {
                level.animateTo(0f, tween(650))
                if (m !in heard) levels.remove(m)
            }
        }
        val newest = started.maxOrNull() ?: return@LaunchedEffect
        val next = colorOf(newest)
        if (next != front) { back = front; front = next }
        else back = NOODLE_COLORS.filter { it != front && it != back }.random()
    }
    val frontColor by animateColorAsState(front, tween(300), label = "frontNoodle")
    val backColor by animateColorAsState(back, tween(420), label = "backNoodle")

    val clock = remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        val t0 = withFrameNanos { it }
        while (true) withFrameNanos { now -> clock.value = (now - t0) / 1e9f }
    }

    Canvas(modifier) {
        val w = thickness.toPx()
        val left = w; val right = size.width - w
        val mid = size.height / 2f
        val full = size.height / 2f - w / 2f
        val notes = levels.map { (m, a) -> C_CYCLES * 2f.pow((m - MIDDLE_C) / 12f) to a.value }
        val loud = notes.sumOf { it.second.toDouble() }.toFloat()
        // The hum gives way as notes come in; the sum is scaled so a chord never runs off the screen.
        val hum = IDLE_LEVEL * (1f - loud.coerceAtMost(1f))
        val scale = 0.92f / max(1f, loud)
        val scroll = clock.value * SCROLL_SPEED

        fun trace(lag: Float): Path = Path().apply {
            val steps = 160
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val x = t - scroll + lag
                var v = hum * sin(2f * PI.toFloat() * C_CYCLES * 0.75f * x)
                notes.forEach { (cycles, level) -> v += scale * level * sin(2f * PI.toFloat() * cycles * x) }
                val y = mid - full * v
                if (i == 0) moveTo(left + (right - left) * t, y) else lineTo(left + (right - left) * t, y)
            }
        }
        val stroke = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(trace(-AFTERGLOW_LAG), backColor, style = stroke)
        drawPath(trace(0f), frontColor, style = stroke)
    }
}
