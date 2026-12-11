#!/usr/bin/env python3
"""Generator for Matematika Fase C item banks (new topics). Fixed seed, deterministic.
Writes items/mat-C-*.json (new topics only; the 6 original topics are never touched) and
adds the topics to fase_c.json. Every item carries a `check`; answers are computed by the
same evaluator verify_math_curriculum.py uses (no answer is typed by hand).
Run from the repo root: python3 scripts/gen_math/gen_fase_c.py
"""
import json, random, re, sys
from fractions import Fraction
from decimal import Decimal
from math import gcd
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "scripts"))
from verify_math_curriculum import run_check, apply_fmt, evaluate  # noqa: E402

CONTENT = ROOT / "app/src/main/assets/content/matematika"
CP = "046/H/KR/2025"
F = Fraction
D = Decimal

NAMA = ["Ani", "Budi", "Citra", "Dewi", "Eko", "Fajar", "Gita", "Hasan", "Intan", "Joko", "Kadek", "Lestari",
        "Made", "Nia", "Oka", "Putu", "Rina", "Sari", "Tono", "Wayan", "Yanti", "Siti", "Udin", "Bayu", "Cut",
        "Daeng", "Ucok", "Maria", "Yohanes", "Nurul"]


LAKI = ["Budi", "Eko", "Fajar", "Hasan", "Joko", "Made", "Oka", "Tono", "Wayan", "Udin", "Bayu", "Daeng", "Ucok", "Yohanes", "Kadek"]
PEREM = ["Ani", "Citra", "Dewi", "Gita", "Intan", "Lestari", "Nia", "Rina", "Sari", "Yanti", "Siti", "Cut", "Maria", "Nurul", "Putu"]


def dot(n):
    return f"{int(n):,}".replace(",", ".")


def rp(n):
    return "Rp" + dot(n)


def fr(f):
    f = F(f)
    return f"{f.numerator}/{f.denominator}"


def Fx(f):  # expression literal for a Fraction
    f = F(f)
    return f"F({f.numerator},{f.denominator})"


def dec(s):  # Indonesian decimal text from a python string like "2.5"
    return str(s).replace(".", ",")


def say(p):
    s = p
    s = re.sub(r"Rp([\d.]+)", lambda m: m.group(1) + " rupiah", s)
    s = re.sub(r"(\d+)/(\d+)", r"\1 per \2", s)
    for a, b in (("+", " ditambah "), ("−", " dikurangi "), ("×", " dikali "), ("÷", " dibagi "),
                 ("=", " sama dengan "), ("...", " berapa"), ("%", " persen"), ("cm²", "sentimeter persegi"),
                 ("cm³", "sentimeter kubik"), ("m²", "meter persegi")):
        s = s.replace(a, b)
    return re.sub(r"\s+", " ", s).strip()


