# Indonesian language standard (all kid- and parent-facing text)

Applies to: every Indonesian string in `app/src/main/assets/content/**` (prompts, options, hints, explanations, audio_text, stories, glosses) and the app UI copy. References: EYD V (Pedoman Umum Ejaan Bahasa Indonesia, edisi V, 2022), KBBI VI (kbbi.kemendikdasmen.go.id), Tata Bahasa Baku Bahasa Indonesia. Tone: "baku tak mesti kaku": standard, but warm and natural for children.

## 1. Spelling (EYD V, KBBI VI)
- Baku forms only: praktik, risiko, sistem, apotek, nasihat, izin, jadwal, napas, silakan, mengubah, kualitas, aktivitas, analisis, objek, subjek, karier, cokelat, ijazah, Jumat, November, hakikat, kreatif, sekadar, antre, imbau, utang, saksama, ubah. (Non-baku forms may appear only as deliberate wrong options in kata baku items.)
- Kata depan di/ke/dari written apart (di rumah, ke sekolah); awalan di- joined (dimakan, ditulis). "di mana", "ke mana" apart.
- Kata ulang with hyphen (anak-anak, kupu-kupu). Never "2" for repetition.
- Partikel: "pun" apart (apa pun, siapa pun) except fixed forms (walaupun, meskipun, adapun, bagaimanapun, kalaupun, sekalipun = "even though"). "-lah", "-kah", "-tah" joined.
- Kapital: start of sentence, names of people/places/days/months, "Tuhan", titles before names (Ibu Guru Ratna; but "ibu guru" alone in lowercase is fine when not a form of address). Address terms used as greetings are capitalized ("Terima kasih, Bu.").
- Gabungan kata: "terima kasih", "tanggung jawab", "kerja sama", "orang tua" apart; joined only with both affixes (bertanggung jawab, bekerja sama, pertanggungjawaban).
- Unsur serapan per KBBI (e.g. "kualitas", "frekuensi").

## 2. Numbers, units, money, time
- Thousands with dot, decimals with comma: 12.500; 2,5.
- Money: Rp12.500 (no space, no ",00").
- Units: number, space, unit symbol lowercase: 12 cm, 3 kg, 250 ml, 45°; area/volume cm², cm³.
- Time: 07.30 (dot), "pukul 07.30". Duration in words: "2 jam 15 menit".
- A sentence never starts with a digit: write it as a word or reorder.
- Fractions in text: 1/2, mixed 1 1/2; in audio_text spell out ("satu per dua", "satu satu per dua" → better "satu dan satu per dua").
- Ordinals: ke-3 / ketiga; "kelas 3" is fine.

## 3. Punctuation
- One space after punctuation; none before it. Ellipsis "...". Blank in a sentence: "..." (spoken "titik-titik").
- Question sentences end with "?"; commands to children end with "." or "!" (sparingly).
- Quotation marks "..." for words being discussed. Comma before "tetapi", "sedangkan", "melainkan"; no comma before "dan" in a simple list of two; comma after an introductory clause starting with "Jika", "Karena", "Setelah", "Ketika".
- Direct speech: "Terima kasih," kata Dimas.

## 4. Natural Indonesian, not translationese
Reject and rewrite:
- "di mana / yang mana" as a relative pronoun ("rumah di mana dia tinggal" → "rumah tempat dia tinggal"; "yang mana" → "yang").
- English word order or calques: "Berapa banyak apel yang kamu punya?" is fine, but avoid "Apa yang adalah…", "Ini adalah sebuah…" (drop "sebuah/seorang" unless needed), "membuat sebuah keputusan", "mengambil tempat" (= take place → "berlangsung"), "di dalam rangka", "bermain sebuah peran", "pada saat yang sama" overuse, "dimana" (always wrong).
- Overuse of "adalah", "merupakan", passive "oleh" chains, "daripada" for comparison only ("lebih besar daripada"), not for "of/than" calques like "salah satu daripada".
- Double markers: "sangat … sekali", "para … -murid-murid", "agar supaya", "demi untuk", "adalah merupakan", "mulai sejak".
- "Kamu" consistently for the child (not "Anda" in kid text; "Anda"/"Ayah Bunda" in parent text as the app already does — keep each screen consistent).
- Spoken audio_text must sound like natural spoken Indonesian (read it aloud in your head): no symbols ("=", "/", "→"), numbers in a natural spoken form.
- Explanations: short, active, one idea per sentence.

## 5. Child-appropriate content
- Kelas 1–2: short sentences (≤ 10 words), common words. Kelas 3–4: ≤ 15 words. Kelas 5–6: ≤ 20 words.
- Indonesian names and places from many regions; no brands; nothing scary; no stereotypes.

## 6. How to review
For every string: (1) is it correct by EYD V/KBBI? (2) would a good Indonesian primary teacher write it this way? (3) is it clear to a child of that grade? If any answer is no, rewrite. Do not change meaning, answer keys, ids, or difficulty while fixing language, except to fix a real error.
