package com.notenoodle.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors
import kotlin.math.abs
import kotlinx.coroutines.delay

/**
 * One note to write on the staff: what it sounds like, how it is spelled ("E♭"), and its colour.
 * A [hidden] note is the one still to be guessed: it shows as a dashed "?" bubble on the middle line.
 */
data class StaffNote(val midi: Int, val name: String, val color: Color, val hidden: Boolean = false)

private enum class Clef { TREBLE, BASS }

private val LETTERS = "CDEFGAB"
private val LETTER_PC = intArrayOf(0, 2, 4, 5, 7, 9, 11)

/** Where a note sits on a staff: its letter step counted from C0 (C4 is 28), and its accidental. */
private class Placed(val step: Int, val accidental: Int)

private fun place(n: StaffNote): Placed {
    val letter = LETTERS.indexOf(n.name.first()).coerceAtLeast(0)
    val accidental = when { '♯' in n.name -> 1; '♭' in n.name -> -1; else -> 0 }
    // The letter's own octave: B♯ and C♭ belong to the octave their letter is in, not their sound.
    val octave = (n.midi - accidental - LETTER_PC[letter]).floorDiv(12) - 1
    return Placed(octave * 7 + letter, accidental)
}

/** The step of each clef's bottom line: E4 for treble, G2 for bass. */
private fun Clef.bottom(): Int = if (this == Clef.TREBLE) 4 * 7 + 2 else 2 * 7 + 4

/** How far past the staff a note may sit (in steps, three ledger lines) before it is written an octave nearer with 8va or 8vb. */
private const val MAX_OUTSIDE = 6

/**
 * A friendly five-line staff: a grape clef and round note bubbles in each note's own colour, with
 * sharps and flats, ledger lines, and "8va" or "15ma" for notes far off the staff. Each note drops in
 * with a bounce when it first appears (a hidden note turning into a real one drops in on its own),
 * and a note in [glowing] swells a little while it sounds.
 */
