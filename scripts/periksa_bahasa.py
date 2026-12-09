#!/usr/bin/env python3
"""
Pemeriksa Bahasa Indonesia — Haho Learn
Mengadaptasi panduan alvinindra/bahasa-skills ("Baku tak mesti kaku" — EYD V & KBBI VI)
untuk memastikan seluruh salinan antarmuka (UI), laporan orang tua, dan pesan aplikasi
memakai bahasa Indonesia yang baik, alami, ramah anak SD, dan bebas campur kode.
"""

from __future__ import annotations

import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

SCAN_PATHS = [
    ROOT / "app/src/main/res/values/strings.xml",
    ROOT / "app/src/main/java/com/example/ui",
    ROOT / "app/src/main/java/com/example/audio",
    ROOT / "app/src/main/java/com/example/data/update",
    ROOT / "app/src/main/java/com/example/data/AdventureEngine.kt",
    ROOT / "app/src/main/java/com/example/data/PhonicsEngine.kt",
    ROOT / "app/src/main/java/com/example/report",
    ROOT / "manifest.json",
]

# (kategori, pola regex, saran perbaikan, case_sensitive)
RULES: list[tuple[str, str, str, bool]] = [
    # 1. Ejaan EYD V & KBBI VI
    ("EYD V / KBBI", r"\bMasyaAllah\b", "Gunakan 'Masyaallah' (KBBI VI).", True),
    ("EYD V / KBBI", r"\bMasya Allah\b", "Gunakan 'Masyaallah' (KBBI VI).", False),
    ("EYD V / KBBI", r"\bAlhamdulilah\b", "Gunakan 'Alhamdulillah'.", False),
    ("EYD V / KBBI", r"\banalisa\b", "Gunakan 'analisis'.", False),
    ("EYD V / KBBI", r"\baktifitas\b", "Gunakan 'aktivitas'.", False),
    ("EYD V / KBBI", r"\bpraktek\b", "Gunakan 'praktik'.", False),
    ("EYD V / KBBI", r"\bresiko\b", "Gunakan 'risiko'.", False),
    ("EYD V / KBBI", r"\bsistim\b", "Gunakan 'sistem'.", False),
    ("EYD V / KBBI", r"\bterimakasih\b", "Gunakan 'terima kasih' (dipisah).", False),
    ("EYD V / KBBI", r"\bsekedar\b", "Gunakan 'sekadar'.", False),
    ("EYD V / KBBI", r"\bantri\b", "Gunakan 'antre'.", False),
    ("EYD V / KBBI", r"\bnasehat\b", "Gunakan 'nasihat'.", False),
    ("EYD V / KBBI", r"\bsilahkan\b", "Gunakan 'silakan'.", False),
    ("EYD V / KBBI", r"\bdimana\b", "Pisahkan preposisi tempat: 'di mana'.", False),
    ("EYD V / KBBI", r"\bkemana\b", "Pisahkan preposisi tempat: 'ke mana'.", False),
    ("EYD V / KBBI", r"\bdirumah\b", "Pisahkan preposisi tempat: 'di rumah'.", False),
    ("EYD V / KBBI", r"\bdisekolah\b", "Pisahkan preposisi tempat: 'di sekolah'.", False),
    # 2. Campur kode & singkatan kaku Inggris-Indonesia
    ("Campur Kode", r"\boffline\b", "Gunakan 'tanpa internet'.", False),
    ("Campur Kode", r"\bonline\b", "Gunakan 'dengan internet' atau 'daring'.", False),
    ("Campur Kode", r"\bprogres\b", "Gunakan 'perkembangan', 'capaian', atau 'catatan belajar'.", False),
    ("Campur Kode", r"\bskill\b", "Gunakan 'keterampilan' atau 'materi'.", False),
    ("Campur Kode", r"\bportofolio\b", "Gunakan 'galeri karya'.", False),
    ("Campur Kode", r"\bCloud Sync\b", "Gunakan 'Sinkronisasi Akun Google'.", False),
    ("Campur Kode", r"\bSpaced Repetition\b", "Gunakan 'Ulang Pintar'.", False),
    ("Campur Kode", r"\bReset\b", "Gunakan 'Atur Ulang'.", True),
    ("Campur Kode", r"\bUpdate\b", "Gunakan 'Pembaruan' atau 'Perbarui'.", True),
    ("Campur Kode", r"\bLevel\b", "Gunakan 'Tingkat'.", True),
    ("Campur Kode", r"\bHP\b", "Gunakan 'perangkat' atau 'ponsel'.", True),
    ("Campur Kode", r"\bKls\b", "Tulis lengkap 'Kelas'.", True),
    ("Campur Kode", r"\bMapel\b", "Tulis lengkap 'Pelajaran' atau 'Mata Pelajaran'.", True),
    ("Campur Kode", r"\btersinkron\b", "Gunakan 'tersimpan' atau 'sinkron'.", False),
    ("Campur Kode", r"\bStudio Fonik\b", "Gunakan 'Latihan Eja & Lafal'.", False),
    ("Campur Kode", r"\bEnglish Lafal\b", "Gunakan 'Lafal Bahasa Inggris'.", False),
    ("Campur Kode", r"\bSuku Kata ID\b", "Gunakan 'Suku Kata Indonesia'.", False),
    ("Campur Kode", r"\bApp v\b", "Gunakan 'Versi '.", True),
    ("Campur Kode", r"\bHD\b", "Gunakan 'Sangat Jernih'.", True),
    # 3. Kebocoran istilah teknis / developer
    ("Istilah Teknis", r"default_web_client_id", "Jangan tampilkan nama kunci konfigurasi ke pengguna.", False),
    ("Istilah Teknis", r"\bkredensial\b", "Gunakan bahasa sehari-hari untuk orang tua.", False),
    ("Istilah Teknis", r"\bemulator\b", "Jangan tampilkan istilah pengembang di layar pengguna.", False),
    ("Istilah Teknis", r"\bmanifest JSON\b", "Gunakan 'tautan pembaruan' atau 'daftar pembaruan'.", False),
    ("Istilah Teknis", r"\bdi-push\b", "Jangan tampilkan istilah Git di layar pengguna.", False),
    ("Istilah Teknis", r"\bbranch\b", "Jangan tampilkan istilah Git di layar pengguna.", False),
    ("Istilah Teknis", r"\bberkas APK\b", "Gunakan 'paket aplikasi' atau 'pembaruan aplikasi'.", False),
    ("Istilah Teknis", r"\bGoogle TTS\b", "Gunakan 'Suara Google'.", True),
    # 4. Kalimat kaku, pleonasme & gaya AI-slop
    ("Gaya Bahasa", r"pelajaran yang sudah dipelajari", "Hindari pleonasme; gunakan 'materi yang sudah dipelajari'.", False),
    ("Gaya Bahasa", r"\bKeren Banget\b", "Gunakan pujian yang lebih santun untuk anak SD (mis. 'Masyaallah, Hebat!').", False),
    ("Gaya Bahasa", r"Kembali ke Ransel", "Gunakan 'Kembali ke Beranda'.", False),
    ("Gaya Bahasa", r"Rata-rata Kuasai", "Gunakan 'Rata-rata Capaian'.", False),
    ("Gaya Bahasa", r"adalah merupakan", "Hindari pleonasme; pilih 'adalah' atau 'merupakan'.", False),
    ("Gaya Bahasa", r"secara komprehensif", "Hindari gaya AI kaku; gunakan 'secara menyeluruh'.", False),
    ("Gaya Bahasa", r"ekosistem pembelajaran", "Hindari gaya AI kaku; gunakan 'lingkungan belajar'.", False),
]

