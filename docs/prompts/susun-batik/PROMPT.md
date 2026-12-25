# Susun Batik: prompt for Google AI Studio (native Android)

How to use:
1. Make the images first with `IMAGES.md`. The graphics depend on them.
2. In AI Studio, start a **new** Android app. Do not open Haho Learn there.
3. Attach the reference pictures, the fonts and your images if AI Studio lets you. Paste everything below the line.
4. When it plays well, download the ZIP and give it to Claude Code to merge into Haho Learn.

---

Build **Susun Batik**, a native Android block puzzle for Indonesian children aged 6 to 12. Kotlin and Jetpack Compose only. It will be merged into an existing app called Haho Learn, so follow the structure section exactly.

The feeling to aim for: moving small, heavy, handmade clay tiles on a wooden batik workbench. Every pick-up, drop and finished line must feel good. Graphics quality is the top priority after a smooth frame rate.

## The game
- The child drags batik blocks onto a square board. A full row or column clears, and its tiles fly into a cloth strip at the edge. **Ten lines finish one cloth and the round ends.** A round has about 25 moves.
- Board: 8 × 8 when the smallest screen width is 600dp or more, 7 × 7 below that, so cells stay at least 48dp on a 360dp phone (12dp side margins at most).
- The tray holds three blocks. Deal three new ones when all are used. No rotation.
- Shapes: 1, 2 and 3 in a line (both directions), 4 in a line (both directions), 2×2, four 3-cell corners, T, L, 2×3. Mostly 2 to 4 cells. A new deal always has at least one block that fits.
- **Nobody loses.** If no block fits, swap the tray for blocks of 1 or 2 cells, with at least one that fits. No game over, timer, lives, coins, ads, shop, ranking or streak.
- Rows and columns completed by the same drop clear together, and each counts as one line.
- Start each round with 6 to 10 tiles already placed, so the first line comes within about three moves.
- There are 30 cloths: 6 motifs × 5 colour sets. Each finished cloth joins the collection. Later cloths start with trickier layouts, never with less time.
- Motifs: Kawung, Parang, Truntum, Mega Mendung, Ceplok, Tambal. Use geometry, clouds and plants only.
- Each round uses four motifs. Tell tiles apart by **motif first, colour second**, so colour-blind children can play.

## Screens
1. **Play.** Landscape: board on the left, tray in a column on the right, cloth strip below the board. Portrait: cloth strip, board, then tray in a row. Top bar: a round back button and the cloth name. Nothing else.
2. **Cloth finished.** The new cloth unrolls down a bamboo rack, large, with its name and region. Buttons: "Lihat Koleksi" and "Selesai". Never start another round automatically.
3. **Collection.** Finished cloths hang on bamboo racks. Unfinished ones are plain cream cloth with a faint pencil outline of the motif. Tap one to see it large.

First play: no text tutorial. A soft white fingertip dot drags the first block to its place, then waits. It repeats only after 6 idle seconds.

## Art direction
Handmade clay and paper, like the attached Haho Learn pictures: soft daylight from the top left, rounded edges, warm and calm. Never flat grey boxes, neon, casino sparkle, stock icons, emoji or default Material styling.

**Use my attached images** under the exact file names below. If one is missing, build the code-drawn version described here and list the missing file for me. Never use an empty or grey placeholder.
- `batik_bg_land.webp`, `batik_bg_port.webp`: workbench backgrounds.
- `batik_tile_kawung`, `_parang`, `_truntum`, `_megamendung`, `_ceplok`, `_tambal` (`.webp`): full-bleed tile faces.
- `batik_cloth_` + the same six names (`.webp`): full-bleed cloth patterns.

**Tile recipe.** Compose each tile once into an `ImageBitmap` at the exact cell size, then only draw that bitmap:
1. Contact shadow: navy `#2D2A4A` at 18%, offset 2dp down, no blur.
2. Clay lip: the tile's darker tone, 4dp deep, showing below the face.
3. Face: the tile image clipped to a rounded square with a corner radius of 22% of the cell. Code-drawn version: base colour plus a cream `#FFE9B8` motif drawn with precise paths, slightly uneven like wax lines.
4. A 1.5dp light rim on the top and left edges, a soft gloss band in the top quarter at 14% white, and a slightly darker inner edge at the bottom.

Tile colours: soga brown `#8A4F26`, indigo `#2B4A7F`, mengkudu red `#A83A32`, leaf green `#2C6B57`, turmeric `#B9770E`, plum `#6B3F69`.

**Board.** Carved teak frame `#B97A4A` with a darker lip `#8D5A34`. Empty cells are shallow pressed wells in cream `#FFF1D8`, with a thin dark line at the top inside edge and a light one at the bottom. They must look pressed in, while tiles look raised.

**Cloth strip.** Ten cloth sections with a stitched edge. Each cleared line prints one more section of the real motif.

**UI.** Cream surfaces `#FFF8F0`, text `#2D2A4A`, main button `#FFD54F` with lip `#E0AD24` and dark text. Buttons are pills with a 4dp clay lip that press down. Headings use Sour Gummy, all other text Quicksand. Bundle both font files.

