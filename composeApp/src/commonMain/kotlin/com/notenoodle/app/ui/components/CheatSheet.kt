package com.notenoodle.app.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.notenoodle.app.audio.Player
import com.notenoodle.app.model.INTERVAL_INFO
import com.notenoodle.app.model.Instrument
import com.notenoodle.app.model.semiNote
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors
import com.notenoodle.app.ui.theme.solidFor

/**
 * The interval cheat sheet: one card per interval in [semis] with its name, a song that starts
 * with it, what to listen for, and a play button. Shown as a sheet over the current screen.
 */
@Composable
fun CheatSheet(
    visible: Boolean,
    semis: List<Int>,
    player: Player,
    instrument: Instrument,
    reverse: Boolean = false,
    subtitle: String,
    onClose: () -> Unit,
) {
    val c = colors
    // The dimmed backdrop fades in while the sheet springs up from the bottom, and its cards bounce in one by one.
    androidx.compose.animation.AnimatedVisibility(visible, enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180)), exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160))) {
        Box(Modifier.fillMaxSize().dimsEdges().background(c.scrim).clickable(role = Role.Button, onClick = onClose))
    }
    androidx.compose.animation.AnimatedVisibility(
        visible,
        enter = androidx.compose.animation.slideInVertically(androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 380f)) { it } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(120)),
        exit = androidx.compose.animation.slideOutVertically(androidx.compose.animation.core.tween(200)) { it } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200)),
    ) {
    Box(Modifier.fillMaxSize().padding(top = 48.dp), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().fillMaxHeight().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(c.canvas)
                .clickable(enabled = false) {}.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(Brand.Sunshine), contentAlignment = Alignment.Center) { SheetIcon(Brand.Grape, 22.dp) }
                Column(Modifier.weight(1f)) {
                    Text("Cheat sheet", style = Type.heading(), color = c.head)
                    Text(subtitle, style = Type.caption(), color = c.muted)
                }
                RoundIconButton(c.surface, "Close cheat sheet", 44.dp, onClick = onClose) { CloseIcon(c.ink, 18.dp) }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                semis.sorted().forEachIndexed { i, s ->
                    val info = INTERVAL_INFO.getValue(s)
                    val note = semiNote(s)
                    val pair = when {
                        s == 0 -> "C and C"
                        s == 12 -> if (reverse) "High C down to C" else "C up to the next C"
                        reverse -> "$note down to C"
                        else -> "C up to $note"
                    }
                    Card(modifier = Modifier.bounceIn(2 + i), gap = 6.dp, padding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(16.dp).clip(CircleShape).background(solidFor(s)))
                            Column(Modifier.weight(1f)) {
                                Text(info.name, style = Type.cardTitle())
                                Text("$pair · ${if (s == 0) "no" else s.toString()} half step${if (s == 1) "" else "s"}", style = Type.caption(), color = c.muted)
                            }
                            RoundIconButton(c.grape, "Play ${info.name}", 44.dp, onClick = { player.playPair(s, reverse, 0, instrument) }, tapSound = false) { PlayIcon(Brand.White, 18.dp) }
                        }
                        Row { Text("Sounds like: ", style = Type.label(13, 20)); Text(info.like, style = Type.body(13, 20), color = c.muted, modifier = Modifier.weight(1f)) }
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.track).padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(info.focus, style = Type.body(13, 20))
                        }
                    }
                }
                Box(Modifier.height(4.dp))
            }
        }
    }
    }
}

/** The little round book button that opens the sheet. */
@Composable
fun CheatSheetButton(onClick: () -> Unit) {
    RoundIconButton(Brand.Sunshine, "Open the interval cheat sheet", 44.dp, onClick = onClick) { SheetIcon(Brand.Grape, 20.dp) }
}
