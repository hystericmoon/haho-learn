#!/usr/bin/env python3
"""Step 4: cut incoming/NNN.wav into one clip per line and encode to Ogg Opus.

  split_batch.py [NNN ...]   (default: every open batch that has a WAV)
A batch is accepted only if the clip count matches and every clip's length is
plausible for its text. Otherwise it is marked failed, and its units get a
failure count so make_batches.py re-batches them in smaller groups.
"""
import array
import json
import subprocess
import sys
import wave
from common import *

FRAME = 0.02          # seconds per analysis frame
MIN_GAP = 0.7         # seconds of silence that can separate two lines
PAD = 0.12            # seconds kept around speech


def read_pcm(path):
    with wave.open(str(path), "rb") as w:
        if w.getnchannels() != 1 or w.getsampwidth() != 2:
            raise ValueError("need mono 16-bit WAV")
        rate = w.getframerate()
        a = array.array("h")
        a.frombytes(w.readframes(w.getnframes()))
    if rate != SAMPLE_RATE:
        raise ValueError(f"sample rate {rate}")
    return a


def frame_rms(a):
    n = int(SAMPLE_RATE * FRAME)
    out = []
    for i in range(0, len(a) - n + 1, n):
        seg = a[i:i + n]
        out.append((sum(x * x for x in seg) / n) ** 0.5)
    return out


def find_gaps(rms):
    """Return (start_frame, end_frame) of each silent run >= MIN_GAP."""
    if not rms:
        return []
    loud = sorted(rms)[int(len(rms) * 0.95)]
    thr = max(60.0, loud * 0.03)
    gaps, start = [], None
    for i, r in enumerate(rms + [1e9]):
        if r < thr:
            if start is None:
                start = i
        elif start is not None:
            if (i - start) * FRAME >= MIN_GAP:
                gaps.append((start, i))
            start = None
    return gaps, thr


def segments(rms, n_expected):
    gaps, thr = find_gaps(rms)
    # leading / trailing silence is not a separator
    inner = [g for g in gaps if g[0] > 0 and g[1] < len(rms)]
    if len(inner) < n_expected - 1:
        return None, f"found {len(inner) + 1} segments, need {n_expected}"
    if len(inner) > n_expected - 1:
        inner = sorted(sorted(inner, key=lambda g: g[1] - g[0], reverse=True)[:n_expected - 1])
    bounds = [0] + [x for g in inner for x in g] + [len(rms)]
    segs = []
    for i in range(0, len(bounds), 2):
        s, e = bounds[i], bounds[i + 1]
        while s < e and rms[s] < thr:
            s += 1
        while e > s and rms[e - 1] < thr:
            e -= 1
        segs.append((s, e))
    return segs, None


def encode(pcm, out):
    out.parent.mkdir(parents=True, exist_ok=True)
    cmd = [FFMPEG, "-v", "error", "-y", "-f", "s16le", "-ar", str(SAMPLE_RATE), "-ac", "1",
           "-i", "-", "-c:a", "libopus", "-b:a", "24k", "-ar", str(SAMPLE_RATE), "-f", "ogg", str(out)]
    subprocess.run(cmd, input=pcm.tobytes(), check=True)


def plausible(dur, chars):
    return 0.2 + 0.03 * chars <= dur <= 2.0 + 0.45 * chars


def process(nnn, st, texts_by_key):
    keys = json.loads((BATCHES / f"{nnn}.json").read_text())
    try:
        a = read_pcm(INCOMING / f"{nnn}.wav")
        rms = frame_rms(a)
        segs, err = segments(rms, len(keys))
    except Exception as e:
        segs, err = None, str(e)
    if segs is None:
        return False, err
    n = int(SAMPLE_RATE * FRAME)
    pad = int(PAD / FRAME)
    clips = []
    for key, (s, e) in zip(keys, segs):
        dur = (e - s) * FRAME
        chars = len(texts_by_key[key]["text"])
        if not plausible(dur, chars):
            return False, f"clip {key} length {dur:.2f}s for {chars} chars"
        s2, e2 = max(0, s - pad), min(len(rms), e + pad)
        clips.append((key, a[s2 * n:e2 * n]))
    for key, pcm in clips:
        out = CLIPS / f"{key}.ogg"
        encode(pcm, out)
        st["done"][key] = {"batch": nnn, "bytes": out.stat().st_size}
        st["failed"].pop(key, None)
    return True, f"{len(clips)} clips"


def main():
    st = load_state()
    texts = {u["key"]: u for u in load_texts()}
    want = sys.argv[1:] or [n for n, s in sorted(st["batches"].items())
                            if s == "open" and (INCOMING / f"{n}.wav").exists()]
    for nnn in want:
        ok, msg = process(nnn, st, texts)
        if ok:
            st["batches"][nnn] = "done"
        else:
            st["batches"][nnn] = "failed"
            for k in json.loads((BATCHES / f"{nnn}.json").read_text()):
                if k not in st["done"]:
                    st["failed"][k] = st["failed"].get(k, 0) + 1
        print(f"batch {nnn}: {'OK' if ok else 'FAILED'} - {msg}")
        save_state(st)
    if any(st["batches"].get(n) == "failed" for n in want):
        print("Run make_batches.py to re-batch failed units in smaller groups.")


if __name__ == "__main__":
    main()
