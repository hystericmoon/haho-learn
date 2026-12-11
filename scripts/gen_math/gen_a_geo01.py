#!/usr/bin/env python3
"""Grows mat-A-geo-01 (Bangun Datar & Bangun Ruang, kelas 1) from 5 to 40 items.
Keeps q1-q5 untouched; adds q6-q40 (seeded) with `check` and spoken options.
Run from the repo root: python3 scripts/gen_math/gen_a_geo01.py"""
import json, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent))
from gen_fase_c import build, mk, say, CONTENT, LAKI, PEREM  # noqa: E402

TOP, EL, SK = "mat-A-geo-01", "mat-A-geometri", "mat-A-geo-01-s1"
SHAPES = {"segitiga": (3, 3), "persegi": (4, 4), "persegi panjang": (4, 4), "lingkaran": (0, 0)}


def count(r):
    sh = r.choice(list(SHAPES))
    k = r.choice(["sisi", "titik sudut"])
    v = SHAPES[sh][0 if k == "sisi" else 1]
    ex = f"{sh.capitalize()} memiliki {v} {k}." if v else f"Lingkaran tidak memiliki {k}, karena bentuknya bundar."
    return mk(f"Bangun datar {sh} mempunyai ... {k}.", str(v), "int", "Hitung sisi atau sudut pada gambar bangunnya satu per satu." if v else "Lingkaran bundar, tidak ada sudut dan sisi lurus.", ex,
              [x for x in (0, 1, 2, 3, 4, 5, 6) if x != v], pad=v)


DATAR = [("Roda sepeda berbentuk ...", "Lingkaran"), ("Jam dinding bulat berbentuk ...", "Lingkaran"), ("Sapu tangan berbentuk ...", "Persegi"),
         ("Papan catur berbentuk ...", "Persegi"), ("Pintu kelas berbentuk ...", "Persegi panjang"), ("Papan tulis berbentuk ...", "Persegi panjang"),
         ("Rambu segitiga di jalan berbentuk ...", "Segitiga"), ("Bendera segitiga berbentuk ...", "Segitiga"), ("Piring makan berbentuk ...", "Lingkaran"),
         ("Buku tulis berbentuk ...", "Persegi panjang")]


def datar(r):
    p, a = r.choice(DATAR)
    wr = [x for x in ("Lingkaran", "Persegi", "Segitiga", "Persegi panjang") if x != a]
    return mk(p, f'"{a}"', "text", "Bayangkan bentuk benda itu, lalu hitung sisi dan sudutnya.", f"{p.replace('...', a)}.".replace("berbentuk " + a + ".", "berbentuk " + a.lower() + "."), wr, audio=say(p).replace("titik-titik", "apa") + "?")


def hitung(r):
    a, b = r.randint(2, 6), r.randint(2, 6)
    s1, s2 = r.sample(["segitiga", "persegi", "lingkaran", "persegi panjang"], 2)
    return mk(f"Ada {a} {s1} dan {b} {s2}. Berapa banyak bangun semuanya?", f"{a}+{b}", "int", "Tambahkan banyak bangun pertama dan kedua.", f"{a} + {b} = {a + b} bangun.",
              [a * b, abs(a - b) if a != b else a + b + 2, a + b + 1, a + b - 1], pad=a + b)


def posisi(r):
    a, b = r.randint(2, 7), r.randint(2, 6)
    n = r.choice(["buku", "bola", "kotak pensil"])
    return mk(f"Di rak atas ada {a} {n} dan di rak bawah ada {b} {n}. Berapa {n} seluruhnya?", f"{a}+{b}", "int", "Jumlahkan benda di atas dan di bawah.", f"{a} + {b} = {a + b}.",
              [a * b, abs(a - b) if a != b else a + b + 2, a + b + 1, a + b - 1], pad=a + b)


def sisi_total(r):
    sh = r.choice(["segitiga", "persegi", "persegi panjang"]); n = r.randint(2, 4)
    v = SHAPES[sh][0]
    return mk(f"Ada {n} {sh}. Berapa jumlah seluruh sisinya?", f"{n}*{v}", "int", f"Setiap {sh} punya {v} sisi. Jumlahkan sisi tiap bangun.", f"{v} × {n} = {n * v} sisi.",
              [n + v, n * v + 1, n * v - 1, v], pad=n * v)


