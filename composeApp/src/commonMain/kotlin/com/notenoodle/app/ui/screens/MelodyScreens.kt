package com.notenoodle.app.ui.screens

import com.notenoodle.app.ui.components.ResultLayout
import com.notenoodle.app.ui.components.KeyAction
import androidx.compose.ui.input.key.Key
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.notenoodle.app.AppState
import com.notenoodle.app.Screen
import com.notenoodle.app.model.KEY_NAMES
import com.notenoodle.app.model.MelodyBook
import com.notenoodle.app.model.MelodyLevel
import com.notenoodle.app.model.isWhiteKey
import com.notenoodle.app.model.noteName
import com.notenoodle.app.ui.components.BackIcon
import com.notenoodle.app.ui.components.Badge
import com.notenoodle.app.ui.components.BlackKey
import com.notenoodle.app.ui.components.Card
import com.notenoodle.app.ui.components.CheckIcon
import com.notenoodle.app.ui.components.CloseIcon
import com.notenoodle.app.ui.components.Keyboard
import com.notenoodle.app.ui.components.LensDisc
import com.notenoodle.app.ui.components.LockIcon
import com.notenoodle.app.ui.components.Pill
import com.notenoodle.app.ui.components.PillButton
import com.notenoodle.app.ui.components.PinnedBack
import com.notenoodle.app.ui.components.PlayIcon
import com.notenoodle.app.ui.components.PrimaryButton
import com.notenoodle.app.ui.components.ProgressBar
import com.notenoodle.app.ui.components.Reveal
import com.notenoodle.app.ui.components.RoundIconButton
import com.notenoodle.app.ui.components.Segmented
import com.notenoodle.app.ui.components.Swap
import com.notenoodle.app.ui.components.Tag
import com.notenoodle.app.ui.components.TogetherIcon
import com.notenoodle.app.ui.components.TutorialPopup
import com.notenoodle.app.ui.components.WhiteKey
import com.notenoodle.app.ui.components.blackPositions
import com.notenoodle.app.ui.components.bounceIn
import com.notenoodle.app.ui.components.dim
import com.notenoodle.app.ui.components.juicy
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors
import com.notenoodle.app.ui.theme.onSolid
import com.notenoodle.app.ui.theme.solidFor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The melody levels: hear the opening of a tune, find its notes on the piano, then name its key. */
@Composable
fun MelodiesScreen(state: AppState) {
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        MelodiesBody(state)
        TutorialPopup(
            state, "tutMelodies", "Melodies",
            listOf(
                "Real tunes, played by ear. You hear a tune, find its notes on the piano, then name the key it is in.",
                "Do the interval lessons first, so you can already hear how far apart two notes are. Easy, Medium and Hard each deal five random tunes in random keys.",
            ),
            Brand.Sunshine,
        ) { fg -> com.notenoodle.app.ui.components.BookIcon(fg, 30.dp) }
    }
}

