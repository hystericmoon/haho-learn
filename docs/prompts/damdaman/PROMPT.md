# Dam-daman: prompt for Google AI Studio (native Android)

How to use: in AI Studio, open Haho Learn updated from GitHub `main`, and ask it to follow this file. Nothing needs to be attached. Build it after the game before it is finished and on `main`, never at the same time as another game.

---

Build **Dam-daman**, the traditional Indonesian strategy board game (also known as *Damdas 16 Batu* or *Catur Jawa*), for children aged 6 to 12. Kotlin and Jetpack Compose only. It is a new screen inside the existing Haho Learn app, which is the project you have open. It is not a separate app. Read `AGENTS.md`, `CLAUDE.md`, and `.claude/rules/ui.md` first, and follow the structure section exactly.

**The idea: glide and hop smooth clay discs along carved teak lines.** On a traditional wooden board with straight, diagonal, and triangular *gunungan* wing lines, two players slide river pebbles and rounded terracotta tiles from intersection to intersection, jumping over rival pieces to capture them — including exciting multi-jump combos!

The feeling to aim for: a quiet afternoon on a woven pandan mat, warm teak wood grooves, cool river stones clicking onto intersections with a soft "tok", and encouraging highlights so even a 6-year-old immediately sees where a piece can glide or jump. Graphics quality is the top priority after a smooth 60 FPS frame rate.

**Susun Batik, Congklak, Engklek, and Layangan are your examples.** They are already in the app in `com.example.games.susunbatik`, `com.example.games.congklak`, `com.example.games.engklek`, and `com.example.games.layangan`. Match their quality, colours, buttons, back button, title pill, and code structure. Read them, but do not import from them or change them.

## Traditional Indonesian Dam-daman facts & sources
- **Dam-daman** (also called **Damdas 16 Batu** in Betawi/Jakarta or **Catur Jawa** in Central and East Java) is a classic two-player traditional Indonesian abstract strategy board game related to the ancient *Alquerque* family and South/Southeast Asian *Sixteen Soldiers* (*Sholo Guti*).
- **Authentic board geometry (37 intersections):** A central **5 × 5 grid** (25 intersections) with orthogonal lines and alternating **45° diagonal lines** (at every intersection where `row + col` is even), plus **two triangular wings (*gunungan* / *segitiga*)** attached to opposite sides of the central grid (6 intersections each: a mid-row crossbar of 3 points and a far base of 3 points fanning straight out from the edge center). Total: `25 + 6 + 6 = 37` intersections.
- **Pieces (16 per player):** Each player starts with **16 identical pieces** (32 total) — traditionally pebbles (*kerikil*), broken roof-tile rounds (*genteng*), seeds (*biji asam*), or bottle caps — filling their triangular wing (6 points) plus the two nearest rows of the 5 × 5 grid (10 points). Only the 5 intersections of the center row start empty.
- **Movement & capture:** Pieces move **one step** along any connected line to an adjacent empty intersection (forward, sideways, backward, or diagonal where lines exist). A piece captures an opponent's piece by **jumping straight over it** along a collinear connected line into an empty intersection directly behind it. Multiple consecutive jumps (**lompatan beruntun**) may be chained in the same turn.
- **Gentle child-friendly adaptation:** Traditional village rules sometimes allow a "DAM!" penalty if a player misses a capture. For ages 6–12, captures are **optional and softly highlighted** (no harsh penalty, no red warnings, no timer). Winning happens when all opponent pieces are captured, the opponent has no legal moves, or gently by highest piece count after a quiet 40 half-moves without a capture (preventing endless loops).
- **Sources:**
  - *Dam-daman / Catur Jawa* traditional rules & 16-piece *gunungan* board (Wikibooks Indonesia): https://id.wikibooks.org/wiki/Permainan_Tradisional/Dam-daman
  - *Damdas 16 Batu* Betawi heritage & rules (Traditional Games Returns / TGR Campaign): https://tgrcampaign.com
  - *Dam-daman* cultural overview & materials (Kumparan / Inibaru): https://kumparan.com / https://inibaru.id
  - *Alquerque* & 37-point *Sixteen Soldiers* (*Sholo Guti*) graph lineage (Wikipedia): https://en.wikipedia.org/wiki/Sixteen_soldiers

