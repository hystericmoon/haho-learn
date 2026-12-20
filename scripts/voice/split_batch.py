#!/usr/bin/env python3
"""Step 4: cut incoming/NNN.wav into one clip per line and encode to Ogg Opus.

  split_batch.py [NNN ...]   (default: every open batch that has a WAV)
A batch is accepted only if the clip count matches and every clip's length is
plausible for its text. Otherwise it is marked failed, and its units get a
failure count so make_batches.py re-batches them in smaller groups.
"""
import array
import json
import math
import statistics
import subprocess
import sys
import wave
from common import *

FRAME = 0.02          # seconds per analysis frame
MIN_GAP = 0.40        # minimum silence candidate (seconds)
PAD = 0.12            # seconds kept around speech


def read_pcm(path):
    """Decode any WAV/MP3/M4A to 24 kHz mono 16-bit PCM so Playground downloads also work."""
    r = subprocess.run(
        [FFMPEG, "-v", "error", "-i", str(path), "-f", "s16le", "-ac", "1", "-ar", str(SAMPLE_RATE), "-"],
        capture_output=True, check=True,
    )
    a = array.array("h")
    a.frombytes(r.stdout)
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


def segments(rms, expected_chars):
    """Align N expected clips to candidate silence gaps using DP over gap duration + expected text length."""
    n_expected = len(expected_chars)
    gaps, thr = find_gaps(rms)
    # leading / trailing silence is not a separator
    inner = [g for g in gaps if g[0] > 0 and g[1] < len(rms)]
    if n_expected == 1:
        s, e = 0, len(rms)
        while s < e and rms[s] < thr:
            s += 1
        while e > s and rms[e - 1] < thr:
            e -= 1
        return [(s, e)], None
    if len(inner) < n_expected - 1:
        return None, f"found {len(inner) + 1} segments, need {n_expected}"

    # Precompute trimmed speech boundaries for every gap index (-1 = start, M = end)
    m = len(inner)
    # Candidate cut positions: gap j has silence [inner[j][0], inner[j][1]]
    starts = [0] + [g[1] for g in inner]
    ends = [g[0] for g in inner] + [len(rms)]
    gap_durs = [(g[1] - g[0]) * FRAME for g in inner]

    # Estimate total speech time (excluding the top N-1 longest pauses)
    top_pause_sum = sum(sorted(gap_durs, reverse=True)[: n_expected - 1])
    total_speech = max(1.0, len(rms) * FRAME - top_pause_sum)
    weights = [max(4.0, c + 4.0) for c in expected_chars]
    w_sum = sum(weights)
    exp_durs = [total_speech * (w / w_sum) for w in weights]

    # If candidate count equals needed cuts, no search required
    if m == n_expected - 1:
        chosen = list(range(m))
    else:
        # DP: dp[i][j] = min cost to place cut i (0..N-2) at candidate gap j (i..m-(N-1-i))
        k = n_expected - 1
        INF = 1e18
        dp = [[INF] * m for _ in range(k)]
        prev = [[-1] * m for _ in range(k)]

        def seg_cost(s_frame, e_frame, target_dur):
            dur = max(0.0, (e_frame - s_frame) * FRAME)
            ratio_err = abs(dur - target_dur) / max(target_dur, 0.7)
            return ratio_err * ratio_err

        def gap_penalty(gd):
            # Strongly reward >=0.85s inter-item pauses; penalize short internal pauses
            if gd >= 0.85:
                return -1.5 * min(gd, 2.0)
            if gd >= 0.65:
                return -0.5 * gd
            return 1.5 * (0.65 - gd)

        # Base case: first cut i = 0 at gap j
        for j in range(m - k + 1):
            dp[0][j] = seg_cost(starts[0], ends[j], exp_durs[0]) + gap_penalty(gap_durs[j])

        # Transitions: cut i at gap j, previous cut i-1 at gap p < j
        for i in range(1, k):
            lo_j = i
            hi_j = m - (k - i)
            for j in range(lo_j, hi_j + 1):
                gp = gap_penalty(gap_durs[j])
                best_c, best_p = INF, -1
                for p in range(i - 1, j):
                    c = dp[i - 1][p] + seg_cost(starts[p + 1], ends[j], exp_durs[i]) + gp
                    if c < best_c:
                        best_c, best_p = c, p
                dp[i][j] = best_c
                prev[i][j] = best_p

        # Add final segment cost (after last cut k-1 to end)
        best_total, last_j = INF, -1
        for j in range(k - 1, m):
            c = dp[k - 1][j] + seg_cost(starts[j + 1], ends[m], exp_durs[k])
            if c < best_total:
                best_total, last_j = c, j

        chosen = [0] * k
        cur = last_j
        for i in range(k - 1, -1, -1):
            chosen[i] = cur
            cur = prev[i][cur]

    picked = [inner[j] for j in chosen]
    bounds = [0] + [x for g in picked for x in g] + [len(rms)]
    segs = []
    for i in range(0, len(bounds), 2):
        s, e = bounds[i], bounds[i + 1]
        while s < e and rms[s] < thr:
            s += 1
        while e > s and rms[e - 1] < thr:
            e -= 1
        segs.append((s, e))
    return segs, None


