import CoreMIDI
import Foundation
import ComposeApp

/**
 Listens to every connected MIDI keyboard (USB, or Bluetooth once connected) and hands its notes to
 the on-screen keys in the shared app. Keyboards plugged in later are picked up too.
 */
final class MidiInput {
    static let shared = MidiInput()

    private var client = MIDIClientRef()
    private var port = MIDIPortRef()
    private var started = false

    func start() {
        guard !started else { return }
        started = true
        let made = MIDIClientCreateWithBlock("Note Noodle" as CFString, &client) { [weak self] notification in
            // a keyboard plugged in or out: listen to whatever is connected now
            if notification.pointee.messageID == .msgSetupChanged {
                DispatchQueue.main.async { self?.connectAll() }
            }
        }
        guard made == noErr else { return }
        let opened = MIDIInputPortCreateWithProtocol(client, "Keys" as CFString, ._1_0, &port) { list, _ in
            MidiInput.read(list)
        }
        guard opened == noErr else { return }
        connectAll()
    }

    private func connectAll() {
        for i in 0..<MIDIGetNumberOfSources() {
            MIDIPortConnectSource(port, MIDIGetSource(i), nil)
        }
    }

    /** Finds the note on and note off messages (MIDI 1.0 voice messages in universal packets). */
    private static func read(_ list: UnsafePointer<MIDIEventList>) {
        let listBase = UnsafeRawPointer(list)
        let numPackets = listBase.load(fromByteOffset: MemoryLayout<MIDIEventList>.offset(of: \MIDIEventList.numPackets)!, as: UInt32.self)
        var packet = listBase
            .advanced(by: MemoryLayout<MIDIEventList>.offset(of: \MIDIEventList.packet)!)
            .assumingMemoryBound(to: MIDIEventPacket.self)
        let countOffset = MemoryLayout<MIDIEventPacket>.offset(of: \MIDIEventPacket.wordCount)!
        let wordsOffset = MemoryLayout<MIDIEventPacket>.offset(of: \MIDIEventPacket.words)!
        var notes: [(Int32, Bool)] = []
        for _ in 0..<numPackets {
            let raw = UnsafeRawPointer(packet)
            let wordCount = Int(raw.load(fromByteOffset: countOffset, as: UInt32.self))
            var i = 0
            while i < wordCount {
                let word = raw.load(fromByteOffset: wordsOffset + i * 4, as: UInt32.self)
                let type = word >> 28
                if type == 0x2 {
                    let kind = (word >> 16) & 0xF0
                    let note = Int32((word >> 8) & 0x7F)
                    let velocity = word & 0x7F
                    if kind == 0x90 { notes.append((note, velocity > 0)) }
                    else if kind == 0x80 { notes.append((note, false)) }
                }
                // each kind of universal packet message has its own length in 32-bit words
                switch type {
                case 0x3, 0x4, 0x8, 0x9, 0xA: i += 2
                case 0xB, 0xC: i += 3
                case 0x5, 0xD, 0xE, 0xF: i += 4
                default: i += 1
                }
            }
            packet = UnsafePointer(MIDIEventPacketNext(packet))
        }
        guard !notes.isEmpty else { return }
        DispatchQueue.main.async {
            for (note, on) in notes { HardwareKeys.shared.midi(note: note, on: on) }
        }
    }
}
