# Layangan: prompt for Google AI Studio (native Android)

How to use: in AI Studio, open Haho Learn updated from GitHub `main`, and ask it to follow this file. Nothing needs to be attached. Build it after the game before it is finished and on `main`, never at the same time as another game.

---

Build **Layangan**, the calm traditional Indonesian paper-kite game, for children aged 6 to 12. Kotlin and Jetpack Compose only. It is a new screen inside the existing Haho Learn app, which is the project you have open. It is not a separate app. Read `AGENTS.md` and `CLAUDE.md` first, and follow the structure section exactly.

**The idea: pull and let go of the bamboo spool to ride gentle Nusantara winds.** This is a peaceful kite-flying game — never a kite-fighting game. There is no cutting string (*gelasan*), no tangled fight, no timer, no lives, and no crash onto the ground. The child tugs the string (*kenur*) on a bamboo spool (*gelungan*) to lift their paper kite upward, eases off to glide sideways on the breeze, and floats through soft ribbon hoops (*pita angin*) on the way to the high sky breeze.

The feeling to aim for: a breezy afternoon over green Indonesian rice fields, the soft hum of a bamboo bow (*sendaren*), warm sunlit paper panels, and a gentle curved cotton string that pulls straight when tugged and bows softly when released.

**Susun Batik, Congklak, and Engklek are your examples.** They are already in the app in `com.example.games.susunbatik`, `com.example.games.congklak`, and `com.example.games.engklek`. Match their quality, colours, buttons, back button, title pill, and code structure. Read them, but do not import from them or change them.

## Traditional Indonesian kite facts & sources
- **Museum Layang-Layang Indonesia** (Pondok Labu, Cilandak, South Jakarta) was founded on **March 21, 2003** by **Endang W. Puspoyo** (who began Merindo Kites & Gallery in 1985). It preserves **over 600** traditional and modern kites from across Indonesia and the world, and teaches children how to build, paint, and fly non-fighting bamboo-and-paper kites.
- **Kaghati Kolope** (Muna Island, Southeast Sulawesi) is widely regarded as one of the world's oldest kite traditions, depicted in prehistoric cave paintings on Muna Island (such as Gua Liangkabori / Sugi Patani). It is crafted from dried wild forest tuber leaves (*daun kolope*, *Dioscorea hispida*) stitched onto a split-bamboo frame and flown with twisted wild pineapple-fiber string.
- **Non-fighting kites & materials:** Traditional Indonesian leisure and cultural kites use flexible split **bambu apus** (*Gigantochloa apus*) frames, lightweight waxed paper (**kertas minyak**), cotton or natural-fiber flying string (**kenur**), and sometimes a vibrating bamboo-and-leaf bow (**sendaren** / **jangget**) across the top that hums gently in steady winds. Regional non-fighting designs include crescent-arch **wau/bulan** motifs and Javanese/Betawi **sawangan/koang** sound-bow kites.
- **Sources:**
  - Museum Layang-Layang Indonesia (Jakarta Tourism / 1001 Indonesia / Indonesia.travel): https://jakarta.go.id / https://1001indonesia.net / https://indonesia.travel
  - Indonesian Kites & *Kaghati Kolope* heritage (Wikipedia: *Kaghati*, *Indonesian Kite Museum*, *Layang-layang*): https://en.wikipedia.org/wiki/Kaghati
  - Non-fighting traditional Indonesian kites & *sendaren* bow notes (Kompas / Detik / Indonesiana): https://www.indonesiana.id

Note: This game intentionally avoids fighting kites (*layangan aduan*), glass-coated string (*gelasan*), and any animal/dragon shapes with heads or eyes (such as *Janggan* dragon heads or fish eyes on *Bebean*). Every kite is strictly geometric paper, bamboo, and dried leaf craft.

## The kites, motifs, and skies
**Three traditional shapes** (drawn cleanly in code onto cached bitmaps so bamboo spars, bridle, string anchor, and waving tail line up perfectly):
| Shape | Inspired by | Gentle flight feel |
|---|---|---|
| Wajik | Classic diamond *kertas minyak* kite | Balanced climb and steady drift (default) |
| Bulan | Crescent-arch *wau/bulan* kite with *sendaren* bow | Wide smooth glide and gentle float |
| Kolope | Muna *Kaghati Kolope* stitched-leaf shield kite | Very light and responsive in soft breezes |

