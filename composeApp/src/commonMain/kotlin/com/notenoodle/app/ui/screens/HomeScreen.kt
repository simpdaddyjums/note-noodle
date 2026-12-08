package com.notenoodle.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.notenoodle.app.ui.components.SparkleState
import com.notenoodle.app.ui.components.HOLD_MS
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.cos
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import com.notenoodle.app.audio.steps
import com.notenoodle.app.model.Instrument
import com.notenoodle.app.model.MIDDLE_C
import com.notenoodle.app.model.SEMIS
import com.notenoodle.app.ui.components.LocalSparkles
import com.notenoodle.app.ui.components.rootBounds
import com.notenoodle.app.ui.components.TwistLogo
import com.notenoodle.app.ui.components.FloatingBubbles
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.notenoodle.app.AppState
import com.notenoodle.app.Screen
import com.notenoodle.app.ui.components.juicy
import com.notenoodle.app.ui.components.LocalTapSound
import com.notenoodle.app.ui.components.PillButton
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors

private const val ENTER_START_MS = 250L

@Composable
fun HomeScreen(state: AppState) {
    val c = colors
    val sparkles = LocalSparkles.current
    // On the first Home of this launch, seven pieces bounce up one after another, each with
    // the next note of the C major scale; the high C lands with the last card.
    val play = remember { state.consumeLaunchIntro() }
    val anims = remember { List(9) { Animatable(1f) } }
    val logoProgress = remember { Animatable(if (play) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (play) logoProgress.animateTo(1f, tween(1500, easing = LinearEasing))   // the shaping happens inside the drawing
    }
    val rects = remember { Array<androidx.compose.ui.geometry.Rect?>(9) { null } }
    val cardColors = listOf(Brand.Sunshine, Brand.Coral, Brand.Mint, Brand.Sky)
    LaunchedEffect(Unit) {
        if (!play) {
            // back from another screen: everything settles in lightly, top to bottom
            anims.forEachIndexed { i, a -> launch { delay(45L * i); a.animateTo(0f, spring(dampingRatio = 0.58f, stiffness = 380f)) } }
            return@LaunchedEffect
        }
        val inst = state.tapMusic.nextInstrument()
        // A short well-known tune opens the app (see Licks.kt) on the synth; the pieces bounce in alongside it.
        val lick = state.tapMusic.launchLick()
        state.rememberLaunchMode()
        state.player.awaitLoaded(inst, 48..84)
        delay(ENTER_START_MS)
        if (state.settings.startupSound) state.player.playSequence(lick.steps(), inst, level = state.settings.startupVolumeFraction)
        anims.forEachIndexed { i, a ->
            launch { delay(110L * i); a.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = 220f)) }
        }
    }
    fun Modifier.enter(i: Int): Modifier = this
        .onGloballyPositioned { if (it.isAttached) rects[i] = it.rootBounds() }
        .graphicsLayer {
            val v = anims[i].value
            translationY = v * (if (play) 160.dp else 28.dp).toPx()
            alpha = (1f - v * 1.2f).coerceIn(0f, 1f)
            if (!play) { val s = 1f - 0.04f * v; scaleX = s; scaleY = s }
        }

    // Everything fits on one screen: the hero and the cards take whatever height is left after the
    // title, shrinking on short screens and growing (to a cap) on tall ones.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val h = maxHeight
        if (maxWidth > maxHeight * 1.15f) {
            // Sideways tablet: the brand, hero and title on the left, the five cards filling the right.
            val padV = 24.dp
            val gapCards = 14.dp
            val cardH = ((h - padV * 2 - gapCards * 4) / 5).coerceIn(56.dp, 120.dp)
            Row(Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = padV), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    BrandRow(state, logoProgress.value, Modifier.enter(8))
                    val tapSound = LocalTapSound.current
                    Box(Modifier.enter(0)) {
                        HeroCard(
                            state.player.sounding, (h * 0.34f).coerceIn(120.dp, 260.dp),
                            onNote = { midi -> state.player.noteLit(Instrument.PLAYFUL, midi, level = state.settings.startupVolumeFraction) },
                            onHold = { tapSound?.hold?.invoke() },
                            sparkles = sparkles,
                        )
                    }
                    Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Train your ear", style = Type.display(56, 62), color = c.head, textAlign = TextAlign.Center, modifier = Modifier.enter(1))
                        Text("Hear an interval, then find it on the piano.", style = Type.body(18, 26), color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.enter(2))
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gapCards, Alignment.CenterVertically)) {
                    val cardText = if (cardH < 76.dp) 20 else 24
                    Box(Modifier.enter(3)) { NavCard("Interval training", Brand.Coral, cardH, cardText, { state.push(Screen.Lessons) }) { HeadphonesIcon() } }
                    Box(Modifier.enter(4)) { NavCard("Melodies", Brand.Sunshine, cardH, cardText, { state.push(Screen.Melodies) }) { NotesIcon() } }
                    Box(Modifier.enter(5)) { NavCard("Auto mode", Brand.Mint, cardH, cardText, { state.push(Screen.Auto) }) { AutoIcon() } }
                    Box(Modifier.enter(6)) { NavCard("Piano", Brand.Sky, cardH, cardText, { state.push(Screen.Piano) }) { PianoIcon() } }
                    Box(Modifier.enter(7)) { NavCard("Settings", Brand.Lilac, cardH, cardText, { state.push(Screen.Settings) }) { GearIcon() } }
                }
            }
            return@BoxWithConstraints
        }
        val titleBlock = if (h < 800.dp) 96.dp else 110.dp
        val brandH = 40.dp
        val heroH = (h * 0.18f).coerceIn(96.dp, 220.dp)
        val padV = if (h < 700.dp) 16.dp else 24.dp
        val gapCards = if (h < 700.dp) 8.dp else 12.dp
        val fixed = padV * 2 + brandH + heroH + titleBlock + 16.dp * 3 + gapCards * 4
        val cardH = ((h - fixed) / 5).coerceIn(48.dp, 96.dp)
        val cardText = if (cardH < 76.dp) 18 else 22
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = padV),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Brand row: the twist logo swirls in on launch, the name fades up beside it.
            BrandRow(state, logoProgress.value, Modifier.enter(8))
            val tapSound = LocalTapSound.current
            Box(Modifier.enter(0)) {
                HeroCard(
                    state.player.sounding, heroH,
                    onNote = { midi -> state.player.noteLit(Instrument.PLAYFUL, midi, level = state.settings.startupVolumeFraction) },
                    onHold = { tapSound?.hold?.invoke() },
                    sparkles = sparkles,
                )
            }
            Column(Modifier.fillMaxWidth().height(titleBlock), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Train your ear", style = Type.display(if (h < 700.dp) 40 else 48, if (h < 700.dp) 44 else 52), color = c.head, textAlign = TextAlign.Center, modifier = Modifier.enter(1))
                Text("Hear an interval, then find it on the piano.", style = Type.body(), color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.enter(2))
            }
            Column(verticalArrangement = Arrangement.spacedBy(gapCards)) {
                Box(Modifier.enter(3)) { NavCard("Interval training", Brand.Coral, cardH, cardText, { state.push(Screen.Lessons) }) { HeadphonesIcon() } }
                Box(Modifier.enter(4)) { NavCard("Melodies", Brand.Sunshine, cardH, cardText, { state.push(Screen.Melodies) }) { NotesIcon() } }
                Box(Modifier.enter(5)) { NavCard("Auto mode", Brand.Mint, cardH, cardText, { state.push(Screen.Auto) }) { AutoIcon() } }
                Box(Modifier.enter(6)) { NavCard("Piano", Brand.Sky, cardH, cardText, { state.push(Screen.Piano) }) { PianoIcon() } }
                Box(Modifier.enter(7)) { NavCard("Settings", Brand.Lilac, cardH, cardText, { state.push(Screen.Settings) }) { GearIcon() } }
            }
        }
    }
}


