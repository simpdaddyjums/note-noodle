package com.notenoodle.app.ui.screens

import com.notenoodle.app.ui.components.scrim
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.notenoodle.app.AppState
import com.notenoodle.app.Screen
import com.notenoodle.app.model.Category
import com.notenoodle.app.model.Lesson
import com.notenoodle.app.model.LessonStatus
import com.notenoodle.app.model.Lessons
import com.notenoodle.app.model.MelodyBook
import com.notenoodle.app.model.MelodyLevel
import com.notenoodle.app.ui.components.Leaving
import com.notenoodle.app.ui.components.BackIcon
import com.notenoodle.app.ui.components.BookIcon
import com.notenoodle.app.ui.components.Card
import com.notenoodle.app.ui.components.CheatSheet
import com.notenoodle.app.ui.components.CheatSheetButton
import com.notenoodle.app.ui.components.CheckIcon
import com.notenoodle.app.ui.components.DashedPill
import com.notenoodle.app.ui.components.LensDisc
import com.notenoodle.app.ui.components.LockIcon
import com.notenoodle.app.ui.components.Pill
import com.notenoodle.app.ui.components.PillButton
import com.notenoodle.app.ui.components.PinnedBack
import com.notenoodle.app.ui.components.PlayIcon
import com.notenoodle.app.ui.components.PrimaryButton
import com.notenoodle.app.ui.components.ProgressBar
import com.notenoodle.app.ui.components.RestartIcon
import com.notenoodle.app.ui.components.RoundIconButton
import com.notenoodle.app.ui.components.SectionHeading
import com.notenoodle.app.ui.components.Tag
import com.notenoodle.app.ui.components.bounceIn
import com.notenoodle.app.ui.components.fadeIn
import com.notenoodle.app.ui.components.juicy
import com.notenoodle.app.ui.components.popIn
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors
import kotlinx.coroutines.launch

