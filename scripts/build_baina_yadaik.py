#!/usr/bin/env python3
"""Build app/src/main/assets/content/baina_yadaik/ from baina_yadaik_part1 & part2."""
import json
import re
from pathlib import Path

from baina_yadaik_part1 import MIDTERM_EXAM_1, PART1_UNITS
from baina_yadaik_part2 import FINAL_EXAM_2, PART2_UNITS

ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "app" / "src" / "main" / "assets" / "content" / "baina_yadaik"
ITEMS_DIR = OUT_DIR / "items"
CP_SOURCE = "ABY-Jilid-1"
ARABIC_RE = re.compile(r"[\u0600-\u06FF\u0750-\u077F\u08A0-\u08FF]+(?:[\s،؟!.\-]*[\u0600-\u06FF\u0750-\u077F\u08A0-\u08FF]+)*")


def extract_arabic(text: str) -> str:
    parts = [m.group(0).strip(" ،؟!.-") for m in ARABIC_RE.finditer(text)]
    return " ، ".join(p for p in parts if p)


def build_item(item_id: str, skill_id: str, cp_ref: str, spec: tuple) -> dict:
    typ, prompt, ans, opts, latin, hint, expl, diff = spec
    audio_ar = extract_arabic(prompt) or extract_arabic(ans) or extract_arabic(" ".join(opts))
    # Keep audio_text cleanly Indonesian/readable; Arabic audio runs via audio_ar.
    audio_text = re.sub(r"\s{2,}", " ", ARABIC_RE.sub("", prompt)).strip()
    if not audio_text or len(audio_text) < 6:
        audio_text = "Jawablah soal bahasa Arab berikut ini."
    return {
        "id": item_id,
        "skill_id": skill_id,
        "cp_ref": cp_ref,
        "type": typ,
        "prompt": prompt,
        "audio_text": audio_text,
        "audio_lang": "ar",
        "audio_ar": audio_ar,
        "latin": latin,
        "options": opts,
        "answer": ans,
        "hint": hint,
        "explanation": expl,
        "difficulty": diff,
    }


def build_hiwar_lesson(unit_spec: dict, cp_ref: str) -> tuple[dict, dict]:
    u = unit_spec["unit"]
    tid = f"aby-u{u:02d}-hiwar"
    sid = f"{tid}-s1"
    title = f"Wahdah {u}: Hiwar — {unit_spec['id_title']}"

    topic_meta = {
        "id": tid,
        "title": title,
        "kelas": 1,
        "order": (u * 2) - 1 if u <= 8 else (u * 2),
        "skills": [
            {
                "id": sid,
                "desc": f"Membaca dan memahami percakapan {unit_spec['id_title']} ({unit_spec['ar_title']})",
                "activity_type": "read",
            }
        ],
        "items_file": f"items/{tid}.json",
    }

    paragraphs = [f"{spk}: {line}" for spk, line, _, _ in unit_spec["hiwar"]]
    paragraphs_latin = [lat for _, _, lat, _ in unit_spec["hiwar"]]
    paragraphs_id = [tr for _, _, _, tr in unit_spec["hiwar"]]
    vocab = [{"word": w, "meaning": f"{m} ({lat})"} for w, lat, m in unit_spec["vocab"]]

    questions = []
    for qi, (q_prompt, q_ans, q_opts, q_hint, q_expl) in enumerate(unit_spec["hiwar_questions"], start=1):
        ar_parts = extract_arabic(q_prompt) or extract_arabic(q_ans)
        questions.append(
            {
                "id": f"aby-u{u:02d}-h-q{qi}",
                "skill_id": sid,
                "cp_ref": cp_ref,
                "type": "mcq",
                "prompt": q_prompt,
                "audio_text": q_prompt,
                "audio_lang": "ar",
                "audio_ar": ar_parts,
                "latin": "",
                "options": q_opts,
                "answer": q_ans,
                "hint": q_hint,
                "explanation": q_expl,
                "difficulty": 1 if qi <= 2 else (2 if qi <= 4 else 3),
            }
        )

    lesson = {
        "id": tid,
        "cp_ref": cp_ref,
        "title": title,
        "scene": unit_spec["scene"],
        "paragraphs": paragraphs,
        "paragraphs_latin": paragraphs_latin,
        "paragraphs_id": paragraphs_id,
        "vocabulary": vocab,
        "audio_text": f"Simak dan bacalah percakapan Wahdah {u} tentang {unit_spec['id_title']}.",
        "audio_ar": " ".join(line for _, line, _, _ in unit_spec["hiwar"]),
        "questions": questions,
    }
    return topic_meta, lesson


