package com.notenoodle.app.ui.screens

import com.notenoodle.app.ui.components.scrim
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.notenoodle.app.AppState
import com.notenoodle.app.Screen
import com.notenoodle.app.model.Instrument
import com.notenoodle.app.model.MIDDLE_C
import com.notenoodle.app.model.SCALE_NOTE_NAMES
import com.notenoodle.app.model.SEMIS
import com.notenoodle.app.ui.components.Leaving
import com.notenoodle.app.ui.components.BackIcon
import com.notenoodle.app.ui.components.BlackKey
import com.notenoodle.app.ui.components.Card
import com.notenoodle.app.ui.components.Keyboard
import com.notenoodle.app.ui.components.Pill
import com.notenoodle.app.ui.components.PinnedBack
import com.notenoodle.app.ui.components.PlayIcon
import com.notenoodle.app.ui.components.PrimaryButton
import com.notenoodle.app.ui.components.RoundIconButton
import com.notenoodle.app.ui.components.TogetherIcon
import com.notenoodle.app.ui.components.WhiteKey
import com.notenoodle.app.ui.components.bounceIn
import com.notenoodle.app.ui.components.fadeIn
import com.notenoodle.app.ui.components.juicy
import com.notenoodle.app.ui.components.popIn
import com.notenoodle.app.ui.theme.AppColors
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors
import com.notenoodle.app.ui.theme.solidFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------
// Sounds: a list of steps, each step = notes played together, then a pause.
// ---------------------------------------------------------------------------------------------

private data class SoundStep(val midis: List<Int>, val holdMs: Long)

private fun seq(vararg midis: Int, gap: Long = 320): List<SoundStep> = midis.map { SoundStep(listOf(it), gap) }
private fun together(vararg midis: Int): List<SoundStep> = listOf(SoundStep(midis.toList(), 900))
private fun pair(a: Int, b: Int): List<SoundStep> = listOf(SoundStep(listOf(a), 700), SoundStep(listOf(b), 800), SoundStep(listOf(a, b), 900))

private const val C = MIDDLE_C
private val SOUNDS: Map<String, List<SoundStep>> = mapOf(
    "note" to seq(C, gap = 600),
    "low-high" to listOf(SoundStep(listOf(C - 24), 700), SoundStep(listOf(C + 24), 700)),
    "half" to pair(C, C + 1),
    "whole" to pair(C, C + 2),
    "major-scale" to seq(C, C + 2, C + 4, C + 5, C + 7, C + 9, C + 11, C + 12, gap = 300),
    "minor-scale" to seq(C, C + 2, C + 3, C + 5, C + 7, C + 8, C + 10, C + 12, gap = 300),
    "chromatic" to seq(*IntArray(13) { C + it }, gap = 150),
    "fifth" to pair(C, C + 7),
    "third" to pair(C, C + 4),
    "octave" to pair(C, C + 12),
    "chord" to listOf(SoundStep(listOf(C), 500), SoundStep(listOf(C + 4), 500), SoundStep(listOf(C + 7), 600), SoundStep(listOf(C, C + 4, C + 7), 1200)),
    "minor-chord" to together(C, C + 3, C + 7),
    "melody" to seq(C, C, C + 2, C, C + 5, C + 4, gap = 330), // "Happy Birthday" opening shape
)

