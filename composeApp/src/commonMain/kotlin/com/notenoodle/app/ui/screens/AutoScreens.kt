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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import com.notenoodle.app.model.KeyChange
import com.notenoodle.app.model.RandomKeys
import com.notenoodle.app.model.LabelMode
import com.notenoodle.app.model.MIDDLE_C
import com.notenoodle.app.model.ScaleKind
import com.notenoodle.app.model.dayLabel
import com.notenoodle.app.platform.ReminderAlarms
import com.notenoodle.app.platform.SessionControls
import com.notenoodle.app.platform.keepScreenOn
import com.notenoodle.app.platform.localDay
import com.notenoodle.app.ui.components.ResultLayout
import com.notenoodle.app.ui.components.BackIcon
import com.notenoodle.app.ui.components.BookIcon
import com.notenoodle.app.ui.components.Card
import com.notenoodle.app.ui.components.CloseIcon
import com.notenoodle.app.ui.components.Dropdown
import com.notenoodle.app.ui.components.ProgressBar
import com.notenoodle.app.ui.components.Tag
import com.notenoodle.app.ui.components.Pill
import com.notenoodle.app.ui.components.PillButton
import com.notenoodle.app.ui.components.PinnedBack
import com.notenoodle.app.ui.components.PlayIcon
import com.notenoodle.app.ui.components.PrimaryButton
import com.notenoodle.app.ui.components.Reveal
import com.notenoodle.app.ui.components.RoundIconButton
import com.notenoodle.app.ui.components.SectionHeading
import com.notenoodle.app.ui.components.Segmented
import com.notenoodle.app.ui.components.Staff
import com.notenoodle.app.ui.components.StaffNote
import com.notenoodle.app.ui.components.Swap
import com.notenoodle.app.ui.components.SwitchRow
import com.notenoodle.app.ui.components.TutorialPopup
import com.notenoodle.app.ui.components.bounceIn
import com.notenoodle.app.ui.components.dim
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
import kotlin.random.Random
import kotlin.time.TimeSource
import kotlinx.coroutines.delay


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
                "Don't worry if some of these options don't mean much yet. The defaults work well, and they pick up right where the first lesson level, C major, leaves off. Change anything you like: nothing here can break.",
            ),
            Brand.Mint,
        ) { fg -> PlayIcon(fg, 30.dp) }
    }
}

