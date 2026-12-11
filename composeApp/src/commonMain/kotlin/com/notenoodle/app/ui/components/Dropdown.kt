package com.notenoodle.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors

/**
 * A pick-one list that stays tidy: the choice sits in one rounded field, and tapping it opens the
 * full list. For long lists (keys, scales, goals); a handful of short choices stays a [Segmented].
 * [title] names the field for screen readers ("Key").
 */
@Composable
fun <T> Dropdown(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onPick: (T) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    /** Optional second line under each choice in the open list. */
    detail: ((T) -> String?)? = null,
) {
    val c = colors
    var open by remember { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 180f else 0f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "chevron")
    Box(modifier) {
        Row(
            Modifier.fillMaxWidth().height(height)
                .juicy(c.grape, squish = 0.96f).clip(Pill).background(c.track)
                .clickable(enabled = enabled, role = Role.DropdownList) { open = true }
                .semantics { contentDescription = title; stateDescription = label(selected) }
                .padding(start = 18.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Swap(selected, Modifier.weight(1f)) { s -> Text(label(s), style = Type.strong(), color = c.ink, maxLines = 1) }
            Chevron(c.ink, Modifier.graphicsLayer { rotationZ = turn })
        }
        // A compact card the width of its longest choice, dropping just under the field.
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            modifier = Modifier.widthIn(min = 150.dp, max = 260.dp).heightIn(max = 340.dp).padding(horizontal = 6.dp),
            offset = DpOffset(0.dp, 6.dp),
            shape = RoundedCornerShape(24.dp),
            containerColor = c.surface,
            shadowElevation = 10.dp,
        ) {
            options.forEach { o ->
                val on = o == selected
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp).heightIn(min = 40.dp).clip(Pill)
                        .background(if (on) c.grape else Color.Transparent)
                        .clickable(role = Role.RadioButton) { open = false; if (!on) onPick(o) }
                        .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    androidx.compose.foundation.layout.Column(Modifier.weight(1f, fill = false)) {
                        Text(label(o), style = Type.label(), color = if (on) Brand.White else c.ink, maxLines = 1)
                        detail?.invoke(o)?.let { Text(it, style = Type.caption(), color = if (on) Brand.White.copy(alpha = 0.85f) else c.muted) }
                    }
                    if (on) CheckIcon(Brand.White, 16.dp)
                }
            }
        }
    }
}

@Composable
private fun Chevron(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(18.dp)) {
        val w = size.width; val h = size.height; val s = w * 0.13f
        drawLine(color, Offset(w * 0.2f, h * 0.38f), Offset(w * 0.5f, h * 0.66f), s, StrokeCap.Round)
        drawLine(color, Offset(w * 0.5f, h * 0.66f), Offset(w * 0.8f, h * 0.38f), s, StrokeCap.Round)
    }
}

/** A time of day with − and + steps of [step] minutes, wrapping around midnight. */
@Composable
fun TimeStepper(title: String, minutes: Int, onChange: (Int) -> Unit, timeLabel: (Int) -> String, step: Int = 15, enabled: Boolean = true) {
    val c = colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = Type.label(), modifier = Modifier.weight(1f))
        PillButton("−", Modifier.width(48.dp).semantics { contentDescription = "Earlier" }, 44.dp, background = c.track, enabled = enabled, horizontalPadding = 0.dp) { onChange((minutes - step).mod(24 * 60)) }
        Swap(minutes, Modifier.width(92.dp), contentAlignment = Alignment.Center) { m ->
            Text(timeLabel(m), style = Type.strong(), color = c.ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        PillButton("+", Modifier.width(48.dp).semantics { contentDescription = "Later" }, 44.dp, background = c.track, enabled = enabled, horizontalPadding = 0.dp) { onChange((minutes + step).mod(24 * 60)) }
    }
}
