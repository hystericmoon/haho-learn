"""Shared paths and state for the voice clip pipeline."""
import json
import os
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
VOICE = ROOT / "build" / "voice"
TEXTS = VOICE / "texts.json"
STATE = VOICE / "done.json"
BATCHES = VOICE / "batches"
INCOMING = VOICE / "incoming"
CLIPS = ROOT / "app" / "src" / "main" / "assets" / "voice"
FFMPEG = os.environ.get("FFMPEG", "/opt/homebrew/bin/ffmpeg")
SAMPLE_RATE = 24000
MAX_CHARS = 5000

PROMPTS = {
    "id": "Bacakan setiap baris di bawah ini dengan hangat dan jelas, untuk anak SD. "
          "Setiap baris berdiri sendiri. Setelah setiap baris, diam 2 detik penuh. "
          "Jangan bacakan petunjuk ini.",
    "en": "Read each line below warmly and clearly, for a primary-school child. "
          "Each line stands alone. After each line, stay silent for a full 2 seconds. "
          "Do not read these instructions aloud.",
    "ar": "اقرأ كل سطر أدناه بالعربية الفصحى المعاصرة، بدفء ووضوح، لطفل في المرحلة الابتدائية، "
          "والتزم بالحركات المكتوبة. كل سطر مستقل. بعد كل سطر اصمت ثانيتين كاملتين. "
          "لا تقرأ هذه التعليمات.",
}
SLOW = {"id": "Bacakan dengan pelan.", "en": "Read slowly.", "ar": "اقرأ ببطء."}


def prompt(lang, slow):
    p = PROMPTS[lang]
    return p + " " + SLOW[lang] if slow else p


def load_state():
    if STATE.exists():
        s = json.loads(STATE.read_text())
    else:
        s = {}
    s.setdefault("done", {})      # key -> {"batch", "bytes"}
    s.setdefault("failed", {})    # key -> number of failed batches it was in
    s.setdefault("batches", {})   # "NNN" -> open | done | failed
    s.setdefault("next_batch", 1)
    return s


def save_state(s):
    VOICE.mkdir(parents=True, exist_ok=True)
    STATE.write_text(json.dumps(s, ensure_ascii=False, indent=1, sort_keys=True))


def load_texts():
    return json.loads(TEXTS.read_text())
