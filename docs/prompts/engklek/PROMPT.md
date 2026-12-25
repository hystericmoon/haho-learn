# Engklek: prompt for Google AI Studio (native Android)

How to use: in AI Studio, open Haho Learn updated from GitHub `main`, and ask it to follow this file. Nothing needs to be attached. Build it after the game before it is finished and on `main`, never at the same time as another game.

---

Build **Engklek**, the traditional Indonesian hopscotch, for children aged 6 to 12. Kotlin and Jetpack Compose only. It is a new screen inside the existing Haho Learn app, which is the project you have open. It is not a separate app. Read `AGENTS.md` and `CLAUDE.md` first, and follow the structure section exactly.

**The idea: the child's fingers are the feet.** There is no character on screen. The child tosses a flat stone (gaco) onto a chalk court, then hops up and back with their fingers: one finger for a single box, two fingers for a double box. A pair of small clay sandals lands wherever the child taps.

The feeling to aim for: a sunny afternoon in the yard, chalk dust, and a bouncy "tap, tap, ta-tap" rhythm. Every hop must feel instant and springy. Graphics quality is the top priority after a smooth frame rate.

**Susun Batik is your example.** It is already in the app, in `com.example.games.susunbatik`. Match its quality, colours, buttons, back button, title pill and code structure. Read it, but do not import from it or change it.

## The courts
Every court has 8 numbered boxes in 6 steps, then a half circle at the top called "Gunung", where both feet rest. Steps with two boxes are side by side.

| Court | Steps from the start |
|---|---|
| Gunung | 1 · 2 · 3 · 4+5 · 6 · 7+8 |
| Pesawat | 1 · 2 · 3+4 · 5 · 6+7 · 8 |
| Rumah | 1 · 2+3 · 4 · 5+6 · 7 · 8 |

Landscape: the court lies on its side, start on the left, half circle on the right. Portrait: start at the bottom, half circle at the top. Boxes are as large as the screen allows, at least 72dp. The engine only knows steps and boxes; only the drawing turns.

## Rules
A game has 8 rounds. In round 1 the target is box 1, in round 2 box 2, and so on.

1. **Toss.** Throw the gaco into the target box. In the box or touching its line counts. A miss: the gaco comes back and the child tosses again.
2. **Hop up.** Tap the boxes in order, step by step, to the half circle. The box with the gaco is skipped. In a step with two boxes, tap both: two fingers together, or one after the other with no time limit. If the gaco is in one of the two, tap only the other one.
3. **Turn round.** Tap the half circle once. The sandals turn round.
4. **Hop back and pick up.** Hop back in reverse order. On the last landing before the gaco, it starts to glow. Tap it to pick it up. The box it was in is still skipped. Then hop on to the start.
5. A round without a wrong step gives one paper flower on the edge of the court.
6. **Win a house.** After round 8, the child throws the gaco backwards over the court. It always lands in a box without a house, and a small clay house with a star pops up there. The game ends.

One game is about 104 hops and takes 3 to 4 minutes.

**A wrong step** is tapping the gaco's box or a box that is not next. The sandals wobble and stay where they are, and the right box shows a soft pulse. **Never count as a wrong step:** touching the box the child stands on, the other half of the current double step, a line, the ground, or a tap that comes less than 120 ms after a landing.

**Two ways to play**
- **Sendiri:** a wrong step or a miss never ends the round. After two misses in a row the target gets a wider catch area, and the third toss always lands in it.
- **Berdua:** two children on one tablet, "Pemain 1" and "Pemain 2", each with their own gaco and target. Two misses in a row or one wrong step passes the turn; the gaco stays where it lies and the round starts again from the first hop next time. Both gacos on the court must be skipped. The first child to finish round 8 wins the house. A child who has lost three turns in the same round only wobbles in that round from then on, so nobody gets stuck.

