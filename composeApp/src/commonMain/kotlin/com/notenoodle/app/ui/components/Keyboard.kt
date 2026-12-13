package com.notenoodle.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.notenoodle.app.model.hasBlackAbove
import com.notenoodle.app.model.isWhiteKey
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors

enum class Badge { RIGHT, WRONG }

data class WhiteKey(
    val color: Color,
    val label: String? = null,
    val enabled: Boolean = true,
    val badge: Badge? = null,
    val description: String = "",
    val onPress: (() -> Unit)? = null,
    val onRelease: (() -> Unit)? = null,
)

/** A black key drawn between white key [afterIndex] and the next one. */
data class BlackKey(
    val afterIndex: Int,
    val color: Color,
    val description: String = "",
    /** Optional two-line label, e.g. "C♯" over "D♭". */
    val label: Pair<String, String>? = null,
    val onPress: (() -> Unit)? = null,
    val onRelease: (() -> Unit)? = null,
    /** One short label ("♭3", "E♭", "Me"), for a black key that is an answer in a lesson. */
    val text: String? = null,
    val badge: Badge? = null,
)

/**
 * A row of white keys in a grape frame with black keys floating above the gaps.
 * Sizes: 4dp gaps, black keys 62% as wide and 58% as tall as the whites,
 * outer corners 18dp so they sit inside the 28dp frame.
 */
