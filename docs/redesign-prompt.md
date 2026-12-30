# Haho Learn — Final Google AI Studio & Nano Banana 3 Master Prompt

> [!TIP]
> **Best result in Google AI Studio:** Attach or reference the 3 final studio mockups right in this repo (`refs/redesign/login-tablet.jpg`, `refs/redesign/home-tablet.jpg`, and `refs/redesign/phone-screens.jpg`) alongside **Block 1** below so Google AI Studio matches every color, proportion, and feeling pixel-for-pixel!

---

## Block 1 — Copy-Paste Master Prompt for Google AI Studio

Paste this entire block into **Google AI Studio** after pulling `main` (`v1.5.1`):

````markdown
You are a world-renowned indie design studio Art Director & Senior Jetpack Compose Engineer rebuilding the entire visual design of **Haho Learn** — an offline-first Android learning app (Kotlin + Jetpack Compose) for Indonesian primary-school kids (SD Kelas 1–6) and their parents.

Rebuild **EVERY SINGLE SCREEN** — from the Login screen to the Parent Dashboard — with unmistakable, artsy, joyful, ultra-fast studio character inspired by:
- **Layout & Craft:** Exploring Prespa (full-bleed illustrated river/island worlds), MY STELLA (crisp white top bar with 5-color stripe + sunny yellow hero band), Limbus Studio Electro (Bauhaus circular controls, clean white practice workspace, zero clutter).
- **Color Palette:** Chicago Montessori (bold full-bleed aqua/terracotta/marigold blocks with sharp solid-black buttons) + Bunky (periwinkle, tangerine orange, chartreuse lime pops, warm cream & blush peach).

---

