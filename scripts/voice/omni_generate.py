#!/usr/bin/env python3
"""Make voice clips locally with OmniVoice (voice A clone). Resumable.

Run with the OmniVoice venv python:
  <venv>/bin/python scripts/voice/omni_generate.py [--limit N] [--pilot N] [--batch 8] [--retry-failed]
Reads build/voice/texts.json; skips keys in build/voice/done.json or already in build/voice/clips.
Writes build/voice/clips/<key>.ogg; failures go to build/voice/failed.json.
"""
import argparse, json, os, random, re, subprocess, sys, time
os.environ.setdefault("USE_HUB_KERNELS", "0")  # avoid Linux-only triton/liger-kernels on Windows
from pathlib import Path
import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent))
from common import VOICE, FFMPEG, SAMPLE_RATE, load_texts, load_state, save_state

REF = Path(__file__).resolve().parent / "ref"
LANG = {"id": "id", "ar": "arb", "en": "en", "ja": "ja"}
_JP_WITH_ROMAJI_RE = re.compile(r"^([\u3040-\u30ff\u4e00-\u9faf\sー・。、！？]+?)\s*\([^()]+\)$")


def prepare_for_tts(u):
    """Return (text_to_speak, omni_lang) without altering the unit's SHA-1 key."""
    text = u["text"]
    lang = LANG[u["lang"]]
    if u["lang"] == "id":
        m = _JP_WITH_ROMAJI_RE.match(text.strip())
        if m:
            return m.group(1).strip(), "ja"
    return text, lang
SLOW_SPEED = 0.8
CLIPS = VOICE / "clips"
FAILED = VOICE / "failed.json"


def estimate(u):
    return len(u["text"]) * (1.25 if u["slow"] else 1.0)


def pick_pilot(units, n, seed=7):
    rnd = random.Random(seed)
    groups = {}
    for u in units:
        L = len(u["text"])
        b = "short" if L <= 3 else "mid" if L <= 60 else "long"
        groups.setdefault((u["lang"], u["slow"], b), []).append(u)
    out, keys = [], sorted(groups, key=str)
    for k in keys:
        rnd.shuffle(groups[k])
    i = 0
    while len(out) < n and any(groups[k] for k in keys):
        k = keys[i % len(keys)]
        if groups[k]:
            out.append(groups[k].pop())
        i += 1
    return out


def trim(x, sr):
    a = np.abs(x)
    idx = np.where(a > 0.01 * max(a.max(), 1e-6))[0]
    if len(idx) == 0:
        return x
    pad = int(0.05 * sr)
    return x[max(0, idx[0] - pad): idx[-1] + pad + 1]


def check(x, sr, u, speak_text=None):
    """Return error string or None. x is the processed float clip."""
    dur = len(x) / sr
    n = len(speak_text if speak_text is not None else u["text"])
    if dur < 0.15:
        return "too short"
    rms = float(np.sqrt(np.mean(x ** 2)))
    if rms < 0.005:
        return "silent"
    if np.mean(np.abs(x) > 0.999) > 0.001:
        return "clipping"
    if n >= 8:
        per = dur / n
        lo, hi = (0.02, 0.45) if not u["slow"] else (0.03, 0.9)
        if not lo <= per <= hi:
            return f"dur/char {per:.3f}"
    elif dur > 4.0:
        return "short text too long"
    return None


def process(x, sr):
    x = trim(np.asarray(x, dtype=np.float32), sr)
    rms = float(np.sqrt(np.mean(x ** 2))) + 1e-9
    g = 10 ** (-20 / 20) / rms                 # target about -20 dBFS RMS
    g = min(g, 0.89 / (float(np.abs(x).max()) + 1e-9))   # peak cap -1 dB
    return x * g


