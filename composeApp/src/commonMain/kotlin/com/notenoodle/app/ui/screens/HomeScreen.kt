package com.notenoodle.app.ui.screens

import androidx.compose.foundation.layout.widthIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.notenoodle.app.AppState
import com.notenoodle.app.Screen
import com.notenoodle.app.audio.steps
import com.notenoodle.app.model.Instrument
import com.notenoodle.app.model.MIDDLE_C
import com.notenoodle.app.model.SEMIS
import com.notenoodle.app.ui.components.HOLD_MS
import com.notenoodle.app.ui.components.StreakFlame
import com.notenoodle.app.platform.ReminderAlarms
import com.notenoodle.app.ui.components.TutorialPopup
import com.notenoodle.app.ui.components.LocalSparkles
import com.notenoodle.app.ui.components.LocalTapSound
import com.notenoodle.app.ui.components.NoodleWaves
import com.notenoodle.app.ui.components.PillButton
import com.notenoodle.app.ui.components.SparkleState
import com.notenoodle.app.ui.components.TwistLogo
import com.notenoodle.app.ui.components.juicy
import com.notenoodle.app.ui.components.rootBounds
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val ENTER_START_MS = 250L
/** Upright, Home's column stops at this width (wider than any phone). */
private val HOME_MAX_W = 560.dp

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
        val w = maxWidth
        if (maxWidth > maxHeight * 1.15f) {
            // Sideways tablet: the brand, hero and title on the left, the five cards filling the right.
            val padV = 24.dp
            val gapCards = 14.dp
            val cardH = ((h - padV * 2 - gapCards * 4) / 5).coerceIn(56.dp, 120.dp)
            Row(Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = padV), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    BrandRow(state, logoProgress.value, Modifier.enter(8))
                    val tapSound = LocalTapSound.current
                    // The toy piano and the title sit together in the middle of the space below the brand.
                    Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(36.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.enter(0)) {
                        HeroCard(
                            // a phone's proportions (about 2.6 : 1) for the half-width column
                            state.player.sounding, ((w - 96.dp) / 2 / 2.6f).coerceIn(110.dp, (h * 0.36f).coerceAtLeast(110.dp)),
                            onNote = { midi -> state.player.noteLit(Instrument.PLAYFUL, midi, level = state.settings.startupVolumeFraction) },
                            onHold = { tapSound?.hold?.invoke() },
                            sparkles = sparkles,
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Train your ear", style = Type.display(56, 62), color = c.head, textAlign = TextAlign.Center, modifier = Modifier.enter(1))
                        Text("Hear an interval, then find it on the piano.", style = Type.body(18, 26), color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.enter(2))
                    }
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gapCards, Alignment.CenterVertically)) {
                    val cardText = if (cardH < 76.dp) 20 else 24
                    // hops until it has been tapped once (Settings → Show tutorials again brings it back)
                    var lessonsTapped by remember { mutableStateOf(state.hasSeen(LESSONS_KEY)) }
                    Box(Modifier.enter(3).beckon(!lessonsTapped)) {
                        NavCard("Interval training", Brand.Coral, cardH, cardText, {
                            if (!lessonsTapped) { state.markSeen(LESSONS_KEY); lessonsTapped = true }
                            state.push(Screen.Lessons)
                        }) { HeadphonesIcon() }
                    }
                    Box(Modifier.enter(4)) { NavCard("Auto mode", Brand.Sunshine, cardH, cardText, { state.push(Screen.Auto) }) { AutoIcon() } }
                    Box(Modifier.enter(5)) { NavCard("Melodies", Brand.Mint, cardH, cardText, { state.push(Screen.Melodies) }) { NotesIcon() } }
                    Box(Modifier.enter(6)) { NavCard("Piano", Brand.Sky, cardH, cardText, { state.push(Screen.Piano) }) { PianoIcon() } }
                    Box(Modifier.enter(7)) { NavCard("Settings", Brand.Lilac, cardH, cardText, { state.push(Screen.Settings) }) { GearIcon() } }
                }
            }
            return@BoxWithConstraints
        }
        // a short phone (about 640dp tall) gets a smaller title and toy piano, so all five cards keep their height
        val short = h < 620.dp
        val titleBlock = if (short) 80.dp else if (h < 800.dp) 96.dp else 110.dp
        val brandH = 40.dp
        val padV = if (h < 700.dp) 16.dp else 24.dp
        val gapCards = if (h < 700.dp) 8.dp else 12.dp
        // The toy piano keeps a phone's proportions (about 2.6 : 1) on a wider screen such as an upright
        // tablet, instead of stretching into a flat strip, as long as the cards keep a good height.
        val heroRoom = h - (padV * 2 + brandH + titleBlock + 16.dp * 3 + gapCards * 4) - 72.dp * 5
        // On a wide upright screen (a tablet) the column stops at a comfortable width, so the cards
        // don't turn into long thin strips; they get taller instead.
        val colW = minOf(w, HOME_MAX_W)
        val heroH = maxOf(h * 0.18f, (colW - 48.dp) / 2.6f).coerceAtMost(heroRoom).coerceIn(if (short) 72.dp else 96.dp, 240.dp)
        val fixed = padV * 2 + brandH + heroH + titleBlock + 16.dp * 3 + gapCards * 4
        val cardH = ((h - fixed) / 5).coerceIn(48.dp, if (w > HOME_MAX_W) 120.dp else 96.dp)
        val cardText = if (cardH < 76.dp) 18 else 22
        Column(
            Modifier.align(Alignment.TopCenter).widthIn(max = HOME_MAX_W).fillMaxSize().padding(horizontal = 24.dp, vertical = padV),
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
                Text("Train your ear", style = Type.display(if (short) 34 else if (h < 700.dp) 40 else 48, if (short) 38 else if (h < 700.dp) 44 else 52), color = c.head, textAlign = TextAlign.Center, modifier = Modifier.enter(1))
                Text("Hear an interval, then find it on the piano.", style = if (short) Type.body(14, 20) else Type.body(), color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.enter(2))
            }
            Column(verticalArrangement = Arrangement.spacedBy(gapCards)) {
                // hops until it has been tapped once (Settings → Show tutorials again brings it back)
                var lessonsTapped by remember { mutableStateOf(state.hasSeen(LESSONS_KEY)) }
                Box(Modifier.enter(3).beckon(!lessonsTapped)) {
                    NavCard("Interval training", Brand.Coral, cardH, cardText, {
                        if (!lessonsTapped) { state.markSeen(LESSONS_KEY); lessonsTapped = true }
                        state.push(Screen.Lessons)
                    }) { HeadphonesIcon() }
                }
                Box(Modifier.enter(4)) { NavCard("Auto mode", Brand.Sunshine, cardH, cardText, { state.push(Screen.Auto) }) { AutoIcon() } }
                Box(Modifier.enter(5)) { NavCard("Melodies", Brand.Mint, cardH, cardText, { state.push(Screen.Melodies) }) { NotesIcon() } }
                Box(Modifier.enter(6)) { NavCard("Piano", Brand.Sky, cardH, cardText, { state.push(Screen.Piano) }) { PianoIcon() } }
                Box(Modifier.enter(7)) { NavCard("Settings", Brand.Lilac, cardH, cardText, { state.push(Screen.Settings) }) { GearIcon() } }
            }
        }
        ReminderQuestion(state)
    }
}

