#!/usr/bin/env python3
"""High-throughput resumable Higgs Audio v3 generator via local vllm-omni server.

Features:
- Uses continuous batching in vllm-omni with concurrent worker requests (default 10).
- Consistent native speaker per language (ID -> voice_a.wav, EN -> en_ref.wav,
  AR -> ar_ref.wav, JA -> ja_ref.wav) so voice never flips randomly between clips.
- Strips inline Japanese '(romaji)' duplicates while keeping Indonesian meanings '(biru)'.
- Detects pure-English 'binggris' feedback sentences mis-tagged as 'id' and routes to 'en'.
- Saves Opus 24 kHz mono .ogg (-20 dBFS RMS, -1 dB peak cap) + incremental zip bundles.
- Resumable via <out-dir>/done.json and failed.json.
"""
import argparse
import base64
import concurrent.futures
import io
import json
import pathlib
import re
import shutil
import subprocess
import sys
import threading
import time
import zipfile
from pathlib import Path

import numpy as np
import requests
import soundfile as sf

SAMPLE_RATE = 24000
MODEL_ID = "bosonai/higgs-audio-v3-tts-4b"

_JP_WITH_ROMAJI_RE = re.compile(r"^([\u3040-\u30ff\u4e00-\u9faf\sー・。、！？]+?)\s*\([^()]+\)$")
_JP_INLINE_PAREN_RE = re.compile(r"([\u3040-\u30ff\u4e00-\u9fafー・\s]+?)\s*\(([^()]+)\)")
_KANA_TO_ROM = {
    "あ": "a", "い": "i", "う": "u", "え": "e", "お": "o",
    "か": "ka", "き": "ki", "く": "ku", "け": "ke", "こ": "ko",
    "さ": "sa", "し": "shi", "す": "su", "せ": "se", "そ": "so",
    "た": "ta", "ち": "chi", "つ": "tsu", "て": "te", "と": "to",
    "な": "na", "に": "ni", "ぬ": "nu", "ね": "ne", "の": "no",
    "は": "ha", "ひ": "hi", "ふ": "fu", "へ": "he", "ほ": "ho",
    "ま": "ma", "み": "mi", "む": "mu", "め": "me", "も": "mo",
    "や": "ya", "ゆ": "yu", "よ": "yo",
    "ら": "ra", "り": "ri", "る": "ru", "れ": "re", "ろ": "ro",
    "わ": "wa", "を": "wo", "ん": "n",
    "が": "ga", "ぎ": "gi", "ぐ": "gu", "げ": "ge", "ご": "go",
    "ざ": "za", "じ": "ji", "ず": "zu", "ぜ": "ze", "ぞ": "zo",
    "だ": "da", "ぢ": "ji", "づ": "zu", "で": "de", "ど": "do",
    "ば": "ba", "び": "bi", "ぶ": "bu", "べ": "be", "ぼ": "bo",
    "ぱ": "pa", "ぴ": "pi", "ぷ": "pu", "ぺ": "pe", "ぽ": "po",
    "ゃ": "ya", "ゅ": "yu", "ょ": "yo", "っ": "", "ー": "",
    "ぁ": "a", "ぃ": "i", "ぅ": "u", "ぇ": "e", "ぉ": "o",
}
_ID_WORDS = {
    "adalah", "sama", "dengan", "yang", "dan", "di", "ke", "dari", "untuk", "artinya",
    "pilih", "bahasa", "inggris", "indonesia", "apa", "tidak", "itu", "ini", "dalam",
    "pada", "atau", "juga", "kalau", "jika", "bukan", "benar", "salah", "contoh", "kata",
    "kalimat", "jawabannya", "jawaban", "menggunakan", "berarti", "diucapkan", "bisa",
    "akan", "kita", "kamu", "aku", "saya", "dia", "mereka", "dua", "tiga", "empat",
    "lima", "rupiah", "masing", "berjumlah", "sebelum", "sesudah", "tanda", "atas",
}
_EN_CUES = {
    "the", "went", "ate", "says", "last", "with", "is", "are", "was", "were", "has",
    "have", "he", "she", "they", "we", "my", "your", "this", "that", "what", "where",
    "who", "to", "in", "by", "for", "from", "and", "not", "today", "yesterday", "school",
    "family", "car", "train", "bus", "delicious", "sweet", "fried", "rice", "count",
}


