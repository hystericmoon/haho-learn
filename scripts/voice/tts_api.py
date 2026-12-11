#!/usr/bin/env python3
"""Step 2: send open batches to Gemini TTS. Key from env GEMINI_API_KEY only.

Saves build/voice/incoming/NNN.wav. Stops cleanly on HTTP 429.
  --max N   send at most N batches
"""
import argparse
import base64
import json
import os
import sys
import urllib.error
import urllib.request
import wave
from common import *

MODEL = "gemini-3.1-flash-tts-preview"
VOICE_NAME = "Kore"
URL = f"https://generativelanguage.googleapis.com/v1beta/models/{MODEL}:generateContent"


def synth(text, key):
    body = {
        "contents": [{"parts": [{"text": text}]}],
        "generationConfig": {
            "responseModalities": ["AUDIO"],
            "speechConfig": {"voiceConfig": {"prebuiltVoiceConfig": {"voiceName": VOICE_NAME}}},
        },
    }
    req = urllib.request.Request(
        URL, data=json.dumps(body).encode(),
        headers={"Content-Type": "application/json", "x-goog-api-key": key})
    with urllib.request.urlopen(req, timeout=600) as r:
        data = json.load(r)
    part = data["candidates"][0]["content"]["parts"][0]["inlineData"]
    return base64.b64decode(part["data"])


def write_wav(path, pcm):
    with wave.open(str(path), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SAMPLE_RATE)
        w.writeframes(pcm)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--max", type=int, default=None)
    args = ap.parse_args()
    key = os.environ.get("GEMINI_API_KEY")
    if not key:
        sys.exit("Set GEMINI_API_KEY in the environment.")
    st = load_state()
    INCOMING.mkdir(parents=True, exist_ok=True)
    todo = [n for n, s in sorted(st["batches"].items())
            if s == "open" and not (INCOMING / f"{n}.wav").exists()]
    sent = 0
    for n in todo:
        if args.max is not None and sent >= args.max:
            break
        text = (BATCHES / f"{n}.txt").read_text()
        try:
            pcm = synth(text, key)
        except urllib.error.HTTPError as e:
            if e.code == 429:
                print(f"Quota reached (429). Sent {sent}. Batches remaining: {len(todo) - sent}.")
                return
            print(f"Batch {n}: HTTP {e.code}. Stopping. Remaining: {len(todo) - sent}.")
            return
        except (urllib.error.URLError, KeyError, IndexError) as e:
            print(f"Batch {n}: {type(e).__name__}. Stopping. Remaining: {len(todo) - sent}.")
            return
        write_wav(INCOMING / f"{n}.wav", pcm)
        sent += 1
        print(f"Batch {n} saved ({len(pcm) / 2 / SAMPLE_RATE:.0f} s).")
    print(f"Sent {sent}. Batches remaining: {len(todo) - sent}.")


if __name__ == "__main__":
    main()