def encode(x, path):
    pcm = x.astype("<f4").tobytes()
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_suffix(".tmp.ogg")
    r = subprocess.run([FFMPEG, "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(SAMPLE_RATE), "-ac", "1",
                        "-i", "-", "-c:a", "libopus", "-b:a", "24k", "-application", "voip",
                        "-ar", str(SAMPLE_RATE), "-f", "ogg", str(tmp)], input=pcm, capture_output=True)
    if r.returncode:
        raise RuntimeError(r.stderr.decode()[:200])
    tmp.replace(path)
    return path.stat().st_size


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--limit", type=int, default=0)
    ap.add_argument("--pilot", type=int, default=0, help="mixed sample of N units")
    ap.add_argument("--batch", type=int, default=8)
    ap.add_argument("--steps", type=int, default=32)
    ap.add_argument("--device", default="auto", choices=["auto", "cuda", "mps", "cpu"])
    ap.add_argument("--retry-failed", action="store_true", help="include units listed in failed.json")
    a = ap.parse_args()

    import torch, soundfile as sf
    from omnivoice import OmniVoice

    st = load_state()
    failed = json.loads(FAILED.read_text(encoding="utf-8")) if FAILED.exists() else {}
    units = load_texts()
    if a.pilot:
        units = pick_pilot(units, a.pilot)   # fixed sample (seeded), so a resume keeps the same 200
    elif a.limit:
        units = units[:a.limit]
    units = [u for u in units
             if u["key"] not in st["done"] and not (CLIPS / f"{u['key']}.ogg").exists()
             and (a.retry_failed or u["key"] not in failed)]
    print(f"pending {len(units)}", flush=True)
    if not units:
        return
    # Run highest-priority grade first (if texts.json carries "priority"), then similar lengths per batch.
    units.sort(key=lambda u: (u.get("priority", 9), estimate(u)))

    if a.device == "auto":
        device = "cuda" if torch.cuda.is_available() else ("mps" if torch.backends.mps.is_available() else "cpu")
    else:
        device = a.device
    dtype = torch.float16 if device in ("cuda", "mps") else torch.float32
    print(f"device={device} dtype={dtype} batch={a.batch} steps={a.steps}", flush=True)

    t0 = time.time()
    m = OmniVoice.from_pretrained("k2-fsa/OmniVoice", device_map=device, dtype=dtype)
    ref_text = (REF / "voice_a.txt").read_text(encoding="utf-8").strip()
    prompt = m.create_voice_clone_prompt(ref_audio=str(REF / "voice_a.wav"), ref_text=ref_text)
    print(f"load {time.time()-t0:.1f}s", flush=True)

    def run(batch, pairs=None):
        pairs = pairs or [prepare_for_tts(u) for u in batch]
        durs = []
        for u, (txt, _) in zip(batch, pairs):
            n = len(txt)
            durs.append((1.0 if u["slow"] else 0.7) if n <= 3 else None)   # minimum duration for syllables
        kw = dict(text=[t for t, _ in pairs], language=[lg for _, lg in pairs],
                  voice_clone_prompt=prompt, num_step=a.steps,
                  speed=[SLOW_SPEED if u["slow"] else 1.0 for u in batch])   # None crashes OmniVoice 0.2.1
        if any(d is not None for d in durs):
            kw["duration"] = durs
        return m.generate(**kw)

    def finish(u, x, speak_text=None):
        if x.size < 100:
            return "empty audio"
        y = process(x, SAMPLE_RATE)
        err = check(y, SAMPLE_RATE, u, speak_text)
        if err:
            return err
        size = encode(y, CLIPS / f"{u['key']}.ogg")
        st["done"][u["key"]] = {"bytes": size, "dur": round(len(y) / SAMPLE_RATE, 2), "maker": "omnivoice"}
        return None

    def attempt(batch):
        """Return list of (unit, error) for units that failed."""
        bad = []
        pairs = [prepare_for_tts(u) for u in batch]
        try:
            outs = run(batch, pairs)
        except Exception as e:
            if len(batch) == 1:
                return [(batch[0], f"exception {repr(e)[:120]}")]
            for u in batch:        # fall back to one by one
                bad += attempt([u])
            return bad
        for u, (speak_text, _), x in zip(batch, pairs, outs):
            x = x.detach().float().cpu().numpy() if hasattr(x, "detach") else x
            err = finish(u, np.asarray(x).squeeze(), speak_text)
            if err:
                bad.append((u, err))
        return bad

    retry, done_n, t1 = [], 0, time.time()
    for i in range(0, len(units), a.batch):
        batch = units[i:i + a.batch]
        retry += attempt(batch)
        save_state(st)
        done_n += len(batch)
        if (i // a.batch) % 10 == 0:
            el = time.time() - t1
            print(f"{done_n}/{len(units)} {el/done_n:.2f}s/unit elapsed {el/60:.1f}m", flush=True)
    # retry once, one at a time (a new random draw)
    still = []
    for u, err in retry:
        bad = attempt([u])
        if bad:
            still.append((u, bad[0][1]))
        save_state(st)
    for u, err in still:
        failed[u["key"]] = {"text": u["text"], "lang": u["lang"], "slow": u["slow"], "error": err}
    for k in list(failed):
        if k in st["done"]:
            del failed[k]
    FAILED.write_text(json.dumps(failed, ensure_ascii=False, indent=1), encoding="utf-8")
    el = time.time() - t1
    mb = sum(v["bytes"] for v in st["done"].values()) / 1e6
    print(f"finished {len(units)} units in {el/60:.1f} min ({el/len(units):.2f}s/unit), failed {len(still)}, "
          f"total clips {len(st['done'])} = {mb:.1f} MB", flush=True)


if __name__ == "__main__":
    main()
