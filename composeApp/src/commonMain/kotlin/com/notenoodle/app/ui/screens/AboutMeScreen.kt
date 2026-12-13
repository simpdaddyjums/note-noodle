package com.notenoodle.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.notenoodle.app.AppState
import com.notenoodle.app.audio.Lick
import com.notenoodle.app.audio.steps
import com.notenoodle.app.model.Instrument
import com.notenoodle.app.platform.openUrl
import com.notenoodle.app.ui.components.SpareRoom
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.notenoodle.app.ui.components.BackIcon
import com.notenoodle.app.ui.components.Bubble
import com.notenoodle.app.ui.components.FloatingBubbles
import com.notenoodle.app.ui.components.LensDisc
import com.notenoodle.app.ui.components.RoundIconButton
import com.notenoodle.app.ui.components.bounceIn
import com.notenoodle.app.ui.components.juicy
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors

/**
 * An original tune for this page (so it is free to ship): slow, warm and simple, in C major at a
 * gentle 92 bpm, eight bars that loop. Each bar opens with a soft left-hand chord under the melody.
 */
private val ABOUT_TUNE = Lick(
    "Noodle Lullaby", "original", step = 650, notes =
    "C3+G3+E4+G4:650 A4:325 G4:325 E4:650 D4:650 " +
    "A2+E3+C4+E4:650 D4:325 E4:325 C4:1300 " +
    "F2+C3+A3+A4:650 G4:325 A4:325 C5:650 A4:650 " +
    "G2+D3+B3+G4:1300 E4:650 D4:650 " +
    "C3+G3+E4+E4:650 G4:325 A4:325 G4:650 C5:650 " +
    "A2+E3+C4+B4:650 A4:325 G4:325 E4:1300 " +
    "F2+C3+A3+D4:650 E4:325 F4:325 G4:650 E4:650 " +
    "G2+D3+B3+D4:650 C4:1300 -:650",
)

/** A looser cluster than the hero's, spread over the whole card. */
private val ABOUT_BUBBLES = listOf(
    Bubble(Brand.Sunshine, 34f, 70f, 48f, setOf(0, 7)),
    Bubble(Brand.Sky, 20f, 108f, 32f, setOf(4), inside = 0, insideFill = Brand.Mint),
    Bubble(Brand.Coral, 12f, 160f, 68f, setOf(2)),
    Bubble(Brand.Mint, 8f, 196f, 24f, setOf(5)),
    Bubble(Brand.Lilac, 26f, 262f, 42f, setOf(3, 6)),
    Bubble(Brand.Coral, 18f, 232f, 72f, setOf(1), inside = 4, insideFill = Brand.Grape),
    Bubble(Brand.Sky, 10f, 300f, 80f, setOf(7)),
)

