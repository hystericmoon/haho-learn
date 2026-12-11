#!/usr/bin/env python3
"""
Coverage gates for Haho Learn content (all subjects read; gates enforced for matematika and
bindonesia, other subjects only print warnings). See docs/content-growth-brief.md.

Usage: python3 scripts/check_coverage.py [--subject matematika]
Exit 1 if any gate fails for a gated subject.

Gates (per gated subject):
  G1 each kelas 1-6 has >= 6 topics
  G2 each CP element has >= 1 topic per fase (bindonesia: elements ending -membaca,
     -menyimak, -menulis must exist in every fase)
  G3 bundled-only drill topics (no runtime generator) have >= 40 items (matematika) / 30 (bindonesia)
  G4 drill banks: difficulty 3 share >= 15%, no item type above 75%, no duplicate prompts
     in a topic; item ids unique across the whole content tree
  G5 Fase A: audio_text non-empty and mcq option texts appear in audio_text (new topics = fail,
     topic ids in EXISTING_TOPICS = warning only)
Warnings only: reading/listening lessons need >= 5 questions and a word count in the kelas range.
"""
import argparse
import json
import re
import sys
from collections import Counter
from pathlib import Path

CONTENT = Path("app/src/main/assets/content")
KOTLIN = Path("app/src/main/java/com/example/data")
GATED = {"matematika": 40, "bindonesia": 30}
SUBJECTS = ["matematika", "bindonesia", "binggris", "ipas", "pai", "pancasila", "seni"]
MIN_TOPICS_PER_KELAS = 6
WORDS = {1: (40, 70), 2: (70, 110), 3: (110, 160), 4: (150, 220), 5: (200, 280), 6: (250, 350)}

# Topic ids that existed on 2026-12-10 before the content-growth helpers started.
EXISTING_TOPICS = set("""
ind-A-baca-01 ind-A-tulis-01 ind-B-baca-01 ind-B-tulis-01 ind-C-baca-01 ind-C-tulis-01
mat-A-bil-01 mat-A-bil-02 mat-A-bil-03 mat-A-alj-01 mat-A-ukur-01 mat-A-geo-01 mat-A-data-01
mat-B-bil-01 mat-B-bil-02 mat-B-bil-03 mat-B-bil-04 mat-B-alj-01 mat-B-ukur-01 mat-B-geo-01 mat-B-data-01
mat-C-bil-01 mat-C-bil-02 mat-C-alj-01 mat-C-ukur-01 mat-C-geo-01 mat-C-data-01
eng-A-01 eng-A-02 eng-B-01 eng-B-02 eng-C-01 eng-C-02
ipas-B-01 ipas-B-02 ipas-B-03 ipas-B-04 ipas-C-01 ipas-C-02 ipas-C-03 ipas-C-04
pai-A-01 pai-B-01 pai-C-01
pan-A-simbol-01 pan-A-nilai-01 pan-B-aturan-01 pan-B-nilai-01 pan-C-fakta-01 pan-C-nilai-01
sen-A-karya-01 sen-A-karya-02 sen-B-karya-01 sen-B-karya-02 sen-C-karya-01 sen-C-karya-02
""".split())


def generated_ids():
    rx = re.compile(r'"((?:mat|ind|eng|ipas|pan|pai|seni)-[ABC]-[a-z]+-\d+)"\s*->')
    ids = set()
    for f in ("DynamicQuestionEngine.kt", "NonMathQuestionGenerator.kt"):
        p = KOTLIN / f
        if p.exists():
            ids |= set(rx.findall(p.read_text(encoding="utf-8")))
    return ids


def load_subject(subject):
    """Returns list of dicts: fase, element, topic, data (loaded items file or None)."""
    out = []
    for fase_file in sorted((CONTENT / subject).glob("fase_*.json")):
        d = json.loads(fase_file.read_text(encoding="utf-8"))
        for el in d["elements"]:
            if not el["topics"]:
                out.append({"fase": d["fase"], "element": el["id"], "topic": None, "data": None})
            for t in el["topics"]:
                p = CONTENT / subject / t["items_file"]
                data = json.loads(p.read_text(encoding="utf-8")) if p.exists() else None
                out.append({"fase": d["fase"], "element": el["id"], "topic": t, "data": data})
    return out


