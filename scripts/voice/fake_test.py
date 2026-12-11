#!/usr/bin/env python3
"""Self-test: fake texts.json, synthetic WAV from macOS `say`, no API call.
Writes into build/voice (backs up nothing: only run on a tree with no real dump),
and removes its test clips from assets/voice afterwards."""
import hashlib, json, subprocess, sys, tempfile, wave, shutil
from common import *
import make_batches, split_batch, status

if TEXTS.exists() and "--force" not in sys.argv:
    sys.exit("build/voice/texts.json exists; refusing to overwrite (use --force).")
texts = ["dua", "tiga puluh lima", "Hebat sekali!", "Ayo kita berhitung, satu, dua, tiga...",
         "Ibu pergi ke pasar membeli sayur dan buah.", "ba", "bi", "bu", "Kucing itu tidur di atas kursi.",
         "Berapa hasil dari sepuluh ditambah lima?", "Dua ribu", "Pilih jawaban yang benar...",
         "Adik membaca buku cerita di taman.", "enam", "Selamat pagi, anak-anak.",
         "Coba lagi, kamu pasti bisa.", "tujuh puluh delapan", "Rp seribu lima ratus",
         "Matahari terbit dari timur.", "sembilan"]
en = ["two", "Well done!", "The cat sat on the mat.", "one, two, three...", "Good morning, children.",
      "Count the apples again.", "ten", "What is the answer?"]
ar = ["كتاب", "قلم"]  # say may lack an Arabic voice; handled below
units = []
def key(lang, slow, t): return hashlib.sha1(f"{lang}|{'s' if slow else 'n'}|{t}".encode()).hexdigest()[:16]
for t in texts: units.append(("id", False, t))
for t in texts[:5]: units.append(("id", True, t))
for t in en: units.append(("en", False, t))
for t in ar: units.append(("ar", False, t))
dump = [{"key": key(*u), "lang": u[0], "slow": u[1], "text": u[2], "source": "fake"} for u in units]
dump.sort(key=lambda d: d["key"])
VOICE.mkdir(parents=True, exist_ok=True)
TEXTS.write_text(json.dumps(dump, ensure_ascii=False))
make_batches.main.__globals__  # noqa
sys.argv = ["x", "--rebuild"]
make_batches.main()
st = load_state()
voices = {"id": "Damayanti", "en": "Samantha", "ar": "Majed"}
total_ok = 0
for nnn in sorted(st["batches"]):
    keys = json.loads((BATCHES / f"{nnn}.json").read_text())
    by = {d["key"]: d for d in dump}
    tmp = Path(tempfile.mkdtemp())
    sil = tmp / "sil.wav"
    subprocess.run([FFMPEG, "-v", "error", "-y", "-f", "lavfi", "-i", "anullsrc=r=24000:cl=mono", "-t", "2", str(sil)], check=True)
    parts = []
    for i, k in enumerate(keys):
        d = by[k]
        aiff = tmp / f"{i}.aiff"
        subprocess.run(["say", "-v", voices[d["lang"]], "-r", "110" if d["slow"] else "170", "-o", str(aiff), d["text"]], check=True)
        parts.append(aiff); parts.append(sil)
    cmd = [FFMPEG, "-v", "error", "-y"]
    for p in parts: cmd += ["-i", str(p)]
    n = len(parts)
    cmd += ["-filter_complex", "".join(f"[{i}:a]aresample=24000,aformat=sample_fmts=s16:channel_layouts=mono[a{i}];" for i in range(n))
            + "".join(f"[a{i}]" for i in range(n)) + f"concat=n={n}:v=0:a=1[o]",
            "-map", "[o]", "-ar", "24000", "-ac", "1", str(INCOMING / f"{nnn}.wav")]
    INCOMING.mkdir(parents=True, exist_ok=True)
    subprocess.run(cmd, check=True)
    shutil.rmtree(tmp)
sys.argv = ["x"]
split_batch.main()
st = load_state()
print("accepted units:", len(st["done"]), "of", len(dump))
status.main()
for k in list(st["done"]): (CLIPS / f"{k}.ogg").unlink(missing_ok=True)