/** The logo and name, with the "?" (why intervals matter) and About me buttons on the right. */
@Composable
private fun BrandRow(state: AppState, logo: Float, buttons: Modifier) {
    val c = colors
    Row(Modifier.height(40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TwistLogo(logo, 40.dp)
        Text("Note Noodle", style = Type.heading(20, 28), color = c.head, modifier = Modifier.graphicsLayer { alpha = ((logo - 0.5f) * 2f).coerceIn(0f, 1f) })
        Box(Modifier.weight(1f))
        Row(buttons, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // "Why intervals matter" lives behind this small question mark
            Box(
                Modifier.size(36.dp).juicy(c.grape, squish = 0.9f).clip(androidx.compose.foundation.shape.CircleShape).background(c.surface)
                    .clickable(onClickLabel = "Open") { state.push(Screen.About) }
                    .semantics { contentDescription = "Why intervals matter" },
                contentAlignment = Alignment.Center,
            ) { Text("?", style = Type.heading(18, 22), color = c.head) }
            PillButton("About me", height = 36.dp, background = c.surface, textStyle = Type.label(13, 18),
                leading = { HeartGlyph(Brand.Coral) }, horizontalPadding = 12.dp) { state.push(Screen.AboutMe) }
        }
    }
}

/** Which of the hero's eight bars (C D E F G A B C) a note lights: by scale degree, high Cs on the last bar. */
private fun heroBar(midi: Int): Int? {
    val pc = midi.mod(12)
    if (pc == 0 && midi >= MIDDLE_C + 12) return 7
    // chromatic pitch class -> nearest bar below it, so modal notes light a bar too
    return listOf(0, 0, 1, 1, 2, 3, 3, 4, 4, 5, 5, 6)[pc]
}

@Composable
private fun HeroCard(sounding: Set<Int>, heroH: androidx.compose.ui.unit.Dp, onNote: (Int) -> Unit, onHold: () -> Unit, sparkles: com.notenoodle.app.ui.components.SparkleState?) {
    val c = colors
    val lit = remember(sounding) { sounding.mapNotNull { heroBar(it) }.toSet() }
    val k = heroH / 220.dp                      // the design drew this at 220dp tall; scale everything inside
    Box(Modifier.fillMaxWidth().height(heroH).clip(RoundedCornerShape(32.dp * k.coerceAtLeast(0.7f))).background(c.surface)) {
        FloatingBubbles(sounding, Modifier.fillMaxWidth().height(heroH), scaleY = k, onNote = onNote)
        Box(
            Modifier.align(Alignment.BottomCenter).padding(start = 24.dp * k, end = 24.dp * k, bottom = 24.dp * k).fillMaxWidth().height(96.dp * k)
                .clip(RoundedCornerShape(22.dp * k)).background(c.grape).padding(10.dp * k),
        ) {
            val bars = listOf(Brand.Coral, Brand.Sunshine, Brand.Mint, Brand.Sky, Brand.Lilac, Brand.Orange, Brand.Pink, Brand.Coral)
            Row(Modifier.fillMaxSize().glideBars(bars.size, sparkles, onBar = { i -> onNote(MIDDLE_C + SEMIS[i]) }, onHold = onHold), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                bars.forEachIndexed { i, col ->
                    val shape = RoundedCornerShape(
                        topStart = if (i == 0) 12.dp else 6.dp, topEnd = if (i == bars.lastIndex) 12.dp else 6.dp,
                        bottomEnd = 12.dp, bottomStart = 12.dp,
                    )
                    // A sounding note lifts its bar and brightens it toward white.
                    val on = i in lit
                    val lift by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "bar")
                    val tint = androidx.compose.ui.graphics.lerp(col, Brand.White, 0.45f * lift)
                    Box(
                        Modifier.weight(1f).fillMaxHeight()
                            .graphicsLayer { translationY = -8.dp.toPx() * lift; scaleY = 1f + 0.06f * lift }
                            .clip(shape).background(tint),
                    )
                }
            }
        }
    }
}

