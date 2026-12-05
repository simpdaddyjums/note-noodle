package com.notenoodle.app.audio

import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechUtterance
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.NSEC_PER_MSEC
import platform.darwin.dispatch_after
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_time

/**
 * iOS speech (written without compiling, like the rest of iosMain). It does not listen for the
 * end of an utterance yet; it estimates the length from the text instead.
 */
actual class Voice actual constructor() {
    private val synth = AVSpeechSynthesizer()

    actual val available: Boolean get() = true

    /** Still speaks [text] with the system voice; playing the bundled [clip] is to do when iOS is built. */
    actual fun speak(clip: String, text: String, volume: Float, onDone: () -> Unit) {
        val u = AVSpeechUtterance.speechUtteranceWithString(text)
        u.rate = 0.42f
        u.pitchMultiplier = 0.9f
        u.volume = volume
        synth.speakUtterance(u)
        val ms = 600L + 90L * text.length
        dispatch_after(dispatch_time(DISPATCH_TIME_NOW, ms * NSEC_PER_MSEC.toLong()), dispatch_get_main_queue()) { onDone() }
    }

    actual fun stop() { synth.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate) }

    actual fun release() { stop() }
}
