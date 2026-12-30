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
- The Haho boy: always draw him with `HahoKid` (or `HahoKidShip`), never a new picture. Choices live in `HahoKidLook.kt`, his 3D pieces are put together in `HahoKidFigure.kt` (made with `docs/hari-ini/`; `HahoKidTest` checks no piece is missing). No eyes, nose, mouth, glasses, brows or fingers. On the home sea he stands in the ship, never on the water.
- One looping animation per screen at most; no blur, no large shadows or gradients (old GPU).

## Accessibility floor
- Text contrast WCAG AA: `InkPurple` (15:1) and `InkPurpleMuted` (7.3:1) are fine on cream. `InkPurpleSubtle` is 3.6:1: only for decorative elements or text ≥ 18sp bold, never body text.
- Touch targets ≥ `HahoTokens.TouchTargetMin` (48dp); primary kid actions should be larger (≥ 64dp), because small hands miss.
- Every icon-only button gets a `contentDescription` in Bahasa Indonesia; decorative images get `null`.
- Never rely on colour alone for correct/wrong: pair it with an icon, text or sound.
- Fase A screens must work by audio alone (no reading required).

## Product Craft & Kid Engagement (Hard Rule)
- **No afterthought features:** Every screen, card, and button must have an obvious purpose that a 6–12 year old immediately understands and wants to tap. Never ship placeholder shapes, generic icon-only "stickers", unlabeled buttons, or dry parent-worksheet text walls in kid-facing rooms.
- **Visual-first delight:** Use real bundled paper-craft illustrations/stickers (100% inanimate, zero eyes/faces, Salaf-aligned) and clear interactive feedback (goals, checkable missions, tactile rewards) rather than programmer-art circles or bare text boxes.
- **Harmonious palette:** Anchor screens on `CanvasCream` + `SurfaceWhite` + `InkNavy`/`InkBlack` + `SunnyYellow`, keeping competing accent colors calm and cohesive. Avoid clashing active tab colors or `weight(1f, fill = false)` inside `horizontalScroll`.
- **Always visually verify on phone + tablet:** Render and inspect actual Robolectric PNG screenshots (especially narrow 390dp phone layouts) after UI changes to catch crushed headers, off-screen canvases, clipped buttons, or awkward spacing before finishing.

## Done check
- Compare against the design artifact (CLAUDE.md → Design) and `refs/` on both phone and landscape tablet sizes before calling UI done.
- Run `python3 scripts/periksa_bahasa.py` after changing copy.
