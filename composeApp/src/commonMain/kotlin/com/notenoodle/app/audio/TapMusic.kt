package com.notenoodle.app.audio

import com.notenoodle.app.model.Instrument
import kotlin.random.Random

/** One step of a little sequence: notes struck together, then a pause before the next step. */
data class SoundStep(val midis: List<Int>, val holdMs: Long, val level: Float = 1f)

/**
 * The playful sound outside the lessons and piano: the lick that plays at launch, and the lick a
 * press-and-hold plays anywhere on the calm screens.
 */
class TapMusic(private val random: Random = Random.Default) {

    /** The lick played last, saved between launches so the next launch opens with a different one. */
    var lastLaunchMode: String? = null

    private val recentLicks = ArrayDeque<String>()

    /** The opening tune: a different well-known lick each launch. */
    fun launchLick(): Lick = nextLick()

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
}
