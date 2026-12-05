#!/usr/bin/env bash
# Downloads per-note MP3 samples for piano, flute and nylon guitar into samples/<instrument>/<midi>.mp3
# Source: FluidR3_GM soundfont (Frank Wen, MIT) as converted by gleitz/midi-js-soundfonts (MIT).
# See docs/SAMPLES.md for licences and for swapping in higher-quality CC0 sets.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
BASE="https://raw.githubusercontent.com/gleitz/midi-js-soundfonts/gh-pages/FluidR3_GM"
NAMES=(C Db D Eb E F Gb G Ab A Bb B)
gm_name() { case "$1" in piano) echo acoustic_grand_piano;; flute) echo flute;; guitar) echo acoustic_guitar_nylon;; esac; }
for inst in piano flute guitar; do
  dir="$ROOT/samples/$inst"; mkdir -p "$dir"
  gm="$(gm_name "$inst")"
  for midi in $(seq 21 108); do
    out="$dir/$midi.mp3"
    [ -s "$out" ] && continue
    name="${NAMES[$((midi % 12))]}$((midi / 12 - 1))"
    url="$BASE/$gm-mp3/$name.mp3"
    curl -fsSL --retry 3 -o "$out.tmp" "$url" && mv "$out.tmp" "$out" || { echo "FAILED $inst $midi ($url)"; rm -f "$out.tmp"; }
  done
  echo "$inst: $(ls "$dir"/*.mp3 2>/dev/null | wc -l | tr -d ' ') files, $(du -sh "$dir" | cut -f1)"
done
echo ALL_DONE
