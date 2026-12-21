#!/usr/bin/env python3
"""Colab wrapper: install deps, run VoxCPM2 Male P0 (7,376 clips), bundle output."""
import os
import pathlib
import shutil
import subprocess
import sys
import tarfile

os.environ["TQDM_DISABLE"] = "1"

if not shutil.which("ffmpeg"):
    print("Installing ffmpeg...", flush=True)
    subprocess.run(["apt-get", "-y", "-qq", "update"], check=True)
    subprocess.run(["apt-get", "-y", "-qq", "install", "ffmpeg"], check=True)

try:
    import soundfile  # noqa: F401
    from voxcpm import VoxCPM  # noqa: F401
except ImportError:
    print("Installing voxcpm and soundfile...", flush=True)
    subprocess.run([sys.executable, "-m", "pip", "install", "--progress-bar=off", "voxcpm", "soundfile"], check=True)

out_dir = pathlib.Path("/content/voxcpm_out/male")
cmd = [
    sys.executable, "/content/voxcpm_colab.py",
    "--voice", "male",
    "--texts", "/content/texts.json",
    "--ref-wav", "/content/voice_a.wav",
    "--ref-text", "/content/voice_a.txt",
    "--out-dir", str(out_dir),
    "--priority-max", "0",
    "--save-every", "100",
    "--steps", "10",
    "--retries", "3",
]
print("Running:", " ".join(cmd), flush=True)
env = os.environ.copy()
env["TQDM_DISABLE"] = "1"
env["PYTHONUNBUFFERED"] = "1"
proc = subprocess.Popen(
    cmd,
    stdout=subprocess.PIPE,
    stderr=subprocess.STDOUT,
    text=True,
    bufsize=1,
    env=env,
)
assert proc.stdout is not None
for line in proc.stdout:
    print(line, end="", flush=True)
rc = proc.wait()
if rc != 0:
    raise subprocess.CalledProcessError(rc, cmd)

bundle = pathlib.Path("/content/male_p0_bundle.tar")
print("Packing", bundle, "...", flush=True)
with tarfile.open(bundle, "w") as tf:
    for rel in ("done.json", "failed.json", "zips"):
        p = out_dir / rel
        if p.exists():
            tf.add(p, arcname=rel)
print(f"BUNDLE READY: {bundle} ({bundle.stat().st_size / 1e6:.2f} MB)", flush=True)
