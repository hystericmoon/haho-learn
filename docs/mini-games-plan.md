# Mini games plan

Full plan with playable sketches (private): https://claude.ai/artifact/Afov3BAF9cAe13KAGycnpZ

## Order
1. Susun Batik (owner builds it in Google AI Studio from `docs/prompts/susun-batik/PROMPT.md`)
2. Congklak
3. Layangan, after a speed test on the old tablet
4. Then Engklek, Dam-daman, Kelereng, Bola Bekel

Other ideas: Layar Nusantara, Jalur Air, Warung Haho.

## Play tickets
- One ticket for finishing the daily mission or a new topic. At most two a day.
- Finishing counts, not the score. Stars are never spent.
- Parents get an on/off switch and a daily limit.

## After the owner pushes Susun Batik to `main`
AI Studio builds the game inside Haho Learn and the owner pushes it to `main`. Compare that push with the commit before it. Expected: package `com.example.games.susunbatik`, `batik_*` resources, tests, one host file, and small edits for `AppScreen` and the Studio tile. Question anything else, above all Gradle, signing, Firebase, `.github/`, version numbers and lesson content.

Check: no eyes or faces in any image, the 500-round bot test, no network or storage code in the game, WebP sizes, and dragging on the old tablet.

Where it connects (line numbers from v1.27):
- Screens: `AppScreen` in `HahoViewModel.kt:81`; branches in `MainActivity.kt` ~473–484 and `HahoViewModel.kt` ~494 and ~2615
- Studio entry: `StudioRoom` in `SchoolbagHome.kt:2450` (2×2 grid of `StudioBigTile`)
- Tickets: daily mission completion in `HahoViewModel.kt:2919–2926`
- After a lesson: `SessionCompleteView` in `PracticeScreen.kt:1471`
- Parent switch: `ParentQuickSettingsCard` in `ParentDashboardSections.kt:1742`
- Save per child: `child.cloudKey`
- Sound: `com.example.audio.ClaySoundEffects`; reduced motion: `isReducedMotionEnabled()` in `PaperCraftBuddies.kt:63`

Do fixes, play tickets and the parent switch on a new branch and PR. Release only when the owner says so: raising the version number publishes the update.