def questions_of(data):
    if isinstance(data, list):
        return data
    if isinstance(data, dict):
        return data.get("questions", [])
    return []


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--subject", help="only this subject")
    args = ap.parse_args()
    subjects = [args.subject] if args.subject else SUBJECTS
    gen = generated_ids()

    fails, warns = [], []

    def report(subject, msg, soft=False):
        if subject in GATED and not soft:
            fails.append(f"[{subject}] {msg}")
        else:
            warns.append(f"[{subject}] {msg}")

    # Item ids across the whole tree, even when --subject is used.
    id_where = {}
    for s in SUBJECTS:
        if not (CONTENT / s).exists():
            continue
        for r in load_subject(s):
            for q in questions_of(r["data"]):
                id_where.setdefault(q.get("id"), []).append(s)

    table = {}
    for s in subjects:
        if not (CONTENT / s).exists():
            continue
        rows = load_subject(s)
        topics = [r for r in rows if r["topic"]]

        for r in topics:
            k = r["topic"]["kelas"]
            c = table.setdefault((s, k), [0, 0])
            c[0] += 1
            c[1] += len(questions_of(r["data"]))

        # G1
        for k in range(1, 7):
            n = table.get((s, k), [0, 0])[0]
            if n < MIN_TOPICS_PER_KELAS:
                report(s, f"kelas {k} has {n} topics (need >= {MIN_TOPICS_PER_KELAS})")

        # G2
        faseset = sorted({r["fase"] for r in rows})
        per_el = Counter((r["fase"], r["element"]) for r in topics)
        for r in rows:
            if per_el[(r["fase"], r["element"])] < 1:
                report(s, f"fase {r['fase']} element {r['element']} has no topic")
        if s == "bindonesia":
            for f in faseset:
                ids = {r["element"] for r in rows if r["fase"] == f}
                for suf in ("membaca", "menyimak", "menulis"):
                    if not any(i.endswith("-" + suf) for i in ids):
                        report(s, f"fase {f} has no element ending -{suf}")

        for r in topics:
            t, data = r["topic"], r["data"]
            tid = t["id"]
            qs = questions_of(data)
            is_lesson = isinstance(data, dict)
            if data is None:
                report(s, f"{tid}: items file missing")
                continue
            if is_lesson:
                # warning-only lesson checks
                if len(qs) < 5:
                    report(s, f"{tid}: lesson has {len(qs)} questions (need >= 5)", soft=True)
                text = " ".join(data.get("paragraphs", [])) or data.get("audio_text", "")
                wc = len(text.split())
                lo, hi = WORDS.get(t["kelas"], (0, 10**6))
                if not lo <= wc <= hi:
                    report(s, f"{tid}: {wc} words, kelas {t['kelas']} range {lo}-{hi}", soft=True)
            else:
                # G3 + G4 for bundled-only drills in gated subjects (warn for others)
                if tid not in gen:
                    need = GATED.get(s)
                    if need and len(qs) < need:
                        report(s, f"{tid}: {len(qs)} items (need >= {need})")
                    if qs:
                        d3 = sum(1 for q in qs if q.get("difficulty") == 3) / len(qs)
                        if d3 < 0.15:
                            report(s, f"{tid}: difficulty 3 share {d3:.0%} (need >= 15%)")
                        top_t, top_n = Counter(q.get("type") for q in qs).most_common(1)[0]
                        if top_n / len(qs) > 0.75:
                            report(s, f"{tid}: type {top_t} is {top_n/len(qs):.0%} (max 75%)")
                        dups = [k[0] for k, n in Counter((q.get("prompt"), tuple(sorted(q.get("options") or []))) for q in qs).items() if n > 1]
                        if dups:
                            report(s, f"{tid}: {len(dups)} duplicate prompts, e.g. {dups[0]!r}")
            # G5
            if r["fase"] == "A":
                soft = tid in EXISTING_TOPICS
                for q in qs:
                    at = (q.get("audio_text") or "").strip()
                    if not at:
                        report(s, f"{q.get('id')}: Fase A audio_text empty", soft=soft)
                        continue
                    if q.get("type") == "mcq":
                        low = at.lower()
                        miss = [o for o in q.get("options", []) if str(o).lower() not in low]
                        if miss:
                            report(s, f"{q.get('id')}: options not read in audio_text: {miss}", soft=soft)

    # G6: every "input" answer must be typeable on the app keypad
    # (digits, "/", space for mixed numbers, decimal comma, thousands dot, minus).
    # No letter keyboard exists, so word answers are never allowed.
    typeable = re.compile(r"^-?[0-9][0-9.,/ ]*$")
    for f in sorted(CONTENT.glob("*/items/*.json")):
        s = f.parts[-3]
        if args.subject and s != args.subject:
            continue
        for q in questions_of(json.loads(f.read_text(encoding="utf-8"))):
            if q.get("type") == "input" and not typeable.match(str(q.get("answer", "")).strip()):
                report(s, f"{q.get('id')}: input answer {q.get('answer')!r} cannot be typed on the keypad")

    for iid, where in id_where.items():
        if len(where) > 1 and (not args.subject or args.subject in where):
            report(where[0] if where[0] in GATED else (where[-1] if where[-1] in GATED else where[0]),
                   f"duplicate item id {iid} in {where}")

    # table
    print("subject      kelas: " + "  ".join(f"K{k}(t/i)" for k in range(1, 7)))
    for s in subjects:
        cells = [f"{table.get((s, k), [0, 0])[0]:>2}/{table.get((s, k), [0, 0])[1]:<4}" for k in range(1, 7)]
        print(f"{s:<12}       " + "  ".join(cells))

    def cap(lst, n=40):
        return lst[:n] + [f"... and {len(lst) - n} more"] if len(lst) > n else lst

    print(f"\nWARNINGS ({len(warns)}):")
    for w in cap(warns):
        print("  -", w)
    print()
    if fails:
        print(f"GATES FAIL ({len(fails)}):")
        for f in cap(fails, 60):
            print("  -", f)
        sys.exit(1)
    print("GATES PASS")


if __name__ == "__main__":
    main()
