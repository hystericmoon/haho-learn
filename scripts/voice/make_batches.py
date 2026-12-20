#!/usr/bin/env python3
"""Step 1: group pending units into Gemini batches (build/voice/gemini/batches/NNN.txt + NNN.json).

Units whose earlier batch failed to split are batched with smaller caps
(halved per failure), down to one unit per batch. A unit that failed 4
times is left alone (stuck) and shown by status.py.

  --rebuild  delete open batches that have no incoming WAV, then re-batch.
"""
import argparse
import json
import re
from common import *

ARABIC_RE = re.compile(r"[\u0600-\u06FF]")

MAX_FAILS = 4
LANG_ORDER = {"id": 0, "en": 1, "ar": 2}
CONTENT_DIR = ROOT / "app" / "src" / "main" / "assets" / "content"


def load_topic_kelas():
    """Map 'subject/topic_id' and 'topic_id' -> kelas (1..6) from bundled curriculum JSON."""
    mapping = {}
    for path in sorted(CONTENT_DIR.glob("*/fase_*.json")):
        data = json.loads(path.read_text(encoding="utf-8"))
        subj = data.get("subject", "")
        for el in data.get("elements", []):
            for t in el.get("topics", []):
                tid = t.get("id", "")
                kelas = t.get("kelas")
                if tid and isinstance(kelas, int):
                    mapping[f"{subj}/{tid}"] = kelas
                    mapping[tid] = kelas
    return mapping


def unit_priority(u, topic_kelas):
    """Order batches so Kelas 1 + core clips finish first, then Kelas 2 -> 6."""
    src = u.get("source", "")
    prefix = src.split(":", 1)[0]
    kelas = topic_kelas.get(prefix)
    if kelas is not None:
        return kelas - 1  # Kelas 1 -> 0, Kelas 2 -> 1, ..., Kelas 6 -> 5
    if prefix in ("phonics", "adventure", "fixed", "number", "number-en"):
        return 0
    if prefix == "number-ribu":
        return 2  # Kelas 3+
    if prefix == "number-juta":
        return 3  # Kelas 4+
    return 6


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--rebuild", action="store_true")
    args = ap.parse_args()
    st = load_gemini_state()
    topic_kelas = load_topic_kelas()
    BATCHES.mkdir(parents=True, exist_ok=True)

    if args.rebuild:
        for nnn, status in list(st["batches"].items()):
            if status == "open" and not (INCOMING / f"{nnn}.wav").exists():
                for ext in ("txt", "json"):
                    (BATCHES / f"{nnn}.{ext}").unlink(missing_ok=True)
                del st["batches"][nnn]

    in_open = set()
    for nnn, status in st["batches"].items():
        if status == "open":
            in_open.update(json.loads((BATCHES / f"{nnn}.json").read_text()))

    groups = {}
    for u in load_texts():
        k = u["key"]
        if k in st["done"] or k in in_open:
            continue
        fails = st["failed"].get(k, 0)
        if fails >= MAX_FAILS:
            continue
        prio = unit_priority(u, topic_kelas)
        has_ar = bool(ARABIC_RE.search(u["text"]))
        groups.setdefault((prio, u["lang"], has_ar, bool(u["slow"]), fails), []).append(u)

    made = 0
    order = lambda item: (item[0][0], item[0][4], LANG_ORDER.get(item[0][1], 9), item[0][2], item[0][3])
    for (prio, lang, has_ar, slow, fails), units in sorted(groups.items(), key=order):
        char_cap = max(1, MAX_CHARS >> fails)
        line_cap = max(1, MAX_LINES >> fails)
        sec_cap = max(20, MAX_EST_SECS >> fails)
        cur, chars, secs = [], 0, 0.0
        chunks = []
        for u in units:
            uc = len(u["text"]) + 2
            us = len(u["text"]) / (9.0 if slow else 12.0) + 2.2
            if cur and (chars + uc > char_cap or len(cur) + 1 > line_cap or secs + us > sec_cap):
                chunks.append(cur)
                cur, chars, secs = [], 0, 0.0
            cur.append(u)
            chars += uc
            secs += us
        if cur:
            chunks.append(cur)
        for ch in chunks:
            nnn = f"{st['next_batch']:03d}"
            st["next_batch"] += 1
            sep = "\n\n<long pause> <long pause> <long pause>\n\n"
            body = sep.join(u["text"] for u in ch) + "\n"
            (BATCHES / f"{nnn}.txt").write_text(body, encoding="utf-8")
            (BATCHES / f"{nnn}.json").write_text(json.dumps([u["key"] for u in ch]), encoding="utf-8")
            st["batches"][nnn] = "open"
            made += 1
    save_gemini_state(st)
    print(f"{made} new batches in {BATCHES}")


if __name__ == "__main__":
    main()