/** A small bell for the reminder question. */
@Composable
fun BellIcon(color: Color, size: Dp) {
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val body = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.22f, h * 0.72f)
            cubicTo(w * 0.28f, h * 0.62f, w * 0.26f, h * 0.5f, w * 0.28f, h * 0.42f)
            cubicTo(w * 0.31f, h * 0.24f, w * 0.42f, h * 0.16f, w * 0.5f, h * 0.16f)
            cubicTo(w * 0.58f, h * 0.16f, w * 0.69f, h * 0.24f, w * 0.72f, h * 0.42f)
            cubicTo(w * 0.74f, h * 0.5f, w * 0.72f, h * 0.62f, w * 0.78f, h * 0.72f)
            close()
        }
        drawPath(body, color)
        drawCircle(color, w * 0.08f, androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.8f))
        drawCircle(color, w * 0.05f, androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.12f))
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
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight * 1.15f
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

            // Sideways (a tablet) the sections sit in two columns across the whole width: Today and the key
            // on the left, the scale, the options and the history on the right.
            val scaleAndOptions: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    Section("Scale", 2) {
                        Card {
                            Dropdown(ScaleKind.entries, cfg.scale, { it.label }, { v -> state.updateAuto { it.copy(scale = v) } }, title = "Scale")
                        }
                    }

                    Section("Options", 3) {
                        Card {
                            SwitchRow(
                                "Advanced options", state.autoAdvanced, { state.showAutoAdvanced(!state.autoAdvanced) },
                                if (state.autoAdvanced) "Sound, session length, how each note plays and the voice."
                                else "Off: a ${cfg.timeLabel.lowercase()} session with your current sound and voice. Turn on to change them.",
                            )
                        }
                    }
                }
            }
            val leftSections: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    Section("Today", 1) { PracticeTracker(state) }

                    Section("Key", 1) {
                        Card(gap = 8.dp) {
                            // -1 stands for "Random key" in the list, after the twelve keys.
                            Dropdown(
                                KEY_NAMES.indices.toList() + RANDOM_KEY, if (cfg.randomKey) RANDOM_KEY else cfg.key,
                                { k -> if (k == RANDOM_KEY) "Random key" else KEY_NAMES[k] },
                                { k -> state.updateAuto { if (k == RANDOM_KEY) it.copy(randomKey = true) else it.copy(key = k, randomKey = false) } },
                                title = "Key",
                                detail = { k -> if (k == RANDOM_KEY) "A new key as you go" else null },
                            )
                            Reveal(cfg.randomKey) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Pick keys from", style = Type.label())
                                        Dropdown(RandomKeys.entries, cfg.keyPool, { it.label }, { v -> state.updateAuto { it.copy(keyPool = v) } }, title = "Pick keys from", detail = ::poolDetail)
                                        Swap(cfg.keyPool) { pool -> Text(poolDetail(pool), style = Type.caption(), color = c.muted) }
                                    }
                                    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Change the key", style = Type.label())
                                        Segmented(KeyChange.entries, cfg.keyChange, { it.label }, { v -> state.updateAuto { it.copy(keyChange = v) } })
                                        Swap(cfg.keyChange) { change ->
                                            Text(
                                                if (change == KeyChange.EACH_NOTE) "Every note has its own key. The key note always plays first so you can hear it."
                                                else "The voice says the new key and the scale plays before each set of 4 notes.",
                                                style = Type.caption(), color = c.muted,
                                            )
                                        }
                                    }
                                    Reveal(cfg.keyChange == KeyChange.EACH_NOTE) {
                                        SwitchRow(
                                            "Say each new key", cfg.announceKey, { state.updateAuto { it.copy(announceKey = !it.announceKey) } },
                                            "The voice names the key before every note (\"D major\"), so you can follow along without looking at the screen.",
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!wide) scaleAndOptions()
                }
            }
            val rightSections: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    if (wide) scaleAndOptions()
                    Reveal(state.autoAdvanced) {
                    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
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
                            Swap(cfg.randomEachNote) { eachNote ->
                                if (eachNote) {
                                    Text("The key note always plays first while the key changes every note.", style = Type.caption(), color = c.muted)
                                } else {
                                    val keyWord = if (cfg.randomKey) "the key note" else KEY_NAMES[cfg.key]
                                    SwitchRow("Play the key note first", cfg.keyNoteFirst, { state.updateAuto { it.copy(keyNoteFirst = !it.keyNoteFirst) } }, "Hear $keyWord, then the note by itself, then both together, like a lesson question")
                                }
                            }
                            SwitchRow(
                                "Random octave", cfg.randomOctave, { state.updateAuto { it.copy(randomOctave = !it.randomOctave) } },
                                "The key note always plays in the middle of the piano, but the note you name can jump an octave up or down. " +
                                    "It is still the same note: a high E is still E. This trains you to hear a note's place in the key, not just how far it is from the key note.",
                            )
                            Reveal(cfg.randomOctave) {
                                SwitchRow(
                                    "Use the whole piano", cfg.wholePiano, { state.updateAuto { it.copy(wholePiano = !it.wholePiano) } },
                                    "Off: the note stays within one octave of the middle. On: it can land anywhere from the very bottom of the piano to the very top. " +
                                        "The lowest and highest notes are much harder to name, so leave this off unless you want the challenge.",
                                )
                            }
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
                            Reveal(voiceMissing) {
                                Text("The voice could not be started on this phone, so answers will only show on the screen.", style = Type.caption(), color = c.muted)
                            }
                        }
                    }

                    }
                    }

                    // Every scored session in the key and scale picked above, newest first.
                    val history by remember(cfg.historyKey, cfg.scale) { androidx.compose.runtime.derivedStateOf { state.autoHistory(cfg.historyKey, cfg.scale) } }
                    val historyName = if (cfg.randomKey) "${cfg.menuTitle} (${cfg.keyPool.label.lowercase()})" else cfg.title
                    Section("Your history in $historyName", 7) {
                        Card(gap = 10.dp) {
                            if (history.isEmpty()) {
                                Text("No sessions in $historyName yet. The stars you give yourself after each one are saved here.", style = Type.body(14, 20), color = c.muted)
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
            }
            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.Top) {
                    Box(Modifier.weight(1f)) { leftSections() }
                    Box(Modifier.weight(1f)) { rightSections() }
                }
            } else {
                leftSections()
                rightSections()
            }
        }
        PinnedBack(scroll, Brand.Mint, "Back to home", title = "Auto mode") { state.pop() }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(c.canvas).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp)) {
            PrimaryButton("Start · ${cfg.menuTitle} · ${cfg.timeLabel.lowercase()}", Modifier.fillMaxWidth(), 56.dp) { state.push(Screen.AutoRun) }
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
                "Key and scale decide which notes can come up. Random key picks the key for you from all keys, the naturals only, or the sharps and flats only, and changes it every note or every 4 notes. With a new key every note, Say each new key has the voice name it first. Sound picks the instrument. " +
                    "Time runs from 2 minutes to 1 hour, or Infinite to keep going until you stop it. " +
                    "Times each note plays gives you longer to think. " +
                    "Random octave is off unless you turn it on. The key note still plays in the middle of the piano, but each note you name is played in one of three octaves: the middle one, the one above or the one below. " +
                    "Use the whole piano lets it go further, anywhere across all 88 keys, for an extra challenge. " +
                    "The answer does not change with the octave (a high E and a low E are both E, or both three in the key of C), so you learn to recognise the note itself instead of judging how far it is from the key note. " +
                    "Turn Play the key note first off to hear each note on its own, with nothing to measure it against.")
            AboutCard(5, "The voice",
                "It can say numbers (one, flat three), note names (E flat) or solfège (Do, Me). " +
                    "It uses your phone's own speech voice. The answer always shows on the screen as well.")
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

