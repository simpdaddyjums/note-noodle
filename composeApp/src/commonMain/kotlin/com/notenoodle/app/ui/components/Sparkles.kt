package com.notenoodle.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import com.notenoodle.app.ui.theme.Brand
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** One tap's worth of swirls, in root coordinates. */
class Burst(val center: Offset, val colors: List<Color>, val startNanos: Long, val seed: Int, val confetti: Boolean)

/** Holds the live bursts; any element can add one and the overlay at the root draws them. */
class SparkleState {
    val bursts = mutableStateListOf<Burst>()
    private var frame = 0L
    fun tick(nanos: Long) { frame = nanos }

    /** Pointer ids that a tappable element has taken, so the screen-wide handler leaves them alone. */
    private val claimed = ArrayDeque<Long>()
    fun claim(pointerId: Long) { claimed.addLast(pointerId); while (claimed.size > 8) claimed.removeFirst() }
    fun isClaimed(pointerId: Long): Boolean = pointerId in claimed
    /** A tap gets swirls one time in [TAP_BURST_ODDS]; [force] skips the roll (the caller already rolled). */
    fun burst(center: Offset, color: Color?, force: Boolean = false) {
        if (!force && Random.nextInt(TAP_BURST_ODDS) != 0) return
        val palette = CANDY.shuffled(Random(center.x.toInt() * 31 + center.y.toInt()))
        val colors = if (color != null) listOf(color) + palette.take(2) else palette.take(3)
        bursts += Burst(center, colors, frame, Random.nextInt(), confetti = force && Random.nextInt(3) == 0)   // holds sometimes add confetti
    }
}

val LocalSparkles = staticCompositionLocalOf<SparkleState?> { null }

/** The playful sounds outside the lesson and piano screens: a note per tap, an arpeggio per hold. */
class TapSound(val tap: () -> Unit, val hold: () -> Unit)
val LocalTapSound = staticCompositionLocalOf<TapSound?> { null }

/** How long a press must last before it counts as a hold. */
const val HOLD_MS = 420L

/** Swirls are a rare treat: one tap in [TAP_BURST_ODDS], one hold in [HOLD_BURST_ODDS]. */
const val TAP_BURST_ODDS = 40
const val HOLD_BURST_ODDS = 6

private val CANDY = listOf(Brand.Coral, Brand.Sunshine, Brand.Mint, Brand.Sky, Brand.Lilac, Brand.Orange, Brand.Pink)
private const val DURATION_NS = 820_000_000L

