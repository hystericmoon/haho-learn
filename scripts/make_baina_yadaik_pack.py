#!/usr/bin/env python3
"""Generate a print-ready Pesantren Study Booklet (HTML + PDF if Chrome is installed)
for Al-Arabiyyah Baina Yadaik Book 1 (Units 1-16) matching the Haho Learn app track."""
import html
import shutil
import subprocess
from pathlib import Path

from baina_yadaik_part1 import MIDTERM_EXAM_1, PART1_UNITS
from baina_yadaik_part2 import FINAL_EXAM_2, PART2_UNITS

ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "docs" / "printable"
OUT_HTML = OUT_DIR / "baina-yadaik-jilid-1-study-pack.html"
OUT_PDF = OUT_DIR / "baina-yadaik-jilid-1-study-pack.pdf"


def e(text: str) -> str:
    return html.escape(text, quote=True)


def render_unit(u: dict) -> str:
    num = u["unit"]
    part = "Bagian 1 (Liburan 2 Pekan)" if num <= 8 else "Bagian 2 (Lanjutan)"

    vocab_rows = "\n".join(
        f"<tr><td class='ar'>{e(w)}</td><td class='lat'>{e(lat)}</td><td>{e(m)}</td></tr>"
        for w, lat, m in u["vocab"]
    )
    hiwar_rows = "\n".join(
        f"""<div class='hiwar-row'>
          <div class='hiwar-ar'><span class='spk'>{e(spk)}:</span> {e(line)}</div>
          <div class='hiwar-lat'>{e(lat)}</div>
          <div class='hiwar-id'>{e(tr)}</div>
        </div>"""
        for spk, line, lat, tr in u["hiwar"]
    )
    tarkib_rows = "\n".join(
        f"""<div class='tarkib-item'>
          <div class='tarkib-ar'>{e(pat)}</div>
          <div class='tarkib-lat'>{e(lat)} — <strong>{e(mean)}</strong></div>
          <div class='tarkib-note'>Tip: {e(note)}</div>
        </div>"""
        for pat, lat, mean, note in u["tarkib"]
    )

    # Pick 5 written practice questions (MCQs + ordering) for dorm self-study
    paper_qs = []
    answer_key = []
    for idx, item in enumerate(u["drills"][:6], start=1):
        typ, prompt, ans, opts, _, _, _, _ = item
        if typ == "mcq":
            letters = ["A", "B", "C", "D"]
            opts_html = " &nbsp; ".join(
                f"<span class='opt'><b>{letters[i]}.</b> <span class='ar-inline'>{e(o)}</span></span>"
                for i, o in enumerate(opts[:4])
            )
            paper_qs.append(f"<li><div class='q-prompt'>{e(prompt)}</div><div class='q-opts'>{opts_html}</div></li>")
            ans_letter = letters[opts.index(ans)] if ans in opts else ""
            answer_key.append(f"<b>{idx}.</b> {ans_letter} (<span class='ar-inline'>{e(ans)}</span>)")
        elif typ == "order":
            shuffled = " / ".join(opts)
            paper_qs.append(
                f"<li><div class='q-prompt'>{e(prompt)} <span class='ar-inline'>[{e(shuffled)}]</span></div>"
                f"<div class='write-line'>Jawab: ___________________________________________</div></li>"
            )
            answer_key.append(f"<b>{idx}.</b> <span class='ar-inline'>{e(ans.replace(',', ' '))}</span>")

    return f"""
<section class='unit-page'>
  <header class='unit-head'>
    <span class='badge'>{e(part)} • Wahdah {num}</span>
    <div class='unit-titles'>
      <h2 class='ar-title'>{e(u['ar_title'])}</h2>
      <h3>Unit {num}: {e(u['id_title'])}</h3>
    </div>
    <div class='check-pills'>
      <span>[ ] Belajar di Tablet</span>
      <span>[ ] Hafal Kosakata</span>
      <span>[ ] Lulus Kuis Kertas</span>
    </div>
  </header>

  <div class='two-col'>
    <div class='card'>
      <h4>1. Kosakata Inti (Mufradat)</h4>
      <table class='vocab-table'>
        <thead><tr><th>Arab</th><th>Cara Baca</th><th>Arti Indonesia</th></tr></thead>
        <tbody>{vocab_rows}</tbody>
      </table>
    </div>
    <div class='card'>
      <h4>2. Pola Kalimat (Tarkib)</h4>
      {tarkib_rows}
    </div>
  </div>

  <div class='card hiwar-card'>
    <h4>3. Percakapan (Hiwar) — Baca Keras & Pahami Artinya</h4>
    {hiwar_rows}
  </div>

  <div class='card quiz-card'>
    <h4>4. Latihan Mandiri Asrama (Tutup Bagian Atas Dulu!)</h4>
    <ol class='quiz-list'>{''.join(paper_qs)}</ol>
    <div class='answer-strip'><b>Kunci Jawaban Unit {num}:</b> {' &nbsp;|&nbsp; '.join(answer_key)}</div>
  </div>
</section>
"""