STRING_LITERAL_RE = re.compile(r'"((?:\\.|[^"\\])*)"')

SKIP_LINE_MARKERS = (
    "testTag(",
    "Log.",
    "package ",
    "import ",
    "http://",
    "https://",
    "com.google.",
    "com.android.",
    "android.intent.",
    "BuildConfig",
    "route",
    "font-family",
    "background:",
    "color:",
    "border:",
    "padding:",
    "margin:",
    "box-shadow:",
    "text-align:",
    "display:",
    "grid-template",
)


def is_ignored_line(line: str) -> bool:
    stripped = line.strip()
    if stripped.startswith("//") or stripped.startswith("*") or stripped.startswith("/*"):
        return True
    return any(marker in line for marker in SKIP_LINE_MARKERS)


def is_technical_token(text: str) -> bool:
    if not text or len(text) < 2:
        return True
    if " " not in text and ("_" in text or "-" in text or "/" in text or "." in text):
        return True
    if text.startswith("#") and len(text) in (4, 7, 9):
        return True
    return False


def check_text(rel_path: str, line_no: int, text: str, findings: list[str]) -> None:
    if is_technical_token(text):
        return
    for category, pattern, advice, case_sensitive in RULES:
        flags = 0 if case_sensitive else re.IGNORECASE
        if re.search(pattern, text, flags):
            snippet = text if len(text) <= 90 else text[:87] + "..."
            findings.append(
                f"[{category}] {rel_path}:{line_no}: \"{snippet}\" -> {advice}"
            )


