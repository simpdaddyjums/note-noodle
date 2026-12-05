# Instrument samples

The app plays one short file per note from `samples/<instrument>/<midi>.m4a` (MIDI 21 = A0 … 108 = C8,
middle C = 60). Notes without a file of their own are pitch-shifted from the nearest one, so a
sparse set still covers the keyboard. `tools/build_hq_samples.py` turns the raw recordings below into
these files; `tools/fetch_samples.sh` fetches the older General MIDI fallback set.

## Bundled now (built 2026-11-02)

| Instrument | Source | Licence | Notes sampled | Attribution |
|---|---|---|---|---|
| Piano | Salamander Grand Piano, Alexander Holm — https://github.com/sfzinstruments/SalamanderGrandPiano | CC BY 3.0 | 30 pitches, A0–C8 at minor-third spacing (velocity layer 8 of 16) | Required; shown in Settings → About |
| Flute | VSCO 2 Community Edition, Versilian Studios — https://github.com/sgossner/VSCO-2-CE (`Woodwinds/Flute/susvib`) | CC0 | 10 pitches, C4–C7 (the files are named an octave low; verified by pitch detection and transposed +12) | None (credited anyway) |
| Guitar | Spanish Classical Guitar, FreePats project — https://freepats.zenvoid.org/Guitar/acoustic-guitar.html | CC0 | 48 pitches, G1–C6, nearly chromatic | None (credited anyway) |
| Synth | generated in-app (triangle + octave sine, plucked envelope) | — | — | — |

How they were made, with only macOS tools (no ffmpeg):

1. `afconvert` decodes FLAC/WAV to 16-bit mono 44.1 kHz WAV.
2. `tools/build_hq_samples.py` trims leading silence back to a zero crossing (no start clicks),
   keeps 2.5 s (3 s for piano, 4 s for the flute, which only sounds while a key is held), applies a 6 ms fade-in and a half-second cosine fade-out,
   matches every note's early loudness (-13 dBFS RMS over the first 300 ms, peak capped at 0.95)
   so instruments sit at the same level, and can estimate the pitch with an autocorrelation
   check so mislabeled files are caught (`--check`).
3. `afconvert` encodes each note as AAC in an `.m4a` container at 128 kb/s (≈ 20–50 KB per note).
4. `tools/check_samples.py samples` decodes everything back and reports duration, peak, loudness,
   start clicks and pitch error per file.

In the app, notes more than 3 semitones outside an instrument's recorded range are moved by whole
octaves into range (a flute has nothing below middle C), and the Octaves lessons use C4–C6 for the
flute instead of C3–C5. During a question each note is faded out as the next starts, so
"first, second, together" stays three separate events.

Rebuild from scratch:

```bash
# download the sources into a scratch folder first (see URLs above), then:
python3 tools/build_hq_samples.py piano  <salamander_dir> samples/piano  --check --seconds 3
python3 tools/build_hq_samples.py flute  <vsco_flute_dir> samples/flute  --check --transpose 12
python3 tools/build_hq_samples.py guitar <freepats_dir>   samples/guitar --check
```

## Fallback: FluidR3 General MIDI (gleitz/midi-js-soundfonts)

`tools/fetch_samples.sh` downloads 88 per-note MP3s per instrument from
https://github.com/gleitz/midi-js-soundfonts (FluidR3_GM, MIT, credit line needed). The engine
accepts `.mp3` and `.m4a` side by side, so either set can live in `samples/`. Do not use the
`MusyngKite` or `FatBoy` sets from the same repo: they are CC-BY-SA.

## Looked at and rejected

- **Philharmonia Orchestra**: free for commercial use but must not be "made available as a
  sampler instrument", which bundling raw note files arguably is. Would need written permission.
- **University of Iowa MIS**: "no restrictions" stated informally, no licence text; guitar is
  scale runs, not single notes.
- **Pianobook**: terms forbid redistribution.
- **Sonatina Symphonic Orchestra**: retired CC Sampling Plus licence.
- **MusyngKite / FatBoy soundfonts**: CC-BY-SA.

## Opening tunes

The app opens with one of 60 short licks (`composeApp/src/commonMain/kotlin/com/notenoodle/app/audio/Licks.kt`),
and a press-and-hold anywhere outside the musical screens plays another; each is a complete phrase of about three
seconds at an unhurried pace, always on the synth (the lesson sound has no say here), at the
"Startup and hold volume". They were chosen so the app can be sold: 55 are public-domain melodies
(traditional tunes from several countries, carols, and composers who died before 1950 in every case: Beethoven, Bach,
Mozart, Vivaldi, Wagner, Joplin, Pachelbel, Grieg, Strauss father and son, Richard Strauss, Rossini, Petzold,
Tchaikovsky, Brahms, Mussorgsky, Rimsky-Korsakov, Satie, Leontovych, Foster, Von Tilzer, Allen; "Happy Birthday"
has been public domain since the 2016 settlement), and 5 are genre idioms written for the app rather than quotations
of any song: a boogie-woogie bass, a rock-and-roll shuffle, a jazz ii-V-I lick, a lo-fi hip-hop chord loop and a
ragtime stride pattern. Specific modern riffs (rock, jazz, hip-hop hooks) stay under copyright and are deliberately
not used.

The About me page loops "Noodle Lullaby", an original eight-bar tune written for the app (in
`AboutMeScreen.kt`), always on the piano regardless of the selected sound.

## Auto mode's voice

