# Bundled voice clips (plan, 2026-12-11)

> **Status (2026-12-23):** **Gemini TTS batch queue (`make_batches.py`, `tts_api.py`, `split_batch.py`) and local OmniVoice are RETIRED / kept only as historical backup.** Production voice clips (`voice-pack` v14, **`28,989 / 28,989` = `100.00%`**) use **Higgs Audio v3 on Colab L4** (`scripts/voice/higgs_colab.py`) plus **`gemini-3.8-flash-tts` (`Orus`)** (`scripts/voice/gen_qaidah_gemini.py`) for the `141` bare single-letter Qaidah tiles (`voice-026.zip`), and `voice-027.zip` (`120` ID `&`→`dan` clips). The printable sheet [qaidah-141-recording-sheet.html](printable/qaidah-141-recording-sheet.html) and `scripts/voice/import_qaidah_clips.py` remain available if you ever want to swap in human recordings later.

Why: Gemini TTS free plan allows 10 requests per day, so live voice fails. The user does not want the device voice. All voice ships in the app as clips. Decision change (2026-12-11): clips are now made locally with OmniVoice (open-source, CC-BY-NC weights; fine for this non-commercial app), voice "A". The Gemini scripts below are kept as backup.

## Contract
- A spoken unit = (lang, slow, text). `lang` is `id`, `en` or `ar`. `slow` is true only for slow-mode speech (phonics syllables, slow words).
- Normalised text: trim, collapse runs of whitespace to one space. Nothing else.
- Key = first 16 hex chars of SHA-1 of the UTF-8 string `"$lang|${if (slow) "s" else "n"}|$normText"`. Only Kotlin computes keys (`VoiceKey.kt`); Python reads them from the dump.
- Clip file: `app/src/main/assets/voice/<key>.ogg`, Ogg Opus, mono, 24 kHz, about 24 kbps.
- Dump file (made by a Kotlin unit test, `VoiceTextDumpTest`): `build/voice/texts.json` = `[{"key","lang","slow","text","source"}]`, sorted by key, no duplicates. It holds every unit the app can ever speak:
  - all bundled content read through the app's own loaders, exactly as the ViewModel passes it to the speaker;
  - fixed phrases from Kotlin (praise like "Hebat sekali!", notices, story choices);
  - all parts of live (generated) questions.
- Live questions: generators give `audioParts: List<String>` instead of one string. Fixed template pieces are parts. Numbers are parts too: 0–999 as one whole clip each ("dua puluh tiga"); bigger numbers are joined from "<n> ribu"/"<n> juta" + the rest. Fractions, units, "Rp" and symbols are spelled out as parts.
- Speaker API takes parts: `speak(parts: List<VoiceUnit>)`. It plays the clips one after another, with no gap between parts of one sentence.
- Missing clip: play nothing for that part, log it in debug builds. No device voice. Live Gemini stays only as a last try, off by default.

## Making the clips (`scripts/voice/`)
1. `make_batches.py`: reads `build/voice/texts.json` and `build/voice/done.json`; groups pending units by (lang, slow) into batches of at most 5,000 characters. Each batch is a numbered list with an instruction to pause 2 seconds after each line. Writes `build/voice/batches/NNN.txt` (ready to paste into the AI Studio Playground) and `NNN.json` (the keys in order).
2. `tts_api.py`: sends pending batches to the Gemini API (`GEMINI_API_KEY`, model `gemini-3.1-flash-tts-preview`, voice Kore). Stops cleanly on a quota error. Saves `build/voice/incoming/NNN.wav`.
3. Playground route: the user pastes `NNN.txt` into AI Studio, saves the audio as `build/voice/incoming/NNN.wav`.
4. `split_batch.py`: cuts each incoming WAV at the silences into one clip per line. Accepts the batch only if the clip count matches and each clip's length per character is in a sane range; else marks the batch for re-split into smaller batches. Encodes with ffmpeg, writes clips and updates `done.json`.
5. `status.py`: units done, pending, failed; requests left to go.

## How to use (scripts/voice/, Python 3, ffmpeg at /opt/homebrew/bin/ffmpeg)
1. Make the dump: run `VoiceTextDumpTest` (writes `build/voice/texts.json`).
2. `python3 scripts/voice/make_batches.py` writes `build/voice/batches/NNN.txt` (a style line, then one text per line, blank line between) and `NNN.json` (keys). Use `--rebuild` to drop unsent batches and re-batch.
3. Get audio, either way:
   - API: `GEMINI_API_KEY=... python3 scripts/voice/tts_api.py --max 10`. Stops on a quota error (429) and says how many batches remain.
   - Playground: open AI Studio, choose the TTS model, voice Kore, paste the whole `NNN.txt`, run, download the WAV to `build/voice/incoming/NNN.wav`.
4. `python3 scripts/voice/split_batch.py` (or with batch numbers) cuts the WAVs at the silences and writes `app/src/main/assets/voice/<key>.ogg`. A bad batch is marked failed; run `make_batches.py` again and it re-batches those units in halves (5000, 2500, 1250, 625 chars; after 4 failures a unit is "stuck").
5. `python3 scripts/voice/status.py` shows done, pending, requests left, and clip size in MB.
`scripts/voice/fake_test.py` is a self-test with macOS `say` (no API call); it refuses to run if a real `texts.json` exists.

## Making the clips with OmniVoice (current maker)
- Voice A is a clone of `scripts/voice/ref/voice_a.wav` + `voice_a.txt` (a designed "female, young adult, moderate pitch" voice).
- Venv with OmniVoice 0.2.1 (torch, MPS, fp16): the one used for the pilot, now at `~/.venvs/haho-omnivoice`. Recreate with `pip install omnivoice` if lost. Needs ffmpeg at /opt/homebrew/bin/ffmpeg.
- Script: `scripts/voice/omni_generate.py`. Reads `build/voice/texts.json` (make it first with `HAHO_VOICE_DUMP=1 ./gradlew :app:testDebugUnitTest --tests '*VoiceTextDumpTest*'`). Skips keys already in `done.json` or in build/voice/clips. Language: id -> "id", ar -> "arb", en -> "en". Slow units use speed 0.8. Units of 3 characters or less get a minimum duration (0.7 s, slow 1.0 s). Default 32 steps (16 sounds bad). Units are sorted by length and run in batches (`--batch 8`).
- Clips go to `build/voice/clips/<key>.ogg` (NOT the app assets: they ship as a separate download). Each clip: silence trimmed, volume set to about -20 dBFS RMS (peak cap -1 dB), Ogg Opus mono 24 kHz 24 kbps. `done.json` is saved after every batch, so a crash is resumable: just run again.
- Sanity checks: not silent, no clipping, duration per character in range. Failures retry once alone, then go to `build/voice/failed.json` (`--retry-failed` tries them again).
- Options: `--pilot N` (mixed sample), `--limit N`, `--batch N`.
- A full run takes MANY hours. Run it so the Mac stays awake and the job survives the terminal:
  `caffeinate -i nohup <venv>/bin/python scripts/voice/omni_generate.py > build/voice/omni.log 2>&1 &`
  Watch with `tail build/voice/omni.log` (progress line every 10 batches).
