package com.notenoodle.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.draw.alpha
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
import com.notenoodle.app.ui.components.RoundIconButton
import com.notenoodle.app.ui.components.Segmented
import com.notenoodle.app.ui.components.Tag
import com.notenoodle.app.ui.components.TogetherIcon
import com.notenoodle.app.ui.components.WhiteKey
import com.notenoodle.app.ui.components.blackPositions
import com.notenoodle.app.ui.components.bounceIn
import com.notenoodle.app.ui.components.juicy
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors
import com.notenoodle.app.ui.theme.solidFor
import com.notenoodle.app.ui.theme.onSolid
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The melody levels: hear the opening of a tune, find its notes on the piano, then name its key. */
@Composable
fun MelodiesScreen(state: AppState) {
    val c = colors
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(Modifier.bounceIn(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundIconButton(Brand.Lilac, "Back to home", onClick = { state.pop() }) { BackIcon() }
                Column(Modifier.weight(1f)) {
                    Text("Melodies", style = Type.title(28, 34), color = c.head)
                    Text("Hear a tune, find its notes, name its key", style = Type.caption(), color = c.muted)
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

            Card(Modifier.bounceIn(2), padding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp), gap = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LensDisc(Brand.Lilac, 48.dp) { fg -> Text("1", style = Type.cardTitle(), color = fg) }
                    Column(Modifier.weight(1f)) {
                        Text("Major keys", style = Type.cardTitle(), color = c.head)
                        Text("Starts with three notes in C, ends with whole tunes in any key", style = Type.caption(), color = c.muted)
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
        PinnedBack(scroll, Brand.Lilac, "Back to home", title = "Melodies") { state.pop() }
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
                best != null -> CheckIcon(Brand.InkOnColor, 18.dp)
                else -> PlayIcon(Brand.White, 14.dp)
            }
        }
        Column(Modifier.weight(1f)) {
            Text("Level ${level.num}: ${level.title}", style = Type.strong(15, 22))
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

private const val BEAT_MS = 430L

/** One melody lesson: five tunes, each found note by note on the piano. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MelodyPlayScreen(state: AppState, levelNum: Int, run: Int = 0) {
    val c = colors
    val level = remember(levelNum) { MelodyBook.level(levelNum) }
    val exercises = remember(levelNum, run) { MelodyBook.deal(level) }
    val player = state.player
    val settings = state.settings
    val inst = settings.instrument
    val scope = rememberCoroutineScope()

    var index by remember { mutableIntStateOf(0) }
    var found by remember { mutableIntStateOf(0) }              // notes of this tune answered so far
    var misses by remember { mutableIntStateOf(0) }             // wrong answers on this tune
    var mode by remember { mutableStateOf(PianoMode.TRY) }
    var phase by remember { mutableStateOf(MelodyPhase.NOTES) }
    var keyPick by remember { mutableStateOf<Int?>(null) }
    var clean by remember { mutableIntStateOf(0) }              // tunes finished with nothing wrong
    var playing by remember { mutableIntStateOf(-1) }           // which note of the tune is sounding
    var flash by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }   // last answered key and whether it was right
    var triedSinceMiss by remember { mutableStateOf(true) }
    var playJob by remember { mutableStateOf<Job?>(null) }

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
        found = 0
        misses = 0; mode = PianoMode.TRY; phase = MelodyPhase.NOTES; keyPick = null; flash = null; triedSinceMiss = true
        player.awaitLoaded(inst, MelodyBook.LOW..MelodyBook.HIGH)
        delay(500)
        playMelody()
    }
    LaunchedEffect(flash) { if (flash != null) { delay(700); flash = null } }

    fun press(midi: Int) {
        stopMelody()
        player.note(inst, midi)
        if (phase != MelodyPhase.NOTES || mode == PianoMode.TRY) { triedSinceMiss = true; return }
        if (midi == midis[found]) {
            flash = midi to true
            found++
            if (found == midis.size) phase = if (level.askKey) MelodyPhase.KEY else MelodyPhase.REVEAL
        } else {
            flash = midi to false
            misses++
            triedSinceMiss = false
        }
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
        val keyH = (maxHeight * 0.24f).coerceIn(140.dp, 210.dp)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(if (tight) 10.dp else 16.dp),
        ) {
            Row(Modifier.bounceIn(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundIconButton(Brand.Lilac, "Quit this lesson", onClick = { stopMelody(); state.pop() }) { CloseIcon() }
                ProgressBar((index + (if (phase == MelodyPhase.REVEAL) 1 else 0)) / exercises.size.toFloat(), height = 14.dp, track = c.surface, modifier = Modifier.weight(1f))
                Text("${index + 1}/${exercises.size}", style = Type.label())
            }

            key(index, phase == MelodyPhase.NOTES) {
                Column(Modifier.bounceIn(1), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(level.section?.let { "${it.title} · ${level.title}" } ?: "Melodies · Level ${level.num} · ${level.title}", style = Type.caption(), color = c.muted)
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
            Card(Modifier.bounceIn(2), padding = androidx.compose.foundation.layout.PaddingValues(16.dp), gap = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    RoundIconButton(c.grape, "Play the melody", 56.dp, onClick = { playMelody() }, tapSound = false) { PlayIcon(Brand.White, 22.dp) }
                    Column(Modifier.weight(1f)) {
                        Text(if (phase == MelodyPhase.REVEAL) ex.tune.title else "Play the melody", style = Type.strong())
                        Text(
                            if (phase == MelodyPhase.REVEAL) ex.tune.origin else "${midis.size} notes · listen as often as you like",
                            style = Type.caption(), color = c.muted,
                        )
                    }
                    if (phase == MelodyPhase.NOTES && found < midis.size) {
                        PillButton("Next note", height = 40.dp, background = c.track, textStyle = Type.label(13, 18), horizontalPadding = 12.dp) { playMelody(found, found + 1) }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    midis.forEachIndexed { i, m ->
                        val done = i < found
                        val current = i == found && phase == MelodyPhase.NOTES
                        val given = !done && i == 0 && level.giveFirst   // named for you, but you still play it
                        val grow by animateFloatAsState(if (playing == i) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "slot")
                        Box(
                            Modifier.size(34.dp).graphicsLayer { val s = 1f + 0.18f * grow; scaleX = s; scaleY = s }.clip(CircleShape)
                                .background(if (done) solidFor(m.mod(12)) else c.track)
                                .then(if (current) Modifier.border(2.dp, c.grape, CircleShape) else if (playing == i) Modifier.border(2.dp, Brand.Sunshine, CircleShape) else Modifier)
                                .semantics { contentDescription = "Note ${i + 1}" + if (done) ", ${ex.noteName(m)}" else if (given) ", it is ${ex.noteName(m)}, play it" else ", not found yet" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(if (done || given) ex.noteName(m) else if (current) "?" else "", style = Type.bold(12, 16), color = if (done) onSolid(m) else c.ink)
                        }
                    }
                }
            }

            when (phase) {
                MelodyPhase.NOTES -> {
                    Column(Modifier.bounceIn(3), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Segmented(PianoMode.entries, mode, { it.label }, { mode = it })
                        val first = if (level.giveFirst && found == 0) ex.noteName(midis[0]) else null
                        val hint = when {
                            first != null && mode == PianoMode.TRY -> "The first note is $first. Find it here, then switch to Answer and play it."
                            first != null && triedSinceMiss -> "Answer: the first note is $first. Play it to start the tune."
                            mode == PianoMode.TRY -> "Try: nothing counts. Play around until you find note ${found + 1}."
                            !triedSinceMiss -> "Not that one. Don't guess: go back to Try and find it first."
                            else -> "Answer: the next key you press is your answer for note ${found + 1}."
                        }
                        Text(hint, style = Type.body(14, 20), color = if (mode == PianoMode.ANSWER && !triedSinceMiss) c.ink else c.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
                MelodyPhase.KEY -> {
                    Card(Modifier.bounceIn(3), gap = 12.dp) {
                        Text("Every note is in place. Which key do they belong to? The piano is still there to try things on.", style = Type.body(14, 20), color = c.muted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ex.keyOptions.forEach { k ->
                                Box(
                                    Modifier.weight(1f).height(48.dp).juicy(c.grape, squish = 0.92f).clip(Pill).background(c.track)
                                        .clickable(role = Role.RadioButton) { keyPick = k; phase = MelodyPhase.REVEAL },
                                    contentAlignment = Alignment.Center,
                                ) { Text("${KEY_NAMES[k]} major", style = Type.label(13, 18), maxLines = 1) }
                            }
                        }
                    }
                }
                else -> {
                    val keyRight = !level.askKey || keyPick == ex.key
                    Card(Modifier.bounceIn(3), gap = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Tag(if (misses == 0 && keyRight) "Clean" else "Found", if (misses == 0 && keyRight) Brand.Mint else Brand.Sunshine)
                            val notesLine = if (misses == 0) "Every note right the first time." else if (misses == 1) "One wrong answer on the way." else "$misses wrong answers on the way."
                            val keyLine = when {
                                !level.askKey -> " It is in ${ex.keyName}."
                                keyRight -> " And yes, it is in ${KEY_NAMES[ex.key]} major."
                                else -> " It is in ${KEY_NAMES[ex.key]} major, not ${KEY_NAMES[keyPick!!]} major: ${KEY_NAMES[ex.key]} is the note that feels like home."
                            }
                            Text(notesLine + keyLine, style = Type.body(14, 20), modifier = Modifier.weight(1f))
                        }
                        if (misses > 0) Text("Next time, stay in Try until the note matches. An answer you have already checked is never wrong.", style = Type.caption(), color = c.muted)
                        PrimaryButton(if (index + 1 < exercises.size) "Next tune" else "See results") { next() }
                    }
                }
            }

            // The piano: C4 to E5 whatever the key, so its edges give nothing away.
            val whiteMidis = remember { (MelodyBook.LOW..MelodyBook.HIGH).filter { isWhiteKey(it) } }
            val locked = phase == MelodyPhase.REVEAL
            Keyboard(
                modifier = Modifier.bounceIn(4).alpha(if (locked) 0.6f else 1f),
                whites = whiteMidis.map { m ->
                    val f = flash?.takeIf { it.first == m }
                    WhiteKey(
                        color = if (f?.second == false) c.keyOff else if (settings.coloredKeys) solidFor(m.mod(12)) else c.whiteKey,
                        label = if (settings.showNames) noteName(m).dropLast(1) else null,
                        bubble = if (settings.coloredKeys) Brand.White else c.bubbleOff,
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
                height = keyH,
                labelSize = 24.dp,
                badgeTop = keyH * 0.63f,
            )
        }
    }
}

@Composable
private fun MelodySummary(state: AppState, level: MelodyLevel, run: Int, clean: Int, total: Int, titles: List<String>) {
    val c = colors
    val nextLevel = if (level.section != null) null else MelodyBook.LEVELS.firstOrNull { it.num == level.num + 1 }
    // Section tunes are opened from the lessons list, the rest from Melodies: go back to whichever it was.
    val close = { if (level.section != null) state.pop() else state.popTo(Screen.Melodies) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(Modifier.fillMaxWidth().bounceIn(0), horizontalArrangement = Arrangement.End) {
            RoundIconButton(Brand.Lilac, "Close", onClick = { close() }) { CloseIcon() }
        }
        Column(Modifier.fillMaxWidth().bounceIn(1, distance = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(150.dp).clip(CircleShape).background(Brand.Sunshine), contentAlignment = Alignment.Center) {
                Text("$clean/$total", style = Type.title(36, 40), color = Brand.InkOnColor)
            }
            Text(if (level.section != null) "Melodies done" else "Level ${level.num} done", style = Type.title(), color = c.head, textAlign = TextAlign.Center)
            Text(
                "You found all $total tunes, $clean of them without a single wrong answer." +
                    (if (clean < total) " The way to a clean round is the Try piano: check every note there before you answer." else " That is what checking before answering does."),
                style = Type.body(15, 22), color = c.muted, textAlign = TextAlign.Center,
            )
        }
        Card(Modifier.bounceIn(2), gap = 6.dp) {
            Text("You played", style = Type.label(), color = c.muted)
            titles.forEach { Text(it, style = Type.strong(15, 22)) }
        }
        Column(Modifier.bounceIn(3), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (nextLevel != null) {
                PrimaryButton("Next level: ${nextLevel.title}", Modifier.fillMaxWidth(), 56.dp) { state.replace(Screen.MelodyPlay(nextLevel.num)) }
            } else {
                PrimaryButton(if (level.section != null) "Back to the lessons" else "Back to melodies", Modifier.fillMaxWidth(), 56.dp) { close() }
            }
            PillButton(if (level.section != null) "Play these again" else "Play this level again", Modifier.fillMaxWidth(), 56.dp) { state.replace(Screen.MelodyPlay(level.num, run + 1)) }
        }
    }
}
