#!/usr/bin/env python3
"""Resumable VoxCPM2 voice-pack generator for Haho Learn (Male or Female).

Designed for Google Colab GPUs (L4 or A100), saving Opus 24 kHz .ogg clips
matching the Android app format. Safe to stop and resume at any time:
completed clip keys are tracked in <out-dir>/done.json and bundled into
incremental zip archives in <out-dir>/zips/ so nothing is lost on disconnect.

Examples:
  # Kelas 1 + Core (priority 0 = 7,376 clips) for Male voice:
  python voxcpm_colab.py --voice male --texts /content/texts.json \
    --ref-wav /content/voice_a.wav --ref-text /content/voice_a.txt \
    --out-dir /content/drive/MyDrive/haho-voice-voxcpm/male --priority-max 0

  # Quick smoke test (10 clips):
  python voxcpm_colab.py --voice female --texts /content/texts.json \
    --ref-wav /content/voice_f.wav --ref-text /content/voice_f.txt \
    --out-dir /content/voxcpm_out/female --limit 10
"""
import argparse
import asyncio
import json
import os
import pathlib
import re
import shutil
import subprocess
import sys
import time
import zipfile
from pathlib import Path

import numpy as np

SAMPLE_RATE = 24000
_JP_WITH_ROMAJI_RE = re.compile(r"^([\u3040-\u30ff\u4e00-\u9faf\sー・。、！？]+?)\s*\([^()]+\)$")


def prepare_text(unit):
    """Strip romaji suffix from pure Japanese+romaji options without changing clip key."""
    text = unit["text"].strip()
    lang = unit["lang"]
    if lang == "id":
        m = _JP_WITH_ROMAJI_RE.match(text)
        if m:
            return m.group(1).strip(), "ja"
    return text, lang


def trim(x, sr):
    a = np.abs(x)
    idx = np.where(a > 0.01 * max(float(a.max()), 1e-6))[0]
    if len(idx) == 0:
        return x
    pad = int(0.05 * sr)
    return x[max(0, idx[0] - pad) : idx[-1] + pad + 1]


def normalize_audio(x, sr):
    x = trim(np.asarray(x, dtype=np.float32).squeeze(), sr)
    rms = float(np.sqrt(np.mean(x ** 2))) + 1e-9
    g = min(10 ** (-20 / 20) / rms, 0.89 / (float(np.abs(x).max()) + 1e-9))
    return x * g


def qa_check(x, sr, unit, speak_text):
    """Return error string if clip looks broken/glitched, else None."""
    dur = len(x) / sr
    n = len(speak_text)
    if dur < 0.15:
        return f"too_short ({dur:.2f}s)"
    rms = float(np.sqrt(np.mean(x ** 2)))
    if rms < 0.005:
        return "silent"
    if float(np.mean(np.abs(x) > 0.999)) > 0.001:
        return "clipping"
    if n >= 8:
        per = dur / n
        lo, hi = (0.02, 0.45) if not unit.get("slow") else (0.03, 0.95)
        if not lo <= per <= hi:
            return f"dur_per_char ({per:.3f}s)"
    elif dur > 4.0:
        return f"short_text_too_long ({dur:.2f}s)"
    return None


def encode_ogg(x, in_sr, out_path: Path, slow: bool = False):
    """Resample to 24 kHz mono and encode Opus 24k .ogg matching Haho Learn."""
    pcm = x.astype("<f4").tobytes()
    out_path.parent.mkdir(parents=True, exist_ok=True)
    tmp = out_path.with_suffix(".tmp.ogg")
    cmd = [
        "ffmpeg", "-y", "-loglevel", "error",
        "-f", "f32le", "-ar", str(in_sr), "-ac", "1", "-i", "-",
    ]
    if slow:
        cmd += ["-filter:a", "atempo=0.82"]
    cmd += [
        "-c:a", "libopus", "-b:a", "24k", "-application", "voip",
        "-ar", str(SAMPLE_RATE), "-f", "ogg", str(tmp),
    ]
    r = subprocess.run(cmd, input=pcm, capture_output=True)
    if r.returncode:
        raise RuntimeError(r.stderr.decode(errors="replace")[:200])
    tmp.replace(out_path)
    return out_path.stat().st_size


def load_json(path: Path, default):
    if path.exists():
        return json.loads(path.read_text(encoding="utf-8"))
    return default


