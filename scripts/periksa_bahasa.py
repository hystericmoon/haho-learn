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

# ---------------------------------------------------------------------------
# Aturan tambahan dari docs/bahasa-standard.md (dipakai juga untuk Kotlin).
# ---------------------------------------------------------------------------
_NONBAKU = [
    (r"\bapotik\b", "apotek"), (r"\bijin\b", "izin"), (r"\bjadual\b", "jadwal"),
    (r"\bnafas\b", "napas"), (r"\bmerubah\b", "mengubah"), (r"\bdirubah\b", "diubah"),
    (r"\bkwalitas\b", "kualitas"), (r"\bobyek\b", "objek"), (r"\bsubyek\b", "subjek"),
    (r"\bkarir\b", "karier"), (r"\bcoklat\b", "cokelat"), (r"\bijasah\b", "ijazah"),
    (r"\bJum['’]at\b", "Jumat"), (r"\bNopember\b", "November"), (r"\bhakekat\b", "hakikat"),
    (r"\bkreatifitas\b", "kreativitas"), (r"\bkreatifit\w*", "kreativitas"),
    (r"\b(?:meng|di)?himbau\w*", "imbau / mengimbau"), (r"\bhutang\b", "utang"),
    (r"\bseksama\b", "saksama"), (r"\bdisini\b", "di sini"), (r"\bdisana\b", "di sana"),
    (r"\bdisitu\b", "di situ"), (r"\bapapun\b", "apa pun"), (r"\bsiapapun\b", "siapa pun"),
    (r"\bkesekolah\b", "ke sekolah"), (r"\bbekerjasama\b", "bekerja sama"),
    (r"\bkerjasama\b", "kerja sama"), (r"\borangtua\b", "orang tua"),
    (r"\bsistim\b", "sistem"), (r"\bresiko\b", "risiko"),
]
EXTRA_RULES: list[tuple[str, str, str, bool]] = [
    ("Non-baku", pat, f"Gunakan '{fix}'.", False) for pat, fix in _NONBAKU
] + [
    ("Gaya Bahasa", r"\bagar supaya\b", "Pilih salah satu: 'agar' atau 'supaya'.", False),
    ("Gaya Bahasa", r"\bdemi untuk\b", "Pilih salah satu: 'demi' atau 'untuk'.", False),
    ("Gaya Bahasa", r"\bmulai sejak\b", "Pilih salah satu: 'mulai' atau 'sejak'.", False),
    ("Gaya Bahasa", r"\bsangat\b[^.!?]{0,40}?\bsekali\b", "Penanda ganda: pilih 'sangat' atau 'sekali'.", False),
    ("Kata Ulang", r"\bpara\s+(\w{3,})-\1\b", "'para' sudah jamak; jangan ditambah kata ulang.", False),
    ("Kata Ulang", r"\b[a-zA-Z]{3,}2\b", "Kata ulang ditulis dengan tanda hubung (anak-anak), bukan angka 2.", True),
    ("Uang", r"\bRp\s+\d", "Tulis 'Rp12.500' tanpa spasi.", True),
    ("Uang", r"\bRp\s?[\d.]+,00\b", "Hapus ',00' pada nominal rupiah.", True),
    ("Satuan", r"(?<![\w.])\d+(?:,\d+)?(?:cm|mm|km|kg|mg|ml|dm|cm[²³]|m[²³]|g|l|m)(?![\w²³])",
     "Beri spasi antara angka dan satuan: '12 cm'.", True),
    ("Waktu", r"(?<![\d:])(?:[01]?\d|2[0-3]):[0-5]\d(?![\d:])", "Waktu memakai titik: 07.30.", True),
    ("Spasi", r"(?<=\w)[ \t]+[,;!?](?=\s|$)", "Hapus spasi sebelum tanda baca.", True),
    ("Spasi", r"(?<=[A-Za-zÀ-ɏ])[ \t]+\.(?![.\d])", "Hapus spasi sebelum titik.", True),
    ("Spasi", r"\S {2,}\S", "Spasi ganda.", True),
    ("Spasi", r"[a-z]{2,}[,;!?][A-Za-z]", "Beri spasi setelah tanda baca.", True),
    ("Spasi", r"[a-z]{3,}\.[A-Z][a-z]", "Beri spasi setelah titik.", True),
]

