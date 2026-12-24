# Vertical walkthrough video ("tour"), work in progress

The approved idea: "App comes alive", vertical 9:16, about 2 min, super realistic (Blender), cute and animated, parents' settings included, no music. The user approves by watching; nothing goes to `main` without a yes.

**Not finished: there is no video yet.**

| Part | State on 2026-12-24 |
|---|---|
| Story, 23 scenes, 125.8 s (`story.py` → `film.resolved.json`) | done |
| Sound (`sound.py`) | works, levels checked, nobody has listened to it |
| Real app screens (`ui411/`, text boxes in `nodes411/`) | done, 411dp |
| Backgrounds day, day2, dusk (`out/back_*`) | done |
| Pop-outs (`out/pop_*`) | most done; a missing one has no `.json` |
| Phone-on-the-beach plates (`out/<scene>.a` / `.b`, 46) | only the first few; about 1.5–3 min each on 4 cores |
| Moving sea | done: drawn live in the player (swell, sun glints, waterline). Rendered sea frames are not needed: out of focus, their movement is invisible |
| Player and exporter (`player/`, read `player/STATE.md`) | works on the logo scene; other sets never seen |

## Carry on
1. First look at `/tmp/claude-0/s/421364676933/scratchpad/film`. If it still exists, it is the live work folder and holds newer pictures: use it. Otherwise `bash docs/video/tour/setup.sh <empty folder>`, then work in `<folder>/film` (Python 3.13; `setup.sh` has not been run yet, so check it).
2. Draw what is missing. Finished pictures are skipped, so all of these can be run again:
   - `../bl/v/bin/python film.py pop $(python3 -c "import json;print(*json.load(open('pops.json')))")`
   - `bash plates.sh`
   - `../bl/v/bin/python film.py back day:0-71` and `... dusk:0-71`
   - Never `film.py back day` again (redraws finished backgrounds).
3. `../bl/v/bin/python story.py` must report no missing pictures. Look at every new picture (`sheet.py`).
4. Stills of all 23 scenes with the player, fix, then export; `sound.py film.resolved.json tour.wav`; join with ffmpeg. Delete `*.mp4.parts` if pictures changed.
5. Check: no eyes or faces, captions readable, no jargon or web addresses, sound. Send the video, then ask before merging. Target `docs/video/haho-learn-tour.mp4`, under 100 MB.

`bash save.sh /home/user/haho-learn` copies the work folder back here (pictures as small WebP).

## Known problems
- `k_istiqlal` uses the Baiturrahman sticker on purpose: the app's own `st_istiqlal.webp` has a chipped dome, and several `st_*.webp` have scraps of white outline. `set.py` cleans these for the film; the app files are untouched.
- Player: faint second edge on the ball beside the phone while the camera moves, warm reflections on the bottom of the screen, grey blobs as shadows on white screens.
- Clay toys come from the website's three.js kit (`glb-export/`). Sky and sand: Poly Haven, CC0.
- `CUEW initialization failed` in the log is harmless.
