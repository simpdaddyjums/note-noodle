package com.notenoodle.app.audio

import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The calm voice that names a note in Auto mode: the phone's own text-to-speech voice.
 */
expect class Voice() {
    /** True once the speech voice is ready. */
    val available: Boolean
    /** Speaks [text]; [onDone] is called when it has finished. */
    fun speak(text: String, volume: Float, onDone: () -> Unit)
    fun stop()
    fun release()
}

/** Says [text] and waits until the voice has finished, or [maxMs] at most. */
suspend fun Voice.say(text: String, volume: Float, maxMs: Long = 6000) {
    if (!available) return
    withTimeoutOrNull(maxMs) {
        suspendCancellableCoroutine<Unit> { cont ->
            speak(text, volume) { if (cont.isActive) cont.resume(Unit) }
            cont.invokeOnCancellation { stop() }
        }
    }
}