private class Sequencer(private val state: AppState, private val scope: CoroutineScope) {
    private var job: Job? = null
    var playing by mutableStateOf<String?>(null)
    /** Notes sounding right now, so the little keyboards can light them. */
    var sounding by mutableStateOf<Set<Int>>(emptySet())
    fun play(id: String) {
        job?.cancel()
        val steps = SOUNDS[id] ?: return
        val inst: Instrument = Instrument.PLAYFUL   // the explainer always speaks in the synth; only lessons follow the lesson sound
        job = scope.launch {
            try {
                playing = id
                for (s in steps) {
                    val handles = s.midis.map { state.player.noteDown(inst, it) }
                    sounding = s.midis.toSet()
                    delay(s.holdMs)
                    handles.forEach { state.player.noteUp(inst, it) }
                }
            } finally {
                playing = null
                sounding = emptySet()
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Glossary: the bright words. "{term}" or "{term|shown text}" inside a sentence.
// ---------------------------------------------------------------------------------------------

private data class Term(val id: String, val name: String, val meaning: String, val sound: String? = null, val soundLabel: String = "Hear it")

private val TERMS: List<Term> = listOf(
    Term("interval", "Interval", "The distance between two notes. Small intervals sound like steps, big ones like jumps. Every tune is a chain of them.", "fifth", "Hear a 5th"),
    Term("note", "Note", "One musical sound with one pitch. On a piano, every key is a note. They are named with letters A to G, and the names repeat as you go up.", "note"),
    Term("pitch", "Pitch", "How high or low a note sounds. Keys on the right of the piano are high, keys on the left are low.", "low-high", "Low, then high"),
    Term("half-step", "Half step", "The smallest distance in our music: from one key to the very next one, black keys included. Also called a semitone.", "half"),
    Term("whole-step", "Whole step", "Two half steps. Skip exactly one key. Most of the C major scale climbs in whole steps.", "whole"),
    Term("scale", "Scale", "A ladder of notes from one note up to the same note an octave higher, climbing by a fixed pattern of whole and half steps.", "major-scale", "Hear C major"),
    Term("major", "Major scale", "The bright, happy ladder: whole, whole, half, whole, whole, whole, half. Starting on C it uses only white keys.", "major-scale"),
    Term("minor", "Minor scale", "The same ladder with three steps lowered, which makes it sound sad or serious. The intervals change, so the feel changes.", "minor-scale"),
    Term("octave", "Octave", "The distance from a note to the next note with the same name. They blend so well they sound like one richer note.", "octave"),
    Term("tonic", "Tonic", "The home note of a scale, the one it starts and ends on. In this app it is always C, so every interval is measured from the same place.", "note"),
    Term("key", "Key", "The family of notes a piece of music lives in, named after its tonic. A song in C major leans on C and the C major scale.", "major-scale"),
    Term("diatonic", "Diatonic", "“Belonging to the scale.” The seven notes of the key, and the intervals between them. In C major, that is just the white keys.", "major-scale"),
    Term("chromatic", "Chromatic", "All twelve notes, black keys included, each a half step apart. The full set of colors; a scale picks seven of them.", "chromatic"),
    Term("chord", "Chord", "Three or more notes played together. Chords are stacks of intervals: a 3rd on top of a 1st, then a 5th.", "chord"),
    Term("melody", "Melody", "The tune you hum. One note after another, each an interval away from the last.", "melody", "Hear a tune"),
    Term("harmony", "Harmony", "Notes sounding at the same time. Which intervals they make decides whether it feels sweet, hollow or tense.", "chord"),
)
private val TERM_BY_ID = TERMS.associateBy { it.id }

/** Bright on dark, deep on light, so the words stay readable on both canvases. */
private fun termColor(c: AppColors, id: String): Color {
    val light = listOf(Color(0xFFD6473B), Color(0xFFC46A0A), Color(0xFF17885A), Color(0xFF1D6BD6), Color(0xFF5B4BDB), Color(0xFFC03A8D))
    val dark = listOf(Brand.Coral, Brand.Orange, Brand.Mint, Brand.Sky, Color(0xFFA59BFF), Brand.Pink)
    val palette = if (c.isDark) dark else light
    val i = TERMS.indexOfFirst { it.id == id }.coerceAtLeast(0)
    return palette[i % palette.size]
}

private val TERM_REGEX = Regex("\\{([a-z-]+)(?:\\|([^}]+))?\\}")

/** Body text where {term} words are bright, bold and tappable. */
@Composable
private fun Rich(text: String, onTerm: (String) -> Unit, style: TextStyle = Type.body(15, 22), color: Color = Color.Unspecified) {
    val c = colors
    val annotated = remember(text, c.isDark) {
        buildAnnotatedString {
            var last = 0
            for (m in TERM_REGEX.findAll(text)) {
                append(text.substring(last, m.range.first))
                val id = m.groupValues[1]
                val shown = m.groupValues[2].ifEmpty { TERM_BY_ID[id]?.name?.lowercase() ?: id }
                val col = termColor(c, id)
                withLink(LinkAnnotation.Clickable(id, TextLinkStyles(SpanStyle(color = col, fontWeight = FontWeight.Bold))) { onTerm(id) }) {
                    append(shown)
                }
                last = m.range.last + 1
            }
            append(text.substring(last))
        }
    }
    Text(annotated, style = style, color = color)
}

// ---------------------------------------------------------------------------------------------
// Screen
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutScreen(state: AppState) {
    val c = colors
    val scope = rememberCoroutineScope()
    val sq = remember { Sequencer(state, scope) }
    var openTerm by remember { mutableStateOf<Term?>(null) }
    val onTerm: (String) -> Unit = { id -> openTerm = TERM_BY_ID[id] }

    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(Modifier.bounceIn(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                RoundIconButton(Brand.Sky, "Back to home", onClick = { state.pop() }) { BackIcon() }
                Column {
                    Text("Why intervals matter", style = Type.title(28, 34), color = c.head)
                    Text("Tap any bright word to see what it means", style = Type.caption(), color = c.muted)
                }
            }

            // 1. The short version
            Column(Modifier.bounceIn(1).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brand.Sunshine).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    TogetherIcon(Brand.InkOnColor)
                    Text("The short version", style = Type.cardTitle(), color = Brand.InkOnColor)
                }
                Text(
                    "An interval is the distance between two notes. Every song you know is a chain of intervals. " +
                        "If your ear can name them, you can play tunes by ear, sing in tune, hear what chords are doing and learn music much faster.",
                    style = Type.body(15, 22), color = Brand.InkOnColor,
                )
                SoundPill("Hear one: C up to G", "fifth", sq, onYellow = true)
            }

            // 2. Notes and pitch
            Section("Start with one note", 2, figure = { Illustration(lit = mapOf(0 to "C"), sounding = sq.sounding) }) { figure ->
                Rich("A {note} is one musical sound. A piano has 88 of them. Each one has a {pitch}: go right and it gets higher, go left and it gets lower. " +
                    "The names are just the first seven letters, A to G, repeating up the keyboard.", onTerm)
                figure()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoundPill("Middle C", "note", sq)
                    SoundPill("Low C, then high C", "low-high", sq)
                }
            }

            // 3. Steps
            Section("The two smallest jumps", 3, figure = { Illustration(lit = mapOf(0 to "C", 1 to "D"), sounding = sq.sounding, litBlackAfter = setOf(0)) }) { figure ->
                Rich("Hop to the very next key, black keys included, and that is a {half-step}. Skip one key and that is a {whole-step}. " +
                    "That is the whole secret: every {interval} is just a number of half steps. Count them and you have named it.", onTerm)
                figure()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoundPill("Half step: C to C♯", "half", sq)
                    SoundPill("Whole step: C to D", "whole", sq)
                }
            }

            // 4. Scales
            Section("Stack the steps into a scale", 4, figure = { Illustration(lit = SEMIS.indices.associateWith { SCALE_NOTE_NAMES[it] }, sounding = sq.sounding, rainbow = true) }) { figure ->
                Rich("Climb from a note to the same note an {octave} up, using a fixed pattern of whole and half steps, and you get a {scale}. " +
                    "The bright, happy pattern is the {major|major} scale: whole, whole, half, whole, whole, whole, half. " +
                    "Start it on C and it lands on white keys only.", onTerm)
                figure()
                Rich("Lower a few steps and it becomes a {minor|minor} scale. Same ladder, different intervals, and suddenly it sounds sad. " +
                    "That is intervals changing the feeling of music right in front of you.", onTerm)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoundPill("C major scale", "major-scale", sq)
                    SoundPill("C minor scale", "minor-scale", sq)
                }
            }