## Two board sizes (`Pilih papan`)
- **Klasik (default):** Traditional 37-point board (`5 × 5` grid + 2 triangular *gunungan* wings), **16 bidak** each (32 total).
- **Papan Kecil:** Compact 25-point `5 × 5` Alquerque board (no wings), **12 bidak** each (24 total, only the center point empty). Shorter games ideal for ages 6–7.

**Orientation:**
- **Portrait:** vertical board (`Pemain 1` / `Kamu` at the bottom, `Pemain 2` / `Haho` at the top).
- **Landscape:** board turns 90° so `Pemain 1` / `Kamu` starts on the **left** and `Pemain 2` / `Haho` starts on the **right**. The wide 9 × 5 aspect ratio fills tablets and 780 × 360dp phone landscape screens with large, tappable nodes (>= 48dp spacing). Never change the engine's node coordinates; only the canvas projection turns.

## Rules (pure Kotlin, deterministic)
1. **Your turn.** Tap one of your own pieces (or drag it directly onto a connected destination). Legal step targets show soft cream dots; jump/capture targets show larger warm-gold double rings.
2. **Step move.** Slide 1 step along any connected line to an empty adjacent intersection. The turn ends.
3. **Capture jump (`Makan!`).** Jump over an adjacent opponent piece along the **same straight collinear line** into an empty intersection directly behind it. The jumped piece pops gently into your captured tray (*tawanan*) with a soft "tok".
4. **Chain jump (`Lompat lagi!`).** If the piece that just landed can immediately jump another opponent piece (without jumping a piece already captured this turn), it stays selected and highlights the next jump(s). Tap the next glowing target to continue, or tap `"Selesai Giliran"` to stop early.
5. **Two ways to play (`Main dengan siapa?`)**:
   - **Lawan Haho** (default): child goes first. Show Haho using the existing faceless origami boat picture `clay_ic_boat`.
   - **Berdua:** two children on one tablet, `"Pemain 1"` and `"Pemain 2"`.
6. **Three levels for Haho (`Pilih tingkat`)**:
   - **Mudah** (default): picks randomly among legal moves, taking captures ~35% of the time when available.
   - **Sedang:** takes the longest capture chain whenever available; otherwise prefers safe moves ~70% of the time.
   - **Sulit:** deterministic 1-ply + opponent reply evaluation prioritizing multi-jumps, center control, and piece safety.
7. **Gentle end:** game ends when one side has 0 pieces, has no legal moves, or reaches 40 half-moves without a capture / 160 total half-moves (higher remaining piece count wins; equal is a draw).

No timer, lives, coins, ads, shop, ranking, or streak. Losing is gentle: no red, no sad sound, and every finished game unlocks the next piece set in `Koleksi Bidak`.

## Piece sets (`Koleksi Bidak`, 6 sets — distinct shapes/marks per side!)
1. **Batu & Genteng** (open from start): smooth blue-grey river pebble vs rounded terracotta roof-tile disc.
2. **Jati & Krem**: oiled teak wood disc vs warm cream clay disc.
3. **Saga & Daun**: plain red saga disc (no black spot!) vs pandan-green leaf-pressed disc.
4. **Kerang & Biru**: smooth cream cowrie-back dome (top back only, no opening!) vs coastal indigo disc.
5. **Kaca & Kuning**: calm green glass disc vs sunny yellow notched clay disc.
6. **Emas & Ungu**: matte golden leaf-pressed disc vs soft plum clay disc.

Every set gives Player 1 and Player 2 **both different colour AND different rim/emblem shape** (e.g., smooth circle with dot-free ring vs octagonal/bevelled disc or recessed square/diamond stamp) so colour-blind children always tell them apart easily.

## Screens
1. **Start.** Large carved board preview behind a cream card with big picture choices: `Main dengan siapa?`, `Pilih papan`, `Pilih tingkat` (only in Lawan Haho). Main button: `"Main"`. Small button: `"Koleksi Bidak"`. If a game is unfinished, skip directly to Play.
2. **Play.** Clean top bar (`Kembali` round button, turn pill with piece counts, and subtle `"Dam! x{n}"` / `"Selesai Giliran"` chip only during chain jumps). Side/top captured piece trays show remaining counts cleanly without clutter. Zero timer.
3. **Finished.** Both remaining piece counts side by side, one friendly sentence, newly unlocked piece set banner (if earned), buttons `"Lihat Koleksi"` and `"Selesai"`. Never auto-restart.
4. **Koleksi Bidak.** Six pairs shown cleanly; tap an unlocked set to equip it (`"Dipakai"` / `"Pakai"`). Locked sets show plain muted outlines and `"Belum terbuka"`.