@Composable
fun Keyboard(
    whites: List<WhiteKey>,
    blacks: List<BlackKey>,
    modifier: Modifier = Modifier,
    height: Dp = 232.dp,
    frameRadius: Dp = 28.dp,
    framePadding: Dp = 10.dp,
    badgeTop: Dp = 88.dp,
    /** Put the answer badges just below the black keys, whatever height the keys end up (overrides [badgeTop]). */
    badgeBelowBlacks: Boolean = false,
    /** Ignore [height] and fill whatever height the parent gives (landscape piano). */
    fillHeight: Boolean = false,
    /**
     * Let a finger slide from key to key (a glissando), each pointer on its own. Off in lessons,
     * where one deliberate tap is the answer and a slip should not count as one.
     */
    glide: Boolean = false,
    /** The MIDI note of the first white key, so a MIDI keyboard's notes land on the right keys. */
    midiStart: Int = 60,
    /** Plays or stops any MIDI note exactly, even one off screen (the Piano screen). */
    midiAnyNote: ((Int, Boolean) -> Unit)? = null,
) {
    val c = colors
    RegisterHardwareKeys(whites, blacks, midiStart, midiAnyNote)   // a connected computer or MIDI keyboard plays these keys too
    Box(modifier.clip(RoundedCornerShape(frameRadius)).background(c.grape).padding(framePadding)) {
        BoxWithConstraints(Modifier.fillMaxWidth().then(if (fillHeight) Modifier.fillMaxHeight() else Modifier.height(height))) {
            val n = whites.size.coerceAtLeast(1)
            val gap = 4.dp
            val w = (maxWidth - gap * (n - 1)) / n
            val bw = w * 0.62f
            val bh = maxHeight * 0.58f
            val outer = frameRadius - framePadding
            val whitesNow = rememberUpdatedState(whites)
            val blacksNow = rememberUpdatedState(blacks)
            val glideMod = if (!glide) Modifier else Modifier.pointerInput(w, bh) {
                val wPx = w.toPx(); val gPx = gap.toPx(); val bwPx = bw.toPx(); val bhPx = bh.toPx()
                // Black keys sit on top, so test them first; a key is encoded as its white index, or
                // -(black index + 1). Only keys that can play are hit.
                fun hit(p: Offset): Int? {
                    if (p.y < 0f || p.y > size.height) return null
                    if (p.y <= bhPx) blacksNow.value.forEachIndexed { j, b ->
                        val left = (wPx + gPx) * (b.afterIndex + 1) - gPx / 2 - bwPx / 2
                        if (b.onPress != null && p.x >= left && p.x <= left + bwPx) return -(j + 1)
                    }
                    val i = (p.x / (wPx + gPx)).toInt()
                    val k = whitesNow.value.getOrNull(i) ?: return null
                    return if (k.enabled && k.onPress != null && p.x >= 0f) i else null
                }
                fun press(k: Int) { if (k >= 0) whitesNow.value.getOrNull(k)?.onPress?.invoke() else blacksNow.value.getOrNull(-k - 1)?.onPress?.invoke() }
                fun release(k: Int) { if (k >= 0) whitesNow.value.getOrNull(k)?.onRelease?.invoke() else blacksNow.value.getOrNull(-k - 1)?.onRelease?.invoke() }
                val current = HashMap<PointerId, Int>()
                try {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            for (ch in event.changes) {
                                val key = if (ch.pressed) hit(ch.position) else null
                                val prev = current[ch.id]
                                if (key == prev) continue
                                prev?.let { release(it) }
                                if (key == null) current.remove(ch.id) else { current[ch.id] = key; press(key) }
                            }
                        }
                    }
                } finally {
                    current.values.forEach { release(it) }
                }
            }
            Box(Modifier.fillMaxSize().then(glideMod)) {
            Row(Modifier.fillMaxWidth().fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                whites.forEachIndexed { i, k ->
                    val shape = RoundedCornerShape(
                        topStart = if (i == 0) outer else 8.dp,
                        topEnd = if (i == n - 1) outer else 8.dp,
                        bottomEnd = outer, bottomStart = outer,
                    )
                    Box(
                        Modifier.width(w).fillMaxHeight()
                            .then(if (k.enabled && k.onPress != null) Modifier.juicy(k.color, squish = 0.96f, squishAlways = true, fade = false) else Modifier)
                            .clip(shape).background(k.color).keyPress(k.enabled, k.description, k.onPress, k.onRelease, pointer = !glide),
                    ) {
                        if (k.label != null) WhiteLabel(k.label, k.color, Modifier.align(Alignment.BottomCenter))
                        if (k.badge != null) {
                            val right = k.badge == Badge.RIGHT
                            Box(
                                Modifier.align(Alignment.TopCenter).padding(top = if (badgeBelowBlacks) bh + 8.dp else badgeTop).size(28.dp).clip(CircleShape)
                                    .background(if (right) Brand.White else Brand.InkOnColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (right) CheckIcon(Brand.InkOnColor, 16.dp, stroke = 0.14f) else CloseIcon(Brand.White, 14.dp)
                            }
                        }
                    }
                }
            }
            blacks.forEach { b ->
                val left = (w + gap) * (b.afterIndex + 1) - gap / 2 - bw / 2
                Box(
                    Modifier.offset(x = left).width(bw).height(bh)
                        .then(if (b.onPress != null) Modifier.juicy(Brand.Lilac, squish = 0.96f, squishAlways = true, fade = false) else Modifier)
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomEnd = 12.dp, bottomStart = 12.dp))
                        .background(b.color)
                        .keyPress(b.onPress != null, b.description, b.onPress, b.onRelease, pointer = !glide),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    if (b.badge != null) {
                        val right = b.badge == Badge.RIGHT
                        Box(
                            Modifier.align(Alignment.TopCenter).padding(top = 8.dp).size(20.dp).clip(CircleShape)
                                .background(if (right) Brand.White else Brand.InkOnColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (right) CheckIcon(Brand.InkOnColor, 12.dp, stroke = 0.16f) else CloseIcon(Brand.White, 10.dp)
                        }
                    }
                    if (b.text != null) BlackLabel(listOf(b.text))
                    if (b.label != null) BlackLabel(listOf(b.label.first, b.label.second))
                }
            }
            }
        }
    }
}

/** A note name on a natural: white heading letters with a soft shadow, or ink on a plain key. */
@Composable
private fun WhiteLabel(text: String, key: Color, modifier: Modifier) {
    val plain = key.luminance() > 0.72f
    Text(
        text, modifier.padding(bottom = 12.dp),
        style = Type.heading(size = if (text.length > 2) 14 else 20, line = 22).copy(
            shadow = if (plain) null else androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.18f), Offset(0f, 2f), 4f),
        ),
        color = if (plain) Brand.InkOnColor else Brand.White, textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
    )
}

