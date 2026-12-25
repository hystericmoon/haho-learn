# Congklak: prompt for Google AI Studio (native Android)

How to use: in AI Studio, open Haho Learn updated from GitHub `main`, and ask it to follow this file. Nothing needs to be attached.

---

Build **Congklak**, the traditional Indonesian seed game, for children aged 6 to 12. Kotlin and Jetpack Compose only. It is a new screen inside the existing Haho Learn app, which is the project you have open. It is not a separate app. Read `AGENTS.md` and `CLAUDE.md` first, and follow the structure section exactly.

The feeling to aim for: a heavy carved wooden board on a woven mat, and smooth seeds that drop one by one with a small "tok". Scooping and dropping must feel so good that a child wants to do it again. Graphics quality is the top priority after a smooth frame rate.

**Susun Batik is your example.** It is already in the app, in `com.example.games.susunbatik`. Match its quality, colours, buttons, back button, title pill and code structure. Read it, but do not import from it or change it.

## Rules (the same for both players)
1. Each player owns the row of holes on their side and one big store. The board starts with the same number of seeds in every small hole. The stores start empty.
2. On your turn, tap one of your own holes that has seeds. All its seeds are scooped up and dropped one by one into the next holes, **clockwise**. Your own store gets a seed when you pass it. The other player's store is always skipped.
3. The last seed decides what happens next:
   - **In your own store:** choose another hole and play again.
   - **In a hole that already had seeds**, on either side: scoop up everything in it, the last seed included, and keep going.
   - **In an empty hole on your side, with seeds in the hole opposite:** "Tembak!" Your last seed and all the seeds opposite go into your store. The turn ends.
   - **In any other empty hole:** the seed stays there and the turn ends.
4. The game ends when the player whose turn it is has no seeds in their own row. The other player keeps the seeds left in their own row and puts them in their store.
5. The most seeds wins. Equal is a draw.

**Board layout.** Landscape: the child's row is at the bottom and their store is on the **left**. Seeds move left along the bottom and right along the top. Portrait: turn the whole board a quarter turn counter-clockwise, so the child's row is the right column, their store is at the bottom, and seeds move down on the right and up on the left. Never change the order of the holes in the engine; only the drawing turns.

**Two board sizes**
- **Papan Kecil:** 5 holes a side, 4 seeds each, 40 seeds. About 17 choices in a game. This is the default.
- **Papan Besar:** the classic 7 holes a side, 7 seeds each, 98 seeds. About 36 choices in a game.

**Two ways to play**
- **Lawan Haho:** one child against the app. Show Haho as the existing paper boat picture `clay_ic_boat`, never as a person or an animal. The child always starts.
- **Berdua:** two children on one tablet, called "Pemain 1" and "Pemain 2".

**Three levels for Haho.** Haho never cheats and follows the same rules.
- **Mudah** (default): any random hole.
- **Sedang:** half the time random, half the time the best hole.
- **Sulit:** always the best hole. "Best" means the most seeds gained this turn, plus 3 for landing in the store. It looks one move ahead only.

No timer, lives, coins, ads, shop, ranking or streak. Losing is gentle: no red, no sad sound, and the child gets the same reward for finishing.

## Screens
1. **Start.** The board is shown large behind a cream card with three choices: who to play with, board size and level (level only for Lawan Haho). Big picture buttons, with the last choice remembered. One main button: "Main". A small button opens "Koleksi Biji". If a game is in progress, skip this screen and continue that game.
2. **Play.** The board takes as much space as possible. Top bar: a round back button and a pill that says whose turn it is. Each store shows its seed count. Nothing else.
3. **Finished.** Both stores side by side with their seeds and totals, one friendly sentence, and the new seed set if one was won. Buttons: "Lihat Koleksi" and "Selesai". Never start another game automatically.
4. **Koleksi Biji.** Six seed sets. The first is open from the start. Every finished game opens the next one, whether the child wins or not. Tap an open set to play with it. A closed set shows a plain grey-brown outline of the seed and "Belum terbuka".

First game: no text tutorial. A soft white fingertip dot taps the best starting hole and waits. It repeats only after 6 idle seconds and disappears at the first touch.