**Two levels**
- **Santai** (default): a round shadow on the ground shows where the gaco will land, and the next box has a soft chalk glow.
- **Tantangan:** no shadow and no glow. In Sendiri, a wrong step also sends the sandals back to the start of the round, at most three times in a round.

No timer, lives, coins, ads, shop, ranking or streak. No red and no sad sound.

## The toss
- Put a finger on the gaco at the start and pull it back, like a slingshot. The further back, the further it flies. Aim by pulling to the side. Let go to throw.
- The engine works out the landing place from the pull alone, so the same pull always gives the same result. No physics library and no hidden luck.
- The full court fits within a pull of 140dp. The gaco can be pulled in any direction and never needs to leave the screen; on small screens, scale the pull to the room available.
- Letting go within 16dp of the start cancels the throw and costs nothing.
- It flies in an arc for 450 ms, lands with one small bounce, slides up to 12dp and stops with a puff of chalk dust.
- Second way, for children who cannot drag: a "Lempar" button. It throws straight into the target box. Always offer it with TalkBack or a keyboard, and show it to everyone after two misses in a row.

## Hopping
- React on finger **down**, never on release. The sandal must be drawn in the next frame.
- One box: one sandal, left and right in turn. Two boxes: both sandals.
- Each landing: the sandal drops in 90 ms with a small squash, a puff of chalk dust, and one light haptic tick. The box presses down 2dp and springs back.
- **Irama:** when the last four hops had a steady pace, each within 30% of the one before, chalk flowers bloom beside the court for as long as the rhythm holds. It is only a pretty bonus. A slow child still sees flowers, because only steadiness counts, never speed. Do not show a score for it.
- Up to two fingers may land at once. Ignore a third touch and anything outside the court, such as a resting hand.

## Screens
1. **Start.** The court is shown large behind a cream card with big picture choices: who plays, which court, which level, and which gaco. The last choices are remembered. One main button: "Main". A small button opens "Rumahku". If a game is in progress, skip this screen and continue that game.
2. **Play.** The court takes as much space as possible. Top bar: a round back button and a pill with the target, such as "Kotak 3". Berdua also shows whose turn it is. Nothing else.
3. **Finished.** The court with the new house in the middle, one friendly sentence, and the flowers won. Buttons: "Lihat Rumahku" and "Selesai". Never start another game automatically.
4. **Rumahku.** The three courts side by side with every house the child has won: 8 for each court, 24 in total. An empty box shows only its number. A full court gets a border of paper flowers. When a court is full, a new game there still ends with the house celebration on an existing house. In Berdua, the houses go to the collection of the child whose profile is open, whoever wins.

First game: no text tutorial. A soft white fingertip dot shows the pull and release once, and later the first two hops. It repeats only after 6 idle seconds and disappears at the first touch.

## Art direction
Handmade clay and paper, like the five pictures in `docs/prompts/susun-batik/refs/` and the Susun Batik images in `res/drawable-nodpi/`: soft daylight from the top left, rounded edges, warm and calm. Never flat grey boxes, neon, casino sparkle, stock icons, emoji or default Material styling.

**Make the art yourself.** Before you build the court, generate the images in "Images to create" with your image generation tool, and save them in `res/drawable-nodpi/` under the exact names. Look at each result and make it again if it breaks a rule.
- Generate them now, while building. The finished app must never call an image service or need the internet.
- If you cannot generate images here, tell me in your first reply. Then draw every item in code with the same care, baked into bitmaps once. Never use an empty, grey or stock placeholder.
- At the end, list which files are generated images and which are drawn in code.

**Court.** Draw it in code so the boxes always line up, and bake it into one bitmap:
- Chalk lines in warm white `#FFF8E7`, 5dp wide, slightly uneven with small gaps and dusty edges, on packed earth. They must look hand-drawn but keep a contrast of at least 3:1 with the ground.
- Inside each box, a light wash of chalk in one calm colour, and a large chalk number in Sour Gummy. The number stays readable beside a sandal, a gaco or a house.
- The next box is marked by a thicker, brighter line as well as the glow, never by colour alone.
- Houses are drawn small in a corner of the box, so they never hide its number.

