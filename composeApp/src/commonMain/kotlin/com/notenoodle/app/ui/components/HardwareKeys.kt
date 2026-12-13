package com.notenoodle.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type

/**
 * A connected computer keyboard plays the on-screen piano, laid out like a music app's typing
 * keyboard: the home row (A S D F G H J K L ; ') is the white keys from the left, and the row above
 * (W E T Y U O P …) the black keys that sit between them. The newest keyboard on screen answers.
 * Screens can also claim keys for their buttons (Space to play, Enter to continue) with [KeyAction].
 *
 * A MIDI keyboard plays the same on-screen keys by pitch (see [midi]): a note outside the keys shown
 * moves by octaves onto them, unless the keyboard plays any pitch itself (the Piano screen).
 */
object HardwareKeys {
    private val WHITE_ROW = listOf(Key.A, Key.S, Key.D, Key.F, Key.G, Key.H, Key.J, Key.K, Key.L, Key.Semicolon, Key.Apostrophe)
    /** The black key between white keys i and i+1 is the top-row key right of white key i's letter. */
    private val BLACK_ROW = listOf(Key.W, Key.E, Key.R, Key.T, Key.Y, Key.U, Key.I, Key.O, Key.P, Key.LeftBracket, Key.RightBracket)

    /**
     * An on-screen keyboard. [start] is the MIDI note of its first white key; [anyNote], when set,
     * plays (true) or stops (false) any MIDI note exactly, in place of matching it to a key.
     */
    internal class Target(
        var whites: List<WhiteKey>, var blacks: List<BlackKey>,
        var start: Int = 60, var anyNote: ((Int, Boolean) -> Unit)? = null,
    )

    private val targets = mutableListOf<Target>()
    private val actions = mutableListOf<Pair<Key, () -> (() -> Unit)?>>()
    /** Keys held down right now, with what to do when they come up (and to ignore key repeat). */
    private val held = HashMap<Key, () -> Unit>()

    internal fun add(t: Target) { targets.add(t) }
    internal fun remove(t: Target) { targets.remove(t) }
    internal fun addAction(a: Pair<Key, () -> (() -> Unit)?>) { actions.add(a) }
    internal fun removeAction(a: Pair<Key, () -> (() -> Unit)?>) { actions.remove(a) }

    /** Called with every key event the app gets; true when it was used. */
    fun handle(event: KeyEvent): Boolean {
        val key = event.key
        if (event.type == KeyEventType.KeyUp) {
            val up = held.remove(key) ?: return false
            up(); return true
        }
        if (event.type != KeyEventType.KeyDown) return false
        if (event.isMetaPressed || event.isCtrlPressed || event.isAltPressed) return false   // leave shortcuts alone
        if (key in held) return true                                                          // key repeat
        // a screen's own keys first (the newest claim wins), then the piano
        actions.asReversed().firstOrNull { it.first == key }?.second?.invoke()?.let { run ->
            held[key] = {}; run(); return true
        }
        val t = targets.lastOrNull() ?: return false
        val wi = WHITE_ROW.indexOf(key)
        if (wi >= 0) {
            val w = t.whites.getOrNull(wi)?.takeIf { it.enabled && it.onPress != null } ?: return false
            w.onPress?.invoke(); held[key] = { w.onRelease?.invoke() }
            return true
        }
        val bi = BLACK_ROW.indexOf(key)
        if (bi >= 0) {
            val b = t.blacks.firstOrNull { it.afterIndex == bi && it.onPress != null } ?: return false
            b.onPress?.invoke(); held[key] = { b.onRelease?.invoke() }
            return true
        }
        return false
    }

    /** MIDI notes held down right now, with what to do when they come up. */
    private val heldNotes = HashMap<Int, () -> Unit>()

    /** A MIDI note going down ([on]) or up. Call on the main thread. */
    fun midi(note: Int, on: Boolean) {
        heldNotes.remove(note)?.invoke()            // a note up, or a repeated note down
        if (!on) return
        val t = targets.lastOrNull() ?: return
        t.anyNote?.let { play -> play(note, true); heldNotes[note] = { play(note, false) }; return }
        // the white keys' notes, from the first one up (E to F and B to C are half steps)
        val whiteNotes = IntArray(t.whites.size)
        var m = t.start
        for (i in whiteNotes.indices) { whiteNotes[i] = m; m += if (m % 12 == 4 || m % 12 == 11) 1 else 2 }
        if (whiteNotes.isEmpty()) return
        var n = note
        while (n < whiteNotes.first()) n += 12
        while (n > whiteNotes.last()) n -= 12
        val wi = whiteNotes.indexOf(n)
        if (wi >= 0) {
            val w = t.whites[wi].takeIf { it.enabled && it.onPress != null } ?: return
            w.onPress?.invoke(); heldNotes[note] = { w.onRelease?.invoke() }
            return
        }
        val b = t.blacks.firstOrNull { it.onPress != null && whiteNotes.getOrNull(it.afterIndex)?.plus(1) == n } ?: return
        b.onPress?.invoke(); heldNotes[note] = { b.onRelease?.invoke() }
    }

    /** Lets go of every held key, e.g. when the app loses focus. */
    fun releaseAll() {
        held.values.toList().forEach { it() }; held.clear()
        heldNotes.values.toList().forEach { it() }; heldNotes.clear()
    }
}

/** Registers an on-screen keyboard's keys so a computer or MIDI keyboard can play them. */
@Composable
internal fun RegisterHardwareKeys(whites: List<WhiteKey>, blacks: List<BlackKey>, start: Int = 60, anyNote: ((Int, Boolean) -> Unit)? = null) {
    val target = remember { HardwareKeys.Target(whites, blacks, start, anyNote) }
    SideEffect { target.whites = whites; target.blacks = blacks; target.start = start; target.anyNote = anyNote }
    DisposableEffect(target) {
        HardwareKeys.add(target)
        onDispose { HardwareKeys.remove(target) }
    }
}

/**
 * Claims a computer key for this screen while it is shown. [action] returns null when the key
 * should do nothing right now (the button it stands for is disabled or hidden).
 */
@Composable
fun KeyAction(key: Key, enabled: Boolean = true, action: () -> Unit) {
    val current = rememberUpdatedState(action)
    val on = rememberUpdatedState(enabled)
    DisposableEffect(key) {
        val entry: Pair<Key, () -> (() -> Unit)?> = key to { if (on.value) ({ current.value() }) else null }
        HardwareKeys.addAction(entry)
        onDispose { HardwareKeys.removeAction(entry) }
    }
}
