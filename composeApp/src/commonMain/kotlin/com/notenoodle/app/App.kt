package com.notenoodle.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onKeyEvent
import com.notenoodle.app.ui.components.HardwareKeys
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.notenoodle.app.audio.AudioEngine
import com.notenoodle.app.audio.Player
import com.notenoodle.app.audio.TapMusic
import com.notenoodle.app.audio.Voice
import com.notenoodle.app.audio.steps
import com.notenoodle.app.model.AppSettings
import com.notenoodle.app.model.AutoConfig
import com.notenoodle.app.model.AutoEntry
import com.notenoodle.app.model.AutoHistory
import com.notenoodle.app.model.Instrument
import com.notenoodle.app.model.LessonKey
import com.notenoodle.app.model.LessonSession
import com.notenoodle.app.model.MelodyBest
import com.notenoodle.app.model.PracticeLog
import com.notenoodle.app.model.Reminders
import com.notenoodle.app.model.Progress
import com.notenoodle.app.model.ScaleKind
import com.notenoodle.app.model.TIPS
import com.notenoodle.app.model.Tip
import com.notenoodle.app.platform.OrientationMode
import com.notenoodle.app.platform.Prefs
import com.notenoodle.app.platform.ReminderAlarms
import com.notenoodle.app.platform.applySystemBars
import com.notenoodle.app.platform.localDay
import com.notenoodle.app.platform.requestOrientation
import com.notenoodle.app.ui.components.LocalSparkles
import com.notenoodle.app.ui.components.LocalTapSound
import com.notenoodle.app.ui.components.SparkleOverlay
import com.notenoodle.app.ui.components.SparkleState
import com.notenoodle.app.ui.components.TapSound
import com.notenoodle.app.ui.components.tapAnywhere
import com.notenoodle.app.ui.screens.AboutMeScreen
import com.notenoodle.app.ui.screens.AboutScreen
import com.notenoodle.app.ui.screens.AutoAboutScreen
import com.notenoodle.app.ui.screens.AutoRunScreen
import com.notenoodle.app.ui.screens.AutoScoreScreen
import com.notenoodle.app.ui.screens.AutoScreen
import com.notenoodle.app.ui.screens.CompleteScreen
import com.notenoodle.app.ui.screens.HomeScreen
import com.notenoodle.app.ui.screens.IntroScreen
import com.notenoodle.app.ui.screens.LessonsScreen
import com.notenoodle.app.ui.screens.MelodiesScreen
import com.notenoodle.app.ui.screens.MelodyPlayScreen
import com.notenoodle.app.ui.screens.PianoScreen
import com.notenoodle.app.ui.screens.SettingsScreen
import com.notenoodle.app.ui.screens.TrainingScreen
import com.notenoodle.app.ui.theme.AppTheme
import com.notenoodle.app.ui.theme.colors
import com.notenoodle.app.ui.theme.resolveDark
import kotlinx.coroutines.CoroutineScope

/** Set by the phone when a reminder notification is tapped: which part of the app to open. */
object OpenRequest {
    const val AUTO = "auto"
    const val LESSONS = "lessons"
    var target by mutableStateOf<String?>(null)
}

sealed interface Screen {
    data object Home : Screen
    data object Lessons : Screen
    data class Intro(val key: LessonKey, val firstTime: Boolean) : Screen
    data class Training(val key: LessonKey, val restart: Boolean = false) : Screen
    data class Complete(val session: LessonSession) : Screen
    data object Piano : Screen
    data object Settings : Screen
    data object About : Screen
    data object AboutMe : Screen
    /** The Auto mode menu: key, scale, sound, time. */
    data object Auto : Screen
    data object AutoAbout : Screen
    data object AutoRun : Screen
    data class AutoScore(val total: Int, val seconds: Int) : Screen
    /** The melody levels, and one lesson of five tunes. */
    data object Melodies : Screen
    /** [run] only tells one go at a level from the next, so playing it again starts fresh. */
    data class MelodyPlay(val level: Int, val run: Int = 0) : Screen
}

class AppState(private val prefs: Prefs, engine: AudioEngine, scope: CoroutineScope) {
    var settings by mutableStateOf(AppSettings.load(prefs))
        private set
    var progress by mutableStateOf(Progress.load(prefs))
        private set

    var autoConfig by mutableStateOf(AutoConfig.load(prefs))
        private set
    /** Bumped whenever a session is saved, so the menu's history re-reads. */
    private var autoHistoryVersion by mutableStateOf(0)

