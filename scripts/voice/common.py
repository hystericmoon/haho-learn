"""Shared paths and state for the voice clip pipeline."""
import json
import os
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
VOICE = ROOT / "build" / "voice"
TEXTS = VOICE / "texts.json"
STATE = VOICE / "done.json"               # OmniVoice pilot state (untouched by Gemini scripts)

# Separate workspace for Gemini batches so existing OmniVoice pilot clips stay safe.
GEMINI = VOICE / "gemini"
GEMINI_STATE = GEMINI / "done.json"
BATCHES = GEMINI / "batches"
INCOMING = GEMINI / "incoming"
CLIPS = GEMINI / "clips"

def _find_ffmpeg():
    env = os.environ.get("FFMPEG")
    if env:
        return env
    found = shutil.which("ffmpeg")
    if found:
        return found
    mac_default = "/opt/homebrew/bin/ffmpeg"
    return mac_default if Path(mac_default).exists() else "ffmpeg"


FFMPEG = _find_ffmpeg()
SAMPLE_RATE = 24000
MAX_CHARS = 1800
MAX_LINES = 25
MAX_EST_SECS = 160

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


def _load_state_file(path):
    if path.exists():
        s = json.loads(path.read_text(encoding="utf-8"))
    else:
        s = {}
    s.setdefault("done", {})      # key -> {"batch", "bytes"}
    s.setdefault("failed", {})    # key -> number of failed batches it was in
    s.setdefault("batches", {})   # "NNN" -> open | done | failed
    s.setdefault("next_batch", 1)
    return s


def _save_state_file(path, s):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(s, ensure_ascii=False, indent=1, sort_keys=True), encoding="utf-8")


def load_state():
    return _load_state_file(STATE)


def save_state(s):
    _save_state_file(STATE, s)


def load_gemini_state():
    return _load_state_file(GEMINI_STATE)


def save_gemini_state(s):
    _save_state_file(GEMINI_STATE, s)


def load_api_key():
    key = os.environ.get("GEMINI_API_KEY", "").strip()
    if key:
        return key
    dotenv = ROOT / ".env"
    if dotenv.exists():
        for raw in dotenv.read_text(encoding="utf-8").splitlines():
            line = raw.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            k, v = line.split("=", 1)
            if k.strip() == "GEMINI_API_KEY" and v.strip():
                return v.strip().strip('"').strip("'")
    key_txt = GEMINI / "api_key.txt"
    if key_txt.exists():
        for raw in key_txt.read_text(encoding="utf-8").splitlines():
            line = raw.strip()
            if line and not line.startswith("#"):
                return line.split("=", 1)[-1].strip().strip('"').strip("'")
    return ""


def load_texts():
    return json.loads(TEXTS.read_text(encoding="utf-8"))
