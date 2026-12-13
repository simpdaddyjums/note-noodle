# Note Noodle: Interval Ear Training

An interval ear-training app for Android and iPhone. The icon is a pink and a sky-blue noodle
twisting across a white tile, indigo where they overlap.

Kotlin Multiplatform + Compose Multiplatform: every screen and all the logic live once in
`commonMain` and ship on both. Android is released; the iOS app (`iosApp/`) runs stably on iPhone
and iPad and is being readied for the App Store. Phones and tablets (Android tablets and iPad)
are laid out for both orientations.

## License

Free for non-commercial use: you may use, change and share the code for anything that isn't
commercial, under the [PolyForm Noncommercial License 1.0.0](LICENSE). Selling it, or using it in
a paid or ad-supported product, is not allowed.

The name "Note Noodle", the logo and the artwork are not part of that license. If you make your
own version, give it a different name, icon and app id; see [TRADEMARKS.md](TRADEMARKS.md). The
bundled sounds and fonts keep their own licenses (listed under Sounds below and in `docs/`).

## What is in the app

Version 1.2.0 (`com.notenoodle.app`, version code 9; the app id and the Kotlin package are the same). It builds, installs and runs on Android; see `docs/PLAY_STORE.md` for the Google Play release.
The iOS app has the same version (1.2.0, build 9).

- **Home**: Interval training, Melodies, Auto mode, Piano and Settings (the candy cards), a small "?" button that opens
  Why intervals matter, a "Keep going" card
  for a half-finished lesson, playable hero bubbles and bars, and a top-right pill that opens
  **About me**. A flame next to the "?" shows the **day streak** (days in a row with any practice:
  a lesson, a tune or Auto mode); tap it for the current and longest streak. On first launch the
  "?" and Interval training hop until they've been tapped once.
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
- **Auto mode** (hands-free): pick a key (all 12) and a scale (14, from major to chromatic).
  Everything else is under an **Advanced options** switch: the sound (Synth · Piano · Flute ·
  Guitar), the time (Infinite, or 2 to 60 minutes on a slider), how many times each note plays
  (1–5), random keys and octaves, and the voice. The Today card shows minutes practised, the daily
  goal (shared with interval training) and the day streak; while it runs, a countdown shows the time left to today's goal. It opens on C major, Synth, with the key
  note first. The app plays the scale once to set the key; then each play is the key note, the
  note by itself, and both together. You say to yourself what the note is, and after the last
  play, and a short pause, the phone's speech voice says the answer (as a note name, number or solfège) while the
  circle animates to the answer. When you end it or the timer runs out you give yourself one
  to five stars; every session is saved, and the menu shows the history for the key and scale
  picked. The **About** button on the menu explains all of this. The screen stays on during a
  session.
- **Lesson intro**: first-time tutorial (the new idea for a harder lesson → one page per
  interval with play, phase pills and the lit keyboard), and the booklet button to replay it
  at any time (on a started or finished lesson's card, and at the top of the question screen),
  without losing your place in the lesson.
- **Question screen**: hear C and a second note (or the reverse), then both together; tap the
  key, get the verdict and explanation, open the cheat sheet if stuck. A bar under the header
  shows the time left to today's goal (time counts while you're answering, not when idle). A new question plays
  itself a set number of times.
- **Results**: score, results by interval, and one practice tip per finished lesson (12 in
  rotation).
- **Piano**: all 88 keys. Upright, two octaves stacked as two rows (one octave on a short
  phone); sideways, a single row of up to 15 keys, fewer and bigger on a tall screen such as a
  tablet so the keys always keep their shape. The mini 88-key slider, labels in C D E (the
  default) / 1 2 3 / Do Re Mi, and its own **Sound** picker: **Synth · Piano · Guitar**.
- **Computer and MIDI keyboards**: on every piano (lessons, the Home toy piano, Melodies and the
  Piano screen) the home row of a hardware keyboard plays the white keys and the row above the
  black keys, several at once; Space and Enter work the screen's main buttons. A MIDI keyboard
  (USB or Bluetooth, Android and iOS) plays the same keys: notes outside the keys on screen are
  moved by octaves onto them, and the Piano screen plays the exact pitch.
- **Layout**: every screen fills phones and tablets, upright and sideways, without scrolling
  the lesson, tune or Auto mode screens; the pianos keep the same proportions everywhere (lesson
  keys about 0.6 as tall as wide, melody keys about 0.55), and written notes sit at the bottom
  of their card.
- **Settings**: Light/Dark/Match phone (first), a **Daily goal** (5 minutes by
  default; interval training and Auto mode both count toward it and the streak) with one daily
  reminder and "keep reminding me" up to every 10 hours. The first launch asks whether to turn
  the reminder on, note names, label style, colored keys, auto-rotate
  piano, volume, **Lesson sound** (Synth · Piano · Guitar), gap between notes, tune on hold,
  startup sound, startup/hold volume, questions per lesson, auto-play next question, default
  plays for a new question (1–5), unlock all, reset settings, reset progress, and About
  (sound credits).
