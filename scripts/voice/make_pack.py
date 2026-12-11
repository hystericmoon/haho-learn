#!/usr/bin/env python3
"""Make the voice pack: zip files (STORED, about 15 MB each) plus voice-index.json.

Input : build/voice/clips/<key>.ogg  (made by omni_generate.py), build/voice/texts.json
Output: build/voice/pack/voice-NNN.zip and build/voice/pack/voice-index.json

Incremental: packs that already exist in build/voice/pack/ are never rebuilt. Only keys that are
in no existing pack go into new packs. Keys that are no longer in texts.json leave the index
(the old zip stays as it is, so its hash does not change). Nothing is uploaded: the script only
prints the gh command. See docs/voice-pack.md.
"""
import argparse
import hashlib
import json
import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
KEY_RE = re.compile(r"^[0-9a-f]{16}$")
PACK_RE = re.compile(r"^voice-(\d{3})\.zip$")
FIXED_TIME = (2026, 1, 1, 0, 0, 0)


def sha256_of(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def write_zip(path: Path, keys, clips_dir: Path) -> None:
    tmp = path.with_suffix(".zip.tmp")
    with zipfile.ZipFile(tmp, "w", zipfile.ZIP_STORED) as z:
        for k in keys:
            info = zipfile.ZipInfo(f"{k}.ogg", date_time=FIXED_TIME)
            info.compress_type = zipfile.ZIP_STORED
            z.writestr(info, (clips_dir / f"{k}.ogg").read_bytes())
    tmp.replace(path)


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--clips", default=str(ROOT / "build/voice/clips"))
    ap.add_argument("--texts", default=str(ROOT / "build/voice/texts.json"))
    ap.add_argument("--out", default=str(ROOT / "build/voice/pack"))
    ap.add_argument("--target-mb", type=float, default=15.0)
    args = ap.parse_args()

    clips_dir, out = Path(args.clips), Path(args.out)
    out.mkdir(parents=True, exist_ok=True)
    target = int(args.target_mb * 1024 * 1024)

    valid = {e["key"] for e in json.loads(Path(args.texts).read_text(encoding="utf-8"))}
    on_disk = {p.stem for p in clips_dir.glob("*.ogg") if KEY_RE.match(p.stem)}
    missing_clips = valid - on_disk

    index_path = out / "voice-index.json"
    prev = json.loads(index_path.read_text()) if index_path.exists() else {"version": 0, "packs": []}

    # Existing packs stay unchanged. Their keys come from the zip itself, filtered by texts.json.
    packs, covered = [], set()
    for p in prev["packs"]:
        zpath = out / p["name"]
        if not zpath.exists():
            print(f"warning: {p['name']} is in the old index but the file is gone; its keys go to new packs")
            continue
        with zipfile.ZipFile(zpath) as z:
            names = {n[:-4] for n in z.namelist() if n.endswith(".ogg")}
        covered |= names
        keys = sorted(names & valid)
        if not keys:
            print(f"note: {p['name']} has no valid keys left; dropped from the index (file stays)")
            continue
        packs.append({"name": p["name"], "sha256": p["sha256"], "bytes": p["bytes"], "keys": keys})

    new_keys = sorted((valid & on_disk) - covered)
    nums = [int(m.group(1)) for f in out.iterdir() if (m := PACK_RE.match(f.name))]
    nxt = max(nums, default=0) + 1
    added = 0
    batch, size = [], 0

    def flush():
        nonlocal batch, size, nxt, added
        if not batch:
            return
        name = f"voice-{nxt:03d}.zip"
        write_zip(out / name, batch, clips_dir)
        packs.append({"name": name, "sha256": sha256_of(out / name),
                      "bytes": (out / name).stat().st_size, "keys": list(batch)})
        print(f"wrote {name}: {len(batch)} clips, {(out / name).stat().st_size / 1e6:.1f} MB")
        added += len(batch)
        nxt += 1
        batch, size = [], 0

    for k in new_keys:
        s = (clips_dir / f"{k}.ogg").stat().st_size + 100
        if batch and size + s > target:
            flush()
        batch.append(k)
        size += s
    flush()

    old_sets = {p["name"]: p["keys"] for p in prev["packs"]}
    changed = added > 0 or {p["name"]: p["keys"] for p in packs} != old_sets
    version = prev["version"] + 1 if changed else prev["version"]
    if prev["version"] == 0 and not packs:
        version = 0
    index = {"version": version, "packs": packs}
    index_path.write_text(json.dumps(index, separators=(",", ":")), encoding="utf-8")

    total = sum(p["bytes"] for p in packs)
    nkeys = sum(len(p["keys"]) for p in packs)
    print(f"index version {version}: {len(packs)} packs, {nkeys} clips, {total / 1e6:.1f} MB")
    print(f"texts without a clip yet: {len(missing_clips)}")
    print("\nTo publish (run it yourself; this script uploads nothing):")
    files = " ".join(f"build/voice/pack/{p['name']}" for p in packs) + " build/voice/pack/voice-index.json"
    print(f"  gh release view voice-pack -R hystericmoon/haho-learn >/dev/null 2>&1 \\")
    print(f"    && gh release upload voice-pack {files} --clobber -R hystericmoon/haho-learn \\")
    print(f"    || gh release create voice-pack {files} -R hystericmoon/haho-learn --title 'Voice pack' --notes 'Lesson voice clips'")
    return 0


if __name__ == "__main__":
    sys.exit(main())
