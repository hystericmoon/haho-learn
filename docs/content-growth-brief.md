# Content growth brief (Matematika + B. Indonesia), 2026-12-10

Shared rules for every helper. Read docs/curriculum-spec.md and CLAUDE.md first.

## Never touch
- Existing topic ids, element ids, item ids (child progress is keyed on them). You may rename an element's display `name`.
- Kotlin files (only the app helper edits Kotlin). Other subjects' content. Other helpers' fase files.

## Topic rules
- New topics get the next free number in their element, e.g. `mat-A-bil-04`, file `items/<topic_id>.json`.
- Every new topic must be backed by the official CP text (`cp_text` of its element, BSKAP 046/H/KR/2025). If a candidate topic is not in the CP for that phase, drop it and say so in your report.
- `order` in each fase file: sort topics by kelas, then by the SIBI textbook chapter order.
- One skill per topic is fine; `desc` in plain Indonesian.

## Drill item banks (bundled JSON, used when the app has no runtime generator)
- 40 items per math topic, 30 per Bahasa drill topic. Difficulty mix about 40% level 1, 40% level 2, 20% level 3.
- The app now plays 10 items per session from the bank, spread by difficulty.
- Types: mcq (4 options), input (math numbers only: digits, "/", a space for mixed numbers, decimal comma; never words, because the keypad has no letters), order (answer = options joined by ","), match (options "a=b", answer "a=b|c=d" in the same order as options).
- Every item: id `<topic_id>-q<n>`, skill_id, cp_ref `046/H/KR/2025:<element_id>`, prompt, audio_text, options, answer, hint, explanation, difficulty.
- Wrong options must be plausible mistakes a child really makes (borrowing slip, place value, wrong operation, look-alike word, wrong affix). Never joke options.
- No two items in a topic may have the same prompt.
- Fase A (kelas 1–2): audio_text must say the whole question AND read the options aloud ("Pilih: a, b, c, atau d"), so a child who cannot read can answer. audio_text must match the prompt text, not differ from it.
- Indonesian: correct EYD V spelling, child-friendly, Indonesian names and settings from many regions, no brands, no violence, no religion-specific assumptions in math/Bahasa.
- No living being has eyes or facial features in any art; text may mention people normally.

## Math check field (required on every new math item)
Add `"check": {"expr": "<python expression>", "fmt": "<format>"}` so `scripts/verify_math_curriculum.py` recomputes the answer independently.
- expr may use: integer literals, `F(a,b)` (Fraction), `D("2.5")` (Decimal), + - * / // % **, parentheses, and functions `fpb(a,b)`, `kpk(a,b)`, `sorted_asc(list)`, `sorted_desc(list)`, `round_to(x, n)` (round to nearest n, half up), `max`, `min`, `sum`, `len`, list literals.
- fmt: `int` (Indonesian thousands dot: 12.500), `frac` (simplest "a/b", mixed as "1 1/2"), `dec` (Indonesian comma, no thousands dot, no trailing zeros: 2,5), `pct` (expr = the percent number, `25` gives "25%"), `rp` ("Rp12.500"), `time` ("07.30"; expr = minutes since midnight such as `7*60+30`, or a "HH.MM" string literal), `list` (comma-joined, for order items), `unit:<u>` (int + space + unit, e.g. "12 cm"), `text` (expr is a string literal; use only for non-numeric answers like shape names — keep these under 30% of a topic).
- The formatted result must equal `answer` exactly.

## Bahasa reading and listening lessons
- Reading lesson file shape = existing `bindonesia/items/ind-A-baca-01.json` (title, scene, paragraphs, audio_text, vocabulary, questions).
- scene is one of: classroom, yard, market, library, ricefield, beach.
- Listening lesson: same shape plus `"listen_only": true`; the app hides the text and plays audio_text; questions must be answerable from listening only.
- Length: kelas 1: 40–70 words; kelas 2: 70–110; kelas 3: 110–160; kelas 4: 150–220; kelas 5: 200–280; kelas 6: 250–350. 6 questions each: literal, vocabulary, sequence, inference, main idea (kelas 3+), and one opinion/value question with a clearly best answer.
- All stories original. Do not copy SIBI, AKM or any book text.

## Report back (under 200 words)
Topics added (id, kelas, title), item counts, topics dropped and why, script results, anything you were unsure about.