def save_json_atomic(path: Path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_suffix(path.suffix + ".tmp")
    tmp.write_text(json.dumps(data, ensure_ascii=False, indent=1, sort_keys=True), encoding="utf-8")
    tmp.replace(path)


def flush_zip_bundle(pending_files, zips_dir: Path, state: dict):
    """Pack newly generated clips into one zip so Drive sync stays super fast."""
    if not pending_files:
        return
    zips_dir.mkdir(parents=True, exist_ok=True)
    idx = state.get("next_zip", 1)
    zip_path = zips_dir / f"batch-{idx:04d}.zip"
    tmp_zip = zip_path.with_suffix(".tmp.zip")
    with zipfile.ZipFile(tmp_zip, "w", zipfile.ZIP_STORED) as zf:
        for p in pending_files:
            zf.write(p, p.name)
    tmp_zip.replace(zip_path)
    state["next_zip"] = idx + 1
    pending_files.clear()
    print(f"  [ZIP] saved {zip_path.name} ({zip_path.stat().st_size / 1e6:.2f} MB)", flush=True)


def run_standard(args, todo, out_clips: Path, zips_dir: Path, state: dict, failed: dict, ref_wav: str, ref_text: str):
    from voxcpm import VoxCPM

    t_load = time.time()
    model = VoxCPM.from_pretrained("openbmb/VoxCPM2", load_denoiser=False)
    sr = getattr(model.tts_model, "sample_rate", 48000)
    print(f"VoxCPM2 loaded in {time.time() - t_load:.1f}s (sr={sr})", flush=True)

    # Warm-up
    _ = model.generate(text="Halo", reference_wav_path=ref_wav, cfg_value=2.0, inference_timesteps=args.steps)

    t0 = time.time()
    made = 0
    pending_zip = []
    done_path = out_clips.parent / "done.json"
    failed_path = out_clips.parent / "failed.json"

    for i, u in enumerate(todo, 1):
        key = u["key"]
        speak_text, speak_lang = prepare_text(u)
        kw = dict(
            text=speak_text,
            reference_wav_path=ref_wav,
            cfg_value=args.cfg,
            inference_timesteps=args.steps,
        )
        # Prompt cloning gives native Indonesian cadence & pronunciation.
        if speak_lang == "id":
            kw["prompt_wav_path"] = ref_wav
            kw["prompt_text"] = ref_text

        last_err = None
        for attempt in range(1, args.retries + 1):
            try:
                wav = model.generate(**kw)
                x = normalize_audio(wav, sr)
                err = qa_check(x, sr, u, speak_text)
                if err is None:
                    clip_path = out_clips / f"{key}.ogg"
                    nbytes = encode_ogg(x, sr, clip_path, slow=bool(u.get("slow")))
                    state["done"][key] = {"bytes": nbytes, "lang": speak_lang, "dur": round(len(x) / sr, 2)}
                    failed.pop(key, None)
                    pending_zip.append(clip_path)
                    made += 1
                    last_err = None
                    break
                last_err = err
            except Exception as exc:  # noqa: BLE001
                last_err = f"{type(exc).__name__}: {exc}"

        if last_err is not None:
            failed[key] = {"error": last_err, "text": speak_text, "lang": speak_lang}
            print(f"  [FAIL] {key} ({speak_lang}): {last_err} | {speak_text[:40]}", flush=True)

        if i <= 5 or i % args.save_every == 0 or i == len(todo):
            if i % args.save_every == 0 or i == len(todo):
                flush_zip_bundle(pending_zip, zips_dir, state)
                save_json_atomic(done_path, state)
                save_json_atomic(failed_path, failed)
            elapsed = time.time() - t0
            rate = i / max(elapsed, 0.1)
            eta_min = (len(todo) - i) / max(rate, 0.01) / 60
            print(f"[{i}/{len(todo)}] made={made} fail={len(failed)} rate={rate:.2f}/s eta={eta_min:.1f}m", flush=True)


async def run_nano(args, todo, out_clips: Path, zips_dir: Path, state: dict, failed: dict, ref_wav: str, ref_text: str):
    """High-throughput batched generation using nano-vllm-voxcpm."""
    from huggingface_hub import snapshot_download
    from nanovllm_voxcpm import VoxCPM as NanoVoxCPM

    t_load = time.time()
    model_dir = args.model_dir or snapshot_download("openbmb/VoxCPM2")
    server = NanoVoxCPM.from_pretrained(
        model=model_dir,
        devices=[0],
        max_num_batched_tokens=8192,
        max_num_seqs=args.concurrency,
        gpu_memory_utilization=0.92,
    )
    await server.wait_for_ready()
    sr = 48000
    print(f"nano-vllm-voxcpm ready in {time.time() - t_load:.1f}s (concurrency={args.concurrency})", flush=True)

    done_path = out_clips.parent / "done.json"
    failed_path = out_clips.parent / "failed.json"
    pending_zip = []
    sem = asyncio.Semaphore(args.concurrency)
    lock = asyncio.Lock()
    stats = {"processed": 0, "made": 0, "t0": time.time()}

    async def process_one(u):
        key = u["key"]
        speak_text, speak_lang = prepare_text(u)
        last_err = None
        async with sem:
            for attempt in range(1, args.retries + 1):
                try:
                    chunks = []
                    gen_kw = dict(
                        target_text=speak_text,
                        cfg_value=args.cfg,
                        inference_timesteps=args.steps,
                        reference_wav_path=ref_wav,
                    )
                    if speak_lang == "id":
                        gen_kw["prompt_wav_path"] = ref_wav
                        gen_kw["prompt_text"] = ref_text
                    async for ch in server.generate(**gen_kw):
                        chunks.append(ch)
                    if not chunks:
                        last_err = "empty_audio"
                        continue
                    wav = np.concatenate(chunks)
                    x = normalize_audio(wav, sr)
                    err = qa_check(x, sr, u, speak_text)
                    if err is None:
                        clip_path = out_clips / f"{key}.ogg"
                        nbytes = encode_ogg(x, sr, clip_path, slow=bool(u.get("slow")))
                        async with lock:
                            state["done"][key] = {"bytes": nbytes, "lang": speak_lang, "dur": round(len(x) / sr, 2)}
                            failed.pop(key, None)
                            pending_zip.append(clip_path)
                            stats["made"] += 1
                        last_err = None
                        break
                    last_err = err
                except Exception as exc:  # noqa: BLE001
                    last_err = f"{type(exc).__name__}: {exc}"

        async with lock:
            stats["processed"] += 1
            if last_err is not None:
                failed[key] = {"error": last_err, "text": speak_text, "lang": speak_lang}
                print(f"  [FAIL] {key} ({speak_lang}): {last_err}", flush=True)
            p = stats["processed"]
            if p % args.save_every == 0 or p == len(todo):
                flush_zip_bundle(pending_zip, zips_dir, state)
                save_json_atomic(done_path, state)
                save_json_atomic(failed_path, failed)
                elapsed = time.time() - stats["t0"]
                rate = p / max(elapsed, 0.1)
                eta_min = (len(todo) - p) / max(rate, 0.01) / 60
                print(f"[{p}/{len(todo)}] made={stats['made']} fail={len(failed)} rate={rate:.2f}/s eta={eta_min:.1f}m", flush=True)

    try:
        await asyncio.gather(*(process_one(u) for u in todo))
    finally:
        await server.stop()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--voice", required=True, choices=["male", "female"])
    ap.add_argument("--texts", required=True, help="Path to texts.json")
    ap.add_argument("--ref-wav", required=True, help="Reference WAV path")
    ap.add_argument("--ref-text", required=True, help="Transcript file for reference WAV")
    ap.add_argument("--out-dir", required=True, help="Output folder (Google Drive path or /content/...)")
    ap.add_argument("--engine", default="standard", choices=["standard", "nano"])
    ap.add_argument("--priority-max", type=int, default=5, help="0 = Kelas 1 + Core only (7,376 clips)")
    ap.add_argument("--limit", type=int, default=0, help="Generate at most N new clips")
    ap.add_argument("--retry-failed", action="store_true")
    ap.add_argument("--save-every", type=int, default=100)
    ap.add_argument("--cfg", type=float, default=2.0)
    ap.add_argument("--steps", type=int, default=10)
    ap.add_argument("--retries", type=int, default=3)
    ap.add_argument("--concurrency", type=int, default=8, help="Concurrent streams for --engine nano")
    ap.add_argument("--model-dir", default="", help="Optional local model directory for --engine nano")
    args = ap.parse_args()

    if not shutil.which("ffmpeg"):
        raise RuntimeError("ffmpeg not found on PATH (install with: apt-get -y install ffmpeg)")

    out_dir = Path(args.out_dir)
    out_clips = out_dir / "clips"
    zips_dir = out_dir / "zips"
    out_clips.mkdir(parents=True, exist_ok=True)

    done_path = out_dir / "done.json"
    failed_path = out_dir / "failed.json"
    state = load_json(done_path, {"voice": args.voice, "done": {}, "next_zip": 1})
    failed = load_json(failed_path, {})

    units = json.loads(Path(args.texts).read_text(encoding="utf-8"))
    ref_text = Path(args.ref_text).read_text(encoding="utf-8").strip()

    # Order P0 (Kelas 1 + Core) first, then P1..P5.
    units = [u for u in units if int(u.get("priority", 5)) <= args.priority_max]
    units.sort(key=lambda u: (int(u.get("priority", 5)), u.get("lang", ""), u["key"]))

    todo = []
    for u in units:
        k = u["key"]
        if k in state["done"] or (out_clips / f"{k}.ogg").exists():
            continue
        if k in failed and not args.retry_failed:
            continue
        todo.append(u)

    if args.limit > 0:
        todo = todo[: args.limit]

    print(
        f"Voice={args.voice} engine={args.engine} priority<= {args.priority_max} | "
        f"done={len(state['done'])} failed={len(failed)} todo={len(todo)}",
        flush=True,
    )
    if not todo:
        print("Nothing left to generate!", flush=True)
        return

    if args.engine == "nano":
        asyncio.run(run_nano(args, todo, out_clips, zips_dir, state, failed, args.ref_wav, ref_text))
    else:
        run_standard(args, todo, out_clips, zips_dir, state, failed, args.ref_wav, ref_text)


if __name__ == "__main__":
    main()
