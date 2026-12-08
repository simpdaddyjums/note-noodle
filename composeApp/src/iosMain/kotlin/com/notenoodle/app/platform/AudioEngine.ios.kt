package com.notenoodle.app.audio

import com.notenoodle.app.model.Instrument
import kotlin.math.abs
import kotlin.math.pow
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.Foundation.NSBundle
import platform.Foundation.NSURL

/**
 * Minimal iOS engine: AVAudioPlayer per note from the bundled `samples/<instrument>/<midi>.m4a` (or .mp3)
 * (add the `samples` folder to the Xcode target as a folder reference). The synth falls back to
 * the nearest piano sample until an AVAudioEngine source node is added.
 */
@OptIn(ExperimentalForeignApi::class)
actual class AudioEngine actual constructor() {
    private val players = ArrayList<AVAudioPlayer>()
    private val available: Map<Instrument, List<Int>> = Instrument.entries.filter { it.sampled }.associateWith { inst ->
        (21..108).filter { samplePath(inst, it) != null }
    }

    init {
        AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryPlayback, null)
        AVAudioSession.sharedInstance().setActive(true, null)
    }

    private fun samplePath(inst: Instrument, midi: Int): String? =
        NSBundle.mainBundle.pathForResource("$midi", "m4a", "samples/${inst.id}")
            ?: NSBundle.mainBundle.pathForResource("$midi", "mp3", "samples/${inst.id}")

    private fun nearest(inst: Instrument, midi: Int): Int? = available[inst]?.minByOrNull { abs(it - midi) }

    actual fun preload(instrument: Instrument, midiRange: IntRange) {}
    actual fun isLoaded(instrument: Instrument, midiRange: IntRange): Boolean = true

    actual fun play(instrument: Instrument, midi: Int, volume: Float): Int {
        val inst = if (instrument.sampled) instrument else Instrument.PIANO
        val base = nearest(inst, midi) ?: return 0
        val path = samplePath(inst, base) ?: return 0
        val player = AVAudioPlayer(contentsOfURL = NSURL.fileURLWithPath(path), error = null)
        player.enableRate = true
        player.rate = 2.0.pow((midi - base) / 12.0).toFloat().coerceIn(0.5f, 2f)
        player.volume = volume
        player.prepareToPlay()
        player.play()
        players += player
        if (players.size > 24) players.removeAt(0)
        return players.size
    }

    actual fun stop(handle: Int, fadeMillis: Long) {
        players.getOrNull(handle - 1)?.setVolume(0f, fadeDuration = fadeMillis / 1000.0)
    }

    actual fun fadeOutAll(millis: Long) {
        players.forEach { it.setVolume(0f, fadeDuration = millis / 1000.0) }
        players.clear()
    }

    actual fun release() { players.forEach { it.stop() }; players.clear() }
}
