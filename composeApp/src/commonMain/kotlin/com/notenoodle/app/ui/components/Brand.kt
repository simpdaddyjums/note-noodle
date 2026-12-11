package com.notenoodle.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// ---------------------------------------------------------------------------------------------
// The twist logo: a pink and a sky noodle crossing on a white tile (the card colour in the app's dark mode),
// a deep indigo wherever the pink passes over the sky (the two colours multiplied). Drawn in a 100-unit space, rotated -35° about (50,51).
// ---------------------------------------------------------------------------------------------

private fun noodlePath(top: Boolean): Path = Path().apply {
    if (top) { moveTo(18f, 40f); cubicTo(32f, 40f, 36f, 62f, 50f, 62f); cubicTo(64f, 62f, 68f, 40f, 82f, 40f) }
    else { moveTo(18f, 62f); cubicTo(32f, 62f, 36f, 40f, 50f, 40f); cubicTo(64f, 40f, 68f, 62f, 82f, 62f) }
}

/** The filled outline of a stroked path (round caps), so another drawing can be clipped to it. */
private fun strokeOutline(measure: PathMeasure, from: Float, to: Float, width: Float): Path {
    val r = width / 2f
    val n = 48
    val centre = ArrayList<Offset>(n + 1); val tang = ArrayList<Offset>(n + 1)
    for (i in 0..n) {
        val d = from + (to - from) * i / n
        centre += measure.getPosition(d)
        val t = measure.getTangent(d); val l = hypot(t.x, t.y).coerceAtLeast(1e-4f)
        tang += Offset(t.x / l, t.y / l)
    }
    val left = centre.indices.map { Offset(centre[it].x - tang[it].y * r, centre[it].y + tang[it].x * r) }
    val right = centre.indices.map { Offset(centre[it].x + tang[it].y * r, centre[it].y - tang[it].x * r) }
    fun cap(c: Offset, t: Offset, sign: Float): List<Offset> {
        val a0 = atan2(t.x, -t.y)
        return (1 until 12).map { k -> val a = a0 + sign * PI.toFloat() * k / 12f; Offset(c.x + cos(a) * r, c.y + sin(a) * r) }
    }
    val poly = left + cap(centre.last(), tang.last(), -1f) + right.reversed() + cap(centre.first(), tang.first(), 1f)
    return Path().apply { poly.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; close() }
}

/** Where the pink noodle passes over the sky: pink × sky. */
private val LOGO_OVERLAP = androidx.compose.ui.graphics.Color(0xFF494BB9)

private fun easeInOut(t: Float): Float { val x = t.coerceIn(0f, 1f); return x * x * (3f - 2f * x) }
private fun window(t: Float, a: Float, b: Float): Float = easeInOut((t - a) / (b - a))

/**
 * Draws the logo at [progress] 0..1 of its entrance. The tile fades up; the red noodle slithers in
 * from the left and the blue from the right, each sliding along its own path as it draws on, with
 * a small decaying wriggle; the grape overlap fades up once both are home. At 1 it is the finished logo.
 */
fun DrawScope.drawTwistLogo(progress: Float, box: Size, topLeft: Offset = Offset.Zero, tile: Color = Brand.White) {
    val p = progress.coerceIn(0f, 1f)
    val s = box.minDimension / 100f
    val tileIn = window(p, 0f, 0.3f)
    val redT = window(p, 0.08f, 0.78f)
    val blueT = window(p, 0.22f, 0.92f)
    val grapeA = window(p, 0.84f, 1f)
    translate(topLeft.x, topLeft.y) {
        drawRoundRect(tile.copy(alpha = tileIn), Offset.Zero, Size(100f * s, 100f * s), CornerRadius(22.4f * s))
        rotate(-35f, pivot = Offset(50f * s, 51f * s)) {
            scale(s, s, pivot = Offset.Zero) {
                val w = 14f
                val red = noodlePath(true); val blue = noodlePath(false)
                val mr = PathMeasure().apply { setPath(red, false) }
                val mb = PathMeasure().apply { setPath(blue, false) }
                val stroke = Stroke(width = w, cap = StrokeCap.Round)
                // red: head leads from the left end; the whole strand slides forward as it reveals
                val redSeg = Path(); mr.getSegment(0f, mr.length * redT, redSeg, true)
                val redSlide = -(1f - redT) * 26f
                val redWig = sin(redT * PI.toFloat() * 2.5f) * (1f - redT) * 3f
                // blue: head leads from the right end, sliding the other way
                val blueSeg = Path(); mb.getSegment(mb.length * (1f - blueT), mb.length, blueSeg, true)
                val blueSlide = (1f - blueT) * 26f
                val blueWig = -sin(blueT * PI.toFloat() * 2.5f) * (1f - blueT) * 3f
                if (redT > 0f) translate(redSlide, redWig) { drawPath(redSeg, Brand.Pink.copy(alpha = window(p, 0.08f, 0.3f)), style = stroke) }
                if (blueT > 0f) translate(blueSlide, blueWig) { drawPath(blueSeg, Brand.Sky.copy(alpha = window(p, 0.22f, 0.45f)), style = stroke) }
                if (grapeA > 0f) {
                    clipPath(strokeOutline(mr, 0f, mr.length, w)) { drawPath(blue, LOGO_OVERLAP.copy(alpha = grapeA), style = stroke) }
                }
            }
        }
    }
}

