#!/usr/bin/env python3
"""
Turns long instrument recordings into short per-note app samples.

    python3 tools/build_hq_samples.py <instrument> <source_dir> <out_dir> [--seconds 2.5] [--check]

Each source file must be named <Note><Octave>.<ext> (C4, D#4, Bb3 ...; middle C = C4 = MIDI 60).
Decoding (FLAC/WAV, any bit depth) and AAC encoding use macOS afconvert, so no ffmpeg is needed.
The pure-Python pass in between trims leading silence, keeps `seconds` of audio, fades the tail,
normalizes the peak, and (with --check) estimates the pitch so mislabeled octaves are caught.
Output: <out_dir>/<midi>.m4a
"""
import argparse, math, os, re, struct, subprocess, sys, tempfile, wave

NAMES = {"C": 0, "C#": 1, "DB": 1, "D": 2, "D#": 3, "EB": 3, "E": 4, "F": 5, "F#": 6, "GB": 6,
         "G": 7, "G#": 8, "AB": 8, "A": 9, "A#": 10, "BB": 10, "B": 11}

def midi_of(name: str) -> int:
    m = re.match(r"^([A-Ga-g][#bB]?)(-?\d)$", name)
    if not m:
        raise ValueError(f"not a note name: {name}")
    return 12 * (int(m.group(2)) + 1) + NAMES[m.group(1).upper()]

def run(cmd):
    subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)

def decode(src: str, dst: str):
    """Any input afconvert reads -> 16-bit mono 44.1 kHz WAV."""
    run(["afconvert", "-f", "WAVE", "-d", "LEI16@44100", "-c", "1", src, dst])