    /** Scored sessions for one key and scale, oldest first. */
    fun autoHistory(key: String, scale: ScaleKind): List<AutoEntry> {
        autoHistoryVersion
        return AutoHistory.load(prefs, key, scale)
    }

    var reminders by mutableStateOf(Reminders.load(prefs))
        private set

    fun updateReminders(change: (Reminders) -> Reminders) {
        val new = change(reminders)
        if (new == reminders) return
        reminders = new.also { it.save(prefs) }
        ReminderAlarms.reschedule()
    }

    /** Bumped whenever practice time is logged, so the trackers re-read. */
    private var practiceVersion by mutableStateOf(0)

    /** Seconds of practice (Interval training and Auto mode) on [day] (from [localDay]). */
    fun practiceSeconds(day: Long): Int {
        practiceVersion
        return PracticeLog.seconds(prefs, day)
    }

    fun addPracticeTime(seconds: Int) {
        if (seconds <= 0) return
        PracticeLog.addSeconds(prefs, seconds)
        practiceVersion++
    }

    /** A lesson or melody was finished today, so today's lesson reminder can stay quiet. */
    fun markLessonPracticed() { PracticeLog.markLesson(prefs); practiceVersion++; ReminderAlarms.reschedule() }

    /** Days in a row with some practice, and the longest run so far. */
    fun streak(): Int { practiceVersion; return PracticeLog.streak(prefs, localDay()) }
    fun practisedToday(): Boolean { practiceVersion; return PracticeLog.practised(prefs, localDay()) }
    fun longestStreak(): Int { practiceVersion; return PracticeLog.longestStreak(prefs, localDay()) }

    fun saveAutoSession(stars: Int, notes: Int) {
        AutoHistory.add(prefs, autoConfig.historyKey, autoConfig.scale, AutoEntry(localDay(), stars, notes))
        autoHistoryVersion++
    }

    /** The calm voice for Auto mode; the phone's speech engine only starts once Auto mode is opened. */
    private var voiceOrNull: Voice? = null
    val voice: Voice get() = voiceOrNull ?: Voice().also { voiceOrNull = it }
    fun releaseVoice() { voiceOrNull?.release(); voiceOrNull = null }

    fun updateAuto(change: (AutoConfig) -> AutoConfig) {
        val new = change(autoConfig)
        if (new == autoConfig) return
        autoConfig = new.also { it.save(prefs) }
    }

    private var melodyVersion by mutableStateOf(0)

    /** Best result for a melody level, or null if it has never been finished. */
    fun melodyBest(level: Int): MelodyBest? {
        melodyVersion
        return MelodyBest.decode(prefs.get("melody.best.$level"))
    }

    fun saveMelodyResult(level: Int, clean: Int, total: Int) {
        val old = melodyBest(level)
        if (old == null || clean * old.total > old.clean * total) prefs.put("melody.best.$level", MelodyBest(clean, total).encode())
        markLessonPracticed()
        melodyVersion++
    }

    /** All three difficulties are open from the start; pick whichever suits. */
    fun melodyUnlocked(level: Int): Boolean = true

    val stack = mutableStateListOf<Screen>(Screen.Home)

    val tapMusic = TapMusic().also { it.lastLaunchMode = prefs.get("lastLaunchMode") }

    /** True once per app launch: the Home screen's bounce-in and scale. */
    private var launchIntroPending = true
    fun consumeLaunchIntro(): Boolean = launchIntroPending.also { launchIntroPending = false }
    val current: Screen get() = stack.last()

    val player = Player(engine, scope, { settings.volumeFraction }, { settings.gap.millis })

    fun updateSettings(change: (AppSettings) -> AppSettings) {
        settings = change(settings).also { it.save(prefs) }
    }

    fun updateProgress(change: (Progress) -> Progress) {
        progress = change(progress).also { it.save(prefs) }
    }

    /** The next practice tip in rotation; each call advances so every finished lesson gets a new one. */
    fun takeTip(): Tip {
        val i = prefs.get("tipIndex")?.toIntOrNull() ?: 0
        prefs.put("tipIndex", ((i + 1) % TIPS.size).toString())
        return TIPS[i % TIPS.size]
    }

    fun rememberLaunchMode() { prefs.put("lastLaunchMode", tapMusic.lastLaunchMode) }

    /** Auto mode's menu shows only the key and scale unless the advanced options are turned on. */
    var autoAdvanced by mutableStateOf(prefs.get("auto.advanced") == "1")
        private set
    fun showAutoAdvanced(on: Boolean) { autoAdvanced = on; prefs.put("auto.advanced", if (on) "1" else "0") }

