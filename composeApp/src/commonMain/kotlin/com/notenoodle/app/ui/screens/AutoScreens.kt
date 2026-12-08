package com.notenoodle.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.notenoodle.app.AppState
import com.notenoodle.app.Screen
import com.notenoodle.app.audio.say
import com.notenoodle.app.model.AutoConfig
import com.notenoodle.app.model.AutoEntry
import com.notenoodle.app.model.Instrument
import com.notenoodle.app.model.KEY_NAMES
import com.notenoodle.app.model.LabelMode
import com.notenoodle.app.model.ScaleKind
import com.notenoodle.app.model.dayLabel
import com.notenoodle.app.platform.keepScreenOn
import com.notenoodle.app.platform.localDay
import com.notenoodle.app.ui.components.BackIcon
import com.notenoodle.app.ui.components.BookIcon
import com.notenoodle.app.ui.components.Card
import com.notenoodle.app.ui.components.CloseIcon
import com.notenoodle.app.ui.components.Pill
import com.notenoodle.app.ui.components.PillButton
import com.notenoodle.app.ui.components.PinnedBack
import com.notenoodle.app.ui.components.PlayIcon
import com.notenoodle.app.ui.components.PrimaryButton
import com.notenoodle.app.ui.components.RoundIconButton
import com.notenoodle.app.ui.components.SectionHeading
import com.notenoodle.app.ui.components.Segmented
import com.notenoodle.app.ui.components.SwitchRow
import com.notenoodle.app.ui.components.TutorialPopup
import com.notenoodle.app.ui.components.bounceIn
import com.notenoodle.app.ui.components.juicy
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors
import com.notenoodle.app.ui.theme.onSolid
import com.notenoodle.app.ui.theme.solidFor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.time.TimeSource
import kotlinx.coroutines.delay

/** One pickable pill: grape when chosen. */
@Composable
private fun Chip(text: String, on: Boolean, modifier: Modifier = Modifier, pad: Dp = 14.dp, onClick: () -> Unit) {
    val c = colors
    Box(
        modifier.height(40.dp).juicy(c.grape, squish = 0.92f).clip(Pill).background(if (on) c.grape else c.track)
            .clickable(role = Role.RadioButton, onClick = onClick).padding(horizontal = pad),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = Type.label(), color = if (on) Brand.White else c.ink, maxLines = 1)
    }
}

@Composable
private fun Section(title: String, order: Int, content: @Composable () -> Unit) {
    Column(Modifier.bounceIn(order), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeading(title)
        content()
    }
}

@Composable
private fun sliderColors() = colors.let { c ->
    SliderDefaults.colors(
        thumbColor = c.grape, activeTrackColor = c.grape, inactiveTrackColor = c.track,
        activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent,
    )
}

