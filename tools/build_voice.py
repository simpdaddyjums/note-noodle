#!/usr/bin/env python3
"""Builds Auto mode's spoken answers into samples/voice/*.m4a.

The voice is Piper's en_US-ljspeech-medium model (trained on the public-domain LJ Speech
recordings), slowed down for a calm delivery. Piper only runs here, on the Mac; the app ships
the finished clips. See docs/SAMPLES.md for sources, licences and how to set this up.

    python3 -m venv venv && venv/bin/pip install piper-tts
    venv/bin/python -m piper.download_voices en_US-ljspeech-medium --data-dir model
    venv/bin/python tools/build_voice.py model/en_US-ljspeech-medium.onnx samples/voice
"""
import pathlib, subprocess, sys, tempfile, warnings, wave
import numpy as np

warnings.simplefilter("ignore")
from piper import PiperVoice, SynthesisConfig

A = "[[ ˈeɪ ]]"            # a bare "A" is read as the article; this spells the letter's sound out

DEGREES = ["one", "flat two", "two", "flat three", "three", "four", "sharp four", "five", "flat six", "six", "flat seven", "seven"]
SOLFEGE = ["doe", "rah", "ray", "may", "me", "fah", "fee", "so", "lay", "lah", "tay", "tea"]   # Do Ra Re Me Mi Fa Fi Sol Le La Te Ti
NOTES = {  # clip id -> text
    "c": "C", "cs": "C-sharp", "db": "D-flat", "d": "D", "ds": "D-sharp", "eb": "E-flat", "e": "E", "f": "F",
    "fs": "F-sharp", "gb": "G-flat", "g": "G", "gs": "G-sharp", "ab": "A-flat", "a": A, "as": "A-sharp", "bb": "B-flat", "b": "B",
}
KEYS = ["C", "D-flat", "D", "E-flat", "E", "F", "F-sharp", "G", "A-flat", A, "B-flat", "B"]
SCALES = {  # ScaleKind id -> how to say it (two are respelled so they come out right)
    "major": "major", "minor": "natural minor", "harmonic": "harmonic minor", "melodic": "melodic minor",
    "majpent": "major pentatonic", "minpent": "minor pentatonic", "blues": "blues", "dorian": "Dorian",
    "phrygian": "Fridgian", "lydian": "Lydian", "mixolydian": "Mixolydian", "locrian": "Lowcrian",
    "wholetone": "whole tone", "chromatic": "chromatic",
}

def clips():
    for i, t in enumerate(DEGREES): yield f"deg_{i}", t
    for i, t in enumerate(SOLFEGE): yield f"sol_{i}", t
    for k, t in NOTES.items(): yield f"note_{k}", t
    for k, key in enumerate(KEYS):
        for sid, s in SCALES.items(): yield f"title_{k}_{sid}", f"{key} {s}"

def main(model, out):
    out = pathlib.Path(out); out.mkdir(parents=True, exist_ok=True)
    voice = PiperVoice.load(model)
    rate = voice.config.sample_rate
    calm = SynthesisConfig(length_scale=1.3, noise_scale=0.45, noise_w_scale=0.5)
    report = []
    with tempfile.TemporaryDirectory() as tmp:
        for name, text in clips():
            raw = pathlib.Path(tmp) / "raw.wav"
            with wave.open(str(raw), "wb") as w: voice.synthesize_wav(text + ".", w, syn_config=calm)
            with wave.open(str(raw), "rb") as w: x = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(np.float32) / 32768
            loud = np.flatnonzero(np.abs(x) > 0.02)
            if loud.size == 0: raise SystemExit(f"{name}: silent")
            pad = int(rate * 0.06)
            x = x[max(loud[0] - pad, 0): loud[-1] + pad * 3]
            x = x * (0.9 / np.abs(x).max())                         # same peak level for every clip
            fade = int(rate * 0.02)
            x[:fade] *= np.linspace(0, 1, fade); x[-fade * 3:] *= np.linspace(1, 0, fade * 3)
            clean = pathlib.Path(tmp) / "clean.wav"
            with wave.open(str(clean), "wb") as w:
                w.setnchannels(1); w.setsampwidth(2); w.setframerate(rate); w.writeframes((x * 32767).astype(np.int16).tobytes())
            subprocess.run(["afconvert", "-f", "m4af", "-d", "aac", "-b", "64000", str(clean), str(out / f"{name}.m4a")], check=True)
            report.append((name, text, len(x) / rate))
    for name, text, secs in report: print(f"{name:28s} {secs:5.2f}s  {text}")
    print(len(report), "clips,", sum(f.stat().st_size for f in out.glob("*.m4a")) // 1024, "KB")

if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
