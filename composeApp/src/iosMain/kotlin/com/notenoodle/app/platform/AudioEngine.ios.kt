package com.notenoodle.app.audio

import com.notenoodle.app.model.Instrument
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.get
import kotlinx.cinterop.set
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioFile
import platform.AVFAudio.AVAudioFormat
import platform.AVFAudio.AVAudioPCMBuffer
import platform.AVFAudio.AVAudioPlayerNode
import platform.AVFAudio.AVAudioPlayerNodeBufferInterrupts
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioUnitVarispeed
import platform.AVFAudio.setActive
import platform.Foundation.NSBundle
import platform.Foundation.NSURL
import platform.darwin.DISPATCH_QUEUE_PRIORITY_DEFAULT
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.NSEC_PER_MSEC
import platform.darwin.dispatch_after
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_global_queue
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_time

private const val RATE = 44100.0
private const val VOICES = 16
private const val MAX_SHIFT = 3

/**
 * The iOS sound engine, matching the Android one: sampled instruments from the bundled
 * `samples/<instrument>/<midi>.m4a`, loaded into memory once; a note with no sample of its own uses
 * the nearest one, pitch-shifted by playback speed; the synth is rendered on the fly.
 * Sixteen voices (a player and a varispeed each) feed one AVAudioEngine.
 */
