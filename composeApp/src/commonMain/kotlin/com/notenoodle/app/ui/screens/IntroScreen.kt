package com.notenoodle.app.ui.screens

import com.notenoodle.app.ui.components.scrim
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.unit.Dp
import com.notenoodle.app.model.LabelMode
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.notenoodle.app.AppState
import com.notenoodle.app.Screen
import com.notenoodle.app.audio.PlayPhase
import com.notenoodle.app.model.ACCIDENTAL_SEMIS
import com.notenoodle.app.model.ConceptKind
import com.notenoodle.app.model.INTERVAL_INFO
import com.notenoodle.app.model.Instrument
import com.notenoodle.app.model.LESSON_INSTRUMENTS
import com.notenoodle.app.model.LessonKey
import com.notenoodle.app.model.Lessons
import com.notenoodle.app.model.MIDDLE_C
import com.notenoodle.app.model.SEMIS
import com.notenoodle.app.model.blackAfterIndex
import com.notenoodle.app.model.octaveName
import com.notenoodle.app.model.semiLabel
import com.notenoodle.app.model.semiNote
import com.notenoodle.app.ui.components.Leaving
import com.notenoodle.app.ui.components.BlackKey
import com.notenoodle.app.ui.components.BookIcon
import com.notenoodle.app.ui.components.SpareRoom
import com.notenoodle.app.ui.components.Card
import com.notenoodle.app.ui.components.CloseIcon
import com.notenoodle.app.ui.components.Keyboard
import com.notenoodle.app.ui.components.PairCircles
import com.notenoodle.app.ui.components.Pill
import com.notenoodle.app.ui.components.PillButton
import com.notenoodle.app.ui.components.PlayIcon
import com.notenoodle.app.ui.components.PrimaryButton
import com.notenoodle.app.ui.components.Reveal
import com.notenoodle.app.ui.components.RoundIconButton
import com.notenoodle.app.ui.components.Staff
import com.notenoodle.app.ui.components.StaffNote
import com.notenoodle.app.ui.components.Tag
import com.notenoodle.app.ui.components.TogetherIcon
import com.notenoodle.app.ui.components.WhiteKey
import com.notenoodle.app.ui.components.bounceIn
import com.notenoodle.app.ui.components.fadeIn
import com.notenoodle.app.ui.components.juicy
import com.notenoodle.app.ui.components.popIn
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors
import com.notenoodle.app.ui.theme.solidFor
import kotlin.random.Random
import kotlinx.coroutines.delay

private sealed interface Step {
    data object Intro : Step
    data object Concept : Step
    /** The "try it" demos, on their own page when the screen is too short to show them with the concept. */
    data object Demo : Step
    data class Interval(val semis: Int) : Step
}

private data class PlayOpts(val reverse: Boolean, val octave: Int, val instrument: Instrument, val caption: String, val instrument2: Instrument = instrument)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntroScreen(state: AppState, key: LessonKey, firstTime: Boolean) {
    val c = colors
    val lesson = Lessons.get(key)
    val cat = lesson.category
    // By default the walk-through covers only what this lesson adds; Recap appends the intervals
    // from earlier lessons so they can be heard again.
    val review = remember(key) { lesson.semis.filter { it !in lesson.fresh } }
    var includeReview by remember(key) { mutableStateOf(false) }
    var shortScreen by remember { mutableStateOf(false) }
    val steps: List<Step> = remember(key, includeReview, shortScreen) {
        val head: List<Step> = when {
            lesson.concept == null -> listOf(Step.Intro)
            shortScreen -> listOf(Step.Concept, Step.Demo)         // cut between the idea and its demos
            else -> listOf(Step.Concept)
        }
        head + (if (includeReview) lesson.introOrder else lesson.fresh).map { Step.Interval(it) }
    }
    var stepIndex by remember { mutableIntStateOf(0) }
    var popup by remember { mutableStateOf(false) }
    var demo by remember { mutableIntStateOf(-1) }
    var lastPlay by remember { mutableStateOf("") }
    val player = state.player
    val labelMode = state.settings.labelMode
    val step = steps[stepIndex]
    val mode = lesson.mode
    val concept = lesson.concept