## Help the child understand
A six-year-old gets lost when seeds move fast, so:
- Holes that can be tapped have a soft cream rim that is also **thicker**, never only a different colour. The other player's holes look calm and flat.
- Every hole shows its seed count in a small pill beside it, always, in both orientations.
- While seeds are moving, the scooped seeds float together above the board as a small pile, with the number left.
- When the last seed starts a new scoop, pause 250 ms and give the hole a small bounce, so the child sees why it continues.
- For "Tembak!", first light up both holes for 400 ms, then fly the seeds to the store.
- On the other player's turn the board stays still for 600 ms before Haho moves, so the child can see which hole was chosen.

## Art direction
Handmade clay and paper, like the five pictures in `docs/prompts/susun-batik/refs/` and the Susun Batik images in `res/drawable-nodpi/`: soft daylight from the top left, rounded edges, warm and calm. Never flat grey boxes, neon, casino sparkle, stock icons, emoji or default Material styling.

**Make the art yourself.** Before you build the board, generate the images in "Images to create" with your image generation tool, and save them in `res/drawable-nodpi/` under the exact names. Look at each result and make it again if it breaks a rule.
- Generate them now, while building. The finished app must never call an image service or need the internet.
- If you cannot generate images here, tell me in your first reply. Then draw every item in code with the same care, baked into bitmaps once. Never use an empty, grey or stock placeholder.
- At the end, list which files are generated images and which are drawn in code.

**Board.** Draw it in code so the holes always line up, and bake it into one bitmap:
- A long boat-shaped teak board with rounded ends. Face `#B97A4A` with the wood image `cgk_wood` on it, lip `#8D5A34` 10dp deep, and a thin light edge at the top left.
- Simple carved leaf and wave lines along the edge. Plants and geometry only.
- Round holes look scooped out: darker `#7A4A28` at the top inside edge, lighter `#D9A06B` at the bottom, and a smooth curve between them. They must look deep, while the seeds look raised.
- Stores are larger ovals made the same way.

**Seeds.** Bake each seed once at display size, in four rotations, then only draw those bitmaps. In a hole, put each seed at a fixed place chosen from the hole number and seed number, so seeds never jump about when the screen redraws. Draw at most 14 seeds in a hole and 24 in a store; the number shows the true count. Each seed has a small contact shadow, navy `#2D2A4A` at 18%, 1dp down, no blur.

**UI.** Cream surfaces `#FFF8F0`, text `#2D2A4A`, main button `#FFD54F` with lip `#E0AD24` and dark text. Buttons are pills with a 4dp clay lip that press down. Headings use Sour Gummy, all other text Quicksand. Both fonts are already in `res/font/`; reuse them.

**Hard rule:** no people, animals, hands, faces, eyes or mouths anywhere, including icons, wood grain, carvings and shells.

## Images to create
Start every image prompt with this style: *Handmade clay and paper craft, photographed as a real miniature. Soft daylight from the top left, matte clay with gentle fingerprints and rounded edges, warm natural colours, calm and tidy. No people, no animals, no faces, no eyes, no text, no logo, no watermark.*

Use the existing `batik_bg_land.webp` and `batik_tile_kawung.webp` as style references, so both games look like one family.

**Backgrounds (2)**
- `cgk_bg_land.webp`, 1280 × 800: straight top-down view of a woven pandan mat in warm straw colour on a wooden terrace floor. The middle 80% is even, low-contrast weaving. Only at the far edges: a few banana leaves, a small clay bowl of seeds, two frangipani flowers.
- `cgk_bg_port.webp`, 800 × 1280: the same mat, with the objects only in the top 8% and bottom 8%.

**Wood (1)**
- `cgk_wood.webp`, 1024 × 512: flat top-down view of smooth oiled teak that fills the image edge to edge. Fine straight grain. No knots or swirls, because they can look like eyes.

**Seeds (6), 192 × 192, one single seed in the centre filling 85%, transparent background, no shadow**
- `cgk_seed_sawo.webp`: a glossy dark brown sapodilla seed, a smooth flat oval
- `cgk_seed_kerang.webp`: a small cream cowrie shell seen from its **smooth rounded back**. Never show the underside, because the opening looks like a mouth.
- `cgk_seed_kerikil.webp`: a smooth blue-grey river pebble
- `cgk_seed_saga.webp`: a bright red saga seed, plain red with **no black spot**, because a spot looks like an eye
- `cgk_seed_kaca.webp`: a green glass bead, plain, with one soft highlight and no swirl
- `cgk_seed_emas.webp`: a matte golden clay bead with a small leaf pressed into it

**Studio picture (1)**
- `cgk_tile.webp`, 512 × 512: a small teak congklak board with rounded ends and a few brown seeds, seen from above at a slight angle, on a cream clay base.