@Composable
private fun NavCard(title: String, background: Color, height: androidx.compose.ui.unit.Dp, textSize: Int, onClick: () -> Unit, icon: @Composable () -> Unit) {
    val iconSize = height * 1.2f
    Box(
        Modifier.fillMaxWidth().height(height).juicy(background, squish = 0.94f).clip(RoundedCornerShape(height / 3)).background(background)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(Modifier.align(Alignment.CenterEnd).offset(x = 6.dp, y = (-6).dp).size(iconSize)) { icon() }
        Text(
            title, style = Type.menu(textSize), color = com.notenoodle.app.ui.theme.deepShade(background),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 24.dp, end = iconSize + 16.dp),
        )
    }
}

@Composable
private fun HeartGlyph(color: Color) {
    Canvas(Modifier.size(16.dp)) {
        val s = size.width
        val p = Path().apply {
            moveTo(s * 0.5f, s * 0.9f)
            cubicTo(s * 0.1f, s * 0.6f, s * 0.05f, s * 0.2f, s * 0.3f, s * 0.15f)
            cubicTo(s * 0.42f, s * 0.13f, s * 0.5f, s * 0.25f, s * 0.5f, s * 0.3f)
            cubicTo(s * 0.5f, s * 0.25f, s * 0.58f, s * 0.13f, s * 0.7f, s * 0.15f)
            cubicTo(s * 0.95f, s * 0.2f, s * 0.9f, s * 0.6f, s * 0.5f, s * 0.9f)
            close()
        }
        drawPath(p, color)
    }
}

