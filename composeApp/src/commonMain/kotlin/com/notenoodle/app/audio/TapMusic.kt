package com.notenoodle.app.audio

import com.notenoodle.app.model.Instrument
import com.notenoodle.app.model.MIDDLE_C
import kotlin.random.Random

/** One step of a little sequence: notes struck together, then a pause before the next step. */
data class SoundStep(val midis: List<Int>, val holdMs: Long, val level: Float = 1f)

/**
 * The playful sound outside the lessons and piano: a press-and-hold plays an arpeggio of a chord
 * from C major and lands on that chord. (Single taps are silent; the note walk stays here unused.)
 */
class TapMusic(private val random: Random = Random.Default) {
    private val scale = listOf(0, 2, 4, 5, 7, 9, 11)
    /** One octave, C4 up to C5, in C major. */
    private val walk: List<Int> = (0..7).map { MIDDLE_C + 12 * (it / 7) + scale[it % 7] }
    private var pos = 0        // start on C4, heading up
    private var dir = 1

    /** Next tap note: mostly a step, sometimes a skip, turning around at the ends of the range. */
    fun nextNote(): Int {
        val move = listOf(1, 1, 1, 2).random(random) * dir
        var next = pos + move
        if (next > walk.lastIndex || next < 0) { dir = -dir; next = pos + listOf(1, 2).random(random) * dir }
        if (random.nextInt(6) == 0) dir = -dir                                // the odd change of direction
        pos = next.coerceIn(0, walk.lastIndex)
        return walk[pos]
    }

    private fun degree(d: Int): Int = MIDDLE_C + 12 * d.floorDiv(7) + scale[d.mod(7)]

    /** The eight-note scales a launch can open with: the seven modes from C, plus harmonic minor. */
    private val launchModes = listOf(
        "Ionian" to listOf(0, 2, 4, 5, 7, 9, 11, 12),
        "Dorian" to listOf(0, 2, 3, 5, 7, 9, 10, 12),
        "Phrygian" to listOf(0, 1, 3, 5, 7, 8, 10, 12),
        "Lydian" to listOf(0, 2, 4, 6, 7, 9, 11, 12),
        "Mixolydian" to listOf(0, 2, 4, 5, 7, 9, 10, 12),
        "Aeolian" to listOf(0, 2, 3, 5, 7, 8, 10, 12),
        "Locrian" to listOf(0, 1, 3, 5, 6, 8, 10, 12),
        "Harmonic minor" to listOf(0, 2, 3, 5, 7, 8, 11, 12),
    )

    /**
     * The opening scale: a different mode and a different feel every launch. Returns each note
     * with the gap (ms) to wait *before* it, so the Home screen can bounce its pieces in step.
     */
    var lastLaunchMode: String? = null

    /** The opening tune: a different well-known lick each launch. */
    fun launchLick(): Lick = nextLick()

    private val recentLicks = ArrayDeque<String>()

    /** A lick for a launch or a hold: never one of the last few, so a row of holds keeps surprising. */
    fun nextLick(): Lick {
        if (lastLaunchMode != null && recentLicks.isEmpty()) recentLicks.addLast(lastLaunchMode!!)
        val pick = LICKS.filter { it.name !in recentLicks }.random(random)
        recentLicks.addLast(pick.name); while (recentLicks.size > 8) recentLicks.removeFirst()
        lastLaunchMode = pick.name
        return pick
    }

    /** Licks always play on the synth; the lesson sound has no say here. */
    fun nextInstrument(): Instrument = Instrument.PLAYFUL
    var lastLaunchDescription: String = ""

    fun launchScale(): List<Pair<Int, Long>> {
        // never the same mode as last time, and one launch in three runs down the scale instead of up
        val (name, up) = launchModes.filter { it.first != lastLaunchMode }.random(random)
        lastLaunchMode = name
        val descending = random.nextInt(3) == 0
        val steps = if (descending) up.reversed() else up
        val base = listOf(120L, 140L, 160L, 185L, 210L).random(random)
        val feel = random.nextInt(5)
        val n = steps.size
        val gaps = (0 until n).map { i ->
            when (feel) {
                0 -> base                                                             // even
                1 -> if (i % 2 == 0) (base * 1.35).toLong() else (base * 0.65).toLong()  // swung
                2 -> (base * (1.25 - 0.5 * i / (n - 1))).toLong()                     // speeding up
                3 -> (base * (0.8 + 0.6 * i / (n - 1))).toLong()                      // slowing into the top
                else -> if (i % 3 == 0) (base * 1.5).toLong() else (base * 0.75).toLong() // long-short-short lilt
            }
        }
        lastLaunchDescription = "$name, ${listOf("even", "swung", "speeding up", "slowing", "lilt")[feel]}, ${base}ms, ${if (descending) "down" else "up"}"
        // a tiny human wobble on every note, so even the same mode and feel never land identically
        return steps.mapIndexed { i, s -> (MIDDLE_C + s) to (gaps[i] + random.nextLong(-18, 19)).coerceAtLeast(60) }
    }

    /** An arpeggio of a diatonic triad (I, ii, iii, IV, V or vi), then the chord itself. */
    fun arpeggio(): List<SoundStep> {
        val root = listOf(0, 0, 3, 4, 5, 5, 1, 2).random(random)              // I and vi a little more often
        val r = degree(root); val third = degree(root + 2); val fifth = degree(root + 4); val oct = degree(root + 7)
        val up = listOf(r, third, fifth, oct)
        val pattern = when (random.nextInt(6)) {
            0 -> up                                                          // up
            1 -> up.reversed()                                               // down
            2 -> up + up.reversed().drop(1)                                  // up and back
            3 -> listOf(r, fifth, third, oct, fifth, oct + 4)                // broken, reaching up
            4 -> up + listOf(third + 12, fifth + 12, oct + 12)               // two octaves up
            else -> listOf(oct, fifth, third, r, third, fifth)              // down and back up
        }
        // Unhurried, and different every time: a base pace, then either even, swung (long-short),
        // or easing into the chord (each note a touch longer than the last).
        val base = listOf(170L, 210L, 250L, 300L, 340L).random(random)
        val feel = random.nextInt(3)
        val steps = pattern.mapIndexed { i, note ->
            val gap = when (feel) {
                0 -> base
                1 -> if (i % 2 == 0) (base * 1.35).toLong() else (base * 0.7).toLong()
                else -> base + (i * base * 0.12).toLong()
            }
            SoundStep(listOf(note), gap)
        }
        val chord = listOf(r, third, fifth, oct)
        return steps + SoundStep(chord, 1200)
    }
}
