#!/usr/bin/env python3
"""Generate Tajwid-focused single-letter Qaidah clips with Gemini 3.8 Flash TTS.

Modes:
  --mode audition   Run 18 hardest Tajwid letters across Charon & Orus (2 API calls).
  --mode full       Run all 141 manifest tiles with --voice <name> in clean batches.
  --mode slice      Re-slice already-downloaded WAVs without calling the API.

Outputs live in build/voice/qaidah_gemini/. Never prints the API key.
"""
import argparse
import base64
import html
import json
import re
import subprocess
import sys
import time
import urllib.error
import urllib.request
import wave
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import common

MODEL = "gemini-3.8-flash-tts"
OUT_ROOT = common.VOICE / "qaidah_gemini"
MANIFEST = common.ROOT / "docs/printable/qaidah-141-manifest.json"
SAMPLE_RATE = 24000

STYLE_PROMPT = (
    "You are an expert native Arab Tajwid teacher recording Qaidah Nooraniyyah audio "
    "for young children in a quiet professional studio. "
    "Pronounce ONLY the exact sound of each Arabic letter with its written vowel mark — "
    "NEVER say the letter's alphabet name (say 'ba', NOT 'baa'). "
    "Keep Fathah, Kasrah, and Dammah strictly ONE short beat (1 harakah, never elongated). "
    "Pronounce Tanween clearly with a crisp final 'n' sound (an, in, un). "
    "Distinguish every Arabic makhraj and sifat cleanly: throat letters (ح vs ه, ع vs ء), "
    "uvular/velar (خ, غ, ق vs ك), emphatic heavy letters (ص, ض, ط, ظ, رَ) vs light ones "
    "(س, د, ت, ذ), and interdental (ث, ذ, ظ). "
    "Read each item independently with a clear silent pause between items. "
    "Do not add greetings, numbers, or commentary."
)

# 18 hardest Tajwid tiles across Fathah, Kasrah, Dammah, and Tanween
AUDITION_INDICES = [
    1,   # أَ (a - hamzah)
    85,  # ءً (an - fathatain)
    4,   # ثَ (tsa)
    6,   # حَ (ha - mid throat)
    7,   # خَ (kha)
    9,   # ذَ (dza)
    10,  # رَ (ra - heavy)
    14,  # صَ (sha - heavy)
    15,  # ضَ (dha - heavy)
    16,  # طَ (tha - heavy)
    17,  # ظَ (zha - heavy)
    18,  # عَ ('a - ain)
    19,  # غَ (gha)
    21,  # قَ (qa)
    26,  # هَ (ha - deep throat)
    100, # صٍ (shin - kasratain)
    129, # ضٌ (dhun - dammatain)
    46,  # عِ ('i - ain kasrah)
]

GROUP_NOTES = {
    "Fathah (a)": "Read each as ONE short 'a' sound (1 harakah, NOT stretched).",
    "Kasrah (i)": "Read each as ONE short 'i' sound (1 harakah, NOT stretched).",
    "Dammah (u)": "Read each as ONE short 'u' sound (1 harakah, NOT stretched).",
    "Fathatain (an)": "Read with a crisp short 'an' tanween ending.",
    "Kasratain (in)": "Read with a crisp short 'in' tanween ending.",
    "Dammatain (un)": "Read with a crisp short 'un' tanween ending.",
}


def call_gemini_tts(text: str, style: str, api_key: str, voice: str, model: str = MODEL):
    url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
    part = {"text": text}
    if style:
        part["speechMetadata"] = {"style": style}
    body = {
        "contents": [{"role": "user", "parts": [part]}],
        "generationConfig": {
            "responseModalities": ["AUDIO"],
            "speechConfig": {
                "voiceConfig": {"prebuiltVoiceConfig": {"voiceName": voice}}
            },
        },
    }
    req = urllib.request.Request(
        url,
        data=json.dumps(body, ensure_ascii=False).encode("utf-8"),
        headers={"Content-Type": "application/json", "x-goog-api-key": api_key},
    )
    try:
        with urllib.request.urlopen(req, timeout=180) as r:
            data = json.load(r)
    except urllib.error.HTTPError as e:
        msg = e.read().decode("utf-8", "replace")[:600]
        # Fallback if speechMetadata isn't accepted on this model/endpoint
        if e.code == 400 and "speechMetadata" in msg:
            print("Note: speechMetadata rejected; retrying with text-only prompt.", flush=True)
            fallback_body = {
                "contents": [{"role": "user", "parts": [{"text": f"{style}\n\n{text}"}]}],
                "generationConfig": body["generationConfig"],
            }
            req2 = urllib.request.Request(
                url,
                data=json.dumps(fallback_body, ensure_ascii=False).encode("utf-8"),
                headers={"Content-Type": "application/json", "x-goog-api-key": api_key},
            )
            with urllib.request.urlopen(req2, timeout=180) as r2:
                data = json.load(r2)
        else:
            raise RuntimeError(f"HTTP {e.code}: {msg}") from e

    cand = data["candidates"][0]["content"]["parts"][0]["inlineData"]
    return base64.b64decode(cand["data"]), cand.get("mimeType", "")


