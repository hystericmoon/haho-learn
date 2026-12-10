---
paths:
  - "app/src/main/java/**/ui/**/*.kt"
  - "app/src/main/res/**"
---

# UI rules (Ransel Stiker)

- Tokens live in `ui/theme/` (`Color.kt`, `Type.kt`, `Theme.kt` → `HahoTokens`). Use them; do not add raw hex or dp values in screens.
- Look: thick `InkPurple` outlines, pastel fills, hard offset shadow via `Modifier.ranselStickerSurface`, Fredoka for headings, Nunito for body text.
- Reuse components in `ui/components/HahoComponents.kt` before writing a new one.
- Faceless rule applies to anything drawn in code too (`KomoMascot`, scene banners): no eyes, mouths or noses.
- One looping animation per screen at most; no blur, no large shadows or gradients (old GPU).

## Accessibility floor
- Text contrast WCAG AA: `InkPurple` (15:1) and `InkPurpleMuted` (7.3:1) are fine on cream. `InkPurpleSubtle` is 3.6:1: only for decorative elements or text ≥ 18sp bold, never body text.
- Touch targets ≥ `HahoTokens.TouchTargetMin` (48dp); primary kid actions should be larger (≥ 64dp), because small hands miss.
- Every icon-only button gets a `contentDescription` in Bahasa Indonesia; decorative images get `null`.
- Never rely on colour alone for correct/wrong: pair it with an icon, text or sound.
- Fase A screens must work by audio alone (no reading required).

## Done check
- Compare against the design artifact (CLAUDE.md → Design) and `refs/` on a landscape tablet size before calling UI done.
- Run `python3 scripts/periksa_bahasa.py` after changing copy.