/**
 * On first launch, once Home has bounced in: would you like a daily reminder? Off unless you say yes.
 * (Anyone who answered the old Auto mode version isn't asked again; both are in TUTORIAL_KEYS, so a reset clears both.)
 */
@Composable
private fun ReminderQuestion(state: AppState) {
    if (state.hasSeen("askAutoReminders")) return
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(ASK_AFTER_MS); ready = true }
    if (!ready) return
    TutorialPopup(
        state, "askReminders", "Want a daily reminder?",
        listOf(
            "Note Noodle can nudge you each day to practise. A few minutes of interval training or Auto mode is all it takes, and both count toward your daily goal and your streak.",
            "Yes sets one for 6:00 pm with a 5-minute goal. You can change the time and the goal, or turn it off, any time in Settings.",
        ),
        Brand.Sunshine,
        button = "Yes, remind me",
        secondary = "No thanks",
        onClose = { yes ->
            if (yes) {
                state.updateReminders { it.copy(on = true) }
                ReminderAlarms.askForNotifications()
            }
        },
    ) { fg -> BellIcon(fg, 30.dp) }
}

/** Long enough for Home's opening bounce to finish first. */
private const val ASK_AFTER_MS = 2200L


/** The logo and name, with the "?" (why intervals matter) and About me buttons on the right. */
@Composable
private fun BrandRow(state: AppState, logo: Float, buttons: Modifier) {
    val c = colors
    // On narrower phones (most iPhones) the name is a little smaller so "About me" still fits beside the flame.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
    val narrow = maxWidth < NARROW_ROW
    val tiny = maxWidth < TINY_ROW
    Row(Modifier.height(40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TwistLogo(logo, 40.dp)
        Text("Note Noodle", style = if (narrow) Type.heading(18, 26) else Type.heading(20, 28), color = c.head, maxLines = 1, softWrap = false, modifier = Modifier.graphicsLayer { alpha = ((logo - 0.5f) * 2f).coerceIn(0f, 1f) })
        Box(Modifier.weight(1f))
        Row(buttons, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            // the day streak: a flame the size of the "?" button, shown once there has been any practice
            val best = state.longestStreak()
            if (best > 0) StreakFlame(state.streak(), best, state.practisedToday())
            // "Why intervals matter" lives behind this small question mark. It hops until it has been tapped once,
            // across restarts; Settings → Show tutorials again brings the hop back.
            var helpTapped by remember { mutableStateOf(state.hasSeen(HELP_KEY)) }
            Box(
                Modifier.beckon(!helpTapped).size(36.dp).juicy(c.grape, squish = 0.9f).clip(androidx.compose.foundation.shape.CircleShape).background(c.surface)
                    .clickable(onClickLabel = "Open") {
                        if (!helpTapped) { state.markSeen(HELP_KEY); helpTapped = true }
                        state.push(Screen.About)
                    }
                    .semantics { contentDescription = "Why intervals matter" },
                contentAlignment = Alignment.Center,
            ) { Text("?", style = Type.heading(18, 22), color = c.head) }
            if (tiny) {
                // a small phone: just the heart, in a round button like the "?"
                Box(
                    Modifier.size(36.dp).juicy(c.grape, squish = 0.9f).clip(androidx.compose.foundation.shape.CircleShape).background(c.surface)
                        .clickable(onClickLabel = "Open") { state.push(Screen.AboutMe) }
                        .semantics { contentDescription = "About me" },
                    contentAlignment = Alignment.Center,
                ) { HeartGlyph(Brand.Coral) }
            } else PillButton("About me", height = 36.dp, background = c.surface, textStyle = Type.label(13, 18),
                leading = { HeartGlyph(Brand.Coral) }, horizontalPadding = 10.dp) { state.push(Screen.AboutMe) }
        }
    }
    }
}