@OptIn(ExperimentalForeignApi::class)
actual class AudioEngine actual constructor() {
    private val engine = AVAudioEngine()
    /** Every sample is mono 44.1 kHz; the synth renders the same. */
    private val format = AVAudioFormat(standardFormatWithSampleRate = RATE, channels = 1u)

    private class Voice(val player: AVAudioPlayerNode, val speed: AVAudioUnitVarispeed) {
        /** Bumped whenever the voice is reused, so a late stop() can't cut off the next note. */
        var generation = 0
    }

    private val voices = List(VOICES) { Voice(AVAudioPlayerNode(), AVAudioUnitVarispeed()) }
    private var nextVoice = 0

    /** Midis that have a sample, per instrument, sorted. */
    private val available: Map<Instrument, List<Int>> = Instrument.entries.filter { it.sampled }.associateWith { inst ->
        (0..127).filter { path(inst, it) != null }
    }
    /** Decoded samples, "piano/60" -> buffer. Only touched on the main thread. */
    private val buffers = HashMap<String, AVAudioPCMBuffer>()
    private val loading = HashSet<String>()
    private val synthCache = HashMap<Int, AVAudioPCMBuffer>()

    init {
        val session = AVAudioSession.sharedInstance()
        session.setCategory(AVAudioSessionCategoryPlayback, error = null)
        session.setActive(true, error = null)
        voices.forEach { v ->
            engine.attachNode(v.player)
            engine.attachNode(v.speed)
            engine.connect(v.player, to = v.speed, format = format)
            engine.connect(v.speed, to = engine.mainMixerNode, format = format)
        }
        engine.prepare()
        start()
    }

    /** Starts the engine, or restarts it after a phone call or another app took the sound. */
    private fun start(): Boolean {
        if (engine.running) return true
        AVAudioSession.sharedInstance().setActive(true, error = null)
        return engine.startAndReturnError(null)
    }

    private fun path(inst: Instrument, midi: Int): String? =
        NSBundle.mainBundle.pathForResource("$midi", "m4a", "samples/${inst.id}")

    private fun load(inst: Instrument, midi: Int): AVAudioPCMBuffer? {
        val p = path(inst, midi) ?: return null
        val file = AVAudioFile(forReading = NSURL.fileURLWithPath(p), error = null)
        val buf = AVAudioPCMBuffer(pCMFormat = file.processingFormat, frameCapacity = file.length.toUInt()) ?: return null
        return if (file.readIntoBuffer(buf, error = null)) buf else null
    }

    /**
     * Picks the sample for [midi]: notes more than [MAX_SHIFT] semitones outside the recorded range
     * move by whole octaves into range first, as on Android.
     */
    private fun resolve(inst: Instrument, midi: Int): Pair<Int, Int>? {
        val midis = available[inst].orEmpty()
        if (midis.isEmpty()) return null
        var m = midi
        while (m < midis.first() - MAX_SHIFT) m += 12
        while (m > midis.last() + MAX_SHIFT) m -= 12
        val base = midis.minByOrNull { abs(it - m) } ?: return null
        return base to m
    }

    actual fun preload(instrument: Instrument, midiRange: IntRange) {
        if (!instrument.sampled) { midiRange.forEach { synth(it) }; return }
        val wanted = midiRange.mapNotNull { resolve(instrument, it)?.first }.distinct()
            .map { "${instrument.id}/$it" to it }.filter { (key, _) -> key !in buffers && key !in loading }
        if (wanted.isEmpty()) return
        wanted.forEach { loading += it.first }
        // decode off the main thread, then hand the buffers back to it
        dispatch_async(dispatch_get_global_queue(DISPATCH_QUEUE_PRIORITY_DEFAULT.toLong(), 0u)) {
            val done = wanted.map { (key, midi) -> key to load(instrument, midi) }
            dispatch_async(dispatch_get_main_queue()) {
                done.forEach { (key, buf) -> loading -= key; if (buf != null) buffers[key] = buf }
            }
        }
    }

    actual fun isLoaded(instrument: Instrument, midiRange: IntRange): Boolean {
        if (!instrument.sampled) return true
        return midiRange.mapNotNull { resolve(instrument, it)?.first }.distinct().all { "${instrument.id}/$it" in buffers }
    }

    actual fun play(instrument: Instrument, midi: Int, volume: Float): Int {
        val vol = volume.coerceIn(0f, 1f)
        if (!instrument.sampled) return start(synth(midi), 1f, vol)
        val (base, target) = resolve(instrument, midi) ?: return start(synth(midi), 1f, vol)
        val key = "${instrument.id}/$base"
        val buf = buffers[key] ?: load(instrument, base)?.also { buffers[key] = it } ?: return start(synth(midi), 1f, vol)
        val speed = 2.0.pow((target - base) / 12.0).toFloat().coerceIn(0.5f, 2f)
        return start(buf, speed, vol)
    }

    /** Plays [buf] on the next voice and returns a handle: voice number and generation together. */
    private fun start(buf: AVAudioPCMBuffer, speed: Float, volume: Float): Int {
        if (!start()) return 0
        val index = nextVoice
        nextVoice = (nextVoice + 1) % VOICES
        val v = voices[index]
        v.generation++
        v.player.stop()
        v.player.setVolume(volume)
        v.speed.rate = speed
        v.player.scheduleBuffer(buf, atTime = null, options = AVAudioPlayerNodeBufferInterrupts, completionHandler = null)
        v.player.play()
        return v.generation * VOICES + index + 1
    }

    private fun fade(v: Voice, generation: Int, millis: Long) {
        val from = v.player.volume
        val steps = 6
        for (k in 1..steps) {
            after(millis * k / steps) {
                if (v.generation != generation) return@after
                if (k == steps) v.player.stop() else v.player.setVolume(from * (1f - k / steps.toFloat()))
            }
        }
    }

    actual fun stop(handle: Int, fadeMillis: Long) {
        if (handle <= 0) return
        val index = (handle - 1) % VOICES
        val generation = (handle - 1) / VOICES
        val v = voices[index]
        if (v.generation == generation) fade(v, generation, fadeMillis)
    }

    actual fun fadeOutAll(millis: Long) {
        voices.forEach { v -> if (v.player.playing) fade(v, v.generation, millis) }
    }

    actual fun release() {
        voices.forEach { it.player.stop() }
        engine.stop()
    }

    /** The same tone as the Android synth: a triangle plus two quieter harmonics, plucked. */
    private fun synth(midi: Int): AVAudioPCMBuffer = synthCache.getOrPut(midi) {
        val seconds = 1.4
        val n = (RATE * seconds).toInt()
        val buf = AVAudioPCMBuffer(pCMFormat = format, frameCapacity = n.toUInt())!!
        buf.frameLength = n.toUInt()
        val out = buf.floatChannelData!![0]!!
        val f = 440.0 * 2.0.pow((midi - 69) / 12.0)
        val peak = 0.78
        val k = ln(peak / 0.0001) / (seconds - 0.015)
        for (i in 0 until n) {
            val t = i / RATE
            val env = if (t < 0.015) peak * (t / 0.015) else peak * exp(-k * (t - 0.015))
            val ph = (t * f) % 1.0
            val tri = 4.0 * abs(ph - 0.5) - 1.0
            out[i] = ((tri + 0.25 * sin(2 * PI * 2 * f * t) + 0.12 * sin(2 * PI * 3 * f * t)) * env / 1.37).toFloat()
        }
        buf
    }
}

private fun after(millis: Long, block: () -> Unit) {
    dispatch_after(dispatch_time(DISPATCH_TIME_NOW, millis * NSEC_PER_MSEC.toLong()), dispatch_get_main_queue(), block)
}
