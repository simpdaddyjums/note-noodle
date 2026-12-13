package com.notenoodle.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The stretchy inside of a card that fills the rest of a screen: [top] sits at the top of the card,
 * [bottom] (the music notation) at the bottom, and any height left over goes between them. Without
 * a [bottom], [top] sits in the middle. [onSpare] hears how much height is left over (negative when
 * the content does not fit); a screen gives that spare to its piano keys, which grow until they reach
 * their usual shape, so the card never ends up mostly empty.
 */
@Composable
fun ColumnScope.SpareRoom(
    onSpare: (Int) -> Unit,
    gap: Dp = 0.dp,
    // the top part floats in the middle of the room left above the bottom part, instead of at the top
    centerTop: Boolean = false,
    bottom: (@Composable ColumnScope.() -> Unit)? = null,
    top: @Composable ColumnScope.() -> Unit,
) {
    var room by remember { mutableIntStateOf(-1) }
    var topH by remember { mutableIntStateOf(-1) }
    var bottomH by remember { mutableIntStateOf(if (bottom == null) 0 else -1) }
    val gapPx = with(androidx.compose.ui.platform.LocalDensity.current) { gap.roundToPx() }
    LaunchedEffect(room, topH, bottomH) {
        if (room >= 0 && topH >= 0 && bottomH >= 0) onSpare(room - topH - bottomH - (if (bottom != null) gapPx else 0))
    }
    Column(Modifier.weight(1f).fillMaxWidth().onSizeChanged { room = it.height }) {
        if (bottom == null || centerTop) Spacer(Modifier.weight(1f))
        Column(Modifier.fillMaxWidth().onSizeChanged { topH = it.height }, verticalArrangement = Arrangement.spacedBy(gap), content = top)
        Spacer(Modifier.weight(1f).then(if (bottom != null) Modifier.heightIn(min = gap) else Modifier))
        if (bottom != null) Column(Modifier.fillMaxWidth().onSizeChanged { bottomH = it.height }, verticalArrangement = Arrangement.spacedBy(gap), content = bottom)
    }
}

/**
 * An end-of-session screen (a score, a summary) that fills any screen: upright, the close button, the
 * header, the middle card and the buttons spread from top to bottom (scrolling only on a very short
 * screen); sideways, the header on the left and the card with the buttons on the right.
 */
@Composable
fun ResultLayout(
    close: @Composable () -> Unit,
    header: @Composable () -> Unit,
    middle: @Composable () -> Unit,
    buttons: @Composable () -> Unit,
) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val fullH = maxHeight
        if (maxWidth > maxHeight * 1.15f) {
            Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                close()
                androidx.compose.foundation.layout.Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Box(Modifier.weight(1f), contentAlignment = androidx.compose.ui.Alignment.Center) { header() }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(20.dp)) { middle(); buttons() }
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = fullH).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) { close(); header(); middle(); buttons() }
        }
    }
}