The calm voice in Auto mode is 209 short clips in `samples/voice/` (about 3 MB), bundled like the
instrument samples: the twelve scale degrees ("one", "flat three"), the twelve solfège syllables,
17 note names ("E-flat", "F-sharp") and one "key and scale" title for each of the 12 × 14
combinations ("E-flat blues"). The answer style picked in the app decides which set is used.

| What | Source | Licence |
|---|---|---|
| Voice model | Piper `en_US-ljspeech-medium` — https://huggingface.co/rhasspy/piper-voices (en/en_US/ljspeech/medium) | Voice files published under MIT |
| Recordings it was trained on | LJ Speech, Linda Johnson reading for LibriVox — https://keithito.com/LJ-Speech-Dataset/ | Public domain |
| Engine that made the clips | Piper (`piper-tts` 1.9.0 on PyPI) — https://github.com/OHF-Voice/piper1-gpl | GPL-3.0; it only runs on the Mac to make the clips and is not part of the app |

No attribution is required; this note is the record of where the voice came from. It is a
synthetic voice, not a person recorded for this app. It was picked over nicer-sounding models
because its training recordings are public domain, which matters for an app that will be sold.

Rebuild the clips (Python 3.9+; the model is a 63.5 MB download):

```bash
python3 -m venv venv && venv/bin/pip install piper-tts
venv/bin/python -m piper.download_voices en_US-ljspeech-medium --data-dir model
venv/bin/python tools/build_voice.py model/en_US-ljspeech-medium.onnx samples/voice
```

`tools/build_voice.py` slows the voice down (length scale 1.3), trims the silence, levels every clip
to the same peak, and encodes AAC with `afconvert`. Three words are respelled so they come out
right: a bare "A" (otherwise read as the article), "Phrygian" and "Locrian". The clips have not
been checked by ear by anyone but you; if one sounds wrong, change its text in the script and rerun.

If `samples/voice/` is empty the app falls back to the phone's own text-to-speech.

## Melody tunes

The Melodies lessons use 43 tunes, written by hand in `model/Melodies.kt` as semitone offsets
from the key note plus beat lengths. No recordings or sheet-music files are bundled; the app
plays the notes on the lesson instrument. Only the opening phrase of each melody is used, and
every melody was published before 1900, so all are in the public domain worldwide.

| Tune | Origin |
|---|---|
| Hot Cross Buns | English street cry, 1700s |
| Frère Jacques | French round, 1700s |
| When the Saints Go Marching In | American spiritual, 1800s |
| Row, Row, Row Your Boat | American round, 1852 |
| Au clair de la lune | French folk song, 1700s |
| Mary Had a Little Lamb | Lowell Mason, 1830s |
| Twinkle, Twinkle, Little Star | French melody, 1761 |
| Ode to Joy | Beethoven, 1824 |
| Yankee Doodle | Traditional, 1700s |
| London Bridge | English nursery rhyme, 1700s |
| Lightly Row | German folk song, 1800s |
| This Old Man | English counting song, 1800s |
| Camptown Races | Stephen Foster, 1850 |
| Old MacDonald Had a Farm | Traditional, 1700s |
| Oh My Darling, Clementine | American ballad, 1884 |
| Good King Wenceslas | Carol melody, 1582 |
| Happy Birthday to You | Hill sisters' melody ("Good Morning to All"), 1893 |
| Joy to the World | Lowell Mason, 1839 |
| Amazing Grace | "New Britain", 1829 |
| Oh! Susanna | Stephen Foster, 1848 |
| Brahms' Lullaby | Johannes Brahms, 1868 |
| Jingle Bells | James Pierpont, 1857 |
| Alouette | French-Canadian folk song, 1800s |
| Go Tell Aunt Rhody | Melody by Rousseau, 1752 |
| Morning Mood (Peer Gynt) | Edvard Grieg, 1875 |
| The Blue Danube | Johann Strauss II, 1866 |
| Largo from the New World Symphony | Antonín Dvořák, 1893 |
| Spring (The Four Seasons) | Antonio Vivaldi, 1725 |
| Minuet in G | Christian Petzold, 1725 |
| Silent Night | Franz Gruber, 1818 |
| Deck the Halls | Welsh carol melody, 1700s |
| Bridal Chorus (Here Comes the Bride) | Richard Wagner, 1850 |
| Swing Low, Sweet Chariot | American spiritual, 1860s |
| Canon in D | Johann Pachelbel, about 1680 |
| Eine kleine Nachtmusik | Mozart, 1787 |
| William Tell Overture | Gioachino Rossini, 1829 |
| Can-Can (Orpheus in the Underworld) | Jacques Offenbach, 1858 |
| Auld Lang Syne | Scottish folk melody, 1700s |
| Simple Gifts | Joseph Brackett, 1848 |
| Jesu, Joy of Man's Desiring | J. S. Bach, 1723 |
| 1812 Overture | Tchaikovsky, 1880 |
| Surprise Symphony | Joseph Haydn, 1791 |
| La donna è mobile (Rigoletto) | Giuseppe Verdi, 1851 |

The last 19 were added on 2026-12-05 because the user wanted tunes that are less like nursery
songs but still free in every country: each is traditional or by a composer who died before 1910.
Songs from the 1920s (free in the US only) and anything by a composer who died after 1955 were
left out on purpose.

"Happy Birthday to You" was ruled to be in the public domain in the US in 2015 (Rupa Marya v.
Warner/Chappell); the melody dates from 1893. The transcriptions were written from memory. The rhythms were
checked on paper against the usual printed versions on 2026-12-05, but nothing has been checked
by ear, so play each one through before release.