    /** One-time notices ("seen.<key>"). */
    fun hasSeen(key: String): Boolean = prefs.get("seen.$key") == "1"
    fun markSeen(key: String) { prefs.put("seen.$key", "1") }

    /** Brings every first-time tutorial back. */
    fun resetTutorials() { com.notenoodle.app.ui.components.TUTORIAL_KEYS.forEach { prefs.put("seen.$it", "0") } }

    fun resetSettings() {
        settings = AppSettings().also { it.save(prefs) }
    }

    fun resetProgress() {
        Progress.clear(prefs)
        progress = Progress()
    }

    fun push(screen: Screen) { player.hush(); stack.add(screen) }
    fun pop() { if (stack.size > 1) { player.hush(); stack.removeAt(stack.lastIndex) } }
    fun replace(screen: Screen) { player.hush(); stack[stack.lastIndex] = screen }

    /** Pops back to [screen] if it is on the stack, otherwise replaces the stack with Home → screen. */
    fun popTo(screen: Screen) {
        player.hush()
        val i = stack.indexOf(screen)
        if (i >= 0) {
            while (stack.lastIndex > i) stack.removeAt(stack.lastIndex)
        } else {
            stack.clear(); stack.add(Screen.Home); if (screen != Screen.Home) stack.add(screen)
        }
    }