def read_wav(path: str):
    """Minimal RIFF reader: handles plain PCM and WAVE_FORMAT_EXTENSIBLE (which afconvert writes)."""
    with open(path, "rb") as f:
        data = f.read()
    assert data[:4] == b"RIFF" and data[8:12] == b"WAVE", "not a WAV file"
    pos, rate, channels, bits, pcm = 12, None, None, None, None
    while pos + 8 <= len(data):
        cid, size = data[pos:pos + 4], struct.unpack("<I", data[pos + 4:pos + 8])[0]
        body = data[pos + 8:pos + 8 + size]
        if cid == b"fmt ":
            tag, channels, rate, _, _, bits = struct.unpack("<HHIIHH", body[:16])
            assert tag in (1, 0xFFFE), f"unsupported WAV format {tag}"
        elif cid == b"data":
            pcm = body
        pos += 8 + size + (size & 1)
    assert pcm is not None and channels == 1 and bits == 16, "expected 16-bit mono"
    return rate, list(struct.unpack("<%dh" % (len(pcm) // 2), pcm))

def write_wav(path: str, rate: int, samples):
    with wave.open(path, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(rate)
        w.writeframes(struct.pack("<%dh" % len(samples), *samples))

def estimate_pitch(samples, rate, start_s=0.3, window=8192, fmin=25.0, fmax=4500.0):
    """
    Normalized autocorrelation over the whole piano range. The global peak is the period;
    if a peak at half that lag is nearly as strong, the global peak was a double period.
    """
    s = samples[int(start_s * rate): int(start_s * rate) + window]
    if len(s) < window:
        return None
    mean = sum(s) / len(s)
    s = [x - mean for x in s]
    n = len(s)
    lo, hi = max(2, int(rate / fmax)), min(n // 2, int(rate / fmin))
    corr = {}
    for lag in range(lo, hi + 1):
        c = 0.0
        e1 = 0.0
        e2 = 0.0
        for i in range(n - lag):
            a, b = s[i], s[i + lag]
            c += a * b; e1 += a * a; e2 += b * b
        corr[lag] = c / math.sqrt(e1 * e2) if e1 and e2 else 0.0
    best = max(corr, key=corr.get)
    # A decaying pluck can score a multiple of the true period highest; take the shortest
    # lag (down to a quarter of the peak lag) that is nearly as strong as the peak.
    top = corr[best]
    for k in (4, 3, 2):
        sub = best // k
        if sub < lo:
            continue
        cand = max(range(max(lo, sub - 2), min(hi, sub + 2) + 1), key=lambda l: corr[l])
        if corr[cand] >= 0.9 * top:
            best = cand
            break
    a, b, c = corr.get(best - 1, 0), corr[best], corr.get(best + 1, 0)
    denom = (a - 2 * b + c)
    shift = 0.5 * (a - c) / denom if denom else 0.0
    return rate / (best + shift)

def hz_to_midi(hz: float) -> float:
    return 69 + 12 * math.log2(hz / 440.0)

def process(samples, rate, seconds, fade=0.5, onset_db=-40.0, target_rms_db=-13.0, peak_cap=0.95):
    peak = max(1, max(abs(x) for x in samples))
    thresh = peak * (10 ** (onset_db / 20))
    start = next((i for i, x in enumerate(samples) if abs(x) > thresh), 0)
    start = max(0, start - int(0.008 * rate))          # keep 8 ms of pre-attack
    # back up to the nearest zero crossing so the file never starts mid-wave (that clicks)
    while start > 0 and not (samples[start - 1] <= 0 <= samples[start] or samples[start - 1] >= 0 >= samples[start]):
        start -= 1
    n = int(seconds * rate)
    out = samples[start: start + n]
    if len(out) < n:                                      # short recording: pad with silence
        out += [0] * (n - len(out))
    nf = int(fade * rate)
    for i in range(nf):                                    # smooth fade-out
        g = 0.5 * (1 + math.cos(math.pi * i / nf))
        out[n - nf + i] = int(out[n - nf + i] * g)
    fi = int(0.006 * rate)                                 # 6 ms fade-in against clicks
    for i in range(min(fi, n)):
        out[i] = int(out[i] * i / fi)
    # loudness: match the early RMS of every note, then make sure nothing clips
    head = out[: int(0.3 * rate)]
    rms = math.sqrt(sum(x * x for x in head) / max(1, len(head))) / 32768
    gain = (10 ** (target_rms_db / 20)) / max(rms, 1e-6)
    pk = max(1, max(abs(x) for x in out)) / 32768
    gain = min(gain, peak_cap / pk)
    return [max(-32768, min(32767, int(x * gain))) for x in out]

def room(samples, rate, wet=0.12, decay=0.55):
    """
    A small room: four comb filters feeding two all-pass filters (Schroeder), mixed in quietly.
    Takes the sterile studio edge off a close-miked piano without turning it into a hall.
    """
    n = len(samples)
    combs = [int(rate * t) for t in (0.0253, 0.0269, 0.0290, 0.0307)]
    allp = [int(rate * t) for t in (0.0051, 0.0017)]
    out = [0.0] * n
    for d in combs:
        buf = [0.0] * d
        for i in range(n):
            y = buf[i % d]
            buf[i % d] = samples[i] + y * decay
            out[i] += y
    for d in allp:
        buf = [0.0] * d
        for i in range(n):
            x = out[i]; y = buf[i % d]
            v = x + y * -0.5
            buf[i % d] = v
            out[i] = y + v * 0.5
    g = wet / len(combs)
    mixed = [samples[i] + out[i] * g for i in range(n)]
    peak = max(1.0, max(abs(x) for x in mixed) / 32767.0)
    return [int(x / peak) for x in mixed]

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("instrument"); ap.add_argument("source_dir"); ap.add_argument("out_dir")
    ap.add_argument("--seconds", type=float, default=2.5)
    ap.add_argument("--check", action="store_true", help="estimate pitch and report mismatches")
    ap.add_argument("--bitrate", default="96000")
    ap.add_argument("--room", type=float, default=0.0, help="wet level of a small room reverb, e.g. 0.12")
    ap.add_argument("--transpose", type=int, default=0, help="semitones to add to the file name's note (VSCO flute names are an octave low: use 12)")
    a = ap.parse_args()
    os.makedirs(a.out_dir, exist_ok=True)
    files = sorted(f for f in os.listdir(a.source_dir) if f.lower().endswith((".flac", ".wav", ".aif", ".aiff")))
    bad = 0
    with tempfile.TemporaryDirectory() as tmp:
        for f in files:
            name = re.sub(r"v\d+$", "", os.path.splitext(f)[0])       # Salamander: C4v8 -> C4
            try:
                midi = midi_of(name) + a.transpose
            except ValueError:
                print(f"skip {f}: cannot read a note name"); continue
            raw = os.path.join(tmp, "raw.wav")
            decode(os.path.join(a.source_dir, f), raw)
            rate, samples = read_wav(raw)
            note = ""
            if a.check:
                hz = estimate_pitch(samples, rate)
                if hz:
                    est = hz_to_midi(hz)
                    diff = est - midi
                    note = f"  pitch {hz:7.1f} Hz = MIDI {est:5.1f} ({diff:+.1f})"
                    if abs(diff) > 0.6: note += "  <-- MISMATCH"; bad += 1
            out = process(samples, rate, a.seconds)
            if a.room > 0:
                out = room(out, rate, wet=a.room)
            trimmed = os.path.join(tmp, "trim.wav")
            write_wav(trimmed, rate, out)
            dst = os.path.join(a.out_dir, f"{midi}.m4a")
            run(["afconvert", "-f", "m4af", "-d", "aac", "-b", a.bitrate, trimmed, dst])
            print(f"{a.instrument}: {f:>14} -> {midi:3d}.m4a  {os.path.getsize(dst)//1024:4d} KB{note}")
    print(f"done: {len(files)} files" + (f", {bad} pitch mismatches" if a.check else ""))
    sys.exit(1 if bad else 0)

if __name__ == "__main__":
    main()