**Hard rule:** no people, animals, faces, eyes or mouths anywhere, including icons and patterns.

## Motion and touch
- Pick up: the block grows from tray size to board size in 120 ms with a small spring, and its shadow moves further away. On touch it floats 72dp above the finger so the hand never hides it.
- While dragging: matching cells glow softly where the block will land. Rows or columns that would complete light up as well. Snap to the nearest valid place within 0.6 of a cell.
- Drop: it lands with a short squash (scale y 0.92, then a spring back) and a light haptic tick.
- Does not fit: it glides back to the tray in 180 ms. No red, no buzzer.
- Line cleared: tiles lift one after another, 25 ms apart, and fly in an arc into the next cloth section, which prints in. Total under 700 ms. The child can already pick up the next block meanwhile.
- Several lines at once: a slightly bigger lift and at most 24 paper confetti pieces, reused from a pool.
- Cloth finished: it unrolls in 900 ms with one gentle settle.
- No looping background animation. With system animations off, replace all movement with short fades.

## Performance: old tablets with 1 to 2 GB RAM and a weak GPU
- Target 60 FPS on Android 7. No blur, `RenderEffect`, `RuntimeShader`, Lottie, video, particle library or game engine.
- Draw the board in one `Canvas`. Cache tiles, wells, frame and background as bitmaps at display size, and rebuild them only when the size changes.
- Read drag position only in the draw or `graphicsLayer` phase. Dragging must not cause recomposition. No allocations per frame.
- Decode images at display size, off the main thread. Keep all art under 2 MB.

## Accessibility
- Second way to play: tap a block to select it, then tap a cell. Dragging is never required.
- Tray blocks have touch areas of at least 64dp, all other controls at least 48dp.
- TalkBack: each cell says its row, column and content; each block says its motif and size; cleared lines and finished cloths are announced.
- Keyboard: arrow keys move on the board, Enter places, Tab moves between tray and board, with a clear focus ring.
- Text contrast at least 4.5:1. The layout must survive a 1.3 font scale.

## Text (use exactly this Bahasa Indonesia; add no other visible text except the cloth names)
- Title: "Susun Batik"
- First hint: "Seret balok ke papan. Penuhi satu baris atau kolom."
- Block selected by tap: "Sekarang pilih kotak di papan."
- Does not fit: "Belum muat di situ. Coba kotak lain."
- One line: "Bagus! Kainmu bertambah."
- Several lines: "Hebat! {n} baris sekaligus."
- Smaller blocks: "Papannya penuh. Ini balok yang lebih kecil."
- Cloth finished: "Kain batikmu selesai!"
- Buttons: "Lihat Koleksi", "Selesai", "Main"
- Collection title: "Koleksi Kain". Unfinished cloth: "Belum dibuat"
- Back button label for TalkBack: "Kembali"
- Regions: Kawung, Parang, Truntum and Ceplok "Yogyakarta dan Surakarta"; Mega Mendung "Cirebon"; Tambal "Yogyakarta"

Write the TalkBack sentences in the same simple Bahasa Indonesia, and speak to the child as "kamu".

## Structure (needed for the merge)
- minSdk 24, single activity, single module. Compose BOM 2024.09.00 and Material 3. No newer Compose APIs, no experimental ones, no extra libraries.
- All game code goes in the package `com.example.games.susunbatik`. All resources start with `batik_`, except the two fonts.
- One entry point:

```kotlin
@Composable
fun SusunBatikGame(
    save: SusunBatikSave,               // finished cloth ids + the unfinished round
    onSave: (SusunBatikSave) -> Unit,   // after every move
    onRoundFinished: (clothId: String) -> Unit,
    onExit: () -> Unit,
    onSound: (SusunBatikSound) -> Unit, // PICK, PLACE, RETURN, LINE, CLOTH
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
)
```

- The game never stores data, plays sound, opens a network connection or asks for a permission. `MainActivity` is only a small demo: it holds the save in SharedPreferences and shows the game full screen.
- `SusunBatikSave` turns into a JSON string and back using `org.json` only.
- The rules live in `SusunBatikEngine`, pure Kotlin with a seeded random generator and no Android or Compose imports.
- No Firebase, Gemini API, login, analytics or ads.
- Rotating the device or leaving the app never loses the round.

## Work in this order
1. The engine with unit tests: placing, row and column clears together, a deal that always fits, smaller blocks when stuck, finishing at ten lines, save and restore. Add a test in which a simple bot finishes 500 random rounds on both board sizes without getting stuck.
2. The board, tiles and dragging. Make these feel excellent before anything else.
3. The cloth strip, finish screen and collection.
4. Accessibility and reduced motion.

Before you say it is done, run it in the emulator in portrait and landscape and check: tiles look raised and wells look pressed in; the motifs are easy to tell apart at 48dp; nothing is cut off or overlapping; dragging is smooth; no face or animal appears anywhere. Fix what fails, then tell me in short, plain words what works and what does not.