**Sandals.** One image for the left foot; mirror it for the right. Never draw a foot or a leg in them.

**UI.** Cream surfaces `#FFF8F0`, text `#2D2A4A`, main button `#FFD54F` with lip `#E0AD24` and dark text. Buttons are pills with a 4dp clay lip that press down. Headings use Sour Gummy, all other text Quicksand. Both fonts are already in `res/font/`; reuse them.

**Hard rule:** no people, animals, hands, feet, faces, eyes or mouths anywhere, including icons, stones, houses and shadows.

## Images to create
Start every image prompt with this style: *Handmade clay and paper craft, photographed as a real miniature. Soft daylight from the top left, matte clay with gentle fingerprints and rounded edges, warm natural colours, calm and tidy. No people, no animals, no faces, no eyes, no text, no logo, no watermark.*

Use the existing `batik_bg_land.webp` and `batik_tile_kawung.webp` as style references, so the games look like one family.

**Backgrounds (2)**
- `egk_bg_land.webp`, 1280 × 800: straight top-down view of a swept village yard of smooth, packed, warm brown earth in medium tone, dark enough for white chalk lines. The middle 85% is even and empty. Only at the far edges: short grass, a few fallen frangipani flowers, a woven bamboo tray, soft leaf shadows. No chalk lines and no footprints.
- `egk_bg_port.webp`, 800 × 1280: the same yard, with the objects only in the top 6% and bottom 6%.

**Objects, one single object in the centre filling 85%, transparent background, no shadow**
- `egk_sandal.webp`, 256 × 256: one small left rubber sandal seen from straight above, toe pointing up, sunny yellow with a navy strap, empty
- `egk_gaco_genteng.webp`, 192 × 192: a flat, rounded piece of terracotta roof tile, orange-brown
- `egk_gaco_batu.webp`, 192 × 192: a flat smooth river stone, blue-grey, with no spots
- `egk_gaco_keramik.webp`, 192 × 192: a rounded square piece of green glazed ceramic with one simple cream leaf
- `egk_house.webp`, 256 × 256: a tiny clay house with a terracotta roof seen from the front at a slight angle, one plain door in the middle, **no windows** because windows with a door look like a face, and a golden paper star on the roof
- `egk_flower.webp`, 128 × 128: one five-petal paper flower in white and yellow, plain centre

**Studio picture (1)**
- `egk_tile.webp`, 512 × 512: a small clay slab with a simple chalk hopscotch court, one flat orange-brown stone on it and a pair of tiny yellow sandals beside it, seen from above at a slight angle, on a cream clay base. No numbers.

If your tool cannot make transparent backgrounds, make the object on plain white and remove the white cleanly, with no pale edge. PNG is fine if you cannot save WebP; keep the same names.

Check: look at every image at full size and ask "could a child see a face, an eye or a mouth here?" If so, make it again. Then put the three gacos side by side in black and white: their outlines must be clearly different.

## Motion
- Wrong step: the sandals wobble left and right once in 300 ms. No red, no buzzer.
- Picking up the gaco: it jumps into the top bar in 300 ms.
- Round finished: one paper flower lands on the edge of the court, and the next target box lifts once. Under 900 ms, then the child can toss again.
- House: the gaco flies over the court, the box glows, and the house pops up with one gentle settle, 900 ms, with at most 24 paper confetti pieces reused from a pool.
- At most 12 dust puffs exist at once, reused from a pool.
- No looping background animation. With system animations off, replace all movement with short fades. The game still works fully.

**Touch safety. Test these, because children do them all the time:**
- Two fingers landing together on a double step count as both feet, in any order and up to any time apart.
- A finger that stays down on an old box does not block the next hop.
- A second finger during the toss does nothing.
- Leaving the app, turning the device or pressing back in the middle of a hop or toss keeps the round, the target, the houses and the gaco. An unfinished throw goes back to the start.

