# Agent instructions (Antigravity, Gemini and others)

This project was built with Claude Code. Its instructions live in Claude files. Read them before any work:

1. `CLAUDE.md`: project facts, hard rules, commands, pointers. All of it applies to you.
2. `docs/progress.md`: the tracker. "Next up" is the task list. Start there.
3. `.claude/rules/ui.md`: UI rules. Apply them when you edit `app/src/main/java/**/ui/**` or `app/src/main/res/**`.

## How to talk to the user
- The user does not read technical text well. Start with the result. Keep replies to 1-3 short sentences.
- Short sentences, simple words, active voice. No jargon or abbreviations.
- Numbered steps only when the user must act. Ask one clear question when a decision is needed.
- Do the full work. Never hide errors; say what failed in plain words.

## Working rules
- Branch: `content-growth`. Bring it up to date with `origin/main` before you start: `main` is the newest version.
- Do not push to `main` or publish a release without the user's yes. App changes on `main` are built and tested; they are published to real tablets only when `versionCode` and `versionName` go up, so never raise them without the user's yes. Website changes on `main` go live at https://haho-learn.vercel.app. Changes only in `docs/`, root `*.md` files or `.github/workflows/` do neither.
- Ask before you upload anything (GitHub release, Firebase deploy).
- Commit only when the user asks.
- At the end of a work session: update `docs/progress.md` ("Last updated", "Next up", a dated History line, and the "First prompt to type").

## Website and videos
- `website/`: commands are in `CLAUDE.md`. Run `npm run build && npm test` in `website/` before you commit. Keep `vercel.json` inside `website/`: Vercel builds from that folder.
- Finished promo videos: `docs/video/`. No music, no faces.

## Voice clips (on the user's Mac)
- OmniVoice venv (durable copy): `~/.venvs/haho-omnivoice` (Python 3.13, torch 2.8.0, omnivoice 0.2.1, MPS works). Run scripts with `~/.venvs/haho-omnivoice/bin/python scripts/voice/omni_generate.py`. The old `/private/tmp/...` path in older notes is the same venv; use this one.
- Clips and progress live in `build/voice/` (`clips/`, `done.json`, `failed.json`, `texts.json`, `listen.html`). This folder is not in git. Do NOT run `./gradlew clean` or delete `build/`: it deletes the pilot clips.
- Details: `docs/voice-clips.md` and `docs/voice-pack.md`.
- The Mac has 16 GB. Close other heavy apps and run `./gradlew --stop` before a clip run.