**Six paper motifs (`Koleksi Layangan`)**:
1. **Merah Krem** (open from the start) — warm coral-red and cream geometric diamond paper
2. **Biru Ombak** — coastal indigo-blue and cream wave stripes
3. **Hijau Pandan** — pandan green and leaf-yellow chevrons
4. **Kuning Surya** — sunny yellow and terracotta sunburst bands
5. **Daun Kolope** — warm dried-leaf tan and sienna stitched leaf veins
6. **Pelangi Senja** — soft sunset peach, plum, and gold paper stripes

Each finished flight opens the next motif automatically, whether in Sendiri or Berdua.

**Three calm Indonesian skies (`Pilih langit`)**:
1. **Padang Rumput** (default) — sunlit village meadow and gentle green hills
2. **Pantai Sore** — calm golden-hour beach horizon with gentle coastal wind
3. **Bukit Senja** — peaceful highland hills at soft apricot-lavender dusk

## Rules
No timer, lives, coins, cutting strings, fighting kites, ads, shop, ranking, or streak. No red and no sad sound. Even if a child puts the tablet down, the kite **hovers gently on a low morning breeze** instead of crashing or ending early.

1. **Pull (`Tarik`).** Touch and drag downward on the bamboo spool (or hold/tap the `Tarik` button). The cotton string pulls straight, the kite tilts into the wind, and it climbs smoothly. Dragging slightly left or right steers the kite across the breeze.
2. **Release (`Ulur`).** Let go (or tap `Ulur`). The string relaxes into a soft curved arc, and the kite glides gently sideways with the breeze.
3. **Pass the ribbon hoops (`Pita Angin`).** Soft bamboo-and-paper ribbon hoops drift gently higher up the sky, one at a time, numbered in order (`1` to `5` in Sendiri). Flying through the active hoop collects it with a warm chime, a puff of breeze ribbons, and a soft floating confetti burst.
4. **Soft clouds.** Fluffy cream clay clouds drift slowly across the sky. Brushing a cloud only gives a gentle puff and nudges the kite softly sideways — never tearing paper or cutting string.
5. **High breeze hum (`Sendaren`).** When the string tension sits in the calm sweet spot during a pull, the kite hums gently (subtle visual breeze arcs along the bamboo bow + soft sound feedback).
6. **Finish the flight.**
   - **Sendiri:** collect **5 Pita Angin** and reach **100 m** (or fly smoothly up to the top breeze marker after the 5th hoop). The kite settles into a happy high-sky glide with at most 24 reused paper confetti pieces and unlocks the next kite motif.
   - **Berdua:** two children take turns on one tablet (`Pemain 1` and `Pemain 2`), **2 short flights each** (target: **3 Pita Angin** per turn, or gentle height tiebreak). Whoever collects the most hoops wins softly; a tie is `"Seri! Langit kalian sama indahnya."` Both players celebrate warmly and the child's active profile unlocks the next kite motif.

**Two levels (`Pilih tingkat`)**
- **Santai** (default): wide ribbon hoops, helpful soft wind arrows pointing toward the next hoop, and very gentle cross-breezes.
- **Tantangan**: slightly narrower hoops and livelier shifting side-breezes that reward calm timing between pulling and releasing — still zero timer and zero loss state.

