#!/usr/bin/env python3
"""Generate the last 3 long stories via Higgs Audio v3 by splitting into sentence chunks.

Reuses the exact same approved male anchors (ID: voice_a.wav, EN: en_ref.wav), normalization,
QA guards, and Opus 24 kHz mono encoding as higgs_colab.py. Stitches chunks with 0.35s clean pause.
"""
import base64
import io
import json
import pathlib
import re
import shutil
import subprocess
import sys
import tarfile
import time
from pathlib import Path

SAMPLE_RATE = 24000
MODEL_ID = "bosonai/higgs-audio-v3-tts-4b"
PAUSE_SEC = 0.35

STORIES = [
    {
        "key": "6df852cb71e9e666",
        "lang": "id",
        "text": (
            "Bagaimana Hujan Terjadi? Hujan yang turun di halaman sekolah kita adalah bagian dari "
            "peristiwa alam yang disebut daur air. Daur air berlangsung terus-menerus dan tidak pernah "
            "berhenti selama matahari masih bersinar. Walaupun tampak berbeda-beda, air yang kita minum, "
            "air hujan, dan air laut sebenarnya berasal dari sumber yang sama dan terus berpindah tempat. "
            "Prosesnya dimulai ketika panas matahari memanaskan air di laut, sungai, danau, dan sawah. "
            "Karena dipanaskan, sebagian air berubah menjadi uap air. Peristiwa ini disebut penguapan. "
            "Uap air itu sangat ringan sehingga naik ke udara. Semakin tinggi, udara semakin dingin. "
            "Uap air yang naik akan mendingin lalu berubah kembali menjadi titik-titik air yang sangat kecil. "
            "Peristiwa ini disebut pengembunan. Jutaan titik air yang berkumpul di langit tampak sebagai awan. "
            "Angin kemudian menggerakkan awan ke berbagai tempat. Di dalam awan, titik-titik air saling "
            "bergabung dan menjadi semakin besar. Ketika titik air itu terlalu berat untuk melayang, ia jatuh "
            "ke bumi sebagai hujan. Akibatnya, daratan dan lautan kembali mendapat air. Hujan dapat turun "
            "ringan sebagai gerimis atau deras, bergantung pada banyaknya titik air di dalam awan. Setelah "
            "jatuh, sebagian air hujan mengalir lewat sungai menuju laut. Sebagian lagi meresap ke dalam tanah "
            "dan menjadi air tanah yang dimanfaatkan oleh akar tumbuhan dan sumur warga. Air yang sudah sampai "
            "di laut akan menguap lagi, dan daur air pun terulang dari awal. Karena air selalu berputar, jumlah "
            "air di bumi sebenarnya tetap. Namun, air bersih yang aman diminum jumlahnya terbatas. Oleh sebab "
            "itu, kita perlu menghemat air, menjaga kebersihan sungai, dan merawat hutan agar tanah mampu "
            "menyimpan air hujan."
        ),
    },
    {
        "key": "927feeba4cd84c62",
        "lang": "en",
        "text": (
            "Last Sunday, Sari and her family went to Yogyakarta by train. They left early in the morning "
            "while the air was still cool and fresh. Through the train window, Sari saw green rice fields, "
            "tall coconut trees, and small villages passing by. The journey was comfortable and fun, and "
            "everyone felt excited to explore the city together. When they arrived in Yogyakarta, they first "
            "visited a traditional batik museum near the city center. Inside the quiet hall, Sari saw colorful "
            "patterns on cloth hanging neatly on the walls. A friendly guide showed them how local artists draw "
            "careful lines with warm wax using a small copper tool called a canting. At noon, the family walked "
            "to a cozy wooden restaurant because they were getting hungry. They ate warm gudeg with sweet "
            "jackfruit, steamed rice, and crispy crackers. Sari also drank a glass of fresh iced tea. "
            "Everything tasted delicious, and her father thanked the kind waiter before they continued their "
            "walk. In the afternoon, they strolled along a lively market street filled with bright craft stalls. "
            "People were chatting politely and choosing neat bags, fans, and hats. Before going home, Sari "
            "bought a small souvenir for her best friend: a painted wooden keychain shaped like a traditional "
            "horse cart. Later in the evening, they boarded the return train with happy smiles. Sari wrote a "
            "short note in her travel notebook so she would always remember the wonderful day."
        ),
    },
    {
        "key": "b62aa516a894e40c",
        "lang": "en",
        "text": (
            "Last Saturday, the sixth-grade students of SD Harapan joined a coastal clean-up project at a "
            "peaceful beach near their town. They arrived by school bus at seven o'clock because the morning "
            "sun was not too hot yet. Each student wore a wide hat and strong gloves so they could work safely "
            "along the sandy shore. At first, the beach looked clean from far away, but closer to the rocks "
            "there were plastic bottles, food wrappers, and tangled ropes. Pak Rudi, their Science teacher, "
            "gathered the class near a wooden signpost and explained the plan clearly. \"Walk straight past "
            "the tall palm trees, then turn left toward the fisherman's pier,\" Pak Rudi instructed. \"Team A "
            "will collect plastic waste, and Team B will gather dry branches. Remember to sort everything "
            "carefully.\" Nadia and her partner, Yusuf, worked quickly along the sand. \"Look, Yusuf, this blue "
            "bottle is bigger than the ones we found earlier!\" Nadia said as she placed it into a large woven "
            "sack. Yusuf nodded and picked up two old cups near a small crab hole. \"If we keep the shore tidy, "
            "sea creatures will stay safe,\" Yusuf replied. By ten o'clock, the students had filled twelve big "
            "sacks. Everyone drank cool coconut water under the shade of the palm trees. Nadia thought the beach "
            "looked much cleaner and brighter than before. Even the local fishermen came over and thanked the "
            "children for caring about the environment. Before boarding the bus, Pak Rudi asked the class about "
            "their next goal. \"Next month, we will build wooden signs to remind visitors to use the trash bins,\" "
            "Nadia answered with excitement. Riding home, she wrote down three ideas in her notebook so her class "
            "could protect the beach even better in the future."
        ),
    },
]


