#!/usr/bin/env python3
"""Step 1: group pending units into batches (build/voice/batches/NNN.txt + NNN.json).

Units whose earlier batch failed to split are batched with a smaller limit
(5000 >> failures chars), down to one unit per batch. A unit that failed 4
times is left alone (stuck) and shown by status.py.

  --rebuild  delete open batches that have no incoming WAV, then re-batch.
"""
import argparse
import json
from common import *

MAX_FAILS = 4


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--rebuild", action="store_true")
    args = ap.parse_args()
    st = load_state()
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
        groups.setdefault((u["lang"], bool(u["slow"]), fails), []).append(u)

    made = 0
    for (lang, slow, fails), units in sorted(groups.items()):
        limit = MAX_CHARS >> fails
        cur, size = [], 0
        chunks = []
        for u in units:
            n = len(u["text"]) + 2
            if cur and size + n > limit:
                chunks.append(cur)
                cur, size = [], 0
            cur.append(u)
            size += n
        if cur:
            chunks.append(cur)
        for ch in chunks:
            nnn = f"{st['next_batch']:03d}"
            st["next_batch"] += 1
            body = prompt(lang, slow) + "\n\n" + "\n\n".join(u["text"] for u in ch) + "\n"
            (BATCHES / f"{nnn}.txt").write_text(body)
            (BATCHES / f"{nnn}.json").write_text(json.dumps([u["key"] for u in ch]))
            st["batches"][nnn] = "open"
            made += 1
    save_state(st)
    print(f"{made} new batches in {BATCHES}")


if __name__ == "__main__":
    main()
