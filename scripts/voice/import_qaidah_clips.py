#!/usr/bin/env python3
"""Import verified human Qaidah recordings for the 141 held single-letter tiles.

Accepts either:
  --dir <folder>   individual clips named 001.* .. 141.* (or <key>.*)
  --single <file>  one continuous recording read in order 001 -> 141 (~1.5s pause each)

Normalizes to -20 dBFS RMS (-1 dB peak cap), encodes Ogg Opus mono 24 kHz 24 kbps,
writes to build/voice/higgs_v12/qaidah_human_clips/<key>.ogg, and generates
listen_qaidah_141.html for human spot-checking before packing into voice-pack.
"""
import argparse
import html
import json
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
MANIFEST = ROOT / "docs/printable/qaidah-141-manifest.json"
OUT_DIR = ROOT / "build/voice/higgs_v12/qaidah_human_clips"
AUDIO_EXTS = (".m4a", ".wav", ".mp3", ".ogg", ".flac", ".aac", ".webm")


def encode_normalized_ogg(src: Path, dst: Path, start: float | None = None, end: float | None = None) -> None:
    cmd = ["ffmpeg", "-y", "-loglevel", "error"]
    if start is not None:
        cmd += ["-ss", f"{start:.3f}"]
    cmd += ["-i", str(src)]
    if end is not None and start is not None:
        cmd += ["-t", f"{max(0.15, end - start):.3f}"]
    cmd += [
        "-af",
        "silenceremove=start_periods=1:start_threshold=-40dB:start_silence=0.04,"
        "areverse,silenceremove=start_periods=1:start_threshold=-40dB:start_silence=0.08,areverse,"
        "loudnorm=I=-20:TP=-1:LRA=7",
        "-ac", "1", "-ar", "24000", "-c:a", "libopus", "-b:a", "24k", "-application", "voip",
        str(dst),
    ]
    subprocess.run(cmd, check=True)


def detect_segments(audio_path: Path, noise_db: str = "-35dB", min_silence: float = 0.65):
    r = subprocess.run(
        ["ffmpeg", "-i", str(audio_path), "-af", f"silencedetect=noise={noise_db}:d={min_silence}", "-f", "null", "-"],
        capture_output=True, text=True, check=True,
    )
    dur_m = re.search(r"Duration:\s*(\d+):(\d+):([\d.]+)", r.stderr)
    total = int(dur_m.group(1)) * 3600 + int(dur_m.group(2)) * 60 + float(dur_m.group(3)) if dur_m else 0.0
    sil_starts = [float(x) for x in re.findall(r"silence_start:\s*([\d.]+)", r.stderr)]
    sil_ends = [float(x) for x in re.findall(r"silence_end:\s*([\d.]+)", r.stderr)]

    segs, cursor = [], 0.0
    for s, e in zip(sil_starts, sil_ends + [total]):
        if s - cursor >= 0.18:
            segs.append((max(0.0, cursor - 0.05), min(total, s + 0.08)))
        cursor = e
    if total - cursor >= 0.18:
        segs.append((max(0.0, cursor - 0.05), total))
    return segs


def main() -> int:
    ap = argparse.ArgumentParser()
    mode = ap.add_mutually_exclusive_group(required=True)
    mode.add_argument("--dir", type=Path, help="Folder of individual 001..141 or <key> clips")
    mode.add_argument("--single", type=Path, help="Single continuous recording 001 -> 141")
    ap.add_argument("--min-silence", type=float, default=0.65)
    ap.add_argument("--noise-db", default="-35dB")
    args = ap.parse_args()

    items = json.loads(MANIFEST.read_text(encoding="utf-8"))
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    made = []

    if args.dir:
        for it in items:
            src = None
            for stem in (f"{it['index']:03d}", str(it["index"]), it["key"]):
                for ext in AUDIO_EXTS:
                    cand = args.dir / f"{stem}{ext}"
                    if cand.exists():
                        src = cand
                        break
                if src:
                    break
            if not src:
                print(f"MISSING {it['index']:03d} ({it['arabic']} / {it['cue']})")
                continue
            dst = OUT_DIR / f"{it['key']}.ogg"
            encode_normalized_ogg(src, dst)
            made.append((it, dst))
    else:
        segs = detect_segments(args.single, noise_db=args.noise_db, min_silence=args.min_silence)
        print(f"Detected {len(segs)} speech segments (expected {len(items)})")
        if len(segs) != len(items):
            print("Count mismatch! Adjust --min-silence / --noise-db or check recording pauses.", file=sys.stderr)
            return 1
        for it, (st, en) in zip(items, segs):
            dst = OUT_DIR / f"{it['key']}.ogg"
            encode_normalized_ogg(args.single, dst, st, en)
            made.append((it, dst))

    rows = "".join(
        f"<tr><td>{it['index']:03d}</td><td dir='rtl' style='font-size:26px'>{html.escape(it['arabic'])}</td>"
        f"<td>{html.escape(it['cue'])}</td><td>{html.escape(it['group'])}</td>"
        f"<td><audio controls preload='none' src='{dst.name}'></audio></td></tr>"
        for it, dst in made
    )
    listen = OUT_DIR / "listen_qaidah_141.html"
    listen.write_text(
        "<!doctype html><meta charset='utf-8'><title>Human Qaidah 141 Review</title>"
        "<style>body{font-family:system-ui;padding:20px;background:#fff8f0;color:#2e241f}"
        "table{border-collapse:collapse;width:100%}td,th{border:1px solid #e6d8c8;padding:8px}</style>"
        f"<h1>Human Qaidah Clips ({len(made)} / {len(items)})</h1>"
        "<table><tr><th>#</th><th>Arabic</th><th>Cue</th><th>Group</th><th>Play</th></tr>"
        + rows + "</table>",
        encoding="utf-8",
    )
    print(f"Imported {len(made)} / {len(items)} clips -> {OUT_DIR}")
    print(f"Review page: {listen}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
