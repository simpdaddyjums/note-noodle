package com.notenoodle.app.ui.screens

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.notenoodle.app.AppState
import com.notenoodle.app.Screen
import com.notenoodle.app.model.INTERVAL_INFO
import com.notenoodle.app.model.LessonSession
import com.notenoodle.app.model.Lessons
import com.notenoodle.app.ui.components.Card
import com.notenoodle.app.ui.components.CloseIcon
import com.notenoodle.app.ui.components.PillButton
import com.notenoodle.app.ui.components.PrimaryButton
import com.notenoodle.app.ui.components.ProgressBar
import com.notenoodle.app.ui.components.RoundIconButton
import com.notenoodle.app.ui.components.TogetherIcon
import com.notenoodle.app.ui.components.bounceIn
import com.notenoodle.app.ui.components.drawLensCircle
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors
import com.notenoodle.app.ui.theme.solidFor

@Composable
fun CompleteScreen(state: AppState, session: LessonSession) {
    val c = colors
    val lesson = Lessons.get(session.key)
    val next = Lessons.next(session.key)
    val title = if (lesson.category.numbered) "Lesson ${lesson.num} done" else "${lesson.title} done"
    val nextText = when {
        next == null -> "That was the last lesson. Keep practicing!"
        next.category == lesson.category && Lessons.shortTitle(next).startsWith("Add ") -> "Lesson ${next.num} adds ${Lessons.shortTitle(next).removePrefix("Add ")}."
        next.category == lesson.category && next.category.numbered -> "Next up, lesson ${next.num}: ${Lessons.shortTitle(next).replaceFirstChar { it.lowercase() }}."
        next.category == lesson.category -> "Next up: ${next.title}."
        else -> "Next level: ${next.category.title}"
    }
    // Fills the screen at any size: the badge, title and results scale and share the height; the
    // buttons sit at the bottom. The results list scrolls inside its card only if it has to.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight * 1.15f
        // 1 on tall phones and sideways (the parts sit side by side), smaller on short phones
        val k = if (wide) 1f else ((maxHeight - 520.dp) / 180.dp).coerceIn(0.55f, 1f)
        val closePart: @Composable () -> Unit = {
            Row(Modifier.fillMaxWidth().bounceIn(0), horizontalArrangement = Arrangement.End) {
                RoundIconButton(Brand.Coral, "Close", onClick = { state.popTo(Screen.Lessons) }) { CloseIcon() }
            }
        }
        val headerPart: @Composable () -> Unit = {
            Column(Modifier.fillMaxWidth().bounceIn(1, distance = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp * k)) {
                // The badge: a sunshine disc with satellite circles whose overlaps take a third colour.
                Box(Modifier.size(160.dp * k, 140.dp * k), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(160.dp * k, 140.dp * k)) {
                        val u = size.width / 160f
                        val sun = Offset(80f * u, 60f * u) to 60f * u
                        drawCircle(Brand.Sunshine, sun.second, sun.first)
                        drawLensCircle(Offset(26f * u, 112f * u), 22f * u, Brand.Coral, sun, Brand.Orange)
                        drawLensCircle(Offset(144f * u, 20f * u), 16f * u, Brand.Sky, sun, Brand.Mint)
                        drawCircle(Brand.Mint, 10f * u, Offset(148f * u, 118f * u))
                    }
                    Text("${session.score}/${session.total}", style = Type.title((36 * k).toInt().coerceAtLeast(22), (40 * k).toInt().coerceAtLeast(26)), color = Brand.InkOnColor, modifier = Modifier.offset(y = (-10).dp * k))
                }
                Text(title, style = Type.title((32 * k).toInt().coerceAtLeast(22), (38 * k).toInt().coerceAtLeast(26)), color = c.head, textAlign = TextAlign.Center)
                Text("You got ${session.score} of ${session.total}. $nextText", style = Type.body(15, 22), color = c.muted, textAlign = TextAlign.Center)
            }

        }
        val cardPart: @Composable ColumnScope.() -> Unit = {
            Card(
                modifier = Modifier.weight(1f).fillMaxWidth().bounceIn(2),
                padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 24.dp, vertical = 16.dp), gap = 10.dp,
            ) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.SpaceEvenly) {
                    (0..12).filter { s -> session.deck.any { it.semis == s } }.forEach { s ->
                        val total = session.deck.count { it.semis == s }
                        val right = session.deck.indices.count { session.deck[it].semis == s && session.picks.getOrNull(it) == s }
                        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(INTERVAL_INFO.getValue(s).name, style = Type.label(), modifier = Modifier.width(92.dp))
                            ProgressBar(right / total.toFloat(), height = 12.dp, color = solidFor(s), modifier = Modifier.weight(1f))
                            Text("$right/$total", style = Type.label(), textAlign = TextAlign.End, modifier = Modifier.width(32.dp))
                        }
                    }
                }
            }

        }
        val tipPart: @Composable () -> Unit = {
            val tip = remember(session) { state.takeTip() }
            Row(
                Modifier.fillMaxWidth().bounceIn(3).clip(RoundedCornerShape(20.dp)).background(Brand.Sunshine).padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TogetherIcon(Brand.InkOnColor, 24.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Tip: ${tip.title}", style = Type.strong(15, 20), color = Brand.InkOnColor)
                    Text(tip.body, style = Type.body(13, 18), color = Brand.InkOnColor, maxLines = if (k < 0.8f) 2 else 4)
                }
            }
        }
        val buttonsPart: @Composable () -> Unit = {
        val perfect = session.score == session.total
        // Short of 10/10, Practice again breathes between the surface colour and a soft sunshine,
        // a nudge toward another round without shouting.
        val pulse = rememberInfiniteTransition(label = "practice")
        val glow by pulse.animateFloat(
            0f, if (perfect) 0f else 1f,
            animationSpec = infiniteRepeatable(tween(1400, easing = EaseInOutSine), RepeatMode.Reverse),
            label = "glow",
        )
        val practiceBg = androidx.compose.ui.graphics.lerp(c.surface, Brand.Sunshine, 0.45f * glow)
        Column(Modifier.bounceIn(4), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (next != null) {
                PrimaryButton("Next lesson", Modifier.fillMaxWidth(), 56.dp) {
                    state.popTo(Screen.Lessons)
                    if (state.settings.unlockAll || state.progress.isUnlocked(next.key)) state.openLesson(next.key)
                }
            } else {
                PrimaryButton("Back to lessons", Modifier.fillMaxWidth(), 56.dp) { state.popTo(Screen.Lessons) }
            }
            PillButton("Practice again", Modifier.fillMaxWidth(), 56.dp, background = practiceBg) {
                state.updateProgress { it.withoutSession(session.key) }
                state.replace(Screen.Training(session.key, restart = true))
            }
        }
        }
        if (wide) {
            // Sideways: the badge, title and tip on the left; the results and the buttons on the right.
            Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                closePart()
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)) {
                        headerPart(); tipPart()
                    }
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        cardPart(); buttonsPart()
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp * k)) {
                closePart(); headerPart(); cardPart(); tipPart(); buttonsPart()
            }
        }
    }
}
