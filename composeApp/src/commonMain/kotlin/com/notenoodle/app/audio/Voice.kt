package com.notenoodle.app.audio

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * The calm voice that names a note in Auto mode. Every answer and every "key and scale" title is a
 * recorded clip in `samples/voice/<clip>.m4a` (built by tools/build_voice.py). If a clip is missing
 * the phone's own text-to-speech says the text instead, so nothing is ever silent.
 */
expect class Voice() {
    /** True when the clips are bundled, or once the phone's speech engine is ready as a stand-in. */
    val available: Boolean
    /** Plays [clip], or speaks [text] if there is no such clip; [onDone] is called when it has finished. */
    fun speak(clip: String, text: String, volume: Float, onDone: () -> Unit)
    fun stop()
    fun release()
}

/** Says a clip and waits until the voice has finished, or [maxMs] at most. */
suspend fun Voice.say(clip: String, text: String, volume: Float, maxMs: Long = 6000) {
    if (!available) return
    withTimeoutOrNull(maxMs) {
        suspendCancellableCoroutine<Unit> { cont ->
            speak(clip, text, volume) { if (cont.isActive) cont.resume(Unit) }
            cont.invokeOnCancellation { stop() }
        }
    }
}
