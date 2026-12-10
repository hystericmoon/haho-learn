# Plan

## Locked decisions
- Target: Android 7.0+ tablet (minSdk 24), landscape first, phone later.
- Stack: Kotlin + Jetpack Compose. Native, so the tablet is not stuck at a framework's minimum.
- Offline-first core: all curriculum + question content bundled as JSON in the app; learning works with no account and no network. Cloud is optional on top: Firebase Auth + Firestore sync (multi-profile, parent area), Gemini TTS via Firebase AI Logic (falls back to device TTS), APK self-update from GitHub Releases.
- ABIs: armeabi-v7a + arm64-v8a. Assume 1–2 GB RAM, weak GPU: static styling, one looping animation max per screen.
- Art: raster WebP @2x for illustrations, VectorDrawable only for icons (complex vectors are slow on old GPUs).
- Visual direction: B "Ransel Stiker" (thick #2A1B4A outlines, pastel fills, offset hard shadows, Fredoka).

## Order (design does NOT need to be finished first)
| Phase | Who | Output |
|---|---|---|
| 0a Curriculum data | Claude, autonomous | `app/src/main/assets/content/` JSON for Fase A–C, Matematika + B. Indonesia first (see curriculum-spec.md) |
| 0b Assets | Hosni (Nano Banana) | Character sheet + poses, scenes, stickers (see assets.md) |
| 0c Design tokens + components | Claude | Compose theme: colors, type, outline/shadow, Tile, Button, ProgressBar, FeedbackSheet |
| 1 Vertical slice | Claude | Home (tablet) + Matematika practice for one Fase, running on the real tablet |
| 2 Engines | Claude | drill (mastery), scenario (Pancasila), create+reflect (Seni portfolio), reading |
| 3 Parent area | Claude | PIN gate, progress per CP element, upcoming topics |
| 4 Expand | Claude | IPAS, Pancasila, Seni, B. Inggris, then phone layout |

Grade unknown: content covers all SD phases; the app asks the child's grade on first run and picks the phase.

## Done means
- Runs on the actual Android 7 tablet, cold start < 3 s, no jank on practice screen.
- Every question traces to a CP element via `cp_ref`.
- Math answers verified by code, never by the generator alone.