### 1. HARD NON-NEGOTIABLES (DO NOT BREAK)
1. **100% INANIMATE / SALAFUS SALEH COMPLIANT (ZERO EXCEPTIONS):**
   - Absolutely **ZERO humans, ZERO animals, ZERO birds, ZERO fish, ZERO dragons/dinosaurs, ZERO musical instruments**, and **ZERO eyes, mouths, or faces drawn on objects**.
   - **One exception since 2026-12-30 (owner's choice):** the Haho boy, flat, fully blank face, no fingers. See `.claude/rules/ui.md`.
   - Replace the old `KomoMascot` dragon completely with our new 100% inanimate studio brand world: **the yellow wooden/origami paper boat, Montessori wooden stacking rings, geometric craft blocks, open storybooks, botanical plants, and paper-cut stars**.
2. **Keep All App Logic Intact:** Preserve `HahoViewModel`, Room v8 database, Firebase Auth + Firestore sync, `AppUpdateManager`, `VoicePackManager`, `IndonesianTtsSpeaker`, `network_security_config.xml`, `applicationId`, signing config, `manifest.json`, and all curriculum JSON loaders.
3. **Ultra-Light & Blazing Fast on Samsung Galaxy Tab S2 (Android 7.0, 1–2 GB RAM, weak GPU):**
   - ZERO `Modifier.blur`, ZERO heavy soft drop shadows, ZERO expensive gradients.
   - Use crisp flat color blocks, pure pill geometry, `1.5dp` crisp borders, subtle solid hard-offset shadows (`3dp`), and compact **WebP** drawables for illustrations.
   - At most **1 lightweight animation per screen** (instant `120ms` press response, no jittery loops).
4. **Responsive on Both Devices:**
   - **Samsung Galaxy Tab S2** (`1024×768dp` landscape primary, `768×1024dp` portrait)
   - **Samsung Galaxy A55** (`390×844dp` phone portrait)
   - Respect `HahoLayout` (`WindowLayout.kt`), safe-area insets, and `>= 48dp` touch targets (`>= 64dp` for kid primary actions).
5. **Language & Accessibility:**
   - All kid- and parent-facing text in warm, natural **Bahasa Indonesia** (zero jargon: no "APK", "GitHub", "CP", "Firebase", "sync").
   - WCAG AA contrast everywhere; never rely on color alone for right/wrong feedback (always pair color + icon + clear text).
   - Fase A screens must remain usable by audio + visual cues alone.

---

### 2. TYPOGRAPHY, COLOR & CRAFT FLOOR (`ui/theme/`)

#### Fonts (`app/src/main/res/font/` + `Type.kt`)
Download & self-host these two Google Fonts offline in `app/src/main/res/font/` (never fall back to system sans for display headings):
- **Primary Logo & Display Headings:** **Sour Gummy** (`Bold` / `Black`) — playful, chunky, hand-crafted rounded display font.
  - **STRICT COLOR RULE:** Always render `"Haho Learn"` and all headings in **ONE plain single solid color** (`#13365A` Deep Navy or `#111315` Jet Black on light surfaces; `#FFFFFF` pure white on dark/rich cards). **NEVER mix multiple rainbow colors inside one word or title!**
  - **Optical Tracking & Leading:** Tighten large display headings (`-0.5sp` to `-0.8sp` tracking, tight `1.1×` line height). Never use one fixed tracking across all sizes.
- **Secondary / Tagline / Body / Buttons / UI:** **Quicksand** (`Medium` / `SemiBold` / `Bold`) — crisp, airy, warm rounded sans-serif with `0sp` body tracking, generous `1.5×` line height (`1.55×` on Reading passages), slight `+0.2sp` on tiny labels, and `fontFeatureSettings = "tnum"` (`tabular-nums`) on all numbers, scores, stars, and progress counters.
- **Arabic:** Keep `ArabicText.kt` large, crisp, and RTL with generous line height.

#### Exact Color Palette (`Color.kt`)
- **Canvases & Neutrals:**
  - `CanvasWhite = #FFFFFF` (crisp navbar, Practice workspace, clean cards)
  - `CanvasCream = #FEF9EB` (warm Home & Question card backdrop)
  - `CanvasParent = #F6F7FA` (calm adult backdrop for Parent PIN & Dashboard)
  - `InkNavy = #13365A` (primary brand ink for headings, logo, body — high contrast!)
  - `InkBlack = #111315` (sharp high-contrast solid pill buttons & active controls)
  - `InkMuted = #546170` (secondary metadata on light surfaces only, >= 5.5:1 contrast)
  - `BorderWarm = #E6DFD1` (`1.5dp` warm sand border)
  - `BorderNavy = #13365A` (`2dp` crisp flat border for tactile pills & tiles)
- **Vibrant Studio Color Blocks:**
  - `AquaPrimary = #74C0C0` (Seafoam light `#A8DFDC`) — Login world, Matematika card, selected tiles
  - `TerracottaCoral = #CE4841` — Bahasa Indonesia card, warm accents
  - `BunkyTangerine = #EB7940` — Primary friendly action pills (`Masuk dengan Google`, fraction highlights)
  - `SunnyYellow = #FED84F` — Home hero band
  - `MarigoldAmber = #F6AA3D` — Stars, audio speaker button, IPAS card
  - `PeriwinkleBlue = #5C72C0` — Child pill, Bahasa Arab card, progress bars, map active node
  - `ChartreuseLime = #DDE062` — Energetic celebration banner (`Hebat sekali!`), playful badges & map hills
  - `BlushPeach = #F5C5A8` — Soft shoreline / warm secondary accents

#### Studio Craft Floor & Tactile Motion Rules (Non-Negotiable Polish)
- **Surface Mode Discipline:**
  - *Experience mode* (Login, Adventure Map): illustrated world leads from pixel one; UI chrome recedes.
  - *Operate mode* (Home, Practice, Parent Dashboard): instant scanability, generous spacing, zero visual noise.
  - *Read mode* (Reading Screen): centered `maxWidth = 680dp` reading column (`55–65ch` measure), zero competing chrome.
- **Strict Bans (Never Ship These):**
  - **NO eyebrow/kicker labels above headings** (e.g., no `"LANJUTKAN MISI"` above `"Pecahan Sederhana"` — let the heading carry its own weight!).
  - **NO nested cards** (never put a bordered card inside another card).
  - **NO neutral gray text on colored blocks** — on Aqua, Terracotta, Periwinkle, or Yellow surfaces, tint secondary text from `#13365A` or `#FFFFFF` (high contrast), never muddy gray.
  - **NO emoji or Unicode glyphs as icons** — use one uniform drawn VectorDrawable / Material Rounded icon set everywhere.
  - **NO default unstyled Android chrome** — theme text selection handles, focus rings, and overscroll colors from the palette.
- **Tactile Press & Fluid Motion (Compose + Tab S2 60fps):**
  - **Respond on touch-down, never wait for release:** Use `MutableInteractionSource` + `collectIsPressedAsState()` on every button/tile (`graphicsLayer { scaleX = 0.97f; scaleY = 0.97f; translationY = ... }` over `120ms` using strong ease-out `CubicBezierEasing(0.23f, 1f, 0.32f, 1f)`).
  - **Frequency-gated speed:** High-frequency actions (keypad taps, rapid answer taps) stay instant (`0–120ms`, zero sluggish transitions). Sheets/feedback banners enter in `220–260ms` ease-out and **exit faster** (`160ms`).
  - **Never animate from `scale = 0f`:** Popovers, badges, and celebration banners enter from `scale = 0.95f` + `alpha = 0f` → `1f` via `graphicsLayer` (compositor-only, zero layout recalculation).
  - **Interruptible physics:** Never lock out taps during transitions; use critically damped `spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow)` for movement and subtle `dampingRatio = 0.8f` ONLY on celebratory reveals.
  - **Multimodal harmony:** Fire visual state change, audio clip, and subtle `HapticFeedbackType` on the **exact same frame**.
  - **Reduced motion:** Respect Android's animator duration scale (`== 0f` → short opacity cross-fade, zero movement).
  - **Complete states:** Design intentional Loading, Empty, Offline, Error, Disabled, and Long-Name states on every screen.

#### Signature Reusable Primitives (`ui/components/`)
- **`FiveColorStripe`**: Signature `4dp` thin full-width horizontal segmented color bar (`#74C0C0` | `#CE4841` | `#F6AA3D` | `#5C72C0` | `#DDE062`) right underneath the crisp white top bar on Home and Parent screens.
- **`HahoPillButton`**: Full pill (`CircleShape`), instant press-down (`scale 0.97f`, `120ms` ease-out), crisp `2dp` `#13365A` outline + subtle `3dp` solid `#13365A` bottom lip (or solid `#111315` Jet Black pill with white Quicksand SemiBold text).
- **`HahoColorBlockCard`**: Bold flat color-blocked rounded card (`24dp` radius) with crisp geometric white/cream icon and sharp solid black pill CTA at the bottom.
- **`HahoIconCircle`**: Limbus-style circular (`48dp–56dp`) flat colored button (Jet Black for Back, Marigold `#F6AA3D` for Audio, White with navy border for utility).

---

### 3. PAGE-BY-PAGE ART DIRECTION (REBUILD ALL 13 SCREENS)

1. **Login / Welcome Screen (`ui/auth/AuthScreen.kt`) — COMPLETE OVERHAUL:**
   - Full-bleed flat editorial cut-paper illustration (`ill_login_world`, Prespa style): sunlit aqua river (`#74C0C0`/`#A8DFDC`), warm cream sandbars (`#FEF9EB`), soft blush peach hills (`#F5C5A8`), chartreuse botanical tufts (`#DDE062`), floating cut-paper clouds, yellow wooden boat, Montessori stacking rings, open geometric storybooks, and wooden blocks — 100% inanimate!
   - Top corners: clean flat pill badges — left: `Belajar Offline` (`#DDE062`) + `8 Pelajaran` (`#F6AA3D`); right: `Aman untuk Anak` (`#FFFFFF`).
   - Center hero (generous open aqua sky space):
     - **"Haho Learn"** in **Sour Gummy Bold/Black**, **plain solid Deep Navy `#13365A`** (NEVER multi-color!).
     - **"Belajar seru setiap hari"** in **Quicksand Medium**, `#13365A`.
     - Tactile pill button **"Masuk dengan Google"** in `#EB7940` Bunky Tangerine with `#13365A` crisp outline/bottom lip and white Quicksand text.
     - Tactile pill button **"Lanjut tanpa masuk"** in `#FFFFFF` Pure White with `#13365A` outline/bottom lip and `#13365A` text.
   - Works seamlessly on both Tab S2 landscape and Galaxy A55 portrait (keeps center stack comfortably above the bottom shoreline toys).

2. **Grade & Child Setup (`GradePickerScreen.kt`, `ChildProfileSheet.kt`):**
   - Warm cream canvas (`#FEF9EB`) with crisp white card.
   - Sour Gummy solid-navy title + clean Quicksand inputs.
   - Faceless geometric emblem avatar picker (wooden star, paper boat, origami diamond, leaf, compass, geometric arch — ZERO animals/faces!).
   - Playful 2×3 color-blocked grade tiles (`Kelas 1`–`Kelas 6`) cycling through Aqua, Marigold, Periwinkle, Terracotta, Chartreuse, and Peach, with a bold `#111315` pill button `"Mulai Belajar →"`.

3. **Home Screen — Tablet Landscape (`HomeScreen.kt`) & Phone Portrait (`HomeMobileHubs.kt`):**
   - **Top Bar:** Pure crisp white (`#FFFFFF`) with the signature **`FiveColorStripe`** (`4dp`) across the bottom edge.
     - Left: Minimalist 4-shape geometric Bauhaus mark + **"Haho Learn"** in plain solid `#13365A` **Sour Gummy**.
     - Center: Periwinkle pill (`#5C72C0`) `"Nama · Kelas X"` (tap to switch/add child) + Marigold pill (`#F6AA3D`) `"120 Bintang"`.
     - Right: Solid Jet Black pill (`#111315`) `"Area Orang Tua"` with white padlock icon.
   - **Hero Mission Banner (on `#FEF9EB` cream canvas):** Full-width **Sunny Yellow `#FED84F`** rounded card (`28dp` radius) — Left: bold **Sour Gummy** solid `#13365A` topic title (NO eyebrow kicker above it!), crisp horizontal progress bar, and solid Jet Black pill `"Mulai Belajar →"`. Right: crisp flat cut-paper illustration of Montessori stacking rings, geometric blocks, and our white/periwinkle origami paper boat (`ill_home_hero`).
   - **Subject Grid (Chicago Montessori Color-Block Style):**
     - **Tab S2 Landscape:** Bold 4-column (or wrapping) flat color-blocked subject cards (`Matematika` `#74C0C0`, `Bahasa Indonesia` `#CE4841`, `Bahasa Arab` `#5C72C0` when enabled, `IPAS` `#F6AA3D`, `Pancasila`, `B. Inggris`, `PAI`, `Seni`), each with a crisp geometric icon and sharp solid black `"Buka"` pill. Clean `"Peta Misi"` / `"Semua Materi"` pill switcher when inside a subject.
     - **Galaxy A55 Portrait:** Compact white top bar + 5-color stripe, full-width Sunny Yellow hero card, 2-column vibrant color-blocked subject cards, and a crisp clean bottom navigation bar (`Belajar`, `Peta`, `Orang Tua`).

4. **Adventure Map (`AdventureMapView.kt`):**
   - Full-bleed **Exploring Prespa** flat illustrated aqua river & warm cream island world (`ill_map_bg`, strictly 100% inanimate: yellow paper boat, wooden signposts, blooming geometric flowers, chartreuse hills, white clouds).
   - Floating pure white pill header at top (`"Peta Misi · Matematika"`) crowned with a mini `FiveColorStripe`.
   - Winding dotted cream path connecting bold circular milestone nodes (`56dp–64dp`): Completed = `#F6AA3D` / `#EB7940` with crisp white star; Active = larger `#5C72C0` Periwinkle ring with white origami paper-boat emblem; Locked = clean dashed white circle.

5. **Practice Screen (`PracticeScreen.kt`, `MathManipulatives.kt`):**
   - Pure crisp white canvas (`#FFFFFF`) — Limbus Studio Electro clarity!
   - Top bar: circular solid black Back button (`HahoIconCircle`), chunky two-tone rounded progress pill (`#5C72C0` + `#DDE062`), circular `#F6AA3D` Marigold Audio button.
   - Question Card: rounded `#FEF9EB` warm cream card with `2dp` `#13365A` border + crisp bottom lip. Inside: crisp wooden-block `MathManipulatives` colored in `#EB7940`, `#F5C5A8`, `#74C0C0`, `#5C72C0` + bold `#13365A` question text.
   - Answer Area: 2×2 big tactile tiles (`>= 120dp` tall on Tab S2 landscape, roomy on phone) with `2dp` `#13365A` border and subtle lip. Selected/correct tile pops into full `#74C0C0` Aqua with a solid `#13365A` checkmark circle; retry highlights in `#CE4841` with retry icon (never color alone!). Custom math/spelling keypad styled as crisp tactile pills (keeping `/`, `,`, `spasi` keys).
   - **Celebration / Feedback Bar:** Full-bleed energetic **Chartreuse Lime `#DDE062`** bottom strip for correct answers (with flat geometric confetti dots, bold `#111315` Sour Gummy `"Hebat sekali!"`, and solid black `"Lanjut"` pill) or warm `#F5C5A8` Blush Peach strip for gentle retry (`"Coba lagi yuk!"`).

6. **Reading (`ReadingScreen.kt`, `StorySceneBanner.kt`) & Scenario (`ScenarioScreen.kt`):**
   - Top 16:9 rounded matte cut-paper **Nano Banana 3** storybook landscape banner (Indonesian sawah, sunlit classroom, cozy home, mosque courtyard, beach boat — strictly ZERO people/animals!).
   - Spacious `#FEF9EB` reading card (`maxWidth = 720dp` on tablet) with comfortable `19sp` Quicksand text, generous line height, warm `#F6AA3D` Marigold `"Dengarkan Cerita"` pill button, and solid black `"Lanjut ke Pertanyaan"` button.

7. **Phonics (`PhonicsScreen.kt`) & Create/Reflect (`CreateReflectScreen.kt`):**
   - **Phonics:** Oversized crisp color-blocked syllable tiles on pure white canvas, circular Marigold play / slow-play buttons and mic / `"Sudah Ucapkan"` pills (stacked cleanly below `400dp`).
   - **Create & Reflect:** Clean warm-cream notebook card with generous writing/choice space and Chartreuse Lime completion banner.

8. **Parent PIN Gate (`ParentPinGateScreen.kt`) & Parent Dashboard (`ParentDashboardScreen.kt`, `ParentDashboardSections.kt`, `VoicePackCard.kt`, `AutoUpdateCard.kt`, `VoiceSettingsCard.kt`):**
   - Shifts cleanly into calm **`CanvasParent` (`#F6F7FA`)** with a white header + slim **`FiveColorStripe`** so parents immediately feel the grown-up polish.
   - **PIN Gate:** Centered crisp white card, minimalist padlock icon, 4 clean PIN dots, circular tactile keypad that fits `360×640dp` without scrolling.
   - **Dashboard:** Two balanced columns on Tab S2 landscape, single column on A55 portrait. Pure white cards (`1dp` cool border, `20dp` radius, zero cartoon shadows), clean Quicksand `tabular-nums` stats, child profile list with **Bahasa Arab** toggle switch, and unified refined cards for **Suara Pelajaran**, **Pembaruan Aplikasi**, and **Akun & Keamanan**.

---

### 4. EXECUTION ORDER
Build cleanly in 4 passes so everything compiles with zero warnings and zero broken tests:
1. **Pass 1:** Bundle `Sour Gummy` + `Quicksand` fonts, update `ui/theme/` (`Color.kt`, `Theme.kt`, `Type.kt`) and `ui/components/` (`HahoComponents.kt`, `RanselModifiers.kt`, `KomoMascot.kt`, `StorySceneBanner.kt`).
2. **Pass 2:** `AuthScreen.kt`, `GradePickerScreen.kt`, `ChildProfileSheet.kt`, `HomeScreen.kt`, `HomeMobileHubs.kt`, `AdventureMapView.kt`.
3. **Pass 3:** `PracticeScreen.kt`, `MathManipulatives.kt`, `ReadingScreen.kt`, `PhonicsScreen.kt`, `ScenarioScreen.kt`, `CreateReflectScreen.kt`.
4. **Pass 4:** `ParentPinGateScreen.kt`, `ParentDashboardScreen.kt`, `ParentDashboardSections.kt`, `VoicePackCard.kt`, `AutoUpdateCard.kt`, `VoiceSettingsCard.kt`.

Start with **Pass 1** and **Pass 2** now!
````

---

## Block 2 — Nano Banana 3 Image Prompts (100% Inanimate!)

Generate these **8 high-impact illustrations** in **Nano Banana 3** (export PNG, then convert to lightweight WebP for `app/src/main/res/drawable-nodpi/`).

### Shared Style Prefix (Paste at the start of EVERY prompt)
> Flat editorial European and Japanese children's picture-book illustration in crisp cut-paper and subtle risograph print texture (inspired by Exploring Prespa and Bunky). Clean matte shapes, zero glossy 3D, zero harsh black comic outlines, zero text, zero letters. Exact palette: sunlit aqua #74C0C0, soft seafoam #A8DFDC, warm cream #FEF9EB, blush peach #F5C5A8, marigold yellow #F6AA3D, sunny yellow #FED84F, terracotta coral #CE4841, tangerine #EB7940, periwinkle blue #5C72C0, chartreuse lime #DDE062, deep navy #13365A. STRICT 100% INANIMATE RULE: ABSOLUTELY ZERO humans, ZERO animals, ZERO birds, ZERO fish, ZERO insects, ZERO musical instruments, and ZERO eyes, mouths, or faces drawn on objects.

| # | Drawable Name | Where It Goes | Prompt (append after Shared Style Prefix) |
| :--- | :--- | :--- | :--- |
| **1** | `ill_login_world` | **Login Screen** (full-bleed 4:3 background) | Wide 4:3 serene illustrated river shoreline scene framing a wide empty open aqua sky center (keep center 55% completely clear aqua #74C0C0/#A8DFDC for UI text and buttons). Soft paper clouds near top, warm cream sandbars and blush peach banks on left and right edges, a cheerful marigold wooden rowboat and Montessori stacking rings on bottom-left, open geometric storybooks and colorful wooden blocks on bottom-right, tiny chartreuse plants and simple wildflowers. |
| **2** | `ill_home_hero` | **Home Screen** (right side of Sunny Yellow hero card) | Spot illustration on pure solid #FED84F sunny yellow background: a cheerful cluster of colorful wooden Montessori stacking rings (#5C72C0, #CE4841, #74C0C0, #EB7940), simple geometric wooden arch and triangle blocks, and a crisp white-and-periwinkle folded origami paper boat resting beside them. Clean, balanced, airy. |
| **3** | `ill_map_bg` | **Adventure Map** (full-bleed vertical/landscape world) | Top-down illustrated archipelago map of winding sunlit aqua waterways (#74C0C0/#A8DFDC) weaving around warm cream sand islands (#FEF9EB) with soft chartreuse green hills (#DDE062), one tiny yellow paper boat floating in the water, small wooden trail signposts, minimal wildflowers, and white cut-paper clouds near top. Leave smooth open paths for UI milestone circles. |
| **4** | `ill_scene_classroom` | **Reading & Scenario** (16:9 banner) | Wide 16:9 storybook scene of a bright Indonesian primary-school classroom: slate-teal chalkboard, warm wooden desks, terracotta potted plant by a sunlit window, small red-and-white flag in corner, open colorful books. Completely empty of people or animals. |
| **5** | `ill_scene_sawah` | **Reading & Scenario** (16:9 banner) | Wide 16:9 storybook landscape of terraced Indonesian rice fields in chartreuse and seafoam greens, periwinkle-teal distant mountains, warm marigold morning sun, and a small wooden bamboo saung hut. |
| **6** | `ill_scene_mosque` | **Reading & Bahasa Arab** (16:9 banner) | Wide 16:9 peaceful sunlit mosque courtyard with graceful cream and periwinkle geometric arches, aqua-teal dome silhouette, palm leaves, and warm tiled stone floor under soft white clouds. |
| **7** | `ill_scene_home` | **Reading & Scenario** (16:9 banner) | Wide 16:9 cozy Indonesian family living room: warm woven rug in cream and peach, low wooden study table with open notebook and wooden pencil cup, sunlit window with green leaves outside. |
| **8** | `ill_scene_beach` | **Reading & Scenario** (16:9 banner) | Wide 16:9 cheerful Indonesian tropical shoreline: calm aqua sea waves, warm cream sandy beach, a colorful wooden fishing boat pulled onto the sand, green palm fronds, and bright marigold sun. |

---

## Block 3 — Bringing Your AI Studio Redesign Back Here

When you finish in Google AI Studio and push to GitHub (ideally on a branch like `redesign`):
1. Tell me **"Pull the redesign branch and check it"** — I will pull it here, convert your Nano Banana 3 PNGs into tiny WebP files (for fast Tab S2 RAM), and inspect every image to guarantee zero living beings or faces.
2. I will run all automated checks (`periksa_bahasa.py`, unit tests, and the 10-device `UiAuditTest` covering Tab S2 + Galaxy A55).
3. Once everything passes, we publish **v1.6** so both your Tab S2 and A55 update straight inside the app!