def build_drill_topic(unit_spec: dict, cp_ref: str) -> tuple[dict, list[dict]]:
    u = unit_spec["unit"]
    tid = f"aby-u{u:02d}-lat"
    sid = f"{tid}-s1"
    title = f"Wahdah {u}: Latihan — {unit_spec['id_title']}"

    topic_meta = {
        "id": tid,
        "title": title,
        "kelas": 1,
        "order": (u * 2) if u <= 8 else (u * 2) + 1,
        "skills": [
            {
                "id": sid,
                "desc": f"Berlatih kosakata dan pola kalimat {unit_spec['id_title']}",
                "activity_type": "drill",
            }
        ],
        "items_file": f"items/{tid}.json",
    }
    items = [
        build_item(f"aby-u{u:02d}-q{idx}", sid, cp_ref, spec)
        for idx, spec in enumerate(unit_spec["drills"], start=1)
    ]
    return topic_meta, items


def build_exam_topic(exam_spec: dict, cp_ref: str, order: int) -> tuple[dict, list[dict]]:
    tid = exam_spec["id"]
    sid = f"{tid}-s1"
    topic_meta = {
        "id": tid,
        "title": exam_spec["title"],
        "kelas": 1,
        "order": order,
        "skills": [
            {
                "id": sid,
                "desc": exam_spec["desc"],
                "activity_type": "drill",
            }
        ],
        "items_file": f"items/{tid}.json",
    }
    items = [
        build_item(f"{tid}-q{idx}", sid, cp_ref, spec)
        for idx, spec in enumerate(exam_spec["items"], start=1)
    ]
    return topic_meta, items


def main() -> None:
    ITEMS_DIR.mkdir(parents=True, exist_ok=True)
    # Remove stale files if re-run
    for old in ITEMS_DIR.glob("*.json"):
        old.unlink()

    bag1_topics = []
    cp1 = f"{CP_SOURCE}:aby-bagian-1"
    for unit_spec in PART1_UNITS:
        hm, hlesson = build_hiwar_lesson(unit_spec, cp1)
        bag1_topics.append(hm)
        (ITEMS_DIR / f"{hm['id']}.json").write_text(
            json.dumps(hlesson, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
        )
        dm, ditems = build_drill_topic(unit_spec, cp1)
        bag1_topics.append(dm)
        (ITEMS_DIR / f"{dm['id']}.json").write_text(
            json.dumps(ditems, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
        )

    ex1_meta, ex1_items = build_exam_topic(MIDTERM_EXAM_1, cp1, order=17)
    bag1_topics.append(ex1_meta)
    (ITEMS_DIR / f"{ex1_meta['id']}.json").write_text(
        json.dumps(ex1_items, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )

    bag2_topics = []
    cp2 = f"{CP_SOURCE}:aby-bagian-2"
    for unit_spec in PART2_UNITS:
        hm, hlesson = build_hiwar_lesson(unit_spec, cp2)
        bag2_topics.append(hm)
        (ITEMS_DIR / f"{hm['id']}.json").write_text(
            json.dumps(hlesson, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
        )
        dm, ditems = build_drill_topic(unit_spec, cp2)
        bag2_topics.append(dm)
        (ITEMS_DIR / f"{dm['id']}.json").write_text(
            json.dumps(ditems, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
        )

    ex2_meta, ex2_items = build_exam_topic(FINAL_EXAM_2, cp2, order=34)
    bag2_topics.append(ex2_meta)
    (ITEMS_DIR / f"{ex2_meta['id']}.json").write_text(
        json.dumps(ex2_items, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )

    curriculum = {
        "subject": "baina_yadaik",
        "fase": "A",
        "source": {
            "cp": CP_SOURCE,
            "book": "Al-Arabiyyah Baina Yadaik Jilid 1 (Wahdah 1–16) — materi terstruktur untuk semua usia",
        },
        "elements": [
            {
                "id": "aby-bagian-1",
                "name": "Bagian 1: Wahdah 1–8",
                "cp_text": "Al-Arabiyyah Baina Yadaik Jilid 1 Bagian Pertama: Salam, Keluarga, Tempat Tinggal, Kehidupan Sehari-hari, Makanan, Shalat, Belajar, dan Pekerjaan.",
                "topics": bag1_topics,
            },
            {
                "id": "aby-bagian-2",
                "name": "Bagian 2: Wahdah 9–16",
                "cp_text": "Al-Arabiyyah Baina Yadaik Jilid 1 Bagian Kedua: Belanja, Cuaca, Orang & Tempat, Hobi, Perjalanan, Haji & Umrah, Kesehatan, dan Liburan.",
                "topics": bag2_topics,
            },
        ],
    }
    (OUT_DIR / "fase_a.json").write_text(
        json.dumps(curriculum, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )
    total_topics = len(bag1_topics) + len(bag2_topics)
    print(f"Wrote {total_topics} topics to {OUT_DIR}")


if __name__ == "__main__":
    main()