@Composable
private fun MelodiesBody(state: AppState) {
    val c = colors
    val scroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight * 1.15f
        val fullH = maxHeight
        // Sideways, when everything fits, the two columns sit in the middle of the space under the title.
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).then(if (wide) Modifier.heightIn(min = fullH) else Modifier)
                .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 40.dp),
            verticalArrangement = if (wide) Arrangement.SpaceBetween else Arrangement.spacedBy(20.dp),
        ) {
            Row(Modifier.bounceIn(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundIconButton(Brand.Sunshine, "Back to home", onClick = { state.pop() }) { BackIcon() }
                Column(Modifier.weight(1f)) {
                    Text("Melodies", style = Type.title(28, 34), color = c.head)
                    Text("Hear a tune, find its notes, name its key", style = Type.caption(), color = c.muted)
                }
            }

            // Sideways (a tablet) the advice sits on the left and the tunes on the right, across the whole width.
            val leftPart: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    // Melodies lean on everything the lessons teach, so say so before anything else.
                    Row(
                        Modifier.fillMaxWidth().bounceIn(1).clip(RoundedCornerShape(24.dp)).background(Brand.Coral).padding(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(Brand.Sunshine), contentAlignment = Alignment.Center) {
                            Text("1", style = Type.heading(16, 20), color = Brand.Grape)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Do the lessons first", style = Type.cardTitle(), color = Brand.InkOnColor)
                            Text(
                                "Melodies are the finish line, not the starting line. Work through Interval training first, at least the C major lessons, " +
                                    "so you can already hear how far apart two notes are. Then the tunes will make sense.",
                                style = Type.body(14, 20), color = Brand.InkOnColor,
                            )
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth().bounceIn(1).clip(RoundedCornerShape(24.dp)).background(Brand.Sunshine).padding(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        TogetherIcon(Brand.InkOnColor)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Don't guess. Try it.", style = Type.cardTitle(), color = Brand.InkOnColor)
                            Text(
                                "Every tune comes with a piano. In Try mode nothing you play counts, so hunt for each note until it matches what you heard. " +
                                    "Switch to Answer only when you know it. That is how playing by ear is learned: by checking, not by guessing.",
                                style = Type.body(14, 20), color = Brand.InkOnColor,
                            )
                        }
                    }

                }
            }
            val rightPart: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Card(Modifier.bounceIn(2), padding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp), gap = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            LensDisc(Brand.Sunshine, 48.dp) { fg -> Text("3", style = Type.cardTitle(), color = fg) }
                            Column(Modifier.weight(1f)) {
                                Text("Pick a difficulty", style = Type.cardTitle(), color = c.head)
                                Text("Five random tunes in random keys, every time. You always name the key at the end.", style = Type.caption(), color = c.muted)
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            MelodyBook.LEVELS.forEach { level -> LevelRow(state, level) }
                        }
                    }

                    Column(Modifier.bounceIn(3), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("The tunes", style = Type.label(), color = c.muted, modifier = Modifier.padding(start = 8.dp))
                        Text(
                            "All ${MelodyBook.ALL_TUNES.size} tunes are in the public domain: folk songs, carols and classical themes, all long out of copyright. Their names stay hidden until you have found the notes.",
                            style = Type.body(13, 19), color = c.muted, modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                }
            }
            if (wide) {
                Row(Modifier.padding(vertical = 20.dp), horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { leftPart() }
                    Box(Modifier.weight(1f)) { rightPart() }
                }
                Box(Modifier)   // the bottom edge, so the columns sit in the middle
            } else {
                leftPart()
                rightPart()
            }
        }
        PinnedBack(scroll, Brand.Sunshine, "Back to home", title = "Melodies") { state.pop() }
    }
}

@Composable
private fun LevelRow(state: AppState, level: MelodyLevel) {
    val c = colors
    val best = state.melodyBest(level.num)
    val open = state.melodyUnlocked(level.num)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .then(if (open) Modifier.juicy(c.grape, squish = 0.97f).clickable(role = Role.Button) { state.push(Screen.MelodyPlay(level.num)) } else Modifier),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(if (!open) c.track else if (best != null) Brand.Mint else c.grape), contentAlignment = Alignment.Center) {
            when {
                !open -> LockIcon(c.muted)
                best != null -> CheckIcon(Brand.Grape, 18.dp)
                else -> PlayIcon(Brand.White, 14.dp)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(level.title, style = Type.strong(15, 22))
            val status = when {
                !open -> "Locked"
                best != null -> "Best ${best.clean}/${best.total} with no wrong answers · Tap to play"
                else -> "Ready"
            }
            Text("${level.subtitle} · $status", style = Type.caption(), color = c.muted)
        }
        if (open && best == null) {
            Box(Modifier.height(36.dp).clip(Pill).background(c.grape).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                Text("Start", style = Type.label(), color = Brand.White)
            }
        }
    }
}