def render_tracker() -> str:
    rows = []
    for u in PART1_UNITS + PART2_UNITS:
        n = u["unit"]
        phase = "Liburan (2 Pekan)" if n <= 8 else "Semester 2"
        rows.append(
            f"<tr><td>Wahdah {n}</td><td class='ar'>{e(u['ar_title'])}</td><td>{e(u['id_title'])}</td>"
            f"<td>{phase}</td><td class='chk'>[ ]</td><td class='chk'>[ ]</td><td class='chk'>[ ]</td></tr>"
        )
    return "\n".join(rows)


def build_html() -> str:
    units_html = "\n".join(render_unit(u) for u in PART1_UNITS + PART2_UNITS)
    return f"""<!DOCTYPE html>
<html lang="id">
<head>
<meta charset="utf-8">
<title>Panduan Belajar Pesantren — Al-Arabiyyah Baina Yadaik Jilid 1</title>
<style>
  @page {{ size: A4; margin: 12mm; }}
  * {{ box-sizing: border-box; }}
  body {{
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
    color: #1d2236;
    margin: 0;
    padding: 16px;
    background: #f5f6fa;
    line-height: 1.45;
  }}
  .toolbar {{
    max-width: 900px;
    margin: 0 auto 14px;
    padding: 12px 16px;
    background: #17213a;
    color: #fff;
    border-radius: 12px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 12px;
  }}
  .toolbar button {{
    background: #ffcb3c;
    color: #17213a;
    border: none;
    border-radius: 999px;
    padding: 9px 18px;
    font-weight: 800;
    cursor: pointer;
    font-size: 14px;
  }}
  .cover, .unit-page {{
    max-width: 900px;
    margin: 0 auto 20px;
    background: #fff;
    border: 2px solid #2b2250;
    border-radius: 16px;
    padding: 20px 22px;
  }}
  .unit-page {{ page-break-before: always; break-before: page; }}
  .cover h1 {{ margin: 0 0 6px; font-size: 24px; color: #17213a; }}
  .subtitle {{ color: #4b5070; margin: 0 0 14px; font-size: 14px; }}
  .routine-box {{
    background: #f8f5ec;
    border: 2px solid #2b2250;
    border-radius: 12px;
    padding: 12px 14px;
    margin-bottom: 14px;
    font-size: 13px;
  }}
  .routine-box h3 {{ margin: 0 0 6px; font-size: 15px; }}
  .routine-box ol {{ margin: 4px 0 0 18px; padding: 0; }}
  table {{ width: 100%; border-collapse: collapse; font-size: 12px; }}
  th, td {{ border: 1px solid #d5d7e5; padding: 5px 8px; text-align: left; vertical-align: top; }}
  th {{ background: #edf0f9; font-weight: 700; }}
  .chk {{ text-align: center; width: 58px; font-weight: 700; }}
  .ar, .ar-title, .hiwar-ar, .tarkib-ar, .ar-inline {{
    font-family: "Geeza Pro", "Noto Naskh Arabic", "Amiri", "Traditional Arabic", serif;
    direction: rtl;
    unicode-bidi: isolate;
  }}
  .ar {{ font-size: 17px; text-align: right; }}
  .ar-inline {{ font-size: 16px; display: inline-block; }}
  .unit-head {{
    border-bottom: 2px solid #2b2250;
    padding-bottom: 8px;
    margin-bottom: 12px;
  }}
  .badge {{
    display: inline-block;
    background: #e1f5eb;
    color: #14533c;
    border: 1px solid #14533c;
    border-radius: 999px;
    padding: 2px 10px;
    font-size: 11px;
    font-weight: 700;
  }}
  .unit-titles {{
    display: flex;
    justify-content: space-between;
    align-items: baseline;
    gap: 12px;
    margin: 6px 0;
  }}
  .unit-titles h3 {{ margin: 0; font-size: 18px; color: #17213a; }}
  .ar-title {{ margin: 0; font-size: 23px; color: #1f6f5b; }}
  .check-pills {{ display: flex; gap: 12px; font-size: 11px; color: #4b5070; flex-wrap: wrap; }}
  .two-col {{ display: grid; grid-template-columns: 1.05fr 0.95fr; gap: 12px; margin-bottom: 10px; }}
  .card {{
    border: 1.5px solid #cfd3e4;
    border-radius: 10px;
    padding: 10px 12px;
    margin-bottom: 10px;
    background: #fcfcfe;
  }}
  .card h4 {{ margin: 0 0 8px; font-size: 13px; color: #2b2250; text-transform: uppercase; letter-spacing: 0.3px; }}
  .lat {{ font-style: italic; color: #525775; }}
  .tarkib-item {{ border-bottom: 1px dashed #dcdfec; padding: 5px 0; }}
  .tarkib-item:last-child {{ border-bottom: none; }}
  .tarkib-ar {{ font-size: 18px; color: #17213a; text-align: right; }}
  .tarkib-lat {{ font-size: 12px; margin-top: 2px; }}
  .tarkib-note {{ font-size: 11px; color: #525775; }}
  .hiwar-row {{ border-bottom: 1px solid #eceef6; padding: 4px 0; }}
  .hiwar-row:last-child {{ border-bottom: none; }}
  .hiwar-ar {{ font-size: 18px; text-align: right; color: #17213a; }}
  .spk {{ font-weight: 700; color: #1f6f5b; }}
  .hiwar-lat {{ font-size: 11px; font-style: italic; color: #5a6080; }}
  .hiwar-id {{ font-size: 12px; color: #1d2236; }}
  .quiz-list {{ margin: 0; padding-left: 18px; font-size: 12px; }}
  .quiz-list li {{ margin-bottom: 6px; }}
  .q-opts {{ margin-top: 2px; }}
  .opt {{ margin-right: 10px; display: inline-block; }}
  .write-line {{ margin-top: 4px; color: #5a6080; font-size: 11px; }}
  .answer-strip {{
    margin-top: 8px;
    padding-top: 6px;
    border-top: 1px dashed #b9bfd8;
    font-size: 11px;
    color: #3f4463;
  }}
  @media print {{
    body {{ background: #fff; padding: 0; }}
    .toolbar {{ display: none; }}
    .cover, .unit-page {{ border: none; border-radius: 0; padding: 0; margin: 0; max-width: none; }}
  }}
</style>
</head>
<body>
<div class="toolbar">
  <div><b>Buku Pendamping Pesantren — Al-Arabiyyah Baina Yadaik Jilid 1 (Unit 1–16)</b><br><small>Pasangan resmi materi tablet di Haho Learn. Siap cetak A4!</small></div>
  <button onclick="window.print()">Cetak / Simpan PDF</button>
</div>

<section class="cover">
  <h1>Panduan Belajar Pesantren: Al-Arabiyyah Baina Yadaik (Jilid 1)</h1>
  <p class="subtitle">Untuk semua usia — pasangan belajar di Tablet Haho Learn (saat liburan) &amp; catatan ringkas di asrama pesantren.</p>

  <div class="routine-box">
    <h3>Pola Belajar Harian 25 Menit (Liburan 2 Pekan = Kuasai Wahdah 1–8)</h3>
    <ol>
      <li><b>10 menit di Tablet (Haho Learn → Baina Yadaik):</b> Latihan kosakata &amp; pola kalimat hingga lulus 3 bintang.</li>
      <li><b>10 menit Baca Hiwar:</b> Baca percakapan dengan harakat, gunakan tombol <i>Lihat Arti &amp; Cara Baca</i> bila perlu, lalu baca keras.</li>
      <li><b>5 menit di Kertas ini:</b> Kerjakan latihan mandiri di bawah halaman unit, lalu bawa bundel kertas ini kembali ke pesantren untuk <i>muthala'ah</i> malam!</li>
    </ol>
  </div>

  <table>
    <thead>
      <tr><th>Unit</th><th>Judul Arab</th><th>Topik</th><th>Target</th><th>Tablet</th><th>Hiwar</th><th>Kertas</th></tr>
    </thead>
    <tbody>
      {render_tracker()}
    </tbody>
  </table>
</section>

{units_html}
</body>
</html>
"""


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    OUT_HTML.write_text(build_html(), encoding="utf-8")
    print(f"Wrote printable HTML: {OUT_HTML}")

    chrome = shutil.which("google-chrome") or "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
    if Path(chrome).exists():
        res = subprocess.run(
            [chrome, "--headless=new", "--disable-gpu", f"--print-to-pdf={OUT_PDF}", OUT_HTML.as_uri()],
            capture_output=True, text=True, timeout=60,
        )
        if res.returncode == 0 and OUT_PDF.exists():
            print(f"Wrote printable PDF : {OUT_PDF} ({OUT_PDF.stat().st_size / 1024:.0f} KB)")


if __name__ == "__main__":
    main()
