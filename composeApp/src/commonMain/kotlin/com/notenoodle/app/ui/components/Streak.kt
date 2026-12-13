package com.notenoodle.app.ui.components

import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors

/** A flame drawn in 24 units: a tip leaning right, a small flicker on the left and a round base. */
private fun flameOuter(s: Float) = Path().apply {
    moveTo(13f * s, 1f * s)
    cubicTo(14.2f * s, 5.5f * s, 20.5f * s, 8.5f * s, 20.5f * s, 14.8f * s)
    cubicTo(20.5f * s, 19.8f * s, 16.8f * s, 23f * s, 12f * s, 23f * s)
    cubicTo(7.2f * s, 23f * s, 3.5f * s, 19.8f * s, 3.5f * s, 15.6f * s)
    cubicTo(3.5f * s, 12.4f * s, 4.8f * s, 10f * s, 6.4f * s, 7.6f * s)
    cubicTo(6.9f * s, 10f * s, 8f * s, 11.4f * s, 9.4f * s, 11.9f * s)
    cubicTo(9.2f * s, 7.8f * s, 10.8f * s, 4.2f * s, 13f * s, 1f * s)
    close()
}

/** The flame's warm core. */
private fun flameInner(s: Float) = Path().apply {
    moveTo(12f * s, 10f * s)
    cubicTo(13.6f * s, 13f * s, 17.6f * s, 14.6f * s, 17.6f * s, 18.2f * s)
    cubicTo(17.6f * s, 21f * s, 15.2f * s, 22.6f * s, 12f * s, 22.6f * s)
    cubicTo(8.8f * s, 22.6f * s, 6.4f * s, 21f * s, 6.4f * s, 18.2f * s)
    cubicTo(6.4f * s, 14.6f * s, 10.4f * s, 13f * s, 12f * s, 10f * s)
    close()
}

/** An orange flame with a sunshine core. Grey when there's no streak going. */
@Composable
fun FlameIcon(size: Dp = 20.dp, lit: Boolean = true) {
    val outer = if (lit) Brand.Orange else colors.line
    val inner = if (lit) Brand.Sunshine else colors.track
    Canvas(Modifier.size(size)) {
        val s = this.size.width / 24f
        drawPath(flameOuter(s), outer)
        drawPath(flameInner(s), inner)
    }
}

/** How many days in a row there's been some practice: "3-day streak · best 5". */
fun streakText(current: Int, longest: Int): String {
    val now = when (current) { 0 -> "Practice today to start a streak"; 1 -> "1-day streak"; else -> "$current-day streak" }
    return if (longest > current && longest > 1) "$now · best $longest" else now
}

/** What the flame says when it's tapped. */
fun streakMessage(current: Int, longest: Int, today: Boolean): String {
    val days = { n: Int -> if (n == 1) "1 day" else "$n days" }
    val now = when {
        current == 0 -> "No streak right now. Practice today to start a new one."
        today -> "${days(current)} in a row. You've practised today, nice work!"
        else -> "${days(current)} in a row. Practice today to keep it going."
    }
    return "$now Your longest streak is ${days(maxOf(longest, current))}."
}

/**
 * The day streak in a 36dp circle, matching the Home "?" button: an orange flame with the day count on its core.
 * Tapping it pops up a short note under it for a few seconds.
 */
@Composable
fun StreakFlame(current: Int, longest: Int, practisedToday: Boolean, modifier: Modifier = Modifier) {
    val c = colors
    var open by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var anchor by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    androidx.compose.runtime.LaunchedEffect(open) { if (open) { kotlinx.coroutines.delay(4000); open = false } }
    val message = streakMessage(current, longest, practisedToday)
    androidx.compose.foundation.layout.Box(
        modifier.size(36.dp).onGloballyPositioned { anchor = it.boundsInRoot() }.juicy(Brand.Orange, squish = 0.9f).clip(androidx.compose.foundation.shape.CircleShape).background(c.surface)
            .clickable(onClickLabel = "Show streak") { open = !open }
            .semantics { contentDescription = streakText(current, longest) },
        contentAlignment = Alignment.Center,
    ) {
        FlameIcon(30.dp, lit = current > 0)
        Text(
            "$current", maxLines = 1,
            color = if (current > 0) com.notenoodle.app.ui.theme.deepShade(Brand.Orange) else c.muted,
            style = Type.label(if (current > 99) 8 else if (current > 9) 10 else 12, 14),
            modifier = Modifier.padding(top = 13.dp),
        )
        // Drawn in the screen's own overlay rather than a system popup, so it sits right under the
        // flame on a scaled-up tablet screen too.
        ShowInOverlay(open) {
            AnchoredPanel(anchor, onDismiss = { open = false }, centered = true, minWidth = 0.dp, maxWidth = 240.dp) {
                Text(
                    message, style = Type.body(14, 20), color = c.ink,
                    modifier = Modifier.popIn()
                        .shadow(8.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(c.surface)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite },
                )
            }
        }
    }
}