@Composable
private fun HeadphonesIcon() {
    Canvas(Modifier.fillMaxSize().rotate(10f)) {
        val s = size.width / 120f
        val p = Path().apply {
            moveTo(26 * s, 74 * s); lineTo(26 * s, 60 * s)
            cubicTo(26 * s, 41 * s, 41 * s, 26 * s, 60 * s, 26 * s)
            cubicTo(79 * s, 26 * s, 94 * s, 41 * s, 94 * s, 60 * s); lineTo(94 * s, 74 * s)
        }
        // bubbly: a chunky sky band and two round sunshine ear bubbles with a pink core and a shine
        drawPath(p, Brand.Sky, style = Stroke(13 * s, cap = StrokeCap.Round))
        for (x in listOf(26f, 94f)) {
            drawCircle(Brand.Sunshine, 21 * s, Offset(x * s, 83 * s))
            drawCircle(Brand.Pink, 10 * s, Offset(x * s, 85 * s))
            // shine on the outer rim of the ear bubble, clear of the pink core
            drawCircle(Brand.White, 4 * s, Offset((x - 11) * s, 71 * s))
        }
    }
}

@Composable
private fun PianoIcon() {
    Canvas(Modifier.fillMaxSize().rotate(-12f)) {
        val s = size.width / 120f
        // orange body is the complement of the sky-blue card; white keys, ink black keys
        drawRoundRect(Brand.Orange, Offset(8 * s, 30 * s), Size(104 * s, 66 * s), CornerRadius(18 * s))
        listOf(18, 39, 60, 81).forEach { x -> drawRoundRect(Brand.White, Offset(x * s, 40 * s), Size(18 * s, 46 * s), CornerRadius(6 * s)) }
        listOf(30 to 12, 51 to 12, 93 to 10).forEach { (x, w) -> drawRoundRect(Brand.Grape, Offset(x * s, 40 * s), Size(w * s, 26 * s), CornerRadius(4 * s)) }
        drawCircle(Brand.White, 4 * s, Offset(14 * s, 35 * s))
    }
}

