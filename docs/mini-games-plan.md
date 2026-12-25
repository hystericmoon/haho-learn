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

## Merging the Susun Batik ZIP
Treat the ZIP as untrusted: unzip it in an empty folder outside the repo and read it before copying. The ZIP is the whole Haho Learn project with the game added. Compare it with `main`, then take only package `com.example.games.susunbatik`, `batik_*` resources, its tests, the host file, and the small edits for `AppScreen` and the Studio tile. Do not take its Gradle files, `applicationId`, signing or Firebase setup.

Check: no eyes or faces in any image, the 500-round bot test, no network or storage code in the game, WebP sizes, and dragging on the old tablet.

Where it connects (line numbers from v1.27):
- Screens: `AppScreen` in `HahoViewModel.kt:81`; branches in `MainActivity.kt` ~473–484 and `HahoViewModel.kt` ~494 and ~2615
- Studio entry: `StudioRoom` in `SchoolbagHome.kt:2450` (2×2 grid of `StudioBigTile`)
- Tickets: daily mission completion in `HahoViewModel.kt:2919–2926`
- After a lesson: `SessionCompleteView` in `PracticeScreen.kt:1471`
- Parent switch: `ParentQuickSettingsCard` in `ParentDashboardSections.kt:1742`
- Save per child: `child.cloudKey`
- Sound: `com.example.audio.ClaySoundEffects`; reduced motion: `isReducedMotionEnabled()` in `PaperCraftBuddies.kt:63`

Use a new branch and PR. Merging app code to `main` publishes an update, so ask the owner first.