First game: no text wall tutorial. A soft white fingertip dot pulses on a piece that can move (or jump), repeating only after 6 idle seconds and disappearing on the first touch.

## Controls & accessibility
- **Tap AND drag:** Tap a piece to select, then tap a highlighted node — OR drag a piece directly onto a valid target. Only the first finger interacts; extra fingers are ignored safely. Cancelling/releasing off-target returns the piece smoothly without wasting the turn.
- **Touch targets:** All nodes >= 48dp touch area on phone portrait, phone landscape, and tablet landscape; controls >= 48dp; main `"Main"` button >= 64dp.
- **TalkBack:** Each node exposes its Indonesian label (e.g., `"Titik baris 3 kolom 2, bidakmu"`, `"Titik kosong, bisa makan"`). Turn changes and captures announce one concise sentence.
- **Keyboard:** Arrow keys move focus across board intersections; Enter/Space selects or moves; Tab reaches buttons with a clear focus ring.
- **Reduced motion:** Replace sliding arcs and confetti with short calm fades; stop fingertip pulse.
- **Text contrast:** >= 4.5:1 on cream surfaces and buttons. Survives 1.3 font scale on 360dp portrait phone, 780×360dp landscape phone, and 1024×768dp tablet landscape.

## Art direction & images (`app/src/main/res/drawable-nodpi/dmd_*.webp`, total < 1.5 MB)
Handmade matte clay and carved-wood craft matching `Susun Batik`, `Congklak`, `Engklek`, and `Layangan`. Soft daylight from the top left, rounded edges, warm natural colours. **Zero** people, animals, faces, eyes, mouths, hands, feet, wood knots/swirls, or cowrie openings.

- `dmd_bg_land.webp` (1280 × 800): top-down woven pandan mat on warm wood terrace, quiet 84% center, tiny frangipani/pandan-leaf edge props only at outer corners.
- `dmd_bg_port.webp` (800 × 1280): portrait woven pandan mat, quiet 84% center, edge props only at top/bottom 6%.
- `dmd_wood.webp` (1024 × 512): seamless fine straight-grain oiled teak surface, **zero knots or swirls**.
- `dmd_piece_batu.webp` (192 × 192, transparent): smooth blue-grey river pebble disc, plain matte surface.
- `dmd_piece_genteng.webp` (192 × 192, transparent): rounded terracotta orange-brown roof-tile clay disc with gentle recessed diamond groove.
- `dmd_piece_kayu.webp` (192 × 192, transparent): smooth dark teak carved wood token, straight grain, no knots.
- `dmd_piece_krem.webp` (192 × 192, transparent): rounded cream matte clay disc with subtle square rim groove.
- `dmd_piece_saga.webp` (192 × 192, transparent): plain crimson clay disc, **no black spot**.
- `dmd_piece_daun.webp` (192 × 192, transparent): pandan-green clay disc with subtle pressed leaf-vein line.
- `dmd_piece_kerang.webp` (192 × 192, transparent): smooth rounded cream cowrie-shell **back** only, no underside opening.
- `dmd_piece_biru.webp` (192 × 192, transparent): coastal indigo rounded octagonal clay disc.
- `dmd_piece_kaca.webp` (192 × 192, transparent): calm translucent-look emerald matte glass disc.
- `dmd_piece_kuning.webp` (192 × 192, transparent): sunny yellow rounded-square clay disc.
- `dmd_piece_emas.webp` (192 × 192, transparent): matte golden clay disc with pressed leaf rib.
- `dmd_piece_ungu.webp` (192 × 192, transparent): soft plum-lavender clay disc with gentle bevel ring.
- `dmd_tile.webp` (512 × 512): Studio tile — miniature carved teak Dam-daman board with diagonal grooves and two small triangular wings, 3 blue-grey pebble discs vs 3 terracotta discs on a pale sage-cream clay plaque.

Inspect every image at full size before using it. Reject and regenerate if any living feature, eye, face, mouth, hand, foot, knot, or dark spot appears.

