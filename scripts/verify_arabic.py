#!/usr/bin/env python3
"""Arabic content check for app/src/main/assets/content/barab (stdlib only).

Checks: ids unique; every Arabic word has harakat; mcq answer in options and 4
unique options; order answer is a permutation; match format; no 'input' items;
audio_lang == 'ar'; audio_ar and latin present; Fase A audio reads the options.
"""
import json, re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent / "app/src/main/assets/content/barab"
HARAKAT = set("ًٌٍَُِّْٰ")
ARB = re.compile(r"[؀-ۿ]+")
LATIN_IN_AR = re.compile(r"[؀-ۿ][A-Za-z]|[A-Za-z][؀-ۿ]")
errors, warnings, seen = [], [], set()
err = errors.append


def words(s):
    return ARB.findall(s)


def check_arabic(s, where):
    if LATIN_IN_AR.search(s):
        err(f"{where}: Latin letters glued to Arabic in {s!r}")
    for w in words(s):
        letters = [c for c in w if "ء" <= c <= "ي"]
        if len(letters) < 2:
            continue  # single-letter particle or punctuation
        n = sum(1 for c in w if c in HARAKAT)
        if n == 0:
            err(f"{where}: Arabic word without harakat {w!r}")
        elif len(letters) >= 4 and n < 2:
            warnings.append(f"{where}: long word with one harakat {w!r}")


def check_item(it, where, fase, skill_ids, elems):
    iid = it.get("id")
    if iid in seen:
        err(f"{where}: duplicate id {iid}")
    seen.add(iid)
    where = f"{where}({iid})"
    for k in ("id", "skill_id", "cp_ref", "type", "prompt", "audio_text", "answer", "hint", "explanation", "audio_ar"):
        if not isinstance(it.get(k), str) or (k != "audio_ar" and not it[k].strip()):
            err(f"{where}: missing/empty {k}")
    if words(it.get("audio_text", "")) and not it.get("latin", "").strip():
        err(f"{where}: Arabic item without latin")
    if it.get("audio_lang") != "ar":
        err(f"{where}: audio_lang must be 'ar'")
    if it.get("type") not in ("mcq", "match", "order"):
        err(f"{where}: type {it.get('type')!r} not allowed (no input)")
    if it.get("skill_id") not in skill_ids:
        err(f"{where}: unknown skill_id")
    cp = it.get("cp_ref", "")
    if not cp.startswith("9941/2025:") or cp.split(":", 1)[1] not in elems:
        err(f"{where}: bad cp_ref {cp!r}")
    if it.get("difficulty") not in (1, 2, 3):
        err(f"{where}: bad difficulty")
    opts, ans, typ = it.get("options") or [], it.get("answer", ""), it.get("type")
    if typ == "mcq":
        if len(opts) != 4 or len(set(opts)) != 4:
            err(f"{where}: mcq needs 4 unique options")
        if ans not in opts:
            err(f"{where}: mcq answer not in options")
    elif typ == "order":
        if sorted(ans.split(",")) != sorted(opts) or len(set(opts)) != len(opts):
            err(f"{where}: order answer not a permutation")
        if len(opts) < 3:
            err(f"{where}: order needs >=3 words")
    elif typ == "match":
        if len(opts) != 3 or any(o.count("=") != 1 for o in opts) or ans.split("|") != opts:
            err(f"{where}: match format (answer must equal options joined by |)")
    for s in [it.get("prompt", ""), it.get("audio_text", ""), it.get("hint", ""), it.get("explanation", ""), ans] + opts:
        check_arabic(s, where)
    if words(it.get("audio_text", "")) and not it.get("audio_ar"):
        err(f"{where}: Arabic in audio_text but audio_ar empty")
    for run in [r.strip() for r in it.get("audio_ar", "").split("،") if r.strip()]:
        if run not in it.get("audio_text", ""):
            err(f"{where}: audio_ar part {run!r} not in audio_text")
    if typ == "mcq" and fase == "A":
        for o in opts:
            if o not in it.get("audio_text", ""):
                err(f"{where}: Fase A audio lacks option {o!r}")


def main():
    n_items = n_topics = 0
    for fp in sorted(ROOT.glob("fase_*.json")):
        d = json.loads(fp.read_text(encoding="utf8"))
        fase = d["fase"]
        if d.get("subject") != "barab":
            err(f"{fp.name}: subject")
        elems = {e["id"] for e in d["elements"]}
        for e in d["elements"]:
            if not e["id"].startswith(f"arb-{fase}-"):
                err(f"{e['id']}: element id prefix")
            for t in e["topics"]:
                n_topics += 1
                if not re.fullmatch(rf"arb-{fase}-[a-z]+-\d\d", t["id"]):
                    err(f"{t['id']}: topic id format")
                f = ROOT / t["items_file"]
                if not f.exists():
                    err(f"{t['id']}: missing {t['items_file']}")
                    continue
                data = json.loads(f.read_text(encoding="utf8"))
                skills = {s["id"] for s in t["skills"]}
                if t["skills"][0]["activity_type"] == "read":
                    for k in ("id", "title", "scene", "audio_text", "paragraphs", "vocabulary", "questions"):
                        if k not in data:
                            err(f"{t['id']}: reading lesson lacks {k}")
                    for p in data["paragraphs"]:
                        check_arabic(p, t["id"])
                    check_arabic(data["audio_text"], t["id"])
                    for v in data["vocabulary"]:
                        check_arabic(v["word"], t["id"])
                    if len(data["questions"]) != 6:
                        err(f"{t['id']}: needs 6 questions")
                    qs = data["questions"]
                    print(f"  {t['id']}: reading lesson, {len(qs)} questions")
                else:
                    qs = data
                    if len(qs) != 30:
                        err(f"{t['id']}: {len(qs)} items, expected 30")
                    if len({q["prompt"] for q in qs}) != len(qs):
                        err(f"{t['id']}: duplicate prompts")
                    dist = {k: sum(1 for q in qs if q["difficulty"] == k) for k in (1, 2, 3)}
                    print(f"  {t['id']}: {len(qs)} items, difficulty {dist}")
                for q in qs:
                    check_item(q, t["id"], fase, skills, elems)
                    n_items += 1
    print(f"{n_topics} topics, {n_items} items; {len(errors)} errors, {len(warnings)} warnings")
    for w in warnings[:15]:
        print("WARN", w)
    for e in errors[:60]:
        print("ERR ", e)
    return 1 if errors else 0


sys.exit(main())
