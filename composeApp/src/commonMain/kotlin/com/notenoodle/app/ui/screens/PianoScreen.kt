package com.notenoodle.app.ui.screens

import com.notenoodle.app.ui.components.KeyAction
import androidx.compose.ui.input.key.Key
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.notenoodle.app.AppState
import com.notenoodle.app.model.Instrument
import com.notenoodle.app.model.LabelMode
import com.notenoodle.app.model.MIDDLE_C
import com.notenoodle.app.model.keyLabel
import com.notenoodle.app.model.noteName
import com.notenoodle.app.platform.OrientationMode
import com.notenoodle.app.platform.requestOrientation
import com.notenoodle.app.ui.components.BackIcon
import com.notenoodle.app.ui.components.BlackKey
import com.notenoodle.app.ui.components.Card
import com.notenoodle.app.ui.components.ForwardIcon
import com.notenoodle.app.ui.components.Keyboard
import com.notenoodle.app.ui.components.MiniKeyboard
import com.notenoodle.app.ui.components.PillButton
import com.notenoodle.app.ui.components.PillSwitch
import com.notenoodle.app.ui.components.PlayIcon
import com.notenoodle.app.ui.components.RotateIcon
import com.notenoodle.app.ui.components.RoundIconButton
import com.notenoodle.app.ui.components.Segmented
import com.notenoodle.app.ui.components.Tag
import com.notenoodle.app.ui.components.TutorialPopup
import com.notenoodle.app.ui.components.WHITE_MIDIS
import com.notenoodle.app.ui.components.WhiteKey
import com.notenoodle.app.ui.components.blackPositions
import com.notenoodle.app.ui.components.bounceIn
import com.notenoodle.app.ui.components.dim
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors
import com.notenoodle.app.ui.theme.solidFor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val C4_INDEX = WHITE_MIDIS.indexOf(MIDDLE_C)

/** Indices into [WHITE_MIDIS] of every C that can start a view of [count] white keys. */
private fun cStarts(count: Int): List<Int> =
    (listOf(0) + WHITE_MIDIS.indices.filter { WHITE_MIDIS[it] % 12 == 0 && it + count - 1 < WHITE_MIDIS.size }).distinct()  // A0 first, then every C

@Composable
fun PianoScreen(state: AppState) {
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        PianoScreenBody(state)
        TutorialPopup(
            state, "tutPiano", "The piano",
            listOf(
                "A free piano with colored keys. Tap or hold a key to hear it, and slide your finger across for a glissando.",
                "Drag the little piano strip to jump between octaves, turn note names on or off in Settings, and pick a different sound below. Turn your phone sideways for a wider keyboard.",
            ),
            Brand.Sky,
        ) { fg -> PlayIcon(fg, 30.dp) }
    }
}