def save_wav(path: Path, raw: bytes, mime: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_suffix(".tmp.wav")
    if raw[:4] == b"RIFF" or "wav" in mime.lower():
        tmp.write_bytes(raw)
    else:
        rate = SAMPLE_RATE
        m = re.search(r"rate=(\d+)", mime)
        if m:
            rate = int(m.group(1))
        with wave.open(str(tmp), "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(rate)
            w.writeframes(raw)
    tmp.replace(path)


def detect_segments(audio_path: Path, expected: int):
    # Try a couple of silence settings to handle slightly softer/shorter pauses
    for noise_db, min_sil in (("-40dB", 0.45), ("-35dB", 0.40), ("-42dB", 0.55), ("-35dB", 0.60), ("-32dB", 0.35)):
        r = subprocess.run(
            [common.FFMPEG, "-i", str(audio_path), "-af", f"silencedetect=noise={noise_db}:d={min_sil}", "-f", "null", "-"],
            capture_output=True, text=True, check=True,
        )
        dur_m = re.search(r"Duration:\s*(\d+):(\d+):([\d.]+)", r.stderr)
        total = int(dur_m.group(1)) * 3600 + int(dur_m.group(2)) * 60 + float(dur_m.group(3)) if dur_m else 0.0
        sil_starts = [float(x) for x in re.findall(r"silence_start:\s*([\d.]+)", r.stderr)]
        sil_ends = [float(x) for x in re.findall(r"silence_end:\s*([\d.]+)", r.stderr)]

        segs, cursor = [], 0.0
        for s, e in zip(sil_starts, sil_ends + [total]):
            if s - cursor >= 0.08:
                segs.append((max(0.0, cursor - 0.04), min(total, s + 0.08)))
            cursor = e
        if total - cursor >= 0.08:
            segs.append((max(0.0, cursor - 0.04), total))
        if len(segs) == expected:
            return segs, (noise_db, min_sil, total)
    # Return last attempt for diagnostics
    return segs, ("fallback", 0.0, total)


def encode_clip(src: Path, dst: Path, start: float | None = None, end: float | None = None) -> float:
    dst.parent.mkdir(parents=True, exist_ok=True)
    cmd = [common.FFMPEG, "-y", "-loglevel", "error"]
    if start is not None:
        cmd += ["-ss", f"{start:.3f}"]
    cmd += ["-i", str(src)]
    if start is not None and end is not None:
        cmd += ["-t", f"{max(0.12, end - start):.3f}"]
    cmd += [
        "-af",
        "silenceremove=start_periods=1:start_threshold=-42dB:start_silence=0.04,"
        "areverse,silenceremove=start_periods=1:start_threshold=-42dB:start_silence=0.08,areverse,"
        "loudnorm=I=-20:TP=-1.5:LRA=7,alimiter=limit=0.89",
        "-ac", "1", "-ar", "24000", "-c:a", "libopus", "-b:a", "24k", "-application", "voip",
        str(dst),
    ]
    subprocess.run(cmd, check=True)
    dur = subprocess.check_output(
        ["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(dst)],
        text=True,
    ).strip()
    return float(dur)


def mp3_data_uri(src: Path) -> str:
    tmp = src.with_suffix(".preview.mp3")
    subprocess.run([
        common.FFMPEG, "-y", "-loglevel", "error", "-i", str(src),
        "-ac", "1", "-ar", "24000", "-b:a", "64k", str(tmp),
    ], check=True)
    b64 = base64.b64encode(tmp.read_bytes()).decode("ascii")
    tmp.unlink(missing_ok=True)
    return f"data:audio/mpeg;base64,{b64}"


def build_text(items):
    return " <long pause> ".join(it["arabic"] for it in items)


def run_audition(voices, model: str, skip_api: bool):
    manifest = {it["index"]: it for it in json.loads(MANIFEST.read_text(encoding="utf-8"))}
    items = [manifest[i] for i in AUDITION_INDICES]
    aud_dir = OUT_ROOT / "audition"
    aud_dir.mkdir(parents=True, exist_ok=True)
    text = build_text(items)

    api_key = common.load_api_key()
    if not skip_api and not api_key:
        raise SystemExit("GEMINI_API_KEY not found in env/.env/build/voice/gemini/api_key.txt")

    results = {}
    full_players = []
    for voice in voices:
        wav = aud_dir / f"{voice.lower()}_18.wav"
        if not skip_api:
            print(f"Generating 18-letter audition with {model} / voice={voice}...", flush=True)
            raw, mime = call_gemini_tts(text, STYLE_PROMPT, api_key, voice, model=model)
            save_wav(wav, raw, mime)
            print(f"  saved {wav.name} ({len(raw)} bytes, mime={mime})", flush=True)
            time.sleep(2.0)
        if not wav.exists():
            print(f"  missing {wav}")
            continue

        segs, info = detect_segments(wav, len(items))
        print(f"  {voice}: detected {len(segs)}/{len(items)} segments {info}", flush=True)
        full_players.append(f"<div><b>{html.escape(voice)} (raw full take, {len(segs)}/{len(items)} cuts)</b><br>"
                            f"<audio controls preload='none' src='{wav.name}' style='width:100%'></audio></div>")
        if len(segs) == len(items):
            for it, (st, en) in zip(items, segs):
                ogg = aud_dir / f"{voice.lower()}_{it['index']:03d}.ogg"
                dur = encode_clip(wav, ogg, st, en)
                results[(it["index"], voice)] = (ogg.name, dur)

    rows = []
    for it in items:
        cells = []
        for voice in voices:
            res = results.get((it["index"], voice))
            if res:
                name, dur = res
                cells.append(f"<td><audio controls preload='none' src='{name}'></audio><div class='d'>{dur:.2f}s</div></td>")
            else:
                cells.append("<td class='d'>play full take above</td>")
        rows.append(
            f"<tr><td class='ar' dir='rtl'>{html.escape(it['arabic'])}</td>"
            f"<td><b>{html.escape(it['cue'])}</b><div class='d'>#{it['index']:03d} · {html.escape(it['group'])}</div></td>"
            + "".join(cells) + "</tr>"
        )

    hdrs = "".join(f"<th>{html.escape(v)}</th>" for v in voices)
    page = aud_dir / "audition_gemini38.html"
    page.write_text(
        "<!doctype html><html lang='id'><meta charset='utf-8'><title>Gemini 3.8 Flash TTS — 18 Hardest Qaidah Letters</title>"
        "<style>body{font-family:system-ui;background:#fff8f0;color:#2b211d;max-width:1050px;margin:0 auto;padding:24px}"
        "h1{margin:0 0 6px}p{color:#6b5c53;margin:0 0 14px}.raw{display:grid;gap:10px;background:#fff;padding:14px;border-radius:12px;margin-bottom:18px;border:1px solid #efe4d6}"
        "table{width:100%;border-collapse:collapse;background:#fff;border-radius:14px;overflow:hidden;box-shadow:0 2px 8px rgba(0,0,0,.06)}"
        "th,td{border-bottom:1px solid #efe4d6;padding:10px 12px;text-align:left;vertical-align:middle}"
        "th{background:#f7ecdc;font-size:14px}.ar{font-size:32px;text-align:center;width:70px;font-family:'Amiri',serif}"
        "audio{width:220px;height:36px}.d{font-size:11px;color:#8c7d73;margin-top:2px}</style>"
        f"<h1>Gemini 3.8 Flash TTS ({html.escape(model)}) — Tajwid Audition</h1>"
        "<p>18 hardest Qaidah letters normalized to Haho app volume. Check: short 1-harakah vowels, crisp tanween 'n', and true makhraj (ح/ه, ع/ء, ص/س, ض/د, ط/ت, ظ/ذ, ث, ق).</p>"
        f"<div class='raw'>{''.join(full_players)}</div>"
        f"<table><tr><th>Huruf</th><th>Target</th>{hdrs}</tr>{''.join(rows)}</table></html>",
        encoding="utf-8",
    )
    print(f"Review page: {page}", flush=True)


def run_full(voice: str, model: str, batch_size: int, skip_api: bool):
    items = json.loads(MANIFEST.read_text(encoding="utf-8"))
    # Group by harakat so every batch has the exact same vowel rule
    batches = []
    by_group = {}
    for it in items:
        by_group.setdefault(it["group"], []).append(it)
    for grp, grp_items in by_group.items():
        for i in range(0, len(grp_items), batch_size):
            batches.append((grp, grp_items[i:i + batch_size]))

    full_dir = OUT_ROOT / f"full_{voice.lower()}"
    raw_dir = full_dir / "raw"
    clip_dir = full_dir / "clips"
    raw_dir.mkdir(parents=True, exist_ok=True)
    clip_dir.mkdir(parents=True, exist_ok=True)

    api_key = common.load_api_key()
    if not skip_api and not api_key:
        raise SystemExit("GEMINI_API_KEY not found")

    made = []
    mismatches = []
    for bi, (grp, b_items) in enumerate(batches, 1):
        # Skip API call if every clip in this batch is already present (e.g., reused audition clip)
        if all((clip_dir / f"{it['key']}.ogg").exists() for it in b_items):
            print(f"  Batch {bi:02d} ({grp}): reusing {len(b_items)} existing clip(s).", flush=True)
            for it in b_items:
                ogg = clip_dir / f"{it['key']}.ogg"
                dur = float(subprocess.check_output(
                    ["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(ogg)],
                    text=True,
                ).strip())
                made.append((it, ogg, dur))
            continue

        wav = raw_dir / f"batch_{bi:02d}.wav"
        if not wav.exists() and not skip_api:
            style = f"{STYLE_PROMPT} Current set: {grp}. {GROUP_NOTES.get(grp, '')}"
            text = build_text(b_items)
            print(f"Batch {bi:02d}/{len(batches)} ({grp}, {len(b_items)} tiles)...", flush=True)
            raw, mime = call_gemini_tts(text, style, api_key, voice, model=model)
            save_wav(wav, raw, mime)
            time.sleep(6.5)
        if not wav.exists():
            mismatches.append((bi, grp, len(b_items), 0))
            continue
        segs, info = detect_segments(wav, len(b_items))
        print(f"  Batch {bi:02d} ({grp}): {len(segs)}/{len(b_items)} segments {info}", flush=True)
        if len(segs) != len(b_items):
            mismatches.append((bi, grp, len(b_items), len(segs)))
            continue
        for it, (st, en) in zip(b_items, segs):
            ogg = clip_dir / f"{it['key']}.ogg"
            dur = encode_clip(wav, ogg, st, en)
            made.append((it, ogg, dur))

    made.sort(key=lambda x: x[0]["index"])
    rows = "".join(
        f"<tr><td>{it['index']:03d}</td><td dir='rtl' style='font-size:28px;font-family:Amiri,serif'>{html.escape(it['arabic'])}</td>"
        f"<td>{html.escape(it['cue'])}</td><td>{html.escape(it['group'])}</td>"
        f"<td><audio controls preload='metadata' src='{mp3_data_uri(ogg)}'></audio><div style='font-size:11px;color:#888'>{dur:.2f}s</div></td></tr>"
        for it, ogg, dur in made
    )
    listen = full_dir / "listen_qaidah_141.html"
    listen.write_text(
        "<!doctype html><meta charset='utf-8'><title>Gemini 3.8 Qaidah 141 Review</title>"
        "<style>body{font-family:system-ui;padding:20px;background:#fff8f0;color:#2e241f;max-width:960px;margin:0 auto}"
        "table{border-collapse:collapse;width:100%;background:#fff;border-radius:12px;overflow:hidden}td,th{border:1px solid #e6d8c8;padding:8px}"
        "audio{width:240px;height:38px}</style>"
        f"<h1>Gemini 3.8 Flash TTS — {html.escape(voice)} ({len(made)} / {len(items)})</h1>"
        f"<p>Mismatched batches: {len(mismatches)} | Embedded MP3 previews (app ships Opus .ogg)</p>"
        "<table><tr><th>#</th><th>Arabic</th><th>Cue</th><th>Group</th><th>Play</th></tr>"
        + rows + "</table>",
        encoding="utf-8",
    )
    print(f"Done: {len(made)}/{len(items)} clips -> {listen}", flush=True)
    if mismatches:
        print("MISMATCHES:", mismatches, flush=True)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--mode", choices=("audition", "full"), required=True)
    ap.add_argument("--voices", nargs="+", default=["Charon", "Orus"])
    ap.add_argument("--voice", default="Charon")
    ap.add_argument("--model", default=MODEL)
    ap.add_argument("--batch-size", type=int, default=14)
    ap.add_argument("--skip-api", action="store_true")
    args = ap.parse_args()
    if args.mode == "audition":
        run_audition(args.voices, args.model, args.skip_api)
    else:
        run_full(args.voice, args.model, args.batch_size, args.skip_api)


if __name__ == "__main__":
    main()
