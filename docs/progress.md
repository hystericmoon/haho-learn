# Progress

Last updated: 2026-12-10

## Next up
1. Merge PR #1 (publishes v1.4 to installed tablets). After the update, a family whose child is on two tablets sees that child twice once: each device gets its own random cloud key (`CloudKeys`). Delete the duplicate in the parent area.
2. Gemini voice: release the new App Check key. Cause (2026-12-10): the old reCAPTCHA key `6LdfNEMu…` did not allow apps installed outside the Play Store, and that setting cannot be changed on an existing key. New Android key `6LfC7kMu…` ("Haho Learn Android (non-Play)", package `com.aistudio.haholearn.kmdrtx`, non-Play Store apps on) is created, registered in Firebase App Check, and set in `recaptcha_site_key`. Until tablets install the next release, Gemini voice stays on the device-voice fallback. After the update, check "Suara Gemini" in the parent area. Free tier: 10,000 reCAPTCHA assessments per month (Spark plan, no billing account).
3. On the real Samsung Tab S2 (Android 7, 1024×768dp): cold start < 3 s, no jank on practice, TalkBack pass on Home → Practice → Feedback, Fase A option audio.
4. Remaining "text_clipped" audit items (34) are intended ellipsis on phones (home card chips, reading/create headers) and 2-line CP descriptions in the parent area.

First prompt to type:
> Read docs/progress.md. Here is the "Suara Gemini" reason from the parent area and my Firebase App Check console screenshots: <paste>. Finish the Gemini voice fix.

## History
- 2026-12-10: Gemini voice cause found and fixed in the console: new reCAPTCHA Android key that allows non-Play Store installs, registered in Firebase App Check and in `firebase_config.xml`.
- 2026-12-10: Cut-off text. Audit heuristic fixed (`UiAuditTest`: line width is right minus left, centred text no longer flagged): text_clipped 114 → 34. Real cuts on narrow phones fixed: practice topic title and Home subject name and "Area Orang Tua" may wrap to 2 lines; phonics mic and "Sudah Ucapkan" buttons stack below 400dp. Nothing was cut on the Tab S2.
- 2026-12-10: Deleting a child now also deletes its cloud progress and mastery docs (child doc last). The cloud key is stored as "pending delete" before the local delete, so sync snapshots cannot bring the child back; failed deletes retry at the next sign-in sync. Known limit: another device that still has the deleted child locally can push it back on its next full sync.
- 2026-12-10: UI fixes from the audit, tuned for the Samsung Tab S2 (1024×768dp, audit devices `tabs2-land`, `tabs2`). Shared `HahoLayout` classes (`ui/components/WindowLayout.kt`); practice: 2×2 answer tiles ≥120dp on landscape tablets, one 720dp column on portrait, 72dp Periksa/Lanjut, scaled math visuals, large feedback; answer reveal with icon + text (not colour alone); 48dp targets; contrast fixes; CP codes hidden from kids; "Peta Misi"/"Semua Materi" toggle with icons; tablet type scale (body 16sp); reading and phonics tablet layouts; Fase A option audio; parent area two columns only on landscape tablets; Home on portrait tablets uses the bottom-nav hub like phones; PIN keypad fits 360×640 without scrolling. Cloud sync: random per-child `cloudKey` (Room v7, `MIGRATION_6_7`), legacy docs imported once on blank devices, never deleted. Audit (12 sizes × 19 renders): targets under 48dp 342 → 40, clipped texts 188 → 114 (most remaining are partly scrolled-off rows or intended 2-line ellipsis), AA contrast failures 2 → 0. Report: https://claude.ai/artifact/W8htibZmyLcCpdXxX1AFJ8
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
