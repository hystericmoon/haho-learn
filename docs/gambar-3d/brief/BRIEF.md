# Brief: redo Haho Learn's pictures in the new 3D style
Haho Learn is an Indonesian learning app for Muslim kids. Haho (the boy) and his ship are already in the new style. Everything else must now look like it came from the same toy box.

LOOK AT FIRST (Read tool): /tmp/claude-0/s/348607242127/scratchpad/k3/haho-3d.png (Haho), /tmp/claude-0/s/348607242127/scratchpad/art/s1.png (the approved bar for objects), the old pictures: /tmp/claude-0/s/348607242127/scratchpad/inv/clay.png, /tmp/claude-0/s/348607242127/scratchpad/inv/st.png, /tmp/claude-0/s/348607242127/scratchpad/inv/games.png. 

STYLE
- Chunky, rounded, toy-like shapes; proportions slightly exaggerated; no thin fiddly parts (thinnest part >= 4% of the object).
- Strong, clean, happy colours. House palette: coral EF5A48, sunny FFD02E, blue 2F86DD, green 45B06C, teal 2A9D8F, purple 9C7BF2, cream FFF6E2, wood D08B45, dark wood 9A5E33, gold. Never greyish, muddy or pastel-washed.
- Real, visible texture: painted wood, linen, clay dents, stone, gold, rope. Every object mixes at least two materials.
- Sun from the front left with soft shadows; the kit does this. Don't change light per picture (scenes may).
- Must read at its real size in the app (some are shown at 40-90 dp): silhouette first, few details, big.
- Same subject and same meaning as the old picture with that name, so the text around it stays true. Improve the design, don't copy the old shape.
HARD RULES (religious, never break): no living being (human or animal) anywhere. No eyes, nose, mouth, face-like features or fingers on anything, also not by accident (two round windows over a door can look like a face: avoid). No text or letters unless named. Plants, food, buildings and objects are fine. No logos.

TOOLS
- /home/user/wt-3d/docs/gambar-3d/kit.py : READ IT FULLY. Scene, camera (`shoot`), materials (paint, wood, plank, linen, clay, stone, gold, steel, leather, glass, rope, leafm, light, paper, or M(...) with any Poly Haven texture name, CC0), shapes (box, lathe, cyl, ball, tube, plate, puff, sheet, text...), lantern, book_open, rehal. Do NOT edit kit.py or ikon.py's existing functions; put own helpers in your own file. If the kit has a bug, work around it and tell me.
- /home/user/wt-3d/docs/gambar-3d/ikon.py : how a picture is written. Follow this pattern (one function per picture, returns shoot() options, same command line).
- Run: `cd /tmp/claude-0/s/348607242127/scratchpad/art && ART_WORK=/tmp/claude-0/s/348607242127/scratchpad/art nice /home/user/bl/v/bin/python <your file> name1 name2 spp=16 t=2` : draws to /tmp/claude-0/s/348607242127/scratchpad/art/out/<name>.png/.webp. Drafts spp=16, finals spp=64. ALWAYS t=2 and only ONE Blender run at a time (4 cores shared with others). About 10 s a picture; put several names in one run, keep each command around a minute, split longer ones.
- `python3 /tmp/claude-0/s/348607242127/scratchpad/art/sheet.py <out.png> <cell px> <columns> name1 name2 ...` (run inside /tmp/claude-0/s/348607242127/scratchpad/art; uses out/<name>.png) makes a contact sheet. Name yours /tmp/claude-0/s/348607242127/scratchpad/art/<group>_*.png.
- Poly Haven models (CC0) may be used only if you clearly restyle them (own materials, chunky); usually modelling with the kit is better.
WAY OF WORKING
1. Model, draft, LOOK at the picture with the Read tool, compare with the bar, fix. At least two rounds for each picture. Check: floating or cut-through parts, black patches, holes, thin parts, muddy colour, dead empty areas, unclear at 64 px (make a small sheet too).
2. Be your own hard art director: if it looks like a beginner's Blender primitive, it isn't done.
3. Final render with spp=64 and the exact pixel size of the old file of that name (see app/src/main/res/drawable-nodpi/<name>.webp), transparent where the old one was transparent, opaque where opaque. File size about the same as the old one or smaller (lower `quality` for big opaque ones, not under 78).
4. Copy the final .webp files over the old ones in /home/user/wt-3d/app/src/main/res/drawable-nodpi/. Touch nothing else in the repo except your own .py file in docs/gambar-3d/. No commits, no pushes, no app builds: I do that.
REPORT (short): list of pictures done, contact sheet paths (final), total KB before/after, what you are least happy with.