def pad_candidates(v, fmt):
    c = []
    if isinstance(v, (int,)) or (isinstance(v, Fraction) and v.denominator == 1):
        v = int(v)
        for m in range(0, max(1, len(str(v)) - 1)):
            c += [v + 10 ** m, v - 10 ** m, v + 2 * 10 ** m]
        c += [v * 10, v // 10]
    elif isinstance(v, Fraction):
        n, d = v.numerator, v.denominator
        c += [F(n + 1, d), F(n - 1, d), F(n, d + 1), F(n + d, d), F(n, d * 2), F(n + 2, d + 2)]
    elif isinstance(v, Decimal):
        c += [v * 10, v / 10, v + D("0.1"), v - D("0.1"), v + 1, v - 1, v * 100]
    return [x for x in c if (not isinstance(x, (int, Fraction, Decimal))) or x > 0]


def fm(v, fmt):
    try:
        return apply_fmt(v, fmt)
    except Exception:
        return None


def finish(topic, skill, el, idx, d, diff, r):
    fmt = d["fmt"]
    ans = run_check({"expr": d["expr"], "fmt": fmt})
    typ = d.get("type")
    opts = []
    if typ == "match":
        opts = list(d["match_opts"])
        assert opts == ans.split("|")
    elif typ == "order":
        opts = list(d["order_opts"])
        r.shuffle(opts)
        assert sorted(opts) == sorted(ans.split(","))
    else:
        if typ is None:
            typ = "mcq"
        if typ == "mcq":
            seen = {ans}
            wr = []
            for w in d.get("wrong", []):
                s = w if isinstance(w, str) else fm(w, fmt)
                if s and s not in seen:
                    seen.add(s)
                    wr.append(s)
            if len(wr) < 3 and "pad" in d and fmt != "text":
                for w in pad_candidates(d["pad"], fmt):
                    s = fm(w, fmt)
                    if s and s not in seen:
                        seen.add(s)
                        wr.append(s)
                    if len(wr) >= 3:
                        break
            assert len(wr) >= 3, (topic, d["p"], ans, wr)
            r.shuffle(wr)
            opts = wr[:3] + [ans]
            r.shuffle(opts)
    it = {
        "id": f"{topic}-q{idx}", "skill_id": skill, "cp_ref": f"{CP}:{el}", "type": typ,
        "prompt": d["p"], "audio_text": d.get("audio") or say(d["p"]),
        "options": opts, "answer": ans, "hint": d["hint"], "explanation": d["ex"], "difficulty": diff,
        "check": {"expr": d["expr"], "fmt": fmt},
    }
    if d.get("vis"):
        it["visual"] = d["vis"]
    return it


def convertible(d):
    if d.get("mcq") or d.get("type"):
        return False
    return d["fmt"] in ("int", "dec", "frac") or d["fmt"].startswith("unit:")


def to_input(d):
    d = dict(d)
    if d["fmt"].startswith("unit:"):  # the unit is already in the prompt after the dots
        v = evaluate(d["expr"])
        try:
            apply_fmt(v, "int")
            d["fmt"] = "int"
        except Exception:
            d["fmt"] = "dec"
    d["type"] = "input"
    return d


def build(topic, el, skill, plan, seed, total=40, inputs=None, start=1):
    r = random.Random(seed)
    items, seen = [], set()
    ds = []
    for diff, count, fn in plan:
        got, tries = 0, 0
        while got < count:
            tries += 1
            assert tries < 600, (topic, fn.__name__)
            try:
                d = fn(r)
            except AssertionError:
                continue
            if d["p"] in seen:
                continue
            seen.add(d["p"])
            ds.append((d, diff))
            got += 1
    assert len(ds) == total, (topic, len(ds))
    other = sum(1 for d, _ in ds if d.get("type") in ("order", "match"))
    need = max(0, 11 - other) if inputs is None else inputs
    elig = [i for i, (d, _) in enumerate(ds) if convertible(d)]
    assert len(elig) >= need, (topic, len(elig), need)
    pick = set(r.sample(elig, need))
    for i in pick:
        ds[i] = (to_input(ds[i][0]), ds[i][1])
    for i, (d, diff) in enumerate(ds):
        items.append(finish(topic, skill, el, i + start, d, diff, r))
    return items


def mk(p, expr, fmt, hint, ex, wrong=(), pad=None, **kw):
    return dict(p=p, expr=expr, fmt=fmt, hint=hint, ex=ex, wrong=list(wrong), pad=pad, **kw)


# ======================================================== mat-C-bil-03
def b3_nilai(r):
    n = r.randint(100001, 999999)
    s = str(n)
    k = r.randint(0, 5)
    dg = s[5 - k]
    assert dg != "0" and s.count(dg) == 1
    dg = int(dg)
    v = dg * 10 ** k
    return mk(f"Nilai angka {dg} pada bilangan {dot(n)} adalah ...", f"{dg}*{10**k}", "int",
              "Lihat angka itu ada di tempat satuan, puluhan, ratusan, ribuan, dan seterusnya.",
              f"Angka {dg} berada di tempat bernilai {dot(10**k)}, jadi nilainya {dg} × {dot(10**k)} = {dot(v)}.",
              [dg, dg * 10 ** (k + 1), dg * 10 ** max(k - 1, 0) if k > 0 else dg * 100, 10 ** k], pad=v)


def b3_bulat(r):
    p = r.choice([10, 100, 1000, 10000])
    nm = {10: "puluhan", 100: "ratusan", 1000: "ribuan", 10000: "puluh ribuan"}[p]
    x = r.randint(1200, 989999)
    x = x if x % p else x + 7
    ans = (x + p // 2) // p * p
    fl = x // p * p
    other = 1000 if p == 100 else 100
    return mk(f"Bulatkan {dot(x)} ke {nm} terdekat. Hasilnya ...", f"round_to({x},{p})", "int",
              f"Lihat angka di tempat sebelah kanan. Jika 5 atau lebih, naik. Jika kurang dari 5, tetap.",
              f"Pembulatan ke {nm} terdekat memberi {dot(ans)}.",
              [fl, fl + p, (x + other // 2) // other * other, ans + p, ans - p], pad=ans)


def b3_tambah(r):
    a = r.randint(100000, 600000)
    b = r.randint(10000, 399999)
    sa, sb = str(a).zfill(6), str(b).zfill(6)
    nocarry = int("".join(str((int(x) + int(y)) % 10) for x, y in zip(sa, sb)))
    assert a + b < 1000000 and nocarry != a + b
    return mk(f"Hitunglah: {dot(a)} + {dot(b)} = ...", f"{a}+{b}", "int",
              "Jumlahkan dari satuan. Jangan lupa angka simpanan.",
              f"{dot(a)} + {dot(b)} = {dot(a + b)}.", [nocarry, a + b + 1000, a + b - 100, a + b + 10000], pad=a + b)


def b3_kurang(r):
    a = r.randint(200000, 999999)
    b = r.randint(10000, a - 1000)
    sa, sb = str(a).zfill(6), str(b).zfill(6)
    assert any(int(x) < int(y) for x, y in zip(sa, sb))
    nb = int("".join(str(abs(int(x) - int(y))) for x, y in zip(sa, sb)))
    s = a - b
    return mk(f"Hitunglah: {dot(a)} − {dot(b)} = ...", f"{a}-{b}", "int",
              "Jika angka atas lebih kecil, pinjam dari angka di sebelah kiri.",
              f"{dot(a)} − {dot(b)} = {dot(s)}.", [nb, s + 1000, s - 100, s + 10000], pad=s)


CTX5 = [("Koperasi sekolah membeli {a} dus pensil. Setiap dus berisi {b} batang. Berapa batang pensil seluruhnya?"),
        ("Pak Tani memanen {a} karung jagung. Setiap karung berisi {b} kg. Berapa kg jagung seluruhnya?"),
        ("Toko Bu {n} menerima {a} peti jeruk. Setiap peti berisi {b} buah. Berapa buah jeruk seluruhnya?"),
        ("Sebuah pabrik roti membuat {a} loyang roti. Setiap loyang berisi {b} roti. Berapa roti seluruhnya?")]


def b3_kali(r):
    a, b = r.randint(12, 48), r.randint(24, 96)
    t = r.choice(CTX5).format(a=a, b=b, n=r.choice(PEREM))
    p = a * b
    return mk(t, f"{a}*{b}", "int", "Banyak kelompok dikali isi tiap kelompok.",
              f"{a} × {b} = {dot(p)}.", [a + b, p * 10, p // 10 if p % 10 == 0 else p + 100, (a - 1) * b], pad=p)


def b3_taksir(r):
    x, y = r.randint(2500, 9499), r.randint(1500, 8499)
    op = r.choice(["+", "-"])
    if op == "-" and x <= y:
        x, y = y + 1000, x
    rx, ry = (x + 500) // 1000 * 1000, (y + 500) // 1000 * 1000
    sg = "+" if op == "+" else "−"
    ex = f"round_to({x},1000){op}round_to({y},1000)"
    ans = rx + ry if op == "+" else rx - ry
    exact = x + y if op == "+" else x - y
    r100 = ((x + 50) // 100 * 100 + (y + 50) // 100 * 100) if op == "+" else ((x + 50) // 100 * 100 - (y + 50) // 100 * 100)
    fl = (x // 1000 * 1000 + y // 1000 * 1000) if op == "+" else (x // 1000 * 1000 - y // 1000 * 1000)
    assert ans > 0
    return mk(f"Taksirlah hasil {dot(x)} {sg} {dot(y)} dengan membulatkan setiap bilangan ke ribuan terdekat.",
              ex, "int", "Bulatkan dulu tiap bilangan ke ribuan terdekat, baru hitung.",
              f"{dot(x)} ≈ {dot(rx)} dan {dot(y)} ≈ {dot(ry)}. Hasil taksiran: {dot(ans)}.",
              [exact, r100, fl, ans + 1000], pad=ans)


def b3_bagi(r):
    k, q = r.randint(12, 40), r.randint(120, 900)
    t = k * q
    c = r.choice([f"Sebanyak {dot(t)} butir telur dibagi sama banyak ke {k} warung. Setiap warung mendapat ... butir.",
                  f"Koperasi membagikan {dot(t)} buku tulis sama banyak kepada {k} sekolah. Tiap sekolah mendapat ... buku."])
    return mk(c, f"{t}//{k}", "int", "Gunakan pembagian bersusun.", f"{dot(t)} : {k} = {dot(q)}.",
              [q * 10, q // 10 if q % 10 == 0 else q + 10, t - k, q + k], pad=q)


def b3_multi(r):
    if r.random() < 0.5:
        a, b = r.randint(20000, 90000), r.randint(10000, 80000)
        c = r.randint(5000, a + b - 5000)
        c = c // 500 * 500
        n = r.choice(LAKI)
        return mk(f"Pak {n} memanen {dot(a)} kg padi pada minggu pertama dan {dot(b)} kg pada minggu kedua. "
                  f"Sebanyak {dot(c)} kg dijual ke koperasi. Berapa kg padi yang tersisa?",
                  f"({a}+{b})-{c}", "int", "Jumlahkan dua hasil panen dulu, lalu kurangi yang dijual.",
                  f"{dot(a)} + {dot(b)} = {dot(a + b)}. Lalu {dot(a + b)} − {dot(c)} = {dot(a + b - c)}.",
                  [a + b, a + b + c, a - c, b - c if b > c else a + b - c + 1000], pad=a + b - c)
    a, b = r.randint(150000, 400000), r.randint(100000, 300000)
    c = (r.randint(50000, a + b - 100000)) // 5000 * 5000
    n = r.choice(NAMA)
    return mk(f"{n} menabung {rp(a)} pada bulan Januari dan {rp(b)} pada bulan Februari. "
              f"Ia mengambil {rp(c)} untuk membeli sepeda. Berapa sisa tabungannya?",
              f"({a}+{b})-{c}", "rp", "Jumlahkan tabungan dulu, lalu kurangi uang yang diambil.",
              f"{rp(a)} + {rp(b)} = {rp(a + b)}. Lalu {rp(a + b)} − {rp(c)} = {rp(a + b - c)}.",
              [a + b, a + b + c, a - c, a + b - c + 10000], pad=a + b - c)


def b3_banding(r):
    n = r.randint(100000, 899999)
    s = list(str(n))
    vals = {n}
    while len(vals) < 4:
        t = s[:]
        i = r.randint(0, 4)
        t[i], t[i + 1] = t[i + 1], t[i]
        vals.add(int("".join(t)))
    vals = sorted(vals)
    big = r.random() < 0.5
    sh = vals[:]
    r.shuffle(sh)
    ans = max(vals) if big else min(vals)
    return mk(f"Bilangan {'terbesar' if big else 'terkecil'} di antara {', '.join(dot(v) for v in sh)} adalah ...",
              f"{'max' if big else 'min'}([{','.join(map(str, sh))}])", "int",
              "Bandingkan angka dari tempat paling kiri.",
              f"Bandingkan dari angka paling kiri. Bilangan {'terbesar' if big else 'terkecil'} adalah {dot(ans)}.",
              [v for v in vals if v != ans], mcq=True)


def topic_b3():
    return build("mat-C-bil-03", "mat-C-bilangan", "mat-C-bil-03-s1",
                 [(1, 5, b3_nilai), (1, 5, b3_bulat), (1, 4, b3_tambah), (1, 3, b3_banding), (2, 5, b3_kurang),
                  (2, 5, b3_kali), (2, 4, b3_taksir), (2, 3, b3_bagi), (3, 6, b3_multi)], 50301)


# ======================================================== mat-C-bil-04
def prop(r, d):
    return r.randint(1, d - 1)


MULT_PAIRS = [(4, 2), (6, 2), (6, 3), (8, 2), (8, 4), (10, 2), (10, 5), (12, 3), (12, 4), (12, 6), (9, 3)]
GEN_PAIRS = [(2, 3), (3, 4), (2, 5), (3, 5), (4, 5), (5, 6), (3, 8), (4, 6), (6, 8), (4, 10), (6, 10), (5, 8), (6, 9), (3, 7), (2, 7)]


def _addsub(r, op, pairs, story=False):
    b, d = r.choice(pairs)
    if r.random() < 0.5:
        b, d = d, b
    if pairs is MULT_PAIRS and b < d:
        b, d = d, b
    a, c = prop(r, b), prop(r, d)
    x, y = F(a, b), F(c, d)
    if op == "-":
        if x < y:
            a, b, c, d = c, d, a, b
            x, y = y, x
        assert x != y
        ans = x - y
        wr = [F(a - c, b - d) if b != d and (b - d) > 0 and a > c else F(a - c, b), F(a - c, b * d) if a > c else F(a, b * d),
              F(abs(a - c), max(b, d)), F(abs(a - c), b + d)]
        assert ans > 0
    else:
        ans = x + y
        wr = [F(a + c, b + d), F(a + c, b * d), F(a + c, max(b, d)), F(a + c, min(b, d))]
    return a, b, c, d, x, y, ans, wr


def b4_add_mult(r):
    a, b, c, d, x, y, ans, wr = _addsub(r, "+", MULT_PAIRS)
    return mk(f"Hitunglah: {a}/{b} + {c}/{d} = ...", f"{Fx(x)}+{Fx(y)}", "frac", "Samakan penyebutnya lebih dulu.",
              f"Penyebut disamakan jadi {b}: {a}/{b} + {c * (b // d)}/{b}. Hasilnya {frac_txt(ans)}.", wr, pad=ans)


def b4_sub_mult(r):
    a, b, c, d, x, y, ans, wr = _addsub(r, "-", MULT_PAIRS)
    k = b // d if b % d == 0 else d // b
    return mk(f"Hitunglah: {a}/{b} − {c}/{d} = ...", f"{Fx(x)}-{Fx(y)}", "frac", "Samakan penyebutnya lebih dulu.",
              f"Setelah penyebut disamakan, selisihnya adalah {fr(ans)}.", wr, pad=ans)


def b4_kpk(r):
    b, d = r.choice([(4, 6), (6, 8), (8, 12), (4, 10), (6, 10), (10, 15), (6, 9), (9, 12), (4, 6), (8, 12), (6, 15)])
    a, c = 1, 1
    return mk(f"Penyebut persekutuan terkecil untuk menjumlahkan {a}/{b} dan {c}/{d} adalah ...", f"kpk({b},{d})", "int",
              "Cari KPK dari kedua penyebut.", f"KPK dari {b} dan {d} adalah {kpk_(b, d)}.",
              [b * d, b + d, gcd(b, d), max(b, d)], pad=kpk_(b, d))


def kpk_(a, b):
    return a * b // gcd(a, b)


def b4_senilai(r):
    b = r.choice([2, 3, 4, 5, 6]); a = prop(r, b)
    m = r.choice([2, 3, 4, 5])
    n = a * m
    return mk(f"{a}/{b} = .../{b * m}", f"{a}*{m}", "int", "Kalikan penyebut dan pembilang dengan bilangan yang sama.",
              f"{b} × {m} = {b * m}, jadi pembilang juga dikali {m}: {a} × {m} = {n}.",
              [a + m, m, a + (b * m - b), b * m], pad=n)


def b4_sederhana(r):
    g = r.choice([2, 3, 4, 5]); b = r.choice([3, 4, 5, 6, 7]); a = prop(r, b)
    assert gcd(a, b) == 1
    n, d = a * g, b * g
    return mk(f"Bentuk paling sederhana dari {n}/{d} adalah ...", f"F({n},{d})", "frac", "Bagi pembilang dan penyebut dengan FPB.",
              f"FPB {n} dan {d} adalah {g}, jadi {n}/{d} = {a}/{b}.", [F(n // g, d), F(n, d // g), F(n - g, d - g) if d > g else F(n, d), F(n + 1, d + 1)], pad=F(a, b))


def b4_add_gen(r):
    a, b, c, d, x, y, ans, wr = _addsub(r, "+", GEN_PAIRS)
    return mk(f"Hitunglah: {a}/{b} + {c}/{d} = ...", f"{Fx(x)}+{Fx(y)}", "frac", "Cari KPK penyebut, lalu samakan penyebutnya.",
              f"Hasil penjumlahan {a}/{b} + {c}/{d} adalah {frac_txt(ans)}.", wr, pad=ans)


def b4_sub_gen(r):
    a, b, c, d, x, y, ans, wr = _addsub(r, "-", GEN_PAIRS)
    return mk(f"Hitunglah: {a}/{b} − {c}/{d} = ...", f"{Fx(x)}-{Fx(y)}", "frac", "Cari KPK penyebut, lalu samakan penyebutnya.",
              f"Setelah penyebut disamakan, hasil pengurangannya adalah {fr(ans)}.", wr, pad=ans)


THINGS = [("Ibu membeli {a}/{b} kg gula dan {c}/{d} kg tepung.", "kg"), ("Pak {n} membeli {a}/{b} liter minyak dan {c}/{d} liter air tebu.", "liter"),
          ("Penjahit memakai {a}/{b} m kain biru dan {c}/{d} m kain merah.", "m"), ("Sebuah ember berisi {a}/{b} liter air. Lalu ditambah {c}/{d} liter.", "liter")]


def b4_story_add(r):
    a, b, c, d, x, y, ans, wr = _addsub(r, "+", GEN_PAIRS)
    t, u = r.choice(THINGS)
    q = "Berapa jumlah seluruhnya?"
    p = t.format(a=a, b=b, c=c, d=d, n=r.choice(LAKI)) + f" {q} (dalam {u})"
    return mk(p, f"{Fx(x)}+{Fx(y)}", "frac", "Samakan penyebut, lalu jumlahkan.", f"{a}/{b} + {c}/{d} = {frac_txt(ans)} {u}.", wr, pad=ans)


def frac_txt(v):
    v = F(v)
    w = v.numerator // v.denominator
    rem = v - w
    if rem == 0:
        return str(w)
    return (f"{w} " if w else "") + fr(rem)


def b4_compare(r):
    b, d = r.choice(GEN_PAIRS)
    a, c = prop(r, b), prop(r, d)
    x, y = F(a, b), F(c, d)
    assert x != y
    return mk(f"Manakah yang lebih besar: {a}/{b} atau {c}/{d}?", f"max({Fx(x)},{Fx(y)})", "frac",
              "Samakan penyebutnya agar mudah dibandingkan.", f"Pecahan yang lebih besar adalah {fr(max(x, y))}.",
              [min(x, y), F(a + c, b + d), F(a * c, b * d) if F(a * c, b * d) not in (x, y) else F(a + 1, b)], pad=max(x, y))


def b4_story_multi(r):
    b, d = r.choice(GEN_PAIRS)
    a, c = prop(r, b), prop(r, d)
    w = r.choice([1, 2, 3])
    x, y = F(a, b), F(c, d)
    ans = w - x - y
    assert ans > 0
    n = r.choice(["pita", "tali rafia"])
    return mk(f"Sebuah {n} panjangnya {w} m. Dipakai {a}/{b} m untuk hiasan dan {c}/{d} m untuk ikatan. Berapa m sisanya?",
              f"{w}-{Fx(x)}-{Fx(y)}", "frac", "Jumlahkan yang dipakai, lalu kurangkan dari panjang awal.",
              f"Dipakai {frac_txt(x + y)} m. Sisa: {w} − {frac_txt(x + y)} = {frac_txt(ans)} m.",
              [w - x, x + y, F(w) - F(a + c, b + d) if F(w) - F(a + c, b + d) > 0 else x + y, F(w) + x + y], pad=ans)


def b4_missing(r):
    b, d = r.choice(GEN_PAIRS)
    a, c = prop(r, b), prop(r, d)
    x, y = F(a, b), F(c, d)
    s = x + y
    assert s < 1
    return mk(f"{a}/{b} + ... = {fr(s)}. Pecahan yang hilang adalah ...", f"{Fx(s)}-{Fx(x)}", "frac",
              "Kurangkan jumlahnya dengan pecahan yang diketahui.", f"{fr(s)} − {a}/{b} = {fr(y)}.",
              [F(s.numerator - a, s.denominator), F(s.numerator + a, s.denominator), F(abs(s.numerator - a), max(1, abs(s.denominator - b))), s + x], pad=y)


def topic_b4():
    return build("mat-C-bil-04", "mat-C-bilangan", "mat-C-bil-04-s1",
                 [(1, 5, b4_add_mult), (1, 4, b4_sub_mult), (1, 3, b4_kpk), (1, 3, b4_senilai), (2, 2, b4_sederhana),
                  (2, 5, b4_add_gen), (2, 4, b4_sub_gen), (2, 4, b4_story_add), (2, 3, b4_compare),
                  (3, 4, b4_story_multi), (3, 3, b4_missing)], 50402)


# ======================================================== mat-C-bil-05
def b5_fx_int(r):
    b = r.choice([3, 4, 5, 6, 8]); a = prop(r, b); n = r.choice([2, 3, 4, 5, 6, 7, 9])
    x = F(a, b) * n
    return mk(f"Hitunglah: {a}/{b} × {n} = ...", f"{Fx(F(a, b))}*{n}", "frac", "Kalikan pembilang dengan bilangan bulat.",
              f"{a}/{b} × {n} = {a * n}/{b} = {frac_txt(x)}.", [F(a, b * n), F(a, b), F(a + n, b), F(a * n, b * n) if F(a * n, b * n) != x else F(a, b) + n], pad=x)


def b5_dx_int(r):
    a = r.choice(["1.2", "2.5", "0.4", "1.5", "3.2", "0.8", "2.4", "4.5"]); n = r.choice([3, 4, 5, 6, 7, 9])
    v = D(a) * n
    return mk(f"Hitunglah: {dec(a)} × {n} = ...", f'D("{a}")*{n}', "dec", "Kalikan tanpa koma, lalu letakkan koma kembali.",
              f"{dec(a)} × {n} = {dec(str(v.normalize()) if v != v.to_integral_value() else int(v))}.",
              [v * 10, v / 10, D(a) + n, v * 100], pad=v)


def b5_f2d(r):
    a, b = r.choice([(1, 2), (3, 4), (1, 5), (2, 5), (3, 5), (7, 10), (1, 4), (3, 20), (1, 8), (4, 5), (9, 20), (17, 20)])
    v = F(a, b)
    return mk(f"Bentuk desimal dari {a}/{b} adalah ...", f"F({a},{b})", "dec", "Ubah penyebut menjadi 10, 100, atau bagi pembilang dengan penyebut.",
              f"{a} : {b} = {dec(str(D(a) / D(b)))}.", [D(f"{a}.{b}"), D(f"0.{a}{b}"), D(a) / D(b) * 10, D(a) / D(b) / 10], pad=D(a) / D(b))


def b5_ff(r):
    b, d = r.choice([(2, 3), (3, 4), (2, 5), (3, 5), (4, 5), (5, 6), (3, 8), (5, 8), (4, 9)]); a, c = prop(r, b), prop(r, d)
    x = F(a, b) * F(c, d)
    return mk(f"Hitunglah: {a}/{b} × {c}/{d} = ...", f"{Fx(F(a, b))}*{Fx(F(c, d))}", "frac", "Kalikan pembilang dengan pembilang, penyebut dengan penyebut.",
              f"{a} × {c} = {a * c} dan {b} × {d} = {b * d}. Hasil: {fr(x)}.",
              [F(a + c, b + d), F(a * c, b + d), F(a, b) / F(c, d), F(a + c, b * d)], pad=x)


def b5_fdiv(r):
    b, d = r.choice([(2, 3), (3, 4), (2, 5), (3, 5), (4, 5), (5, 6), (3, 8), (5, 8)]); a, c = prop(r, b), prop(r, d)
    x, y = F(a, b), F(c, d)
    ans = x / y
    return mk(f"Hitunglah: {a}/{b} ÷ {c}/{d} = ...", f"{Fx(x)}/{Fx(y)}", "frac", "Mengubah pembagian menjadi perkalian dengan kebalikan pecahan kedua.",
              f"{a}/{b} ÷ {c}/{d} = {a}/{b} × {d}/{c} = {frac_txt(ans)}.", [x * y, 1 / ans, F(a + d, b + c), F(a * c, b * d) + 1], pad=ans)


def b5_dd(r):
    a, b = r.choice([("0.4", "0.3"), ("0.5", "0.6"), ("1.2", "0.5"), ("0.8", "0.2"), ("2.5", "0.4"), ("0.7", "0.9"), ("1.5", "1.2"),
                    ("0.6", "0.6"), ("0.9", "0.3"), ("3.5", "0.2")])
    v = D(a) * D(b)
    return mk(f"Hitunglah: {dec(a)} × {dec(b)} = ...", f'D("{a}")*D("{b}")', "dec", "Kalikan tanpa koma, lalu hitung jumlah angka di belakang koma kedua bilangan.",
              f"{dec(a)} × {dec(b)} = {dec(str(v.normalize()))}.", [v * 10, v / 10, D(a) + D(b), v * 100], pad=v)


def b5_story_harga(r):
    q = r.choice(["0.5", "1.5", "2.5", "3.5", "4.5"]); p = 500 * r.randint(12, 50)
    w = r.choice(["beras", "gula pasir", "telur", "daging ayam", "bawang merah", "kopi"])
    v = D(q) * p
    return mk(f"Harga 1 kg {w} adalah {rp(p)}. {r.choice(NAMA)} membeli {dec(q)} kg. Berapa uang yang harus dibayar?",
              f'D("{q}")*{p}', "rp", "Kalikan harga satu kg dengan banyak kg.", f"{rp(p)} × {dec(q)} = {rp(int(v))}.",
              [p * int(D(q)), p * (int(D(q)) + 1), int(v) * 10, int(v) // 10], pad=int(v))


def b5_ddiv(r):
    dv = r.choice(["0.2", "0.4", "0.5", "0.6", "1.5", "2.5", "0.3"]); q = r.randint(3, 12)
    x = D(dv) * q
    xs = str(x.normalize())
    return mk(f"Hitunglah: {dec(xs)} ÷ {dec(dv)} = ...", f'D("{xs}")/D("{dv}")', "dec", "Kalikan kedua bilangan dengan 10 supaya pembagi menjadi bilangan bulat.",
              f"{dec(xs)} ÷ {dec(dv)} = {q}.", [q * 10, D(q) / 10, q + 1, q * 100], pad=q)


def b5_story_ff(r):
    b, d = r.choice([(2, 3), (3, 4), (4, 5), (5, 6), (3, 8), (4, 9)]); a, c = prop(r, b), prop(r, d)
    x, y = F(a, b), F(c, d)
    t = r.choice([("Kebun Pak {n} seluas {a}/{b} ha. Sebanyak {c}/{d} bagian kebun ditanami cabai. Berapa ha luas kebun cabai?", "ha"),
                  ("Bu {n} punya {a}/{b} kg tepung. Sebanyak {c}/{d} bagian dipakai membuat kue. Berapa kg tepung yang dipakai?", "kg")])
    return mk(t[0].format(n=r.choice(LAKI if "Pak" in t[0] else PEREM), a=a, b=b, c=c, d=d), f"{Fx(x)}*{Fx(y)}", "frac", "Cari 'bagian dari' berarti kalikan kedua pecahan.",
              f"{a}/{b} × {c}/{d} = {fr(x * y)} {t[1]}.", [x + y, x / y, y, F(a + c, b * d)], pad=x * y)


def b5_f_div_int(r):
    b = r.choice([2, 3, 4, 5, 8]); a = prop(r, b) if b > 2 else 1; n = r.choice([2, 3, 4, 5, 6]); a = max(1, a)
    x = F(a, b) / n
    return mk(f"Tali sepanjang {a}/{b} m dipotong menjadi {n} bagian sama panjang. Berapa m panjang tiap potongan?",
              f"{Fx(F(a, b))}/{n}", "frac", "Membagi pecahan dengan bilangan bulat sama dengan mengalikan dengan 1/bilangan itu.",
              f"{a}/{b} ÷ {n} = {fr(x)} m.", [F(a, b) * n, F(n * b, a), F(a, b) + F(1, n), F(a, b + n)], pad=x)


def topic_b5():
    return build("mat-C-bil-05", "mat-C-bilangan", "mat-C-bil-05-s1",
                 [(1, 4, b5_fx_int), (1, 4, b5_dx_int), (1, 2, b5_f2d), (1, 4, b5_ff), (2, 5, b5_fdiv), (2, 5, b5_dd),
                  (2, 5, b5_story_harga), (2, 3, b5_ddiv), (3, 5, b5_story_ff), (3, 3, b5_f_div_int)], 50503)


# ======================================================== mat-C-geo-03
def g3_count(r):
    shape, what = r.choice([(s, w) for s in ("kubus", "balok") for w in ("sisi", "rusuk", "titik sudut")])
    v = {"sisi": 6, "rusuk": 12, "titik sudut": 8}[what]
    return mk(f"Sebuah {shape} memiliki ... {what}.", str(v), "int", "Bayangkan kotak atau dadu, lalu hitung satu per satu.",
              f"Kubus dan balok sama-sama memiliki 6 sisi, 12 rusuk, dan 8 titik sudut. Jadi jawabannya {v}.",
              [x for x in (6, 8, 12, 4, 10, 14) if x != v], pad=v)


def g3_sisi_sq(r):
    s = r.randint(3, 15)
    return mk(f"Sebuah kubus mempunyai rusuk {s} cm. Luas satu sisinya adalah ... cm².", f"{s}*{s}", "unit:cm²",
              "Satu sisi kubus berbentuk persegi.", f"Luas persegi = sisi × sisi = {s} × {s} = {s * s} cm².",
              [4 * s, 2 * s, s ** 3, 6 * s * s], pad=s * s)


def g3_kawat(r):
    if r.random() < 0.5:
        s = r.randint(4, 20)
        return mk(f"Pak {r.choice(LAKI)} membuat kerangka kubus dari kawat. Panjang rusuk kubus {s} cm. Panjang kawat yang diperlukan ... cm.",
                  f"12*{s}", "unit:cm", "Kubus memiliki 12 rusuk yang sama panjang.", f"12 × {s} = {12 * s} cm.",
                  [6 * s, 8 * s, 4 * s, 12 + s], pad=12 * s)
    p, l, t = r.randint(10, 30), r.randint(5, 20), r.randint(4, 15)
    return mk(f"Kerangka balok dibuat dari kawat dengan ukuran {p} cm × {l} cm × {t} cm. Panjang kawat seluruhnya ... cm.",
              f"4*({p}+{l}+{t})", "unit:cm", "Balok punya 4 rusuk panjang, 4 rusuk lebar, dan 4 rusuk tinggi.",
              f"4 × ({p} + {l} + {t}) = {4 * (p + l + t)} cm.", [2 * (p + l + t), p + l + t, p * l * t, 12 * p], pad=4 * (p + l + t))


def g3_sisi_hadap(r):
    lab = r.sample(range(1, 7), 6)
    row = lab[:4]
    top, bot = lab[4], lab[5]
    pos = r.choice([1, 2])
    pairs = {row[0]: row[2], row[2]: row[0], row[1]: row[3], row[3]: row[1], top: bot, bot: top}
    q = r.choice(lab)
    names = ["pertama", "kedua", "ketiga", "keempat"]
    p = (f"Jaring kubus berbentuk salib: empat persegi berderet bernomor {row[0]}, {row[1]}, {row[2]}, {row[3]} "
         f"(dari kiri ke kanan). Persegi bernomor {top} menempel di atas persegi {names[pos]}, dan persegi bernomor {bot} "
         f"menempel di bawahnya. Setelah dilipat, sisi yang berhadapan dengan sisi {q} adalah nomor ...")
    return mk(p, str(pairs[q]), "int", "Dalam satu deret empat persegi, persegi pertama berhadapan dengan ketiga, dan kedua dengan keempat. Persegi atas berhadapan dengan persegi bawah.",
              f"Sisi yang berhadapan dengan sisi {q} adalah sisi {pairs[q]}.", [x for x in lab if x != pairs[q] and x != q], pad=pairs[q], mcq=True)


def g3_lp_kubus(r):
    s = r.randint(3, 15)
    return mk(f"Luas permukaan kubus dengan panjang rusuk {s} cm adalah ... cm².", f"6*{s}*{s}", "unit:cm²",
              "Kubus punya 6 sisi persegi yang sama.", f"6 × {s} × {s} = {6 * s * s} cm².",
              [s ** 3, 4 * s * s, 6 * s, s * s], pad=6 * s * s)


def g3_lp_balok(r):
    p, l, t = r.randint(6, 20), r.randint(4, 12), r.randint(3, 10)
    a = 2 * (p * l + p * t + l * t)
    return mk(f"Balok berukuran panjang {p} cm, lebar {l} cm, dan tinggi {t} cm. Luas permukaan balok itu ... cm².",
              f"2*({p}*{l}+{p}*{t}+{l}*{t})", "unit:cm²", "Hitung tiga pasang sisi yang sama: alas-atas, depan-belakang, kiri-kanan.",
              f"2 × ({p}×{l} + {p}×{t} + {l}×{t}) = {a} cm².", [p * l * t, p * l + p * t + l * t, 2 * (p + l + t), a + p * l], pad=a)


def g3_story(r):
    k = r.choice(["tanpa tutup", "kubus5", "cat"])
    if k == "tanpa tutup":
        p, l, t = r.randint(20, 60), r.randint(15, 40), r.randint(10, 30)
        a = p * l + 2 * (p * t + l * t)
        return mk(f"Kardus tanpa tutup berbentuk balok berukuran {p} cm × {l} cm × {t} cm. Luas karton yang diperlukan ... cm².",
                  f"{p}*{l}+2*({p}*{t}+{l}*{t})", "unit:cm²", "Tanpa tutup berarti hanya ada 5 sisi.",
                  f"Alas {p}×{l} ditambah 4 sisi tegak 2×({p}×{t} + {l}×{t}) = {a} cm².",
                  [2 * (p * l + p * t + l * t), p * l * t, 2 * (p * t + l * t), p * l + p * t + l * t], pad=a)
    if k == "kubus5":
        s = r.randint(30, 80)
        return mk(f"Bak mandi berbentuk kubus tanpa tutup dengan rusuk {s} cm. Dinding dalam dan dasarnya dicat. Luas yang dicat ... cm².",
                  f"5*{s}*{s}", "unit:cm²", "Kubus tanpa tutup punya 5 sisi.", f"5 × {s} × {s} = {5 * s * s} cm².",
                  [6 * s * s, 4 * s * s, s ** 3, 5 * s], pad=5 * s * s)
    s = r.choice([10, 20, 30, 40, 50])
    pr = r.choice([100, 200, 300])
    a = 6 * s * s
    return mk(f"Kotak kayu kubus berrusuk {s} cm dicat seluruh permukaannya. Biaya cat {rp(pr)} tiap 100 cm². Berapa biaya cat seluruhnya?",
              f"6*{s}*{s}//100*{pr}", "rp", "Cari luas permukaan, lalu bagi 100 cm² dan kalikan harga.",
              f"Luas permukaan = {a} cm². {a} : 100 = {a // 100}. {a // 100} × {rp(pr)} = {rp(a // 100 * pr)}.",
              [s * s // 100 * pr, a * pr, s ** 3 // 100 * pr, a // 100 * pr * 2], pad=a // 100 * pr)


def g3_rusuk(r):
    s = r.randint(4, 15)
    if r.random() < 0.5:
        return mk(f"Jumlah panjang seluruh rusuk sebuah kubus adalah {12 * s} cm. Panjang satu rusuknya ... cm.", f"{12 * s}//12", "unit:cm",
                  "Kubus punya 12 rusuk sama panjang.", f"{12 * s} : 12 = {s} cm.", [12 * s // 6, 12 * s // 4, 12 * s - 12, 12 * s // 8], pad=s)
    return mk(f"Luas satu sisi sebuah kubus adalah {s * s} cm². Panjang rusuk kubus itu ... cm.", f"{s}", "unit:cm",
              "Sisi kubus berbentuk persegi. Cari bilangan yang jika dikali dirinya sendiri hasilnya sama dengan luas.",
              f"{s} × {s} = {s * s}, jadi rusuknya {s} cm.", [s * s // 2 if (s * s) % 2 == 0 else s * 2, s * s, s * 4, s + 1], pad=s)


def topic_g3():
    return build("mat-C-geo-03", "mat-C-geometri", "mat-C-geo-03-s1",
                 [(1, 6, g3_count), (1, 4, g3_sisi_sq), (1, 4, g3_kawat), (2, 4, g3_sisi_hadap), (2, 6, g3_lp_kubus),
                  (2, 6, g3_lp_balok), (3, 6, g3_story), (3, 4, g3_rusuk)], 50603)


# ======================================================== mat-C-ukur-02
def u2_basic(r):
    k = r.choice(["pp", "segitiga", "jajar", "trapesium", "belah"])
    if k == "pp":
        p, l = r.randint(6, 25), r.randint(4, 15)
        return mk(f"Luas persegi panjang dengan panjang {p} cm dan lebar {l} cm adalah ... cm².", f"{p}*{l}", "unit:cm²", "Luas = panjang × lebar.",
                  f"{p} × {l} = {p * l} cm².", [2 * (p + l), p + l, p * l // 2 if p * l % 2 == 0 else p * l + 1], pad=p * l)
    if k == "segitiga":
        a, t = r.randint(4, 20) * 2, r.randint(3, 14)
        return mk(f"Segitiga memiliki alas {a} cm dan tinggi {t} cm. Luasnya ... cm².", f"{a}*{t}//2", "unit:cm²", "Luas segitiga = ½ × alas × tinggi.",
                  f"½ × {a} × {t} = {a * t // 2} cm².", [a * t, a + t, 2 * a * t], pad=a * t // 2)
    if k == "jajar":
        a, t = r.randint(6, 20), r.randint(4, 12)
        s = t + r.randint(1, 5)
        return mk(f"Jajar genjang memiliki alas {a} cm, tinggi {t} cm, dan sisi miring {s} cm. Luasnya ... cm².", f"{a}*{t}", "unit:cm²", "Luas jajar genjang = alas × tinggi (bukan sisi miring).",
                  f"{a} × {t} = {a * t} cm².", [a * s, a * t // 2 if a * t % 2 == 0 else a * t + 2, 2 * (a + s)], pad=a * t)
    if k == "trapesium":
        a, b, t = r.randint(4, 10), r.randint(11, 20), r.randint(4, 12) * 2
        return mk(f"Trapesium memiliki sisi sejajar {a} cm dan {b} cm, serta tinggi {t} cm. Luasnya ... cm².", f"({a}+{b})*{t}//2", "unit:cm²",
                  "Luas trapesium = ½ × jumlah sisi sejajar × tinggi.", f"½ × ({a} + {b}) × {t} = {(a + b) * t // 2} cm².",
                  [(a + b) * t, a * b * t // 2 if a * b * t % 2 == 0 else a * b * t, (a + b + t)], pad=(a + b) * t // 2)
    d1, d2 = r.randint(3, 12) * 2, r.randint(4, 14)
    return mk(f"Belah ketupat memiliki diagonal {d1} cm dan {d2} cm. Luasnya ... cm².", f"{d1}*{d2}//2", "unit:cm²", "Luas belah ketupat = ½ × diagonal 1 × diagonal 2.",
              f"½ × {d1} × {d2} = {d1 * d2 // 2} cm².", [d1 * d2, d1 + d2, 4 * (d1 + d2) // 2], pad=d1 * d2 // 2)


def u2_L_add(r):
    p1, l1, p2, l2 = r.randint(6, 16), r.randint(3, 8), r.randint(3, 8), r.randint(3, 8)
    return mk(f"Sebuah bangun dibentuk dari dua persegi panjang yang tidak tumpang tindih: {p1} cm × {l1} cm dan {p2} cm × {l2} cm. Luas bangun itu ... cm².",
              f"{p1}*{l1}+{p2}*{l2}", "unit:cm²", "Hitung luas tiap bagian, lalu jumlahkan.", f"{p1}×{l1} + {p2}×{l2} = {p1 * l1 + p2 * l2} cm².",
              [p1 * l1, p2 * l2, 2 * (p1 + l1) + 2 * (p2 + l2), (p1 + p2) * (l1 + l2)], pad=p1 * l1 + p2 * l2)


def u2_L_sub(r):
    a, b = r.randint(10, 24), r.randint(8, 16)
    c, d = r.randint(2, a // 2), r.randint(2, b // 2)
    return mk(f"Papan berbentuk persegi panjang {a} cm × {b} cm. Salah satu pojoknya dipotong persegi panjang {c} cm × {d} cm. Luas papan yang tersisa ... cm².",
              f"{a}*{b}-{c}*{d}", "unit:cm²", "Luas besar dikurangi luas bagian yang dipotong.", f"{a}×{b} − {c}×{d} = {a * b - c * d} cm².",
              [a * b, a * b + c * d, 2 * (a + b), a * b - c - d], pad=a * b - c * d)


def u2_rumah(r):
    p, l = r.choice([8, 10, 12, 14, 16]), r.randint(4, 8)
    t = r.randint(2, 6)
    tot = p * l + p * t // 2
    return mk(f"Gambar rumah terdiri atas persegi panjang {p} m × {l} m dan segitiga atap beralas {p} m dengan tinggi {t} m. Luas seluruh gambar ... m².",
              f"{p}*{l}+{p}*{t}//2", "unit:m²", "Luas segitiga = ½ × alas × tinggi. Jumlahkan dengan luas persegi panjang.",
              f"{p}×{l} + ½×{p}×{t} = {tot} m².", [p * l + p * t, p * l, tot + p, p * l * t], pad=tot)


def u2_overlap(r):
    p1, l1, p2, l2 = r.randint(8, 16), r.randint(5, 9), r.randint(6, 14), r.randint(4, 8)
    ov = r.randint(2, 6) * r.randint(1, 3)
    return mk(f"Dua persegi panjang berukuran {p1} cm × {l1} cm dan {p2} cm × {l2} cm saling menumpuk. Daerah yang tumpang tindih luasnya {ov} cm². Luas gabungan seluruh bangun ... cm².",
              f"{p1}*{l1}+{p2}*{l2}-{ov}", "unit:cm²", "Daerah yang tumpang tindih terhitung dua kali, jadi harus dikurangi sekali.",
              f"{p1 * l1} + {p2 * l2} − {ov} = {p1 * l1 + p2 * l2 - ov} cm².",
              [p1 * l1 + p2 * l2, p1 * l1 + p2 * l2 + ov, p1 * l1 + p2 * l2 - 2 * ov, p1 * l1], pad=p1 * l1 + p2 * l2 - ov)


def u2_lantai(r):
    p1, l1, p2, l2 = r.randint(4, 9), r.randint(3, 6), r.randint(2, 5), r.randint(2, 4)
    pr = r.choice([60000, 75000, 80000, 90000, 100000])
    a = p1 * l1 + p2 * l2
    return mk(f"Lantai ruang berbentuk huruf L terdiri atas dua persegi panjang: {p1} m × {l1} m dan {p2} m × {l2} m. Lantai dipasangi keramik seharga {rp(pr)} per m². Berapa biaya seluruhnya?",
              f"({p1}*{l1}+{p2}*{l2})*{pr}", "rp", "Cari luas lantai lebih dahulu, lalu kalikan dengan harga per m².",
              f"Luas = {p1}×{l1} + {p2}×{l2} = {a} m². {a} × {rp(pr)} = {rp(a * pr)}.",
              [p1 * l1 * pr, a * pr // 10, 2 * (p1 + l1 + p2 + l2) * pr, (a + 1) * pr], pad=a * pr)


def u2_taman(r):
    p, l = r.randint(15, 30), r.randint(10, 20)
    s = r.randint(3, 8)
    pr = r.choice([5000, 8000, 10000, 12000])
    a = p * l - s * s
    return mk(f"Taman berbentuk persegi panjang {p} m × {l} m. Di tengahnya ada kolam persegi dengan sisi {s} m. Sisanya ditanami rumput seharga {rp(pr)} per m². Berapa biaya rumput?",
              f"({p}*{l}-{s}*{s})*{pr}", "rp", "Kurangi luas taman dengan luas kolam, lalu kalikan dengan harga rumput.",
              f"Luas rumput = {p}×{l} − {s}×{s} = {a} m². {a} × {rp(pr)} = {rp(a * pr)}.",
              [p * l * pr, (p * l + s * s) * pr, a * pr // 10, 2 * (p + l) * pr], pad=a * pr)


def u2_keliling(r):
    a, b = r.randint(10, 24), r.randint(8, 16)
    c, d = r.randint(2, a // 2), r.randint(2, b // 2)
    return mk(f"Bangun berbentuk huruf L dibuat dari persegi panjang {a} cm × {b} cm yang salah satu pojoknya dipotong persegi panjang {c} cm × {d} cm. Keliling bangun L itu ... cm.",
              f"2*({a}+{b})", "unit:cm", "Potongan di pojok tidak mengubah keliling. Keliling sama dengan persegi panjang aslinya.",
              f"Keliling = 2 × ({a} + {b}) = {2 * (a + b)} cm.", [a * b - c * d, 2 * (a + b) - 2 * (c + d), 2 * (a + b) + 2 * (c + d), a + b], pad=2 * (a + b))


def topic_u2():
    return build("mat-C-ukur-02", "mat-C-pengukuran", "mat-C-ukur-02-s1",
                 [(1, 5, u2_basic), (1, 4, u2_L_add), (1, 3, u2_L_sub), (1, 4, u2_keliling), (2, 3, u2_L_sub), (2, 5, u2_rumah),
                  (2, 5, u2_overlap), (2, 4, u2_basic), (3, 4, u2_lantai), (3, 3, u2_taman)], 50704)


# ======================================================== mat-C-bil-06
def p6_pct2frac(r):
    p = r.choice([25, 50, 75, 20, 40, 60, 10, 5, 30, 80, 12, 15])
    f = F(p, 100)
    return mk(f"{p}% jika ditulis sebagai pecahan paling sederhana adalah ...", f"F({p},100)", "frac", "Persen berarti per seratus. Sederhanakan pecahannya.",
              f"{p}% = {p}/100 = {fr(f)}.", [F(p, 10), F(1, p) if p else f, F(p, 1000), F(100 - p, 100)], pad=f)


def p6_f2pct(r):
    a, b = r.choice([(3, 4), (2, 5), (7, 20), (3, 25), (1, 8), (9, 10), (4, 5), (11, 20), (3, 5), (1, 20), (17, 25), (7, 50)])
    return mk(f"Pecahan {a}/{b} jika diubah menjadi persen adalah ...", f"F({a},{b})*100", "pct", "Ubah penyebut menjadi 100, atau kalikan dengan 100.",
              f"{a}/{b} × 100 = {fmtp(F(a, b) * 100)}.", [F(a * 10, b), F(a, b), F(100 * b, a), F(a + b)], pad=F(a, b) * 100)


def fmtp(v):
    return apply_fmt(v, "pct")


def p6_of(r):
    p = r.choice([10, 20, 25, 30, 40, 50, 60, 75, 5, 15])
    n = r.choice([40, 60, 80, 120, 200, 240, 400, 500, 800, 1000])
    v = F(p * n, 100)
    assert v.denominator == 1
    return mk(f"{p}% dari {dot(n)} adalah ...", f"F({p},100)*{n}", "int", "Ubah persen menjadi pecahan, lalu kalikan.",
              f"{p}/100 × {dot(n)} = {dot(v)}.", [n - v, v * 10, v // 10 if v % 10 == 0 else v + 5, p + n], pad=int(v))


def p6_diskon(r):
    pr = r.choice([40000, 60000, 80000, 120000, 150000, 200000, 250000])
    p = r.choice([10, 20, 25, 30, 40, 50])
    pot = pr * p // 100
    asal = r.choice(["Sepatu sekolah", "Tas ransel", "Jaket", "Kipas angin kecil", "Sepeda mini", "Rak buku"])
    return mk(f"{asal} berharga {rp(pr)} diberi diskon {p}%. Harga yang harus dibayar setelah diskon ... .", f"{pr}-{pr}*{p}//100", "rp",
              "Hitung dulu besar diskonnya, lalu kurangi dari harga awal.", f"Diskon = {p}% × {rp(pr)} = {rp(pot)}. Harga akhir = {rp(pr)} − {rp(pot)} = {rp(pr - pot)}.",
              [pot, pr + pot, pr - p * 1000, pr - p], pad=pr - pot)


def p6_besar_diskon(r):
    pr = r.choice([50000, 75000, 90000, 120000, 160000, 300000])
    p = r.choice([10, 15, 20, 25, 30, 40])
    pot = pr * p // 100
    assert pr * p % 100 == 0
    return mk(f"Harga sebuah buku cerita {rp(pr)}. Toko memberi diskon {p}%. Berapa rupiah potongan harganya?", f"{pr}*{p}//100", "rp",
              "Potongan harga = persen diskon × harga awal.", f"{p}% × {rp(pr)} = {rp(pot)}.", [pr - pot, pr + pot, p * 1000, pot * 10], pad=pot)


def p6_bagian(r):
    n = r.choice([20, 25, 40, 50, 20, 25, 40, 50, 200])
    k = r.randint(1, n - 1)
    assert (k * 100) % n == 0
    c = r.choice(["murid kelas 6 ada {n} orang; {k} orang di antaranya gemar membaca", "dari {n} soal ulangan, {k} soal dijawab benar",
                  "di toko ada {n} buah mangga; {k} buah sudah matang"])
    pc = k * 100 // n
    txt = c.format(n=n, k=k)
    txt = txt[0].upper() + txt[1:]
    q = " Berapa persen bagian tersebut dari seluruhnya?"
    return mk(txt + "." + q, f"F({k},{n})*100", "pct", "Bagian dibagi jumlah seluruhnya, lalu kali 100.", f"{k}/{n} × 100 = {pc}%.",
              [F(k * 100, n + k) if (k * 100) % (n + k) == 0 else F(k, 100) * 10, F(n - k, n) * 100, k, F(n, k) * 100 if (n * 100) % k == 0 else F(k, 100) * 100], pad=F(k * 100, n))


def p6_match(r):
    pool = [(25, "1/4"), (50, "1/2"), (75, "3/4"), (20, "1/5"), (40, "2/5"), (60, "3/5"), (80, "4/5"), (10, "1/10"), (5, "1/20"), (30, "3/10"),
            (12, "3/25"), (15, "3/20"), (35, "7/20"), (45, "9/20")]
    pr = r.sample(pool, 4)
    ans = "|".join(f"{a}%={b}" for a, b in pr)
    return dict(p="Pasangkan persen " + ", ".join(f"{a}%" for a, _ in pr) + " dengan pecahan paling sederhana yang sama nilainya!", expr=f'"{ans}"', fmt="text", type="match",
                hint="Persen berarti per seratus. Sederhanakan pecahan per seratus itu.",
                ex="; ".join(f"{a}% = {a}/100 = {b}" for a, b in pr), match_opts=[f"{a}%={b}" for a, b in pr], wrong=[], pad=None,
                audio="Pasangkan persen " + ", ".join(f"{a} persen" for a, _ in pr) + " dengan pecahan paling sederhana yang sama nilainya.")


def p6_dec2pct(r):
    d = r.choice(["0.35", "0.6", "0.08", "0.45", "0.9", "0.12", "0.75", "0.5", "0.2", "0.05"])
    v = D(d) * 100
    return mk(f"Bilangan desimal {dec(d)} jika ditulis dalam persen adalah ...", f'D("{d}")*100', "pct", "Kalikan dengan 100.",
              f"{dec(d)} × 100 = {fmtp(v)}.", [D(d), D(d) * 10, D(d) * 1000, D(d) / 10], pad=v)


def p6_naik(r):
    k = r.choice(["untung", "bunga", "naik"])
    if k == "untung":
        b = r.choice([20000, 40000, 50000, 100000, 150000]); p = r.choice([10, 20, 25, 30])
        t = b * p // 100
        assert b * p % 100 == 0
        return mk(f"Pedagang membeli sepasang sandal seharga {rp(b)} lalu menjualnya dengan untung {p}%. Harga jual sandal itu ...", f"{b}+{b}*{p}//100", "rp",
                  "Hitung untungnya, lalu tambahkan ke harga beli.", f"Untung = {rp(t)}. Harga jual = {rp(b)} + {rp(t)} = {rp(b + t)}.",
                  [t, b - t, b + p * 1000, b + t * 2], pad=b + t)
    if k == "bunga":
        b = r.choice([1000000, 2000000, 500000, 800000]); p = r.choice([3, 4, 5, 6])
        t = b * p // 100
        return mk(f"{r.choice(NAMA)} menabung {rp(b)} di koperasi dengan bunga {p}% per tahun. Setelah satu tahun, jumlah tabungannya ...", f"{b}+{b}*{p}//100", "rp",
                  "Bunga = persen × tabungan. Jumlah tabungan = tabungan awal + bunga.", f"Bunga = {rp(t)}. Jumlah = {rp(b)} + {rp(t)} = {rp(b + t)}.",
                  [t, b - t, b + p * 1000, b + t * 2], pad=b + t)
    h = r.choice([10000, 12000, 15000, 20000, 25000]); p = r.choice([10, 20, 30, 50])
    t = h * p // 100
    assert h * p % 100 == 0
    return mk(f"Harga 1 kg beras Rp{dot(h)}. Karena paceklik, harganya naik {p}%. Harga beras sekarang ... per kg.", f"{h}+{h}*{p}//100", "rp",
              "Hitung kenaikan harga, lalu tambahkan ke harga lama.", f"Kenaikan = {rp(t)}. Harga baru = {rp(h)} + {rp(t)} = {rp(h + t)}.",
              [t, h - t, h + p * 100, h + t * 2], pad=h + t)


def p6_dua_diskon(r):
    pr = r.choice([100000, 200000, 50000, 150000]); a, b = r.choice([(20, 10), (10, 10), (50, 20), (20, 25), (30, 10), (40, 50), (25, 20)])
    h1 = pr * (100 - a) // 100
    h2 = h1 * (100 - b) // 100
    assert pr * (100 - a) % 100 == 0 and h1 * (100 - b) % 100 == 0
    return mk(f"Sebuah jam dinding berharga {rp(pr)}. Ada diskon {a}%. Setelah itu, ada potongan tambahan {b}% dari harga setelah diskon pertama. Harga yang dibayar ...",
              f"{pr}*(100-{a})//100*(100-{b})//100", "rp", "Hitung diskon pertama, lalu diskon kedua dari harga yang baru, bukan dari harga awal.",
              f"Setelah diskon {a}%: {rp(h1)}. Setelah diskon {b}%: {rp(h2)}.", [pr * (100 - a - b) // 100, h1 - pr * b // 100, h1, pr * (100 - b) // 100], pad=h2)


def p6_nilai(r):
    n = r.choice([20, 25, 40, 50]); k = r.randint(n // 2, n - 1)
    assert k * 100 % n == 0
    return mk(f"{r.choice(NAMA)} menjawab benar {k} dari {n} soal ulangan. Nilainya dalam persen ... .", f"F({k},{n})*100", "pct",
              "Banyak soal benar dibagi banyak seluruh soal, kali 100.", f"{k}/{n} × 100 = {k * 100 // n}%.",
              [F(k * 100, n) + 10, F(n - k, n) * 100, k, F(k, 100) * 10], pad=F(k * 100, n))


def topic_p6():
    return build("mat-C-bil-06", "mat-C-bilangan", "mat-C-bil-06-s1",
                 [(1, 4, p6_pct2frac), (1, 4, p6_of), (1, 2, p6_f2pct), (2, 3, p6_match), (2, 6, p6_diskon), (2, 5, p6_besar_diskon),
                  (2, 4, p6_bagian), (2, 3, p6_dec2pct), (3, 5, p6_naik), (3, 4, p6_dua_diskon)], 50806)


# ======================================================== mat-C-data-02
SETS = [("Mangga", "Jeruk", "Pisang", "Apel", "Salak"), ("Sepak bola", "Voli", "Bulu tangkis", "Renang", "Basket"),
        ("Bakso", "Siomay", "Gorengan", "Es buah", "Pempek"), ("Kucing", "Ayam", "Kambing", "Kelinci", "Burung"),
        ("Membaca", "Menggambar", "Menari", "Bermain musik", "Berkebun")]
SET_CTX = ["buah kesukaan", "olahraga kesukaan", "jajanan kesukaan", "hewan peliharaan", "kegiatan kesukaan"]


def mkdata(r, total=None):
    k = r.randrange(len(SETS))
    labs = r.sample(SETS[k], 4)
    if total:
        while True:
            c = [r.randint(2, total // 2) for _ in range(3)]
            last = total - sum(c)
            if last >= 2 and len(set(c + [last])) == 4:
                c.append(last)
                break
    else:
        while True:
            c = [r.randint(3, 20) for _ in range(4)]
            if len(set(c)) == 4:
                break
    return k, labs, c, {"kind": "bar_chart", "labels": labs, "counts": c}


def d2_val(r):
    k, labs, c, v = mkdata(r)
    i = r.randrange(4)
    return mk(f"Diagram batang menunjukkan {SET_CTX[k]} murid kelas 6. Berapa murid yang memilih {labs[i].lower()}?", str(c[i]), "int", "Lihat tinggi batang untuk pilihan itu.",
              f"Batang {labs[i]} menunjukkan {c[i]} murid.", [x for x in c if x != c[i]], pad=c[i], vis=v)


def d2_extreme(r):
    k, labs, c, v = mkdata(r)
    big = r.random() < 0.5
    return mk(f"Diagram batang menunjukkan {SET_CTX[k]} murid kelas 6. Banyak murid pada pilihan {'terbanyak' if big else 'tersedikit'} adalah ...",
              f"{'max' if big else 'min'}([{','.join(map(str, c))}])", "int", f"Cari batang yang paling {'tinggi' if big else 'pendek'}.",
              f"Nilai {'terbesar' if big else 'terkecil'} adalah {max(c) if big else min(c)}.", [x for x in c if x != (max(c) if big else min(c))] + [sum(c)], pad=max(c), vis=v)


def d2_barsum(r):
    k, labs, c, v = mkdata(r)
    return mk(f"Diagram batang menunjukkan {SET_CTX[k]} murid kelas 6. Berapa jumlah seluruh murid yang disurvei?", f"sum([{','.join(map(str, c))}])", "int",
              "Jumlahkan semua batang.", f"{' + '.join(map(str, c))} = {sum(c)}.", [sum(c) - min(c), sum(c) + 10, max(c) * 4, sum(c) - 1], pad=sum(c), vis=v)


def d2_tablesum(r):
    k = r.randrange(len(SETS))
    labs = r.sample(SETS[k], 3)
    c = [r.randint(5, 40) for _ in range(3)]
    t = ", ".join(f"{l} {x} orang" for l, x in zip(labs, c))
    return mk(f"Tabel hasil survei {SET_CTX[k]} murid: {t}. Berapa jumlah murid yang disurvei?", f"sum([{','.join(map(str, c))}])", "int",
              "Jumlahkan semua angka di tabel.", f"{' + '.join(map(str, c))} = {sum(c)}.", [sum(c) - min(c), sum(c) + 10, max(c), sum(c) + 1], pad=sum(c))


def d2_tablediff(r):
    k = r.randrange(len(SETS))
    labs = r.sample(SETS[k], 3)
    c = [r.randint(8, 45) for _ in range(3)]
    assert len(set(c)) == 3
    i, j = 0, 1
    return mk(f"Tabel hasil survei {SET_CTX[k]} murid: {', '.join(f'{l} {x} orang' for l, x in zip(labs, c))}. Berapa selisih peminat {labs[i].lower()} dan {labs[j].lower()}?",
              f"max({c[i]},{c[j]})-min({c[i]},{c[j]})", "int", "Kurangi yang besar dengan yang kecil.", f"Selisihnya {abs(c[i] - c[j])}.",
              [c[i] + c[j], abs(c[i] - c[2]), abs(c[i] - c[j]) + 1, abs(c[i] - c[j]) + 10], pad=abs(c[i] - c[j]))


def d2_barspan(r):
    k, labs, c, v = mkdata(r)
    return mk(f"Diagram batang menunjukkan {SET_CTX[k]} murid kelas 6. Selisih antara pilihan terbanyak dan tersedikit adalah ...", f"max([{','.join(map(str, c))}])-min([{','.join(map(str, c))}])", "int",
              "Kurangkan batang tertinggi dengan batang terpendek.", f"{max(c)} − {min(c)} = {max(c) - min(c)}.", [max(c) + min(c), max(c), min(c), sum(c) - max(c)], pad=max(c) - min(c), vis=v)


def d2_mean(r):
    k, labs, c, v = mkdata(r)
    c[3] += (-sum(c)) % 4
    v["counts"] = c
    return mk(f"Diagram batang menunjukkan {SET_CTX[k]} murid kelas 6. Rata-rata murid tiap pilihan adalah ...", f"F(sum([{','.join(map(str, c))}]),len([{','.join(map(str, c))}]))", "int",
              "Rata-rata = jumlah semua nilai dibagi banyak pilihan.", f"{' + '.join(map(str, c))} = {sum(c)}. {sum(c)} : 4 = {sum(c) // 4}.", [sum(c), sum(c) // 5, max(c), min(c)], pad=sum(c) // 4, vis=v)


LINE_CTX = [("tinggi tanaman jagung (cm)", ["Minggu 1", "Minggu 2", "Minggu 3", "Minggu 4", "Minggu 5"], 12, 120),
            ("harga cabai per kg (ribu rupiah)", ["Senin", "Selasa", "Rabu", "Kamis", "Jumat"], 25, 80),
            ("jumlah pengunjung perpustakaan desa", ["Senin", "Selasa", "Rabu", "Kamis", "Jumat"], 20, 90),
            ("hasil panen kopi (kg)", ["Januari", "Februari", "Maret", "April", "Mei"], 100, 300)]


def d2_line(r):
    ctx, days, lo, hi = r.choice(LINE_CTX)
    while True:
        v = [r.randint(lo, hi) for _ in range(5)]
        if ctx.startswith("tinggi"):
            v.sort()
        diffs = [v[i + 1] - v[i] for i in range(4)]
        if max(diffs) > 0 and len(set(v)) == 5 and diffs.count(max(diffs)) == 1:
            break
    data = ", ".join(f"{d} = {x}" for d, x in zip(days, v))
    kind = r.choice(["rise", "pair", "span", "total"])
    base = f"Diagram garis menunjukkan {ctx}: {data}."
    if kind == "rise":
        i = diffs.index(max(diffs))
        return mk(base + " Berapa kenaikan terbesar antara dua titik berurutan?", f"max([{','.join(map(str, diffs))}])", "int",
                  "Hitung selisih tiap dua titik berurutan. Ambil yang naik paling besar.", f"Selisihnya: {', '.join(map(str, diffs))}. Kenaikan terbesar {max(diffs)}.",
                  [max(v) - min(v), max(v), abs(min(diffs)) if min(diffs) != max(diffs) else max(diffs) + 5, v[-1] - v[0] if v[-1] - v[0] != max(diffs) else max(diffs) + 2], pad=max(diffs))
    if kind == "pair":
        i, j = sorted(r.sample(range(5), 2))
        return mk(base + f" Berapa selisih nilai pada {days[i]} dan {days[j]}?", f"max({v[i]},{v[j]})-min({v[i]},{v[j]})", "int",
                  "Kurangi nilai yang besar dengan yang kecil.", f"|{v[i]} − {v[j]}| = {abs(v[i] - v[j])}.",
                  [v[i] + v[j], abs(v[i] - v[j]) + 10, max(v[i], v[j]), abs(v[(i + 1) % 5] - v[j])], pad=abs(v[i] - v[j]))
    if kind == "span":
        return mk(base + " Berapa selisih nilai tertinggi dan terendah?", f"max([{','.join(map(str, v))}])-min([{','.join(map(str, v))}])", "int",
                  "Cari titik tertinggi dan titik terendah.", f"{max(v)} − {min(v)} = {max(v) - min(v)}.",
                  [max(v), min(v), max(v) + min(v), sum(v) - max(v)], pad=max(v) - min(v))
    return mk(base + " Berapa jumlah seluruh nilai dalam diagram?", f"sum([{','.join(map(str, v))}])", "int", "Jumlahkan kelima nilai.",
              f"{' + '.join(map(str, v))} = {sum(v)}.", [sum(v) - min(v), sum(v) + 10, sum(v) - 10, max(v) * 5], pad=sum(v))


def d2_order(r):
    n = r.choice([4, 5]); asc = r.random() < 0.5
    v = r.sample(range(12, 480), n)
    ctx = r.choice(["jumlah pengunjung pasar", "banyak buku di rak", "jumlah siswa tiap sekolah", "banyak sepeda terjual"])
    return mk(f"Data {ctx} pada {n} hari: {', '.join(map(str, v))}. Urutkan dari yang {'terkecil ke terbesar' if asc else 'terbesar ke terkecil'}!",
              f"{'sorted_asc' if asc else 'sorted_desc'}([{','.join(map(str, v))}])", "list", "Bandingkan semua angka, lalu susun berurutan.",
              f"Urutan yang benar: {', '.join(map(str, sorted(v, reverse=not asc)))}.", type="order", order_opts=[str(x) for x in v])


def d2_rp(r):
    nm = r.choice(["buku tulis", "pensil", "penghapus", "kue"]); pr = r.choice([2500, 3000, 3500, 4000, 5000, 6000])
    days = ["Senin", "Selasa", "Rabu", "Kamis", "Jumat"]
    v = [r.randint(10, 60) for _ in range(5)]
    s = sum(v)
    return mk(f"Koperasi sekolah menjual {nm} seharga {rp(pr)} per buah. Tabel penjualan: " + ", ".join(f"{d} {x} buah" for d, x in zip(days, v)) + ". Berapa uang yang diterima koperasi selama lima hari?",
              f"sum([{','.join(map(str, v))}])*{pr}", "rp", "Jumlahkan banyak barang terjual, lalu kalikan dengan harga.", f"Terjual {s} buah. {s} × {rp(pr)} = {rp(s * pr)}.",
              [(s - min(v)) * pr, s // 5 * pr if s % 5 == 0 else (s + 1) * pr, (s + v[0]) * pr, s * pr // 10], pad=s * pr)


def d2_pct(r):
    tot = r.choice([20, 25, 50, 100]) if False else r.choice([20, 25, 50])
    k, labs, c, v = mkdata(r, tot)
    i = r.randrange(4)
    pc = F(c[i] * 100, tot)
    assert pc.denominator == 1
    return mk(f"Diagram batang menunjukkan {SET_CTX[k]} dari {tot} murid. Berapa persen murid yang memilih {labs[i].lower()}?", f"F({c[i]},{tot})*100", "pct",
              "Banyak pemilih dibagi seluruh murid, lalu kalikan 100.", f"{c[i]}/{tot} × 100 = {int(pc)}%.", [c[i], 100 - pc, F(c[i] * 100, tot + c[i]), pc + 10], pad=pc, vis=v)


def topic_d2():
    return build("mat-C-data-02", "mat-C-data", "mat-C-data-02-s1",
                 [(1, 3, d2_val), (1, 3, d2_extreme), (1, 2, d2_barsum), (1, 3, d2_tablesum), (1, 4, d2_tablediff),
                  (2, 3, d2_barspan), (2, 3, d2_mean), (2, 5, d2_line), (2, 4, d2_order), (3, 6, d2_rp), (3, 4, d2_pct)], 50905)


# ======================================================== mat-C-alj-02
def a2_mul(r):
    a, b = r.randint(3, 12), r.randint(3, 12)
    pr = a * b
    form = r.randrange(3)
    if form == 0:
        p, x = f"{a} × ... = {pr}", b
    elif form == 1:
        p, x = f"... × {b} = {pr}", a
    else:
        p, x = f"{pr} ÷ ... = {b}", a
    ex = f"{pr} : {b} = {a}" if form == 1 else f"{pr} : {a} = {b}"
    ex = f"{pr} ÷ {b} = {a}" if form in (1, 2) else f"{pr} ÷ {a} = {b}"
    return mk(f"Isilah titik-titik: {p}", str(x), "int", "Gunakan operasi kebalikannya: perkalian dan pembagian saling berkebalikan.",
              f"Bilangan yang hilang adalah {x}. ({ex})", [pr - (a if x == b else b), pr + x, a + b if a + b != x else a + b + 1, pr // 2 if pr % 2 == 0 else pr - 1], pad=x)


def a2_div(r):
    q, b = r.randint(4, 15), r.randint(3, 12)
    t = q * b
    if r.random() < 0.5:
        return mk(f"Isilah titik-titik: ... ÷ {b} = {q}", str(t), "int", "Bilangan yang dibagi diperoleh dengan mengalikan hasil bagi dan pembagi.",
                  f"{q} × {b} = {t}.", [q, q + b, t + b, t - b], pad=t)
    return mk(f"Isilah titik-titik: {t} ÷ ... = {q}", str(b), "int", "Pembagi diperoleh dengan membagi bilangan awal dengan hasil bagi.",
              f"{t} ÷ {q} = {b}.", [q, t - q, t // 2 if t % 2 == 0 else t + 1, b + 1], pad=b)


def a2_two(r):
    x, a, c = r.randint(3, 12), r.randint(2, 9), r.randint(3, 20)
    t = a * x + c
    return mk(f"Isilah titik-titik: {a} × ... + {c} = {t}", str(x), "int", "Kurangi dulu dengan bilangan yang ditambahkan, lalu bagi.",
              f"{t} − {c} = {t - c}. {t - c} ÷ {a} = {x}.", [t - c, t // a if t % a == 0 else t - a, (t + c) // a if (t + c) % a == 0 else x + 2, x + 1], pad=x)


def a2_paren(r):
    x, c, a = r.randint(3, 15), r.randint(2, 9), r.randint(2, 9)
    t = (x + c) * a
    return mk(f"Isilah titik-titik: (... + {c}) × {a} = {t}", str(x), "int", "Bagi hasil dengan pengali dulu, lalu kurangi bilangan yang ditambahkan.",
              f"{t} ÷ {a} = {t // a}. {t // a} − {c} = {x}.", [t // a, t // a + c, t - c, x + c], pad=x)


def a2_story_kali(r):
    k, per = r.randint(4, 12), r.choice([6, 8, 10, 12, 15, 20, 24])
    t = k * per
    c = r.choice([("Ibu membeli ... kantong jeruk. Setiap kantong berisi {per} buah. Seluruhnya ada {t} buah jeruk.", "kantong"),
                  ("Pak Tani menanam padi dalam ... baris. Setiap baris ada {per} rumpun. Seluruhnya {t} rumpun.", "baris"),
                  ("Sebuah gedung memiliki ... lantai. Tiap lantai punya {per} ruangan. Seluruhnya ada {t} ruangan.", "lantai")])
    p = c[0].format(per=per, t=t)
    return mk(p + f" Banyak {c[1]} adalah ...", str(k), "int", "Bagi jumlah seluruhnya dengan isi tiap kelompok.", f"{t} ÷ {per} = {k}.",
              [t - per, t + per, per, t // 2 if t % 2 == 0 else t + 1], pad=k)


def a2_story_harga(r):
    n, pr = r.randint(4, 12), r.choice([2000, 3500, 4000, 5000, 7500, 8000, 12500])
    t = n * pr
    it = r.choice(["buku tulis", "pensil warna", "penggaris", "roti"])
    return mk(f"{n} {it} harganya {rp(t)}. Harga satu {it.split()[0]} adalah ...", f"{t}//{n}", "rp", "Bagi harga seluruhnya dengan banyak barang.",
              f"{rp(t)} ÷ {n} = {rp(pr)}.", [t * n, t - n, pr * 10, pr // 10 if pr % 10 == 0 else pr + 500], pad=pr)


def a2_big(r):
    q, x = r.choice([12, 15, 16, 24, 25, 36, 45]), r.randint(12, 90)
    t = q * x
    return mk(f"Isilah titik-titik: ... × {q} = {dot(t)}", str(x), "int", "Bagi hasil perkalian dengan bilangan yang diketahui.",
              f"{dot(t)} ÷ {q} = {x}.", [t // q + 10, x * 10, x - 10, t - q], pad=x)


def a2_sisa(r):
    k, per, sisa = r.randint(5, 12), r.randint(6, 25), r.randint(1, 5)
    t = k * per + sisa
    return mk(f"Pak {r.choice(LAKI)} membagikan beras kepada {k} keluarga. Tiap keluarga mendapat {per} kg dan tersisa {sisa} kg. Berapa kg beras yang dibagikan semula?",
              f"{k}*{per}+{sisa}", "int", "Beras yang dibagi = banyak keluarga × bagian tiap keluarga, lalu tambah sisanya.",
              f"{k} × {per} = {k * per}. {k * per} + {sisa} = {t}.", [k * per, k + per + sisa, k * per - sisa, per * sisa + k], pad=t)


def a2_sifat(r):
    a, b, c = r.randint(3, 9), r.randint(3, 9), r.randint(2, 7)
    return mk(f"Isilah titik-titik: {a} × ({b} + {c}) = ({a} × {b}) + ({a} × ...)", str(c), "int", "Bilangan di luar kurung dikalikan dengan setiap bilangan di dalam kurung.",
              f"{a} × ({b} + {c}) = {a}×{b} + {a}×{c}. Jadi bilangan yang hilang adalah {c}.", [a, b, a * c, b + c], pad=c)


def a2_story_bagi(r):
    q, n = r.randint(4, 12), r.randint(3, 9)
    t = q * n
    return mk(f"{r.choice(NAMA)} memiliki ... butir kelereng. Kelereng itu dibagikan sama banyak kepada {n} teman dan setiap teman mendapat {q} butir. Banyak kelereng semula adalah ...",
              str(t), "int", "Kalikan banyak teman dengan bagian tiap teman.", f"{n} × {q} = {t}.", [q + n, t + n, t - q, q], pad=t)


def topic_a2():
    return build("mat-C-alj-02", "mat-C-aljabar", "mat-C-alj-02-s1",
                 [(1, 6, a2_mul), (1, 5, a2_div), (2, 5, a2_two), (2, 5, a2_paren), (2, 5, a2_story_kali), (2, 4, a2_story_harga),
                  (3, 5, a2_big), (3, 5, a2_sisa)], 51006)


# ======================================================== mat-C-ukur-03
def tstr(m):
    m %= 1440
    return f"{m // 60:02d}.{m % 60:02d}"


def u3_durasi(r):
    h1, m1 = r.randint(5, 14), r.choice([0, 5, 10, 15, 20, 30, 35, 40, 45, 50, 55])
    dur = r.randint(65, 400)
    e = h1 * 60 + m1 + dur
    h2, m2 = divmod(e, 60)
    assert h2 < 24 and m2 != m1
    what = r.choice([("Kereta api berangkat pukul {a} dan tiba pukul {b}. Lama perjalanan ... menit."),
                     ("Pertunjukan wayang mulai pukul {a} dan selesai pukul {b}. Lama pertunjukan ... menit."),
                     ("Pak Tani berangkat ke sawah pukul {a} dan pulang pukul {b}. Ia di sawah selama ... menit.")])
    return mk(what.format(a=tstr(h1 * 60 + m1), b=tstr(e)), f"({h2}*60+{m2})-({h1}*60+{m1})", "unit:menit",
              "Ubah jam menjadi menit, atau hitung ke jam penuh dulu.", f"Dari {tstr(h1 * 60 + m1)} sampai {tstr(e)} lamanya {dur // 60} jam {dur % 60} menit = {dur} menit.",
              [(h2 - h1) * 60 + abs(m2 - m1), dur + 60, dur - 60, (h2 - h1) * 100 + abs(m2 - m1), dur + 40], pad=dur)


def _tadd(r):
    h, m = r.randint(5, 17), r.choice([10, 15, 20, 30, 35, 40, 45, 50])
    dh, dm = r.randint(1, 4), r.choice([20, 25, 30, 35, 40, 45, 50, 55])
    assert m + dm >= 60 or r.random() < 0.3
    return h, m, dh, dm


def u3_tambah(r):
    h, m, dh, dm = _tadd(r)
    s, e = h * 60 + m, h * 60 + m + dh * 60 + dm
    nc = f"{h + dh:02d}.{m + dm:02d}" if m + dm >= 60 else f"{h + dh:02d}.{m + dm + 10:02d}"
    return mk(f"Sekarang pukul {tstr(s)}. {dh} jam {dm} menit lagi kegiatan gotong royong dimulai. Kegiatan dimulai pukul ...", f"{h}*60+{m}+{dh}*60+{dm}", "time",
              "Tambahkan jam dan menit. Jika menit lebih dari 59, ubah 60 menit menjadi 1 jam.", f"{tstr(s)} + {dh} jam {dm} menit = {tstr(e)}.",
              [nc, tstr(e + 60), tstr(e - 60), tstr(e + 10)], pad=None)


def u3_film(r):
    h, m, dh, dm = _tadd(r)
    h = r.randint(13, 19)
    s, e = h * 60 + m, h * 60 + m + dh * 60 + dm
    assert e < 1440
    nc = f"{h + dh:02d}.{m + dm:02d}" if m + dm >= 60 else f"{h + dh:02d}.{m + dm + 10:02d}"
    return mk(f"Pemutaran film dimulai pukul {tstr(s)} dan berlangsung {dh} jam {dm} menit. Film selesai pukul ...", f"{h}*60+{m}+{dh}*60+{dm}", "time",
              "Tambahkan jam dan menit secara terpisah, lalu ubah jika menit lebih dari 59.", f"{tstr(s)} + {dh} jam {dm} menit = {tstr(e)}.",
              [nc, tstr(e + 60), tstr(e - 60), tstr(e + 10)], pad=None)


def u3_konv(r):
    h, m = r.randint(1, 5), r.choice([10, 15, 20, 25, 30, 40, 45, 50])
    v = h * 60 + m
    return mk(f"{h} jam {m} menit = ... menit", f"{h}*60+{m}", "unit:menit", "1 jam sama dengan 60 menit.", f"{h} × 60 = {h * 60}. {h * 60} + {m} = {v} menit.",
              [h * 100 + m, h + m, h * 10 + m, v + 60], pad=v)


def u3_pelurus(r):
    x = r.choice([20, 30, 35, 40, 45, 55, 65, 70, 75, 110, 125, 130, 145, 150])
    return mk(f"Dua sudut saling berpelurus. Satu sudut besarnya {x}°. Sudut yang lain ... derajat.", f"180-{x}", "unit:derajat", "Dua sudut berpelurus jumlahnya 180°.",
              f"180° − {x}° = {180 - x}°.", [90 - x if x < 90 else x - 90, 360 - x, 180 + x, x], pad=180 - x)


def u3_penyiku(r):
    x = r.choice([15, 20, 25, 30, 35, 40, 55, 60, 65, 70, 75, 80])
    return mk(f"Dua sudut saling berpenyiku. Satu sudut besarnya {x}°. Sudut yang lain ... derajat.", f"90-{x}", "unit:derajat", "Dua sudut berpenyiku jumlahnya 90°.",
              f"90° − {x}° = {90 - x}°.", [180 - x, 360 - x, 90 + x, x], pad=90 - x)


def u3_segitiga(r):
    a, b = r.randint(30, 80), r.randint(30, 80)
    assert a + b < 160
    return mk(f"Dua sudut sebuah segitiga besarnya {a}° dan {b}°. Sudut ketiga ... derajat.", f"180-{a}-{b}", "unit:derajat", "Jumlah ketiga sudut segitiga adalah 180°.",
              f"180° − {a}° − {b}° = {180 - a - b}°.", [360 - a - b, 180 - a, a + b, 90 - a - b if 90 - a - b > 0 else a + b + 10], pad=180 - a - b)


def u3_jam(r):
    h = r.choice([2, 3, 4, 5, 7, 8, 9, 10])
    a = min(30 * h, 360 - 30 * h)
    return mk(f"Perhatikan jam. Pukul {h}.00 jarum jam dan jarum menit membentuk sudut terkecil ... derajat.", f"min(30*{h},360-30*{h})", "unit:derajat",
              "Satu angka pada jam berjarak 30°. Hitung sudut terkecil.", f"Jarum menit di angka 12 dan jarum jam di angka {h}. Sudutnya {h if h < 7 else 12 - h} × 30° = {a}°.",
              [30 * h if 30 * h != a else 360 - 30 * h, 15 * h, 60 * (h if h < 7 else 12 - h) // 2 + 30, a + 30], pad=a, vis={"kind": "clock", "hour": h, "minute": 0})


def u3_istirahat(r):
    h1, m1 = r.randint(5, 8), r.choice([0, 15, 30, 45])
    dur = r.randint(180, 420)
    ist = r.choice([20, 25, 30, 40])
    e = h1 * 60 + m1 + dur
    return mk(f"Bus berangkat pukul {tstr(h1 * 60 + m1)} dan tiba pukul {tstr(e)}. Di jalan bus berhenti istirahat {ist} menit. Waktu bus benar-benar berjalan ... menit.",
              f"({e}-({h1}*60+{m1}))-{ist}", "unit:menit", "Hitung lama perjalanan, lalu kurangi waktu istirahat.", f"Lama perjalanan {dur} menit. {dur} − {ist} = {dur - ist} menit.",
              [dur, dur + ist, (e // 60 - h1) * 100 + (e % 60 - m1) - ist, dur - ist + 60], pad=dur - ist)


def u3_kaki(r):
    top = r.choice([20, 30, 40, 50, 60, 80, 100, 120])
    return mk(f"Sebuah segitiga sama kaki memiliki sudut puncak {top}°. Besar masing-masing sudut alasnya ... derajat.", f"(180-{top})//2", "unit:derajat",
              "Jumlah sudut 180°. Sudut alas sama besar, jadi sisa sudut dibagi dua.", f"180° − {top}° = {180 - top}°. {180 - top}° ÷ 2 = {(180 - top) // 2}°.",
              [180 - top, top // 2, 90 - top, 180 - top // 2], pad=(180 - top) // 2)


def topic_u3():
    return build("mat-C-ukur-03", "mat-C-pengukuran", "mat-C-ukur-03-s1",
                 [(1, 5, u3_durasi), (1, 4, u3_tambah), (1, 3, u3_konv), (1, 5, u3_pelurus), (2, 5, u3_segitiga), (2, 5, u3_jam),
                  (2, 4, u3_penyiku), (3, 3, u3_film), (3, 3, u3_istirahat), (3, 3, u3_kaki)], 51107)


# ======================================================== mat-C-geo-04
def v_basic(r):
    if r.random() < 0.4:
        s = r.randint(3, 12)
        return mk(f"Volume kubus dengan rusuk {s} cm adalah ... cm³.", f"{s}*{s}*{s}", "unit:cm³", "Volume kubus = rusuk × rusuk × rusuk.", f"{s} × {s} × {s} = {s ** 3} cm³.",
                  [6 * s * s, 3 * s, s * s, 4 * s ** 3 // 4 + s], pad=s ** 3)
    p, l, t = r.randint(5, 20), r.randint(3, 12), r.randint(2, 10)
    return mk(f"Volume balok dengan panjang {p} cm, lebar {l} cm, dan tinggi {t} cm adalah ... cm³.", f"{p}*{l}*{t}", "unit:cm³", "Volume balok = panjang × lebar × tinggi.",
              f"{p} × {l} × {t} = {p * l * t} cm³.", [p + l + t, 2 * (p * l + p * t + l * t), p * l, p * l + t], pad=p * l * t)


def v_kubus_sat(r):
    p, l, t = r.randint(3, 9), r.randint(2, 6), r.randint(2, 6)
    return mk(f"Sebuah balok disusun dari kubus satuan: {p} kubus ke arah panjang, {l} kubus ke arah lebar, dan {t} lapis ke atas. Banyak kubus satuan seluruhnya ...",
              f"{p}*{l}*{t}", "int", "Banyak kubus satuan sama dengan volumenya.", f"{p} × {l} × {t} = {p * l * t} kubus.", [p + l + t, p * l, p * l + t, 2 * (p * l + p * t + l * t)], pad=p * l * t)


def v_peta_jarak(r):
    y = r.randint(1, 8); x1 = r.randint(1, 4); x2 = x1 + r.randint(3, 6)
    horiz = r.random() < 0.5
    A, B = ((x1, y), (x2, y)) if horiz else ((y, x1), (y, x2))
    d = x2 - x1
    return mk(f"Pada peta berpetak, titik A berada di ({A[0]}, {A[1]}) dan titik B di ({B[0]}, {B[1]}). Jarak A ke B ... petak.", f"{x2}-{x1}", "unit:petak",
              "Hitung selisih angka yang berbeda.", f"Selisihnya {x2} − {x1} = {d} petak.", [x2 + x1, d + 1, d - 1, d + 2], pad=d)


def v_gab_add(r):
    p1, l, t = r.randint(6, 12), r.randint(3, 8), r.randint(3, 8)
    p2 = r.randint(3, 8)
    return mk(f"Sebuah bangun ruang tersusun dari dua balok. Balok pertama {p1} cm × {l} cm × {t} cm. Balok kedua {p2} cm × {l} cm × {t} cm. Volume gabungannya ... cm³.",
              f"{p1}*{l}*{t}+{p2}*{l}*{t}", "unit:cm³", "Hitung volume tiap balok, lalu jumlahkan.", f"{p1 * l * t} + {p2 * l * t} = {(p1 + p2) * l * t} cm³.",
              [p1 * l * t, p2 * l * t, (p1 + p2) * (l + t), (p1 + p2) * l * t + p1], pad=(p1 + p2) * l * t)


def v_gab_sub(r):
    p, l, t = r.randint(10, 20), r.randint(6, 12), r.randint(5, 10)
    a, b, c = r.randint(2, p // 2), r.randint(2, l // 2), r.randint(2, t // 2)
    return mk(f"Dari balok kayu {p} cm × {l} cm × {t} cm, sudutnya dipotong balok kecil {a} cm × {b} cm × {c} cm. Volume kayu yang tersisa ... cm³.",
              f"{p}*{l}*{t}-{a}*{b}*{c}", "unit:cm³", "Volume besar dikurangi volume bagian yang dipotong.", f"{p * l * t} − {a * b * c} = {p * l * t - a * b * c} cm³.",
              [p * l * t, p * l * t + a * b * c, a * b * c, p * l * t - a - b - c], pad=p * l * t - a * b * c)


def v_liter(r):
    p, l, t = r.choice([50, 60, 80, 100, 40]), r.choice([30, 40, 50, 60]), r.choice([25, 30, 40, 50])
    assert p * l * t % 1000 == 0
    v = p * l * t // 1000
    return mk(f"Bak air berbentuk balok berukuran {p} cm × {l} cm × {t} cm. Jika penuh, bak itu memuat ... liter. (1 liter = 1.000 cm³)", f"{p}*{l}*{t}//1000", "unit:liter",
              "Hitung volume dalam cm³, lalu bagi 1.000.", f"{dot(p * l * t)} cm³ ÷ 1.000 = {v} liter.", [p * l * t, v * 10, v // 10 if v % 10 == 0 else v + 5, p * l * t // 100], pad=v)


def v_peta_rute(r):
    x1, y1 = r.randint(1, 4), r.randint(1, 4)
    x2, y2 = x1 + r.randint(2, 6), y1 + r.randint(2, 5)
    n = (x2 - x1) + (y2 - y1)
    return mk(f"Pada peta berpetak, {r.choice(NAMA)} berjalan dari A ({x1}, {y1}) ke B ({x2}, {y2}) menyusuri garis petak: dulu ke kanan, lalu ke atas. Berapa petak yang dilalui?",
              f"({x2}-{x1})+({y2}-{y1})", "unit:petak", "Jumlahkan langkah ke kanan dan langkah ke atas.", f"({x2} − {x1}) + ({y2} − {y1}) = {n} petak.",
              [(x2 - x1) * (y2 - y1), n + 2, n - 1, x2 + y2], pad=n)


def v_peta_pos(r):
    x, y = r.randint(1, 5), r.randint(1, 5); dx, dy = r.randint(2, 5), r.randint(1, 4)
    ans = f"({x + dx}, {y + dy})"
    return mk(f"Pada peta berpetak, titik A berada di ({x}, {y}). Dari A bergerak {dx} petak ke kanan dan {dy} petak ke atas. Posisi akhirnya ...", f'"{ans}"', "text",
              "Ke kanan menambah angka pertama. Ke atas menambah angka kedua.", f"Angka pertama {x} + {dx} = {x + dx}. Angka kedua {y} + {dy} = {y + dy}.",
              [f"({x + dy}, {y + dx})", f"({x + dx}, {y - dy if y > dy else y + dy + 1})", f"({x - dx if x > dx else x + dx + 1}, {y + dy})", f"({x + dx + 1}, {y + dy})", f"({x + dx}, {y + dy + 1})", f"({x + dx + 2}, {y + dy})", f"({x + dx}, {y + dy + 2})"], mcq=True)


def v_sebagian(r):
    s = r.choice([20, 30, 40, 50, 60]); x, y = r.choice([(1, 2), (3, 4), (2, 3), (1, 4), (1, 5)])
    v = F(s ** 3 * x, y * 1000)
    assert v.denominator == 1
    v = int(v)
    return mk(f"Bak air berbentuk kubus dengan rusuk {s} cm. Bak diisi air sampai {x}/{y} bagian tingginya. Banyak air dalam bak ... liter. (1 liter = 1.000 cm³)",
              f"F({s}*{s}*{s}*{x},{y * 1000})", "unit:liter", "Hitung dulu volume bak, lalu ambil bagian yang terisi.",
              f"Volume bak {dot(s ** 3)} cm³ = {s ** 3 // 1000} liter. {x}/{y} × {s ** 3 // 1000} = {v} liter.", [s ** 3 // 1000, s ** 3 * x // y, s ** 3 // 1000 - v, v * 10], pad=v)


def v_tinggi(r):
    p, l, t = r.randint(6, 15), r.randint(4, 10), r.randint(3, 12)
    V = p * l * t
    return mk(f"Volume sebuah balok {V} cm³. Panjang alasnya {p} cm dan lebar alasnya {l} cm. Tinggi balok itu ... cm.", f"{V}//({p}*{l})", "unit:cm",
              "Tinggi = volume ÷ (panjang × lebar).", f"{V} ÷ ({p} × {l}) = {t} cm.", [V // p, V // (p + l) if V % (p + l) == 0 else t + p, t + 1, p * l], pad=t)


def topic_g4():
    return build("mat-C-geo-04", "mat-C-geometri", "mat-C-geo-04-s1",
                 [(1, 5, v_basic), (1, 4, v_kubus_sat), (1, 3, v_peta_jarak), (2, 4, v_gab_add), (3, 5, v_gab_sub), (2, 5, v_liter),
                  (2, 3, v_peta_rute), (2, 3, v_peta_pos), (3, 5, v_sebagian), (3, 3, v_tinggi)], 51208)


# ======================================================== manifest + main
# (id, element, kelas, order, title, skill desc, generator)
NEW = [
    ("mat-C-bil-03", "mat-C-bilangan", 5, 1, "Bilangan Cacah sampai 1.000.000, Pembulatan & Penaksiran",
     "Membaca nilai tempat, menghitung, membulatkan, dan menaksir bilangan cacah sampai 1.000.000", topic_b3),
    ("mat-C-bil-04", "mat-C-bilangan", 5, 3, "Penjumlahan & Pengurangan Pecahan Beda Penyebut",
     "Menjumlah dan mengurang pecahan berpenyebut berbeda dalam hitungan dan soal cerita", topic_b4),
    ("mat-C-bil-05", "mat-C-bilangan", 5, 4, "Perkalian & Pembagian Pecahan dan Desimal",
     "Mengalikan dan membagi pecahan serta desimal dalam hitungan dan soal cerita", topic_b5),
    ("mat-C-alj-02", "mat-C-aljabar", 5, 5, "Nilai yang Belum Diketahui dalam Perkalian & Pembagian",
     "Mengisi nilai yang belum diketahui dalam kalimat matematika perkalian dan pembagian", topic_a2),
    ("mat-C-ukur-03", "mat-C-pengukuran", 5, 7, "Durasi Waktu & Besar Sudut",
     "Menghitung durasi waktu dan menentukan besar sudut pelurus, penyiku, dan sudut segitiga", topic_u3),
    ("mat-C-data-02", "mat-C-data", 5, 8, "Tabel, Diagram Batang & Diagram Garis",
     "Membaca dan menganalisis data dari tabel, diagram batang, dan diagram garis", topic_d2),
    ("mat-C-bil-06", "mat-C-bilangan", 6, 10, "Persen dalam Kehidupan Sehari-hari",
     "Menghitung persen, diskon, untung, dan bagian dari jumlah dalam kehidupan sehari-hari", topic_p6),
    ("mat-C-ukur-02", "mat-C-pengukuran", 6, 12, "Luas & Keliling Bangun Datar Gabungan",
     "Menghitung luas dan keliling bangun datar gabungan, termasuk daerah yang tumpang tindih", topic_u2),
    ("mat-C-geo-03", "mat-C-geometri", 6, 13, "Jaring-jaring, Rusuk & Luas Permukaan Kubus dan Balok",
     "Mengurai kubus dan balok menjadi jaring-jaring dan menghitung rusuk serta luas permukaan", topic_g3),
    ("mat-C-geo-04", "mat-C-geometri", 6, 15, "Volume Bangun Ruang Gabungan & Peta Berpetak",
     "Menghitung volume gabungan kubus dan balok, serta menentukan lokasi pada peta berpetak", topic_g4),
]
# new order numbers of the six original topics (ids unchanged)
OLD_ORDER = {"mat-C-bil-01": 2, "mat-C-ukur-01": 6, "mat-C-bil-02": 9, "mat-C-alj-01": 11, "mat-C-geo-01": 14, "mat-C-data-01": 16}


def main():
    man_p = CONTENT / "fase_c.json"
    man = json.loads(man_p.read_text(encoding="utf-8"))
    els = {e["id"]: e for e in man["elements"]}
    for e in man["elements"]:
        e["topics"] = [t for t in e["topics"] if t["id"] in OLD_ORDER]  # drop previously generated, keep originals
        for t in e["topics"]:
            t["order"] = OLD_ORDER[t["id"]]
    for tid, el, kelas, order, title, desc, fn in NEW:
        items = fn()
        (CONTENT / "items" / f"{tid}.json").write_text(json.dumps(items, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        els[el]["topics"].append({
            "id": tid, "title": title, "kelas": kelas, "order": order,
            "skills": [{"id": f"{tid}-s1", "desc": desc, "activity_type": "drill"}],
            "items_file": f"items/{tid}.json"})
        print(f"{tid}: {len(items)} items")
    for e in man["elements"]:
        e["topics"].sort(key=lambda t: t["order"])
    man_p.write_text(json.dumps(man, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