def _kana_to_rom(s: str) -> str:
    out = []
    for ch in s:
        if 0x30A1 <= ord(ch) <= 0x30F6:
            ch = chr(ord(ch) - 0x60)
        out.append(_KANA_TO_ROM.get(ch, ""))
    r = "".join(out)
    for a, b in (
        ("shiy", "sh"), ("chiy", "ch"), ("jiy", "j"),
        ("kiyu", "kyu"), ("kiya", "kya"), ("kiyo", "kyo"),
        ("giyu", "gyu"), ("giya", "gya"), ("giyo", "gyo"),
        ("niyu", "nyu"), ("niya", "nya"), ("niyo", "nyo"),
        ("hiyu", "hyu"), ("hiya", "hya"), ("hiyo", "hyo"),
        ("miyu", "myu"), ("miya", "mya"), ("miyo", "myo"),
        ("riyu", "ryu"), ("riya", "rya"), ("riyo", "ryo"),
        ("biyu", "byu"), ("biya", "bya"), ("biyo", "byo"),
        ("piyu", "pyu"), ("piya", "pya"), ("piyo", "pyo"),
    ):
        r = r.replace(a, b)
    return re.sub(r"[^a-z]", "", r)


def _is_romaji_dup(jp: str, paren: str) -> bool:
    jr = _kana_to_rom(jp)
    pr = re.sub(r"[^a-z]", "", paren.lower())
    if not jr or not pr:
        return False
    norm = lambda x: x.replace("ou", "o").replace("oo", "o").replace("uu", "u").replace("ei", "e").replace("wa", "a").replace("ha", "a")
    return jr == pr or norm(jr) == norm(pr) or (len(jr) >= 3 and jr[:3] == pr[:3])


def _strip_inline_jp_romaji(text: str) -> str:
    def repl(m):
        jp, paren = m.group(1), m.group(2)
        if re.search(r"[\u3040-\u30ff\u4e00-\u9faf]", jp) and _is_romaji_dup(jp.strip(), paren.strip()):
            return jp.rstrip()
        return m.group(0)
    return _JP_INLINE_PAREN_RE.sub(repl, text)


def _is_mistagged_english(unit) -> bool:
    if unit.get("lang") != "id" or not unit.get("source", "").startswith("binggris/"):
        return False
    words = set(re.findall(r"[a-z]+", unit["text"].lower()))
    if len(words) < 3 or (words & _ID_WORDS):
        return False
    return bool(words & _EN_CUES)


def _ensure_terminal_punct(text: str, lang: str) -> str:
    t = text.strip()
    if not t:
        return t
    if lang in ("id", "en"):
        if t[-1] not in ".?!…":
            t = t.rstrip(",;: ") + "."
    return t


def prepare_text(unit):
    """Return (speak_text, speak_lang) without altering the unit's SHA-1 key."""
    text = unit["text"].strip()
    lang = unit["lang"]
    if _is_mistagged_english(unit):
        return _ensure_terminal_punct(text, "en"), "en"
    if lang == "id":
        m = _JP_WITH_ROMAJI_RE.match(text)
        if m:
            return m.group(1).strip(), "ja"
        text = _strip_inline_jp_romaji(text)
    return _ensure_terminal_punct(text, lang), lang


def trim(x, sr):
    a = np.abs(x)
    idx = np.where(a > 0.01 * max(float(a.max()), 1e-6))[0]
    if len(idx) == 0:
        return x
    pad_head = int(0.05 * sr)
    pad_tail = int(0.08 * sr)
    return x[max(0, idx[0] - pad_head) : idx[-1] + pad_tail + 1]


def normalize_audio(x, sr):
    x = np.asarray(x, dtype=np.float32)
    if x.ndim > 1:
        x = x.mean(axis=1)
    x = trim(x, sr)
    rms = float(np.sqrt(np.mean(x ** 2))) + 1e-9
    g = min(10 ** (-20 / 20) / rms, 0.89 / (float(np.abs(x).max()) + 1e-9))
    return x * g