def scan_kotlin(path: Path, findings: list[str]) -> None:
    rel = path.relative_to(ROOT).as_posix()
    in_block_comment = False
    for idx, line in enumerate(path.read_text(encoding="utf-8").splitlines(), start=1):
        stripped = line.strip()
        if "/*" in stripped:
            in_block_comment = True
        if in_block_comment:
            if "*/" in stripped:
                in_block_comment = False
            continue
        if is_ignored_line(line):
            continue
        # Remove inline comment after code if outside quotes (simple heuristic)
        for match in STRING_LITERAL_RE.finditer(line):
            text = match.group(1)
            # Skip raw Kotlin interpolation-only tokens
            if text.startswith("$") and " " not in text:
                continue
            check_text(rel, idx, text, findings)


def scan_strings_xml(path: Path, findings: list[str]) -> None:
    rel = path.relative_to(ROOT).as_posix()
    tree = ET.parse(path)
    root = tree.getroot()
    lines = path.read_text(encoding="utf-8").splitlines()
    for elem in root.findall("string"):
        name = elem.attrib.get("name", "")
        text = "".join(elem.itertext())
        line_no = 1
        for i, line in enumerate(lines, start=1):
            if f'name="{name}"' in line:
                line_no = i
                break
        check_text(rel, line_no, text, findings)


def scan_manifest_json(path: Path, findings: list[str]) -> None:
    rel = path.relative_to(ROOT).as_posix()
    data = json.loads(path.read_text(encoding="utf-8"))
    notes = data.get("release_notes", "")
    if isinstance(notes, str):
        check_text(rel, 5, notes, findings)


def main() -> int:
    findings: list[str] = []
    files_scanned = 0

    for target in SCAN_PATHS:
        if not target.exists():
            continue
        if target.is_dir():
            for kt in sorted(target.rglob("*.kt")):
                files_scanned += 1
                scan_kotlin(kt, findings)
        elif target.suffix == ".kt":
            files_scanned += 1
            scan_kotlin(target, findings)
        elif target.suffix == ".xml":
            files_scanned += 1
            scan_strings_xml(target, findings)
        elif target.suffix == ".json":
            files_scanned += 1
            scan_manifest_json(target, findings)

    if findings:
        print(f"Ditemukan {len(findings)} temuan bahasa di {files_scanned} berkas:\n")
        for item in findings:
            print(f"  - {item}")
        return 1

    print(f"Lolos pemeriksaan Bahasa Indonesia (EYD V & KBBI): 0 temuan di {files_scanned} berkas.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
