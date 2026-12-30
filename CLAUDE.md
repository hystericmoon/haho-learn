# Haho Learn

Learning app for Indonesian primary-school kids (SD), following Kurikulum Merdeka (CP 046/H/KR/2025; Religion: BKPDM 020/2026). Android, Kotlin + Jetpack Compose.

## Decisions
- Android 7.0+ (minSdk 24), tablet landscape first, phone later: the target device is an old tablet.
- Native Kotlin + Compose: no cross-platform framework minimum holding back old hardware.
- Offline-first core: curriculum ships as JSON in `app/src/main/assets/content/`. Cloud is optional on top: Firebase Auth + Firestore sync, Gemini TTS via Firebase AI Logic (falls back to device TTS), APK self-update from GitHub Releases.
- 1–2 GB RAM, weak GPU: static styling, at most one looping animation per screen; raster WebP for illustrations, VectorDrawable only for icons.
- Hard rule: no living being (human or animal) has eyes or facial features, in any asset, icon, drawn component or generated image. Reject and regenerate, never retouch.
- The Haho boy (owner's choice, 2026-12) is the only person in the app: named Haho, 3D, put together in code from pre-rendered pieces (`docs/hari-ini/`), fully blank face, no fingers. Feelings by body only, always with a word next to them. Every other picture stays objects and plants.
- UI copy in Bahasa Indonesia, child-friendly; no jargon such as "APK" in kid- or parent-facing text.
- Every question traces to a CP element via `cp_ref`; math answers are verified by code, never by the generator alone.
- Signing key and `applicationId` (`com.aistudio.haholearn.kmdrtx`) stay as they are: changing either breaks in-place updates for installed copies. The Firebase project and Firestore database id were created by AI Studio and are live; keep them.

## Commands
- Unit tests: `./gradlew :app:testDebugUnitTest`
- Debug APK: `./gradlew :app:assembleDebug`
- Content check (all subjects, loader shape): `python3 scripts/verify_content.py`
- Math answer check (old table + per-item `check` field): `python3 scripts/verify_math_curriculum.py`; expression self-test: `python3 scripts/verify_math_curriculum.py --selftest`
- Content coverage gates (matematika + bindonesia gated, others warn; `--subject <name>` filter): `python3 scripts/check_coverage.py`
- Bahasa check: `python3 scripts/periksa_bahasa.py`
- UI audit (10 device sizes, PNG + report.json, ~5 min): `HAHO_UI_AUDIT=1 HAHO_UI_AUDIT_OUT=/tmp/ui-audit ./gradlew :app:testDebugUnitTest --tests com.example.ui.UiAuditTest`
- Firestore rules test: `firebase emulators:exec --only firestore "node --test firestore.test.js"`
- Release: bump `versionCode`/`versionName` in `app/build.gradle.kts` and `manifest.json` (the app reads it for updates), push to `main`; CI builds and publishes to GitHub Releases. A push without a new version is built but not published.
- Website (`website/`, Three.js, hosted on Vercel from `main` via `website/vercel.json`, Vercel Root Directory = `website`): `cd website && npm ci && npm run build && npm test`; preview `npm start`; `npm run posters` after changing the opening scene; video export: `node scripts/video.mjs <wide|tall> out.mp4`
- Walkthrough video (`docs/video/haho-learn-tour.mp4`, Blender + app screens): see `docs/video/tour/README.md`

## Pointers
- `docs/plan.md`: phases, locked decisions, done criteria
- `docs/curriculum-spec.md`: content format, sources, quality gates
- `docs/assets.md`: image list and Nano Banana prompts
- Design: https://claude.ai/artifact/CNpm5vrT1uWqBLTVpistQt (direction B "Ransel Stiker"; tablet boards are the source of truth)
- `refs/`: screenshots and bug evidence
- Tracker: docs/progress.md