- **Sounds**: the lesson sound, the Piano screen's sound and Auto mode's sound are three
  separate choices. The flute can only be picked in Auto mode.
- **Playful extras**: one of 60 short licks plays as Home bounces in, a press-and-hold
  anywhere outside the musical screens plays another (always on the synth), taps leave
  sparkles, and About me loops an original piano tune.

## Keeping Android and iOS in step

- **One app, two thin shells.** Screens, menus, settings, lessons and every feature go in
  `composeApp/src/commonMain`, so a change lands on both phones at once. Never copy a screen into
  a platform folder.
- **Platform code only talks to the phone.** `androidMain` and `iosMain` hold the `actual`
  versions of the `expect` declarations in `commonMain` (sound, voice, saved settings, reminders,
  lock-screen controls, rotation, status bar). A new `expect` needs both `actual`s in the same
  change, even if one is a stub with a comment saying why.
- **Where the two must differ** (an App Store rule, say), branch on `isIos` from
  `platform/Platform.kt` inside the shared screen rather than making two screens.
- **One version number.** Every release bumps both together in one commit: `versionName` and
  `versionCode` in `composeApp/build.gradle.kts`, and `MARKETING_VERSION` and
  `CURRENT_PROJECT_VERSION` in `iosApp/iosApp.xcodeproj/project.pbxproj` (same values), plus the
  version lines in this README and `docs/PLAY_STORE.md`. Tag it `vX.Y.Z`.
- **Check both before a release.** Build Android (`assembleRelease`) and iOS (the `xcodebuild`
  line under Building (iOS)), and try the change on the emulator and the iOS simulator.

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
    ui/components/         Keyboard, HardwareKeys (computer and MIDI keyboard input), Fill (layouts that
                           fill the screen), Controls (pills, switches, segmented control), CheatSheet,
                           Brand, Bubbles, Noodles (the Home oscilloscope), Sparkles, Motion,
                           Reveal (show/hide bounce), Staff + StaffGlyphs (notes on a music staff)
    ui/screens/            Home, Lessons, Intro, Training, Complete, Piano, Settings, About, AboutMe,
                           AutoScreens (menu, about, session, self-score),
                           MelodyScreens (levels list, tune screen with the try-it piano)
  src/androidMain/         MainActivity, SoundPool/AudioTrack AudioEngine, SharedPreferences, orientation,
                           alarms for reminders, the Auto mode notification, MidiInput (MIDI keyboards)
  src/iosMain/             MainViewController (hosts App()), AVAudioEngine AudioEngine, AVSpeechSynthesizer
                           Voice, NSUserDefaults, local notifications for reminders, lock-screen controls
iosApp/                    the Xcode project: SwiftUI shell, MidiInput.swift (CoreMIDI keyboards), app icon,
                           Info.plist; bundles samples/
  src/commonMain/composeResources/font/   Poppins and Baloo 2 (OFL); the staff's clef, sharp and flat
                                          outlines in StaffGlyphs.kt come from Bravura (OFL)
samples/<piano|flute|guitar>/<midi>.m4a   per-note samples, bundled as Android assets and in the iOS app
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

## Building (iOS)

Needs Xcode (with its license accepted and an iOS simulator installed) and the same JDK 21 as
Android. iOS is on in `gradle.properties` (`eartrainer.ios=true`), which adds the `iosArm64` and
`iosSimulatorArm64` targets and the static `ComposeApp` framework.

Open `iosApp/iosApp.xcodeproj` in Xcode and press Run, or build from the command line:

```bash
cd iosApp && xcodebuild -project iosApp.xcodeproj -scheme iosApp -configuration Debug -sdk iphonesimulator -derivedDataPath build/dd ARCHS=arm64 CODE_SIGNING_ALLOWED=NO build
```

The Xcode build's first phase runs `./gradlew :composeApp:embedAndSignAppleFrameworkForXcode`,
which compiles the Kotlin code for the chosen device. To install on an iPhone or upload to the
App Store, pick your Apple developer team under Signing & Capabilities. The app icon is
`iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/AppIcon-1024.png`, made from the same drawing as
the Android launcher icon.

## Sounds

See `docs/SAMPLES.md`. Piano is the Salamander Grand Piano (CC BY 3.0, credited in
Settings → About), flute is the VSCO 2 Community Edition flute (CC0) and guitar is the FreePats
Spanish Classical Guitar (CC0), each trimmed to a few seconds per note and encoded as AAC `.m4a`
with `tools/build_hq_samples.py` (macOS `afconvert`, no ffmpeg needed). The synth is rendered in
the app. The app opens with one of 60 short public-domain or genre-idiom tunes (see the same doc). `tools/fetch_samples.sh` fetches the older General MIDI MP3 set as a fallback.
