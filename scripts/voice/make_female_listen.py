#!/usr/bin/env python3
"""Build a self-contained HTML listening page for the 4 VoxCPM2 Female candidates."""
import base64
import html
import json
from pathlib import Path

BASE = Path("build/voice/female_refs")
meta = json.loads((BASE / "meta.json").read_text(encoding="utf-8"))

def audio_tag(filename):
    p = BASE / filename
    if not p.exists():
        return "<em>missing</em>"
    b64 = base64.b64encode(p.read_bytes()).decode("ascii")
    return f'<audio controls preload="none" src="data:audio/wav;base64,{b64}"></audio>'

cards = []
for i, c in enumerate(meta["candidates"], 1):
    rows = [
        f'<div class="row"><span class="tag ref">REF</span>'
        f'<div class="txt">{html.escape(meta["ref_text"])} <small>({c["ref_dur"]}s)</small></div>'
        f'{audio_tag(c["ref_file"])}</div>'
    ]
    for t in c["tests"]:
        lang = t["lang"].upper()
        rows.append(
            f'<div class="row"><span class="tag {t["lang"]}">{lang}</span>'
            f'<div class="txt">{html.escape(t["text"])} <small>({t["dur"]}s)</small></div>'
            f'{audio_tag(t["file"])}</div>'
        )
    cards.append(
        f'<section class="card">'
        f'<h2>{html.escape(c["label"])}</h2>'
        f'<p class="style">{html.escape(c["style"])}</p>'
        f'{"".join(rows)}</section>'
    )

page = f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Haho Learn — Female Teacher Voice Picks (VoxCPM2)</title>
<style>
  body {{ font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; background:#f8f5ef; color:#1f2937; margin:0; padding:24px; }}
  h1 {{ margin:0 0 6px; font-size:22px; }}
  .sub {{ margin:0 0 20px; color:#4b5563; font-size:14px; }}
  .grid {{ display:grid; grid-template-columns:repeat(auto-fit,minmax(340px,1fr)); gap:16px; }}
  .card {{ background:#fff; border:1px solid #e5e7eb; border-radius:14px; padding:16px; box-shadow:0 2px 6px rgba(0,0,0,.04); }}
  .card h2 {{ margin:0 0 4px; font-size:17px; color:#111827; }}
  .style {{ margin:0 0 12px; font-size:12px; color:#6b7280; }}
  .row {{ border-top:1px solid #f3f4f6; padding:10px 0; display:flex; flex-direction:column; gap:6px; }}
  .tag {{ display:inline-block; width:fit-content; font-size:11px; font-weight:700; padding:2px 8px; border-radius:999px; color:#fff; }}
  .tag.ref {{ background:#6366f1; }} .tag.id {{ background:#0ea5e9; }} .tag.en {{ background:#10b981; }} .tag.ar {{ background:#d97706; }} .tag.ja {{ background:#ec4899; }}
  .txt {{ font-size:13px; line-height:1.4; }}
  small {{ color:#6b7280; }}
  audio {{ width:100%; height:34px; }}
</style>
</head>
<body>
  <h1>Haho Learn — Pick Your Female Teacher Voice</h1>
  <p class="sub">Generated on Colab L4 with VoxCPM2 (48 kHz). Play REF first, then ID / EN / AR / JA clone tests. Tell me 1, 2, 3, or 4!</p>
  <div class="grid">{"".join(cards)}</div>
</body>
</html>"""

out = BASE / "listen.html"
out.write_text(page, encoding="utf-8")
print(f"Wrote {out} ({out.stat().st_size / 1e6:.2f} MB)")
