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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Constraints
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
    var anchor by remember { mutableStateOf<Rect?>(null) }
    val turn by animateFloatAsState(if (open) 180f else 0f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "chevron")
    Box(modifier) {
        Row(
            Modifier.fillMaxWidth().height(height)
                .onGloballyPositioned { anchor = it.boundsInRoot() }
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
        // A card the width of the field, dropping just under it. It is drawn in
        // the screen's own overlay (not a system popup), so it scales with the screen and taps land on
        // the right choice on a tablet too.
        val host = LocalOverlayHost.current
        ShowInOverlay(open) {
            // the list is as wide as the field, so it doesn't look stranded under a wide field on a tablet
            val fieldW = with(androidx.compose.ui.platform.LocalDensity.current) { (anchor?.width ?: 0f).toDp() }
            AnchoredPanel(anchor, onDismiss = { open = false }, minWidth = fieldW, maxWidth = maxOf(260.dp, fieldW)) {
                androidx.compose.foundation.layout.Column(
                    Modifier.popIn().shadow(10.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp)).background(c.surface)
                        .verticalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 8.dp),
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
    }
}

/** Shows [panel] in the screen's overlay while [open] (or as a system popup-free no-op without one). */
@Composable
fun ShowInOverlay(open: Boolean, panel: @Composable () -> Unit) {
    val host = LocalOverlayHost.current
    val panelNow by rememberUpdatedState(panel)
    DisposableEffect(open, host) {
        if (open && host != null) {
            val shown: @Composable () -> Unit = { panelNow() }
            host.content = shown
            onDispose { if (host.content === shown) host.content = null }
        } else onDispose { }
    }
}

/**
 * Where a screen draws its floating panels (the dropdown lists). It sits over the whole screen, in the
 * same layout and scale as the screen, which a system popup does not on a scaled-up tablet screen.
 */
class OverlayHost {
    var content by mutableStateOf<(@Composable () -> Unit)?>(null)
    internal var origin by mutableStateOf(Offset.Zero)
}

val LocalOverlayHost = staticCompositionLocalOf<OverlayHost?> { null }

/** Fills its parent and shows whatever panel is open. Put it last in a screen's box. */
@Composable
fun OverlayLayer(host: OverlayHost) {
    Box(Modifier.fillMaxSize().onGloballyPositioned { host.origin = it.positionInRoot() }) {
        host.content?.invoke()
    }
}

/**
 * A floating card placed under [anchor] (a rectangle in root coordinates), or above it when there is no
 * room below; [centered] lines its middle up with the anchor's. A tap anywhere else calls [onDismiss].
 */
@Composable
fun AnchoredPanel(anchor: Rect?, onDismiss: () -> Unit, centered: Boolean = false, minWidth: Dp = 150.dp, maxWidth: Dp = 260.dp, card: @Composable () -> Unit) {
    val host = LocalOverlayHost.current ?: return
    val a = (anchor ?: return).translate(-host.origin)
    Layout(
        modifier = Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onDismiss() } },
        content = { Box(Modifier.pointerInput(Unit) { detectTapGestures { } }) { card() } },   // a tap on the card itself doesn't close it
    ) { measurables, constraints ->
        val w = constraints.maxWidth; val h = constraints.maxHeight
        val gap = 6.dp.roundToPx(); val edge = 8.dp.roundToPx()
        val below = h - a.bottom.toInt() - gap - edge
        val above = a.top.toInt() - gap - edge
        val room = maxOf(below, above).coerceAtLeast(120.dp.roundToPx())
        val p = measurables.first().measure(
            Constraints(
                minWidth = minOf(minWidth.roundToPx(), w), maxWidth = minOf(maxWidth.roundToPx(), w - 2 * edge).coerceAtLeast(0),
                maxHeight = minOf(340.dp.roundToPx(), room),
            ),
        )
        val left = if (centered) (a.center.x - p.width / 2f).toInt() else a.left.toInt()
        val x = left.coerceIn(edge, (w - p.width - edge).coerceAtLeast(edge))
        val y = if (p.height <= below || below >= above) a.bottom.toInt() + gap else a.top.toInt() - gap - p.height
        layout(w, h) { p.place(x, y.coerceAtLeast(edge)) }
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