    /** Opens a lesson the way the lesson list does: tutorial first when it has never been seen. */
    fun openLesson(key: LessonKey, restart: Boolean = false) {
        if (restart) updateProgress { it.withoutSession(key) }
        if (progress.hasSeenIntro(key)) push(Screen.Training(key)) else push(Screen.Intro(key, firstTime = true))
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun App() {
    val prefs = remember { Prefs() }
    val engine = remember { AudioEngine() }
    val scope = rememberCoroutineScope()
    val state = remember { AppState(prefs, engine, scope) }
    DisposableEffect(Unit) { onDispose { state.releaseVoice(); engine.release() } }

    val settings = state.settings
    LaunchedEffect(settings.instrument) { state.player.preload(settings.instrument) }
    LaunchedEffect(settings.pianoInstrument) { state.player.preload(settings.pianoInstrument) }
    // The synth (licks, toy piano, About tune) is ready from the start; sampled instruments load on
    // the screens that are about to use them (the lesson intro, the Piano screen), so nothing ever
    // starts on a sound that is still decoding and memory stays modest on small phones.
    LaunchedEffect(Unit) {
        state.player.preload(Instrument.PLAYFUL)
        // Once the opening tune has had its moment, the piano starts loading in the background so the
        // Piano screen (and piano lessons) are ready by the time anyone gets there.
        kotlinx.coroutines.delay(2500)
        listOf(state.settings.pianoInstrument, Instrument.PIANO).distinct()
            .filter { it.sampled }
            .forEach { state.player.preload(it, 21..108) }   // all 88 keys
    }

    val screen = state.current
    LaunchedEffect(Unit) { ReminderAlarms.reschedule() }
    LaunchedEffect(screen) { if (screen is Screen.Complete) state.markLessonPracticed() }
    // A tapped reminder opens its part of the app, unless a session is running.
    val opening = OpenRequest.target
    LaunchedEffect(opening) {
        if (opening == null) return@LaunchedEffect
        OpenRequest.target = null
        if (state.current is Screen.AutoRun || state.current is Screen.Training || state.current is Screen.MelodyPlay) return@LaunchedEffect
        when (opening) {
            OpenRequest.AUTO -> state.popTo(Screen.Auto)
            OpenRequest.LESSONS -> state.popTo(Screen.Lessons)
        }
    }
    LaunchedEffect(screen, settings.autoRotate) {
        if (screen !is Screen.Piano) requestOrientation(OrientationMode.PORTRAIT)
    }

    val dark = resolveDark(settings.look)
    LaunchedEffect(dark) { applySystemBars(dark) }
    val sparkles = remember { SparkleState() }
    // Taps are silent; a hold anywhere outside the musical screens plays a short well-known lick on the synth.
    val tapSound = remember {
        TapSound(
            tap = { },
            hold = {
                if (state.settings.holdArpeggio) {
                    val inst = state.tapMusic.nextInstrument()
                    state.player.playSequenceLoaded(state.tapMusic.nextLick().steps(), inst, level = state.settings.startupVolumeFraction)
                }
            },
        )
    }
    val musical = screen is Screen.Training || screen is Screen.Intro || screen is Screen.Piano || screen is Screen.AboutMe || screen is Screen.AutoRun || screen is Screen.MelodyPlay
    AppTheme(dark = dark) {
        BackHandler(enabled = state.stack.size > 1) { state.pop() }
        CompositionLocalProvider(LocalSparkles provides sparkles, LocalTapSound provides (if (musical) null else tapSound)) {
            // A connected computer keyboard plays whatever piano is on screen (see HardwareKeys).
            val keyFocus = remember { androidx.compose.ui.focus.FocusRequester() }
            LaunchedEffect(screen) { runCatching { keyFocus.requestFocus() } }
            // While a popup's grey backdrop is up, the strips outside the app's area dim with it.
            val edgeDim by androidx.compose.animation.core.animateFloatAsState(if (com.notenoodle.app.ui.components.Dimmed.count > 0) 1f else 0f, androidx.compose.animation.core.tween(220), label = "edges")
            val scrimColor = colors.scrim
            BoxWithConstraints(
                Modifier.fillMaxSize().background(colors.canvas)
                    .drawBehind { if (edgeDim > 0f) drawRect(scrimColor.copy(alpha = scrimColor.alpha * edgeDim)) }
                    .focusRequester(keyFocus).onFocusChanged { if (!it.hasFocus) HardwareKeys.releaseAll() }.focusable()
                    .onKeyEvent { HardwareKeys.handle(it) }
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                // The screens were drawn for a phone. On a tablet everything is scaled up so it never looks
                // tiny: an upright tablet becomes a big phone, and a sideways one (Android may not keep the
                // app upright on large screens) is scaled by its height, with the screens switching to
                // their wide, two-column layouts. The sideways Piano keeps its own sizing.
                val sideways = maxWidth > maxHeight * 1.15f
                fun scaleFor(s: Screen) = when {
                    sideways && s is Screen.Piano -> 1f
                    sideways -> (maxHeight / 620.dp).coerceIn(1f, 1.5f)
                    else -> minOf(maxWidth / 430.dp, maxHeight / 900.dp).coerceIn(1f, 1.6f)
                }
                // Every screen uses the whole width, sideways too; the menus switch to two columns and the
                // focus screens lay out side by side, so nothing turns into a long, fat bar.
                fun capFor(@Suppress("UNUSED_PARAMETER") s: Screen) = Dp.Infinity
                val base = LocalDensity.current
                val columnPx = with(base) { maxWidth.toPx() }
                Box(Modifier.fillMaxSize().then(if (musical) Modifier else Modifier.tapAnywhere(sparkles, tapSound))) {
                    // The old screen fades out quickly, then the new one fades in. Each screen keeps its own
                    // size and width for the whole fade: sizing them by the screen being opened squeezed
                    // the Home cards into a narrower column for a moment on a sideways tablet.
                    androidx.compose.animation.AnimatedContent(
                        targetState = screen,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220, delayMillis = 90)) togetherWith
                                androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(90)) using null
                        },
                        label = "screen",
                    ) { s ->
                        CompositionLocalProvider(LocalDensity provides Density(base.density * scaleFor(s), base.fontScale)) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        val overlay = remember { com.notenoodle.app.ui.components.OverlayHost() }
                        Box(Modifier.fillMaxHeight().width(with(LocalDensity.current) { minOf(columnPx.toDp(), capFor(s)) }).background(colors.canvas)) {
                        CompositionLocalProvider(com.notenoodle.app.ui.components.LocalOverlayHost provides overlay) {
                        when (s) {
                            Screen.Home -> HomeScreen(state)
                            Screen.Lessons -> LessonsScreen(state)
                            is Screen.Intro -> IntroScreen(state, s.key, s.firstTime)
                            is Screen.Training -> TrainingScreen(state, s.key)
                            is Screen.Complete -> CompleteScreen(state, s.session)
                            Screen.Piano -> PianoScreen(state)
                            Screen.Settings -> SettingsScreen(state)
                            Screen.About -> AboutScreen(state)
                            Screen.AboutMe -> AboutMeScreen(state)
                            Screen.Auto -> AutoScreen(state)
                            Screen.AutoAbout -> AutoAboutScreen(state)
                            Screen.AutoRun -> AutoRunScreen(state)
                            is Screen.AutoScore -> AutoScoreScreen(state, s.total, s.seconds)
                            Screen.Melodies -> MelodiesScreen(state)
                            is Screen.MelodyPlay -> MelodyPlayScreen(state, s.level, s.run)
                        }
                        com.notenoodle.app.ui.components.OverlayLayer(overlay)
                        }
                        }
                        }
                        }
                    }
                    CompositionLocalProvider(LocalDensity provides Density(base.density * scaleFor(screen), base.fontScale)) {
                        SparkleOverlay(sparkles)
                    }
                }
            }
        }
    }
}