def _rms_peak_and_edges(x, sr):
    win = max(1, int(0.025 * sr))
    w10 = max(1, int(0.010 * sr))
    sq = x * x
    n = len(sq)
    if n <= win:
        r = float(np.sqrt(sq.mean()))
        return r, r, r, r
    # Compute peak over non-overlapping windows PLUS the final window so tail pops are never missed.
    m = (n // win) * win
    mx = float(np.sqrt(sq[:m].reshape(-1, win).mean(axis=1).max()))
    head_r = float(np.sqrt(sq[:win].mean()))
    tail_r = float(np.sqrt(sq[-win:].mean()))
    tail10_r = float(np.sqrt(sq[-w10:].mean()))
    mx = max(mx, head_r, tail_r, tail10_r, 1e-9)
    return mx, head_r, tail_r, tail10_r


def qa_check(x, sr, unit, speak_text):
    dur = len(x) / sr
    n = len(speak_text)
    if dur < 0.15:
        return f"too_short ({dur:.2f}s)"
    rms = float(np.sqrt(np.mean(x ** 2)))
    if rms < 0.005:
        return "silent"
    if float(np.mean(np.abs(x) > 0.999)) > 0.001:
        return "clipping"
    mx, head_r, tail_r, tail10_r = _rms_peak_and_edges(x, sr)
    if head_r / mx > 0.10:
        return f"head_cutoff ({head_r/mx*100:.0f}%)"
    if tail_r / mx > 0.10 or tail10_r / mx > 0.12:
        return f"tail_cutoff ({max(tail_r, tail10_r)/mx*100:.0f}%)"
    if n >= 8:
        per = dur / n
        lo, hi = (0.02, 0.45) if not unit.get("slow") else (0.03, 0.95)
        if not lo <= per <= hi:
            return f"dur_per_char ({per:.3f}s)"
    elif dur > 4.5:
        return f"short_text_too_long ({dur:.2f}s)"
    return None


def encode_ogg(x, in_sr, out_path: Path, slow: bool = False):
    pcm = x.astype("<f4").tobytes()
    out_path.parent.mkdir(parents=True, exist_ok=True)
    tmp = out_path.with_suffix(".tmp.ogg")
    cmd = ["ffmpeg", "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(in_sr), "-ac", "1", "-i", "-"]
    if slow:
        cmd += ["-filter:a", "atempo=0.82"]
    cmd += ["-c:a", "libopus", "-b:a", "24k", "-application", "voip", "-ar", str(SAMPLE_RATE), "-f", "ogg", str(tmp)]
    r = subprocess.run(cmd, input=pcm, capture_output=True)
    if r.returncode:
        raise RuntimeError(r.stderr.decode(errors="replace")[:200])
    tmp.replace(out_path)
    return out_path.stat().st_size


def wav_to_uri(path: Path) -> str:
    b64 = base64.b64encode(path.read_bytes()).decode("ascii")
    return f"data:audio/wav;base64,{b64}"


def load_json(path: Path, default):
    if path.exists():
        return json.loads(path.read_text(encoding="utf-8"))
    return default


def save_json_atomic(path: Path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_suffix(path.suffix + ".tmp")
    tmp.write_text(json.dumps(data, ensure_ascii=False, indent=1, sort_keys=True), encoding="utf-8")
    tmp.replace(path)


def wait_server(port: int, proc, log_path: Path, max_wait_s: int = 600):
    t0 = time.time()
    i = 0
    while time.time() - t0 < max_wait_s:
        if proc.poll() is not None:
            print("ERROR: vllm server exited early!", flush=True)
            print(log_path.read_text(errors="ignore")[-3000:], flush=True)
            raise RuntimeError("vllm exited")
        try:
            r = requests.get(f"http://127.0.0.1:{port}/health", timeout=2)
            if r.status_code == 200:
                print(f"Higgs server ready in {time.time() - t0:.1f}s!", flush=True)
                return
        except Exception:
            pass
        if i % 6 == 0:
            print(f"  waiting for Higgs server... ({int(time.time()-t0)}s)", flush=True)
        i += 1
        time.sleep(5)
    raise RuntimeError("Timed out waiting for Higgs server")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--texts", required=True)
    ap.add_argument("--ref-id-wav", required=True)
    ap.add_argument("--ref-id-text", required=True)
    ap.add_argument("--ref-en-wav", default="")
    ap.add_argument("--ref-en-text", default="Zaid went to Bogor last Sunday.")
    ap.add_argument("--ref-ar-wav", default="")
    ap.add_argument("--ref-ar-text", default="بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ")
    ap.add_argument("--ref-ja-wav", default="")
    ap.add_argument("--ref-ja-text", default="こんにちは！きょうもいっしょに、たのしくべんきょうしましょう。")
    ap.add_argument("--out-dir", required=True)
    ap.add_argument("--priority-max", type=int, default=1)
    ap.add_argument("--limit", type=int, default=0)
    ap.add_argument("--concurrency", type=int, default=10)
    ap.add_argument("--save-every", type=int, default=200)
    ap.add_argument("--retries", type=int, default=3)
    ap.add_argument("--port", type=int, default=8095)
    args = ap.parse_args()

    if not shutil.which("ffmpeg"):
        raise RuntimeError("ffmpeg not found on PATH")

    out_dir = Path(args.out_dir)
    out_clips = out_dir / "clips"
    zips_dir = out_dir / "zips"
    out_clips.mkdir(parents=True, exist_ok=True)
    zips_dir.mkdir(parents=True, exist_ok=True)

    done_path = out_dir / "done.json"
    failed_path = out_dir / "failed.json"
    state = load_json(done_path, {"engine": "higgs-v3", "done": {}, "next_zip": 1})
    failed = load_json(failed_path, {})

    units = json.loads(Path(args.texts).read_text(encoding="utf-8"))
    units = [u for u in units if int(u.get("priority", 5)) <= args.priority_max]
    units.sort(key=lambda u: (int(u.get("priority", 5)), u.get("lang", ""), u["key"]))

    todo = [u for u in units if u["key"] not in state["done"] and not (out_clips / f"{u['key']}.ogg").exists()]
    if args.limit > 0:
        todo = todo[: args.limit]

    print(f"Higgs v3 | priority<={args.priority_max} | concurrency={args.concurrency} | done={len(state['done'])} todo={len(todo)}", flush=True)
    if not todo:
        print("Nothing left to generate!", flush=True)
        return

    log_path = Path("/content/higgs_srv.log")
    log_f = open(log_path, "w")
    proc = subprocess.Popen(
        ["vllm", "serve", MODEL_ID, "--omni", "--host", "127.0.0.1", "--port", str(args.port), "--trust-remote-code"],
        stdout=log_f, stderr=subprocess.STDOUT,
    )

    try:
        wait_server(args.port, proc, log_path)
        url = f"http://127.0.0.1:{args.port}/v1/audio/speech"

        # Build consistent per-language reference anchors.
        refs = {
            "id": (wav_to_uri(Path(args.ref_id_wav)), Path(args.ref_id_text).read_text(encoding="utf-8").strip()),
        }
        if args.ref_en_wav and Path(args.ref_en_wav).exists():
            refs["en"] = (wav_to_uri(Path(args.ref_en_wav)), args.ref_en_text)
        if args.ref_ar_wav and Path(args.ref_ar_wav).exists():
            refs["ar"] = (wav_to_uri(Path(args.ref_ar_wav)), args.ref_ar_text)
        if args.ref_ja_wav and Path(args.ref_ja_wav).exists():
            ja_txt = Path(args.ref_ja_text).read_text(encoding="utf-8").strip() if Path(args.ref_ja_text).exists() else args.ref_ja_text
            refs["ja"] = (wav_to_uri(Path(args.ref_ja_wav)), ja_txt)

        # Ensure EN / AR / JA anchors exist if not uploaded.
        for lang, sample_text in (("en", args.ref_en_text), ("ar", args.ref_ar_text), ("ja", args.ref_ja_text)):
            if lang not in refs:
                print(f"Generating native {lang.upper()} reference anchor...", flush=True)
                rr = requests.post(url, json={"model": MODEL_ID, "input": sample_text, "voice": "default", "response_format": "wav"}, timeout=180)
                if rr.status_code == 200:
                    rp = out_dir / f"{lang}_ref.wav"
                    rp.write_bytes(rr.content)
                    refs[lang] = (wav_to_uri(rp), sample_text)
                    print(f"  {lang.upper()} anchor ready!", flush=True)

        print("Active voice anchors:", list(refs.keys()), flush=True)

        lock = threading.Lock()
        pending_zip = []
        counters = {"processed": 0, "made": 0, "t0": time.time()}
        sess_local = threading.local()

        def get_sess():
            if not hasattr(sess_local, "s"):
                sess_local.s = requests.Session()
            return sess_local.s

        def flush_zip():
            if not pending_zip:
                return
            idx = state.get("next_zip", 1)
            zp = zips_dir / f"batch-{idx:04d}.zip"
            tmp = zp.with_suffix(".tmp.zip")
            with zipfile.ZipFile(tmp, "w", zipfile.ZIP_STORED) as zf:
                for p in pending_zip:
                    zf.write(p, p.name)
            tmp.replace(zp)
            state["next_zip"] = idx + 1
            pending_zip.clear()
            print(f"  [ZIP] saved {zp.name} ({zp.stat().st_size / 1e6:.2f} MB)", flush=True)

        def do_one(u):
            key = u["key"]
            speak_text, speak_lang = prepare_text(u)
            payload = {"model": MODEL_ID, "input": speak_text, "voice": "default", "response_format": "wav"}
            if speak_lang in refs:
                payload["ref_audio"], payload["ref_text"] = refs[speak_lang]

            last_err = None
            sess = get_sess()
            for attempt in range(args.retries):
                try:
                    cur_text = speak_text if attempt == 0 else (speak_text.rstrip(". ") + "." if attempt % 2 == 1 else speak_text)
                    req_payload = dict(payload, input=cur_text)
                    resp = sess.post(url, json=req_payload, timeout=180)
                    if resp.status_code != 200:
                        last_err = f"HTTP {resp.status_code}: {resp.text[:120]}"
                        time.sleep(1.0)
                        continue
                    wav, sr = sf.read(io.BytesIO(resp.content), dtype="float32")
                    x = normalize_audio(wav, sr)
                    err = qa_check(x, sr, u, speak_text)
                    if err is None:
                        clip_path = out_clips / f"{key}.ogg"
                        nbytes = encode_ogg(x, sr, clip_path, slow=bool(u.get("slow")))
                        with lock:
                            state["done"][key] = {"bytes": nbytes, "lang": speak_lang, "dur": round(len(x) / sr, 2)}
                            failed.pop(key, None)
                            pending_zip.append(clip_path)
                            counters["made"] += 1
                        last_err = None
                        break
                    last_err = err
                except Exception as exc:  # noqa: BLE001
                    last_err = f"{type(exc).__name__}: {exc}"
                    time.sleep(1.0)

            with lock:
                counters["processed"] += 1
                if last_err is not None:
                    failed[key] = {"error": last_err, "text": speak_text, "lang": speak_lang}
                    print(f"  [FAIL] {key} ({speak_lang}): {last_err}", flush=True)
                p = counters["processed"]
                if p <= 5 or p % args.save_every == 0 or p == len(todo):
                    if p % args.save_every == 0 or p == len(todo):
                        flush_zip()
                        save_json_atomic(done_path, state)
                        save_json_atomic(failed_path, failed)
                    el = time.time() - counters["t0"]
                    rate = p / max(el, 0.1)
                    eta_m = (len(todo) - p) / max(rate, 0.01) / 60
                    print(f"[{p}/{len(todo)}] made={counters['made']} fail={len(failed)} rate={rate:.2f}/s eta={eta_m:.1f}m", flush=True)

        with concurrent.futures.ThreadPoolExecutor(max_workers=args.concurrency) as ex:
            list(ex.map(do_one, todo))

    finally:
        proc.terminate()
        try:
            proc.wait(timeout=15)
        except Exception:
            proc.kill()
        log_f.close()


if __name__ == "__main__":
    main()