/** Draws every live burst. Sits on top of the whole app; it has no pointer input, so taps pass through. */
@Composable
fun SparkleOverlay(state: SparkleState) {
    var now by remember { mutableLongStateOf(0L) }
    val count = state.bursts.size
    LaunchedEffect(count) {
        while (state.bursts.isNotEmpty()) {
            withFrameNanos { t -> now = t; state.tick(t) }
            state.bursts.removeAll { now - it.startNanos > DURATION_NS }
        }
    }
    LaunchedEffect(Unit) { while (true) withFrameNanos { state.tick(it) } }
    Canvas(Modifier.fillMaxSize()) {
        val d = density
        state.bursts.forEach { b ->
            val t = ((now - b.startNanos).toFloat() / DURATION_NS).coerceIn(0f, 1f)
            if (t <= 0f) return@forEach
            val ease = 1f - (1f - t) * (1f - t) * (1f - t)        // shoots out, then drifts
            val fade = if (t < 0.5f) 1f else (1f - (t - 0.5f) / 0.5f)
            val rnd = Random(b.seed)
            if (b.confetti) {
                // One tap in ten: a dozen bits of confetti thrown up and out, then falling.
                for (i in 0 until 12) {
                    val a = (-90f + (i - 5.5f) * 22f + rnd.nextFloat() * 10f) * (PI / 180f).toFloat()
                    val speed = (70f + rnd.nextFloat() * 60f) * d
                    val x = b.center.x + cos(a) * speed * t * 1.1f
                    val y = b.center.y + sin(a) * speed * t + 150f * d * t * t          // gravity
                    val col = CANDY[(i + b.seed).mod(CANDY.size)].copy(alpha = fade)   // seed may be negative
                    val w = (5f + (i % 3) * 1.5f) * d * (0.6f + 0.4f * cos(t * 10f + i))  // tumbling
                    drawRoundRect(col, Offset(x - w / 2, y - 2f * d), Size(w, 4f * d), CornerRadius(2f * d))
                }
            }
            val n = 3
            for (i in 0 until n) {
                // Each gust starts a beat after the last, leaves in its own direction and spins as it goes.
                val tt = ((t - i * 0.06f) / (1f - 2 * 0.06f)).coerceIn(0f, 1f)
                if (tt <= 0f) continue
                val easeT = 1f - (1f - tt) * (1f - tt) * (1f - tt)
                val fadeT = if (tt < 0.6f) 1f else (1f - (tt - 0.6f) / 0.4f)
                val dirDeg = -90f + i * (360f / n) + rnd.nextFloat() * 50f - 25f
                val dir = dirDeg * (PI / 180f).toFloat()
                val spin = if (rnd.nextBoolean()) 1f else -1f
                val wobble = sin(tt * 8f + i) * 3f * d                          // a little side-to-side drift
                val travel = (12f + 58f * easeT) * d
                val headX = b.center.x + cos(dir) * travel - sin(dir) * wobble
                val headY = b.center.y + sin(dir) * travel + cos(dir) * wobble - 10f * d * easeT * easeT
                val size = (5f + 6f * easeT) * d * (1f - 0.25f * tt)
                val col = b.colors[i % b.colors.size].copy(alpha = fadeT)
                // The curl draws itself on from the tail (first 40%), then erases from the tail (last 55%),
                // while the coil keeps turning: phase advances with time so the spiral visibly spins.
                val drawOn = (tt / 0.4f).coerceIn(0f, 1f)
                val eraseFrom = ((tt - 0.45f) / 0.55f).coerceIn(0f, 1f)
                val uStart = eraseFrom * 0.95f
                val uEnd = drawOn
                if (uEnd <= uStart) continue
                val phase = spin * (3.0f * PI.toFloat() * tt)                       // 1.5 turns over its life
                val path = Path()
                val steps = 30
                var first = true
                for (k in 0..steps) {
                    val u = uStart + (uEnd - uStart) * k / steps
                    val ang = dir + PI.toFloat() + spin * (u * 3.0f * PI.toFloat()) + phase   // 1.5 tight turns
                    val rad = size * (1f - 0.85f * u)                                // spiral inward toward the head
                    val trail = (1f - u) * (1f - u) * 16f * d * easeT * (1f - eraseFrom)
                    val x = headX + cos(ang) * rad - cos(dir) * trail
                    val y = headY + sin(ang) * rad - sin(dir) * trail
                    if (first) { path.moveTo(x, y); first = false } else path.lineTo(x, y)
                }
                drawPath(path, col, style = Stroke(width = (2.6f - 1.5f * tt) * d, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/**
 * Press feedback for any tappable: a short squish while the finger is down and a burst of
 * swirls where it landed. Works alongside `clickable`, which keeps handling the click itself.
 */
@Composable
fun Modifier.juicy(color: Color? = null, squish: Float = 0.93f, sound: Boolean = true, squishAlways: Boolean = true): Modifier {
    val sparkles = LocalSparkles.current
    // Read through state holders so a colour change mid-press (a piano key lighting up) does not
    // restart the gesture handler and leave the element stuck in its pressed scale.
    val colorNow = rememberUpdatedState(color)
    val soundNow = rememberUpdatedState(if (sound) LocalTapSound.current else null)
    var pressed by remember { mutableStateOf(false) }
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // Down: quick squish. Up: springs back past 1 and settles, so every tap visibly "pops".
    val scale by animateFloatAsState(
        targetValue = if (pressed) squish else 1f,
        animationSpec = if (pressed) spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessHigh)
                        else spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow),
        label = "squish",
    )
    val dim by animateFloatAsState(if (pressed) 0.85f else 1f, label = "dim")
    return this
        .onGloballyPositioned { coords = it }
        .graphicsLayer { scaleX = scale; scaleY = scale; alpha = dim }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                sparkles?.claim(down.id.value)
                // Every press squishes; only a rare one also gets swirls on release.
                val lucky = Random.nextInt(TAP_BURST_ODDS) == 0
                pressed = lucky || squishAlways
                val slop = viewConfiguration.touchSlop
                var moved = false
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if ((change.position - down.position).getDistance() > slop) moved = true
                        if (!change.pressed) break
                    }
                } finally {
                    pressed = false
                }
                if (!moved) {
                    if (lucky) coords?.let { c -> if (c.isAttached) sparkles?.burst(c.localToRoot(down.position), colorNow.value, force = true) }
                    soundNow.value?.tap?.invoke()
                }
            }
        }
}

