#!/usr/bin/env python3
"""Step 2: send open batches to Gemini TTS. Key from env GEMINI_API_KEY or .env.

Saves build/voice/gemini/incoming/NNN.wav. Stops cleanly on HTTP 429.
  --max N      send at most N batches
  --model ID   override model (default: gemini-3.8-flash-tts)
  --voice NAME override voice (default: Kore)
  --delay SEC  pause between requests to stay under RPM limits (default: 6.5)
"""
import argparse
import base64
import json
import sys
import time
import urllib.error
import urllib.request
import wave
from common import *

DEFAULT_MODELS = "gemini-3.8-flash-tts,gemini-3.8-flash-lite-tts"
DEFAULT_VOICE = "Kore"


def synth(text, key, model, voice):
    url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
    body = {
        "contents": [{"parts": [{"text": text}]}],
        "generationConfig": {
            "responseModalities": ["AUDIO"],
            "speechConfig": {"voiceConfig": {"prebuiltVoiceConfig": {"voiceName": voice}}},
        },
    }
    req = urllib.request.Request(
        url, data=json.dumps(body).encode("utf-8"),
        headers={"Content-Type": "application/json", "x-goog-api-key": key})
    with urllib.request.urlopen(req, timeout=600) as r:
        data = json.load(r)
    part = data["candidates"][0]["content"]["parts"][0]["inlineData"]
    return base64.b64decode(part["data"]), part.get("mimeType", "")


def write_audio(path, raw, mime):
    tmp = path.with_suffix(".tmp.wav")
    if raw[:4] == b"RIFF" or "wav" in mime.lower():
        tmp.write_bytes(raw)
    else:
        with wave.open(str(tmp), "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(SAMPLE_RATE)
            w.writeframes(raw)
    tmp.replace(path)


def err_detail(e):
    try:
        body = json.loads(e.read().decode("utf-8", "replace"))
        return body.get("error", {}).get("message", "")[:500]
    except Exception:
        return ""


def parse_429(e):
    try:
        body = json.loads(e.read().decode("utf-8", "replace"))
    except Exception:
        return "", [], None
    err = body.get("error", {})
    msg = err.get("message", "")
    quota_ids = []
    retry_sec = None
    for d in err.get("details", []):
        for v in d.get("violations", []):
            qid = v.get("quotaId", "")
            if qid:
                quota_ids.append(qid)
        if "retryDelay" in d:
            try:
                retry_sec = float(str(d["retryDelay"]).rstrip("s"))
            except ValueError:
                pass
    return msg, quota_ids, retry_sec


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--max", type=int, default=None)
    ap.add_argument("--model", default=None, help="single model override (deprecated; use --models)")
    ap.add_argument("--models", default=DEFAULT_MODELS, help="comma-separated models to exhaust in order")
    ap.add_argument("--voice", default=DEFAULT_VOICE)
    ap.add_argument("--delay", type=float, default=6.5)
    ap.add_argument("--batch", default=None, help="send one specific batch id like 001")
    ap.add_argument("--split", action="store_true", help="run split_batch right after each WAV")
    args = ap.parse_args()
    models = [args.model] if args.model else [m.strip() for m in args.models.split(",") if m.strip()]
    if args.split:
        import split_batch as sb
        texts_by_key = {u["key"]: u for u in load_texts()}
    key = load_api_key()
    if not key:
        sys.exit("Set GEMINI_API_KEY in the environment, .env, or build/voice/gemini/api_key.txt.")
    st = load_gemini_state()
    INCOMING.mkdir(parents=True, exist_ok=True)
    if args.batch:
        todo = [args.batch] if not (INCOMING / f"{args.batch}.wav").exists() else []
    else:
        todo = [n for n, s in sorted(st["batches"].items(), key=lambda kv: int(kv[0]))
                if s == "open" and not (INCOMING / f"{n}.wav").exists()]
    sent = 0
    pos = 0
    for model in models:
        if pos >= len(todo) or (args.max is not None and sent >= args.max):
            break
        print(f"=== Using model: {model} ===", flush=True)
        model_sent = 0
        rpm_retries = 0
        while pos < len(todo):
            if args.max is not None and sent >= args.max:
                break
            n = todo[pos]
            if model_sent > 0 and args.delay > 0:
                time.sleep(args.delay)
            text = (BATCHES / f"{n}.txt").read_text(encoding="utf-8")
            try:
                raw, mime = synth(text, key, model, args.voice)
                rpm_retries = 0
            except urllib.error.HTTPError as e:
                if e.code == 429:
                    msg, qids, retry_sec = parse_429(e)
                    is_daily = any("perday" in q.lower() or "per_day" in q.lower() for q in qids)
                    is_minute = (not is_daily) and (
                        any("perminute" in q.lower() or "minute" in q.lower() for q in qids)
                        or (retry_sec is not None and retry_sec <= 120)
                    )
                    if is_minute and rpm_retries < 3:
                        wait = max(retry_sec or 65.0, 15.0) + 2.0
                        rpm_retries += 1
                        print(f"Rate limit (per-minute) on {model} ({', '.join(qids) or '429'}); waiting {wait:.0f}s (retry {rpm_retries}/3)...", flush=True)
                        time.sleep(wait)
                        continue
                    print(f"Quota reached (429) on {model} after {model_sent} batches.", flush=True)
                    if qids:
                        print(f"  quotaIds: {', '.join(qids)}", flush=True)
                    if msg:
                        print(f"  detail: {msg[:400]}", flush=True)
                    break
                detail = err_detail(e)
                print(f"Batch {n} ({model}): HTTP {e.code}. Stopping. Remaining: {len(todo) - pos}.", flush=True)
                if detail:
                    print(f"  detail: {detail}", flush=True)
                return
            except (urllib.error.URLError, KeyError, IndexError) as e:
                print(f"Batch {n} ({model}): {type(e).__name__}: {e}. Stopping. Remaining: {len(todo) - pos}.", flush=True)
                return
            write_audio(INCOMING / f"{n}.wav", raw, mime)
            sent += 1
            model_sent += 1
            pos += 1
            secs = len(raw) / 2 / SAMPLE_RATE
            print(f"Batch {n} saved (~{secs:.0f} s, {mime or 'pcm'}, {model}).", flush=True)
            if args.split:
                st_live = load_gemini_state()
                ok, msg = sb.process(n, st_live, texts_by_key)
                if ok:
                    st_live["batches"][n] = "done"
                else:
                    st_live["batches"][n] = "failed"
                    for k in json.loads((BATCHES / f"{n}.json").read_text()):
                        if k not in st_live["done"]:
                            st_live["failed"][k] = st_live["failed"].get(k, 0) + 1
                save_gemini_state(st_live)
                print(f"  split {n}: {'OK' if ok else 'FAILED'} - {msg}", flush=True)
    print(f"Total sent: {sent}. Batches remaining: {len(todo) - pos}.", flush=True)


if __name__ == "__main__":
    main()