/** The Auto mode menu: pick the key, the scale, the sound and the time, then start. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoScreen(state: AppState) {
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        AutoScreenBody(state)
        TutorialPopup(
            state, "tutAuto", "Auto mode",
            listOf(
                "Hands-free ear training. Pick a key and a scale, press Start and put the phone down.",
                "The app plays the scale once, then a note at a time. Say which note you think it is before the calm voice tells you. You score yourself with stars at the end. Tap About for the full story.",
            ),
            Brand.Mint,
        ) { fg -> PlayIcon(fg, 30.dp) }
    }
}

@Composable
private fun AutoScreenBody(state: AppState) {
    val c = colors
    val cfg = state.autoConfig
    val voice = remember { state.voice }               // starts the phone's speech engine while the menu is read
    var voiceMissing by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(3000)
        voiceMissing = !voice.available
    }
    LaunchedEffect(cfg.instrument) { state.player.preload(cfg.instrument) }

    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Row(Modifier.bounceIn(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundIconButton(Brand.Mint, "Back to home", onClick = { state.pop() }) { BackIcon() }
                Column(Modifier.weight(1f)) {
                    Text("Auto mode", style = Type.title(28, 34), color = c.head)
                    Text("Hands-free: listen, guess, hear the answer", style = Type.caption(), color = c.muted)
                }
                PillButton("About", height = 44.dp, textStyle = Type.label(), leading = { BookIcon(c.ink, 18.dp) }, horizontalPadding = 14.dp) { state.push(Screen.AutoAbout) }
            }

            Section("Key", 1) {
                Card(gap = 8.dp) {
                    KEY_NAMES.indices.chunked(6).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { k -> Chip(KEY_NAMES[k], cfg.key == k, Modifier.weight(1f), pad = 0.dp) { state.updateAuto { it.copy(key = k) } } }
                        }
                    }
                }
            }

            Section("Scale", 2) {
                Card {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ScaleKind.entries.forEach { s -> Chip(s.label, cfg.scale == s) { state.updateAuto { it.copy(scale = s) } } }
                    }
                }
            }

            Section("Sound", 3) {
                Card {
                    Segmented(Instrument.entries, cfg.instrument, { it.label }, { v -> state.updateAuto { it.copy(instrument = v) } }, textSize = 13)
                }
            }

            Section("Time", 4) {
                Card {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("How long", style = Type.label())
                            Text(cfg.timeLabel, style = Type.label(), color = c.muted)
                        }
                        // The far left is Infinite; then 2 minutes up to 60, one minute at a time.
                        val first = AutoConfig.MIN_MINUTES - 1
                        Slider(
                            value = if (cfg.infinite) first.toFloat() else cfg.minutes.toFloat(),
                            onValueChange = { v ->
                                val p = v.roundToInt().coerceIn(first, AutoConfig.MAX_MINUTES)
                                state.updateAuto { it.copy(minutes = if (p == first) 0 else p) }
                            },
                            valueRange = first.toFloat()..AutoConfig.MAX_MINUTES.toFloat(),
                            steps = AutoConfig.MAX_MINUTES - first - 1,
                            colors = sliderColors(),
                            modifier = Modifier.fillMaxWidth().height(40.dp).semantics { contentDescription = "Session length" },
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Infinite", style = Type.caption(), color = c.muted)
                            Text("1 hour", style = Type.caption(), color = c.muted)
                        }
                    }
                }
            }

            Section("Each note", 5) {
                Card {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Times each note plays", style = Type.label())
                        Segmented((1..5).toList(), cfg.plays, { "$it" }, { v -> state.updateAuto { it.copy(plays = v) } })
                        Text("One play is the key note, the note, then both together. The answer comes after the last play.", style = Type.caption(), color = c.muted)
                    }
                    SwitchRow("Play the key note first", cfg.keyNoteFirst, { state.updateAuto { it.copy(keyNoteFirst = !it.keyNoteFirst) } }, "Hear ${KEY_NAMES[cfg.key]}, then the note by itself, then both together, like a lesson question")
                }
            }

            Section("Voice", 6) {
                Card {
                    Column {
                        Text("A calm voice says the answer", style = Type.strong())
                        Text("After the last play of each note. It shows on the screen too.", style = Type.caption(), color = c.muted)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("The answer is given as", style = Type.label())
                        Segmented(LabelMode.entries, state.settings.labelMode, { it.label }, { v -> state.updateSettings { it.copy(labelMode = v) } })
                    }
                    if (voiceMissing) {
                        Text("The voice could not be started on this phone, so answers will only show on the screen.", style = Type.caption(), color = c.muted)
                    }
                }
            }

            // Every scored session in the key and scale picked above, newest first.
            val history by remember(cfg.key, cfg.scale) { androidx.compose.runtime.derivedStateOf { state.autoHistory(cfg.key, cfg.scale) } }
            Section("Your history in ${cfg.title}", 7) {
                Card(gap = 10.dp) {
                    if (history.isEmpty()) {
                        Text("No sessions in ${cfg.title} yet. The stars you give yourself after each one are saved here.", style = Type.body(14, 20), color = c.muted)
                    } else {
                        val today = remember { localDay() }
                        val average = history.sumOf { it.stars } / history.size.toFloat()
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StarIcon(Brand.Sunshine, 22.dp)
                            Text("${(average * 10).roundToInt() / 10f} average", style = Type.strong(), modifier = Modifier.weight(1f))
                            Text(if (history.size == 1) "1 session" else "${history.size} sessions", style = Type.label(), color = c.muted)
                        }
                        history.takeLast(HISTORY_SHOWN).reversed().forEach { e ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(dayLabel(e.day, today), style = Type.label(), modifier = Modifier.weight(1f))
                                Row(Modifier.semantics { contentDescription = "${e.stars} of ${AutoEntry.MAX_STARS} stars" }, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    (1..AutoEntry.MAX_STARS).forEach { n -> StarIcon(if (n <= e.stars) Brand.Sunshine else c.track, 16.dp) }
                                }
                                Text(if (e.notes == 1) "1 note" else "${e.notes} notes", style = Type.caption(), color = c.muted, textAlign = TextAlign.End, modifier = Modifier.width(64.dp))
                            }
                        }
                        if (history.size > HISTORY_SHOWN) Text("Showing the latest $HISTORY_SHOWN of ${history.size}.", style = Type.caption(), color = c.muted)
                    }
                }
            }
        }
        PinnedBack(scroll, Brand.Mint, "Back to home", title = "Auto mode") { state.pop() }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(c.canvas).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp)) {
            PrimaryButton("Start · ${cfg.title} · ${cfg.timeLabel.lowercase()}", Modifier.fillMaxWidth(), 56.dp) { state.push(Screen.AutoRun) }
        }
    }
}

/** What Auto mode is and how to use it. */
@Composable
fun AutoAboutScreen(state: AppState) {
    val c = colors
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.bounceIn(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundIconButton(Brand.Mint, "Back to Auto mode", onClick = { state.pop() }) { BackIcon() }
                Text("About Auto mode", style = Type.title(28, 34), color = c.head)
            }
            AboutCard(1, "What it is",
                "Auto mode is ear training with your hands free. Pick a key and a scale, press Start and put the phone down. " +
                    "The app plays the scale once so your ear knows the key. Then, for each note, it plays the key note, the note by itself, and both together.")
            AboutCard(2, "What you do",
                "Say to yourself, or out loud, which note you think it is. There is nothing to tap. " +
                    "After the note has played as many times as you chose, a calm voice tells you what it was, and the next note starts.")
            AboutCard(3, "Scoring yourself",
                "Nobody checks your answers. When you end the session, or the timer runs out, you give yourself one to five stars for how often you called the note before the voice did. " +
                    "Be honest; the stars are only for you. Every session is saved, and the Auto mode menu shows your history for the key and scale you have picked.")
            AboutCard(4, "The settings",
                "Key and scale decide which notes can come up. Sound picks the instrument. " +
                    "Time runs from 2 minutes to 1 hour, or Infinite to keep going until you stop it. " +
                    "Times each note plays gives you longer to think. " +
                    "Turn Play the key note first off to hear each note on its own, with nothing to measure it against.")
            AboutCard(5, "The voice",
                "It can say numbers (one, flat three), note names (E flat) or solfège (Do, Me). " +
                    "The words are recorded into the app, so it sounds the same on every phone and works offline. The answer always shows on the screen as well.")
            Row(
                Modifier.fillMaxWidth().bounceIn(6).clip(RoundedCornerShape(24.dp)).background(Brand.Sunshine).padding(20.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Good for", style = Type.cardTitle(), color = Brand.InkOnColor)
                    Text("Walking, washing up, lying down with your eyes closed. The screen stays on while a session runs, and the lessons are still the place to learn a new interval first.", style = Type.body(14, 20), color = Brand.InkOnColor)
                }
            }
        }
        PinnedBack(scroll, Brand.Mint, "Back to Auto mode", title = "About Auto mode") { state.pop() }
    }
}