/** Below this width the top row's name shrinks a little. */
private val NARROW_ROW = 368.dp

/** Below this width "About me" becomes just its heart. */
private val TINY_ROW = 336.dp

/** The hero keyboard's eight bars, C to C. */
private val HERO_BARS = listOf(Brand.Coral, Brand.Sunshine, Brand.Mint, Brand.Sky, Brand.Lilac, Brand.Orange, Brand.Pink, Brand.Coral)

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
    // A connected computer keyboard plays the toy piano too (A S D F … and W E T Y U for the black notes),
    // several keys at once if you like.
    val noteNow = androidx.compose.runtime.rememberUpdatedState(onNote)
    val keyWhites = remember { HERO_BARS.indices.map { i -> com.notenoodle.app.ui.components.WhiteKey(HERO_BARS[i], onPress = { noteNow.value(MIDDLE_C + SEMIS[i]) }) } }
    val keyBlacks = remember {
        listOf(0 to 1, 1 to 3, 3 to 6, 4 to 8, 5 to 10).map { (after, semi) ->
            com.notenoodle.app.ui.components.BlackKey(after, Brand.Grape, onPress = { noteNow.value(MIDDLE_C + semi) })
        }
    }
    com.notenoodle.app.ui.components.RegisterHardwareKeys(keyWhites, keyBlacks)
    val k = heroH / 220.dp                      // laid out at 220dp tall; scale everything inside
    Box(Modifier.fillMaxWidth().height(heroH).clip(RoundedCornerShape(32.dp * k.coerceAtLeast(0.7f))).background(c.surface)) {
        // the two noodles ride above the keyboard, in the strip the keyboard leaves free
        NoodleWaves(
            sounding, { midi -> HERO_BARS[heroBar(midi) ?: 0] },
            Modifier.fillMaxWidth().height(100.dp * k).padding(start = 24.dp * k, end = 24.dp * k, top = 8.dp * k, bottom = 4.dp * k),
            thickness = 15.dp * k,
        )
        Box(
            Modifier.align(Alignment.BottomCenter).padding(start = 24.dp * k, end = 24.dp * k, bottom = 24.dp * k).fillMaxWidth().height(96.dp * k)
                .clip(RoundedCornerShape(22.dp * k)).background(c.grape).padding(10.dp * k),
        ) {
            val bars = HERO_BARS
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

/**
 * A little hop every few seconds, like the card wants a tap: the place to start. It lifts and grows
 * a touch, then lands with a soft bounce. The first hop waits for the home screen's entrance.
 */
@Composable
private fun Modifier.beckon(on: Boolean = true): Modifier {
    val hop = remember { Animatable(0f) }
    LaunchedEffect(on) {
        if (!on) { hop.animateTo(0f, tween(150)); return@LaunchedEffect }
        kotlinx.coroutines.delay(BECKON_FIRST_MS)
        while (true) {
            hop.animateTo(1f, tween(150))
            hop.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = 500f))
            kotlinx.coroutines.delay(BECKON_EVERY_MS)
        }
    }
    return graphicsLayer {
        translationY = -hop.value * 6.dp.toPx()
        val s = 1f + 0.025f * hop.value
        scaleX = s; scaleY = s
    }
}