# Pola yang hanya perlu ditinjau manusia (peringatan, tidak gagal).
WARN_RULES: list[tuple[str, str, str, bool]] = [
    ("Tinjau", r"\bdi mana\b", "'di mana' sebagai kata penghubung relatif: ganti 'tempat'/'yang'.", False),
    ("Tinjau", r"\byang mana\b", "'yang mana' sebagai kata penghubung relatif: cukup 'yang'.", False),
    ("Tinjau", r"(?<![\d.,])\d{1,3}\.\d{1,2}(?![\d.])(?!\s*(?:WIB|WITA|WIT)\b)", "Titik desimal? Bahasa Indonesia memakai koma (2,5); titik untuk ribuan/waktu.", True),
    ("Tinjau", r"(?<![\d.,])\d+\.\d{4,}(?!\d)", "Titik desimal? Gunakan koma.", True),
    ("Tinjau", r"\brubah\b", "'rubah' = hewan; untuk 'change' gunakan 'ubah'.", False),
]

KID_ONLY_RULES: list[tuple[str, str, str, bool]] = [
    ("Sapaan", r"\bAnda\b", "Gunakan 'kamu' untuk anak.", True),
]
DIGIT_START_RE = re.compile(r"(?:^|(?<=[.!?]\s))\d[\d.,]*\s+[A-Za-z]{2,}")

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


KOTLIN_EXTRA = [r for r in EXTRA_RULES if r[0] in ("Non-baku", "Gaya Bahasa")]


def check_text(rel_path: str, line_no: int, text: str, findings: list[str]) -> None:
    if is_technical_token(text):
        return
    for category, pattern, advice, case_sensitive in RULES + KOTLIN_EXTRA:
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



# ---------------------------------------------------------------------------
# Pemindaian konten kurikulum (JSON)
# ---------------------------------------------------------------------------
CONTENT_DIR = ROOT / "app/src/main/assets/content"
ARABIC_RE = re.compile(r"[\u0600-\u06FF\u0750-\u077F\uFB50-\uFDFF\uFE70-\uFEFF]")
# Kolom yang berisi teks Indonesia untuk anak.
TEXT_KEYS = {
    "title", "desc", "prompt", "options", "answer", "hint", "explanation",
    "audio_text", "paragraphs", "paragraphs_id", "word", "meaning", "story",
    "question", "label", "outcome", "value_note", "closing_message",
    "reflection_prompts", "scene",
}
# Kolom soal (dibaca anak) -> aturan "Anda" berlaku.
KID_KEYS = {"prompt", "options", "answer", "hint", "explanation", "audio_text",
            "paragraphs", "paragraphs_id", "story", "question", "label", "outcome"}
SKIP_KEYS = {"latin", "audio_ar", "paragraphs_latin", "cp_text", "cp_ref", "source",
             "id", "skill_id", "check", "visual", "type", "items_file", "characters"}
SENTENCE_KEYS = {"prompt", "hint", "explanation", "audio_text", "paragraphs", "paragraphs_id",
                 "story", "question", "outcome"}
# Aturan ejaan/format yang dikecualikan untuk pilihan jawaban salah (soal kata baku).
OPTION_EXEMPT_CATEGORIES = {"Non-baku", "EYD V / KBBI", "Kata Ulang", "Uang", "Satuan",
                            "Waktu", "Tinjau", "Gaya Bahasa", "Campur Kode", "Sapaan"}
# Soal yang sengaja menampilkan bentuk tidak baku (pelajaran kata baku / kalimat efektif).
TEACHES_NONBAKU_ITEMS = {
    "ind-B-tulis-04-q22", "ind-C-tulis-02-q7", "ind-C-tulis-02-q20", "ind-C-tulis-02-q23",
    "ind-C-tulis-02-q30", "ind-A-tulis-01-q8", "ind-A-tulis-01-q18", "ind-A-tulis-02-q15",
    "ind-B-tulis-01-q7", "ind-B-tulis-03-q30",
} | {f"ind-C-baca-06-q{n}" for n in range(1, 31)}

EN_WORDS = set("the a an is are am you your he she it we they to of in on at and or for with this that "
               "what how where who my his her our good morning night hello hi please thank thanks yes no "
               "i me do does can have has like name from can't it's i'm not".split())