/** A note name on a sharp or flat key: one or two lines of white heading letters. */
@Composable
private fun BlackLabel(lines: List<String>) {
    val two = lines.size > 1
    androidx.compose.foundation.layout.Column(Modifier.padding(bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        lines.forEach { Text(it, style = Type.heading(size = if (two) 11 else 13, line = 14), color = Brand.White, maxLines = 1, softWrap = false) }
    }
}

@Composable
private fun Modifier.keyPress(enabled: Boolean, description: String, onPress: (() -> Unit)?, onRelease: (() -> Unit)? = null, pointer: Boolean = true): Modifier {
    // The callbacks are read through state holders and the gesture is keyed on nothing, so a
    // recomposition mid-press (the key lighting up) cannot restart the handler and lose the release.
    val press = rememberUpdatedState(onPress)
    val release = rememberUpdatedState(onRelease)
    val base = semantics {
        contentDescription = description
        role = Role.Button
        if (!enabled || onPress == null) disabled()
        onClick { press.value?.invoke(); release.value?.invoke(); true }
    }
    if (!enabled || onPress == null || !pointer) return base
    return base.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            press.value?.invoke()
            try {
                // stay until this pointer lifts, whatever the scroll container does with the moves
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.changes.all { !it.pressed }) break
                }
            } finally {
                release.value?.invoke()
            }
        }
    }
}

/** Which of the given white-key midis have a black key right above them (and are not the last key). */
fun blackPositions(whiteMidis: List<Int>, topMidi: Int = 108): List<Pair<Int, Int>> =
    whiteMidis.dropLast(1).mapIndexedNotNull { j, m -> if (hasBlackAbove(m) && m + 1 <= topMidi) j to (m + 1) else null }

/** A tiny 88-key overview with a window showing the keys currently on screen. */
@Composable
fun MiniKeyboard(
    whiteMidis: List<Int>,
    startIndex: Int,
    count: Int,
    keyColor: (Int) -> Color,
    onPick: (fraction: Float) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
) {
    val c = colors
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(c.grape).padding(4.dp)) {
        Canvas(
            Modifier.fillMaxWidth().height(height).pointerInput(count) {
                detectTapGestures { onPick(it.x / size.width) }
            }.pointerInput(count) {
                detectHorizontalDragGestures { change, _ -> onPick(change.position.x / size.width) }
            }.semantics { contentDescription = "Slide along the 88-key keyboard" },
        ) {
            val n = whiteMidis.size
            val g = 1.dp.toPx()
            val mw = (size.width - g * (n - 1)) / n
            val mbw = mw * 0.66f
            val mbh = size.height * 0.6f
            val small = CornerRadius(1.5.dp.toPx())
            val outer = CornerRadius(6.dp.toPx())          // matches the frame's 10dp corner minus its 4dp padding
            whiteMidis.forEachIndexed { i, m ->
                val inView = i >= startIndex && i < startIndex + count
                val x = i * (mw + g)
                val color = if (inView) keyColor(m) else c.whiteKey
                val rect = androidx.compose.ui.geometry.Rect(Offset(x, 0f), Size(mw, size.height))
                // The end keys follow the curve of the frame; the ones in between stay nearly square.
                val rr = androidx.compose.ui.geometry.RoundRect(
                    rect,
                    topLeft = if (i == 0) outer else small,
                    topRight = if (i == n - 1) outer else small,
                    bottomRight = if (i == n - 1) outer else small,
                    bottomLeft = if (i == 0) outer else small,
                )
                drawPath(androidx.compose.ui.graphics.Path().apply { addRoundRect(rr) }, color)
            }
            whiteMidis.dropLast(1).forEachIndexed { i, m ->
                if (hasBlackAbove(m)) {
                    val x = (i + 1) * (mw + g) - g / 2 - mbw / 2
                    val inView = i >= startIndex && i + 1 < startIndex + count
                    drawRect(if (inView) keyColor(m + 1) else c.blackKey, Offset(x, 0f), Size(mbw, mbh))
                }
            }
            val wl = startIndex * (mw + g) - 3.dp.toPx()
            val ww = count * (mw + g) - g + 6.dp.toPx()
            drawRoundRect(Brand.Sunshine.copy(alpha = 0.18f), Offset(wl, -6.dp.toPx()), Size(ww, size.height + 12.dp.toPx()), CornerRadius(8.dp.toPx()))
            drawRoundRect(Brand.Sunshine, Offset(wl, -6.dp.toPx()), Size(ww, size.height + 12.dp.toPx()), CornerRadius(8.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
        }
    }
}

/** All 52 white keys of an 88-key piano, A0 (MIDI 21) to C8 (MIDI 108). */
val WHITE_MIDIS: List<Int> = (21..108).filter { isWhiteKey(it) }