def split_chunks(text: str, max_chars: int = 320):
    sents = re.split(r'(?<=[.!?\"])\s+(?=[A-Z\"])', text.strip())
    chunks, cur = [], ""
    for s in sents:
        s = s.strip()
        if not s:
            continue
        if not cur:
            cur = s
        elif len(cur) + 1 + len(s) <= max_chars:
            cur += " " + s
        else:
            chunks.append(cur)
            cur = s
    if cur:
        chunks.append(cur)
    assert " ".join(chunks) == " ".join(text.split()), "Lossy split!"
    return chunks


def ensure_deps():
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


def wav_to_uri(path: Path) -> str:
    return "data:audio/wav;base64," + base64.b64encode(path.read_bytes()).decode("ascii")


def main():
    ensure_deps()
    import numpy as np
    import requests
    import soundfile as sf

    def trim(x, sr):
        a = np.abs(x)
        idx = np.where(a > 0.01 * max(float(a.max()), 1e-6))[0]
        if len(idx) == 0:
            return x
        return x[max(0, idx[0] - int(0.05 * sr)) : idx[-1] + int(0.08 * sr) + 1]

    def normalize(x, sr):
        x = np.asarray(x, dtype=np.float32)
        if x.ndim > 1:
            x = x.mean(axis=1)
        x = trim(x, sr)
        rms = float(np.sqrt(np.mean(x ** 2))) + 1e-9
        g = min(10 ** (-20 / 20) / rms, 0.89 / (float(np.abs(x).max()) + 1e-9))
        return x * g

    def qa_check(x, sr, text):
        dur = len(x) / sr
        if dur < 0.15:
            return f"too_short ({dur:.2f}s)"
        rms = float(np.sqrt(np.mean(x ** 2)))
        if rms < 0.005:
            return "silent"
        if float(np.mean(np.abs(x) > 0.999)) > 0.001:
            return "clipping"
        win = max(1, int(0.025 * sr))
        w10 = max(1, int(0.010 * sr))
        sq = x * x
        m = (len(sq) // win) * win
        mx = float(np.sqrt(sq[:m].reshape(-1, win).mean(axis=1).max())) if m else rms
        head_r = float(np.sqrt(sq[:win].mean()))
        tail_r = float(np.sqrt(sq[-win:].mean()))
        tail10_r = float(np.sqrt(sq[-w10:].mean()))
        mx = max(mx, head_r, tail_r, tail10_r, 1e-9)
        if head_r / mx > 0.10:
            return f"head_cutoff ({head_r/mx*100:.0f}%)"
        if tail_r / mx > 0.10 or tail10_r / mx > 0.12:
            return f"tail_cutoff ({max(tail_r, tail10_r)/mx*100:.0f}%)"
        per = dur / max(len(text), 1)
        if not 0.025 <= per <= 0.45:
            return f"dur_per_char ({per:.3f}s)"
        return None

    def encode_ogg(x, sr, out_path: Path):
        out_path.parent.mkdir(parents=True, exist_ok=True)
        cmd = [
            "ffmpeg", "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(sr), "-ac", "1", "-i", "-",
            "-c:a", "libopus", "-b:a", "24k", "-application", "voip", "-ar", str(SAMPLE_RATE), "-f", "ogg", str(out_path),
        ]
        r = subprocess.run(cmd, input=x.astype("<f4").tobytes(), capture_output=True)
        if r.returncode:
            raise RuntimeError(r.stderr.decode(errors="replace")[:200])
        return out_path.stat().st_size

    out_dir = Path("/content/higgs_3stories")
    clips_dir = out_dir / "clips"
    clips_dir.mkdir(parents=True, exist_ok=True)

    # Guard against T4
    gpu_info = subprocess.check_output(["nvidia-smi", "--query-gpu=name", "--format=csv,noheader"], text=True).strip()
    print(f"GPU: {gpu_info}", flush=True)
    if "T4" in gpu_info.upper():
        raise RuntimeError("Refusing to run Higgs v3 on T4 GPU (incompatible float16 fallback).")

    log_path = Path("/content/higgs_3s_srv.log")
    log_f = open(log_path, "w")
    port = 8095
    proc = subprocess.Popen(
        ["vllm", "serve", MODEL_ID, "--omni", "--host", "127.0.0.1", "--port", str(port), "--trust-remote-code"],
        stdout=log_f, stderr=subprocess.STDOUT,
    )

    try:
        t0 = time.time()
        while time.time() - t0 < 600:
            if proc.poll() is not None:
                print(log_path.read_text(errors="ignore")[-3000:], flush=True)
                raise RuntimeError("vllm server exited early")
            try:
                if requests.get(f"http://127.0.0.1:{port}/health", timeout=2).status_code == 200:
                    print(f"Higgs server ready in {time.time() - t0:.1f}s!", flush=True)
                    break
            except Exception:
                pass
            if int(time.time() - t0) % 30 < 5:
                print(f"  waiting for Higgs server... ({int(time.time() - t0)}s)", flush=True)
            time.sleep(5)
        else:
            raise RuntimeError("Timed out waiting for Higgs server")

        ref_id_wav = Path("/content/voice_a.wav")
        ref_id_txt = Path("/content/voice_a.txt").read_text(encoding="utf-8").strip()
        ref_en_wav = Path("/content/en_ref.wav")
        refs = {
            "id": (wav_to_uri(ref_id_wav), ref_id_txt),
            "en": (wav_to_uri(ref_en_wav), "Zaid went to Bogor last Sunday."),
        }

        url = f"http://127.0.0.1:{port}/v1/audio/speech"
        meta = {}
        for story in STORIES:
            key, lang, text = story["key"], story["lang"], story["text"]
            chunks = split_chunks(text, max_chars=320)
            print(f"\n=== {key} ({lang}): {len(chunks)} chunks, {len(text)} chars ===", flush=True)
            wav_parts = []
            sr_final = SAMPLE_RATE
            for idx, chunk in enumerate(chunks, 1):
                ok = False
                last_err = None
                for attempt in range(5):
                    payload = {
                        "model": MODEL_ID,
                        "input": chunk,
                        "voice": "default",
                        "response_format": "wav",
                        "ref_audio": refs[lang][0],
                        "ref_text": refs[lang][1],
                    }
                    r = requests.post(url, json=payload, timeout=180)
                    if r.status_code != 200:
                        last_err = f"HTTP {r.status_code}: {r.text[:120]}"
                        time.sleep(1.0)
                        continue
                    wav, sr = sf.read(io.BytesIO(r.content), dtype="float32")
                    sr_final = sr
                    x = normalize(wav, sr)
                    err = qa_check(x, sr, chunk)
                    if err is None:
                        dur = len(x) / sr
                        print(f"  [{idx}/{len(chunks)}] OK ({len(chunk)} chars -> {dur:.2f}s, {dur/len(chunk):.3f}s/ch)", flush=True)
                        wav_parts.append(x)
                        ok = True
                        break
                    last_err = err
                    print(f"  [{idx}/{len(chunks)}] retry {attempt+1}: {err}", flush=True)
                if not ok:
                    raise RuntimeError(f"Failed chunk {idx} of {key}: {last_err}")

            pause = np.zeros(int(PAUSE_SEC * sr_final), dtype=np.float32)
            stitched = []
            for i, part in enumerate(wav_parts):
                if i > 0:
                    stitched.append(pause)
                stitched.append(part)
            full = np.concatenate(stitched)
            # Re-check final normalized clip
            full = normalize(full, sr_final)
            full_dur = len(full) / sr_final
            per_ch = full_dur / len(text)
            full_err = qa_check(full, sr_final, text)
            if full_err:
                raise RuntimeError(f"Final QA failed for {key}: {full_err}")
            out_path = clips_dir / f"{key}.ogg"
            nbytes = encode_ogg(full, sr_final, out_path)
            meta[key] = {"lang": lang, "chunks": len(chunks), "dur": round(full_dur, 2), "bytes": nbytes, "sec_per_char": round(per_ch, 3)}
            print(f"  => SAVED {out_path.name}: {full_dur:.2f}s ({per_ch:.3f}s/ch), {nbytes:,} bytes", flush=True)

        (out_dir / "meta.json").write_text(json.dumps(meta, indent=2), encoding="utf-8")
        bundle = Path("/content/higgs_3stories_bundle.tar")
        with tarfile.open(bundle, "w") as tf:
            tf.add(out_dir / "clips", arcname="clips")
            tf.add(out_dir / "meta.json", arcname="meta.json")
        print(f"\nBUNDLE READY: {bundle} ({bundle.stat().st_size / 1e3:.1f} KB)", flush=True)
    finally:
        proc.terminate()
        try:
            proc.wait(timeout=15)
        except Exception:
            proc.kill()
        log_f.close()


if __name__ == "__main__":
    main()