## Controls & accessibility
- **Pull & release (`Tarik & Lepas`)**: touch anywhere on the lower play area or the bamboo spool (`gelungan`) and drag down/back to pull, left/right to steer. Release to glide. Only the first finger controls the spool; extra fingers are ignored safely.
- **Accessible tap controls**: always provide clear, tactile pill buttons (`Kiri`, `Tarik`, `Ulur`, `Kanan`) with >= 48dp targets (`Tarik` >= 56dp/64dp primary feel) so children who cannot drag, or who use TalkBack or a keyboard, can fly the entire game easily.
- **Keyboard**: Left/Right arrows steer gently; Space/Enter pulls (`Tarik`); Down/Shift glides (`Ulur`); Tab reaches every button with a clear focus ring.
- **TalkBack**: announce the current target hoop, altitude, and breeze direction in calm Bahasa Indonesia. Every button has a plain Indonesian label. Never use colour alone to show the active hoop (pair with number, size, and dashed breeze ring).
- **Reduced motion**: when system animations are off, remove drifting cloud/tail sway and background wind streaks, replace confetti bursts with short fades, and let tap steps move the kite smoothly without rapid motion.
- **Text contrast**: at least 4.5:1 on cream surfaces and buttons. All layouts survive a 1.3 font scale on narrow 360dp phones, phone landscape, and 1024×768dp tablets.

## Art direction
Handmade clay and paper craft matching `Susun Batik`, `Congklak`, and `Engklek`: soft daylight from the top left, matte clay surfaces, rounded edges, warm natural colours, calm and tidy. No neon, no blur, no `RenderEffect`, no `RuntimeShader`, no video, no particle library, no emoji, and no stock icons.

**UI:** Cream surfaces `#FFF8F0`, text `#2D2A4A`, main button `#FFD54F` with lip `#E0AD24` and dark text. Fonts: **Sour Gummy** for headings, **Quicksand** for body text (both already in `res/font/`).

**Hard rule:** zero living beings with eyes, faces, mouths, hands, feet, or animals anywhere — no birds, no butterflies, no dragons, no fish eyes, no moon faces, no hands holding the spool.

## Images to create (`app/src/main/res/drawable-nodpi/lyg_*.webp`, total < 1.5 MB)
Start every prompt with: *Handmade clay and paper craft, photographed as a real miniature. Soft daylight from the top left, matte clay with gentle fingerprints and rounded edges, warm natural colours, calm and tidy. No people, no animals, no birds, no faces, no eyes, no hands, no text, no logo, no watermark.*

- `lyg_bg_land.webp` (1280 × 800): sunny Indonesian village meadow sky backdrop. Top 82% even soft pastel sky blue to warm cream horizon. Bottom 18% gentle rounded clay green hills and curved rice terrace steps.
- `lyg_bg_port.webp` (800 × 1280): vertical version of the meadow sky — airy sky across the middle 84%, soft clay hills along the bottom 12%, wispy cream clay cloud border at the top 6%.
- `lyg_bg_pantai_land.webp` (1280 × 800): calm golden-hour Indonesian beach sky — soft blue-to-peach horizon, gentle calm teal sea strip and pale sand dune along the bottom 16%.
- `lyg_bg_senja_land.webp` (1280 × 800): peaceful highland dusk sky — soft lavender-blue to warm apricot horizon, layered clay hills at the bottom 18%.
- `lyg_cloud_soft.webp` (256 × 128, transparent): puffy cream-white matte clay cloud, smooth rounded bumps, no face.
- `lyg_spool.webp` (256 × 256, transparent): handmade bamboo kite spool (*gelungan*) neatly wrapped with cream cotton string (*kenur*), no hands.
- `lyg_ring_pita.webp` (192 × 192, transparent): circular woven-bamboo and sunny-yellow/coral paper ribbon hoop (*pita angin*) seen straight on, hollow centre, small paper ribbon tails at bottom.
- `lyg_pinwheel.webp` (192 × 192, transparent): small four-blade origami paper pinwheel (*kincir angin*) in warm gold, teal, and cream with a plain round wooden peg centre.
- `lyg_tile.webp` (512 × 512): Studio tile — tilted diamond coral-red and cream paper-and-bamboo kite (*layangan wajik*) with two tiny triangular paper tail bows beside a miniature bamboo spool on a pale sky-blue clay plaque.

Inspect every image at full size. Reject and regenerate if any face, eye, mouth, hand, foot, bird, or animal appears.