            // 5. Diatonic
            Section("Why we stay in C major", 5) { _ ->
                Rich("All twelve keys in an octave together are the {chromatic} notes: every color in the box. A song usually picks just seven of them, its {key}, " +
                    "and the home note it keeps coming back to is the {tonic}.", onTerm)
                Rich("Notes and intervals that belong to the key are called {diatonic}. In C major, diatonic means the white keys, and the tonic is C. " +
                    "That is why this app always starts on C: the same home note every time, so your ear can focus on the distance and nothing else. " +
                    "Learn these seven diatonic intervals and you have heard the backbone of almost every song.", onTerm)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoundPill("All 12: chromatic", "chromatic", sq)
                    SoundPill("Just the 7: diatonic", "major-scale", sq)
                }
            }

            // 6. Intervals from the scale
            Section("Intervals come from the scale", 6, figure = { Illustration(lit = mapOf(0 to "C", 2 to "E", 4 to "G"), sounding = sq.sounding) }) { figure ->
                Rich("Count letters from the tonic. C to E is C, D, E: three letters, so it is a 3rd. C to G is five letters, a 5th. " +
                    "C up to the next C is an {octave}. Those are the names you will see on the lesson keys.", onTerm)
                figure()
                Rich("Stack them and you get {harmony}: C with its 3rd and 5th sounding together is a {chord}. Play them one after another and you get a {melody}. " +
                    "Chords and tunes are both just intervals wearing different clothes.", onTerm)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoundPill("C to E: a 3rd", "third", sq)
                    SoundPill("C to G: a 5th", "fifth", sq)
                    SoundPill("Stacked: a C chord", "chord", sq)
                    SoundPill("In a row: a tune", "melody", sq)
                }
            }

            // 7. Back to why
            Section("So, why intervals?", 7) { _ ->
                Rich("Because they are the smallest piece of music that has a feeling. Once your ear knows the {diatonic} intervals from C, " +
                    "a {melody} turns into shapes you can name and find on any instrument, a {chord} tells you whether it is major or minor, " +
                    "and singing the next note becomes aiming for a distance you already know.", onTerm)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Reason(Brand.Coral, "Play by ear", "Hear it, know the jumps, find them.")
                    Reason(Brand.Mint, "Sing in tune", "Aim for a distance, not a guess.")
                    Reason(Brand.Sky, "Hear chords", "3rds and 5ths tell you major from minor.")
                    Reason(Brand.Lilac, "Learn faster", "Sounds that have names stick.")
                }
            }

            PrimaryButton("Start training", Modifier.fillMaxWidth().bounceIn(8), 56.dp) { state.push(Screen.Lessons) }
        }

        PinnedBack(scroll, Brand.Sky, "Back to home", title = "Why intervals matter") { state.pop() }
        // The last term shown stays on screen while its card fades away.
        var lastTerm by remember { mutableStateOf(openTerm) }
        if (openTerm != null) lastTerm = openTerm
        Leaving(openTerm != null) {
            val t = lastTerm ?: return@Leaving
            Box(Modifier.fillMaxSize().scrim().clickable(role = Role.Button) { openTerm = null }.padding(16.dp), contentAlignment = Alignment.BottomCenter) {
                Column(
                    Modifier.popIn().widthIn(max = 520.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.surface).clickable(enabled = false) {}
                        .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(14.dp).clip(CircleShape).background(termColor(c, t.id)))
                        Text(t.name, style = Type.heading(), color = termColor(c, t.id))
                    }
                    Text(t.meaning, style = Type.body(15, 22))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (t.sound != null) SoundPill(t.soundLabel, t.sound, sq)
                        Box(Modifier.weight(1f))
                        Box(Modifier.height(44.dp).clip(Pill).background(c.grape).clickable(role = Role.Button) { openTerm = null }.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                            Text("Got it", style = Type.label(), color = Brand.White)
                        }
                    }
                }
            }
        }
    }
}