/** One note in this many is the key note again, at the same pitch. */
private const val UNISON_ODDS = 50

/**
 * Today's Auto mode time against the daily goal, and the last seven days as little bars.
 * The goal and reminders themselves live in Settings.
 */
@Composable
private fun PracticeTracker(state: AppState) {
    val c = colors
    val goal = state.reminders.goal
    val today = remember { localDay() }
    val week = (6 downTo 0).map { back -> today - back to state.practiceSeconds(today - back) / 60 }
    val mins = week.last().second
    val met = goal > 0 && mins >= goal
    Card(gap = 12.dp) {
        // the day streak counts any practice: Auto mode, a lesson or a melody
        val streak = state.streak(); val best = state.longestStreak()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            com.notenoodle.app.ui.components.FlameIcon(24.dp, lit = streak > 0)
            Text(
                when (streak) { 0 -> "No streak yet"; 1 -> "1-day streak"; else -> "$streak-day streak" },
                style = Type.strong(), color = c.head, modifier = Modifier.weight(1f),
            )
            Text(if (best <= 0) "Practice today to start one" else "Longest: ${if (best == 1) "1 day" else "$best days"}", style = Type.caption(), color = c.muted)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                when {
                    goal == 0 -> if (mins == 1) "1 minute today" else "$mins minutes today"
                    else -> "$mins of $goal minutes today"
                },
                style = Type.strong(), color = c.head, modifier = Modifier.weight(1f),
            )
            Reveal(met, horizontal = true) { Tag("Goal met!", Brand.Mint) }
        }
        if (goal > 0) {
            val fill by androidx.compose.animation.core.animateFloatAsState(
                (mins / goal.toFloat()).coerceIn(0f, 1f), androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 120f), label = "goal",
            )
            ProgressBar(fill, 12.dp, if (met) Brand.Mint else Brand.Sunshine)
        }
        val top = maxOf(goal, week.maxOf { it.second }, 1)
        Row(Modifier.fillMaxWidth().height(64.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            week.forEach { (day, m) ->
                val isToday = day == today
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = "${dayLabel(day, today)}: $m minutes" }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val h by androidx.compose.animation.core.animateFloatAsState((m / top.toFloat()).coerceIn(0f, 1f), androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 140f), label = "day")
                    val reached = goal > 0 && m >= goal
                    Box(Modifier.fillMaxWidth().height(40.dp), contentAlignment = Alignment.BottomCenter) {
                        Box(
                            Modifier.fillMaxWidth().height((40 * h).dp.coerceAtLeast(4.dp)).clip(Pill)
                                .background(if (m == 0) c.track else if (reached) Brand.Mint else Brand.Sunshine),
                        )
                    }
                    Text(WEEKDAY_LETTERS[(day + 3).mod(7).toInt()], style = Type.caption(), color = if (isToday) c.head else c.muted)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (goal == 0) "Set a daily goal and reminders in Settings." else "Change your goal and reminders in Settings.",
                style = Type.caption(), color = c.muted, modifier = Modifier.weight(1f),
            )
            PillButton("Settings", height = 36.dp, background = c.track, textStyle = Type.label(), horizontalPadding = 14.dp) { state.push(Screen.Settings) }
        }
    }
}