private enum class PianoMode(val label: String) { TRY("Try"), ANSWER("Answer") }
private enum class MelodyPhase { NOTES, KEY, REVEAL, SUMMARY }
private enum class MelodyButtons { NONE, MISSED, CHECK }

private const val BEAT_MS = 430L

/** One melody lesson: five tunes, each found note by note on the piano. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MelodyPlayScreen(state: AppState, levelNum: Int, run: Int = 0) {
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        MelodyPlayBody(state, levelNum, run)
        TutorialPopup(
            state, "tutMelodyPlay", "How a tune works",
            listOf(
                "Press play to hear the tune, as often as you like. Then find its notes on the piano.",
                "Try mode checks nothing, so hunt for each note. Switch to Answer and enter the whole tune; Delete takes back a slip for free. Press Check to hear what you played and see if it is right. If it is not, redo it or skip.",
            ),
            Brand.Lilac,
        ) { fg -> com.notenoodle.app.ui.components.CheckIcon(fg, 30.dp) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MelodyPlayBody(state: AppState, levelNum: Int, run: Int) {
    val c = colors
    val level = remember(levelNum) { MelodyBook.level(levelNum) }
    val exercises = remember(levelNum, run) { MelodyBook.deal(level) }
    val player = state.player
    val settings = state.settings
    val inst = settings.instrument
    val scope = rememberCoroutineScope()

    var index by remember { mutableIntStateOf(0) }
    val entered = remember { androidx.compose.runtime.mutableStateListOf<Int>() }   // the notes typed in so far; Delete takes the last one back
    var misses by remember { mutableIntStateOf(0) }             // wrong answers on this tune
    var mode by remember { mutableStateOf(PianoMode.TRY) }
    var phase by remember { mutableStateOf(MelodyPhase.NOTES) }
    var keyPick by remember { mutableStateOf<Int?>(null) }
    var clean by remember { mutableIntStateOf(0) }              // tunes finished with nothing wrong
    var playing by remember { mutableIntStateOf(-1) }           // which note of the tune is sounding
    var flash by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }   // last answered key and whether it was right
    var triedSinceMiss by remember { mutableStateOf(true) }
    var playJob by remember { mutableStateOf<Job?>(null) }
    var verdict by remember { mutableStateOf<Boolean?>(null) }   // null until Check is pressed; false = the tune was not right
    var checking by remember { mutableStateOf(false) }

    val ex = exercises[index]
    val midis = ex.midis

    fun stopMelody() { playJob?.cancel(); playJob = null; playing = -1 }

    fun playMelody(from: Int = 0, until: Int = midis.size) {
        stopMelody()
        player.hush()
        playJob = scope.launch {
            for (i in from until until) {
                playing = i
                val ms = (ex.tune.beats[i] * BEAT_MS).toLong()
                player.note(inst, midis[i], (ms * 0.9f).toLong())
                delay(ms)
            }
            playing = -1
        }
    }

    LaunchedEffect(Unit) { player.preload(inst) }
    LaunchedEffect(index) {
        entered.clear()
        verdict = null; checking = false; misses = 0; mode = PianoMode.TRY; phase = MelodyPhase.NOTES; keyPick = null; flash = null; triedSinceMiss = true
        player.awaitLoaded(inst, MelodyBook.LOW..MelodyBook.HIGH)
        delay(500)
        playMelody()
    }
    LaunchedEffect(flash) { if (flash != null) { delay(700); flash = null } }

    // In Answer mode the keys are typed in and nothing is judged. Once the whole tune is in, Check plays back
    // what was entered and says whether it was right. A wrong tune can be redone or skipped.
    fun press(midi: Int) {
        stopMelody()
        player.note(inst, midi)
        if (phase != MelodyPhase.NOTES || mode == PianoMode.TRY) { triedSinceMiss = true; return }
        if (checking || verdict != null || entered.size >= midis.size) return
        entered += midi
        triedSinceMiss = true
    }

    fun check() {
        if (checking || entered.size != midis.size) return
        stopMelody(); player.hush()
        checking = true
        playJob = scope.launch {
            for (i in entered.indices) {
                playing = i
                val ms = (ex.tune.beats[i] * BEAT_MS).toLong()
                player.note(inst, entered[i], (ms * 0.9f).toLong())
                delay(ms)
            }
            playing = -1
            checking = false
            val right = entered.indices.all { entered[it] == midis[it] }
            if (right) {
                phase = if (level.askKey) MelodyPhase.KEY else MelodyPhase.REVEAL
            } else {
                misses++
                verdict = false
            }
        }
    }

    fun redo() { entered.clear(); verdict = null; triedSinceMiss = false; player.hush() }

    fun skip() { verdict = null; phase = if (level.askKey) MelodyPhase.KEY else MelodyPhase.REVEAL }

    fun delete() {
        if (phase != MelodyPhase.NOTES || entered.isEmpty() || checking || verdict != null) return
        entered.removeAt(entered.lastIndex)
        player.hush()
    }

    fun next() {
        stopMelody(); player.hush()
        val wasClean = misses == 0 && (!level.askKey || keyPick == ex.key)
        val total = clean + (if (wasClean) 1 else 0)
        clean = total
        if (index + 1 < exercises.size) index++ else {
            state.saveMelodyResult(level.num, total, exercises.size)
            phase = MelodyPhase.SUMMARY
        }
    }

    if (phase == MelodyPhase.SUMMARY) {
        MelodySummary(state, level, run, clean, exercises.size, exercises.map { it.tune.title })
        return
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val tight = maxHeight < 780.dp
        val boxW = maxWidth
        val boxH = maxHeight
        val keyH = (maxHeight * 0.24f).coerceIn(140.dp, 210.dp)
        val sideways = maxWidth > maxHeight * 1.15f
        val headerPart: @Composable () -> Unit = {
            Row(Modifier.bounceIn(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundIconButton(Brand.Sunshine, "Quit this lesson", onClick = { stopMelody(); state.pop() }) { CloseIcon() }
                ProgressBar((index + (if (phase == MelodyPhase.REVEAL) 1 else 0)) / exercises.size.toFloat(), height = 14.dp, track = c.surface, modifier = Modifier.weight(1f))
                Text("${index + 1}/${exercises.size}", style = Type.label())
            }
        }
        // the title, the tune and its controls (everything but the progress row and the keys);
        // [big]: sideways, the tune's card stretches to fill its column and its note slots grow
        // [spare]: unused here (the slots grow to fill the card instead)
        // what you do next (Try/Answer, Check, the key, Next tune): under the tune upright, under the keys sideways
        val controlsPart: @Composable () -> Unit = {
            when (phase) {
                MelodyPhase.NOTES -> {
                    Column(Modifier.bounceIn(3), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Segmented(PianoMode.entries, mode, { it.label }, { mode = it }, modifier = Modifier.weight(1f), height = 48.dp)
                            // takes the last typed note back, free of charge
                            val canDelete = mode == PianoMode.ANSWER && entered.isNotEmpty() && !checking && verdict == null
                            Box(
                                Modifier.height(48.dp).dim(canDelete).then(if (canDelete) Modifier.juicy(c.grape, squish = 0.92f) else Modifier)
                                    .clip(Pill).background(Brand.Coral)
                                    .then(if (canDelete) Modifier.clickable(role = Role.Button, onClickLabel = "Delete the last note") { delete() } else Modifier)
                                    .padding(horizontal = 18.dp)
                                    .semantics { contentDescription = "Delete the last note" },
                                contentAlignment = Alignment.Center,
                            ) { Text("Delete", style = Type.strong(14, 20), color = Brand.InkOnColor) }
                        }
                        val first = if (level.giveFirst && entered.isEmpty()) ex.noteName(midis[0]) else null
                        val left = midis.size - entered.size
                        val hint = when {
                            checking -> "Playing what you entered…"
                            verdict == false -> "Not quite. The ringed notes are not right. Redo to try the whole tune again, or skip to see the answer."
                            first != null && mode == PianoMode.TRY -> "The first note is $first. Find it here, then switch to Answer and play it."
                            first != null && triedSinceMiss -> "Answer: the first note is $first. Play it to start the tune."
                            mode == PianoMode.TRY -> "Try: nothing counts. Play around until you find note ${entered.size + 1}."
                            !triedSinceMiss -> "Fresh start. Check the notes in Try first if you like, then enter the whole tune."
                            entered.isEmpty() -> "Answer: play all ${midis.size} notes. Nothing is checked until you press Check, and Delete takes a slip back."
                            left == 0 -> "All ${midis.size} notes are in. Press Check to hear them and see if they are right."
                            else -> "Answer: $left more to go. Slipped? Delete takes the last one back, free."
                        }
                        Text(hint, style = Type.body(14, 20), color = if (verdict == false) c.ink else c.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        // Redo and Skip after a miss, or Check once every note is in; each bounces in when it is needed.
                        val buttons = when {
                            verdict == false -> MelodyButtons.MISSED
                            entered.size == midis.size && mode == PianoMode.ANSWER -> MelodyButtons.CHECK
                            else -> MelodyButtons.NONE
                        }
                        Swap(buttons, Modifier.fillMaxWidth()) { b ->
                            when (b) {
                                MelodyButtons.MISSED -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    PillButton("Redo", Modifier.weight(1f), 52.dp, background = Brand.Sunshine, foreground = Brand.InkOnColor, textStyle = Type.strong(15, 22)) { redo() }
                                    PillButton("Skip", Modifier.weight(1f), 52.dp, background = c.track, textStyle = Type.strong(15, 22)) { skip() }
                                }
                                MelodyButtons.CHECK -> PrimaryButton(if (checking) "Playing…" else "Check my answer", Modifier.fillMaxWidth(), 52.dp) { check() }
                                MelodyButtons.NONE -> Unit
                            }
                        }
                    }
                }
                MelodyPhase.KEY -> {
                    Card(Modifier.bounceIn(3), gap = 12.dp) {
                        Text("Every note is in place. Which key do they belong to? Listen for the note that feels like home. The piano is still there to try things on.", style = Type.body(14, 20), color = c.muted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ex.keyOptions.forEach { k ->
                                Box(
                                    Modifier.weight(1f).height(48.dp).juicy(c.grape, squish = 0.92f).clip(Pill).background(c.track)
                                        .clickable(role = Role.RadioButton) { keyPick = k; phase = MelodyPhase.REVEAL },
                                    contentAlignment = Alignment.Center,
                                ) { Text(KEY_NAMES[k] + if (ex.tune.minor) " minor" else " major", style = Type.label(13, 18), maxLines = 1) }
                            }
                        }
                    }
                }
                else -> {
                    val keyRight = !level.askKey || keyPick == ex.key
                    Card(Modifier.bounceIn(3), gap = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Tag(if (misses == 0 && keyRight) "Clean" else "Found", if (misses == 0 && keyRight) Brand.Mint else Brand.Sunshine)
                            val notesLine = if (misses == 0) "Every note right the first time." else if (misses == 1) "One wrong try on the way." else "$misses wrong tries on the way."
                            val keyLine = when {
                                !level.askKey -> " It is in ${ex.keyName}."
                                keyRight -> " And yes, it is in ${ex.keyName}."
                                else -> " It is in ${ex.keyName}, not ${KEY_NAMES[keyPick!!]}${if (ex.tune.minor) " minor" else " major"}: ${KEY_NAMES[ex.key]} is the note that feels like home."
                            }
                            Text(notesLine + keyLine, style = Type.body(14, 20), modifier = Modifier.weight(1f))
                        }
                        if (misses > 0) Text("Next time, use Try to check every note before you press Check. A tune you have already checked is never wrong.", style = Type.caption(), color = c.muted)
                        KeyAction(Key.Enter) { next() }   // Enter on a computer keyboard
                        PrimaryButton(if (index + 1 < exercises.size) "Next tune" else "See results") { next() }
                    }
                }
            }
        }
        val tunePart: @Composable (Modifier, Boolean, ((Int) -> Unit)?) -> Unit = { cardMod, big, spare ->

            key(index, phase == MelodyPhase.NOTES) {
                Column(Modifier.bounceIn(1), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(level.section?.let { "${it.title} · ${level.title}" } ?: "Melodies · ${level.title}", style = Type.caption(), color = c.muted)
                    Text(
                        when (phase) {
                            MelodyPhase.NOTES -> "Find the notes"
                            MelodyPhase.KEY -> "Which key is it in?"
                            else -> if (misses == 0 && (!level.askKey || keyPick == ex.key)) "You found it" else "Got there"
                        },
                        style = Type.title(if (tight) 24 else 28, if (tight) 30 else 34), color = c.head,
                    )
                }
            }

            // The tune: a play button and one slot per note, filling in as they are found.
            Card(cardMod.bounceIn(2), padding = androidx.compose.foundation.layout.PaddingValues(16.dp), gap = 12.dp) {
                val playRow: @Composable () -> Unit = { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    RoundIconButton(c.grape, "Play the melody", 56.dp, onClick = { playMelody() }, tapSound = false) { PlayIcon(Brand.White, 22.dp) }
                    Column(Modifier.weight(1f)) {
                        Text(if (phase == MelodyPhase.REVEAL) ex.tune.title else "Play the melody", style = Type.strong())
                        Text(
                            if (phase == MelodyPhase.REVEAL) ex.tune.origin else "${midis.size} notes · listen as often as you like",
                            style = Type.caption(), color = c.muted,
                        )
                    }
                    Reveal(phase == MelodyPhase.NOTES && entered.size < midis.size && verdict == null, horizontal = true) {
                        PillButton("Next note", height = 40.dp, background = c.track, textStyle = Type.label(13, 18), horizontalPadding = 12.dp) { playMelody(entered.size, entered.size + 1) }
                    }
                }
                }
                val slot: @Composable (Int, androidx.compose.ui.unit.Dp) -> Unit = { i, sz ->
                        val m = midis[i]
                        val done = i < entered.size || phase != MelodyPhase.NOTES
                        val shown = if (i < entered.size) entered[i] else m
                        val current = i == entered.size && phase == MelodyPhase.NOTES
                        val given = !done && i == 0 && level.giveFirst   // named for you, but you still play it
                        val grow by animateFloatAsState(if (playing == i) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "slot")
                        Box(
                            Modifier.size(sz).graphicsLayer { val s = 1f + 0.18f * grow; scaleX = s; scaleY = s }.clip(CircleShape)
                                .background(if (done) solidFor(shown.mod(12)) else c.track)
                                .then(if (verdict == false && i < entered.size && entered[i] != m) Modifier.border(3.dp, Brand.Coral, CircleShape) else if (current) Modifier.border(2.dp, c.grape, CircleShape) else if (playing == i) Modifier.border(2.dp, Brand.Sunshine, CircleShape) else Modifier)
                                .semantics { contentDescription = "Note ${i + 1}" + if (done) ", ${ex.noteName(shown)}" else if (given) ", it is ${ex.noteName(m)}, play it" else ", not found yet" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(if (done) ex.noteName(shown) else if (given) ex.noteName(m) else if (current) "?" else "", style = Type.bold((sz.value * 0.34f).toInt().coerceIn(12, 22), (sz.value * 0.44f).toInt().coerceIn(16, 28)), color = if (done) onSolid(shown) else c.ink)
                        }
                }
                val slotsAt: @Composable (androidx.compose.ui.unit.Dp) -> Unit = { sz ->
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { midis.indices.forEach { slot(it, sz) } }
                }
                playRow()
                if (big) {
                    // the note slots fill the rest of the card: as big and round as fits, never smaller than usual
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        // rows laid out by hand (a flowing row would drop slots that do not fit), with a
                        // little slack so rounding never pushes the last row out
                        val g = 8.dp
                        var sz = 92.dp
                        var cols = 1
                        while (true) {
                            cols = ((maxWidth - 4.dp + g) / (sz + g)).toInt().coerceAtLeast(1)
                            val rows = (midis.size + cols - 1) / cols
                            if ((sz + g) * rows - g <= maxHeight - 4.dp || sz <= 36.dp) break
                            sz -= 2.dp
                        }
                        // the rows evened out (9 notes: 5 and 4, not 8 and 1)
                        val rowCount = (midis.size + cols - 1) / cols
                        val even = (midis.size + rowCount - 1) / rowCount
                        Column(verticalArrangement = Arrangement.spacedBy(g)) {
                            midis.indices.chunked(even).forEach { row ->
                                Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(g)) { row.forEach { slot(it, sz) } }
                            }
                        }
                    }
                } else slotsAt(34.dp)
            }

            if (!sideways) controlsPart()

        }
        val topPart: @Composable () -> Unit = { headerPart(); tunePart(Modifier, false, null) }
        val keysPart: @Composable (Modifier, androidx.compose.ui.unit.Dp, Boolean) -> Unit = { mod, h, fill ->
            // The piano: C4 to E5 whatever the key, so its edges give nothing away.
            val whiteMidis = remember { (MelodyBook.LOW..MelodyBook.HIGH).filter { isWhiteKey(it) } }
            val locked = phase == MelodyPhase.REVEAL || checking || verdict == false
            Keyboard(
                modifier = mod.bounceIn(4).dim(!locked, 0.6f),
                whites = whiteMidis.map { m ->
                    val f = flash?.takeIf { it.first == m }
                    WhiteKey(
                        color = if (f?.second == false) c.keyOff else if (settings.coloredKeys) solidFor(m.mod(12)) else c.whiteKey,
                        label = if (settings.showNames) noteName(m).dropLast(1) else null,
                        enabled = !locked,
                        badge = f?.let { if (it.second) Badge.RIGHT else Badge.WRONG },
                        description = noteName(m),
                        onPress = if (locked) null else ({ press(m) }),
                    )
                },
                blacks = blackPositions(whiteMidis, MelodyBook.HIGH).map { (j, m) ->
                    val f = flash?.takeIf { it.first == m }
                    BlackKey(
                        afterIndex = j,
                        color = if (f?.second == false) c.blackPressed else if (settings.coloredKeys) solidFor(m.mod(12)) else c.blackKey,
                        description = noteName(m),
                        badge = f?.let { if (it.second) Badge.RIGHT else Badge.WRONG },
                        onPress = if (locked) null else ({ press(m) }),
                    )
                },
                height = h, fillHeight = fill,
                badgeBelowBlacks = true,
                midiStart = whiteMidis.first(),
            )
        }
        if (sideways) {
            // Sideways (a tablet): the progress across the top; below it the tune and its controls in the
            // middle of the left, and the keys filling the right at a piano's proportions.
            Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                headerPart()
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(16.dp)) { tunePart(Modifier.weight(1f), true, null) }
                    // ten keys at the same shape as on a phone (0.55 as tall as wide), what to do next right under them
                    BoxWithConstraints(Modifier.weight(1.35f).fillMaxHeight()) {
                        val kh = minOf(this.maxWidth * 0.55f, this.maxHeight - 190.dp).coerceAtLeast(120.dp)
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
                            keysPart(Modifier.height(kh), kh, true)
                            controlsPart()
                        }
                    }
                }
            }
        } else if (boxH >= 600.dp) {
            // Upright: no scrolling, and no gap at the bottom. The keys take the free height (up to a real
            // piano's shape for ten keys), and anything left over is shared between the parts.
            // the phone proportions the ten keys have always had: about 0.55 as tall as they are wide
            // the keys keep their shape when there is room; the card (whose note slots grow) takes the rest
            val kh = minOf((boxW - 40.dp) * 0.55f, boxH - 480.dp).coerceAtLeast(120.dp)
            Column(
                Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(if (tight) 10.dp else 16.dp),
            ) {
                headerPart()
                // the tune's card takes the height the keys leave; its note slots grow to fill it
                tunePart(Modifier.weight(1f), true, null)
                keysPart(Modifier.height(kh), kh, true)
            }
        } else {
        // a very short screen: the old compact column, which can scroll
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(if (tight) 10.dp else 16.dp),
        ) {
            topPart()
            keysPart(Modifier, keyH, false)
        }
        }
    }
}

@Composable
private fun MelodySummary(state: AppState, level: MelodyLevel, run: Int, clean: Int, total: Int, titles: List<String>) {
    val c = colors
    val nextLevel = if (level.section != null) null else MelodyBook.LEVELS.firstOrNull { it.num == level.num + 1 }
    // Section tunes are opened from the lessons list, the rest from Melodies: go back to whichever it was.
    val close = { if (level.section != null) state.pop() else state.popTo(Screen.Melodies) }
    // Fills the screen at any size: the parts spread from top to bottom (and it scrolls on a short one)
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
    val disc = if (maxWidth > maxHeight * 1.15f) (maxHeight * 0.34f).coerceIn(150.dp, 260.dp) else (maxHeight * 0.22f).coerceIn(150.dp, 220.dp)
    ResultLayout(
        close = {
        Row(Modifier.fillMaxWidth().bounceIn(0), horizontalArrangement = Arrangement.End) {
            RoundIconButton(Brand.Sunshine, "Close", onClick = { close() }) { CloseIcon() }
        }
        },
        header = {
        Column(Modifier.fillMaxWidth().bounceIn(1, distance = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(disc).clip(CircleShape).background(Brand.Sunshine), contentAlignment = Alignment.Center) {
                Text("$clean/$total", style = Type.title(36, 40), color = Brand.InkOnColor)
            }
            Text(if (level.section != null) "Melodies done" else "${level.title} done", style = Type.title(), color = c.head, textAlign = TextAlign.Center)
            Text(
                "You found all $total tunes, $clean of them with nothing wrong." +
                    (if (clean < total) " The way to a clean round is the Try piano: check every note there before you answer." else " That is what checking before answering does."),
                style = Type.body(15, 22), color = c.muted, textAlign = TextAlign.Center,
            )
        }
        },
        middle = {
        Card(Modifier.bounceIn(2), gap = 6.dp) {
            Text("You played", style = Type.label(), color = c.muted)
            titles.forEach { Text(it, style = Type.strong(15, 22)) }
        }
        },
        buttons = {
        Column(Modifier.bounceIn(3), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (nextLevel != null) {
                PrimaryButton("Next level: ${nextLevel.title}", Modifier.fillMaxWidth(), 56.dp) { state.replace(Screen.MelodyPlay(nextLevel.num)) }
            } else {
                PrimaryButton(if (level.section != null) "Back to the lessons" else "Back to melodies", Modifier.fillMaxWidth(), 56.dp) { close() }
            }
            PillButton(if (level.section != null) "Play these again" else "Play this level again", Modifier.fillMaxWidth(), 56.dp) { state.replace(Screen.MelodyPlay(level.num, run + 1)) }
        }
        },
    )
    }
}