@Composable
fun Staff(notes: List<StaffNote>, modifier: Modifier = Modifier, height: Dp = 100.dp, glowing: Set<Int> = emptySet()) {
    val c = colors
    val clefPaths = remember { mapOf(Clef.TREBLE to PathParser().parsePathString(G_CLEF_PATH).toPath(), Clef.BASS to PathParser().parsePathString(F_CLEF_PATH).toPath()) }
    val sharp = remember { PathParser().parsePathString(SHARP_PATH).toPath() }
    val flat = remember { PathParser().parsePathString(FLAT_PATH).toPath() }
    val measurer = rememberTextMeasurer()
    val octaveStyle = Type.bold(11, 14)
    // Bass clef only when every note is low enough to read more easily there.
    val shown = notes.filter { !it.hidden }
    val clef = if (shown.isNotEmpty() && shown.maxOf { it.midi } < 60 && shown.minOf { it.midi } < 55) Clef.BASS else Clef.TREBLE

    // Keyed per note, so revealing one note bounces in just that note.
    val drops = notes.mapIndexed { i, n ->
        key(i, n) {
            val a = remember { Animatable(0f) }
            LaunchedEffect(Unit) { delay(110L * i); a.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 320f)) }
            a
        }
    }
    val glows: List<State<Float>> = notes.map { n -> animateFloatAsState(if (n.midi in glowing) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 400f), label = "staffGlow") }
    Canvas(
        modifier.fillMaxWidth().height(height).semantics { contentDescription = "On the staff: " + notes.joinToString(", then ") { if (it.hidden) "a note to guess" else it.name } },
    ) {
        val sp = size.height / 9f                      // one staff space; room for two ledger lines each way
        val bottom = size.height / 2f + 2f * sp
        val line = c.muted.copy(alpha = 0.45f)
        val lineW = sp * 0.13f
        val clefW = 3.4f * sp
        val left = sp * 0.4f
        for (k in 0..4) drawLine(line, Offset(left, bottom - k * sp), Offset(size.width - left, bottom - k * sp), lineW, StrokeCap.Round)
        val clefLine = if (clef == Clef.TREBLE) bottom - sp else bottom - 3f * sp
        translate(left + sp * 0.5f, clefLine) { scale(sp, sp, Offset.Zero) { drawPath(clefPaths.getValue(clef), c.grape) } }

        // The notes sit centred in the room after the clef, a comfortable gap apart.
        val room = size.width - left - (left + clefW)
        val gap = (room / notes.size.coerceAtLeast(1)).coerceAtMost(7f * sp)
        val start = left + clefW + (room - gap * notes.size) / 2f
        notes.forEachIndexed { i, n ->
            val t = drops[i].value
            if (n.hidden) {
                val x = start + gap * (i + 0.5f)
                val y = bottom - 2f * sp - (1f - t) * 3f * sp
                val r = sp * 0.72f * (0.4f + 0.6f * t)
                val a = t.coerceIn(0f, 1f)
                drawCircle(c.track.copy(alpha = a), r, Offset(x, y))
                drawCircle(c.grape.copy(alpha = 0.8f * a), r, Offset(x, y), style = Stroke(sp * 0.16f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(sp * 0.34f, sp * 0.26f))))
                val q = measurer.measure("?", octaveStyle.copy(color = c.grape, fontSize = (sp * 1.15f).toSp(), lineHeight = (sp * 1.3f).toSp()))
                drawText(q, topLeft = Offset(x - q.size.width / 2f, y - q.size.height / 2f), alpha = a)
                return@forEachIndexed
            }
            val p = place(n)
            var step = p.step - clef.bottom()       // 0 is the bottom line, 8 the top line
            var shift = 0
            while (step > 8 + MAX_OUTSIDE) { step -= 7; shift++ }
            while (step < -MAX_OUTSIDE) { step += 7; shift-- }
            val x = start + gap * (i + 0.5f)
            val y = bottom - step * sp / 2f
            val g = glows[i].value
            // ledger lines first, so the note bubble sits on top of them
            val ledger = line.copy(alpha = line.alpha * t.coerceIn(0f, 1f))
            var l = -2
            while (l >= step) { drawLine(ledger, Offset(x - 1.1f * sp, bottom - l * sp / 2f), Offset(x + 1.1f * sp, bottom - l * sp / 2f), lineW, StrokeCap.Round); l -= 2 }
            l = 10
            while (l <= step) { drawLine(ledger, Offset(x - 1.1f * sp, bottom - l * sp / 2f), Offset(x + 1.1f * sp, bottom - l * sp / 2f), lineW, StrokeCap.Round); l += 2 }
            bubble(x, y - (1f - t) * 3f * sp, sp * 0.72f * (0.4f + 0.6f * t) * (1f + 0.18f * g), n.color, t)
            if (p.accidental != 0) {
                val glyph = if (p.accidental > 0) sharp else flat
                translate(x - 2.2f * sp, y) { scale(sp, sp, Offset.Zero) { drawPath(glyph, c.ink.copy(alpha = c.ink.alpha * t.coerceIn(0f, 1f))) } }
            }
            if (shift != 0) {
                val label = (if (abs(shift) == 1) "8" else "15") + (if (shift > 0) "va" else "vb")
                val m = measurer.measure(label, octaveStyle.copy(color = c.muted))
                val ly = if (shift > 0) y - 1.6f * sp - m.size.height else y + 1.6f * sp
                drawText(m, topLeft = Offset(x - m.size.width / 2f, ly), alpha = t.coerceIn(0f, 1f))
            }
        }
    }
}

/** A round note bubble that springs in as [t] goes from 0 to 1. */
private fun DrawScope.bubble(x: Float, y: Float, r: Float, color: Color, t: Float) {
    drawCircle(color.copy(alpha = t.coerceIn(0f, 1f)), r.coerceAtLeast(0f), Offset(x, y))
}