private const val RANDOM_KEY = -1

private fun poolDetail(pool: RandomKeys): String = when (pool) {
    RandomKeys.ALL -> "Any of the 12 keys."
    RandomKeys.NATURALS -> "C, D, E, F, G, A and B: no sharps or flats."
    RandomKeys.ACCIDENTALS -> "D♭, E♭, F♯, A♭ and B♭."
}

/** Monday first; day 0 (1 Jan 1970) was a Thursday. */
private val WEEKDAY_LETTERS = listOf("M", "T", "W", "T", "F", "S", "S")

/** Auto mode time is saved every this many seconds while a session plays. */
private const val LOG_EVERY_S = 10

/** The lowest and highest keys of an 88-key piano, A0 and C8, for Random octave on the whole piano. */
private const val PIANO_LOWEST = 21
private const val PIANO_HIGHEST = 108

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
    // The key being played now: the menu's key, or a random one that changes as the session goes.
    var keyCfg by remember { mutableStateOf(if (cfg.randomKey) cfg.copy(key = cfg.nextRandomKey(null)) else cfg) }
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
        SessionControls.hide()
        if (count == 0) state.pop() else state.replace(Screen.AutoScore(count, (elapsedMs / 1000).toInt()))
    }

    // Played time (not paused time) counts toward today's Auto mode goal, saved as it goes.
    var unloggedMs by remember { mutableLongStateOf(0L) }
    fun logTime(all: Boolean) {
        val secs = (unloggedMs / 1000).toInt()
        if (secs <= 0 || (!all && secs < LOG_EVERY_S)) return
        state.addPracticeTime(secs)
        unloggedMs -= secs * 1000L
    }

    DisposableEffect(Unit) {
        keepScreenOn(true)
        onDispose {
            keepScreenOn(false); voice.stop(); SessionControls.hide()
            logTime(all = true)
            ReminderAlarms.reschedule()   // today's goal may be met now, so no more nudges
        }
    }

    // The same Pause and End in the notification shade and on the lock screen.
    LaunchedEffect(paused, count, keyCfg.key) {
        if (finished) return@LaunchedEffect
        val notes = if (count == 1) "1 note so far" else "$count notes so far"
        SessionControls.show(
            "Auto mode · ${keyCfg.title.replaceFirstChar { it.uppercase() }}",
            if (paused) "Paused · $notes" else notes,
            paused, onPauseToggle = { paused = !paused }, onEnd = { end() },
        )
    }

    // The session clock: only runs while not paused.
    LaunchedEffect(Unit) {
        var mark = TimeSource.Monotonic.markNow()
        while (true) {
            delay(200)
            val now = TimeSource.Monotonic.markNow()
            if (!paused && !finished) {
                val step = (now - mark).inWholeMilliseconds
                elapsedMs += step
                unloggedMs += step
                logTime(all = false)
            }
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
        val low = if (cfg.randomKey) MIDDLE_C else keyCfg.root
        val high = (if (cfg.randomKey) MIDDLE_C + 23 else keyCfg.root + 12) + if (cfg.randomOctave) 12 else 0
        val range = when {
            cfg.randomOctave && cfg.wholePiano -> PIANO_LOWEST..PIANO_HIGHEST
            cfg.randomOctave -> (low - 12)..high
            else -> low..high
        }
        player.awaitLoaded(cfg.instrument, range, if (cfg.wholePiano) 5000 else 2500)
        hold(500)

        /** Says the key and scale and plays the scale once, so the ear knows the key. */
        suspend fun introduceKey() {
            stage = AutoStage.KEY
            voice.say(keyCfg.spokenTitle, state.settings.volumeFraction); hold(300)
            for (m in keyCfg.notes()) { player.noteLit(cfg.instrument, m, 420); hold(480) }
            hold(1500)
        }
        if (!cfg.randomEachNote) introduceKey()

        val recent = ArrayDeque<Int>()
        var notesInKey = 0
        while (limitMs <= 0 || elapsedMs < limitMs) {
            if (cfg.randomKey && count > 0 && notesInKey >= cfg.keyChange.notes) {
                keyCfg = cfg.copy(key = cfg.nextRandomKey(keyCfg.key))
                notesInKey = 0
                if (!cfg.randomEachNote) introduceKey()
            }
            notesInKey++
            if (cfg.randomEachNote && cfg.announceKey && voice.available) {
                voice.say(keyCfg.spokenTitle, state.settings.volumeFraction); hold(300)
            }
            // The key note itself (the very same pitch, played twice) only comes up about one time in fifty.
            val root = keyCfg.root
            val unison = Random.nextInt(UNISON_ODDS) == 0
            val picked = if (unison) root else pickAutoNote(keyCfg.notes().filter { it != root }, recent)
            recent.addLast(picked); if (recent.size > 2) recent.removeFirst()
            val m = when {
                unison || !cfg.randomOctave -> picked
                cfg.wholePiano -> (PIANO_LOWEST..PIANO_HIGHEST).filter { it.mod(12) == picked.mod(12) && it != root }.random()
                else -> listOf(-12, 0, 12).map { picked + it }.filter { it != root }.random()
            }
            current = m; stage = AutoStage.LISTEN; playIndex = 0; part = AutoPart.NOTE
            repeat(cfg.plays) { i ->
                playIndex = i + 1
                if (i > 0) hold(700)                                    // a breath between repeats
                if (cfg.playsKeyNote) {
                    // like a lesson question: the key note, the note by itself, then both together,
                    // each faded out before the next so they stay three separate sounds
                    part = AutoPart.KEY_NOTE
                    player.hush(); player.noteLit(cfg.instrument, keyCfg.root, 900); hold(gap + 500)
                    part = AutoPart.NOTE
                    player.hush(); player.noteLit(cfg.instrument, m, 900); hold(gap + 500)
                    part = AutoPart.TOGETHER
                    player.hush(); player.noteLit(cfg.instrument, keyCfg.root, 1300); player.noteLit(cfg.instrument, m, 1300); hold(gap + 900)
                } else {
                    part = AutoPart.NOTE
                    player.noteLit(cfg.instrument, m, 900); hold(gap + 900)
                }
            }
            hold(1500)                                              // thinking time before the answer
            stage = AutoStage.ANSWER
            count++
            if (voice.available) voice.say(keyCfg.spoken(m, state.settings.labelMode), state.settings.volumeFraction) else hold(1000)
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
    val discColor by animateColorAsState(if (answer) solidFor((note!! - keyCfg.root).mod(12)) else c.surface, tween(450), label = "disc")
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
                Text(keyCfg.title.replaceFirstChar { it.uppercase() }, style = Type.heading(), color = c.head, maxLines = 1)
                Text("${cfg.instrument.label} · ${if (count == 1) "1 note" else "$count notes"} so far", style = Type.caption(), color = c.muted)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(remember(cfg.infinite, limitMs) { androidx.compose.runtime.derivedStateOf { if (cfg.infinite) clock(elapsedMs) else clock(limitMs - elapsedMs + 999) } }.value, style = Type.heading(), color = c.head)
                Text(if (cfg.infinite) "Infinite" else "left", style = Type.caption(), color = c.muted)
            }
        }

        // How far today's practice is from the daily goal, counting this session as it plays.
        val goalSecs = state.reminders.goal * 60
        if (goalSecs > 0) {
            val today = remember { localDay() }
            val doneSecs = state.practiceSeconds(today) + (unloggedMs / 1000).toInt()
            GoalStrip(doneSecs, goalSecs, Modifier.bounceIn(1))
        }

        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        // the disc grows into the free height (the line, the notation and the dots keep their room under it)
        // sideways, the disc sits on the left as big as the height allows and the words on the right
        val sidewaysRun = maxWidth > maxHeight * 1.3f
        val under = if (sidewaysRun) 0.dp else if (state.settings.showStaff) 250.dp else 140.dp
        val disc = if (sidewaysRun) minOf(maxHeight * 0.92f, maxWidth * 0.42f, 440.dp).coerceAtLeast(160.dp)
            else (maxHeight - under).coerceIn(160.dp, minOf(maxWidth * 0.8f, 400.dp))
        val big = (72 * disc.value / 220f).toInt()
        val discPart: @Composable () -> Unit = {
            Box(
                Modifier.size(disc).graphicsLayer { val s = 1f + 0.06f * pulse + 0.05f * pop; scaleX = s; scaleY = s }.clip(CircleShape).background(discColor),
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
                            Text(keyCfg.label(f.midi, state.settings.labelMode), style = Type.display(big, big + 8), color = onSolid(f.midi - keyCfg.root))
                            if (state.settings.labelMode != LabelMode.NOTES) Text(keyCfg.noteName(f.midi), style = Type.strong(), color = onSolid(f.midi - keyCfg.root))
                        }
                        DiscFace.Key -> Text(KEY_NAMES[keyCfg.key], style = Type.display(big, big + 8), color = c.head)
                        DiscFace.Question -> Text("?", style = Type.display(big * 4 / 3, big * 4 / 3 + 4), color = c.muted)
                    }
                }
            }
        }
        val infoPart: @Composable () -> Unit = {
            val line = when {
                paused -> "Paused"
                stage == AutoStage.KEY -> "Listen to the scale: this is the key"
                answer -> "Did you get it?"
                part == AutoPart.KEY_NOTE -> if (cfg.randomKey) "The key note: ${KEY_NAMES[keyCfg.key]}" else "The key note"
                part == AutoPart.TOGETHER -> "Both together"
                else -> "Say it to yourself"
            }
            Text(line, style = Type.title(24, 30), color = c.head, textAlign = TextAlign.Center)
            // The notes as written music: the key note from the start, the note to name once the answer is given.
            var written by remember { mutableStateOf<List<StaffNote>>(emptyList()) }
            if (note != null && stage != AutoStage.KEY) {
                val notes = listOf(
                    StaffNote(keyCfg.root, keyCfg.noteName(keyCfg.root), solidFor(0)),
                    StaffNote(note, keyCfg.noteName(note), solidFor(note - keyCfg.root), hidden = !answer),
                )
                if (notes != written) written = notes
            }
            Reveal(stage != AutoStage.KEY && note != null && state.settings.showStaff) { Staff(written, Modifier.widthIn(max = 300.dp), height = 88.dp) }
            // One dot per play of this note, filling as they go.
            Row(Modifier.height(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Reveal(stage != AutoStage.KEY, horizontal = true) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(cfg.plays) { i ->
                            val dot by animateColorAsState(if (i < playIndex) c.grape else c.dot, tween(200), label = "dot")
                            val pop by androidx.compose.animation.core.animateFloatAsState(if (i < playIndex) 1f else 0.8f, androidx.compose.animation.core.spring(dampingRatio = 0.45f, stiffness = 500f), label = "dotPop")
                            Box(Modifier.size(12.dp).graphicsLayer { scaleX = pop; scaleY = pop }.clip(CircleShape).background(dot))
                        }
                    }
                }
            }
        }
        if (sidewaysRun) Row(Modifier.fillMaxSize().bounceIn(1), horizontalArrangement = Arrangement.spacedBy(48.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            discPart()
            Column(Modifier.weight(1f, fill = false), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) { infoPart() }
        } else Column(Modifier.fillMaxSize().bounceIn(1), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)) {
            discPart(); infoPart()
        }
        }

        Row(Modifier.bounceIn(2), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Wide enough for the play icon and "Resume" on a narrow phone; the padding tightens to help.
            PillButton(if (paused) "Resume" else "Pause", Modifier.weight(3f), 56.dp, leading = if (paused) ({ PlayIcon(c.ink, 16.dp) }) else null, horizontalPadding = 10.dp) { paused = !paused }
            PrimaryButton(if (count == 0) "End" else "End and score", Modifier.weight(4f), 56.dp, ) { end() }
        }
    }
}

