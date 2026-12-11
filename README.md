# Note Noodle: Interval Ear Training

An interval ear-training app for Android. The icon is a blue and a coral-red noodle twisting
across a sunshine-yellow tile, grape where they overlap.

Kotlin Multiplatform + Compose Multiplatform. Android builds today; the iOS targets are
declared behind a flag so the same `commonMain` UI and logic can ship on iPhone later.

## License

Free for non-commercial use: you may use, change and share the code for anything that isn't
commercial, under the [PolyForm Noncommercial License 1.0.0](LICENSE). Selling it, or using it in
a paid or ad-supported product, is not allowed.

The name "Note Noodle", the logo and the artwork are not part of that license. If you make your
own version, give it a different name, icon and app id; see [TRADEMARKS.md](TRADEMARKS.md). The
bundled sounds and fonts keep their own licenses (listed under Sounds below and in `docs/`).

## What is in the app

Version 1.1.2 (`com.notenoodle.app`, version code 4; the app id and the Kotlin package are the same). It builds, installs and runs on Android; see `docs/PLAY_STORE.md` for the Google Play release.

- **Home**: Interval training, Melodies, Auto mode, Piano and Settings (the candy cards), a small "?" button that opens
  Why intervals matter, a "Keep going" card
  for a half-finished lesson, playable hero bubbles and bars, and a top-right pill that opens
  **About me**.
- **Interval training**: five levels, unlocking in order. Every question starts on C.
  1. **C major** (4 lessons): Tonic, 4th, 5th and octave → add the 7th → add the 2nd → add the
     3rd and 6th.
  2. **Let's make it harder!** (the full C major scale, one twist per lesson): Reverse, Octaves.
  3. **C minor** (5 lessons, same format as level 1): Tonic, minor 3rd, 5th and octave → add the
     minor 7th → add the minor 6th → the full minor scale → Major or minor? (the 3rds, 6ths and
     7ths of both scales side by side).
  4. **All twelve notes** (5 lessons): add the tritone → add the minor 2nd (the two black keys
     C minor does not use) → every key from C to G → every key from G to high C → the full
     chromatic scale.
  5. **Twelve notes, harder!**: Reverse and Octaves on the full chromatic scale.

  From level 3 on the black keys are answer keys too, each with its own colour and label.
  Progress, best scores and half-finished lessons are saved on the device. "Unlock all
  lessons" in Settings opens everything.