If your tool cannot make transparent backgrounds, make the seed on plain white and remove the white cleanly, with no pale edge. PNG is fine if you cannot save WebP; keep the same names.

Check: look at every image at full size and ask "could a child see a face, an eye or a mouth here?" If so, make it again.

## Motion and touch
- Tap a hole: its seeds lift together in 160 ms with a small spring.
- Each seed drops in a short arc and lands with a tiny squash and one "tok". Start at 170 ms a seed. After 12 seeds in the same turn, speed up smoothly to 80 ms a seed. After 60 seeds, 45 ms. A classic turn can be several hundred seeds, and this keeps it short.
- Touch and hold anywhere while seeds move: everything goes three times faster. Release to return to normal.
- Never play more than 10 "tok" sounds a second.
- Extra turn: the store gives one soft glow and the turn pill bounces once.
- Tembak: the seeds fly to the store in an arc, 30 ms apart, under 700 ms in total. At most 24 flying seeds; the rest join the count.
- Finished: both piles count up together in under 1.5 seconds. A win or draw adds at most 24 paper confetti pieces, reused from a pool.
- No looping background animation. With system animations off, seeds appear in their holes with short fades, still one hole after another so the move can be followed.

**Touch safety. Test these, because children do them all the time:**
- Two fingers on two holes at once choose only the first hole.
- Taps while seeds are moving never choose a hole and are never saved for later.
- Leaving the app, turning the device or pressing back while seeds are moving saves the **finished result** of that move. Nothing is lost or counted twice.

## Performance: old tablets with 1 to 2 GB RAM and a weak GPU
- Target 60 FPS on Android 7. No blur, `RenderEffect`, `RuntimeShader`, Lottie, video, particle library or game engine.
- The engine works out the whole move first and returns a list of steps. The animation only plays that list, so the drawing can never disagree with the rules.
- Keep the resting board and seeds in one cached bitmap. While seeds move, redraw only the holes that changed and the moving seeds.
- Read animation state only in the draw phase. A move must not cause recomposition on every frame. Run the frame loop only while something is moving; stop it while waiting.
- Load only the background for the current orientation and only the chosen seed set. In the collection, load small versions.
- Decode images at display size, off the main thread. Keep all new art under 1.5 MB.

## Accessibility
- Every hole has a touch area of at least 56dp, all other controls at least 48dp, and the main button at least 64dp. On a 360 × 780dp phone, let the board fill the height to reach this.
- TalkBack: every hole is its own item and says its owner, number and seeds, such as "Lubangmu nomor 3, 4 biji". Holes that cannot be chosen are marked as disabled. After a move, say one short summary, not every seed: "Haho memilih lubang 2 dan dapat 5 biji. Sekarang giliranmu."
- Keyboard: arrow keys move between your own holes, Enter chooses, Tab reaches the buttons, with a clear focus ring.
- Never use colour alone for turns, choices or closed seed sets.
- Text contrast at least 4.5:1. The layout must survive a 1.3 font scale.
- In Berdua, the turn pill also moves to the side of the player whose turn it is. In landscape, turn the text for Pemain 2 upside down, because they sit opposite.

## Text (use exactly this Bahasa Indonesia; add no other visible text)
- Title: "Congklak"
- Start: "Main dengan siapa?", "Lawan Haho", "Berdua"
- Board: "Pilih papan", "Papan Kecil", "Papan Besar"
- Level: "Pilih tingkat", "Mudah", "Sedang", "Sulit"
- First hint: "Ketuk satu lubangmu. Bijinya akan jalan sendiri."
- Turns: "Giliranmu", "Giliran Haho", "Giliran Pemain 1", "Giliran Pemain 2"
- Extra turn: "Masuk lumbung! Main lagi."
- Capture: "Tembak! Dapat {n} biji."
- Tapped an empty hole: "Lubang ini kosong. Pilih yang lain."
- Tapped the other player's hole: "Itu lubang lawan. Pilih lubangmu."
- Win: "Hebat! Lumbungmu paling penuh."
- Haho wins: "Haho menang kali ini. Kamu sudah main dengan baik."
- Two players: "Pemain {n} menang! Kalian main dengan seru."
- Draw: "Seri! Bijinya sama banyak."
- New seeds: "Biji baru terbuka: {name}"
- Collection: "Koleksi Biji", "Belum terbuka", "Pakai", "Dipakai"
- Seed names: "Biji Sawo", "Kerang", "Kerikil", "Biji Saga", "Manik Kaca", "Manik Emas"
- Buttons: "Main", "Lihat Koleksi", "Selesai"
- Back button label for TalkBack: "Kembali"