/** A slim bar under a session's header: the time left to today's goal, or that it's been met. */
@Composable
fun GoalStrip(doneSecs: Int, goalSecs: Int, modifier: Modifier = Modifier) {
    val c = colors
    val met = doneSecs >= goalSecs
    val fill by animateFloatAsState((doneSecs.toFloat() / goalSecs).coerceIn(0f, 1f), tween(400), label = "goal")
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (met) "Today's goal is met" else "${clock((goalSecs - doneSecs) * 1000L)} to today's goal",
                style = Type.label(), color = c.head, modifier = Modifier.weight(1f),
            )
            Text(if (met) "${doneSecs / 60} min today" else "${doneSecs / 60} of ${goalSecs / 60} min", style = Type.caption(), color = c.muted)
        }
        ProgressBar(fill, 8.dp, if (met) Brand.Mint else Brand.Sunshine, track = c.surface)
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

    // Fills the screen at any size: the parts spread from top to bottom (and it scrolls on a short one)
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
    val sideways = maxWidth > maxHeight * 1.15f
    val disc = if (sideways) (maxHeight * 0.34f).coerceIn(150.dp, 260.dp) else (maxHeight * 0.22f).coerceIn(150.dp, 220.dp)
    // the stars grow with their card (half the width sideways), big and round, never squeezed
    val cardW = if (sideways) (maxWidth - 76.dp) / 2 else maxWidth - 40.dp
    val starBox = ((minOf(cardW, 560.dp) - 60.dp) / 5 - 4.dp).coerceIn(48.dp, 88.dp)
    ResultLayout(
        close = {
        Row(Modifier.fillMaxWidth().bounceIn(0), horizontalArrangement = Arrangement.End) {
            RoundIconButton(Brand.Mint, "Close without scoring", onClick = { state.popTo(Screen.Auto) }) { CloseIcon() }
        }
        },
        header = {
        Column(Modifier.fillMaxWidth().bounceIn(1, distance = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(disc).clip(CircleShape).background(Brand.Sunshine), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$total", style = Type.title(if (total >= 100) 36 else 44, 48), color = Brand.InkOnColor)
                    Text(if (total == 1) "note" else "notes", style = Type.label(), color = Brand.InkOnColor)
                }
            }
            Text("How did it go?", style = Type.title(), color = c.head, textAlign = TextAlign.Center)
            Text(
                "${clock(seconds * 1000L)} in ${cfg.menuTitle}. How often did you call the note before the voice did?",
                style = Type.body(15, 22), color = c.muted, textAlign = TextAlign.Center,
            )
        }

        },
        middle = {
        Card(Modifier.bounceIn(2), gap = 12.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
                (1..AutoEntry.MAX_STARS).forEach { n ->
                    val on = n <= stars
                    val grow by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.4f, stiffness = 300f), label = "star")
                    Box(
                        Modifier.size(starBox).juicy(Brand.Sunshine, squish = 0.85f).clip(CircleShape)
                            .clickable(role = Role.RadioButton) { stars = n }
                            .semantics { contentDescription = if (n == 1) "1 star" else "$n stars" },
                        contentAlignment = Alignment.Center,
                    ) {
                        StarIcon(if (on) Brand.Sunshine else c.track, starBox * 0.8f, Modifier.graphicsLayer { val s = 0.86f + 0.14f * grow; scaleX = s; scaleY = s })
                    }
                }
            }
            Text(STAR_WORDS[stars], style = Type.strong(), color = if (stars == 0) c.muted else c.ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }

        },
        buttons = {
        Column(Modifier.bounceIn(3), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.dim(stars > 0, 0.45f)) {
                PrimaryButton("Save my stars", Modifier.fillMaxWidth(), 56.dp, enabled = stars > 0) { save(); state.popTo(Screen.Auto) }
            }
            PillButton(if (stars == 0) "Go again without scoring" else "Save and go again", Modifier.fillMaxWidth(), 56.dp) { if (stars > 0) save(); state.replace(Screen.AutoRun) }
        }
        },
    )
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
    var r = Random.nextInt(weighted.sumOf { it.second })
    for ((n, w) in weighted) { if (r < w) return n; r -= w }
    return fresh.last()
}
