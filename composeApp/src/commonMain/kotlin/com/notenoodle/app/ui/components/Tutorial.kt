package com.notenoodle.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.notenoodle.app.AppState
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors

/** Every first-time notice's key, so Settings can bring them all back. */
val TUTORIAL_KEYS = listOf("intervalsIntro", "takeYourTime", "replayHint", "tutPiano", "tutAuto", "askReminders", "askAutoReminders", "tutMelodies", "tutMelodyPlay", "helpButton", "lessonsButton")

/**
 * A short "what is this" card shown the first time a screen opens. [key] is remembered once it is dismissed;
 * Settings → Show tutorials again clears it.
 */
@Composable
fun TutorialPopup(
    state: AppState,
    key: String,
    title: String,
    lines: List<String>,
    accent: Color,
    button: String = "Got it",
    /** A second, quieter choice under the main button ("No thanks"). */
    secondary: String? = null,
    /** Runs after the card closes: [yes] is true for the main button. */
    onClose: (yes: Boolean) -> Unit = {},
    icon: @Composable (Color) -> Unit,
) {
    val seen = remember(key) { state.hasSeen(key) }
    if (seen) return
    var open by remember(key) { mutableStateOf(true) }
    val c = colors
    Leaving(open) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().fadeIn().background(c.scrim).clickable(enabled = false) {})
        val wide = maxWidth > maxHeight * 1.15f
        Column(
            Modifier.align(if (wide) Alignment.Center else Alignment.BottomCenter).padding(16.dp).popIn()
                .fillMaxWidth().widthIn(max = 520.dp).heightIn(max = maxHeight)
                .clip(RoundedCornerShape(28.dp)).background(c.surface)
                .verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LensDisc(accent, 80.dp, Modifier.bounceIn(2, 40.dp)) { fg -> icon(fg) }
            Text(title, Modifier.bounceIn(3), style = Type.heading(), color = c.head, textAlign = TextAlign.Center)
            lines.forEachIndexed { i, t ->
                Text(t, Modifier.bounceIn(4 + i), style = if (i == 0) Type.body(16, 24) else Type.body(15, 22), color = if (i == 0) c.ink else c.muted, textAlign = TextAlign.Center)
            }
            PrimaryButton(button, Modifier.fillMaxWidth().padding(top = 4.dp).bounceIn(6), 56.dp) { state.markSeen(key); open = false; onClose(true) }
            if (secondary != null) {
                PillButton(secondary, Modifier.fillMaxWidth().bounceIn(7), 48.dp, background = c.track) { state.markSeen(key); open = false; onClose(false) }
            }
        }
    }
    }
}