@Composable
fun TwistLogo(progress: Float, size: Dp, modifier: Modifier = Modifier) {
    // in the app the tile follows the theme: white on light, the card colour on dark (the app icon stays white)
    val tile = colors.surface
    Canvas(modifier.size(size)) { drawTwistLogo(progress, this.size, tile = tile) }
}

// ---------------------------------------------------------------------------------------------
// Overlapping circles: the lens where two circles meet takes a third colour.
// ---------------------------------------------------------------------------------------------

/** Draws [fill] at [c]/[r]; where it lies inside [inside] (centre/radius), draws [insideFill] instead. */
fun DrawScope.drawLensCircle(c: Offset, r: Float, fill: Color, inside: Pair<Offset, Float>? = null, insideFill: Color = fill) {
    drawCircle(fill, r, c)
    if (inside != null && insideFill != fill) {
        val clip = Path().apply { addOval(Rect(inside.first.x - inside.second, inside.first.y - inside.second, inside.first.x + inside.second, inside.first.y + inside.second)) }
        clipPath(clip) { drawCircle(insideFill, r, c) }
    }
}

/**
 * The paired note circles: first note on the left, second on the right, overlapping
 * by a lens that shows [lens]. Rings mark which is sounding; a dashed outline marks the unknown.
 */
@Composable
fun PairCircles(
    leftFill: Color, rightFill: Color, lens: Color,
    leftText: String, rightText: String, leftFg: Color, rightFg: Color,
    ring1: Boolean, ring2: Boolean,
    leftDashed: Boolean = false, rightDashed: Boolean = false,
    radius: Dp = 28.dp, gap: Dp = 40.dp,
    modifier: Modifier = Modifier,
    textSize: Int = 17,
) {
    val c = colors
    val w = radius * 2 + gap
    val h = radius * 2 + 8.dp
    // A sounding note swells its circle a little and brightens it, springing back when it stops.
    val lit1 by animateFloatAsState(if (ring1) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 700f), label = "lit1")
    val lit2 by animateFloatAsState(if (ring2) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 700f), label = "lit2")
    Box(modifier.size(w, h)) {
        Canvas(Modifier.size(w, h)) {
            val r = radius.toPx(); val cy = size.height / 2f
            val r1 = r * (1f + 0.12f * lit1); val r2 = r * (1f + 0.12f * lit2)
            val l = Offset(r + 4.dp.toPx(), cy); val rt = Offset(r + 4.dp.toPx() + gap.toPx(), cy)
            val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
            val fill1 = lerp(leftFill, Brand.White, 0.28f * lit1); val fill2 = lerp(rightFill, Brand.White, 0.28f * lit2)
            drawCircle(fill1, r1, l)
            if (leftDashed) drawCircle(c.line, r1 - 1.5f.dp.toPx(), l, style = Stroke(3.dp.toPx(), pathEffect = dash))
            drawCircle(fill2, r2, rt)
            if (rightDashed) drawCircle(c.line, r2 - 1.5f.dp.toPx(), rt, style = Stroke(3.dp.toPx(), pathEffect = dash))
            val clip = Path().apply { addOval(Rect(l.x - r1, l.y - r1, l.x + r1, l.y + r1)) }
            clipPath(clip) { drawCircle(lerp(lens, Brand.White, 0.28f * maxOf(lit1, lit2)), r2, rt) }
        }
        // labels sit in the outer halves so the lens stays clean
        Box(Modifier.align(Alignment.CenterStart).size(radius * 2 - 12.dp, h), contentAlignment = Alignment.Center) { Text(leftText, style = Type.bold(textSize, textSize + 4), color = leftFg) }
        Box(Modifier.align(Alignment.CenterEnd).size(radius * 2 - 12.dp, h), contentAlignment = Alignment.Center) { Text(rightText, style = Type.bold(textSize, textSize + 4), color = rightFg) }
    }
}

/** The partner disc and lens colour paired with [primary] (coral + sunshine make orange, sky + coral make grape). */
fun lensPartners(primary: Color): Pair<Color, Color> = when (primary) {
    Brand.Coral -> Brand.Sunshine to Brand.Orange
    Brand.Sunshine -> Brand.Coral to Brand.Orange
    Brand.Sky -> Brand.Coral to Brand.Grape
    Brand.Mint -> Brand.Sky to Brand.Teal
    Brand.Lilac -> Brand.Pink to Brand.Grape
    Brand.Orange -> Brand.Sunshine to Brand.Coral
    Brand.Pink -> Brand.Lilac to Brand.Grape
    else -> Brand.Sunshine to Brand.Orange
}

/**
 * A badge made of two overlapping discs, the lens between them in a third colour, with [content]
 * (a number, an icon) centred on the lens. [content] receives a foreground that reads on the lens.
 */
@Composable
fun LensDisc(primary: Color, size: Dp, modifier: Modifier = Modifier, pair: Pair<Color, Color>? = null, content: @Composable (fg: Color) -> Unit) {
    val (partner, lens) = pair ?: lensPartners(primary)
    val fg = if (lens == Brand.Grape || lens == Brand.Teal) Brand.White else Brand.Grape
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val r = this.size.width * 0.36f; val cy = this.size.height / 2f
            val l = Offset(this.size.width * 0.36f, cy); val rt = Offset(this.size.width * 0.64f, cy)
            drawCircle(primary, r, l)
            drawLensCircle(rt, r, partner, inside = l to r, insideFill = lens)
        }
        content(fg)
    }
}