## Performance: old tablets with 1 to 2 GB RAM and a weak GPU
- Target 60 FPS on Android 7. Finger down to sandal on screen in under 50 ms. Play the sound straight from the touch event, not after the animation.
- No blur, `RenderEffect`, `RuntimeShader`, Lottie, video, particle library or game engine.
- Bake the ground, court lines, numbers and houses into one bitmap and rebuild it only when the size or the houses change. Draw only the sandals, gaco, dust and highlights on top.
- Read animation and drag state only in the draw phase. A hop or a pull must not cause recomposition on every frame. Run the frame loop only while something is moving; stop it while waiting. No allocations per frame.
- Load only the background for the current orientation. Decode images at display size, off the main thread. Keep all new art under 1.5 MB.

## Accessibility
- One finger is enough for the whole game. Two fingers are never required, and hopping has no time limit.
- Boxes are at least 72dp, all other controls at least 48dp, and the main button and "Lempar" at least 64dp.
- TalkBack: every box is its own item, such as "Kotak 4, berikutnya", "Kotak 3, ada gaco" or "Kotak 5, ada rumahmu". A double tap hops to it. In a double step, one double tap on either box lands both feet. Announce the target at the start of each round, the half circle, and when the gaco can be picked up.
- Keyboard: Enter on "Lempar" throws, arrow keys move between boxes, Enter hops, with a clear focus ring.
- Never use colour alone for the next box, the target, the gaco or a player.
- Text contrast at least 4.5:1. The layout must survive a 1.3 font scale.

## Text (use exactly this Bahasa Indonesia; add no other visible text except the box numbers)
- Title: "Engklek"
- Start: "Main dengan siapa?", "Sendiri", "Berdua"
- Court: "Pilih petak", "Gunung", "Pesawat", "Rumah"
- Level: "Pilih tingkat", "Santai", "Tantangan"
- Gaco: "Pilih gaco", "Genteng", "Batu", "Keramik"
- First toss: "Tarik gaco, lalu lepas ke kotak 1."
- First hop: "Lompat dengan jarimu. Lewati kotak yang ada gaconya."
- Double step: "Dua kotak, dua jari."
- Top: "Sampai! Sekarang lompat kembali."
- Pick up: "Ambil gaconya."
- Miss: "Hampir! Coba lempar lagi."
- Wrong step: "Bukan kotak itu. Lihat kotak berikutnya."
- Round finished: "Bagus! Sekarang kotak {n}."
- Target pill: "Kotak {n}"
- Turns: "Giliran Pemain 1", "Giliran Pemain 2"
- House: "Kamu dapat rumah di kotak {n}!"
- Two players: "Pemain {n} dapat rumah! Kalian main dengan seru."
- Collection: "Rumahku", "{n} dari 8 rumah"
- Buttons: "Main", "Lempar", "Lihat Rumahku", "Selesai"
- Back button label for TalkBack: "Kembali"

Show each of the first toss, first hop, double step, top and pick up lines only the first time the child meets it. Write the TalkBack sentences in the same simple Bahasa Indonesia, and speak to the child as "kamu".

## Structure
**Do not break Haho Learn.** Keep every existing screen, lesson, text and picture as it is. Never change `applicationId`, `versionCode`, `versionName`, `manifest.json`, signing, Gradle files, Firebase files, `.github/` or the lesson content. Leave the version number alone: raising it sends an update to children's tablets. The owner decides when to push and release.