/** Two beamed notes in sunshine yellow, the same centre and reach as the Settings cog. */
@Composable
private fun NotesIcon() {
    Canvas(Modifier.fillMaxSize().rotate(-10f)) {
        val s = size.width / 120f
        val col = Brand.Grape
        drawOval(col, Offset(22 * s, 80 * s), Size(34 * s, 26 * s))
        drawOval(col, Offset(66 * s, 70 * s), Size(34 * s, 26 * s))
        drawRoundRect(col, Offset(47 * s, 34 * s), Size(9 * s, 60 * s), CornerRadius(4 * s))
        drawRoundRect(col, Offset(91 * s, 24 * s), Size(9 * s, 60 * s), CornerRadius(4 * s))
        val beam = Path().apply { moveTo(47 * s, 30 * s); lineTo(100 * s, 18 * s); lineTo(100 * s, 36 * s); lineTo(47 * s, 48 * s); close() }
        drawPath(beam, col)
        drawPath(beam, col, style = Stroke(5 * s, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        // one shine on each note head, on the side away from its stem
        drawCircle(Brand.White, 4 * s, Offset(30 * s, 88 * s)); drawCircle(Brand.White, 4 * s, Offset(74 * s, 78 * s))
    }
}

/** A round raspberry bubble with a sunshine play triangle. */
@Composable
private fun AutoIcon() {
    Canvas(Modifier.fillMaxSize().rotate(-10f)) {
        val s = size.width / 120f
        // same centre and reach as the Settings cog, so the card trims both the same way
        val cx = 60 * s; val cy = 64 * s
        drawCircle(Brand.Raspberry, 44 * s, Offset(cx, cy))
        // one shine on the bubble, well away from the play triangle
        drawCircle(Brand.White, 4 * s, Offset(cx - 28 * s, cy - 28 * s))
        val p = Path().apply { moveTo(cx - 10 * s, cy - 16 * s); lineTo(cx + 17 * s, cy); lineTo(cx - 10 * s, cy + 16 * s); close() }
        drawPath(p, Brand.Sunshine)
        drawPath(p, Brand.Sunshine, style = Stroke(14 * s, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

/** A lit bulb in orange with ink base, tilted like the other card icons. */
@Composable
private fun BulbIcon() {
    Canvas(Modifier.fillMaxSize().rotate(-10f)) {
        val s = size.width / 120f
        val cx = 60 * s; val cy = 52 * s
        // rays
        for (i in 0 until 5) {
            rotate(degrees = -60f + i * 30f, pivot = Offset(cx, cy)) {
                drawRoundRect(Brand.Sunshine, Offset(cx - 3 * s, cy - 50 * s), Size(6 * s, 14 * s), CornerRadius(3 * s))
            }
        }
        drawCircle(Brand.Orange, 28 * s, Offset(cx, cy))
        drawCircle(Brand.Sunshine, 10 * s, Offset(cx - 8 * s, cy - 8 * s))
        drawRoundRect(Brand.Orange, Offset(cx - 13 * s, cy + 20 * s), Size(26 * s, 20 * s), CornerRadius(5 * s))
        drawRoundRect(Brand.InkOnColor, Offset(cx - 14 * s, cy + 38 * s), Size(28 * s, 8 * s), CornerRadius(4 * s))
        drawRoundRect(Brand.InkOnColor, Offset(cx - 11 * s, cy + 48 * s), Size(22 * s, 7 * s), CornerRadius(3.5f * s))
        drawRoundRect(Brand.InkOnColor, Offset(cx - 6 * s, cy + 57 * s), Size(12 * s, 6 * s), CornerRadius(3 * s))
    }
}

@Composable
private fun GearIcon() {
    Canvas(Modifier.fillMaxSize().rotate(12f)) {
        val s = size.width / 120f
        val cx = 60 * s; val cy = 64 * s
        for (i in 0 until 8) {
            rotate(degrees = i * 45f, pivot = Offset(cx, cy)) {
                drawRoundRect(Brand.Raspberry, Offset(50 * s, 18 * s), Size(20 * s, 26 * s), CornerRadius(7 * s))
            }
        }
        drawCircle(Brand.Raspberry, 34 * s, Offset(cx, cy))
        drawCircle(Brand.RaspberryLight, 13 * s, Offset(cx, cy))
        drawCircle(Brand.White, 4 * s, Offset(cx - 16 * s, cy - 16 * s))
    }
}


/**
 * One finger over the toy piano: the bar under it plays, sliding to the next bar plays that one
 * (a glissando), and staying put plays the hold tune, just like holding anywhere else.
 */
private fun Modifier.glideBars(count: Int, sparkles: SparkleState?, onBar: (Int) -> Unit, onHold: () -> Unit): Modifier =
    pointerInput(count, onBar, onHold) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            sparkles?.claim(down.id.value)
            fun barAt(x: Float) = (x / size.width * count).toInt().coerceIn(0, count - 1)
            var bar = barAt(down.position.x)
            onBar(bar)
            val slop = viewConfiguration.touchSlop
            var moved = false; var held = false
            var lastUptime = down.uptimeMillis
            while (true) {
                val waitFor = if (moved || held) Long.MAX_VALUE else (HOLD_MS - (lastUptime - down.uptimeMillis)).coerceAtLeast(1)
                val event = withTimeoutOrNull(waitFor) { awaitPointerEvent() }
                if (event == null) { held = true; onHold(); continue }
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                lastUptime = change.uptimeMillis
                if (!change.pressed) break
                if ((change.position - down.position).getDistance() > slop) moved = true
                val b = barAt(change.position.x)
                if (b != bar) { bar = b; onBar(b) }
            }
        }
    }