@Composable
private fun AboutCard(order: Int, title: String, body: String) {
    Card(Modifier.bounceIn(order), gap = 6.dp) {
        Text(title, style = Type.cardTitle(), color = colors.head)
        Text(body, style = Type.body(15, 22))
    }
}

private const val HISTORY_SHOWN = 8

/** How much quicker than the written-out timings a session runs: 1.2 is 20% faster. */
private const val AUTO_TEMPO = 1.2f

private enum class AutoStage { KEY, LISTEN, ANSWER }

/** Which sound of one play is going: the key note, the mystery note alone, or both. */
private enum class AutoPart { KEY_NOTE, NOTE, TOGETHER }

/** What the big disc shows; a change of face is what animates. */
private sealed interface DiscFace {
    data object Key : DiscFace
    data object Question : DiscFace
    data class Answer(val midi: Int) : DiscFace
}

private fun clock(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    val m = s / 60
    return if (m >= 60) "${m / 60}:${(m % 60).toString().padStart(2, '0')}:${(s % 60).toString().padStart(2, '0')}"
    else "$m:${(s % 60).toString().padStart(2, '0')}"
}

/** A running session: the scale to set the key, then note after note with the answer spoken. */
@Composable
fun AutoRunScreen(state: AppState) {
    val c = colors
    val cfg = remember { state.autoConfig }
    val player = state.player
    val voice = remember { state.voice }
    val notes = remember { cfg.notes() }
    val limitMs = cfg.minutes * 60_000L

    var paused by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var count by remember { mutableIntStateOf(0) }            // notes whose answer has been given
    var current by remember { mutableStateOf<Int?>(null) }
    var stage by remember { mutableStateOf(AutoStage.KEY) }
    var playIndex by remember { mutableIntStateOf(0) }        // which play of this note, from 1
    var part by remember { mutableStateOf(AutoPart.NOTE) }
    var finished by remember { mutableStateOf(false) }

    fun end() {
        if (finished) return
        finished = true
        voice.stop()
        player.hush()
        if (count == 0) state.pop() else state.replace(Screen.AutoScore(count, (elapsedMs / 1000).toInt()))
    }

    DisposableEffect(Unit) {
        keepScreenOn(true)
        onDispose { keepScreenOn(false); voice.stop() }
    }

    // The session clock: only runs while not paused.
    LaunchedEffect(Unit) {
        var mark = TimeSource.Monotonic.markNow()
        while (true) {
            delay(200)
            val now = TimeSource.Monotonic.markNow()
            if (!paused) elapsedMs += (now - mark).inWholeMilliseconds
            mark = now
        }
    }

    LaunchedEffect(Unit) {
        /** Waits [ms] of un-paused time, shortened by the session's tempo. */
        suspend fun hold(ms: Long) {
            var left = (ms / AUTO_TEMPO).toLong()
            while (left > 0 || paused) { delay(50); if (!paused) left -= 50 }
        }
        val gap = state.settings.gap.millis
        player.awaitLoaded(cfg.instrument, notes.first()..notes.last(), 2500)
        hold(500)
        voice.say(cfg.titleClip, cfg.spokenTitle, state.settings.volumeFraction); hold(300)
        for (m in notes) { player.noteLit(cfg.instrument, m, 420); hold(480) }
        hold(1500)

        val recent = ArrayDeque<Int>()
        while (limitMs <= 0 || elapsedMs < limitMs) {
            val m = pickAutoNote(notes, recent)
            recent.addLast(m); if (recent.size > 2) recent.removeFirst()
            current = m; stage = AutoStage.LISTEN; playIndex = 0; part = AutoPart.NOTE
            repeat(cfg.plays) { i ->
                playIndex = i + 1
                if (i > 0) hold(700)                                    // a breath between repeats
                if (cfg.keyNoteFirst) {
                    // like a lesson question: the key note, the note by itself, then both together,
                    // each faded out before the next so they stay three separate sounds
                    part = AutoPart.KEY_NOTE
                    player.hush(); player.noteLit(cfg.instrument, cfg.root, 900); hold(gap + 500)
                    part = AutoPart.NOTE
                    player.hush(); player.noteLit(cfg.instrument, m, 900); hold(gap + 500)
                    part = AutoPart.TOGETHER
                    player.hush(); player.noteLit(cfg.instrument, cfg.root, 1300); player.noteLit(cfg.instrument, m, 1300); hold(gap + 900)
                } else {
                    part = AutoPart.NOTE
                    player.noteLit(cfg.instrument, m, 900); hold(gap + 900)
                }
            }
            hold(1500)                                              // thinking time before the answer
            stage = AutoStage.ANSWER
            count++
            if (voice.available) voice.say(cfg.clip(m, state.settings.labelMode), cfg.spoken(m, state.settings.labelMode), state.settings.volumeFraction) else hold(1000)
            hold(2000)
        }
        end()
    }

    val note = current
    val answer = stage == AutoStage.ANSWER && note != null
    val ringing = player.sounding.isNotEmpty()
    val pulse by animateFloatAsState(if (ringing) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 400f), label = "pulse")
    // The answer does not just appear: the disc's colour washes in, the disc gives a small bounce,
    // and the label springs up from small while the question mark fades away.
    val discColor by animateColorAsState(if (answer) solidFor((note!! - cfg.root).mod(12)) else c.surface, tween(450), label = "disc")
    val pop by animateFloatAsState(if (answer) 1f else 0f, spring(dampingRatio = 0.4f, stiffness = 220f), label = "pop")
    val face = when {
        answer -> DiscFace.Answer(note!!)
        stage == AutoStage.KEY -> DiscFace.Key
        else -> DiscFace.Question
    }

    Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.bounceIn(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RoundIconButton(Brand.Mint, "End the session", onClick = { end() }) { CloseIcon() }
            Column(Modifier.weight(1f)) {
                Text(cfg.title.replaceFirstChar { it.uppercase() }, style = Type.heading(), color = c.head, maxLines = 1)
                Text("${cfg.instrument.label} · ${if (count == 1) "1 note" else "$count notes"} so far", style = Type.caption(), color = c.muted)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(remember(cfg.infinite, limitMs) { androidx.compose.runtime.derivedStateOf { if (cfg.infinite) clock(elapsedMs) else clock(limitMs - elapsedMs + 999) } }.value, style = Type.heading(), color = c.head)
                Text(if (cfg.infinite) "Infinite" else "left", style = Type.caption(), color = c.muted)
            }
        }

        Column(Modifier.weight(1f).fillMaxWidth().bounceIn(1), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)) {
            Box(
                Modifier.size(220.dp).graphicsLayer { val s = 1f + 0.06f * pulse + 0.05f * pop; scaleX = s; scaleY = s }.clip(CircleShape).background(discColor),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = face,
                    transitionSpec = {
                        (fadeIn(tween(300, delayMillis = 100)) + scaleIn(spring(dampingRatio = 0.5f, stiffness = 260f), initialScale = 0.4f))
                            .togetherWith(fadeOut(tween(160)) + scaleOut(tween(160), targetScale = 0.7f))
                    },
                    contentAlignment = Alignment.Center,
                    label = "face",
                ) { f ->
                    when (f) {
                        is DiscFace.Answer -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(cfg.label(f.midi, state.settings.labelMode), style = Type.display(72, 80), color = onSolid(f.midi - cfg.root))
                            if (state.settings.labelMode != LabelMode.NOTES) Text(cfg.noteName(f.midi), style = Type.strong(), color = onSolid(f.midi - cfg.root))
                        }
                        DiscFace.Key -> Text(KEY_NAMES[cfg.key], style = Type.display(72, 80), color = c.head)
                        DiscFace.Question -> Text("?", style = Type.display(96, 100), color = c.muted)
                    }
                }
            }
            val line = when {
                paused -> "Paused"
                stage == AutoStage.KEY -> "Listen to the scale: this is the key"
                answer -> "Did you get it?"
                part == AutoPart.KEY_NOTE -> "The key note"
                part == AutoPart.TOGETHER -> "Both together"
                else -> "Say it to yourself"
            }
            Text(line, style = Type.title(24, 30), color = c.head, textAlign = TextAlign.Center)
            // One dot per play of this note, filling as they go.
            Row(Modifier.height(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (stage != AutoStage.KEY) repeat(cfg.plays) { i ->
                    Box(Modifier.size(12.dp).clip(CircleShape).background(if (i < playIndex) c.grape else c.dot))
                }
            }
        }

        Row(Modifier.bounceIn(2), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Wide enough for the play icon and "Resume" on a narrow phone; the padding tightens to help.
            PillButton(if (paused) "Resume" else "Pause", Modifier.weight(3f), 56.dp, leading = if (paused) ({ PlayIcon(c.ink, 16.dp) }) else null, horizontalPadding = 10.dp) { paused = !paused }
            PrimaryButton(if (count == 0) "End" else "End and score", Modifier.weight(4f), 56.dp, ) { end() }
        }
    }
}

