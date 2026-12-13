package com.notenoodle.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.notenoodle.app.AppState
import com.notenoodle.app.Screen
import com.notenoodle.app.audio.PlayPhase
import com.notenoodle.app.model.ACCIDENTAL_SEMIS
import com.notenoodle.app.model.DeckBuilder
import com.notenoodle.app.model.INTERVAL_PHRASE
import com.notenoodle.app.model.LessonKey
import com.notenoodle.app.model.LessonSession
import com.notenoodle.app.model.Lessons
import com.notenoodle.app.model.MIDDLE_C
import com.notenoodle.app.model.SCALE_NOTE_NAMES
import com.notenoodle.app.model.SEMIS
import com.notenoodle.app.model.blackAfterIndex
import com.notenoodle.app.model.octaveName
import com.notenoodle.app.model.semiLabel
import com.notenoodle.app.model.semiNote
import com.notenoodle.app.ui.components.Badge
import com.notenoodle.app.ui.components.BlackKey
import com.notenoodle.app.ui.components.Card
import com.notenoodle.app.ui.components.CheatSheet
import com.notenoodle.app.ui.components.BookIcon
import com.notenoodle.app.ui.components.CheatSheetButton
import com.notenoodle.app.ui.components.CloseIcon
import com.notenoodle.app.ui.components.Keyboard
import com.notenoodle.app.ui.components.PairCircles
import com.notenoodle.app.ui.components.PlayIcon
import com.notenoodle.app.ui.components.PrimaryButton
import com.notenoodle.app.ui.components.ProgressBar
import com.notenoodle.app.ui.components.RoundIconButton
import com.notenoodle.app.ui.components.SpareRoom
import com.notenoodle.app.ui.components.Staff
import com.notenoodle.app.ui.components.StaffNote
import com.notenoodle.app.ui.components.Swap
import com.notenoodle.app.ui.components.Tag
import com.notenoodle.app.ui.components.WhiteKey
import com.notenoodle.app.ui.components.KeyAction
import androidx.compose.ui.input.key.Key
import com.notenoodle.app.ui.components.bounceIn
import com.notenoodle.app.ui.components.dim
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors
import com.notenoodle.app.ui.theme.onSolid
import com.notenoodle.app.ui.theme.solidFor
import com.notenoodle.app.platform.ReminderAlarms
import com.notenoodle.app.platform.localDay
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrainingScreen(state: AppState, key: LessonKey) {
    val c = colors
    val lesson = Lessons.get(key)
    val cat = lesson.category
    val settings = state.settings
    val player = state.player

    // After "See results" this screen lingers for the fade-out; it must not deal a new deck then.
    var finished by remember(key) { mutableStateOf(false) }
    if (finished) return

    // Resume the saved session for this lesson, or deal a fresh deck.
    val session = state.progress.session(key) ?: remember(key) {
        LessonSession(key, DeckBuilder.build(lesson.semis, lesson.mode, settings.questionsPerLesson, settings.instrument), emptyList())
            .also { s -> state.updateProgress { it.withSession(s) } }
    }
    val qIndex = session.answered.coerceAtMost(session.total - 1)
    val question = session.deck[qIndex]
    LaunchedEffect(session.key) { player.preloadForLesson(session.deck.flatMap { listOf(it.instrument, it.instrument2) } + settings.instrument) }
    var picked by remember(key, qIndex) { mutableStateOf<Int?>(null) }
    var sheet by remember { mutableStateOf(false) }
    val answered = picked != null
    val correct = picked == question.semis
    val labelMode = settings.labelMode
    val names = settings.showNames
    val octNum = 4 + question.octave / 12

    val mode = lesson.mode
    // The deck remembers an instrument from when it was dealt; outside the Instruments lessons the
    // one picked on the Piano screen always wins, so switching sounds applies to a resumed lesson too.
    val instC = if (mode.instruments) question.instrument else settings.instrument
    val instOther = if (mode.instruments) question.instrument2 else settings.instrument
    // Practice time for the daily goal: counted while the lesson is open, but only up to two minutes
    // after the last tap, so a lesson left open on the table doesn't keep counting.
    var unloggedMs by remember { mutableLongStateOf(0L) }
    var lastTouch by remember { mutableStateOf(TimeSource.Monotonic.markNow()) }
    LaunchedEffect(picked, qIndex) { lastTouch = TimeSource.Monotonic.markNow() }
    fun logTime(all: Boolean) {
        val secs = (unloggedMs / 1000).toInt()
        if (secs <= 0 || (!all && secs < LOG_EVERY_S)) return
        state.addPracticeTime(secs)
        unloggedMs -= secs * 1000L
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            if (lastTouch.elapsedNow() < IDLE_LIMIT) unloggedMs += 1000
            logTime(all = false)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            logTime(all = true)
            ReminderAlarms.reschedule()   // today's goal may be met now, so no more reminders today
        }
    }

    fun play(times: Int = 1) {
        lastTouch = TimeSource.Monotonic.markNow()
        player.playPair(question.semis, mode.reverse, question.octave, instC, times = times, instrument2 = instOther)
    }

    LaunchedEffect(qIndex, settings.instrument) {
        player.preload(instC); if (instOther != instC) player.preload(instOther)
    }
    LaunchedEffect(qIndex) {
        if (settings.autoPlayNext) { delay(300); play(times = settings.autoRepeats) }
    }

    fun finish(s: LessonSession) {
        finished = true
        player.hush()
        state.updateProgress { it.withResult(key, s.score, s.total) }
        state.replace(Screen.Complete(s))
    }

    // On a computer keyboard: Space plays the notes again, Enter (or Space once answered) moves on.
    val moveOn: () -> Unit = {
        val pi = picked
        if (pi != null) {
            val updated = session.copy(picks = session.picks + pi)
            if (updated.finished) finish(updated) else state.updateProgress { it.withSession(updated) }
        }
    }
    KeyAction(Key.Spacebar, enabled = !sheet) { if (answered) moveOn() else if (!player.playing) play() }
    KeyAction(Key.Enter, enabled = answered && !sheet, action = moveOn)

    BoxWithConstraints(Modifier.fillMaxSize()) {
    val tight = maxHeight < 760.dp
    val boxW = maxWidth
    val boxH = maxHeight
    val sidewaysBox = maxWidth > maxHeight * 1.15f
    val goalSecs = state.reminders.goal * 60
    // The whole question fits on one screen: everything but the keys is measured, and the keys take
    // what is left (within reason; on a very short screen it scrolls). The space under the keys is
    // kept for the answer card from the start, so nothing jumps when you answer.
    val density = androidx.compose.ui.platform.LocalDensity.current
    var restPx by remember { mutableIntStateOf(0) }
    var cardPx by remember { mutableIntStateOf(0) }
    val rest = if (restPx > 0) with(density) { restPx.toDp() } else 560.dp
    // a phone's keys stop at 230dp; an upright tablet's keep about a phone's shape, so they fill the screen
    val keyH = (maxHeight - rest).coerceIn(120.dp, maxOf(230.dp, maxWidth * 0.55f))
    val slotMin = maxOf(150.dp, with(density) { cardPx.toDp() })
    // The parts of the question, laid out in one column on a phone and side by side on a sideways tablet.
    val headerPart: @Composable () -> Unit = {
        Row(Modifier.bounceIn(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RoundIconButton(Brand.Coral, "Quit lesson", onClick = { state.popTo(Screen.Lessons) }) { CloseIcon() }
            val done = qIndex + (if (answered) 1 else 0)
            ProgressBar(done / session.total.toFloat(), height = 14.dp, track = c.surface, modifier = Modifier.weight(1f))
            Text("${qIndex + 1}/${session.total}", style = Type.label())
            // the lesson's tutorial again; when it ends you are back where you were (an answer
            // already given is kept, as if you had pressed Continue)
            RoundIconButton(c.surface, "Replay the tutorial", 44.dp, onClick = {
                player.stop()
                val pi = picked
                if (answered && pi != null) {
                    val updated = session.copy(picks = session.picks + pi)
                    if (!updated.finished) state.updateProgress { it.withSession(updated) }
                }
                state.replace(Screen.Intro(key, firstTime = false))
            }) { BookIcon(c.ink, 20.dp) }
            CheatSheetButton { player.stop(); sheet = true }
        }
        // the same goal bar as Auto mode: lessons and Auto mode both count toward the daily goal
        if (goalSecs > 0) TrainingGoal(state, goalSecs) { unloggedMs }
    }
    val titlePart: @Composable () -> Unit = {
        key(qIndex) { Column(Modifier.bounceIn(1), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${cat.title} · Lesson ${lesson.num} · ${Lessons.shortTitle(lesson)}", style = Type.caption(), color = c.muted)
            Text(if (mode.reverse) "Which note came before C?" else "Which note came second?", style = Type.title(if (tight) 24 else 28, if (tight) 30 else 34), color = c.head)
            if (mode.any) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 2.dp)) {
                    if (mode.reverse) Tag("Reverse", Brand.Sky)
                    if (mode.octaves) Tag(octaveName(question.octave, instC, capital = true), Brand.Mint)
                    if (mode.instruments) Tag("${instC.label} → ${instOther.label}", Brand.Lilac)
                }
            }
        } }
    }
    // [big]: sideways, the card stretches to fill its column and spreads its contents out.
    // [spare]: the card fills the height it is given and reports what is left over (see SpareRoom)
    val cardPart: @Composable (Modifier, Boolean, ((Int) -> Unit)?) -> Unit = { mod, big, spare ->
        val known = NoteDisc(if (names) semiLabel(0, labelMode) else "C", "C", solidFor(0), Brand.InkOnColor, dashed = false)
        val unknown = if (answered) NoteDisc(if (names) semiLabel(question.semis, labelMode) else "", semiNote(question.semis), solidFor(question.semis), onSolid(question.semis), dashed = false)
        else NoteDisc("?", "unknown", c.track, c.ink, dashed = true)
        val phase = player.phase
        key(qIndex) { Column(
            mod.bounceIn(2).fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp)).background(c.surface).padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
            // stretched (sideways), the notes sit at the top and the notation at the bottom
            verticalArrangement = Arrangement.Top,
        ) {
          val circlesRow: @Composable ColumnScope.() -> Unit = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val left = if (mode.reverse) unknown else known
                val right = if (mode.reverse) known else unknown
                PairCircles(
                    leftFill = left.bg, rightFill = right.bg,
                    lens = if (phase == PlayPhase.TOGETHER || answered) c.grape else c.line,
                    leftText = left.text, rightText = right.text, leftFg = left.fg, rightFg = right.fg,
                    ring1 = phase == PlayPhase.FIRST || phase == PlayPhase.TOGETHER,
                    ring2 = phase == PlayPhase.SECOND || phase == PlayPhase.TOGETHER,
                    leftDashed = left.dashed, rightDashed = right.dashed,
                    radius = if (sidewaysBox) 48.dp else if (big) 34.dp else 28.dp, gap = if (sidewaysBox) 64.dp else if (big) 48.dp else 40.dp,
                    modifier = Modifier.semantics { contentDescription = "First note ${left.name}, second note ${right.name}" },
                )
                Box(Modifier.weight(1f))
                // greyed out and inert while the notes are already going (the auto-plays), so playbacks never overlap
                val busy = player.playing
                Box(Modifier.dim(!busy, 0.45f)) {
                    RoundIconButton(if (busy) c.track else c.grape, "Play the notes", 64.dp, onClick = { if (!player.playing) play() }, tapSound = !busy) { PlayIcon(if (busy) c.muted else Brand.White, 26.dp) }
                }
            }
          }
          // The notes as written music: C from the start, the other note once you have answered.
          val notation: @Composable ColumnScope.() -> Unit = {
            if (settings.showStaff) {
                val base = MIDDLE_C + question.octave
                val tonic = StaffNote(base, "C", solidFor(0))
                val other = StaffNote(base + question.semis, semiNote(question.semis), solidFor(question.semis), hidden = !answered)
                Staff(if (mode.reverse) listOf(other, tonic) else listOf(tonic, other), Modifier.padding(top = 8.dp), height = 84.dp)
            }
          }
          if (spare != null) SpareRoom(spare, centerTop = true, bottom = if (settings.showStaff) notation else null, top = circlesRow)
          else if (big) {
              // stretched: the notes in the middle, the notation at the bottom
              androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)); circlesRow()
              androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)); notation()
          } else { circlesRow(); notation() }
        } }
    }
    val topPart: @Composable () -> Unit = { headerPart(); titlePart(); cardPart(Modifier, false, null) }
    val keysPart: @Composable (Modifier, androidx.compose.ui.unit.Dp, Boolean) -> Unit = { mod, h, fill ->
        Keyboard(
            modifier = mod.bounceIn(3),
            whites = SEMIS.mapIndexed { j, s ->
                val opt = s in lesson.semis
                val isTarget = answered && s == question.semis
                val isWrong = answered && s == picked && s != question.semis
                var bg = if (opt) (if (settings.coloredKeys) solidFor(s) else c.whiteKey) else c.keyOff
                if (answered && opt && !isTarget) bg = if (settings.coloredKeys) c.tint(s) else c.keyOff
                if (isWrong) bg = c.whiteKey
                WhiteKey(
                    color = bg,
                    label = if (opt && names) semiLabel(s, labelMode) else null,
                    enabled = opt && !answered,
                    badge = when { isTarget -> Badge.RIGHT; isWrong -> Badge.WRONG; else -> null },
                    description = SCALE_NOTE_NAMES[j] + (if (j == 7) octNum + 1 else octNum) + (if (opt) "" else ", not in this lesson"),
                    onPress = if (opt && !answered) ({
                        player.hush()                                   // end any auto-play rounds still going
                        player.note(instOther, MIDDLE_C + question.octave + s)
                        picked = s
                    }) else null,
                )
            },
            blacks = ACCIDENTAL_SEMIS.map { s ->
                val opt = s in lesson.semis
                val isTarget = answered && s == question.semis
                val isWrong = answered && s == picked && s != question.semis
                // An answer key takes its own colour; once answered only the right one keeps it.
                val bg = when {
                    isWrong -> c.blackPressed
                    opt && settings.coloredKeys && (!answered || isTarget) -> solidFor(s)
                    else -> c.blackKey
                }
                BlackKey(
                    afterIndex = blackAfterIndex(s)!!,
                    color = bg,
                    description = semiNote(s) + octNum + (if (opt) "" else ", not in this lesson"),
                    text = if (opt && names) semiLabel(s, labelMode) else null,
                    badge = when { isTarget -> Badge.RIGHT; isWrong -> Badge.WRONG; else -> null },
                    onPress = if (opt && !answered) ({
                        player.hush()
                        player.note(instOther, MIDDLE_C + question.octave + s)
                        picked = s
                    }) else null,
                )
            },
            height = h, fillHeight = fill,
            badgeBelowBlacks = true, // so the verdict badge is never covered
        )
    }
    // [reserve]: keep the answer card's room from the start (upright, so the keys never jump).
    val answerPart: @Composable (Boolean) -> Unit = { reserve ->
        Box(Modifier.fillMaxWidth().then(if (reserve) Modifier.heightIn(min = slotMin) else Modifier)) {
        Swap(answered) { isAnswered -> if (!isAnswered) {
            // the hint sits in a soft round bubble, the same size as the answer card it turns into
            Box(
                Modifier.fillMaxWidth().then(if (reserve) Modifier.heightIn(min = slotMin) else Modifier)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(28.dp)).background(c.surface)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (mode.reverse) "Listen, then tap the colored key that played before C." else "Listen, then tap the colored key you heard second.",
                    style = Type.body(14, 20), color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            val pi = picked ?: return@Swap   // the old card can still be fading out as the next question starts
            val ti = question.semis
            fun noteWord(s: Int) = if (s == 12) "the high C" else semiNote(s)
            fun pair(i: Int) = if (mode.reverse) "${noteWord(i)} down to C" else "C up to ${noteWord(i)}"
            val explain = if (correct) pair(ti).replaceFirstChar { it.uppercase() } + " is " + INTERVAL_PHRASE[question.semis] + "."
            else "You picked ${noteWord(pi)}. It was ${noteWord(ti)}: ${pair(ti)} is ${INTERVAL_PHRASE[question.semis]}."
            // The pick is only written to the saved session when the player moves on, so the
            // feedback card stays up until they tap Continue (or See results on the last one).
            val updated = session.copy(picks = session.picks + pi)
            Card(Modifier.bounceIn(0, distance = 20.dp).onSizeChanged { cardPx = maxOf(cardPx, it.height) }, padding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp), gap = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Tag(if (correct) "Correct" else "Not quite", if (correct) Brand.Mint else Brand.Coral)
                    Text(explain, style = Type.body(14, 20), modifier = Modifier.weight(1f))
                }
                if (updated.finished) {
                    PrimaryButton("See results", Modifier.fillMaxWidth()) { finish(updated) }
                } else {
                    PrimaryButton("Continue", Modifier.fillMaxWidth()) { state.updateProgress { it.withSession(updated) } }
                }
            }
        } }
        }
    }
    if (maxWidth > maxHeight * 1.15f) {
        // Sideways: the progress across the top; below it the question on the left (its card stretching to
        // fill the column, the answer card under it) and the keys filling the right at a piano's proportions.
        Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            headerPart()
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    titlePart()
                    cardPart(Modifier.weight(1f), true, null)
                }
                // the keys at the same proportions as everywhere else (0.6 as tall as wide), the hint or
                // answer card right under them; the card on the left stretches, so nothing is left empty
                BoxWithConstraints(Modifier.weight(1.4f).fillMaxHeight()) {
                    val kh = minOf(this.maxWidth * 0.6f, this.maxHeight - slotMin - 16.dp).coerceAtLeast(120.dp)
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
                        keysPart(Modifier.height(kh), kh, true)
                        answerPart(true)
                    }
                }
            }
        }
    } else if (boxH >= 600.dp) {
        // Upright: no scrolling, and no gap at the bottom. The keys take the free height (up to a real
        // piano's shape), and anything left over is shared between the parts.
        // the phone proportions the keys have always had: about 0.6 as tall as they are wide
        val cap = (boxW - 40.dp) * 0.6f
        var kh by remember { mutableStateOf(120.dp) }
        Column(
            Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(if (tight) 12.dp else 18.dp),
        ) {
            headerPart(); titlePart()
            // the card takes the spare height and hands it to the keys until they reach a piano's shape
            cardPart(Modifier.weight(1f), true) { px -> kh = (kh + with(density) { px.toDp() }).coerceIn(120.dp, cap) }
            keysPart(Modifier.height(kh), kh, true)
            // no space held for the answer card: the question card above gives it room when it appears
            answerPart(false)
        }
    } else {
    // a very short screen: the old compact column, which can scroll
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .onSizeChanged { restPx = it.height - with(density) { keyH.roundToPx() } }
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(if (tight) 12.dp else 18.dp),
    ) {
        topPart()
        keysPart(Modifier, keyH, false)
        answerPart(true)
    }
    }
    run {
        CheatSheet(
            visible = sheet,
            semis = lesson.semis, player = player, instrument = instC, reverse = mode.reverse,
            subtitle = "The intervals in this lesson",
            onClose = { player.stop(); sheet = false },
        )
    }
    }
}

private data class NoteDisc(val text: String, val name: String, val bg: Color, val fg: Color, val dashed: Boolean)

/** Seconds a lesson builds up before they're saved toward the daily goal. */
private const val LOG_EVERY_S = 10
/** A lesson stops counting toward the goal this long after the last tap. */
private val IDLE_LIMIT = 2.minutes

/** The goal bar, reading the unsaved seconds itself so only it redraws every second. */
@Composable
private fun TrainingGoal(state: AppState, goalSecs: Int, unloggedMs: () -> Long) {
    val today = remember { localDay() }
    GoalStrip(state.practiceSeconds(today) + (unloggedMs() / 1000).toInt(), goalSecs, Modifier.bounceIn(0))
}