    fun optsFor(semis: Int): PlayOpts {
        var oct = 0
        var inst = state.settings.instrument
        var inst2 = inst
        val bits = ArrayList<String>()
        if (mode.instruments) {
            inst = LESSON_INSTRUMENTS.random()
            inst2 = LESSON_INSTRUMENTS.filter { it != inst }.random()
            bits += "C on ${inst.label.lowercase()}, then ${inst2.label.lowercase()}"
        }
        if (mode.octaves) { oct = inst.lessonOctaves.random(); bits += octaveName(oct, inst) }
        val note = semiNote(semis)
        val caption = if (bits.isEmpty()) "" else note + (if (mode.reverse) " then C" else "") + ", " + bits.joinToString(", ")
        return PlayOpts(mode.reverse, oct, inst, caption, inst2)
    }

    fun playPair(semis: Int, o: PlayOpts, demoIndex: Int = -1) {
        demo = demoIndex
        lastPlay = o.caption
        player.playPair(semis, o.reverse, o.octave, o.instrument, instrument2 = o.instrument2) { demo = -1 }
    }

    // Load every sound this lesson can use while the intro is read, so the first question plays at once.
    LaunchedEffect(Unit) { player.preloadForLesson(if (mode.instruments) Instrument.entries else listOf(state.settings.instrument)) }
    LaunchedEffect(stepIndex) {
        demo = -1; lastPlay = ""
        val s = steps[stepIndex]
        if (s is Step.Interval) { delay(250); playPair(s.semis, optsFor(s.semis)) }
    }

    fun start() {
        state.updateProgress { it.withIntroSeen(key) }
        state.replace(Screen.Training(key))
    }

