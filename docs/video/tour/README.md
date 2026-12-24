# Vertical walkthrough video ("tour")

The result is [`../haho-learn-tour.mp4`](../haho-learn-tour.mp4): vertical 9:16, 1080×1920, 60 fps, 2 min 6 s, effects only (no music). A phone on a realistic beach plays the real app screens, and things pop out of the screen ("App comes alive"). 23 scenes, parents' area included.


## How it is made
| Step | File | Result |
|---|---|---|
| Story, timing, captions, taps | `story.py` | `film.resolved.json` |
| Real app screens, 411dp | `WalkthroughShots.kt` | `ui411/`, text boxes in `nodes411/` |
| Beach, phone and pop-outs (Blender) | `film.py`, `set.py`, `plates.sh` | `out/` |
| Logo letters for the ending (Fredoka font) | `title_shape.py` | `title.json` |
| Brighten a dark pop-out | `gain.py`, values in `pops.json` | `out/pop_*` |
| Moving phone, screens, taps, sea | `player/` (read `player/STATE.md`) | picture parts, 4 s each |
| Sound effects | `sound.py` | `tour.wav` |

The sea is drawn live by the player (swell, sun glints, waterline); no rendered sea frames are needed.

## Change something
1. `bash docs/video/tour/setup.sh <empty folder>`, then work in `<folder>/film`. *`setup.sh` has not been run yet: check it.*
2. Change `story.py` and run it: it must report no missing pictures. Draw missing ones with `film.py` and `plates.sh` (finished pictures are skipped). Never run `film.py back day`: it redraws finished backgrounds.
3. Look at stills first: `node export.mjs ../film.resolved.json test/out --stills 3,11.5` (in `player/`).
4. Export: `node export.mjs ../film.resolved.json ../film.mp4 --workers 1`. The whole film is slow (about 1.2 s per frame, 7,548 frames), so run several `--from`/`--to` ranges at once, each into its own file, and only redo the scenes that changed. Delete `*.mp4.parts` if pictures changed.
5. `python motion.py <parts>` lists sudden jumps. `python sound.py film.resolved.json tour.wav`, then `bash join.sh` joins picture and sound under 100 MB.
6. Check: no eyes or faces, captions readable, no jargon or web addresses. `bash save.sh <repo>` copies the work back here (pictures as small WebP).
7. `bash final_check.sh <video>` checks size, sound level, black frames and joins; `bash sheet.sh out.png <parts>` makes a picture sheet to look at.

**Redo only a few seconds:** the 4 s picture parts are not kept in the repo. Export just the changed range (`--from`/`--to`, whole multiples of 4 s) and put it between the untouched pieces cut from `haho-learn-tour.mp4`, then join with the sound again.

## Known problems
- `k_istiqlal` uses the Baiturrahman sticker on purpose: the app's own `st_istiqlal.webp` has a chipped dome, and several `st_*.webp` have scraps of white outline. `set.py` cleans these for the film; the app files are untouched.
- Small soft edge where toys overlap the phone, and warm reflections at the bottom of the screen.
- Clay toys come from the website's three.js kit (`glb-export/`). Sky and sand: Poly Haven, CC0.
- `CUEW initialization failed` in the log is harmless.