/**
 * A card of the page. Its [figure] (a piano) sits where the words call figure() on a phone; on a
 * wide card (a tablet) it moves beside the words instead, so it keeps the lesson keys' shape
 * without growing taller than the screen.
 */
@Composable
private fun Section(title: String, order: Int = 0, figure: (@Composable () -> Unit)? = null, content: @Composable (figure: @Composable () -> Unit) -> Unit) {
    val c = colors
    Card(Modifier.bounceIn(order), gap = 12.dp) {
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (figure != null && maxWidth > 700.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1.15f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(title, style = Type.cardTitle(), color = c.head)
                        content {}
                    }
                    Box(Modifier.weight(1f)) { figure() }
                }
            } else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(title, style = Type.cardTitle(), color = c.head)
                content { figure?.invoke() }
            }
        }
    }
}

/** Black keys of the C4 octave: which white key each follows, its midi, and its two names. */
private val BLACKS = listOf(
    Triple(0, 61, "C♯" to "D♭"), Triple(1, 63, "D♯" to "E♭"), Triple(3, 66, "F♯" to "G♭"),
    Triple(4, 68, "G♯" to "A♭"), Triple(5, 70, "A♯" to "B♭"),
)

/**
 * One octave of keys, C to C, with the named keys lit, every black key labelled with both its
 * names, and any note that is sounding right now glowing on top.
 */