    /** The "you can replay this" sheet: once in the app's life, and never for someone who has already finished a lesson. */
    fun startOrHint() {
        val hintDue = firstTime && !state.hasSeen("replayHint") && state.progress.results.isEmpty()
        if (hintDue) { state.markSeen("replayHint"); player.stop(); popup = true } else start()
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        shortScreen = maxHeight < 720.dp && maxWidth <= maxHeight * 1.15f   // sideways, the words and keys sit side by side, so it all fits on one page
        val tight = maxHeight < 760.dp
        val keyH = (maxHeight * 0.16f).coerceIn(96.dp, 130.dp)
        val wide = maxWidth > maxHeight * 1.15f
        // A tablet or a phone never scrolls: each step fills the space between the header and the
        // buttons. Only a very short screen keeps the compact column, which can scroll.
        val roomy = wide || maxWidth > 500.dp || maxHeight >= 600.dp
        val density = androidx.compose.ui.platform.LocalDensity.current
        // the upright interval pages' key height, grown into the spare room (see SpareRoom)
        var introKeys by remember { mutableStateOf(120.dp) }
        val fullW = maxWidth
        Column(
            Modifier.fillMaxSize().then(if (roomy) Modifier else Modifier.verticalScroll(rememberScrollState()))
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(if (tight) 12.dp else 18.dp),
        ) {
            Row(Modifier.bounceIn(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundIconButton(Brand.Coral, "Back to lessons", onClick = { state.pop() }) { CloseIcon() }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    steps.indices.forEach { i ->
                        Box(Modifier.width(if (i == stepIndex) 24.dp else 8.dp).height(8.dp).clip(Pill).background(if (i == stepIndex) c.grape else c.dot))
                    }
                }
                PillButton("Skip", height = 48.dp, textStyle = Type.label()) { startOrHint() }
            }
            Text("${cat.title} · Lesson ${lesson.num} · Before you start", style = Type.caption(), color = c.muted, modifier = Modifier.bounceIn(1))

            key(stepIndex) { Box(Modifier.bounceIn(2).then(if (roomy) Modifier.weight(1f).fillMaxWidth() else Modifier)) { Column(
                if (roomy) Modifier.fillMaxSize() else Modifier,
                // the interval pages fill top to bottom (spare height shared between the parts); the
                // text-only pages sit in the middle
                verticalArrangement = when {
                    !roomy -> Arrangement.spacedBy(if (tight) 12.dp else 18.dp)
                    step is Step.Interval || step is Step.Intro -> com.notenoodle.app.ui.components.spreadOut(if (tight) 12.dp else 18.dp)
                    else -> Arrangement.spacedBy(if (tight) 12.dp else 18.dp, Alignment.CenterVertically)
                },
            ) {
            when (step) {
                Step.Intro -> SideOrStack(wide, roomy, fullW, Modifier.weight(1f, fill = false), keys = if (!roomy) null else ({ m, h ->
                    val shown = lesson.fresh.ifEmpty { lesson.semis } + 0
                    LitKeys(shown, labelMode, m, h)
                }), under = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (review.isEmpty() || lesson.fresh.isEmpty()) "In this lesson" else "New in this lesson", style = Type.label())
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            lesson.fresh.ifEmpty { lesson.semis }.forEach { s ->
                                Row(Modifier.height(36.dp).clip(Pill).background(c.surface).padding(start = 6.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(Modifier.size(24.dp).clip(CircleShape).background(solidFor(s)))
                                    Text(INTERVAL_INFO.getValue(s).name, style = Type.label())
                                }
                            }
                        }
                    }
                }) {
                    Text("Meet the intervals", style = Type.title(), color = c.head)
                    Text(
                        if (lesson.fresh.isEmpty()) "Nothing new this time: these are intervals you already know, now side by side. You'll hear C, then a second note, then both notes together."
                        else "You'll hear C, then a second note, then both notes together. Let's hear each one first.",
                        style = Type.body(), color = c.muted,
                    )
                    TipCard("Focus on how the two notes sound together. Every interval has its own feel when the notes blend: smooth, hollow, bright or crunchy. That feel is easier to remember than the jump.")
                }
                Step.Concept, Step.Demo -> SideOrStack(wide, roomy, fullW, Modifier.weight(1f, fill = false), gap = if (tight) 12.dp else 16.dp, keys = if (!roomy) null else ({ m, h ->
                    // the notes the demos play, lit on the keys
                    LitKeys(if (concept!!.kind == ConceptKind.MIXED) lesson.semis + 0 else listOf(0, 7), labelMode, m, h)
                }), under = { if (step is Step.Concept) TipCard(concept!!.tip) }) {
                    val cp = concept!!
                    if (step is Step.Concept) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Tag("New idea", cp.color, height = 26.dp)
                        Text(cp.title, style = Type.title(if (tight) 26 else 32, if (tight) 32 else 38), color = c.head)
                        Text(cp.body, style = Type.body(if (tight) 14 else 16, if (tight) 20 else 24), color = c.muted)
                    }
                    if (step is Step.Demo || !shortScreen) Card(gap = 12.dp) {
                        Text(cp.demoTitle, style = Type.strong())
                        val demos: List<Pair<String, () -> Unit>> = when (cp.kind) {
                            ConceptKind.REVERSE -> listOf(
                                "C then G" to { playPair(7, PlayOpts(false, 0, state.settings.instrument, ""), 0) },
                                "G then C" to { playPair(7, PlayOpts(true, 0, state.settings.instrument, ""), 1) },
                            )
                            ConceptKind.OCTAVES -> listOf("Low", "Middle", "High").mapIndexed { i, l ->
                                l to { playPair(7, PlayOpts(false, state.settings.instrument.lessonOctaves[i], state.settings.instrument, ""), i) }
                            }
                            ConceptKind.INSTRUMENTS -> listOf(
                                Instrument.PIANO to Instrument.FLUTE, Instrument.GUITAR to Instrument.PIANO,
                                Instrument.FLUTE to Instrument.SYNTH, Instrument.SYNTH to Instrument.GUITAR,
                            ).mapIndexed { i, (a, b) -> "${a.label} → ${b.label}" to { playPair(7, PlayOpts(false, 0, a, "", b), i) } }
                            ConceptKind.MIXED -> listOf("Surprise me" to {
                                val ss = listOf(5, 7, 12, 2, 4, 9, 11)[Random.nextInt(7)]
                                playPair(ss, optsFor(ss), 0)
                            })
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            demos.forEachIndexed { i, (label, play) ->
                                val on = demo == i
                                Row(
                                    Modifier.height(48.dp).juicy(Brand.Sunshine).clip(Pill).background(if (on) Brand.Sunshine else c.track)
                                        .clickable(role = Role.Button, onClick = play).padding(start = 8.dp, end = 18.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(Modifier.size(32.dp).clip(CircleShape).background(c.grape), contentAlignment = Alignment.Center) { PlayIcon(Brand.White, 14.dp) }
                                    Text(label, style = Type.label(), color = if (on) Brand.InkOnColor else c.ink)
                                }
                            }
                        }
                        Reveal(lastPlay.isNotEmpty()) { Text("Just played: $lastPlay", style = Type.caption(), color = c.muted) }
                    }
                }
                is Step.Interval -> {
                    val s = step.semis
                    val info = INTERVAL_INFO.getValue(s)
                    val rev = mode.reverse
                    val isNew = cat.numbered && s in lesson.fresh && lesson.fresh.size < lesson.semis.size
                    val noteLabel = if (s == 12) "High C" else semiNote(s)
                    val pillLabel = semiLabel(s, labelMode)
                    val tonicLabel = semiLabel(0, labelMode)
                    val pair = when {
                        s == 12 -> if (rev) "High C down to C" else "C up to the next C"
                        s == 0 -> "C and C"
                        rev -> "$noteLabel down to C"
                        else -> "C up to $noteLabel"
                    }
                    val phase = player.phase
                    val p1 = phase == PlayPhase.FIRST || phase == PlayPhase.TOGETHER
                    val p2 = phase == PlayPhase.SECOND || phase == PlayPhase.TOGETHER
                    val titleRow: @Composable () -> Unit = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (isNew) Tag("New", Brand.Sunshine, height = 24.dp)
                                Text(info.name, style = Type.title(28, 34), color = c.head)
                                Text(pair, style = Type.label(), color = c.muted)
                            }
                            RoundIconButton(c.grape, "Play ${info.name}", 72.dp, onClick = { playPair(s, optsFor(s)) }) { PlayIcon(Brand.White, 30.dp) }
                        }
                    }
                    val circlesPart: @Composable () -> Unit = {
                        val firstColor = if (rev) solidFor(s) else solidFor(0)
                        val secondColor = if (rev) solidFor(0) else solidFor(s)
                        // The two notes as overlapping circles; the lens between them lights grape when both sound.
                        val together = phase == PlayPhase.TOGETHER
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            PairCircles(
                                leftFill = if (p1) firstColor else c.track, rightFill = if (p2) secondColor else c.track,
                                lens = if (together) c.grape else c.line,
                                leftText = if (rev) pillLabel else tonicLabel, rightText = if (rev) tonicLabel else pillLabel,
                                leftFg = if (p1) Brand.InkOnColor else c.ink, rightFg = if (p2) Brand.InkOnColor else c.ink,
                                ring1 = false, ring2 = false, radius = if (wide) 48.dp else 34.dp, gap = if (wide) 64.dp else 46.dp, textSize = if (wide) 18 else 14,
                            )
                            Text("Together", style = Type.bold(12, 16), color = if (together) c.grape else c.muted)
                        }
                    }
                    val staffPart: @Composable () -> Unit = {
                        if (state.settings.showStaff) {
                            // The same two notes as written music; each one swells while it sounds.
                            val tonic = StaffNote(MIDDLE_C, "C", solidFor(0))
                            val other = StaffNote(MIDDLE_C + s, semiNote(s), solidFor(s))
                            Staff(
                                if (rev) listOf(other, tonic) else listOf(tonic, other),
                                glowing = setOfNotNull(if (p1) (if (rev) other.midi else tonic.midi) else null, if (p2) (if (rev) tonic.midi else other.midi) else null),
                            )
                        }
                    }
                    val notesPart: @Composable () -> Unit = { circlesPart(); staffPart() }
                    val describe: @Composable () -> Unit = {
                        Text(info.sound, style = Type.body(if (tight) 14 else 15, if (tight) 20 else 22))
                        Row { Text("Sounds like: ", style = Type.label()); Text(info.like, style = Type.body(14, 20), color = c.muted) }
                        Reveal(lastPlay.isNotEmpty()) { Text("Just played: $lastPlay", style = Type.caption(), color = c.muted) }
                    }
                    // The lit keys glow brighter in time with the playback: first note, second note, both.
                    val keys: @Composable (Modifier, androidx.compose.ui.unit.Dp, Boolean) -> Unit = { m, kh, fill ->
                        val glowing: Set<Int> = when (player.phase) {
                            PlayPhase.FIRST -> setOf(if (rev) s else 0)
                            PlayPhase.SECOND -> setOf(if (rev) 0 else s)
                            PlayPhase.TOGETHER -> setOf(0, s)
                            else -> emptySet()
                        }
                        Keyboard(
                            modifier = m,
                            whites = SEMIS.map { k ->
                                val lit = k == 0 || k == s
                                val color = when {
                                    k in glowing -> androidx.compose.ui.graphics.lerp(solidFor(k), Brand.White, 0.45f)
                                    lit -> solidFor(k)
                                    else -> c.whiteKey
                                }
                                WhiteKey(color = color, label = if (lit) semiLabel(k, labelMode) else null, enabled = false)
                            },
                            blacks = ACCIDENTAL_SEMIS.map { k ->
                                val lit = k == s
                                val color = when {
                                    k in glowing -> androidx.compose.ui.graphics.lerp(solidFor(k), Brand.White, 0.45f)
                                    lit -> solidFor(k)
                                    else -> c.blackKey
                                }
                                BlackKey(blackAfterIndex(k)!!, color, text = if (lit) semiLabel(k, labelMode) else null)
                            },
                            height = kh, frameRadius = 24.dp, fillHeight = fill,
                        )
                    }
                    when {
                        wide -> {
                            // Sideways: the card fills the left, the keys (a piano's shape) and the description the right.
                            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                Card(Modifier.weight(1.1f).fillMaxHeight(), gap = 14.dp) {
                                    titleRow()
                                    // the notes in the middle, the notation at the bottom of the card
                                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { circlesPart() }
                                    staffPart()
                                }
                                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
                                    val keyMax = (fullW - 60.dp) / 2.1f * 0.6f   // the lesson keys' shape everywhere: 0.6 as tall as wide
                                    keys(Modifier.weight(1f, fill = false).heightIn(min = 120.dp, max = keyMax), keyMax, true)
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { describe() }
                                }
                            }
                        }
                        roomy -> {
                            // Upright: the card takes the spare height and hands it to the keys until
                            // they reach a piano's shape, so the page fills from top to bottom.
                            // the phone proportions the keys have always had: about 0.6 as tall as they are wide
                            val keyMax = (fullW - 40.dp) * 0.6f
                            Card(Modifier.weight(1f), gap = 14.dp) {
                                SpareRoom(
                                    { px -> introKeys = (introKeys + with(density) { px.toDp() }).coerceIn(120.dp, keyMax) }, gap = 14.dp,
                                    bottom = if (state.settings.showStaff) ({ staffPart() }) else null,
                                ) { titleRow(); circlesPart(); describe() }
                            }
                            keys(Modifier.height(introKeys), introKeys, true)
                        }
                        else -> {
                            Card(gap = 14.dp) { titleRow(); notesPart(); describe() }
                            keys(Modifier, keyH, false)
                        }
                    }
                }
            }

            Reveal(review.isNotEmpty() && !includeReview) {
                PillButton(
                    "Recap the ${review.size} you already know", Modifier.fillMaxWidth(), 48.dp,
                    background = c.surface, textStyle = Type.label(),
                    leading = { BookIcon(c.ink, 18.dp) },
                ) { includeReview = true }
            }
            } } }
            Row(Modifier.bounceIn(3), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Reveal(stepIndex > 0, Modifier.weight(1f), horizontal = true) { PillButton("Back", Modifier.fillMaxWidth(), 56.dp) { stepIndex-- } }
                val last = stepIndex == steps.lastIndex
                // One button whose label bounces over to the next one ("Next" → "Start lesson").
                val label = when {
                    last -> "Start lesson"
                    step is Step.Interval -> "Next"
                    step is Step.Concept && shortScreen -> "Try it"
                    steps.getOrNull(stepIndex + 1) is Step.Interval -> "Hear the intervals"
                    else -> "Next"
                }
                PrimaryButton(label, Modifier.weight(2f), 56.dp) { if (last) startOrHint() else stepIndex++ }
            }
        }

        Leaving(popup) {
            Box(Modifier.fillMaxSize().scrim().clickable(enabled = false) {}.padding(16.dp), contentAlignment = Alignment.BottomCenter) {
                Column(
                    Modifier.popIn().widthIn(max = 520.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.surface).padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(72.dp).clip(CircleShape).background(Brand.Sunshine), contentAlignment = Alignment.Center) { BookIcon(Brand.Grape, 36.dp) }
                    Text("You can replay this", style = Type.heading(), color = c.head)
                    Text(
                        "Tap the booklet button at the top of the lesson, or on its card in the list, to hear this tutorial again at any time. You keep your place in the lesson.",
                        style = Type.body(15, 22), color = c.muted, textAlign = TextAlign.Center,
                    )
                    PrimaryButton("Got it", Modifier.fillMaxWidth().padding(top = 4.dp), 56.dp) { start() }
                }
            }
        }
    }
}

