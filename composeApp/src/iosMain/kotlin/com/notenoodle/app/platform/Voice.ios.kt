package com.notenoodle.app.audio

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisIPANotationAttribute
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechSynthesizerDelegateProtocol
import platform.AVFAudio.AVSpeechUtterance
import platform.AVFAudio.AVSpeechUtteranceDefaultSpeechRate
import platform.Foundation.NSAttributedString
import platform.Foundation.NSMakeRange
import platform.Foundation.NSMutableAttributedString
import platform.Foundation.addAttribute
import platform.Foundation.create
import platform.darwin.NSObject

/**
 * How each note letter is said, in IPA. The iPhone reads a lone "C" as "capital C", "A" as the word
 * "a", and respellings like "ay" as "eye", so each letter gets its exact pronunciation instead.
 */
private val LETTER_IPA = mapOf('A' to "eɪ", 'B' to "bi", 'C' to "si", 'D' to "di", 'E' to "i", 'F' to "ɛf", 'G' to "dʒi")
private val LETTER = Regex("\\b[A-G]\\b")

/** "E-flat major" said as "E flat major", with the E pronounced as the letter. */
@OptIn(ExperimentalForeignApi::class)
private fun sayable(text: String): NSAttributedString {
    val plain = text.replace("-", " ")
    val out = NSMutableAttributedString.create(string = plain)
    LETTER.findAll(plain).forEach { m ->
        out.addAttribute(AVSpeechSynthesisIPANotationAttribute, LETTER_IPA.getValue(m.value[0]), NSMakeRange(m.range.first.toULong(), 1u))
    }
    return out
}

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
        val u = AVSpeechUtterance(attributedString = sayable(text))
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
