# Bahasa Arab (barab): spec

Subject folder: `app/src/main/assets/content/barab/` (`fase_a.json`, `fase_b.json`, `fase_c.json`, `items/`). Check: `python3 scripts/verify_arabic.py`.

## Source
- Keputusan Direktur Jenderal Pendidikan Islam **Nomor 9941 Tahun 2025** (ditetapkan 28 November 2025), CP PAI dan Bahasa Arab pada Madrasah. Bahasa Arab MI/MTs/MA: Lampiran, bagian "Capaian Pembelajaran" (halaman 97-99 dalam berkas PDF).
- It replaces Kepdirjen 3302/2024, which replaced 3211/2022. We use the newest one.
- Cover letter says it came out 1 Desember 2025 (Nomor B-606/Dt.I.I/PP.00/12/2025). Full PDF (Google Drive link from Kemenag-related sites): https://drive.google.com/file/d/11-gvlQDj-wxvrl6Mew2QYbyYvxZB5l4F/view
- `source.cp` = `9941/2025`. Every `cp_ref` is `9941/2025:<element id>`.

## Elements (the 2025 CP has two, not four skills)
| Element | id | CP wording |
|---|---|---|
| Komponen Bahasa (bunyi, kosakata, pola kalimat) | `arb-<F>-komponen` | Fase A "mengenali", B and C "mengidentifikasi" bunyi/kosakata/pola kalimat on set themes |
| Keterampilan Bahasa | `arb-<F>-keterampilan` | "Menerapkan keterampilan berbahasa: menyimak, berbicara, membaca, memirsa, menulis, mempresentasikan" |

Themes from the CP: A = perkenalan, keluargaku, rumahku, madrasahku, hobiku, buah, warna, transportasi, pemandangan alam. B = sapaan, pelajaran, binatang, penyakit, olahraga, teman, taman, alamat, profesi, cita-cita, keluarga, cinta Indonesia. C = anggota tubuh, kebun binatang, ruang tamu/belajar, perpustakaan, kantin, jam, bahasa Arab, liburan, piknik.
`cp_text` is the Indonesian CP sentence plus the sample sentence patterns, rewritten in correct order (the PDF text extraction scrambles Arabic).
Dropped: huruf hijaiyah, harakat lessons and angka 1-10 are NOT in this CP, so no topic for them.

## Topics (30 drill items each; reading lessons have 6 questions)
- Fase A: `arb-A-kom-01` Salam dan Perkenalan (k1), `-02` Keluargaku (k1), `-03` Rumahku dan Madrasahku (k1), `-04` Hobi, Buah, dan Warna (k2), `-05` Alat Transportasi dan Alam (k2), `arb-A-ket-01` Dengar dan Baca Kalimat Sederhana (k2).
- Fase B: `arb-B-kom-01` Pelajaran dan Binatang (k3), `-02` Sakit dan Olahraga (k3), `-03` Alamat dan Pekerjaan (k4), `arb-B-ket-01` Teman, Keluarga, dan Taman (k4).
- Fase C: `arb-C-kom-01` Anggota Tubuh dan Kebun Binatang (k5), `-02` Jam dan Kegiatan Sehari-hari (k6), `arb-C-ket-01` Hiwar: Di Perpustakaan dan Kantin (k5, read), `arb-C-ket-02` Hiwar: Cerita Liburan (k6, read).

## Item rules
- Types: mcq (4 options), match, order. No `input` items.
- Full harakat on every Arabic word. Prompts, hints, explanations in Indonesian; Arabic only for target words.
- Distractors: wrong harakat, look-alike letters (ب ت ث, ح خ ج, د ذ, ر ز, س ش, ص ض, ع غ, ف ق), wrong gender (هٰذَا/هٰذِهِ, ذٰلِكَ/تِلْكَ, هُوَ/هِيَ), neighbouring words.
- No religious rulings or verses; everyday language only.

## New fields (all optional for the old loader; the app must read them)
- `audio_lang`: always `"ar"` in this subject.
- `audio_text`: the whole question, Indonesian with Arabic inline, and for mcq it reads the options ("Pilih: a, b, atau c").
- `audio_ar`: only the Arabic runs of `audio_text`, in order, joined by ` ، `. The app may speak `audio_text` by switching voice at each Arabic-script run, or speak only `audio_ar` with an Arabic voice.
- `latin`: simple transliteration of the Arabic target (for parents and as fallback).
- Reading lessons also carry `paragraphs_latin` and `paragraphs_id` (line-by-line transliteration and Indonesian translation) for parents; `vocabulary[].word` is Arabic.

## What the app must do
1. Speak Arabic with an Arabic TTS voice (locale `ar`). Use Gemini voice when on; otherwise the device voice.
2. If the device has no Arabic voice and Gemini is off: show the `latin` text under the Arabic and a kid-safe note such as "Suara Arab belum ada di tablet ini. Baca tulisan di bawah ya."
3. Render Arabic strings right-to-left (`TextDirection.Rtl`/bidi isolate for Arabic runs inside Indonesian sentences). In `match` items, the Arabic side is the left-hand part of "ar=indo": keep both columns readable.
4. Use a font that shows harakat clearly at large size (e.g. Noto Naskh Arabic or Amiri, bundled; at least 28 sp for Kelas 1-2). Add line height so harakat are not clipped. Never letter-space Arabic.
5. `order` options are Arabic words; the answer is the words joined with "," in reading order (right-to-left display of the built phrase).
6. Verify the old `verify_content.py` loader accepts the extra fields (it did on 2026-12-10: 8 subjects, 0 warnings).

## Open
- Parent/teacher review of the Arabic (harakat, gender agreement) is advised before release: mark topics with a review flag if the app supports it.
- Arabic words are written by AI and not yet checked by a native speaker.

## Transliteration scheme (`latin`, `paragraphs_latin`)
One Indonesian-friendly scheme in all files. Long vowels doubled: aa, ii, uu. ء and ع both written `'` (ء: `'`, ع: `'` too, e.g. ma'as, 'ainun). Letters: ث ts, ج j, ح h, خ kh, ذ dz, ش sy, ص sh, ض dh, ط th, ظ zh, غ gh, ق q, ي/و as y/w in diphthongs (ai, aw). Tanwin: -un, -in, -an. Shadda doubles the letter (jaddii, qitthatun). Article: `al-` before moon letters, assimilated before sun letters with hyphen (ar-rasmu, as-sibaahatu); inside a phrase the article joins the previous word (shabaahul khairi, kuratul qadami). Case endings of the last word are written in `latin` (khairi, qadami, 'arabiyyatu). A hyphen may separate two consonants that would read as one letter (math-bakhun). Reading lessons (`paragraphs_latin`) may drop the final vowel at the end of a sentence (waqaf).

## Generators
`scripts/gen_arabic/` made the first draft. The JSON was then fixed by hand in review (108 distractors, 143 prompts, 26 transliterations). Do not rerun the generators over the JSON: edit the JSON directly.

## Before release
A native-speaker Arabic teacher must check: MI vocabulary choices (حَافِلَةٌ، مَوْزَةٌ، الْمَقْصِفُ), the two hiwar dialogues, and the wrong-harakat distractors.