## Performance: 1–2 GB RAM Android 7 tablets
- Target 60 FPS on Android 7.
- Zero per-frame recomposition: keep live kite physics and draw state in a non-Snapshot holder (or `mutableLongStateOf` frame trigger read **only** inside `Canvas` / `drawBehind`).
- Tick `withFrameNanos` **only** while actively flying; stop immediately on Start, Finished, Collection, or paused lifecycle.
- Bake each `(shape, motif)` kite sprite once into an offscreen `Bitmap`, cap decoded background bitmap sizes safely, and reuse a fixed pool of dust/breeze puffs (max 12) and confetti pieces (max 24).
- No network, no storage, no audio playback, no permissions inside `com.example.games.layangan`.

## Text (Bahasa Indonesia, child-friendly, EYD V compliant)
- Title: `"Layangan"`
- Start: `"Main dengan siapa?"`, `"Sendiri"`, `"Berdua"`
- Shape: `"Pilih layangan"`, `"Wajik"`, `"Bulan"`, `"Kolope"`
- Sky: `"Pilih langit"`, `"Padang Rumput"`, `"Pantai Sore"`, `"Bukit Senja"`
- Level: `"Pilih tingkat"`, `"Santai"`, `"Tantangan"`
- First hints (shown once each):
  - Pull: `"Tarik gulungan ke bawah untuk naik."`
  - Release: `"Lepas pelan supaya melayang."`
  - Hoop: `"Arahkan layangan lewat pita angin."`
- Turns: `"Giliran Pemain 1"`, `"Giliran Pemain 2"`
- Controls: `"Kiri"`, `"Tarik"`, `"Ulur"`, `"Kanan"`
- Status pills: `"{n} m"`, `"Pita {a}/{b}"`
- Gentle feedback: `"Angin lembut!"`, `"Masuk pita angin!"`, `"Hampir! Geser sedikit lagi."`
- Finished:
  - Sendiri: `"Hebat! Layanganmu terbang tinggi."`
  - Berdua win: `"Pemain {n} unggul! Langit kalian seru."`
  - Berdua draw: `"Seri! Langit kalian sama indahnya."`
  - New motif: `"Motif baru terbuka: {name}"`
- Collection: `"Koleksi Layangan"`, `"Belum terbuka"`, `"Pakai"`, `"Dipakai"`
- Motif names: `"Merah Krem"`, `"Biru Ombak"`, `"Hijau Pandan"`, `"Kuning Surya"`, `"Daun Kolope"`, `"Pelangi Senja"`
- Buttons: `"Main"`, `"Lihat Koleksi"`, `"Selesai"`
- Back label: `"Kembali"`
- Ticket / limit gate: `"Besok kamu bisa main lagi, ya."`, `"Kumpulkan tiket main dulu, ya."`

## Structure & Haho Learn integration
- Package: `com.example.games.layangan`. Resources prefix: `lyg_`.
- Entry point:
```kotlin
@Composable
fun LayanganGame(
    save: LayanganSave,
    onSave: (LayanganSave) -> Unit,
    onGameFinished: () -> Unit,
    onExit: () -> Unit,
    onSound: (LayanganSound) -> Unit, // PULL, RELEASE, HOOP, HUM, CLOUD, FINISH
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    canStartRound: Boolean = true,
    onRoundStarted: () -> Unit = {},
    startInCollection: Boolean = false,
    dailyLimitReached: Boolean = false
)
```
- Pure Kotlin deterministic engine `LayanganEngine.kt` with zero Android/Compose imports and seeded randomness.
- `LayanganSave.kt` uses `org.json` only; damaged JSON always returns a safe default save, never a crash.
- Thin host `app/src/main/java/com/example/ui/screens/LayanganHost.kt` keyed by `childCloudKey`, connected to `ClaySoundEffects` and `isReducedMotionEnabled()`.
- Shared play tickets in `HahoViewModel.kt` (`play_tickets_*` and `susun_batik_limit_*`, preserved for existing children) plus separate parent switch `"Main Layangan"` (`layangan_on_*`) in `ParentDashboardSections.kt` / `ParentDashboardScreen.kt`.
- Add `AppScreen.LAYANGAN` and one `StudioBigTile` in `StudioRoom` (`SchoolbagHome.kt`): title `"Layangan"`, description `"Tarik benang, naik ke awan"`, picture `lyg_tile`.
- Never bump `versionCode`/`versionName`, never change `applicationId`, signing key, or Firebase project, never run `./gradlew clean`.