@Composable
private fun PianoScreenBody(state: AppState) {
    val c = colors
    val settings = state.settings
    val player = state.player
    var forced by remember { mutableStateOf<OrientationMode?>(null) }
    var octave by remember { mutableIntStateOf(-1) }
    /** Keys currently held (or just released a moment ago), so they stay lit for the whole press. */
    val litKeys = remember { androidx.compose.runtime.mutableStateMapOf<Int, Boolean>() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(forced, settings.autoRotate) {
        requestOrientation(forced ?: if (settings.autoRotate) OrientationMode.AUTO else OrientationMode.PORTRAIT)
    }
    DisposableEffect(Unit) { onDispose { requestOrientation(OrientationMode.PORTRAIT) } }
    // The keyboard only appears once every key of the chosen sound has loaded, so the first notes play
    // at once instead of lagging while the samples decode. The other sounds load right after, so
    // switching is instant too.
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(settings.pianoInstrument) {
        player.awaitLoaded(settings.pianoInstrument, FULL_PIANO, maxWaitMs = 8000)
        ready = true
        Instrument.pickable.forEach { player.preload(it, FULL_PIANO) }
    }

    val held = remember { HashMap<Int, Pair<Int, kotlin.time.TimeMark>>() }
    fun play(midi: Int) {
        held[midi] = player.noteDown(settings.pianoInstrument, midi) to kotlin.time.TimeSource.Monotonic.markNow()
        litKeys[midi] = true
    }
    fun release(midi: Int) {
        held.remove(midi)?.let { (handle, since) -> player.noteUp(settings.pianoInstrument, handle, since.elapsedNow().inWholeMilliseconds) }
        scope.launch { delay(140); if (held[midi] == null) litKeys.remove(midi) }   // a quick tap still shows
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val land = maxWidth > maxHeight
        val fullW = maxWidth
        // Sideways, the keys fill the height at one white-key shape (about 5 times as tall as wide, as
        // on the phone), so a tall screen shows fewer, bigger keys (on a tablet, about a real piano's size)
        // instead of leaving bands above and below; a phone sideways still shows two octaves.
        val keyShape = 5.1f
        val view = if (land) (keyShape * (fullW / (maxHeight - 176.dp))).toInt().coerceIn(8, 15) else 8
        // Upright with room to spare (most phones and tablets), two octaves are stacked, the higher one
        // on top, like a two-row keyboard: more to play, and the keys keep their shape.
        val twoRows = !land && maxHeight >= 640.dp
        val span = if (twoRows) 15 else view
        val starts = cStarts(span)
        val maxStart = starts.lastIndex
        val oct = (if (octave < 0) starts.indexOfFirst { it >= C4_INDEX }.let { if (it < 0) maxStart else it } else octave).coerceIn(0, maxStart)
        // The view always starts on a C, so the slider snaps octave by octave; it opens on middle C.
        val start = starts[oct]
        val whitesMidi = WHITE_MIDIS.subList(start, start + view)
        val topMidi = if (twoRows) WHITE_MIDIS.subList(start + 7, start + 15) else emptyList()
        val rangeText = noteName(WHITE_MIDIS[start]) + " – " + noteName(WHITE_MIDIS[start + span - 1])
        val labelOf: (Int) -> String? = { m -> if (settings.showNames) keyLabel(m, settings.labelMode) else null }

        fun whitesFor(row: List<Int>) = row.map { m ->
            val pc = m % 12
            val isPressed = litKeys.containsKey(m)
            WhiteKey(
                color = if (settings.coloredKeys) (if (isPressed) c.tint(pc) else solidFor(pc)) else (if (isPressed) c.keyOff else c.whiteKey),
                label = labelOf(m),
                description = noteName(m),
                onPress = { play(m) },
                onRelease = { release(m) },
            )
        }
        fun blacksFor(row: List<Int>) = blackPositions(row).map { (j, bm) ->
            val pressed = litKeys.containsKey(bm)
            // same colours as the lessons: each black key has its own, lighter while it sounds
            val bc = if (settings.coloredKeys) (if (pressed) androidx.compose.ui.graphics.lerp(solidFor(bm % 12), Brand.White, 0.35f) else solidFor(bm % 12))
                else (if (pressed) c.blackPressed else c.blackKey)
            BlackKey(j, bc, noteName(bm), onPress = { play(bm) }, onRelease = { release(bm) })
        }
        val whites = whitesFor(whitesMidi)
        val blacks = blacksFor(whitesMidi)

        // A MIDI keyboard plays its own notes here, even ones outside the keys on screen.
        val midiPlay: (Int, Boolean) -> Unit = { m, on -> if (on) play(m) else release(m) }
        // On a computer keyboard, Z and X move down and up an octave, like a music app's typing keyboard.
        KeyAction(Key.Z) { octave = (oct - 1).coerceAtLeast(0) }
        KeyAction(Key.X) { octave = (oct + 1).coerceAtMost(maxStart) }
        val miniPick: (Float) -> Unit = { f ->
            val desired = f * WHITE_MIDIS.size - span / 2f
            octave = starts.indices.minByOrNull { kotlin.math.abs(starts[it] - desired) } ?: 0
        }
        val header: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundIconButton(Brand.Sky, "Back to home", onClick = { state.pop() }) { BackIcon() }
                Text("Piano", style = Type.title(if (land) 26 else 32), color = c.head)
                if (land) Tag(rangeText, c.surface, c.ink, height = 32.dp)
                Box(Modifier.weight(1f))
                if (land) {
                    Box(Modifier.dim(settings.showNames)) {
                        Segmented(LabelMode.entries, settings.labelMode, { it.label }, { m -> state.updateSettings { it.copy(labelMode = m) } }, enabled = settings.showNames, background = c.surface, fill = false, textSize = 13)
                    }
                    PillSwitch(settings.showNames, { state.updateSettings { it.copy(showNames = !it.showNames) } }, "Note names")
                }
                PillButton(
                    "Rotate", height = 48.dp, textStyle = Type.label(),
                    leading = { RotateIcon(c.ink, land) },
                ) { forced = if (land) OrientationMode.PORTRAIT else OrientationMode.LANDSCAPE }
            }
        }

        if (!land) {
            // Everything fits on one screen: the keyboard keeps a comfortable height and only shrinks on a short phone.
            Column(
                Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.bounceIn(0)) { header() }
                // An upright tablet is scaled up like the other screens; the keys and controls sit together
                // in the middle of the extra height instead of leaving a gap at the bottom.
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp, if (fullW > 500.dp) Alignment.CenterVertically else Alignment.Top),
                ) {
                if (twoRows) {
                    // the two octaves share the height; each row stops at about a real piano's shape
                    val rowMax = (fullW - 40.dp) * 0.6f   // the same shape as the lesson keys
                    Column(Modifier.weight(1f).fillMaxWidth().bounceIn(1), verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)) {
                        val rowSize = Modifier.weight(1f, fill = false).heightIn(min = 140.dp, max = rowMax)
                        if (ready) {
                            // the lower row is registered last, so a computer keyboard plays it (A is its first key)
                            Keyboard(whitesFor(topMidi), blacksFor(topMidi), rowSize, fillHeight = true, glide = true, midiStart = topMidi.first(), midiAnyNote = midiPlay)
                            Keyboard(whites, blacks, rowSize, fillHeight = true, glide = true, midiStart = whitesMidi.first(), midiAnyNote = midiPlay)
                        } else {
                            LoadingKeys(rowSize.fillMaxWidth().height(rowMax))
                            LoadingKeys(rowSize.fillMaxWidth().height(rowMax))
                        }
                    }
                } else {
                    // a short phone: one octave, the keys stop at 220dp
                    val keysMax = maxOf(220.dp, fullW * 0.55f)
                    val keysSize = Modifier.weight(1f, fill = false).heightIn(min = 140.dp, max = keysMax)
                    if (ready) Keyboard(whites, blacks, keysSize.bounceIn(1), fillHeight = true, glide = true, midiStart = whitesMidi.first(), midiAnyNote = midiPlay)
                    else LoadingKeys(keysSize.fillMaxWidth().height(keysMax))
                }
                Card(Modifier.bounceIn(2), padding = PaddingValues(12.dp), gap = 8.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoundIconButton(c.track, "Slide left", 40.dp, onClick = { octave = (oct - 1).coerceAtLeast(0) }) { BackIcon(c.ink, 18.dp) }
                        Text(rangeText, style = Type.label(), textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                        RoundIconButton(c.track, "Slide right", 40.dp, onClick = { octave = (oct + 1).coerceAtMost(maxStart) }) { ForwardIcon(c.ink, 18.dp) }
                    }
                    MiniKeyboard(WHITE_MIDIS, start, span, { m -> solidFor(m % 12) }, miniPick)
                }
                Card(Modifier.bounceIn(3), padding = PaddingValues(12.dp), gap = 10.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Sound", style = Type.strong(), maxLines = 1, softWrap = false, modifier = Modifier.width(62.dp))
                        Segmented(Instrument.pickable, settings.pianoInstrument, { it.label }, { i -> state.updateSettings { it.copy(pianoInstrument = i) } }, Modifier.weight(1f), textSize = 13)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Names", style = Type.strong(), maxLines = 1, softWrap = false, modifier = Modifier.width(62.dp))
                        Box(Modifier.weight(1f).dim(settings.showNames)) {
                            Segmented(LabelMode.entries, settings.labelMode, { it.label }, { m -> state.updateSettings { it.copy(labelMode = m) } }, enabled = settings.showNames, textSize = 12, height = 36.dp)
                        }
                        PillSwitch(settings.showNames, { state.updateSettings { it.copy(showNames = !it.showNames) } }, "Note names")
                    }
                }
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.bounceIn(0)) { header() }
                // On a big sideways screen (a tablet) the keys stop at a phone's proportions instead of
                // running the full height, and sit in the middle of the space.
                val keysMax = fullW / view * keyShape
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val keysSize = Modifier.fillMaxWidth().heightIn(max = keysMax)
                    if (ready) Keyboard(whites, blacks, modifier = keysSize.bounceIn(1), fillHeight = true, glide = true, midiStart = whitesMidi.first(), midiAnyNote = midiPlay)
                    else LoadingKeys(keysSize.fillMaxHeight())
                }
                Row(Modifier.bounceIn(2), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    RoundIconButton(c.surface, "Slide left", 44.dp, onClick = { octave = (oct - 1).coerceAtLeast(0) }) { BackIcon(c.ink, 18.dp) }
                    MiniKeyboard(WHITE_MIDIS, start, view, { m -> solidFor(m % 12) }, miniPick, modifier = Modifier.weight(1f), height = 40.dp)
                    RoundIconButton(c.surface, "Slide right", 44.dp, onClick = { octave = (oct + 1).coerceAtMost(maxStart) }) { ForwardIcon(c.ink, 18.dp) }
                    Segmented(Instrument.pickable, settings.pianoInstrument, { i -> i.label }, { i -> state.updateSettings { it.copy(pianoInstrument = i) } }, background = c.surface, fill = false, textSize = 13)
                }
            }
        }

    }
}

/** Every key on the piano, A0 to C8. */
private val FULL_PIANO = 21..108

/** Stands where the keyboard goes while its sounds load. */
@Composable
private fun LoadingKeys(modifier: Modifier) {
    Box(modifier.clip(RoundedCornerShape(24.dp)).background(colors.surface), contentAlignment = Alignment.Center) {
        Text("Getting the sounds ready…", style = Type.label(), color = colors.muted)
    }
}
