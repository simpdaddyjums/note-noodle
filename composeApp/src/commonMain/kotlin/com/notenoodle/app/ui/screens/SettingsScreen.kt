package com.notenoodle.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.notenoodle.app.AppState
import com.notenoodle.app.model.Instrument
import com.notenoodle.app.model.LabelMode
import com.notenoodle.app.model.Look
import com.notenoodle.app.model.NoteGap
import com.notenoodle.app.ui.components.BackIcon
import com.notenoodle.app.ui.components.Card
import com.notenoodle.app.ui.components.LockIcon
import com.notenoodle.app.ui.components.Pill
import com.notenoodle.app.ui.components.PillButton
import com.notenoodle.app.ui.components.PinnedBack
import com.notenoodle.app.ui.components.RoundIconButton
import com.notenoodle.app.ui.components.SectionHeading
import com.notenoodle.app.ui.components.Segmented
import com.notenoodle.app.ui.components.SwitchRow
import com.notenoodle.app.ui.components.bounceIn
import com.notenoodle.app.ui.components.dim
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.SOLID
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors
import kotlinx.coroutines.delay

@Composable
fun SettingsScreen(state: AppState) {
    val c = colors
    val s = state.settings
    var confirmReset by remember { mutableStateOf(false) }
    var tutorialsBack by remember { mutableStateOf(false) }
    var confirmDefaults by remember { mutableStateOf(false) }
    LaunchedEffect(confirmReset) { if (confirmReset) { delay(4000); confirmReset = false } }
    LaunchedEffect(confirmDefaults) { if (confirmDefaults) { delay(4000); confirmDefaults = false } }

    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        Row(Modifier.bounceIn(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            RoundIconButton(Brand.Lilac, "Back to home", onClick = { state.pop() }) { BackIcon() }
            Text("Settings", style = Type.title(), color = c.head)
        }

        Section("Appearance", 1) {
            Card(gap = 8.dp) {
                Segmented(Look.entries, s.look, { it.label }, { v -> state.updateSettings { it.copy(look = v) } }, textSize = 13)
            }
        }

        Section("Piano", 2) {
            Card(padding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp)) {
                SwitchRow("Show note names", s.showNames, { state.updateSettings { it.copy(showNames = !it.showNames) } })
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Label style", style = Type.label())
                    Segmented(LabelMode.entries, s.labelMode, { it.label }, { v -> state.updateSettings { it.copy(labelMode = v) } })
                }
                SwitchRow("Colored keys", s.coloredKeys, { state.updateSettings { it.copy(coloredKeys = !it.coloredKeys) } }, "Each note of the scale gets its own color")
                Row(Modifier.fillMaxWidth().height(20.dp).dim(s.coloredKeys), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(0, 2, 4, 5, 7, 9, 11).forEach { pc -> Box(Modifier.weight(1f).height(20.dp).clip(Pill).background(SOLID.getValue(pc))) }
                }
                SwitchRow("Notes on a staff", s.showStaff, { state.updateSettings { it.copy(showStaff = !it.showStaff) } }, "Writes the notes in music notation too, after each lesson answer, on the interval pages and in Auto mode")
                SwitchRow("Auto-rotate piano", s.autoRotate, { state.updateSettings { it.copy(autoRotate = !it.autoRotate) } }, "Turns the piano sideways when you turn your phone, if rotation lock is off")
            }
        }

        Section("Sound", 3) {
            Card {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Volume", style = Type.label())
                        Text("${s.volume}%", style = Type.label(), color = c.muted)
                    }
                    Slider(
                        value = s.volume.toFloat(),
                        onValueChange = { v -> val vol = (kotlin.math.round(v / 5f) * 5).toInt().coerceIn(0, 100); state.updateSettings { it.copy(volume = vol) } },
                        valueRange = 0f..100f,
                        steps = 19,
                        colors = SliderDefaults.colors(thumbColor = c.grape, activeTrackColor = c.grape, inactiveTrackColor = c.track, activeTickColor = c.grape, inactiveTickColor = c.track),
                        modifier = Modifier.fillMaxWidth().height(40.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Lesson sound", style = Type.label())
                    Segmented(Instrument.pickable, s.instrument, { it.label }, { v -> state.updateSettings { it.copy(instrument = v) } })
                    Text("The sound every lesson plays in. The Piano screen and Auto mode have their own; everything else is the synth.", style = Type.caption(), color = c.muted)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Gap between notes", style = Type.label())
                    Segmented(NoteGap.entries, s.gap, { it.label }, { v -> state.updateSettings { it.copy(gap = v) } })
                }
                SwitchRow("Tune on hold", s.holdArpeggio, { state.updateSettings { it.copy(holdArpeggio = !it.holdArpeggio) } }, "Press and hold anywhere outside a lesson for a short well-known lick on the synth")
                SwitchRow("Startup sound", s.startupSound, { state.updateSettings { it.copy(startupSound = !it.startupSound) } }, "A quick well-known lick when the app opens")
                Column(Modifier.dim(s.startupSound || s.holdArpeggio), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Startup, hold and toy piano volume", style = Type.label())
                        Text("${s.startupVolume}%", style = Type.label(), color = c.muted)
                    }
                    Slider(
                        value = s.startupVolume.toFloat(),
                        onValueChange = { v -> val vol = (kotlin.math.round(v / 5f) * 5).toInt().coerceIn(0, 100); state.updateSettings { it.copy(startupVolume = vol) } },
                        valueRange = 0f..100f,
                        steps = 19,
                        enabled = s.startupSound || s.holdArpeggio,
                        colors = SliderDefaults.colors(thumbColor = c.grape, activeTrackColor = c.grape, inactiveTrackColor = c.track, activeTickColor = c.grape, inactiveTickColor = c.track),
                        modifier = Modifier.fillMaxWidth().height(40.dp),
                    )
                }
            }
        }

        Section("Practice", 4) {
            Card {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Questions per lesson", style = Type.label())
                    Segmented(listOf(5, 10, 20), s.questionsPerLesson, { "$it" }, { v -> state.updateSettings { it.copy(questionsPerLesson = v) } })
                }
                SwitchRow("Auto-play next question", s.autoPlayNext, { state.updateSettings { it.copy(autoPlayNext = !it.autoPlayNext) } }, "Plays the notes as soon as you continue")
                Column(Modifier.dim(s.autoPlayNext), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Default plays for a new question", style = Type.label())
                    Segmented(listOf(1, 2, 3, 4, 5), s.autoRepeats, { "$it" }, { v -> state.updateSettings { it.copy(autoRepeats = v) } }, enabled = s.autoPlayNext)
                    Text("How many times each new question plays on its own. The play button always plays it just once.", style = Type.caption(), color = c.muted)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val unlocked = s.unlockAll
                    PillButton(
                        if (unlocked) "Lock lessons again" else "Unlock all lessons",
                        Modifier.fillMaxWidth(), 48.dp,
                        background = if (unlocked) c.track else Brand.Sunshine,
                        foreground = if (unlocked) c.ink else Brand.InkOnColor,
                        leading = { LockIcon(if (unlocked) c.ink else Brand.InkOnColor, 18.dp, open = unlocked) },
                    ) { state.updateSettings { it.copy(unlockAll = !it.unlockAll) } }
                    Text(
                        if (unlocked) "Every level is open. Your progress is still saved." else "Opens every level and lesson so you can skip ahead.",
                        style = Type.caption(), color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Section("Reset", 5) {
            Card {
                Text("Settings go back to how the app came: light mode, synth sound, note-name labels, 10 questions. Your lesson progress stays.", style = Type.body(14, 20), color = c.muted)
                PillButton(
                    if (confirmDefaults) "Tap again to reset settings" else "Reset settings to default",
                    Modifier.fillMaxWidth(), 48.dp, background = c.track,
                ) {
                    if (confirmDefaults) { state.resetSettings(); confirmDefaults = false } else confirmDefaults = true
                }
                Text("Progress stays on this device. No account or sign-in needed.", style = Type.body(14, 20), color = c.muted)
                PillButton(
                    if (confirmReset) "Tap again to reset everything" else "Reset progress",
                    Modifier.fillMaxWidth(), 48.dp, background = Brand.Coral, foreground = Brand.InkOnColor,
                ) {
                    if (confirmReset) { state.resetProgress(); confirmReset = false } else confirmReset = true
                }
            }
        }

        Section("Tutorials", 6) {
            Card {
                Text("The short first-time pop-ups that explain Interval training, Melodies, Auto mode and the Piano.", style = Type.body(14, 20), color = c.muted)
                PillButton(if (tutorialsBack) "They will show again" else "Show tutorials again", Modifier.fillMaxWidth(), 48.dp, background = c.track) {
                    state.resetTutorials(); tutorialsBack = true
                }
            }
        }

        Section("About", 7) {
            Card(gap = 8.dp) {
                Text("Note Noodle: Interval Ear Training", style = Type.cardTitle(), color = c.head)
                Text("Sounds", style = Type.label())
                Text(
                    "Piano: Salamander Grand Piano by Alexander Holm (CC BY 3.0). Flute: VSCO 2 Community Edition by Versilian Studios (CC0). Guitar: Spanish Classical Guitar from the FreePats project (CC0). Synth is generated in the app. Auto mode voice: made with Kokoro by hexgrad (Apache 2.0). Melodies: public-domain tunes. Fonts: Poppins and Baloo 2 (SIL Open Font License). Clef, sharp and flat shapes: Bravura by Steinberg (SIL Open Font License).",
                    style = Type.caption(), color = c.muted,
                )
            }
        }
    }
    PinnedBack(scroll, Brand.Lilac, "Back to home", title = "Settings") { state.pop() }
    }
}

@Composable
private fun Section(title: String, order: Int, content: @Composable () -> Unit) {
    Column(Modifier.bounceIn(order), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeading(title)
        content()
    }
}