@Composable
fun AboutMeScreen(state: AppState) {
    val c = colors
    val player = state.player
    // The tune starts with the page and stops when it goes, whatever instrument is picked elsewhere.
    LaunchedEffect(Unit) {
        player.awaitLoaded(Instrument.PLAYFUL, 43..84)
        player.playSequence(ABOUT_TUNE.steps(tempo = 1.1f), Instrument.PLAYFUL, level = state.settings.volumeFraction * 0.7f, loop = true)
    }
    DisposableEffect(Unit) { onDispose { player.hush() } }

    // About me: back + label, a bubble strip, the greeting, a "free forever" card,
    // and nothing else for now (no links until there is somewhere to send people).
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight * 1.15f
        val tight = !wide && maxHeight < 860.dp
        val bubbleH = (maxHeight * 0.14f).coerceIn(90.dp, 150.dp)
        val gap = if (tight) 12.dp else 18.dp
        val back: @Composable () -> Unit = {
            Row(Modifier.bounceIn(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                RoundIconButton(Brand.Mint, "Back to home", onClick = { state.pop() }) { BackIcon() }
                Text("About", style = Type.strong(), color = c.muted)
            }
        }
        // bubbles that drift, overlap, and swell with the tune
        val bubbles: @Composable (Modifier, androidx.compose.ui.unit.Dp) -> Unit = { mod, h ->
            Box(mod.bounceIn(1).fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(c.surface)) {
                FloatingBubbles(player.sounding, Modifier.fillMaxSize(), bubbles = ABOUT_BUBBLES, scaleY = h / 100.dp, radiusScale = (h / 100.dp).coerceAtMost(1.6f), wanderDp = 5f)
            }
        }
        val hello: @Composable () -> Unit = {
            Column(Modifier.bounceIn(2), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Hi, I'm Jess.", style = Type.display(if (tight) 44 else 56, if (tight) 48 else 62), color = c.head)
                Text(
                    "I made this app to help me out with ear training, and thought others might enjoy it!",
                    style = Type.body(if (tight) 18 else 22, if (tight) 26 else 32), color = c.ink,
                )
            }
        }
        val more: @Composable (Modifier) -> Unit = { mod ->
            Column(mod.bounceIn(3), verticalArrangement = Arrangement.spacedBy(if (tight) 10.dp else 14.dp)) {
                Text(
                    "Every lesson starts on C, so you always have a note to measure from. Take it slow, listen " +
                        "twice, and play the notes on the piano until they stick.",
                    style = Type.body(if (tight) 16 else 18, if (tight) 24 else 27), color = c.muted,
                )
                Text(
                    "Note Noodle works offline, with no account and no ads, and it never collects your data.",
                    style = Type.body(if (tight) 16 else 18, if (tight) 24 else 27), color = c.muted,
                )
                // questions go to the app's own inbox
                Row(
                    Modifier.padding(top = 4.dp).juicy(c.grape, squish = 0.95f).clip(RoundedCornerShape(999.dp)).background(c.surface)
                        .clickable(role = Role.Button) { openUrl("mailto:contact@notenoodle.app") }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(Brand.Coral))
                    Column {
                        Text("Questions or ideas?", style = Type.label(12, 16), color = c.muted)
                        Text("contact@notenoodle.app", style = Type.strong(), color = c.head)
                    }
                }
            }
        }
        val free: @Composable () -> Unit = {
            Row(
                Modifier.bounceIn(4).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brand.Sunshine).padding(horizontal = 24.dp, vertical = if (tight) 18.dp else 26.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                LensDisc(Brand.Coral, 52.dp, pair = Brand.Sky to Brand.Grape) { }
                Column {
                    Text("Free forever", style = Type.heading(22, 28), color = Brand.InkOnColor)
                    Text("Note Noodle will always be free to use.", style = Type.label(16, 22), color = Brand.InkOnColor)
                }
            }
        }
        if (wide) {
            // Sideways tablet: the bubbles and greeting on the left, the rest on the right.
            Row(Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 24.dp), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
                    back()
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) { bubbles(Modifier.fillMaxSize(), maxHeight) }
                    hello()
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically)) {
                    more(Modifier)
                    Box(Modifier.height(8.dp))
                    free()
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = if (tight) 20.dp else 28.dp),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                back()
                // the bubbles grow into whatever height is spare, so there is no gap anywhere; only if the
                // words do not fit even with small bubbles does the page fall back to scrolling them
                var bh by remember { mutableStateOf(bubbleH) }
                var overflow by remember { mutableStateOf(false) }
                if (overflow) {
                    bubbles(Modifier.height(bubbleH), bubbleH)
                    hello()
                    // the extra lines scroll if a small phone runs out of room
                    more(Modifier.weight(1f).verticalScroll(rememberScrollState()))
                    free()
                } else {
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    bubbles(Modifier.height(bh), bh)
                    SpareRoom({ px ->
                        val next = bh + with(density) { px.toDp() }
                        if (next < 72.dp) overflow = true else bh = next.coerceAtMost(320.dp)
                    }, gap = gap, bottom = { free() }) {
                        hello(); more(Modifier)
                    }
                }
            }
        }
    }
}