@Composable
fun LessonsScreen(state: AppState) {
    val c = colors
    val progress = state.progress
    val unlockAll = state.settings.unlockAll
    var sheet by remember { mutableStateOf(false) }
    var intro by remember { mutableStateOf(!state.hasSeen("intervalsIntro")) }
    var advice by remember { mutableStateOf(!state.hasSeen("takeYourTime")) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val scroll = rememberScrollState()
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
    val wide = maxWidth > maxHeight * 1.15f
    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(Modifier.bounceIn(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RoundIconButton(Brand.Coral, "Back to home", onClick = { state.pop() }) { BackIcon() }
            Column(Modifier.weight(1f)) {
                Text("Interval training", style = Type.title(28, 34), color = c.head)
                Text("Every question starts on C", style = Type.caption(), color = c.muted)
            }
            CheatSheetButton { sheet = true }
        }

        val resumable = progress.resumable
        if (resumable != null) {
            val lesson = Lessons.get(resumable.key)
            Card(Modifier.bounceIn(1), gap = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Keep going", style = Type.label(12, 16), color = c.muted)
                        Text(lesson.title, style = Type.cardTitle())
                    }
                    Text("${resumable.answered}/${resumable.total}", style = Type.bold())
                }
                ProgressBar(resumable.answered / resumable.total.toFloat())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton("Resume", Modifier.weight(2f)) { state.push(Screen.Training(resumable.key)) }
                    PillButton("Restart", Modifier.weight(1f), background = c.track, textStyle = Type.strong(15, 22), leading = { RestartIcon(c.ink) }, horizontalPadding = 10.dp) {
                        state.openLesson(resumable.key, restart = true)
                    }
                }
            }
        }

        // On a sideways tablet the sections sit two to a row.
        val sections: @Composable (Int, Category, Modifier) -> Unit = { ci, cat, mod ->
            Card(mod.bounceIn(2 + ci), padding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp), gap = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LensDisc(cat.color, 48.dp) { fg -> Text("${cat.num}", style = Type.cardTitle(), color = fg) }
                    Column(Modifier.weight(1f)) {
                        Text(cat.title, style = Type.cardTitle(), color = c.head)
                        Text(cat.subtitle, style = Type.caption(), color = c.muted)
                    }
                    if (cat.isNewIdea) Tag("New idea", Brand.Sunshine, height = 26.dp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Lessons.of(cat).forEach { lesson -> LessonRow(state, lesson, progress.status(lesson.key, unlockAll)) }
                    MelodyBook.sectionLevel(cat)?.let { level ->
                        val open = unlockAll || Lessons.of(cat).all { progress.isDone(it.key) }
                        SectionMelodyRow(state, level, open)
                    }
                }
            }
        }
        if (wide) {
            Category.entries.withIndex().chunked(2).forEach { pair ->
                Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    pair.forEach { (ci, cat) -> sections(ci, cat, Modifier.weight(1f).fillMaxHeight()) }
                    if (pair.size == 1) Box(Modifier.weight(1f))
                }
            }
        } else {
            Category.entries.forEachIndexed { ci, cat -> sections(ci, cat, Modifier) }
        }

        Column(Modifier.bounceIn(2 + Category.entries.size), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeading("More levels coming")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DashedPill("Two octaves", Modifier.weight(1f))
                DashedPill("Other keys", Modifier.weight(1f))
            }
        }
    }
    PinnedBack(scroll, Brand.Coral, "Back to home", title = "Interval training") { state.pop() }
    Leaving(intro) {
        // The very first time Interval training opens: what an interval is and why it matters, short.
        Box(Modifier.fillMaxSize().scrim().clickable(enabled = false) {}.padding(16.dp), contentAlignment = if (wide) Alignment.Center else Alignment.BottomCenter) {
            Column(
                Modifier.popIn().widthIn(max = 520.dp).fillMaxWidth().heightIn(max = 640.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(28.dp)).background(c.surface)
                    .verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LensDisc(Brand.Coral, 80.dp, pair = Brand.Sunshine to Brand.Sky) { }
                Text("What's an interval?", style = Type.heading(), color = c.head, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Text(
                    "An interval is the distance between two notes. Every song you know is a chain of intervals.",
                    style = Type.body(16, 24), color = c.ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Text(
                    "Why it matters: if your ear can name them, you can play tunes by ear, sing in tune, hear what chords are doing and learn music much faster.",
                    style = Type.body(15, 22), color = c.muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                PillButton("Hear one: C up to G", Modifier.fillMaxWidth(), 52.dp, background = c.track, textStyle = Type.strong(15, 22), leading = { PlayIcon(c.grape, 14.dp) }) {
                    scope.launch {
                        val inst = state.settings.instrument
                        state.player.hush()
                        state.player.note(inst, 60, 700)
                        kotlinx.coroutines.delay(800)
                        state.player.note(inst, 67, 1100)
                    }
                }
                Text("Every question here starts on C, then a second note, so you learn each interval by how it sounds.", style = Type.caption(), color = c.muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                PrimaryButton("Let's go", Modifier.fillMaxWidth().padding(top = 4.dp), 56.dp) { state.markSeen("intervalsIntro"); state.player.hush(); intro = false }
            }
        }
    }
    Leaving(!intro && advice) {
        Box(Modifier.fillMaxSize().scrim().clickable(enabled = false) {}.padding(16.dp), contentAlignment = if (wide) Alignment.Center else Alignment.BottomCenter) {
            Column(
                Modifier.popIn().widthIn(max = 520.dp).fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(28.dp)).background(c.surface)
                    .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LensDisc(Brand.Sunshine, 80.dp) { fg -> com.notenoodle.app.ui.components.TogetherIcon(fg, 36.dp) }
                Text("Take your time", style = Type.heading(), color = c.head)
                Text(
                    "Every lesson is open. If you are a beginner, do them in order: get a lesson to 10 out of 10, a few times in a row, before moving on, " +
                        "because an interval you can always name is worth more than five you half know. If you already have an ear for this, feel free to skip ahead. There's no rush.",
                    style = Type.body(15, 22), color = c.muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                PrimaryButton("Got it", Modifier.fillMaxWidth().padding(top = 4.dp), 56.dp) { state.markSeen("takeYourTime"); advice = false }
            }
        }
    }
    run {
        CheatSheet(
            visible = sheet,
            semis = (0..12).toList(), player = state.player, instrument = state.settings.instrument,
            subtitle = "Every interval from C",
            onClose = { state.player.stop(); sheet = false },
        )
    }
    }
}

@Composable
private fun LessonRow(state: AppState, lesson: Lesson, status: LessonStatus) {
    val c = colors
    val key = lesson.key
    val progress = state.progress
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        when (status) {
            LessonStatus.DONE -> {
                StatusDisc(Brand.Mint) { CheckIcon(Brand.White, 18.dp) }
                val best = progress.result(key)
                Column(
                    Modifier.weight(1f).clickable(role = Role.Button) { state.push(Screen.Training(key, restart = true)) },
                ) {
                    Text(lesson.title, style = Type.strong(15, 22))
                    Text("Best ${best?.score ?: 0}/${best?.total ?: 0} · Tap to practice", style = Type.caption(), color = c.muted)
                }
                RoundIconButton(c.track, "Replay the tutorial for ${lesson.title}", 44.dp, onClick = { state.push(Screen.Intro(key, firstTime = false)) }) { BookIcon(c.ink) }
            }
            LessonStatus.IN_PROGRESS -> {
                val s = progress.session(key)!!
                StatusDisc(Brand.Sunshine) { PlayIcon(Brand.Grape, 14.dp) }
                Column(
                    Modifier.weight(1f).clickable(role = Role.Button) { state.push(Screen.Training(key)) }
                        .semantics { contentDescription = "Resume ${lesson.title}, ${s.answered}/${s.total}" },
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(lesson.title, style = Type.strong(15, 22))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProgressBar(s.answered / s.total.toFloat(), height = 6.dp, modifier = Modifier.weight(1f))
                        Text("${s.answered}/${s.total}", style = Type.label(12, 16), color = c.muted)
                    }
                }
                // the tutorial again without losing your place; it leads back into the lesson where you were
                RoundIconButton(c.track, "Replay the tutorial for ${lesson.title}", 44.dp, onClick = { state.push(Screen.Intro(key, firstTime = false)) }) { BookIcon(c.ink) }
                RoundIconButton(c.track, "Restart ${lesson.title}", 44.dp, onClick = { state.openLesson(key, restart = true) }) { RestartIcon(c.ink, 20.dp) }
            }
            LessonStatus.NEXT -> {
                Row(
                    Modifier.weight(1f).juicy(c.grape, squish = 0.97f).clickable(role = Role.Button) { state.openLesson(key) },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatusDisc(c.grape) { PlayIcon(Brand.White, 14.dp) }
                    Column(Modifier.weight(1f)) {
                        Text(lesson.title, style = Type.strong(15, 22))
                        Text(if (lesson.subtitle.isEmpty()) "Ready" else "${lesson.subtitle} · Ready", style = Type.caption(), color = c.muted)
                    }
                    Box(Modifier.height(36.dp).clip(Pill).background(c.grape).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                        Text("Start", style = Type.label(), color = Brand.White)
                    }
                }
            }
            LessonStatus.LOCKED -> {
                StatusDisc(c.track) { LockIcon(c.muted) }
                Column(Modifier.weight(1f)) {
                    Text(lesson.title, style = Type.strong(15, 22))
                    Text(if (lesson.subtitle.isEmpty()) "Locked" else "${lesson.subtitle} · Locked", style = Type.caption(), color = c.muted)
                }
            }
        }
    }
}

