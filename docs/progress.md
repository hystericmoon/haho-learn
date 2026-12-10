# Progress

Last updated: 2026-12-10

## Next up
1. Check whether Gemini voice works on the real tablet. Evidence: `refs/bugs/appcheck-token-invalid.jpg` ("Firebase App Check token is invalid" → falls back to device voice). Two suspects in `AppCheckInit.kt`: (a) the reCAPTCHA Enterprise key AI Studio provisioned may not allow the SHA-256 of the CI `debug.keystore`; (b) a device that once ran an AI Studio build keeps `harness_debug_token_received=true` and stays on the Debug provider with a token Firebase no longer accepts. The AI Studio "harness" debug-token path is dead code now that AI Studio is gone; remove it as part of the fix.
2. Fix the 2 warnings from `python3 scripts/periksa_bahasa.py`: "APK" in user-facing copy at `ui/HahoViewModel.kt:879` and `data/update/AppUpdateManager.kt:334`.
3. Check the plan's "Done means" items on the real Android 7 tablet: cold start < 3 s, no jank on the practice screen.

First prompt to type:
> Read docs/progress.md. Diagnose the App Check "token is invalid" error in the Gemini TTS path (see refs/bugs/appcheck-token-invalid.jpg) and tell me what to change in Firebase console vs code.

## History
- 2026-12-10: Moved from Google AI Studio to Claude Code. Docs moved out of `public/assets/aistudio/` into `CLAUDE.md` and `docs/`; AI Studio scaffolding removed (`metadata.json`, `firebase-blueprint.json`, template comments). Firebase project, applicationId and signing unchanged.
- v1.3 (b079a29): Gemini TTS streaming, on-device cache, prefetch of the next question.
- v1.2 (28fb277, f80487d): Play In-App Updates added, then replaced by APK self-update from GitHub Releases.
- v1.1 (05fbc98): version bump, cache-busting for update checks.
- 902e493: Gemini 3.1 Flash TTS via Firebase AI Logic + App Check.
- fc8e8cc: child-friendly Indonesian copy pass.
- 4fcffc3, ee0e678, 1589875, 2ca90a1: CI fixed (SDK 36, Gradle 9.3.1, web client id resolution). CI green since.
- ec16376: multi-profile support, audio pronunciation.
- 974d130: initial app: home, practice, phonics, reading, scenario, create+reflect, parent dashboard with PIN, curriculum JSON for 7 subjects (Fase A–C), math verifier.
