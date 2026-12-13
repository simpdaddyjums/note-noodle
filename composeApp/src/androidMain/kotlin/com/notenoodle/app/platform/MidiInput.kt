package com.notenoodle.app.platform

import android.content.Context
import android.content.pm.PackageManager
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.media.midi.MidiReceiver
import android.os.Handler
import android.os.Looper
import com.notenoodle.app.ui.components.HardwareKeys

/**
 * Listens to every connected MIDI keyboard (USB, or Bluetooth once paired in the system settings)
 * and hands its notes to the on-screen keys. Devices plugged in later are picked up too.
 */
object MidiInput {
    private val main = Handler(Looper.getMainLooper())
    private val open = mutableMapOf<Int, MidiDevice>()
    private var started = false

    fun start(context: Context) {
        if (started) return
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_MIDI)) return
        val mm = context.getSystemService(Context.MIDI_SERVICE) as? MidiManager ?: return
        started = true
        @Suppress("DEPRECATION") mm.devices.forEach { connect(mm, it) }
        @Suppress("DEPRECATION") mm.registerDeviceCallback(object : MidiManager.DeviceCallback() {
            override fun onDeviceAdded(info: MidiDeviceInfo) = connect(mm, info)
            override fun onDeviceRemoved(info: MidiDeviceInfo) {
                open.remove(info.id)?.let { runCatching { it.close() } }
                HardwareKeys.releaseAll()
            }
        }, main)
    }

    private fun connect(mm: MidiManager, info: MidiDeviceInfo) {
        if (info.outputPortCount == 0 || info.id in open) return
        mm.openDevice(info, { device ->
            if (device == null) return@openDevice
            open[info.id] = device
            info.ports.filter { it.type == MidiDeviceInfo.PortInfo.TYPE_OUTPUT }.forEach { port ->
                device.openOutputPort(port.portNumber)?.connect(Parser())
            }
        }, main)
    }

    /** Reads note on and note off messages from a byte stream (with running status). */
    private class Parser : MidiReceiver() {
        private var status = 0
        private val data = IntArray(2)
        private var count = 0

        override fun onSend(msg: ByteArray, offset: Int, length: Int, timestamp: Long) {
            for (i in offset until offset + length) {
                val b = msg[i].toInt() and 0xFF
                when {
                    b >= 0xF8 -> {}                                  // clock and other real-time bytes
                    b >= 0x80 -> { status = if (b < 0xF0) b else 0; count = 0 }
                    status != 0 -> {
                        data[count++] = b
                        val needed = if (status and 0xF0 == 0xC0 || status and 0xF0 == 0xD0) 1 else 2
                        if (count == needed) {
                            count = 0
                            val kind = status and 0xF0
                            val note = data[0]
                            val velocity = data[1]
                            if (kind == 0x90 || kind == 0x80) {
                                val on = kind == 0x90 && velocity > 0
                                main.post { HardwareKeys.midi(note, on) }
                            }
                        }
                    }
                }
            }
        }
    }
}