/** Seen flag for the "?" button; listed in TUTORIAL_KEYS so a tutorial reset brings the hop back. */
private const val HELP_KEY = "helpButton"
/** Seen flag for the "Interval training" card, also in TUTORIAL_KEYS. */
private const val LESSONS_KEY = "lessonsButton"
private const val BECKON_FIRST_MS = 2500L
private const val BECKON_EVERY_MS = 3500L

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
            // shine on the outer rim of the ear bubble, clear of the pink core: a soft arc and a dot
            val r = 16 * s
            drawArc(
                Brand.White.copy(alpha = 0.35f), startAngle = 170f, sweepAngle = 45f, useCenter = false,
                topLeft = Offset(x * s - r, 83 * s - r), size = Size(2 * r, 2 * r), style = Stroke(4 * s, cap = StrokeCap.Round),
            )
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
        // shine along the top edge above the keys: a bright dot, then a soft dash
        drawCircle(Brand.White, 4 * s, Offset(14 * s, 35 * s))
        drawLine(Brand.White.copy(alpha = 0.35f), Offset(25 * s, 35 * s), Offset(52 * s, 35 * s), strokeWidth = 4 * s, cap = StrokeCap.Round)
    }
}

/** A round grape bubble with a sunshine note in it, like the Auto mode button. */
@Composable
private fun NotesIcon() {
    Canvas(Modifier.fillMaxSize().rotate(-10f)) {
        val s = size.width / 120f
        // same centre and reach as the Auto mode button and the Settings cog
        val cx = 60 * s; val cy = 64 * s
        drawCircle(Brand.Grape, 44 * s, Offset(cx, cy))
        // a shine on the bubble's upper left, so it reads round and glossy: a soft arc and a bright dot
        val gloss = 34 * s
        drawArc(
            Brand.White.copy(alpha = 0.35f), startAngle = 195f, sweepAngle = 55f, useCenter = false,
            topLeft = Offset(cx - gloss, cy - gloss), size = Size(2 * gloss, 2 * gloss), style = Stroke(7 * s, cap = StrokeCap.Round),
        )
        drawCircle(Brand.White, 4 * s, Offset(cx - 14 * s, cy - 33 * s))
        // stem and flag as one outline, filled and rounded, so the note reads as one smooth piece
        val note = Path().apply {
            // the flag is deep at the top of the stem and tapers down to its curled tip
            // the stem sits just inside the head's right edge, so none of it shows past the head
            moveTo(65 * s, 80 * s); lineTo(65 * s, 35 * s)
            cubicTo(81 * s, 37 * s, 92 * s, 49 * s, 85 * s, 68 * s)
            cubicTo(81 * s, 61 * s, 75 * s, 60 * s, 65 * s, 60 * s)
            close()
        }
        drawPath(note, Brand.Sunshine)
        drawPath(note, Brand.Sunshine, style = Stroke(9 * s, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        // the head, tilted like a printed one, wrapping the foot of the stem
        rotate(-22f, pivot = Offset(56 * s, 80 * s)) { drawOval(Brand.Sunshine, Offset(42 * s, 69 * s), Size(28 * s, 22 * s)) }
    }
}

/** A round teal bubble with a sunshine play triangle; a big lilac bubble tucked behind it, a small grape one off to the side. */
@Composable
private fun AutoIcon() {
    Canvas(Modifier.fillMaxSize().rotate(-10f)) {
        val s = size.width / 120f
        // same centre and reach as the Settings cog, so the card trims both the same way
        val cx = 60 * s; val cy = 64 * s
        drawCircle(Brand.Lilac, 20 * s, Offset(cx - 40 * s, cy - 24 * s))
        drawCircle(Brand.Grape, 7 * s, Offset(cx - 68 * s, cy + 6 * s))
        drawCircle(Brand.Teal, 44 * s, Offset(cx, cy))
        // the same shine as the Melodies bubble: a soft arc and a bright dot on the upper left
        val gloss = 34 * s
        drawArc(
            Brand.White.copy(alpha = 0.35f), startAngle = 195f, sweepAngle = 55f, useCenter = false,
            topLeft = Offset(cx - gloss, cy - gloss), size = Size(2 * gloss, 2 * gloss), style = Stroke(7 * s, cap = StrokeCap.Round),
        )
        drawCircle(Brand.White, 4 * s, Offset(cx - 14 * s, cy - 33 * s))
        val p = Path().apply { moveTo(cx - 10 * s, cy - 16 * s); lineTo(cx + 17 * s, cy); lineTo(cx - 10 * s, cy + 16 * s); close() }
        drawPath(p, Brand.Sunshine)
        drawPath(p, Brand.Sunshine, style = Stroke(14 * s, join = androidx.compose.ui.graphics.StrokeJoin.Round))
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
        // shine on the upper left of the ring, between the hole and the rim: a soft arc and a dot
        val gloss = 24 * s
        drawArc(
            Brand.White.copy(alpha = 0.35f), startAngle = 160f, sweepAngle = 50f, useCenter = false,
            topLeft = Offset(cx - gloss, cy - gloss), size = Size(2 * gloss, 2 * gloss), style = Stroke(5 * s, cap = StrokeCap.Round),
        )
        drawCircle(Brand.White, 4 * s, Offset(cx - 17 * s, cy - 17 * s))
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
