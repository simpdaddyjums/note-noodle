package com.notenoodle.app.audio

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechSynthesizerDelegateProtocol
import platform.AVFAudio.AVSpeechUtterance
import platform.AVFAudio.AVSpeechUtteranceDefaultSpeechRate
import platform.darwin.NSObject

/** The note letters spelled by sound: the iPhone reads a lone "C" as "capital C" and "A" as "uh". */
private val LETTERS = mapOf("A" to "ay", "B" to "bee", "C" to "see", "D" to "dee", "E" to "ee", "F" to "eff", "G" to "gee")
private val LETTER = Regex("\\b([A-G])\\b")

/** "E-flat major" -> "ee flat major". */
internal fun sayable(text: String): String = LETTER.replace(text) { LETTERS.getValue(it.value) }.replace("-", " ")

/** Says the answers with the iPhone's own speech voice, and reports when it has really finished. */
@OptIn(ExperimentalForeignApi::class)
actual class Voice actual constructor() {
    private val synth = AVSpeechSynthesizer()
    private var waiting: (() -> Unit)? = null
    private var current: AVSpeechUtterance? = null

    private val listener = object : NSObject(), AVSpeechSynthesizerDelegateProtocol {
        @ObjCSignatureOverride
        override fun speechSynthesizer(synthesizer: AVSpeechSynthesizer, didFinishSpeechUtterance: AVSpeechUtterance) = finished(didFinishSpeechUtterance)

        @ObjCSignatureOverride
        override fun speechSynthesizer(synthesizer: AVSpeechSynthesizer, didCancelSpeechUtterance: AVSpeechUtterance) = finished(didCancelSpeechUtterance)
    }

    init {
        synth.delegate = listener
        // The app's own audio session (set up by AudioEngine) already allows playback in the background.
        synth.usesApplicationAudioSession = true
    }

    private fun finished(u: AVSpeechUtterance) {
        if (u !== current) return
        current = null
        val done = waiting
        waiting = null
        done?.invoke()
    }

    actual val available: Boolean get() = true

    actual fun speak(text: String, volume: Float, onDone: () -> Unit) {
        stop()
        val u = AVSpeechUtterance.speechUtteranceWithString(sayable(text))
        u.voice = AVSpeechSynthesisVoice.voiceWithLanguage("en-US")
        // a little slower and lower than normal, like the Android voice
        u.rate = AVSpeechUtteranceDefaultSpeechRate * 0.9f
        u.pitchMultiplier = 0.92f
        u.volume = volume.coerceIn(0f, 1f)
        current = u
        waiting = onDone
        synth.speakUtterance(u)
    }

    actual fun stop() {
        current = null
        waiting = null
        if (synth.speaking) synth.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
    }

    actual fun release() { stop() }
}
