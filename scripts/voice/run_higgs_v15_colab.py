#!/usr/bin/env python3
"""Colab wrapper: install vllm-omni + ffmpeg, run Higgs v3 v15 (108 Pojok Cerita story clips), bundle."""
import os
import pathlib
import shutil
import subprocess
import sys
import tarfile

gpu_info = subprocess.check_output(
    ["nvidia-smi", "--query-gpu=name", "--format=csv,noheader"], text=True
).strip()
print(f"GPU: {gpu_info}", flush=True)
if "T4" in gpu_info.upper():
    raise RuntimeError("Refusing to run Higgs v3 on T4 GPU (incompatible float16 fallback).")

if not shutil.which("ffmpeg"):
    print("Installing ffmpeg...", flush=True)
    subprocess.run(["apt-get", "-y", "-qq", "update"], check=True)
    subprocess.run(["apt-get", "-y", "-qq", "install", "ffmpeg"], check=True)

try:
    import requests  # noqa: F401
    import soundfile  # noqa: F401
    import vllm_omni  # noqa: F401
except ImportError:
    print("Installing vllm==0.34.0 vllm-omni==0.34.0 soundfile requests...", flush=True)
    subprocess.run(
        [sys.executable, "-m", "pip", "install", "--progress-bar=off",
         "vllm==0.34.0", "vllm-omni==0.34.0", "soundfile", "requests"],
        check=True,
    )

out_dir = pathlib.Path("/content/higgs_v15_out")
cmd = [
    sys.executable, "/content/higgs_colab.py",
    "--texts", "/content/higgs_v15_todo.json",
    "--ref-id-wav", "/content/voice_a.wav",
    "--ref-id-text", "/content/voice_a.txt",
    "--ref-en-wav", "/content/en_ref.wav",
    "--ref-ar-wav", "/content/ar_ref.wav",
    "--ref-ja-wav", "/content/ja_ref.wav",
    "--ref-ja-text", "/content/ja_ref.txt",
    "--out-dir", str(out_dir),
    "--priority-max", "6",
    "--concurrency", "10",
    "--save-every", "60",
    "--retries", "4",
]
print("Running:", " ".join(cmd), flush=True)
env = os.environ.copy()
env["PYTHONUNBUFFERED"] = "1"
proc = subprocess.Popen(cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, bufsize=1, env=env)
assert proc.stdout is not None
for line in proc.stdout:
    print(line, end="", flush=True)
rc = proc.wait()
if rc != 0:
    raise subprocess.CalledProcessError(rc, cmd)

bundle = pathlib.Path("/content/higgs_v15_bundle.tar")
print("Packing", bundle, "...", flush=True)
with tarfile.open(bundle, "w") as tf:
    for rel in ("done.json", "failed.json", "zips"):
        p = out_dir / rel
        if p.exists():
            tf.add(p, arcname=rel)
print(f"BUNDLE READY: {bundle} ({bundle.stat().st_size / 1e6:.2f} MB)", flush=True)
