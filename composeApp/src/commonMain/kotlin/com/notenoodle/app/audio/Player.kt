package com.notenoodle.app.audio

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.notenoodle.app.model.Instrument
import com.notenoodle.app.model.MIDDLE_C
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Which part of "first note, second note, both together" is sounding right now. 0 = idle. */
enum class PlayPhase { IDLE, FIRST, SECOND, TOGETHER }

/** Sequences the two-note question over the raw [AudioEngine] and exposes the current phase. */
class Player(
    private val engine: AudioEngine,
    private val scope: CoroutineScope,
    private val volume: () -> Float,
    private val gapMillis: () -> Long,
) {
    var phase by mutableStateOf(PlayPhase.IDLE)
        private set

    /** True from the first note of a [playPair] until its last repeat has finished or it was stopped. */
    var playing by mutableStateOf(false)
        private set

    /** Notes currently sounding from taps, holds and the launch scale, for anything that wants to light up. */
    var sounding by mutableStateOf<Set<Int>>(emptySet())
        private set

    /** Plays a note and marks it as sounding for a moment. */
    fun noteLit(instrument: Instrument, midi: Int, millis: Long = 280, level: Float? = null) {
        val handle = engine.play(instrument, midi, level ?: volume())
        scope.launch {
            sounding = sounding + midi
            delay(millis)
            sounding = sounding - midi
            // a flute would otherwise keep blowing for its whole sample; let it go with the flash
            if (instrument.sustains && handle != 0) engine.stop(handle, 160)
        }
    }

    private var job: Job? = null
    private var seqJob: Job? = null

    /** A tapped note. Blown instruments get a short, clean length instead of their whole sample. */
    fun note(instrument: Instrument, midi: Int, millis: Long = 650) {
        val h = engine.play(instrument, midi, volume())
        if (instrument.sustains && h != 0) scope.launch { delay(millis); engine.stop(h, 160) }
    }

    /** Key down on the free piano: returns a handle so [noteUp] can end a sustaining note. */
    fun noteDown(instrument: Instrument, midi: Int): Int = engine.play(instrument, midi, volume())

    fun noteUp(instrument: Instrument, handle: Int, heldMs: Long = Long.MAX_VALUE) {
        if (!instrument.sustains || handle == 0) return
        val wait = (MIN_SUSTAIN_MS - heldMs).coerceAtLeast(0)
        if (wait == 0L) engine.stop(handle, 160) else scope.launch { delay(wait); engine.stop(handle, 160) }
    }

    /**
     * Plays C and the note [semis] above it (or the other way round when [reverse]),
     * then both together. [octave] shifts both notes by −12, 0 or +12.
     */
    /** [instrument] plays C; [instrument2] plays the other note (defaults to the same). */
    fun playPair(semis: Int, reverse: Boolean, octave: Int, instrument: Instrument, times: Int = 1, instrument2: Instrument = instrument, onDone: () -> Unit = {}) {
        stop()
        val base = MIDDLE_C + octave
        val first = if (reverse) base + semis else base
        val firstInst = if (reverse) instrument2 else instrument
        val second = if (reverse) base else base + semis
        val secondInst = if (reverse) instrument else instrument2
        val gap = gapMillis()
        playing = true
        job = scope.launch {
            repeat(times.coerceIn(1, 5)) { round ->
                if (round > 0) { phase = PlayPhase.IDLE; delay(650) }        // a breath between repeats
                // Each note is faded out as the next begins, so "first, second, together" stays three
                // distinct events instead of the first note ringing under the second.
                engine.fadeOutAll(FADE_MS)
                phase = PlayPhase.FIRST
                engine.play(firstInst, first, volume())
                delay(gap)
                engine.fadeOutAll(FADE_MS)
                delay(FADE_MS)
                phase = PlayPhase.SECOND
                engine.play(secondInst, second, volume())
                delay(gap)
                engine.fadeOutAll(FADE_MS)
                delay(FADE_MS)
                phase = PlayPhase.TOGETHER
                engine.play(instrument, base, volume())
                engine.play(instrument2, base + semis, volume())
                delay(1100)
                // a flute would keep blowing for its whole sample; end the chord where the phrase ends
                if (instrument.sustains || instrument2.sustains) engine.fadeOutAll(220)
            }
            phase = PlayPhase.IDLE
            playing = false
            onDone()
        }
    }

    /** Plays a little sequence (arpeggio, scale run); a new one replaces the previous. */
    fun playSequence(steps: List<SoundStep>, instrument: Instrument, level: Float? = null, loop: Boolean = false) {
        seqJob?.cancel()
        seqJob = scope.launch {
            try {
                do for (s in steps) {
                    val handles = s.midis.map { engine.play(instrument, it, ((level ?: volume()) * s.level).coerceIn(0f, 1f)) }
                    sounding = s.midis.toSet()
                    delay(s.holdMs)
                    if (instrument.sustains) handles.forEach { if (it != 0) engine.stop(it, 140) }
                } while (loop)
            } finally {
                sounding = emptySet()
            }
        }
    }

    /**
     * Like [playSequence], but first waits (briefly) for the instrument's samples, so a lick on a
     * sound that has not played yet starts cleanly instead of dropping its first notes.
     */
    fun playSequenceLoaded(steps: List<SoundStep>, instrument: Instrument, level: Float? = null, loop: Boolean = false) {
        seqJob?.cancel()
        val midis = steps.flatMap { it.midis }
        seqJob = scope.launch {
            if (midis.isNotEmpty()) awaitLoaded(instrument, midis.min()..midis.max())
            try {
                do for (s in steps) {
                    val handles = s.midis.map { engine.play(instrument, it, ((level ?: volume()) * s.level).coerceIn(0f, 1f)) }
                    sounding = s.midis.toSet()
                    delay(s.holdMs)
                    if (instrument.sustains) handles.forEach { if (it != 0) engine.stop(it, 140) }
                } while (loop)
            } finally {
                sounding = emptySet()
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        phase = PlayPhase.IDLE
        playing = false
    }

    /** Silences everything that is sounding, with a short fade. */
    fun hush() {
        stop()
        seqJob?.cancel(); seqJob = null
        engine.fadeOutAll(FADE_MS)
    }

    private companion object {
        const val FADE_MS = 70L
        const val MIN_SUSTAIN_MS = 180L
    }

    fun preload(instrument: Instrument, range: IntRange = (MIDDLE_C - 12)..(MIDDLE_C + 24)) {
        engine.preload(instrument, range)
    }

    /** The instruments a lesson will play, over every lesson octave, loaded before its first question. */
    fun preloadForLesson(instruments: Collection<Instrument>) {
        instruments.distinct().forEach { engine.preload(it, (MIDDLE_C - 12)..(MIDDLE_C + 36)) }
    }

    /** Waits (briefly) until the notes in [range] can play without a decode delay. */
    suspend fun awaitLoaded(instrument: Instrument, range: IntRange, maxWaitMs: Long = 1500) {
        engine.preload(instrument, range)
        val start = kotlin.time.TimeSource.Monotonic.markNow()
        while (!engine.isLoaded(instrument, range) && start.elapsedNow().inWholeMilliseconds < maxWaitMs) delay(25)
    }
}