- **Melodies** (a Home card; each lesson level except the last also ends with 3–4 tunes that use
  only that level's notes, unlocked when its lessons are done): hear a
  short public-domain tune, find its notes on a C4–E5 piano, and from level 3 name its key.
  The theme is "Don't guess. Try it.": in **Try** mode nothing you play counts, so you hunt
  for each note; in **Answer** mode a right key fills the next slot and a wrong one counts as
  a miss and sends you back to Try. Five levels in major keys, five tunes each: First notes
  (C, first note named but you still play it) → Whole phrases → C, F or G? → Any major key → Longer tunes. The
  tune's name stays hidden until its notes are found. The 43 tunes (folk songs, carols and classical themes, all free worldwide) are in `model/Melodies.kt`
  as semitone offsets from the key note (see `docs/SAMPLES.md`). Minor-key tunes are not in
  yet.
- **Auto mode** (hands-free): pick a key (all 12) and a scale (14, from major to chromatic),
  the sound (Synth · Piano · Flute · Guitar), the time (Infinite, or 2 to 60 minutes on a
  slider) and how many times each note plays (1–5). It opens on C major, Synth, with the key
  note first. The app plays the scale once to set the key; then each play is the key note, the
  note by itself, and both together. You say to yourself what the note is, and after the last
  play, and a short pause, a calm recorded voice says the answer (as a note name, number or solfège) while the
  circle animates to the answer. When you end it or the timer runs out you give yourself one
  to five stars; every session is saved, and the menu shows the history for the key and scale
  picked. The **About** button on the menu explains all of this. The screen stays on during a
  session. The voice is 209 bundled clips (`samples/voice/`, see `docs/SAMPLES.md`); the
  phone's text-to-speech is only a fallback if they are missing.
- **Lesson intro**: first-time tutorial (the new idea for a harder lesson → one page per
  interval with play, phase pills and the lit keyboard), and the booklet button on finished
  lessons to replay it.
- **Question screen**: hear C and a second note (or the reverse), then both together; tap the
  key, get the verdict and explanation, open the cheat sheet if stuck. A new question plays
  itself a set number of times.
- **Results**: score, results by interval, and one practice tip per finished lesson (12 in
  rotation).
- **Piano**: all 88 keys in 8-key (portrait) or 15-key (landscape) windows, the mini 88-key
  slider, labels in C D E (the default) / 1 2 3 / Do Re Mi, and its own **Sound** picker:
  **Synth · Piano · Guitar**.
- **Settings**: Light/Dark/Match phone, note names, label style, colored keys, auto-rotate
  piano, volume, **Lesson sound** (Synth · Piano · Guitar), gap between notes, tune on hold,
  startup sound, startup/hold volume, questions per lesson, auto-play next question, default
  plays for a new question (1–5), unlock all, reset settings, reset progress, and About
  (sound credits).
- **Sounds**: the lesson sound, the Piano screen's sound and Auto mode's sound are three
  separate choices. The flute can only be picked in Auto mode.
- **Playful extras**: one of 60 short licks plays as Home bounces in, a press-and-hold
  anywhere outside the musical screens plays another (always on the synth), taps leave
  sparkles, and About me loops an original piano tune.

## Releasing

`docs/PLAY_STORE.md` is the Google Play checklist (upload key, bundle build, console answers);
`store/` holds the listing text, icon, feature graphic and screenshots; `site/` is the static
notenoodle.app website (home/about page and privacy policy)
(`tools/make_store_art.py` rebuilds the graphics). The release build uses R8.

## Layout

```
composeApp/
  src/commonMain/kotlin/com/notenoodle/app/
    App.kt                 navigation (screen stack) + app state (settings, progress, player)
    model/                 Music.kt (notes, intervals), Lessons.kt (levels), Deck.kt (question order),
                           AppSettings.kt, Progress.kt (saved results + resumable sessions), Tips.kt,
                           AutoMode.kt (Auto mode's scales, keys, settings and spoken answers),
                           Melodies.kt (the 43 tunes and five melody levels)
    audio/                 AudioEngine (expect), Player (first / second / together sequencing),
                           Voice (expect: the spoken answers in Auto mode),
                           Licks.kt (the 60 opening/hold tunes), TapMusic.kt (which lick plays next)
    platform/              Prefs, requestOrientation, openUrl, applySystemBars, keepScreenOn,
                           SessionControls (expect: Auto mode's notification-shade controls)
    ui/theme/              palette, light/dark colors, Poppins and Baloo 2 type scale
    ui/components/         Keyboard, Controls (pills, switches, segmented control), CheatSheet,
                           Brand, Bubbles, Noodles (the Home oscilloscope), Sparkles, Motion,
                           Reveal (show/hide bounce), Staff + StaffGlyphs (notes on a music staff)
    ui/screens/            Home, Lessons, Intro, Training, Complete, Piano, Settings, About, AboutMe,
                           AutoScreens (menu, about, session, self-score),
                           MelodyScreens (levels list, tune screen with the try-it piano)
  src/androidMain/         MainActivity, SoundPool/AudioTrack AudioEngine, SharedPreferences, orientation
  src/iosMain/             AVAudioPlayer AudioEngine + NSUserDefaults (written, not yet compiled)
  src/commonMain/composeResources/font/   Poppins and Baloo 2 (OFL); the staff's clef, sharp and flat
                                          outlines in StaffGlyphs.kt come from Bravura (OFL)
samples/<piano|flute|guitar>/<midi>.m4a   per-note samples, bundled as Android assets
samples/voice/<clip>.m4a                  Auto mode's spoken answers (tools/build_voice.py)
tools/build_hq_samples.py builds them from the raw recordings; tools/fetch_samples.sh fetches a GM fallback
docs/SAMPLES.md           where the sounds come from and their licences
```

## Building (Android)

Gradle 8.14 needs **JDK 21**; the JDK bundled with Android Studio (25) is too new. On this Mac
that is Temurin 21, with the Android SDK in `~/Library/Android/sdk` (`local.properties` already
points at it).

```bash
JAVA_HOME=~/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home ANDROID_HOME=~/Library/Android/sdk ./gradlew :composeApp:installDebug
```

`installDebug` builds and installs on the running emulator or a connected phone (Android 8.0+);
`assembleDebug` only builds. The APK lands in `composeApp/build/outputs/apk/debug/`.

Start the emulator (an AVD named `EarTrainer`, Pixel 8, host GPU):

```bash
ANDROID_HOME=~/Library/Android/sdk ~/Library/Android/sdk/emulator/emulator -avd EarTrainer -gpu host
```

Versions (in `gradle/libs.versions.toml`): Kotlin 2.2.10, Compose Multiplatform 1.9.0,
AGP 8.11.1, compile/target SDK 36, min SDK 26. There are no automated tests yet, and the
release build type has no signing or minification set up.

## Adding iOS later

1. On a Mac with Xcode, set `eartrainer.ios=true` in `gradle.properties` (or pass
   `-Peartrainer.ios=true`). That enables `iosArm64`, `iosSimulatorArm64` and `iosX64`
   and builds the shared `ComposeApp` framework.
2. Create an `iosApp` Xcode project (the KMP wizard at https://kmp.jetbrains.com generates
   one) that embeds the framework and shows `ComposeUIViewController { App() }`.
3. Add the `samples` folder to the Xcode target as a *folder reference* so
   `samples/piano/60.m4a` is in the bundle.
4. `src/iosMain` already has `Prefs` (NSUserDefaults), an `AVAudioPlayer`-based
   `AudioEngine` and an `AVSpeechSynthesizer` `Voice`. They were written without compiling; expect small fixes. The synth on
   iOS currently falls back to the piano sample until an `AVAudioEngine` source node is
   added.

## Sounds

See `docs/SAMPLES.md`. Piano is the Salamander Grand Piano (CC BY 3.0, credited in
Settings → About), flute is the VSCO 2 Community Edition flute (CC0) and guitar is the FreePats
Spanish Classical Guitar (CC0), each trimmed to a few seconds per note and encoded as AAC `.m4a`
with `tools/build_hq_samples.py` (macOS `afconvert`, no ffmpeg needed). The synth is rendered in
the app. The app opens with one of 60 short public-domain or genre-idiom tunes (see the same doc). `tools/fetch_samples.sh` fetches the older General MIDI MP3 set as a fallback.
