#!/usr/bin/env python3
"""
Structural verifier for ALL subjects under app/src/main/assets/content/ (stdlib only).
Run from repo root. Exit 1 on errors. Errors = things the Kotlin loader/UI would choke on
(CurriculumModels.kt via Moshi codegen: non-null fields without defaults are required).
Warnings = drift from docs/curriculum-spec.md or soft rules.
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path("app/src/main/assets/content")
KOTLIN = Path("app/src/main/java")
UI_TYPES = {"mcq", "input", "order", "match"}          # HahoViewModel.evaluateItemAnswer / PracticeScreen
ACTIVITY = {"drill", "read", "scenario", "create", "reflect"}  # HahoViewModel.startTopic (else -> drill)
FASES = {"A", "B", "C"}

errors, warnings = [], []
ids = {}  # id -> where


def err(m): errors.append(m)
def warn(m): warnings.append(m)


def claim(i, where):
    if i in ids:
        err(f"duplicate id '{i}': {where} and {ids[i]}")
    else:
        ids[i] = where


def load(p):
    try:
        return json.loads(p.read_text(encoding="utf-8"))
    except Exception as e:
        err(f"{p}: cannot parse JSON: {e}")
        return None


def need(d, key, typ, where):
    """Mimic Moshi: key must be present, non-null, right JSON type."""
    if not isinstance(d, dict):
        err(f"{where}: expected object"); return None
    if key not in d or d[key] is None:
        err(f"{where}: missing required field '{key}' (loader throws JsonDataException)"); return None
    v = d[key]
    if typ is int and (isinstance(v, bool) or not isinstance(v, int)) or \
       typ is not int and not isinstance(v, typ):
        err(f"{where}: field '{key}' should be {typ.__name__}, got {type(v).__name__}"); return None
    return v


def check_item(it, where, subject, fase, element_ids, skill_ids, source_cp):
    need(it, "id", str, where)
    iid = it.get("id") if isinstance(it, dict) else None
    if isinstance(iid, str):
        claim(iid, where); where = f"{where}({iid})"
    # loader-required
    for k in ("id", "skill_id", "cp_ref", "type", "prompt", "audio_text", "answer", "hint", "explanation"):
        need(it, k, str, where)
    for k, t in (("options", list), ("difficulty", int)):
        if k in it and it[k] is not None and need(it, k, t, where) is None:
            pass
    if "options" not in it:
        warn(f"{where}: no 'options' (spec lists it; loader defaults to empty)")
    if "difficulty" not in it:
        warn(f"{where}: no 'difficulty' (spec lists it; loader defaults to 1)")
    if isinstance(it.get("options"), list) and not all(isinstance(o, str) for o in it["options"]):
        err(f"{where}: options must be strings")
    typ, opts, ans = it.get("type"), it.get("options") or [], it.get("answer")
    if typ is not None and typ not in UI_TYPES:
        err(f"{where}: type '{typ}' not handled by UI (evaluateItemAnswer -> always wrong); handled: {sorted(UI_TYPES)}")
    diff = it.get("difficulty", 1)
    if isinstance(diff, int) and not 1 <= diff <= 3:
        err(f"{where}: difficulty {diff} outside 1-3")
    # cp_ref: "<source cp>:<element id>"
    cp = it.get("cp_ref")
    if isinstance(cp, str):
        eid = cp.split(":", 1)[1] if ":" in cp else cp
        if eid not in element_ids:
            err(f"{where}: cp_ref '{cp}' -> element '{eid}' not in {subject}/fase_{fase.lower()}.json")
        if ":" not in cp:
            warn(f"{where}: cp_ref lacks '<source>:' prefix used elsewhere")
        elif cp.split(":", 1)[0] != source_cp:
            warn(f"{where}: cp_ref source '{cp.split(':',1)[0]}' != fase source.cp '{source_cp}'")
    if it.get("skill_id") not in skill_ids and isinstance(it.get("skill_id"), str):
        err(f"{where}: skill_id '{it['skill_id']}' not a skill of this topic")
    if isinstance(ans, str):
        if typ == "mcq":
            if ans not in opts:
                err(f"{where}: mcq answer '{ans}' not in options")
            elif ans.strip() != ans:
                warn(f"{where}: answer has surrounding whitespace")
            if len(set(opts)) != len(opts):
                err(f"{where}: duplicate options")
            if len(opts) < 2:
                err(f"{where}: mcq needs >=2 options")
        elif typ == "input":
            if not ans.strip():
                err(f"{where}: empty input answer")
            if opts:
                warn(f"{where}: input item has options")
        elif typ == "order":
            parts = ans.split(",")
            if sorted(parts) != sorted(opts):
                err(f"{where}: order answer '{ans}' is not a permutation of options {opts} (UI joins with ',' exactly)")
            if len(set(opts)) != len(opts):
                err(f"{where}: duplicate order options")
            if any("," in o for o in opts):
                err(f"{where}: order option contains ',' which breaks joinToString(',') compare")
        elif typ == "match":
            pairs = []
            ok = True
            for p in ans.split("|"):
                if p.count("=") != 1:
                    err(f"{where}: match answer segment '{p}' not 'l=r'"); ok = False
                else:
                    pairs.append(tuple(x.strip() for x in p.split("=")))
            for o in opts:
                if o.count("=") != 1:
                    err(f"{where}: match option '{o}' not 'l=r'"); ok = False
            if ok:
                if sorted(pairs) != sorted(tuple(x.strip() for x in o.split("=")) for o in opts):
                    err(f"{where}: match answer pairs differ from options")
                if len({l for l, _ in pairs}) != len(pairs):
                    err(f"{where}: duplicate left side in match pairs")
    if fase == "A" and isinstance(it.get("audio_text"), str) and not it["audio_text"].strip():
        err(f"{where}: Fase A item has empty audio_text")
    elif isinstance(it.get("audio_text"), str) and not it["audio_text"].strip():
        warn(f"{where}: empty audio_text")
    for k in ("prompt", "hint", "explanation"):
        if isinstance(it.get(k), str) and not it[k].strip():
            warn(f"{where}: empty {k}")
    if "visual" in it and it["visual"] is not None:
        v = it["visual"]
        if not isinstance(v, dict) or not isinstance(v.get("kind"), str):
            err(f"{where}: visual needs string 'kind'")


def check_topic_file(p, topic, subject, fase, element_ids, source_cp):
    data = load(p)
    if data is None:
        return 0
    act = topic["skills"][0]["activity_type"] if topic.get("skills") else "drill"
    skill_ids = {s.get("id") for s in topic.get("skills", [])}
    w = str(p.relative_to(ROOT))
    n = 0
    if act in ("read",):
        if not isinstance(data, dict):
            err(f"{w}: topic is '{act}' so loader expects ReadingLesson object, got {type(data).__name__}"); return 0
        for k in ("id", "cp_ref", "title", "scene", "audio_text"):
            need(data, k, str, w)
        need(data, "paragraphs", list, w)
        need(data, "questions", list, w)
        if isinstance(data.get("id"), str) and data["id"] != topic.get("id"):
            warn(f"{w}: lesson id {data['id']!r} != topic id {topic.get('id')!r}")
        if isinstance(data.get("cp_ref"), str) and data["cp_ref"].split(":", 1)[-1] not in element_ids:
            err(f"{w}: cp_ref '{data['cp_ref']}' not an element of this fase")
        for i, vq in enumerate(data.get("vocabulary") or []):
            if not isinstance(vq, dict) or "word" not in vq or "meaning" not in vq:
                err(f"{w}: vocabulary[{i}] needs word+meaning")
        if fase == "A" and not str(data.get("audio_text", "")).strip():
            err(f"{w}: Fase A reading lesson with empty audio_text")
        for q in data.get("questions") or []:
            check_item(q, w, subject, fase, element_ids, skill_ids, source_cp); n += 1
    elif act == "scenario":
        if not isinstance(data, dict):
            err(f"{w}: topic is scenario so loader expects ScenarioLesson object, got {type(data).__name__}"); return 0
        for k in ("id", "cp_ref", "title", "closing_message"):
            need(data, k, str, w)
        steps = need(data, "steps", list, w) or []
        if isinstance(data.get("id"), str) and data["id"] != topic.get("id"):
            warn(f"{w}: lesson id {data['id']!r} != topic id {topic.get('id')!r}")
        if isinstance(data.get("cp_ref"), str) and data["cp_ref"].split(":", 1)[-1] not in element_ids:
            err(f"{w}: cp_ref '{data['cp_ref']}' not an element of this fase")
        if not steps: err(f"{w}: scenario has no steps (UI may index empty list)")
        step_ids = set()
        for s in steps:
            sw = f"{w}/step"
            for k in ("id", "scene", "story", "audio_text", "question"):
                need(s, k, str, sw)
            need(s, "characters", list, sw)
            if isinstance(s.get("id"), str):
                if s["id"] in step_ids: err(f"{sw}: duplicate step id {s['id']} in lesson")
                step_ids.add(s["id"])
            ch = need(s, "choices", list, sw) or []
            if not ch: err(f"{sw}({s.get('id')}): no choices")
            for c in ch:
                for k in ("id", "label", "outcome", "value_note", "sila"):
                    need(c, k, str, f"{sw}({s.get('id')})/choice")
            if fase == "A" and not str(s.get("audio_text", "")).strip():
                err(f"{sw}({s.get('id')}): Fase A step empty audio_text")
    elif act in ("create", "reflect"):
        if not isinstance(data, dict):
            err(f"{w}: topic is '{act}' so loader expects CreateLesson object, got {type(data).__name__}"); return 0
        for k in ("id", "cp_ref", "title", "prompt", "audio_text", "guide_type"):
            need(data, k, str, w)
        for k in ("steps", "reflection_prompts", "reflection_tags"):
            need(data, k, list, w)
        if isinstance(data.get("id"), str) and data["id"] != topic.get("id"):
            warn(f"{w}: lesson id {data['id']!r} != topic id {topic.get('id')!r}")
        if isinstance(data.get("cp_ref"), str) and data["cp_ref"].split(":", 1)[-1] not in element_ids:
            err(f"{w}: cp_ref '{data['cp_ref']}' not an element of this fase")
        if data.get("guide_type") not in ("none", "grid", "symmetry", "frame", None):
            warn(f"{w}: guide_type '{data.get('guide_type')}' not in none|grid|symmetry|frame")
        if fase == "A" and not str(data.get("audio_text", "")).strip():
            err(f"{w}: Fase A create lesson empty audio_text")
    else:  # drill (anything else falls to drill in the app)
        if act not in ACTIVITY:
            warn(f"{w}: activity_type '{act}' unknown, app treats as drill")
        if not isinstance(data, list):
            err(f"{w}: drill topic expects JSON array of items, got {type(data).__name__}"); return 0
        if not data:
            err(f"{w}: empty items list (startDrillPractice silently returns, tile does nothing)")
        for it in data:
            check_item(it, w, subject, fase, element_ids, skill_ids, source_cp); n += 1
    return n


def main():
    n_files = n_topics = n_items = 0
    subjects = sorted(d for d in ROOT.iterdir() if d.is_dir())
    for sd in subjects:
        subject = sd.name
        used_item_files = set()
        for fp in sorted(sd.glob("fase_*.json")):
            n_files += 1
            d = load(fp)
            if d is None: continue
            w = str(fp.relative_to(ROOT))
            for k in ("subject", "fase"):
                need(d, k, str, w)
            src = need(d, "source", dict, w) or {}
            need(src, "cp", str, w + "/source"); need(src, "book", str, w + "/source")
            els = need(d, "elements", list, w) or []
            fase = str(d.get("fase", ""))
            if d.get("subject") != subject: err(f"{w}: subject '{d.get('subject')}' != folder '{subject}'")
            if fase.upper() != fp.stem.split("_")[1].upper(): err(f"{w}: fase '{fase}' != filename")
            if fase not in FASES: err(f"{w}: fase '{fase}' not A/B/C (loader compares uppercase)")
            if not els: err(f"{w}: no elements")
            element_ids = {e.get("id") for e in els if isinstance(e, dict)}
            for e in els:
                for k in ("id", "name", "cp_text"):
                    need(e, k, str, w + "/element")
                if isinstance(e.get("id"), str): claim(e["id"], w)
                tps = need(e, "topics", list, w + "/element") or []
                for t in tps:
                    tw = f"{w}/topic"
                    for k in ("id", "title", "items_file"):
                        need(t, k, str, tw)
                    for k in ("kelas", "order"):
                        need(t, k, int, tw)
                    sk = need(t, "skills", list, tw) or []
                    if isinstance(t.get("id"), str): claim(t["id"], tw); tw = f"{w}/{t['id']}"
                    if not sk: warn(f"{tw}: no skills")
                    for s in sk:
                        for k in ("id", "desc", "activity_type"):
                            need(s, k, str, tw + "/skill")
                        if isinstance(s.get("id"), str): claim(s["id"], tw + "/skill")
                        if s.get("activity_type") not in ACTIVITY:
                            warn(f"{tw}: activity_type '{s.get('activity_type')}' unknown")
                    if isinstance(t.get("kelas"), int):
                        exp = {"A": (1, 2), "B": (3, 4), "C": (5, 6)}.get(fase)
                        if exp and t["kelas"] not in exp: warn(f"{tw}: kelas {t['kelas']} outside fase {fase} {exp}")
                    if subject == "pai" and t.get("needs_parent_review") is not True:
                        warn(f"{tw}: PAI topic missing needs_parent_review: true (spec)")
                    if len({s.get('activity_type') for s in sk}) > 1:
                        warn(f"{tw}: mixed activity types; app dispatches on first skill only")
                    n_topics += 1
                    itf = t.get("items_file")
                    if isinstance(itf, str):
                        ip = sd / itf
                        used_item_files.add(ip.resolve())
                        if not ip.is_file():
                            err(f"{tw}: items_file '{itf}' does not exist")
                        else:
                            n_items += check_topic_file(ip, t, subject, fase, element_ids, src.get("cp", ""))
        for ip in sorted((sd / "items").glob("*.json")) if (sd / "items").is_dir() else []:
            if ip.resolve() not in used_item_files:
                warn(f"{ip.relative_to(ROOT)}: orphan items file (no topic references it)")
    # Kotlin references to content paths
    refs = set()
    for kt in KOTLIN.rglob("*.kt"):
        for m in re.finditer(r'"([^"\n]*content/[^"\n]*)"', kt.read_text(encoding="utf-8")):
            refs.add((str(kt), m.group(1)))
    for kt, s in sorted(refs):
        if "$" in s or s.startswith("http") or "content_updates" in s:
            continue
        rel = s.split("content/", 1)[1]
        if rel and not (ROOT / rel).exists():
            err(f"{kt}: references content/{rel} which does not exist")
    for w in warnings: print("WARN:", w)
    for e in errors: print("ERROR:", e)
    if errors:
        print(f"FAIL: {len(errors)} errors, {len(warnings)} warnings ({n_files} fase files, {n_topics} topics, {n_items} drill/question items)")
        sys.exit(1)
    print(f"OK: {len(subjects)} subjects, {n_files} fase files, {n_topics} topics, {n_items} items, "
          f"{len(ids)} unique ids, {len(warnings)} warnings")


if __name__ == "__main__":
    main()