/**
 * For playable decorations (the toy piano): [onPress] fires on touch-down, [onHold] once if the
 * finger stays put past the hold threshold. The pointer is claimed so the screen-wide handler
 * does not also fire.
 */
fun Modifier.pressOrHold(sparkles: SparkleState?, onPress: () -> Unit, onHold: () -> Unit): Modifier = this.pointerInput(onPress, onHold) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        sparkles?.claim(down.id.value)
        onPress()
        val slop = viewConfiguration.touchSlop
        var moved = false; var held = false
        var lastUptime = down.uptimeMillis
        while (true) {
            val waitFor = if (moved || held) Long.MAX_VALUE else (HOLD_MS - (lastUptime - down.uptimeMillis)).coerceAtLeast(1)
            val event = withTimeoutOrNull(waitFor) { awaitPointerEvent() }
            if (event == null) { held = true; onHold(); continue }
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            lastUptime = change.uptimeMillis
            if ((change.position - down.position).getDistance() > slop) moved = true
            if (!change.pressed) break
        }
    }
}

/**
 * Screen-wide press handling for the playful screens: a clean tap on empty space plays a note
 * with swirls; holding anywhere plays an arpeggio and a chord. Presses that a button or key
 * already claimed are skipped, so nothing fires twice.
 */
fun Modifier.tapAnywhere(sparkles: SparkleState, sound: TapSound): Modifier = this.pointerInput(sparkles, sound) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
        val id = down.id.value
        val slop = viewConfiguration.touchSlop
        var moved = false
        var held = false
        // Pointer timestamps are on the device's uptime clock, so time the hold with those only.
        var lastUptime = down.uptimeMillis
        while (true) {
            val waitFor = if (moved || held) Long.MAX_VALUE else (HOLD_MS - (lastUptime - down.uptimeMillis)).coerceAtLeast(1)
            val event = withTimeoutOrNull(waitFor) { awaitPointerEvent(PointerEventPass.Final) }
            if (event == null) {
                // the press has lasted long enough with no movement: it is a hold
                if (!sparkles.isClaimed(id)) {
                    held = true
                    if (Random.nextInt(HOLD_BURST_ODDS) == 0) sparkles.burst(down.position, null, force = true)
                    sound.hold()
                } else held = true
                continue
            }
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            lastUptime = change.uptimeMillis
            if ((change.position - down.position).getDistance() > slop) moved = true
            if (!change.pressed) break
        }
        if (!moved && !held && !sparkles.isClaimed(id)) {
            sparkles.burst(down.position, null)
            sound.tap()
        }
    }
}

/** Bounds helper used by the launch animation. */
fun LayoutCoordinates.rootBounds(): Rect = Rect(localToRoot(Offset.Zero), size.toSize())

private fun androidx.compose.ui.unit.IntSize.toSize() = Size(width.toFloat(), height.toFloat())
