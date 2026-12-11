"""Make a 20-clip listening page (HTML with embedded MP3) from the pilot clips."""
import base64, html, json, random, subprocess, sys, tempfile
from pathlib import Path

root = Path(sys.argv[1])
out = Path(sys.argv[2])
voice = root / "build/voice"
texts = {u["key"]: u for u in json.load(open(voice / "texts.json"))}
clips = sorted((voice / "clips").glob("*.ogg"))
units = [texts[c.stem] for c in clips if c.stem in texts]

# Spread over language, slow/normal, length.
groups = {}
for u in units:
    L = len(u["text"])
    b = "pendek" if L <= 3 else "sedang" if L <= 60 else "panjang"
    groups.setdefault((u["lang"], u["slow"], b), []).append(u)
rnd = random.Random(3)
keys = sorted(groups, key=str)
for k in keys:
    rnd.shuffle(groups[k])
pick, i = [], 0
while len(pick) < 20 and any(groups[k] for k in keys):
    k = keys[i % len(keys)]
    if groups[k]:
        pick.append((k, groups[k].pop()))
    i += 1

lang_name = {"id": "Indonesia", "ar": "Arab", "en": "Inggris"}
rows = []
with tempfile.TemporaryDirectory() as td:
    for n, ((lang, slow, b), u) in enumerate(pick, 1):
        mp3 = Path(td) / f"{n}.mp3"
        subprocess.run(["/opt/homebrew/bin/ffmpeg", "-loglevel", "error", "-y", "-i",
                        str(voice / "clips" / f"{u['key']}.ogg"), "-b:a", "64k", str(mp3)], check=True)
        data = base64.b64encode(mp3.read_bytes()).decode()
        tag = f"{lang_name.get(lang, lang)} · {b}" + (" · pelan" if slow else "")
        d = "rtl" if lang == "ar" else "ltr"
        rows.append(f'<li><div class="meta">{n}. {tag}</div>'
                    f'<p dir="{d}" lang="{lang}">{html.escape(u["text"])}</p>'
                    f'<audio controls preload="none" src="data:audio/mpeg;base64,{data}"></audio>'
                    f'<div class="src">{html.escape(u["key"])} · {html.escape(u.get("source", ""))}</div></li>')

out.write_text(f"""<!doctype html><html lang="id"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Uji dengar suara A</title>
<style>
body{{font:16px/1.5 system-ui,sans-serif;max-width:760px;margin:0 auto;padding:24px 16px;background:#fbf8f2;color:#222}}
h1{{font-size:1.4rem;margin:0 0 4px}} .lead{{color:#555;margin:0 0 20px}}
ol{{list-style:none;padding:0}} li{{background:#fff;border:1px solid #e5dfd3;border-radius:12px;padding:12px 14px;margin:0 0 12px}}
.meta{{font-size:.8rem;color:#8a6d3b;font-weight:600}} p{{margin:4px 0 8px;font-size:1.05rem}}
p[lang=ar]{{font-size:1.4rem}} audio{{width:100%}} .src{{font-size:.7rem;color:#999;margin-top:4px}}
</style></head><body>
<h1>Uji dengar: 20 contoh suara A</h1>
<p class="lead">Dengarkan tiap contoh. Catat nomor yang salah ucap, terpotong, atau terdengar aneh.</p>
<ol>{''.join(rows)}</ol></body></html>""")
print(f"{len(rows)} clips -> {out}")
