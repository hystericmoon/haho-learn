# Player state (files are in film/player/)
Files: player.js (all drawing), export.mjs, server.mjs, page.html, node_modules (symlink to m2/site).
bundle.js is built by export.mjs itself on every run (esbuild.build of player.js); no separate step.
Still:  cd film/player && node export.mjs ../film.resolved.json test/out --stills 3,11.5 [--scale .5]
Video:  node export.mjs ../film.resolved.json ../film.mp4 --workers 1 [--from s --to s] [--scale .5]
        4 s parts in ../film.mp4.parts survive restarts (reused only if film json, player.js, fps, scale, plate dirs match;
        plates that change on disk do NOT invalidate parts: delete .parts after plates are re-rendered). Then concat, -c copy.
Plates: default ../out; --plates dirA,dirB = first dir that has the file. fake/fake.py makes stand-in plates.
No sound: sfx entries are ignored.
## Checked (real logo plates, 1080x1920)
1. camera at pose a vs plate over back, outside screen: mean 0.153/255 (test/check1.py).
2. mid move: no tears or fringes; see weaknesses. Crops: test/r9_L.png, test/r8_L.png, test/r7_R.png (test/crops.sh NAME
   needs the debugW hook, now removed, so its w0/w1 panels equal the mix).
3. screen inside bezel at a, mid, b: test/c5/corners.png. Good.
4. ui ops stills: test/s6/sheet.png, press + flip test/pf/s.png, all 23 scenes test/full/sheet.png (most plates then missing).
5. same t twice identical at half scale (test/s3 vs s4). Full-scale repeat was started at wrap-up, result not confirmed.
## Speed
about 0.5 s/frame draw+readback at 1080x1920 while Blender ran (load ~9); 0.77 s/frame measured at half scale with raw
pipe before switching video to JPEG. Full-scale mp4 s/frame after that change: not confirmed. Film = 7548 frames (about 1-2 h).
## Weaknesses / not done
- Mid-move, a ~10 px faint second edge on the ball right beside the phone (disocclusion). Faint squares in sand by the lantern.
- Phone screen reflections (from the plate, additive) tint the bottom ~10% of the app warm; whites clip.
- Press leaves a thin flat-colour halo on illustrated backgrounds. Contact shadows read as grey blobs on white screens.
- Sea loop tested only with fake frames (none rendered; plates.sh does not render them). day2 sea feather untested.
- Real plates seen for logo (and kelas.a) only: studio, ngaji, stiker, ortu, end never checked. Screen occlusion by a
  foreground toy never tested. Turning pops and path pops only seen in stills, never in motion.
- Camera tightens up to 7% mid-move where neither plate covers the frame edge. Dusk caption fades instead of springing.