ID_WORDS = set("yang dan di ke dari untuk adalah ini itu dengan pada saya kamu aku kita mereka tidak "
               "apa siapa bagaimana berapa atau akan sudah ada juga lebih sebuah sebagai oleh karena "
               "saat yg bisa dapat harus bagian arti berarti artinya".split())


def looks_english(text: str) -> bool:
    words = re.findall(r"[A-Za-z']+", text.lower())
    if not words:
        return False
    en = sum(w in EN_WORDS for w in words)
    idn = sum(w in ID_WORDS for w in words)
    if idn:
        return en > idn
    return en > 0 or all(w.isascii() for w in words) and len(words) <= 3 and en == 0 and False


def content_rules_for(text: str, key: str):
    rules = list(RULES) + list(EXTRA_RULES)
    if key in KID_KEYS:
        rules += KID_ONLY_RULES
    return rules


def sentence_is_question(text: str, pos: int) -> bool:
    start = max(text.rfind(".", 0, pos), text.rfind("!", 0, pos), text.rfind("?", 0, pos)) + 1
    ends = [e for e in (text.find(c, pos) for c in ".!?") if e != -1]
    end = min(ends) if ends else len(text) - 1
    return text[end:end + 1] == "?"


def check_content_string(text: str, key: str, is_option_distractor: bool, subject: str):
    """Kembalikan daftar (severity, kategori, cuplikan, saran)."""
    out = []
    if not text or len(text) < 2:
        return out
    if ARABIC_RE.search(text):
        return out
    if " " not in text and ("," in text) and (key == "answer" or text.count(",") >= 2):
        return out  # jawaban susun-kata: kata digabung dengan koma
    if subject == "binggris" and looks_english(text):
        return out
    seen = set()
    for category, pattern, advice, cs in content_rules_for(text, key):
        if is_option_distractor and category in OPTION_EXEMPT_CATEGORIES:
            continue
        m = re.search(pattern, text, 0 if cs else re.IGNORECASE)
        if m and (category, advice) not in seen:
            seen.add((category, advice))
            out.append(("ERR", category, m.group(0), advice))
    for category, pattern, advice, cs in WARN_RULES:
        if is_option_distractor:
            continue
        for m in re.finditer(pattern, text, 0 if cs else re.IGNORECASE):
            if "di mana" in advice or "yang mana" in advice:
                pre = text[max(0, m.start() - 12):m.start()]
                if sentence_is_question(text, m.start()) or text[m.end():m.end() + 1] == "-":
                    continue
                if not re.search(r"[a-z] $", pre) or re.search(r"\b(tinggal|berada|letak\w*|pergi|bekerja|kata tanya|Pilih)\s$", pre):
                    continue
            if "desimal" in advice:
                if re.fullmatch(r"(?:[01]\d|2[0-3])\.[0-5]\d", m.group(0)):
                    continue  # waktu 07.30
                before = text[max(0, m.start() - 8):m.start()].lower()
                if re.search(r"(pukul|jam|pkl)\s*$", before):
                    continue
            out.append(("WARN", category, m.group(0), advice))
            break
    if key in SENTENCE_KEYS and not is_option_distractor:
        for m in DIGIT_START_RE.finditer(text):
            tail = text[m.start():]
            end = re.search(r"(?<=[a-z])[.!?](?:\s|$)", tail)
            sentence = tail[:end.end()] if end else tail
            if re.search(r"[=+×÷/]|\s-\s", sentence):
                continue  # kalimat berupa persamaan
            out.append(("ERR", "Angka", m.group(0), "Kalimat tidak boleh diawali angka; tulis dengan huruf."))
            break
    return out


