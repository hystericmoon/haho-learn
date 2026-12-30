# Instructions for Antigravity

Paste one block at a time. Each block is one task in its own chat. Start with task 1.

## Before anything
- Haho Learn app: repo `hystericmoon/haho-learn`, branch `claude/everything-3d`.
- Desk on hahostudio.id: repo `hystericmoon/haho-studio`, branch `claude/desk-macro-pad` (pull request 18).
- Nothing here is live. A merge into `main` puts the websites live, so only the owner says when.
- `git fetch` first. If you have local changes of your own, commit them on their own branch before switching.

## Rules for every task
- Read `AGENTS.md` first, then `docs/progress.md` (app) or `HANDOVER.md` (studio site).
- Never push to `main`, merge, raise the version or publish without the owner's clear yes for that one thing.
- No person or animal has eyes or any facial features, in any picture. If one does, make it again, never retouch.
- Never change the signing key, `applicationId` or the Firebase project.
- Words in the app are simple Bahasa Indonesia.
- Finish one step, test it, commit, push the branch, then go on.
- Show pictures of the real screens on phone and tablet, not only test results.
- At the end, update `docs/progress.md` or `HANDOVER.md`.

## Task 1: sharp pictures in the app
Full test run on 30 December 2026: 404 run, 2 failed, 21 skipped; the Bahasa check is clean. Both failures belong to the unfinished picture loader:
- `SusunBatikPlayTest.artCache_isBoundedAndKeepsSizesApart`: expected 512, got 640
- `PictureTest.rememberPicture_keepsTheSize_andDecodesOnlyWhatIsDrawn`: expected 288, got 144

Find out for each one whether the loader or the test is wrong before changing either.

```
Repo haho-learn, branch claude/everything-3d. Read AGENTS.md, CLAUDE.md, docs/progress.md, docs/ANTIGRAVITY.md and docs/gambar-3d/brief/LOADER.md. The picture loader (ui/components/Picture.kt) was stopped halfway. First make sure the app compiles. Then check that every raster picture goes through the loader, finish its tests, and make sure an old tablet with 1 GB RAM does not run out of memory. Run the full unit tests and python3 scripts/periksa_bahasa.py. Commit and push to this branch only. Tell me in plain words what works and what does not.
```

## Task 2: look at every new picture on its screen
```
Repo haho-learn, branch claude/everything-3d. Read AGENTS.md, CLAUDE.md, docs/progress.md and docs/ANTIGRAVITY.md. The pictures are new but nobody has seen them inside the app. Take screenshots on a phone and a tablet of: Hari Ini, Pelajaran, Studio, Mengaji, stickers, the story screen (a tumbleweed rolls where the camel was), and every game: Bola Bekel, Congklak, Dam-daman, Layangan, Kelereng, Engklek, Susun Batik. Check that pieces sit in their holes and on their lines, text is easy to read on the backgrounds, and nothing has a face. Fix what is wrong, run the full tests, commit and push to this branch only. Show me the screenshots.
```

## Task 3: the last pictures (needs Blender for Python)
```
Repo haho-learn, branch claude/everything-3d. Read docs/gambar-3d/README.md and docs/ANTIGRAVITY.md. Seven backgrounds are not made at full size yet: login_world, map_bg, scene_beach, scene_classroom, scene_sawah, bkl_bg_port, dmd_bg_port. Make them with the commands in that README, one at a time, look at each one (no faces, sharp, no cut-off objects), copy it into the app, and check it on its screen. Then make Haho's pieces and the moving sea at about double the size, see docs/hari-ini/README.md. Commit and push to this branch only. Show me the pictures.
```

## Task 4: get version 1.37 ready
```
Repo haho-learn, branch claude/everything-3d. Read AGENTS.md, CLAUDE.md, docs/progress.md and docs/ANTIGRAVITY.md. Tasks 1 to 3 are done. Merge the newest main into this branch, run the full unit tests and the content and Bahasa checks, build the app and tell me how much bigger the download is than 1.36. Open a draft pull request. Do not raise the version, merge or publish. Ask me for each of those.
```

## Task 5: finish the desk on hahostudio.id
```
Repo haho-studio, branch claude/desk-macro-pad. Read AGENTS.md and HANDOVER.md. Do the steps under "Unfinished: the desk", from step 1. Run npm run build before every commit. Push to this branch only. Show me pictures of the desk and the macro pad on a computer, a phone upright and a phone on its side. Do not merge: a merge goes live. Ask me first.
```

## Can go live now, if the owner says yes
[haho-learn PR 25](https://github.com/hystericmoon/haho-learn/pull/25): bigger text no longer cut off, no voice in Ganti Seragam, better PIN screen. It is tested. It is also inside `claude/everything-3d`, so it can wait for version 1.37.
