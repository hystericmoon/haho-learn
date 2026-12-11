#!/usr/bin/env python3
"""Fill `cp_text` of every element in content/<subject>/fase_*.json with the official
Capaian Pembelajaran text from docs/cp/bskap-046-2025-sd.json (Kepka BSKAP 046/H/KR/2025).

  python3 scripts/apply_official_cp.py --dry-run
  python3 scripts/apply_official_cp.py --apply --backup-dir <dir>

Subjects not in the official file (pai = BKPDM 020/2026, barab = Kepdirjen Pendis 9941/2025)
are skipped. Mapping app element -> official element is the explicit table MAP below
(keyed by the last part of the element id, e.g. "mat-A-bilangan" -> "bilangan").
Elements with no mapping or no official text for that fase are listed as UNMAPPED and left alone.
"""
import argparse, glob, json, os, shutil, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CONTENT = os.path.join(ROOT, "app/src/main/assets/content")
OFFICIAL = os.path.join(ROOT, "docs/cp/bskap-046-2025-sd.json")

MAP = {
    "matematika": {"bilangan": "Bilangan", "aljabar": "Aljabar", "pengukuran": "Pengukuran",
                   "geometri": "Geometri", "data": "Analisis Data dan Peluang"},
    "bindonesia": {"menyimak": "Menyimak", "membaca": "Membaca dan Memirsa", "menulis": "Menulis",
                   "berbicara": "Berbicara dan Mempresentasikan"},
    "binggris": {"menyimak": "Menyimak - Berbicara (Listening - Speaking)",
                 "membaca": "Membaca - Memirsa (Reading - Viewing)",
                 "menulis": "Menulis - Mempresentasikan (Writing - Presenting)"},
    # official IPAS has only 2 elements; the app's "sosial" element belongs to Pemahaman IPAS
    "ipas": {"pemahaman": "Pemahaman IPAS", "sosial": "Pemahaman IPAS"},
    "pancasila": {"pancasila": "Pancasila", "uud": "Undang-Undang Dasar Negara Republik Indonesia Tahun 1945",
                  "bhinneka": "Bhinneka Tunggal Ika", "nkri": "Negara Kesatuan Republik Indonesia"},
    # app has one Seni element per fase (id key "menciptakan"); pick the official Seni Rupa
    # element that fits each fase's topics (A: observe shapes, B: make works, C: design + artistic thinking)
    "seni": {"menciptakan": {"A": "Mengalami (Experiencing)",
                             "B": "Menciptakan (Making/Creating)",
                             "C": "Berpikir dan Bekerja Artistik (Thinking and Working Artistically)"}},
}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--apply", action="store_true")
    ap.add_argument("--backup-dir")
    a = ap.parse_args()
    if a.apply == a.dry_run:
        sys.exit("give exactly one of --dry-run / --apply")
    if a.apply and not a.backup_dir:
        sys.exit("--apply needs --backup-dir (files are backed up first)")
    off = json.load(open(OFFICIAL, encoding="utf8"))
    changed = same = 0
    unmapped = []
    skipped = []
    for path in sorted(glob.glob(os.path.join(CONTENT, "*", "fase_*.json"))):
        rel = os.path.relpath(path, CONTENT)
        subj = rel.split(os.sep)[0]
        if subj not in off or subj not in MAP:
            skipped.append(rel)
            continue
        d = json.load(open(path, encoding="utf8"))
        fase = d["fase"]
        dirty = False
        for el in d["elements"]:
            key = el["id"].split("-", 2)[-1].split("-")[0]
            name = MAP[subj].get(key)
            if isinstance(name, dict):
                name = name.get(fase)
            rec = off[subj].get(fase, {}).get(name) if name else None
            if not rec:
                why = "no mapping" if not name else f"no official text for fase {fase}"
                unmapped.append(f"{rel}: {el['id']} ({el['name']}): {why}")
                continue
            new = rec["text"]
            old = el.get("cp_text", "")
            if old == new:
                same += 1
                continue
            changed += 1
            print(f"CHANGE {rel} {el['id']} <- '{name}' (PDF p.{rec['page']})")
            print(f"   old: {old[:110]}")
            print(f"   new: {new[:110]}")
            el["cp_text"] = new
            dirty = True
        if dirty and a.apply:
            os.makedirs(os.path.join(a.backup_dir, subj), exist_ok=True)
            shutil.copy2(path, os.path.join(a.backup_dir, rel))
            with open(path, "w", encoding="utf8") as f:
                json.dump(d, f, ensure_ascii=False, indent=2)
                f.write("\n")
    print(f"\nSKIPPED files (not in official file): {skipped}")
    print(f"UNMAPPED ({len(unmapped)}):")
    for u in unmapped:
        print("  " + u)
    print(f"\nSummary: {changed} would change, {same} already identical, {len(unmapped)} unmapped" if a.dry_run
          else f"\nApplied: {changed} changed, {same} identical, {len(unmapped)} unmapped")


if __name__ == "__main__":
    main()
