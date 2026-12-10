# Progress

Last updated: 2026-12-10

## Next up
1. Gemini voice: "Firebase App Check token is invalid" (`refs/bugs/appcheck-token-invalid.jpg`). Code side done in v1.4 (fast fallback, kid-safe copy, parent diagnostic in Voice settings). Remaining is Firebase console: App Check → Apps → Android app `com.aistudio.haholearn.kmdrtx` must have the reCAPTCHA provider registered with the key in `res/values/firebase_config.xml`; in Google Cloud → reCAPTCHA, that key must be an Android key allowing package `com.aistudio.haholearn.kmdrtx`. Read the reason shown in the parent area to confirm.
2. UI audit decisions (report: https://claude.ai/artifact/W8htibZmyLcCpdXxX1AFJ8): (1) practice layout on landscape tablets, recommended big 2×2 answer tiles from 840dp; (2) portrait tablets stack in one column; (3) rename "Rihlah Ilmu"/"Daftar Topik", recommended "Peta Misi"/"Semua Materi" + icons; (4) cloud child ids, recommended random id per child + one-time migration. Also: which tablet (dp width) is the real target.
3. Check the plan's "Done means" items on the real Android 7 tablet: cold start < 3 s, no jank on the practice screen.

First prompt to type:
> Read docs/progress.md. Here is the "Suara Gemini" reason from the parent area and my Firebase App Check console screenshots: <paste>. Finish the Gemini voice fix.

## History
- 2026-12-10: Full check. Fixed 10 functional bugs (review scheduling, PBKDF2 PIN + lockout, random forgot-PIN challenge, topic load errors, update integrity + HTTPS-only, overlay reset on app update, cloud reset order, Firestore listener retry, Indonesian number answers, "APK"/"GitHub" copy). Added `scripts/verify_content.py` and the Robolectric UI audit (`UiAuditTest`, 10 sizes × 17 screens). Audit baseline: 342 targets < 48dp, 188 clipped texts, 0 unlabeled controls.
- v1.4: Gemini TTS App Check handling: 10-minute circuit breaker → device voice, one kid-safe notice, parent status row + "Coba lagi", AI Studio debug-token path removed.
- 2026-12-10: Moved from Google AI Studio to Claude Code. Docs moved out of `public/assets/aistudio/` into `CLAUDE.md` and `docs/`; AI Studio scaffolding removed (`metadata.json`, `firebase-blueprint.json`, template comments). Firebase project, applicationId and signing unchanged.
- v1.3 (b079a29): Gemini TTS streaming, on-device cache, prefetch of the next question.
- v1.2 (28fb277, f80487d): Play In-App Updates added, then replaced by APK self-update from GitHub Releases.
- v1.1 (05fbc98): version bump, cache-busting for update checks.
- 902e493: Gemini 3.1 Flash TTS via Firebase AI Logic + App Check.
- fc8e8cc: child-friendly Indonesian copy pass.
- 4fcffc3, ee0e678, 1589875, 2ca90a1: CI fixed (SDK 36, Gradle 9.3.1, web client id resolution). CI green since.
- ec16376: multi-profile support, audio pronunciation.
- 974d130: initial app: home, practice, phonics, reading, scenario, create+reflect, parent dashboard with PIN, curriculum JSON for 7 subjects (Fase A–C), math verifier.