def normalize_pcm(pcm):
    if not pcm:
        return pcm
    rms = (sum(x * x for x in pcm) / len(pcm)) ** 0.5
    peak = max(abs(x) for x in pcm)
    if rms < 1e-3 or peak == 0:
        return pcm
    target_rms = 32768.0 * (10 ** (-20 / 20))   # about -20 dBFS RMS
    gain = min(target_rms / rms, (32767.0 * 0.89) / peak)   # peak cap -1 dB
    return array.array("h", (max(-32768, min(32767, int(round(x * gain)))) for x in pcm))


def encode(pcm, out, slow=False):
    out.parent.mkdir(parents=True, exist_ok=True)
    tmp = out.with_suffix(".tmp.ogg")
    cmd = [FFMPEG, "-v", "error", "-y", "-f", "s16le", "-ar", str(SAMPLE_RATE), "-ac", "1", "-i", "-"]
    if slow:
        cmd += ["-filter:a", "atempo=0.8"]
    cmd += ["-c:a", "libopus", "-b:a", "24k", "-application", "voip",
            "-ar", str(SAMPLE_RATE), "-f", "ogg", str(tmp)]
    subprocess.run(cmd, input=normalize_pcm(pcm).tobytes(), check=True)
    tmp.replace(out)


def plausible(dur, chars):
    return max(0.15, 0.08 + 0.025 * chars) <= dur <= 1.8 + 0.22 * chars


def pearson_corr(xs, ys):
    n = len(xs)
    if n < 3:
        return 1.0
    mx, my = sum(xs) / n, sum(ys) / n
    vx = sum((x - mx) ** 2 for x in xs)
    vy = sum((y - my) ** 2 for y in ys)
    if vx < 1e-9 or vy < 1e-9:
        return 1.0
    return sum((x - mx) * (y - my) for x, y in zip(xs, ys)) / math.sqrt(vx * vy)


def relative_outlier(dur, chars, rate):
    if chars < 10:
        return False
    exp_dur = rate * chars + 0.25
    return dur > max(exp_dur * 1.65, exp_dur + 0.85) or dur < min(exp_dur * 0.55, exp_dur - 0.75)


def _batch_texts(nnn, keys, texts_by_key):
    """Return expected text for each key, falling back to NNN.txt if a key left texts.json."""
    fallback = None
    out = []
    for i, k in enumerate(keys):
        if k in texts_by_key:
            out.append(texts_by_key[k]["text"])
            continue
        if fallback is None:
            raw = (BATCHES / f"{nnn}.txt").read_text(encoding="utf-8").strip()
            fallback = raw.split("\n\n<long pause> <long pause> <long pause>\n\n")
        out.append(fallback[i] if i < len(fallback) else "")
    return out


def process(nnn, st, texts_by_key):
    keys = json.loads((BATCHES / f"{nnn}.json").read_text())
    batch_texts = _batch_texts(nnn, keys, texts_by_key)
    expected_chars = [len(t) for t in batch_texts]
    try:
        a = read_pcm(INCOMING / f"{nnn}.wav")
        rms = frame_rms(a)
        segs, err = segments(rms, expected_chars)
    except Exception as e:
        segs, err = None, str(e)
    if segs is None:
        return False, err
    n = int(SAMPLE_RATE * FRAME)
    pad = int(PAD / FRAME)
    durs = [(e - s) * FRAME for (s, e) in segs]
    rates = [d / max(c, 1) for d, c in zip(durs, expected_chars) if c >= 6 and d > 0]
    med_rate = statistics.median(rates) if rates else 0.085
    rate = max(0.06, min(0.14, med_rate))

    if len(keys) >= 8:
        r = pearson_corr(expected_chars, durs)
        if r < 0.88:
            return False, f"low duration-length correlation r={r:.3f}"

    good, bad = [], []
    for key, text, (s, e), dur in zip(keys, batch_texts, segs, durs):
        chars = len(text)
        if not plausible(dur, chars):
            bad.append((key, f"length {dur:.2f}s for {chars} chars"))
            continue
        if relative_outlier(dur, chars, rate):
            bad.append((key, f"ratio {dur:.2f}s for {chars} chars (rate {rate:.3f})"))
            continue
        if key not in texts_by_key:
            continue
        s2, e2 = max(0, s - pad), min(len(rms), e + pad)
        good.append((key, a[s2 * n:e2 * n]))
    # If more than 2 clips (or >10%) fail in one batch, reject the whole batch (likely misaligned/truncated).
    if len(bad) > 2 or (len(keys) > 0 and len(bad) / len(keys) > 0.10):
        k, reason = bad[0]
        return False, f"{len(bad)} bad clips (first: {k} {reason})"
    for key, pcm in good:
        out = CLIPS / f"{key}.ogg"
        slow = bool(texts_by_key[key].get("slow"))
        encode(pcm, out, slow=slow)
        dur = (len(pcm) / SAMPLE_RATE) / (0.8 if slow else 1.0)
        st["done"][key] = {"batch": nnn, "bytes": out.stat().st_size, "dur": round(dur, 2), "maker": "gemini"}
        st["failed"].pop(key, None)
    for key, _ in bad:
        if key in texts_by_key and key not in st["done"]:
            st["failed"][key] = st["failed"].get(key, 0) + 1
    if bad:
        return True, f"{len(good)} clips OK, {len(bad)} queued for retry"
    return True, f"{len(good)} clips"


def main():
    st = load_gemini_state()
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
        save_gemini_state(st)
    if any(st["batches"].get(n) == "failed" for n in want):
        print("Run make_batches.py to re-batch failed units in smaller groups.")


if __name__ == "__main__":
    main()