@Composable
private fun TipCard(text: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brand.Sunshine).padding(20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        TogetherIcon(Brand.InkOnColor)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Listen to them together", style = Type.cardTitle(), color = Brand.InkOnColor)
            Text(text, style = Type.body(14, 20), color = Brand.InkOnColor)
        }
    }
}

/**
 * A text-only tutorial page plus keys that show its notes, laid out to fill the page without stretching
 * the keys: upright, the words on top and the keys under them (0.6 as tall as wide at most); sideways,
 * the words on the left and the keys on the right. [keys] null (a short phone) shows just the words.
 */
@Composable
private fun ColumnScope.SideOrStack(
    wide: Boolean, roomy: Boolean, fullW: Dp, weightMod: Modifier, gap: Dp = 20.dp,
    keys: (@Composable (Modifier, Dp) -> Unit)?,
    under: @Composable () -> Unit = {},
    words: @Composable ColumnScope.() -> Unit,
) {
    if (keys == null) { Column(verticalArrangement = Arrangement.spacedBy(gap)) { words(); under() }; return }
    if (wide) {
        // sideways, [under] goes beneath the keys on the right, so the words on the left always fit
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap), content = words)
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically)) {
                BoxWithConstraints(Modifier.weight(1f, fill = false), contentAlignment = Alignment.Center) {
                    val h = minOf(maxWidth * 0.6f, maxHeight)
                    keys(Modifier.fillMaxWidth().height(h), h)
                }
                under()
            }
        }
    } else {
        val keyMax = (fullW - 40.dp) * 0.6f
        Column(if (roomy) weightMod else Modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
            words(); under()
            keys(Modifier.weight(1f, fill = false).heightIn(min = 120.dp, max = keyMax), keyMax)
        }
    }
}

/** The lesson's keys, with [shown] lit in their colours (a picture, not something to play). */
@Composable
private fun LitKeys(shown: List<Int>, labelMode: LabelMode, modifier: Modifier, height: Dp) {
    val c = colors
    Keyboard(
        modifier = modifier,
        whites = SEMIS.map { k -> WhiteKey(color = if (k in shown) solidFor(k) else c.whiteKey, label = if (k in shown) semiLabel(k, labelMode) else null, enabled = false) },
        blacks = ACCIDENTAL_SEMIS.map { k -> BlackKey(blackAfterIndex(k)!!, if (k in shown) solidFor(k) else c.blackKey, text = if (k in shown) semiLabel(k, labelMode) else null) },
        height = height, frameRadius = 24.dp, fillHeight = true,
    )
}