def iter_strings(node, key, item_id, ctx, subject):
    """Hasilkan (item_id, key, text, is_distractor)."""
    if isinstance(node, dict):
        nid = node.get("id", item_id) if isinstance(node.get("id"), str) else item_id
        lang = node.get("audio_lang")
        answer = node.get("answer") if isinstance(node.get("answer"), str) else None
        question_like = "options" in node and answer is not None
        drill = question_like and bool(re.search(r"\b(baku|ejaan|pleonasme|berlebih\w*|mubazir|penguat|kalimat efektif|penulisan yang (?:benar|tepat)|tulisan yang (?:benar|tepat))\b",
                                                 str(node.get("prompt", "")), re.I))
        for k, v in node.items():
            if k in SKIP_KEYS:
                continue
            if k == "audio_text" and (lang not in (None, "id")):
                continue
            if k == "answer" and node.get("type") == "order":
                continue  # setiap bagian sudah diperiksa pada 'options'; jawaban memakai pemisah koma tanpa spasi
            if k == "options" and isinstance(v, list):
                ans_parts = set(answer.split("|")) if answer else set()
                others = " ".join(str(node.get(x, "")) for x in ("prompt", "hint", "explanation", "audio_text"))
                for opt in v:
                    if not isinstance(opt, str):
                        continue
                    distractor = (question_like and opt != answer and opt not in ans_parts
                                  and opt not in others) or drill
                    yield nid, k, opt, distractor
                continue
            if drill and isinstance(v, str) and (k in ("explanation", "hint", "audio_text") or "=" in v):
                yield nid, k, v, True  # soal kata baku: contoh non-baku sebagai salah
                continue
            yield from iter_strings(v, k, nid, ctx, subject)
    elif isinstance(node, list):
        for v in node:
            yield from iter_strings(v, key, item_id, ctx, subject)
    elif isinstance(node, str):
        if key in TEXT_KEYS:
            yield item_id, key, node, False


def scan_content(findings_err: dict, findings_warn: dict) -> int:
    n = 0
    for path in sorted(CONTENT_DIR.rglob("*.json")):
        rel = path.relative_to(ROOT).as_posix()
        subject = path.relative_to(CONTENT_DIR).parts[0]
        try:
            data = json.loads(path.read_text(encoding="utf-8"))
        except Exception as exc:  # noqa: BLE001
            findings_err.setdefault(rel, []).append(("-", "JSON", "", f"Gagal membaca: {exc}"))
            continue
        n += 1
        for item_id, key, text, distractor in iter_strings(data, "", path.stem, None, subject):
            if subject == "binggris" and key == "audio_text":
                continue
            distractor = distractor or item_id in TEACHES_NONBAKU_ITEMS
            for sev, category, snippet, advice in check_content_string(text, key, distractor, subject):
                shown = text if len(text) <= 80 else text[:77] + "..."
                row = (item_id, f"{key}", f"[{category}] '{snippet}' in \"{shown}\" -> {advice}", category)
                (findings_err if sev == "ERR" else findings_warn).setdefault(rel, []).append(row)
    return n


def print_content(label: str, groups: dict) -> int:
    total = sum(len(v) for v in groups.values())
    if not total:
        return 0
    print(f"\n== {label}: {total} ==")
    for rel, rows in groups.items():
        print(f"\n{rel} ({len(rows)})")
        for item_id, key, msg, *_ in rows:
            print(f"  - {item_id}.{key}: {msg}")
    return total


def main() -> int:
    content_only = "--content-only" in sys.argv
    findings: list[str] = []
    files_scanned = 0

    if not content_only:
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

    errs: dict = {}
    warns: dict = {}
    content_files = scan_content(errs, warns)

    code = 0
    if findings:
        print(f"Ditemukan {len(findings)} temuan bahasa di {files_scanned} berkas (Kotlin/XML/manifest):\n")
        for item in findings:
            print(f"  - {item}")
        code = 1
    elif not content_only:
        print(f"Kotlin/XML: lolos, 0 temuan di {files_scanned} berkas.")

    n_err = print_content("KONTEN: KESALAHAN", errs)
    n_warn = print_content("KONTEN: PERLU DITINJAU (peringatan)", warns)
    if n_err:
        code = 1
    cats: dict = {}
    for groups in (errs, warns):
        for rows in groups.values():
            for r in rows:
                cats[r[3]] = cats.get(r[3], 0) + 1
    print(f"\nRingkasan: {content_files} berkas konten, {n_err} kesalahan, {n_warn} peringatan, "
          f"{len(findings)} temuan Kotlin/XML.")
    if cats:
        print("Per kategori: " + ", ".join(f"{k}={v}" for k, v in sorted(cats.items(), key=lambda x: -x[1])))
    return code


if __name__ == "__main__":
    sys.exit(main())
