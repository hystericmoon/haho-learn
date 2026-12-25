# Susun Batik: image prompts (Nano Banana / Gemini image)

Make these before the game prompt. Attach `refs/1-home.png` every time, and after the first good tile attach that tile too, so everything looks like one set.
Export the largest size. Reject any image with a face, eyes, an animal, a person, text or a watermark, and make it again. Convert to WebP at the size shown.

## Style (paste first, every time)
> Handmade clay and paper craft, photographed as a real miniature. Soft daylight from the top left, matte clay with gentle fingerprints and rounded edges, warm natural colours, calm and tidy. No people, no animals, no faces, no eyes, no text, no logo, no watermark.

## Backgrounds
1. `batik_bg_land.webp`, 1280 × 800, 16:10
> Straight top-down view of a batik maker's wooden workbench in warm light teak. The middle 75% is empty, clean, low-contrast wood, because game pieces go there. Only at the far edges: a small copper canting tool, a little clay bowl of wax, a rolled batik cloth, two frangipani flowers. Nothing crosses the empty middle.
2. `batik_bg_port.webp`, 800 × 1280, 10:16: the same prompt with "vertical image, props only in the top 8% and bottom 8%".

## Tile faces (six images, 256 × 256, 1:1)
> Straight top-down close-up of one square clay tile face that fills the whole image edge to edge. No border, no background, no shadow around it. One single bold batik motif, centred and filling 80% of the tile, raised in cream clay (#FFE9B8) on a flat [COLOUR] clay base. Very simple, thick shapes, readable at 1 cm wide. Even light, no strong shadows. Motif: [MOTIF].

| File | COLOUR | MOTIF |
|---|---|---|
| `batik_tile_kawung.webp` | brown #8A4F26 | kawung: four rounded ovals arranged like a four-petal cross |
| `batik_tile_parang.webp` | indigo #2B4A7F | parang: two thick diagonal S-shaped waves |
| `batik_tile_truntum.webp` | red #A83A32 | truntum: one eight-pointed star flower |
| `batik_tile_megamendung.webp` | plum #6B3F69 | mega mendung: one layered curling cloud |
| `batik_tile_ceplok.webp` | green #2C6B57 | ceplok: a diamond with a smaller diamond inside |
| `batik_tile_tambal.webp` | turmeric #B9770E | tambal: a square split into four triangles with different simple stripes |

## Cloths (six images, 1024 × 640)
> Flat top-down view of real hand-drawn batik cloth that fills the whole image edge to edge. No folds, no border, no background. An even, repeating [MOTIF] pattern with fine wax lines and tiny natural irregularities, cream and [COLOUR], soft cotton texture.

Files: `batik_cloth_kawung`, `_parang`, `_truntum`, `_megamendung`, `_ceplok`, `_tambal` (`.webp`). Use the same motif and colour as the tile.

## Quick check
Put the six tiles side by side at about 1 cm wide in black and white. If two look alike, make the simpler one again with a bolder shape.
