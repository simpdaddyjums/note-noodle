#!/usr/bin/env python3
"""Decodes every samples/<inst>/<midi>.m4a and reports duration, peak, early RMS loudness, start click and pitch error."""
import os, struct, subprocess, sys, tempfile, math
sys.path.insert(0, os.path.dirname(__file__))
from build_hq_samples import read_wav, estimate_pitch, hz_to_midi

root = sys.argv[1] if len(sys.argv) > 1 else "samples"
with tempfile.TemporaryDirectory() as tmp:
    for inst in sorted(os.listdir(root)):
        d = os.path.join(root, inst)
        if not os.path.isdir(d): continue
        print(f"== {inst}")
        for f in sorted(os.listdir(d), key=lambda x: int(x.split('.')[0]) if x.split('.')[0].isdigit() else 0):
            if not f.endswith((".m4a", ".mp3")): continue
            midi = int(f.split('.')[0])
            wav = os.path.join(tmp, "x.wav")
            subprocess.run(["afconvert", "-f", "WAVE", "-d", "LEI16@44100", "-c", "1", os.path.join(d, f), wav], check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            rate, s = read_wav(wav)
            n = len(s); dur = n / rate
            peak = max(abs(x) for x in s) / 32768
            head = s[: int(0.3 * rate)]
            rms = math.sqrt(sum(x * x for x in head) / max(1, len(head))) / 32768
            rms_db = 20 * math.log10(max(rms, 1e-6))
            onset = next((i for i, x in enumerate(s) if abs(x) > 32768 * 0.01), n) / rate
            click = max(abs(s[i + 1] - s[i]) for i in range(min(200, n - 1))) / 32768
            hz = estimate_pitch(s, rate, start_s=0.25, window=8192) if 50 <= midi <= 96 else None
            err = (hz_to_midi(hz) - midi) if hz else None
            flag = ""
            if peak > 0.99: flag += " CLIP"
            if click > 0.2: flag += " CLICK"
            if onset > 0.05: flag += " LATE-ONSET"
            if err is not None and abs(err) > 0.6: flag += f" PITCH{err:+.1f}"
            print(f"{midi:4d} {dur:4.2f}s peak {peak:4.2f} rms {rms_db:6.1f} dB onset {onset*1000:5.1f}ms click {click:4.2f}{flag}")
