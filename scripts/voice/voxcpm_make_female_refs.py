#!/usr/bin/env python3
"""Generate 4 native Indonesian Female Teacher reference candidates on Colab with VoxCPM2.

Runs directly on a Colab GPU via:
  colab exec -s haho-ref -f scripts/voice/voxcpm_make_female_refs.py
Then downloads /content/female_refs.zip and builds build/voice/female_refs/listen.html locally.
"""
import json
import os
import pathlib
import subprocess
import sys
import time
import zipfile

try:
    import soundfile as sf  # noqa: F401
    from voxcpm import VoxCPM  # noqa: F401
except ImportError:
    print("Installing voxcpm and soundfile...", flush=True)
    subprocess.run([sys.executable, "-m", "pip", "install", "--progress-bar=off", "voxcpm", "soundfile"], check=True)
    import soundfile as sf
    from voxcpm import VoxCPM

import numpy as np
import torch

print("GPU:", torch.cuda.get_device_name(0) if torch.cuda.is_available() else "CPU", flush=True)

OUT = pathlib.Path("/content/female_refs")
OUT.mkdir(parents=True, exist_ok=True)

# Same neutral Indonesian reference sentence as Male voice_a.txt for consistent cloning.
REF_TEXT = (
    "Tali Lina enam jengkal, tali Mei empat belas jengkal, tali Budi dua belas jengkal. "
    "Berapa jengkal panjang tali yang paling panjang?"
)

CANDIDATES = [
    {
        "id": "female_1_warm",
        "label": "Female 1 — Warm Teacher",
        "style": "(A young Indonesian woman elementary school teacher, warm, gentle, smiling, clear native Indonesian accent, calm steady pace)",
    },
    {
        "id": "female_2_cheerful",
        "label": "Female 2 — Bright & Cheerful",
        "style": "(A friendly young Indonesian female teacher for young kids, bright, cheerful, warm, very clear pronunciation, natural Indonesian accent)",
    },
    {
        "id": "female_3_calm",
        "label": "Female 3 — Calm & Gentle",
        "style": "(A calm Indonesian woman teacher in her late twenties, soft clear voice, patient and soothing, natural standard Indonesian accent)",
    },
    {
        "id": "female_4_storyteller",
        "label": "Female 4 — Warm Storyteller",
        "style": "(A warm Indonesian female storyteller reading to a six-year-old child, gentle expressive voice, crisp diction, native Indonesian accent)",
    },
]

CLONE_TESTS = [
    ("id", "Halo! Hari ini kita belajar berhitung bersama, ya. Coba hitung apel yang ada di keranjang!"),
    ("en", "Good job! Let's count from one to five together."),
    ("ar", "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"),
    ("ja", "こんにちは！きょうもいっしょにべんきょうしましょう。"),
]


def trim(x, sr):
    a = np.abs(x)
    idx = np.where(a > 0.01 * max(float(a.max()), 1e-6))[0]
    if len(idx) == 0:
        return x
    pad = int(0.05 * sr)
    return x[max(0, idx[0] - pad) : idx[-1] + pad + 1]


def norm(x, sr):
    x = trim(np.asarray(x, dtype=np.float32).squeeze(), sr)
    rms = float(np.sqrt(np.mean(x ** 2))) + 1e-9
    g = min(10 ** (-20 / 20) / rms, 0.89 / (float(np.abs(x).max()) + 1e-9))
    return x * g


t0 = time.time()
model = VoxCPM.from_pretrained("openbmb/VoxCPM2", load_denoiser=False)
sr = getattr(model.tts_model, "sample_rate", 48000)
print(f"VoxCPM2 loaded in {time.time() - t0:.1f}s (sr={sr})", flush=True)

meta = {"sr": sr, "ref_text": REF_TEXT, "candidates": []}

for c in CANDIDATES:
    cid = c["id"]
    print(f"\n--- Generating {c['label']} ---", flush=True)
    ts = time.time()
    ref_wav = model.generate(
        text=f"{c['style']} {REF_TEXT}",
        cfg_value=2.0,
        inference_timesteps=10,
    )
    ref_x = norm(ref_wav, sr)
    ref_path = OUT / f"{cid}_ref.wav"
    sf.write(ref_path, ref_x, sr)
    print(f"  ref: {len(ref_x)/sr:.2f}s audio in {time.time()-ts:.1f}s", flush=True)

    tests_meta = []
    for lang, txt in CLONE_TESTS:
        kw = dict(
            text=txt,
            reference_wav_path=str(ref_path),
            cfg_value=2.0,
            inference_timesteps=10,
        )
        # Use prompt cloning for Indonesian so pronunciation & cadence stay native.
        if lang == "id":
            kw["prompt_wav_path"] = str(ref_path)
            kw["prompt_text"] = REF_TEXT
        tt = time.time()
        wav = model.generate(**kw)
        x = norm(wav, sr)
        out_p = OUT / f"{cid}_{lang}.wav"
        sf.write(out_p, x, sr)
        tests_meta.append({"lang": lang, "text": txt, "file": out_p.name, "dur": round(len(x) / sr, 2)})
        print(f"  [{lang}] {len(x)/sr:.2f}s audio in {time.time()-tt:.1f}s", flush=True)

    meta["candidates"].append({
        "id": cid,
        "label": c["label"],
        "style": c["style"],
        "ref_file": ref_path.name,
        "ref_dur": round(len(ref_x) / sr, 2),
        "tests": tests_meta,
    })

(OUT / "meta.json").write_text(json.dumps(meta, ensure_ascii=False, indent=2), encoding="utf-8")
(OUT / "ref_text.txt").write_text(REF_TEXT, encoding="utf-8")

zip_path = pathlib.Path("/content/female_refs.zip")
with zipfile.ZipFile(zip_path, "w", zipfile.ZIP_DEFLATED) as zf:
    for p in sorted(OUT.iterdir()):
        if p.is_file():
            zf.write(p, p.name)

size_mb = zip_path.stat().st_size / (1024 * 1024)
print(f"\nDONE! Saved {zip_path} ({size_mb:.2f} MB) in {time.time() - t0:.1f}s total", flush=True)