private val STAR_WORDS = listOf("Tap a star", "Mostly guessing", "Got a few", "About half", "Most of them", "Nearly every one")

/** After a session: one to five stars for how often you called the note before the voice did. */
@Composable
fun AutoScoreScreen(state: AppState, total: Int, seconds: Int) {
    val c = colors
    val cfg = state.autoConfig
    var stars by remember { mutableIntStateOf(0) }
    fun save() = state.saveAutoSession(stars, total)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(Modifier.fillMaxWidth().bounceIn(0), horizontalArrangement = Arrangement.End) {
            RoundIconButton(Brand.Mint, "Close without scoring", onClick = { state.popTo(Screen.Auto) }) { CloseIcon() }
        }
        Column(Modifier.fillMaxWidth().bounceIn(1, distance = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(150.dp).clip(CircleShape).background(Brand.Sunshine), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$total", style = Type.title(if (total >= 100) 36 else 44, 48), color = Brand.InkOnColor)
                    Text(if (total == 1) "note" else "notes", style = Type.label(), color = Brand.InkOnColor)
                }
            }
            Text("How did it go?", style = Type.title(), color = c.head, textAlign = TextAlign.Center)
            Text(
                "${clock(seconds * 1000L)} in ${cfg.title}. How often did you call the note before the voice did?",
                style = Type.body(15, 22), color = c.muted, textAlign = TextAlign.Center,
            )
        }

        Card(Modifier.bounceIn(2), gap = 12.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
                (1..AutoEntry.MAX_STARS).forEach { n ->
                    val on = n <= stars
                    val grow by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.4f, stiffness = 300f), label = "star")
                    Box(
                        Modifier.size(56.dp).juicy(Brand.Sunshine, squish = 0.85f).clip(CircleShape)
                            .clickable(role = Role.RadioButton) { stars = n }
                            .semantics { contentDescription = if (n == 1) "1 star" else "$n stars" },
                        contentAlignment = Alignment.Center,
                    ) {
                        StarIcon(if (on) Brand.Sunshine else c.track, 44.dp, Modifier.graphicsLayer { val s = 0.86f + 0.14f * grow; scaleX = s; scaleY = s })
                    }
                }
            }
            Text(STAR_WORDS[stars], style = Type.strong(), color = if (stars == 0) c.muted else c.ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }

        Column(Modifier.bounceIn(3), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.alpha(if (stars == 0) 0.45f else 1f)) {
                PrimaryButton("Save my stars", Modifier.fillMaxWidth(), 56.dp, enabled = stars > 0) { save(); state.popTo(Screen.Auto) }
            }
            PillButton(if (stars == 0) "Go again without scoring" else "Save and go again", Modifier.fillMaxWidth(), 56.dp) { if (stars > 0) save(); state.replace(Screen.AutoRun) }
        }
    }
}