## Performance: 1–2 GB RAM Android 7 tablets
- Target 60 FPS on Android 7. Zero blur, `RenderEffect`, `RuntimeShader`, Lottie, video, or particle libraries.
- Zero per-frame recomposition: keep animation/drag clock state read **only** in the draw phase (`Canvas`). Stop `withFrameNanos` whenever idle.
- Pre-bake the carved board bitmap (wood grain + outer bevel + exact straight/diagonal/wing grooves + intersection dimples) once per size/variant/orientation, and pre-scale piece bitmaps once per `(size, pieceSet)`. Cap cached board bitmap dimensions at 1280px.
- Reused fixed pool for soft clay confetti (max 24 pieces) and tap dust puffs (max 10).
- Zero network, storage, audio playback, or permissions inside `com.example.games.damdaman`.

## Text (Bahasa Indonesia, child-friendly, EYD V compliant)
- Title: `"Dam-daman"`
- Start: `"Main dengan siapa?"`, `"Lawan Haho"`, `"Berdua"`
- Board: `"Pilih papan"`, `"Klasik"`, `"Papan Kecil"`
- Level: `"Pilih tingkat"`, `"Mudah"`, `"Sedang"`, `"Sulit"`
- First hint: `"Ketuk bidakmu, lalu ketuk titik kosong."`
- Turns: `"Giliranmu"`, `"Giliran Haho"`, `"Giliran Pemain 1"`, `"Giliran Pemain 2"`
- Capture / chain: `"Makan!"`, `"Dam! Lompat lagi."`, `"Selesai Giliran"`
- Gentle prompts: `"Itu bidak lawan. Pilih bidakmu."`, `"Pilih titik yang menyala."`
- Finished:
  - Win: `"Hebat! Bidakmu paling tangguh."`
  - Haho wins: `"Haho menang kali ini. Kamu sudah main dengan baik."`
  - Two players: `"Pemain {n} menang! Kalian main dengan seru."`
  - Draw: `"Seri! Bidak kalian sama kuat."`
  - New set: `"Bidak baru terbuka: {name}"`
- Collection: `"Koleksi Bidak"`, `"Belum terbuka"`, `"Pakai"`, `"Dipakai"`
- Set names: `"Batu & Genteng"`, `"Jati & Krem"`, `"Saga & Daun"`, `"Kerang & Biru"`, `"Kaca & Kuning"`, `"Emas & Ungu"`
- Buttons: `"Main"`, `"Lihat Koleksi"`, `"Selesai"`
- Back label: `"Kembali"`
- Ticket / limit gate: `"Besok kamu bisa main lagi, ya."`, `"Kumpulkan tiket main dulu, ya."`

## Structure & Haho Learn integration
- Package: `com.example.games.damdaman`. Resource prefix: `dmd_`.
- Entry point:
```kotlin
@Composable
fun DamdamanGame(
    save: DamdamanSave,
    onSave: (DamdamanSave) -> Unit,
    onGameFinished: () -> Unit,
    onExit: () -> Unit,
    onSound: (DamdamanSound) -> Unit, // SELECT, MOVE, CAPTURE, CHAIN, FINISH, INVALID
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    canStartRound: Boolean = true,
    onRoundStarted: () -> Unit = {},
    startInCollection: Boolean = false,
    dailyLimitReached: Boolean = false
)
```
- Pure Kotlin deterministic engine `DamdamanEngine.kt` with zero Android/Compose imports and seeded randomness.
- `DamdamanSave.kt` uses `org.json` only; damaged JSON always returns a safe default save, never a crash.
- Thin host `app/src/main/java/com/example/ui/screens/DamdamanHost.kt` keyed by `childCloudKey`, connected to `ClaySoundEffects` and `isReducedMotionEnabled()`.
- Shared play tickets in `HahoViewModel.kt` (`play_tickets_*` and `susun_batik_limit_*`, preserved for existing children) plus separate parent switch `"Main Dam-daman"` (`damdaman_on_*`) in `ParentDashboardSections.kt` / `ParentDashboardScreen.kt`.
- Add `AppScreen.DAMDAMAN` and one `StudioBigTile` in `StudioRoom` (`SchoolbagHome.kt`): title `"Dam-daman"`, description `"Lompati bidak di papan kayu"`, picture `dmd_tile`.
- Never bump `versionCode`/`versionName`, never change `applicationId`, signing key, or Firebase project, never run `./gradlew clean`.
