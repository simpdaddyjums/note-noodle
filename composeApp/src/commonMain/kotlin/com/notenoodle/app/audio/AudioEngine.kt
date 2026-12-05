package com.notenoodle.app.audio

import com.notenoodle.app.model.Instrument

/**
 * Plays one note on one instrument. Sampled instruments come from `samples/<instrument>/<midi>.mp3`;
 * the synth is rendered on the fly. Platform code decides how.
 */
expect class AudioEngine() {
    /** Warms the cache so the first note of a lesson is not late. */
    fun preload(instrument: Instrument, midiRange: IntRange)
    /** True once every sample [preload] asked for in this range has finished loading. */
    fun isLoaded(instrument: Instrument, midiRange: IntRange): Boolean
    /** Starts a note and returns a handle for [stop], or 0 when there is nothing to stop later. */
    fun play(instrument: Instrument, midi: Int, volume: Float): Int
    /** Fades one note out, for instruments that only sound while the key is held. */
    fun stop(handle: Int, fadeMillis: Long)
    /** Fades every sounding note out over [millis] so the next note starts clean. */
    fun fadeOutAll(millis: Long)
    fun release()
}