Change existing files only for these connections:
- Add `ENGKLEK` to `AppScreen` in `HahoViewModel.kt` and handle it wherever `SUSUN_BATIK` is handled. The system back button returns to where the child was.
- Add one more `StudioBigTile` to `StudioRoom` in `SchoolbagHome.kt`, after the last game tile: title "Engklek", description "Lempar gaco, lalu lompat", picture `egk_tile`. Keep the existing tiles unchanged. On every screen size the new tile must be fully visible or reachable by scrolling, with no cut-off text.
- Add one small host file, `EngklekHost.kt`, next to `SusunBatikHost.kt` and built the same way. It saves the game separately for each child, using the active child's `cloudKey`, connects `onSound` to the existing `ClaySoundEffects` without changing it, and passes `isReducedMotionEnabled()`.

Play tickets, limits and parent settings are connected later by the owner. If other games already have them, leave them alone and do not add them to Engklek.

- Keep the project as it is: minSdk 24, Compose BOM 2024.09.00 and Material 3. No newer Compose APIs, no experimental ones, no extra libraries.
- All game code goes in the package `com.example.games.engklek`. All new resources start with `egk_`.
- One entry point:

```kotlin
@Composable
fun EngklekGame(
    save: EngklekSave,                  // houses, last choices, lines already shown, the unfinished game
    onSave: (EngklekSave) -> Unit,      // after every toss, landing and pick-up
    onGameFinished: () -> Unit,         // once for each finished game
    onExit: () -> Unit,
    onSound: (EngklekSound) -> Unit,    // TOSS, LAND, HOP, WOBBLE, PICKUP, ROUND, HOUSE
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    canStartRound: Boolean = true,      // false: only an unfinished game can be continued
    onRoundStarted: () -> Unit = {},    // once for each game, at its first landed toss
    startInCollection: Boolean = false,
    dailyLimitReached: Boolean = false  // why canStartRound is false; see below
)
```

- When `canStartRound` is false and no game is unfinished, starting shows "Besok kamu bisa main lagi, ya." if `dailyLimitReached`, otherwise "Kumpulkan tiket main dulu, ya."
- The game never stores data, plays sound, opens a network connection or asks for a permission. The host file does the saving and the sound.
- `EngklekSave` turns into a JSON string and back using `org.json` only. Damaged data gives a fresh save, never a crash.
- The rules live in `EngklekEngine`, pure Kotlin with a seeded random generator and no Android or Compose imports. It takes the time of each tap as a number, so it can be tested.
- The game itself uses no Firebase, Gemini API, login, analytics or ads. Leave the ones Haho Learn already has alone.
- Turning the device or leaving the app never loses the game, the screen or the choices.

## Work in this order
1. The engine with unit tests:
   - for each court and each of the 8 targets, the exact order of boxes up and back, with the gaco's box skipped
   - a full game has 104 landings on every court, counting the half circle once and the return to the start in every round
   - double steps in both orders, together and far apart; the gaco in one half of a double step
   - wrong steps, and every touch that must not count as one
   - toss: the same pull gives the same landing; every box on every court can be reached; the third toss always lands
   - Berdua: turns pass correctly, both gacos are skipped, also when they lie in the same double step, and no game gets stuck
   - a house always lands on a free box; the full court still finishes
   - 500 random games with mistakes, in every mode, court and level, all finish
   - save and restore at every stage
2. The 9 images. Show me the sandal and the landscape background, then continue without waiting.
3. The court and hopping. Make it feel excellent before anything else.
4. The toss, the pick-up and the full 8 rounds.
5. The house, the finished screen and Rumahku.
6. Berdua and Tantangan.
7. Accessibility and reduced motion.
8. The Studio tile and the host file.

Before you say it is done, run it in the emulator in portrait and landscape, on a phone and on a tablet, and check: chalk looks like chalk and numbers are easy to read; a hop feels instant; it is always clear which box is next in Santai; the four touch safety cases work; nothing is cut off or overlapping; no face, eye, mouth, hand, foot or animal appears anywhere; the other games and the rest of Haho Learn still open and work, and the existing tests pass. Fix what fails, then list every existing file you changed and tell me in short, plain words what works and what does not.