Write the TalkBack sentences in the same simple Bahasa Indonesia, and speak to the child as "kamu".

## Structure
**Do not break Haho Learn.** Keep every existing screen, lesson, text and picture as it is. Never change `applicationId`, `versionCode`, `versionName`, `manifest.json`, signing, Gradle files, Firebase files, `.github/` or the lesson content. Leave the version number alone: raising it sends an update to children's tablets. The owner decides when to push and release.

Change existing files only for these connections:
- Add `CONGKLAK` to `AppScreen` in `HahoViewModel.kt` and handle it wherever `SUSUN_BATIK` is handled. The system back button returns to where the child was.
- Add one more `StudioBigTile` to `StudioRoom` in `SchoolbagHome.kt`, beside Susun Batik: title "Congklak", description "Kumpulkan biji terbanyak", picture `cgk_tile`. Keep the existing tiles unchanged. On every screen size the new tile must be fully visible or reachable by scrolling, with no cut-off text.
- Add one small host file, `CongklakHost.kt`, next to `SusunBatikHost.kt` and built the same way. It saves the game separately for each child, using the active child's `cloudKey`, connects `onSound` to `ClaySoundEffects`, and passes `isReducedMotionEnabled()`.

Play tickets, limits and parent settings are connected later by the owner. If Susun Batik already has them, leave them alone and do not add them to Congklak.

- Keep the project as it is: minSdk 24, Compose BOM 2024.09.00 and Material 3. No newer Compose APIs, no experimental ones, no extra libraries.
- All game code goes in the package `com.example.games.congklak`. All new resources start with `cgk_`.
- One entry point:

```kotlin
@Composable
fun CongklakGame(
    save: CongklakSave,                 // open seed sets, chosen set, last choices, the unfinished game
    onSave: (CongklakSave) -> Unit,     // after every move
    onGameFinished: () -> Unit,         // once for each finished game
    onExit: () -> Unit,
    onSound: (CongklakSound) -> Unit,   // SCOOP, DROP, STORE, CAPTURE, FINISH
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    canStartRound: Boolean = true,      // false: only an unfinished game can be continued
    onRoundStarted: () -> Unit = {},    // once for each game, at its first move
    startInCollection: Boolean = false,
    dailyLimitReached: Boolean = false  // why canStartRound is false; see below
)
```

- When `canStartRound` is false and no game is unfinished, starting shows "Besok kamu bisa main lagi, ya." if `dailyLimitReached`, otherwise "Kumpulkan tiket main dulu, ya."
- The game never stores data, plays sound, opens a network connection or asks for a permission. The host file does the saving and the sound.
- `CongklakSave` turns into a JSON string and back using `org.json` only. Damaged data gives a fresh save, never a crash.
- The rules live in `CongklakEngine`, pure Kotlin with a seeded random generator and no Android or Compose imports.
- The game itself uses no Firebase, Gemini API, login, analytics or ads. Leave the ones Haho Learn already has alone.
- Turning the device or leaving the app never loses the game, the screen or the choices.

## Work in this order
1. The engine with unit tests:
   - each rule above on its own, for both players and both board sizes, including skipping the other store and a move that goes all the way round
   - no seed ever appears or disappears: always 40 or 98 in total, after every step
   - 1,000 random games on each board size all finish, each within 200 choices
   - over 400 games against a random player, Sulit wins more than 75% on Papan Kecil, and Mudah wins between 35% and 65%
   - save and restore in the middle of a game
2. The 10 images. Show me the sawo seed and the landscape background, then continue without waiting.
3. The board, the seeds and one complete move. Make scooping and dropping feel excellent before anything else.
4. Haho's turns, then Berdua.
5. Start, finished and collection screens.
6. Accessibility and reduced motion.
7. The Studio tile and the host file.

Before you say it is done, run it in the emulator in portrait and landscape, on a phone and on a tablet, and check: holes look deep and seeds look raised; it is always clear whose turn it is; a long turn never feels boring; nothing is cut off or overlapping; the three touch safety cases work; no face, eye, mouth, hand or animal appears anywhere; Susun Batik and the rest of Haho Learn still open and work, and the existing tests pass. Fix what fails, then list every existing file you changed and tell me in short, plain words what works and what does not.