def sudut_gab(r):
    a, b = r.sample(["segitiga", "persegi", "persegi panjang"], 2); n, m = r.randint(1, 3), r.randint(1, 3)
    v = n * SHAPES[a][1] + m * SHAPES[b][1]
    return mk(f"Ada {n} {a} dan {m} {b}. Berapa jumlah seluruh titik sudutnya?", f"{n}*{SHAPES[a][1]}+{m}*{SHAPES[b][1]}", "int", "Hitung titik sudut tiap jenis bangun, lalu jumlahkan.",
              f"{n}×{SHAPES[a][1]} + {m}×{SHAPES[b][1]} = {v}.", [n + m, v + 1, v - 1, n * SHAPES[a][1]], pad=v)


RUANG = [("Bola basket berbentuk ...", "Bola"), ("Kelereng berbentuk ...", "Bola"), ("Dadu berbentuk ...", "Kubus"), ("Kotak sepatu berbentuk ...", "Balok"),
         ("Kardus mi instan berbentuk ...", "Balok"), ("Topi ulang tahun berbentuk ...", "Kerucut"), ("Tumpeng nasi berbentuk ...", "Kerucut"),
         ("Kotak dadu mainan ular tangga bergambar mata dadu berbentuk ...", "Kubus"), ("Bola kasti berbentuk ...", "Bola")]


def ruang(r):
    p, a = r.choice(RUANG)
    wr = [x for x in ("Kubus", "Balok", "Kerucut", "Bola") if x != a]
    return mk(p, f'"{a}"', "text", "Ingat bentuk benda itu: bundar, runcing, atau bersudut.", f"{p.replace('...', a.lower())}.".replace("berbentuk " + a.lower() + ".", "berbentuk " + a.lower() + "."), wr, audio=say(p).replace("titik-titik", "apa") + "?")


def ruang_hitung(r):
    k = r.randrange(8)
    n = r.randint(2, 4)
    if k == 0:
        p, e, v = "Sebuah kubus memiliki ... sisi.", "6", 6
    elif k == 1:
        p, e, v = "Sebuah balok memiliki ... sisi.", "6", 6
    elif k == 2:
        p, e, v = f"Ada {n} kubus. Berapa jumlah seluruh sisinya?", f"{n}*6", n * 6
    elif k == 3:
        p, e, v = f"Ada {n} balok. Berapa jumlah seluruh sisinya?", f"{n}*6", n * 6
    elif k == 4:
        p, e, v = "Sebuah kubus memiliki ... titik sudut.", "8", 8
    elif k == 5:
        p, e, v = "Sebuah balok memiliki ... rusuk.", "12", 12
    elif k == 6:
        p, e, v = f"Ada {n} dadu berbentuk kubus. Berapa jumlah seluruh titik sudutnya?", f"{n}*8", n * 8
    else:
        p, e, v = f"Ada {n} kotak berbentuk balok. Berapa jumlah seluruh rusuknya?", f"{n}*12", n * 12
    return mk(p, e, "int", "Bayangkan kotak atau dadu, lalu hitung satu per satu.", f"Jawabannya {v}.", [v + 1, v - 1, v + 2, v + 4, v - 2], pad=v)


def spoken(items):
    for it in items:
        if it["type"] == "mcq":
            o = it["options"]
            it["audio_text"] = it["audio_text"].rstrip() + " Pilih: " + ", ".join(o[:-1]) + ", atau " + o[-1] + "."
    return items


def main():
    p = CONTENT / "items" / f"{TOP}.json"
    old = json.loads(p.read_text(encoding="utf-8"))[:5]
    assert [i["id"] for i in old] == [f"{TOP}-q{n}" for n in range(1, 6)]
    new = build(TOP, EL, SK, [(1, 6, count), (1, 4, datar), (1, 4, hitung), (1, 3, posisi), (2, 4, sisi_total), (2, 3, sudut_gab),
                              (2, 3, ruang), (3, 8, ruang_hitung)], 60101, total=35, inputs=8, start=6)
    new = spoken(new)
    p.write_text(json.dumps(old + new, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"{TOP}: {len(old) + len(new)} items")


if __name__ == "__main__":
    main()