/** The section's few melodies: real tunes that use only the notes just learned. */
@Composable
private fun SectionMelodyRow(state: AppState, level: MelodyLevel, open: Boolean) {
    val c = colors
    val best = state.melodyBest(level.num)
    val tunes = "${level.tunes.size} tunes"
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .then(if (open) Modifier.juicy(c.grape, squish = 0.97f).clickable(role = Role.Button) { state.push(Screen.MelodyPlay(level.num)) } else Modifier),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (open) StatusDisc(Brand.Sunshine) { PlayIcon(Brand.Grape, 14.dp) } else StatusDisc(c.track) { LockIcon(c.muted) }
        Column(Modifier.weight(1f)) {
            Text(level.title, style = Type.strong(15, 22))
            Text(
                when {
                    !open -> "$tunes · Finish the lessons above"
                    best != null -> "$tunes · Best ${best.clean}/${best.total} with nothing wrong"
                    else -> "$tunes · ${level.subtitle}"
                },
                style = Type.caption(), color = c.muted,
            )
        }
        if (open) {
            Box(Modifier.height(36.dp).clip(Pill).background(Brand.Lilac).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                Text(if (best != null) "Again" else "Play", style = Type.label(), color = Brand.White)
            }
        }
    }
}

@Composable
private fun StatusDisc(color: Color, content: @Composable () -> Unit) {
    Box(Modifier.size(36.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) { content() }
}
