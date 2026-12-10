# Curriculum spec (Claude owns this end to end)

## Sources, in priority order
1. CP: Keputusan Kepala BSKAP 046/H/KR/2025 (all subjects) + BKPDM 020/2026 (Pendidikan Agama & Budi Pekerti only). Official PDFs from kurikulum.kemdikbud.go.id / Rumah Pendidikan.
2. Buku Teks Kurikulum Merdeka (SIBI, buku.kemdikbud.go.id): chapter order = default topic sequence (ATP proxy), plus vocabulary and difficulty level.
3. Later, if available: the child's school ATP / prota-promes, to re-order topics to match class pace.
Never invent a learning objective without a source reference.

## Structure
SD phases: A = kelas 1–2, B = 3–4, C = 5–6.
`app/src/main/assets/content/<subject>/<fase>.json` (items in `items/<topic>.json` next to it):
```json
{
  "subject": "matematika",
  "fase": "B",
  "source": {"cp": "046/H/KR/2025", "book": "Matematika Kelas III (SIBI, 2021)"},
  "elements": [{
    "id": "mat-B-bilangan",
    "name": "Bilangan",
    "cp_text": "<official CP sentence(s)>",
    "topics": [{
      "id": "mat-B-bil-03",
      "title": "Pengurangan bersusun",
      "kelas": 3,
      "order": 3,
      "skills": [{"id": "...", "desc": "...", "activity_type": "drill|scenario|create|reflect|read"}],
      "items_file": "items/mat-B-bil-03.json"
    }]
  }]
}
```
Items: `{id, skill_id, cp_ref, type: mcq|input|order|match, prompt, audio_text, options, answer, hint, explanation, difficulty 1-3}`.

## Order of work
1. Matematika A–C, B. Indonesia A–C (highest leverage, most drillable).
2. Pancasila (facts as drill, values as scenario: no scored right/wrong), IPAS (B–C).
3. Seni (CP has Musik/Rupa/Tari/Teater; default Seni Rupa → create+reflect prompts), B. Inggris.
4. Pendidikan Agama Islam & Budi Pekerti: official CP only, content flagged `needs_parent_review: true` before it ships.

## Quality gates
- Math: every item's answer recomputed by a script; distractors must be plausible errors (borrowing slip, place value), not random.
- Language/reading: second-pass review by a separate agent against the CP and grade level.
- Age fit: Fase A items must work with audio only (no reading required).
- Content rules: no depictions of living beings with eyes in any item art; scenario stories use the faceless character cast from assets.md.