@Composable
private fun Illustration(lit: Map<Int, String>, sounding: Set<Int>, litBlackAfter: Set<Int> = emptySet(), rainbow: Boolean = false) {
    val c = colors
    // the same shape as the lesson keys everywhere else: about 0.6 as tall as wide
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
    val h = maxWidth * 0.6f
    Keyboard(
        whites = SEMIS.indices.map { j ->
            val midi = MIDDLE_C + SEMIS[j]
            val on = lit.containsKey(j)
            val now = sounding.any { it.mod(12) == midi.mod(12) && (j != 7 || it >= MIDDLE_C + 12) && (j != 0 || it < MIDDLE_C + 12) }
            val base = if (!on) c.whiteKey else solidFor(SEMIS[j])
            val color = if (now) androidx.compose.ui.graphics.lerp(solidFor(SEMIS[j]), Brand.White, 0.35f) else base
            WhiteKey(color = color, label = lit[j] ?: if (now) SCALE_NOTE_NAMES[j] else null, enabled = false)
        },
        blacks = BLACKS.map { (after, midi, names) ->
            val now = sounding.any { it.mod(12) == midi.mod(12) }
            val pc = midi.mod(12)
            // the same colour the key has everywhere else; lighter while it sounds, like the white keys
            BlackKey(after, if (now) androidx.compose.ui.graphics.lerp(solidFor(pc), Brand.White, 0.35f) else if (after in litBlackAfter) solidFor(pc) else c.blackKey, label = names)
        },
        height = h, frameRadius = 22.dp,
    )
    }
}

@Composable
private fun SoundPill(label: String, sound: String, sq: Sequencer, onYellow: Boolean = false) {
    val c = colors
    val on = sq.playing == sound
    val bg = when { on -> Brand.Sunshine; onYellow -> Brand.White; else -> c.track }
    val fg = if (on || onYellow) Brand.InkOnColor else c.ink
    Row(
        Modifier.height(44.dp).juicy(c.grape, sound = false).clip(Pill).background(bg).clickable(role = Role.Button) { sq.play(sound) }.padding(start = 6.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(c.grape), contentAlignment = Alignment.Center) { PlayIcon(Brand.White, 14.dp) }
        Text(label, style = Type.label(), color = fg, maxLines = 1)
    }
}

@Composable
private fun Reason(color: Color, title: String, body: String) {
    val c = colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(color))
        Text(title, style = Type.strong(15, 22))
        Text(body, style = Type.body(14, 20), color = c.muted, textAlign = TextAlign.Start, modifier = Modifier.weight(1f))
    }
}
