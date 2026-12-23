# Voice pack (lesson voice, separate download)

The clips (Ogg Opus, `28,989` files, **`332.21 MB`** full / **`124.01 MB`** Kelas 1–2 + Core + Mengaji/Studio) are NOT in the APK. The app downloads them as a "voice pack" from a GitHub Release tagged `voice-pack`, so app updates stay small. Until the voice is downloaded, lessons work silently.

## Grade-based groups (backward-compatible)
- `voice-001..009.zip`, `voice-025.zip`, `voice-026.zip`, `voice-027.zip` (`group: "core"`, **`~124.0 MB`**): Kelas 1–2 (Fase A), Core (angka/phonics/adventure), Baina Yadaik, Bahasa Arab, Mengaji (incl. 141 `Orus` Qaidah single-letter tiles in `voice-026.zip` & 120 ID `&`→`dan` clips in `voice-027.zip`), and Studio.
- `voice-010..024.zip` (`group: "advanced"`, **`~208 MB`**): Kelas 3–6 (Fase B & C).
- Older app versions ignore the optional `group` field and download all packs cleanly. Newer builds let parents choose **Kelas 1–2 (Hemat)** or **Semua Kelas (Lengkap)** and upgrade anytime.

## Build the pack
1. Make the clips first (`docs/voice-clips.md`): `build/voice/clips/<key>.ogg` and `build/voice/texts.json`.
2. `python3 scripts/voice/make_pack.py` (option `--target-mb 15`).
3. Output in `build/voice/pack/`: `voice-001.zip`, `voice-002.zip`, ... (zip, STORED, about 15 MB each) and `voice-index.json`:
   `{"version": N, "packs": [{"name", "sha256", "bytes", "keys": [...]}]}`.

Incremental: run it again after more clips are made.
- Packs already in `build/voice/pack/` are never rebuilt (same bytes, same hash). Keep that folder.
- Only keys that are in no pack yet go into new packs (`voice-004.zip`, ...).
- Keys no longer in `texts.json` leave the index. The old zip stays; the app only unpacks keys the index names and deletes the rest.
- `version` goes up by one when anything changed.
- A clip that was re-made under the same key is NOT picked up. To replace it, delete its pack (and the index entry) and rebuild, or change the text.

## Publish (the script uploads nothing; run the printed command yourself)
First time (creates the release):
`gh release create voice-pack build/voice/pack/*.zip build/voice/pack/voice-index.json -R hystericmoon/haho-learn --title 'Voice pack' --notes 'Lesson voice clips'`

Later (add new files, replace the index):
`gh release upload voice-pack build/voice/pack/voice-00N.zip build/voice/pack/voice-index.json --clobber -R hystericmoon/haho-learn`

The app reads `https://github.com/hystericmoon/haho-learn/releases/download/voice-pack/voice-index.json` and `.../voice-pack/<name>.zip`. Upload new zips before the index, so no device sees an index that points to a missing file. The tag name `voice-pack` is fixed in the app (`VoicePackManager.BASE_URL`). It must not be the "latest" release: the app update check uses `releases/latest`, so mark it `--latest=false` (or make sure the newest app release is created after it).

## In the app
- `data/voice/VoicePackManager.kt`: fetch index, download missing packs (HTTP Range resume, SHA-256 check), unzip to `filesDir/voice/<key>.ogg`, delete clips not in the index, remember installed packs (name + hash). Works on API 24, uses only OkHttp and `java.util.zip`.
- `data/voice/VoicePackIndex.kt`: index model and pure rules (which packs are needed, what to delete, safe names). Tests: `VoicePackPlannerTest`.
- `BundledClipPlayer` plays `filesDir/voice/<key>.ogg`; `assets/voice/` stays as a fallback. A missing clip is skipped.
- Parent area: card "Suara pelajaran" (status, size in MB, button "Unduh suara"). On mobile data the app asks first.
- First start: a one-time dialog to a parent on the home screen, only when the voice list could be reached and the voice is missing.

## Check by hand
1. Build the pack with a few real clips, host the files (release or any https server; change `BASE_URL` temporarily).
2. Install the debug APK, open Area Orang Tua: the card shows "Belum diunduh", press "Unduh suara", watch the percentage, then "Siap".
3. Turn off Wi-Fi during a download, turn it on, press "Coba lagi": it continues from the saved part.