/** A five-point star with slightly rounded tips. */
@Composable
private fun StarIcon(color: Color, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val cx = this.size.width / 2; val cy = this.size.height / 2 * 1.04f
        val outer = this.size.width * 0.46f; val inner = outer * 0.5f
        val p = Path().apply {
            for (i in 0 until 10) {
                val rad = if (i % 2 == 0) outer else inner
                val a = -PI / 2 + i * PI / 5
                val x = cx + (rad * cos(a)).toFloat(); val y = cy + (rad * sin(a)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(p, color)
        drawPath(p, color, style = Stroke(this.size.width * 0.08f, join = StrokeJoin.Round))
    }
}

/**
 * The next Auto mode note. A note (or its octave) never comes back until two other notes have
 * played, and a note right next to the last one (a step of two semitones or less) is five times
 * less likely than any other, so the answer can't just be walked to from the note before.
 */
private fun pickAutoNote(notes: List<Int>, recent: List<Int>): Int {
    val prev = recent.lastOrNull()
    val fresh = notes.filter { n -> recent.none { it.mod(12) == n.mod(12) } }
        .ifEmpty { notes.filter { it != prev } }.ifEmpty { notes }
    val weighted = fresh.map { n -> n to if (prev != null && kotlin.math.abs(n - prev) <= 2) 1 else 5 }
    var r = kotlin.random.Random.nextInt(weighted.sumOf { it.second })
    for ((n, w) in weighted) { if (r < w) return n; r -= w }
    return fresh.last()
}
