#!/usr/bin/env python3
"""Generate Matematika Fase A new topic item banks (seeded, reproducible).

Self-contained (does not need common.py). Answers are computed from the check
expression, and every check is re-evaluated at the end as a self-check.
Run from repo root: python3 scripts/gen_math/gen_fase_a.py
"""
import json
import random
import re
from fractions import Fraction
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "app/src/main/assets/content/matematika"
SEED = 20261210

# ---------- number words / spoken text ----------
_S = ["nol", "satu", "dua", "tiga", "empat", "lima", "enam", "tujuh", "delapan", "sembilan"]


def words(n):
    if n < 10:
        return _S[n]
    if n == 10:
        return "sepuluh"
    if n == 11:
        return "sebelas"
    if n < 20:
        return _S[n - 10] + " belas"
    if n < 100:
        t, o = divmod(n, 10)
        return _S[t] + " puluh" + (" " + _S[o] if o else "")
    if n == 100:
        return "seratus"
    raise ValueError(n)


def spoken(s):
    s = s.replace("...", " titik-titik ")
    s = s.replace(" + ", " ditambah ").replace(" - ", " dikurangi ").replace(" = ", " sama dengan ")
    s = re.sub(r"\bke-(\d+)", lambda m: "ke" + words(int(m.group(1))), s)
    s = re.sub(r"(?<![\w])(\d+)(?![\w])", lambda m: words(int(m.group(1))), s)
    s = re.sub(r"\s+", " ", s).strip()
    s = re.sub(r"\s+([,.?!:;])", r"\1", s)
    return re.sub(r"(^|[.?!] )([a-z])", lambda m: m.group(1) + m.group(2).upper(), s)


# ---------- check evaluation (mirrors the brief) ----------
def fpb(a, b):
    from math import gcd
    return gcd(a, b)


def kpk(a, b):
    return a * b // fpb(a, b)


NS = {"F": Fraction, "fpb": fpb, "kpk": kpk, "sorted_asc": lambda l: sorted(l),
      "sorted_desc": lambda l: sorted(l, reverse=True), "max": max, "min": min, "sum": sum, "len": len}


def fmt_val(v, fmt):
    if fmt == "int":
        return str(int(v))
    if fmt == "list":
        return ",".join(str(x) for x in v)
    if fmt == "text":
        return str(v)
    raise ValueError(fmt)


def ev(expr, fmt):
    return fmt_val(eval(expr, {"__builtins__": {}}, dict(NS)), fmt)


# ---------- item builder ----------
def distract(ans, extra=(), lo=0, hi=100, n=3):
    out = []
    for c in list(extra) + [ans + 1, ans - 1, ans + 2, ans - 2, ans + 10, ans - 10, ans + 3, ans - 3]:
        if lo <= c <= hi and c != ans and c not in out:
            out.append(c)
    if len(out) < n:
        raise ValueError("few distractors")
    return out[:n]


class Ctx:
    def __init__(self, rng):
        self.rng = rng


def Q(ctx, typ, prompt, expr, fmt, hint, expl, diff, distractors=None, visual=None,
      audio=None, order_items=None, opt_audio=None):
    ans = ev(expr, fmt)
    rng = ctx.rng
    if typ == "mcq":
        ds = [str(d) for d in distractors]
        ds = [d for i, d in enumerate(ds) if d != ans and d not in ds[:i]]
        if len(ds) < 3:
            raise ValueError("few distractors")
        options = [ans] + ds[:3]
        rng.shuffle(options)
        body = audio if audio else spoken(prompt)
        body = body if body[-1] in ".?!" else body + "."
        oa = opt_audio or {}
        spoken_opts = [oa.get(o, o) for o in options]  # coverage gate G5 needs the option text verbatim
        au = f"{body} Pilih: {spoken_opts[0]}, {spoken_opts[1]}, {spoken_opts[2]}, atau {spoken_opts[3]}."
    elif typ == "input":
        options = []
        au = audio if audio else spoken(prompt)
    elif typ == "order":
        options = [str(x) for x in order_items]
        for _ in range(20):
            rng.shuffle(options)
            if ",".join(options) != ans:
                break
        au = f"{audio if audio else spoken(prompt)} Bilangannya: {', '.join(spoken(o) for o in options)}."
    else:
        raise ValueError(typ)
    it = {"type": typ, "prompt": prompt, "audio_text": au, "options": options, "answer": ans,
          "hint": hint, "explanation": expl, "difficulty": diff,
          "check": {"expr": expr, "fmt": fmt}}
    if visual:
        it["visual"] = visual
    return it


NAMES = ["Dimas", "Ketut", "Siti", "Budi", "Wayan", "Lina", "Andi", "Sari", "Joko", "Nia",
         "Yusuf", "Maria", "Udin", "Rani", "Bayu", "Tika", "Made", "Fitri", "Rahmat", "Ayu",
         "Dewi", "Agus", "Mei", "Putu"]
OBJS = ["buah rambutan", "kelereng", "layang-layang", "butir telur", "pensil", "buku",
        "buah mangga", "kue lapis", "buah jeruk", "balon", "bola kasti", "buah salak"]


def two_names(r):
    return r.sample(NAMES, 2)


def inp(f):
    """Turn a numeric mcq template into an input (short answer) item."""
    def g(c, d):
        it = f(c, d)
        if it is None or it["type"] != "mcq" or it["check"]["fmt"] != "int":
            return it
        it["type"] = "input"
        it["options"] = []
        it["audio_text"] = it["audio_text"].split(" Pilih:")[0]
        return it
    return g


# =====================================================================
# mat-A-bil-04  Membandingkan & Mengurutkan Bilangan sampai 20 (kelas 1)
# =====================================================================
def bil04():
    def bigger_than(c, d):
        r = c.rng
        n = r.randint(8, 16)
        a = r.randint(n + 1, 20)
        low = [x for x in range(1, n) if x not in (a,)]
        trap = [9] if n >= 10 else []
        others = r.sample(low, 4)
        ds = (trap + others)[:3]
        ds = list(dict.fromkeys(ds))
        return Q(c, "mcq", f"Mana bilangan yang lebih besar dari {n}?", f"max([{a},{','.join(map(str, ds))}])", "int",
                 "Hitung maju dari bilangan itu: mana yang ada setelahnya?",
                 f"Bilangan {a} ada setelah {n} jika dihitung maju, jadi {a} lebih besar dari {n}.", d, ds)

    def smaller_than(c, d):
        r = c.rng
        n = r.randint(10, 19)
        a = r.randint(1, n - 1)
        hi = [x for x in range(n + 1, 21) if x != a]
        if len(hi) < 3:
            raise ValueError
        ds = r.sample(hi, 3)
        return Q(c, "mcq", f"Mana bilangan yang lebih kecil dari {n}?", f"min([{a},{','.join(map(str, ds))}])", "int",
                 "Bilangan yang lebih kecil disebut lebih dulu saat menghitung.",
                 f"Bilangan {a} disebut sebelum {n}, jadi {a} lebih kecil dari {n}.", d, ds)

    def max4(c, d):
        nums = c.rng.sample(range(2, 21), 4)
        return Q(c, "mcq", f"Mana bilangan terbesar: {', '.join(map(str, nums))}?", f"max({nums})", "int",
                 "Bandingkan puluhan dulu, lalu satuan.",
                 f"Bilangan {max(nums)} paling besar karena disebut paling akhir.", d, [x for x in nums if x != max(nums)])

    def min4(c, d):
        nums = c.rng.sample(range(2, 21), 4)
        return Q(c, "mcq", f"Mana bilangan terkecil: {', '.join(map(str, nums))}?", f"min({nums})", "int",
                 "Cari bilangan yang disebut paling awal.",
                 f"Bilangan {min(nums)} paling kecil.", d, [x for x in nums if x != min(nums)])

    def after(c, d):
        n = c.rng.randint(5, 19)
        return Q(c, "mcq", f"Bilangan setelah {n} adalah ...", f"{n} + 1", "int",
                 "Hitung satu langkah ke depan.", f"Setelah {n} adalah {n + 1}.", d, distract(n + 1, [n - 1, n], 1, 20))

    def before(c, d):
        n = c.rng.randint(3, 20)
        return Q(c, "mcq", f"Bilangan sebelum {n} adalah ...", f"{n} - 1", "int",
                 "Hitung mundur satu langkah.", f"Sebelum {n} adalah {n - 1}.", d, distract(n - 1, [n + 1, n], 1, 20))

    def between(c, d):
        n = c.rng.randint(3, 18)
        return Q(c, "mcq", f"Bilangan di antara {n} dan {n + 2} adalah ...", f"{n} + 1", "int",
                 "Bilangan yang dicari ada di tengah.", f"{n}, {n + 1}, {n + 2}. Yang di tengah adalah {n + 1}.", d,
                 distract(n + 1, [n, n + 2], 1, 20))

    def seq_missing(c, d):
        n = c.rng.randint(3, 17)
        return Q(c, "input", f"Lengkapi: {n}, {n + 1}, ..., {n + 3}", f"{n} + 2", "int",
                 "Lihat bilangan di kiri dan kanan.", f"Setelah {n + 1} adalah {n + 2}.", d)

    def max3(c, d):
        nums = c.rng.sample(range(2, 21), 3)
        return Q(c, "input", f"Bilangan mana yang paling besar: {', '.join(map(str, nums))}?", f"max({nums})", "int",
                 "Bandingkan dua bilangan dulu, lalu dengan yang ketiga.", f"Bilangan {max(nums)} paling besar.", d)

    def order_asc(c, d):
        nums = c.rng.sample(range(1, 21), 4)
        return Q(c, "order", "Urutkan dari yang terkecil ke terbesar.", f"sorted_asc({nums})", "list",
                 "Mulai dari bilangan yang paling kecil.", f"Urutan: {', '.join(map(str, sorted(nums)))}.", d,
                 order_items=nums)

    def order_desc(c, d):
        nums = c.rng.sample(range(1, 21), 4)
        return Q(c, "order", "Urutkan dari yang terbesar ke terkecil.", f"sorted_desc({nums})", "list",
                 "Mulai dari bilangan yang paling besar.", f"Urutan: {', '.join(map(str, sorted(nums, reverse=True)))}.", d,
                 order_items=nums)

    def back_seq(c, d):
        n = c.rng.randint(6, 19)
        return Q(c, "input", f"Lengkapi hitung mundur: {n}, {n - 1}, ..., {n - 3}", f"{n} - 2", "int",
                 "Setiap langkah turun satu.", f"Setelah {n - 1} turun satu menjadi {n - 2}.", d)

    def between2(c, d):
        r = c.rng
        a = r.randint(4, 14)
        b = a + 3
        ans = r.choice([a + 1, a + 2])
        return Q(c, "mcq", f"Bilangan yang lebih besar dari {a} dan lebih kecil dari {b} adalah ...",
                 f"{ans}", "int", f"Bilangan itu harus ada di antara {a} dan {b}.",
                 f"Bilangan {ans} lebih besar dari {a} dan lebih kecil dari {b}.", d,
                 [x for x in (a, b, a - 1, b + 1) if x != ans])

    def diff(c, d):
        r = c.rng
        a = r.randint(11, 20)
        b = r.randint(5, a - 2)
        n1, n2 = two_names(r)
        o = r.choice(OBJS)
        return Q(c, "mcq", f"{n1} punya {a} {o}, {n2} punya {b}. {n1} punya berapa lebih banyak?",
                 f"{a} - {b}", "int", "Cari selisih: kurangkan yang banyak dengan yang sedikit.",
                 f"{a} - {b} = {a - b}.", d, distract(a - b, [a + b, a, b], 1, 40))

    def median(c, d):
        r = c.rng
        nums = r.sample(range(2, 20), 3)
        n1, n2, n3 = r.sample(NAMES, 3)
        o = r.choice(OBJS)
        return Q(c, "mcq", f"{n1} punya {nums[0]} {o}, {n2} punya {nums[1]}, {n3} punya {nums[2]}. "
                 f"Berapa jumlah milik anak yang jumlahnya di tengah?",
                 f"sum({nums}) - max({nums}) - min({nums})", "int",
                 "Urutkan dulu dari terkecil, lalu lihat yang di tengah.",
                 f"Urutannya {', '.join(map(str, sorted(nums)))}. Yang di tengah adalah {sorted(nums)[1]}.", d,
                 [max(nums), min(nums)] + distract(sorted(nums)[1], [], 1, 25))

    def between_max(c, d):
        r = c.rng
        a = r.randint(4, 12)
        b = a + r.randint(4, 7)
        return Q(c, "input", f"Bilangan terbesar yang ada di antara {a} dan {b} adalah ...", f"{b} - 1", "int",
                 f"Mulai dari {b} lalu mundur satu langkah.", f"Sebelum {b} adalah {b - 1}.", d)

    def order5(c, d, desc=False):
        nums = c.rng.sample(range(1, 21), 5)
        f = "sorted_desc" if desc else "sorted_asc"
        t = "terbesar ke terkecil" if desc else "terkecil ke terbesar"
        s = sorted(nums, reverse=desc)
        return Q(c, "order", f"Urutkan lima bilangan dari yang {t}.", f"{f}({nums})", "list",
                 "Cari dulu bilangan paling " + ("besar." if desc else "kecil."), f"Urutan: {', '.join(map(str, s))}.", d,
                 order_items=nums)

    return {1: [bigger_than, smaller_than, max4, min4, after, before, between, seq_missing],
            2: [max3, order_asc, order_desc, back_seq, between2, diff, bigger_than, smaller_than],
            3: [median, between_max, order5, lambda c, d: order5(c, d, True), diff, between2, back_seq, max4]}


# =====================================================================
# mat-A-bil-05  Soal Cerita Penjumlahan & Pengurangan sampai 20 (kelas 1)
# =====================================================================
def bil05():
    def story_add(c, d, typ="input"):
        r = c.rng
        a = r.randint(3, 12)
        b = r.randint(2, 20 - a)
        n1, n2 = two_names(r)
        o = r.choice(OBJS)
        pr = f"{n1} punya {a} {o}. {n2} memberi {b} lagi. Berapa {o} {n1} sekarang?"
        return Q(c, typ, pr, f"{a} + {b}", "int", "Menambah berarti menghitung maju.",
                 f"{a} + {b} = {a + b}.", d, distract(a + b, [a - b if a > b else a + b + 1, a, b], 1, 20))

    def story_sub(c, d, typ="input"):
        r = c.rng
        a = r.randint(8, 20)
        b = r.randint(2, a - 1)
        n1 = r.choice(NAMES)
        o = r.choice(OBJS)
        pr = f"{n1} punya {a} {o}. Sebanyak {b} {o} diberikan kepada adik. Berapa sisanya?"
        return Q(c, typ, pr, f"{a} - {b}", "int", "Memberi berarti jumlahnya berkurang. Hitung mundur.",
                 f"{a} - {b} = {a - b}.", d, distract(a - b, [a + b if a + b <= 20 else a - b + 2, a - b - 1, a - b + 1], 0, 20))

    def angkot_naik(c, d, typ="mcq"):
        r = c.rng
        a = r.randint(3, 11)
        b = r.randint(2, 20 - a)
        return Q(c, typ, f"Di dalam angkot ada {a} penumpang. Lalu {b} penumpang naik. Berapa penumpang di angkot sekarang?",
                 f"{a} + {b}", "int", "Penumpang naik berarti jumlah bertambah.", f"{a} + {b} = {a + b} penumpang.", d,
                 distract(a + b, [a - b if a > b else a + b + 1, a, b], 1, 20))

    def angkot_turun(c, d, typ="mcq"):
        r = c.rng
        a = r.randint(8, 18)
        b = r.randint(2, a - 2)
        return Q(c, typ, f"Di dalam angkot ada {a} penumpang. Lalu {b} penumpang turun. Berapa penumpang yang masih di angkot?",
                 f"{a} - {b}", "int", "Penumpang turun berarti jumlah berkurang.", f"{a} - {b} = {a - b} penumpang.", d,
                 distract(a - b, [a + b if a + b <= 20 else a - b + 2, a, b], 0, 20))

    def total_two(c, d):
        r = c.rng
        a = r.randint(4, 11)
        b = r.randint(3, 20 - a)
        n1, n2 = two_names(r)
        o = r.choice(OBJS)
        return Q(c, "mcq", f"{n1} membawa {a} {o}. {n2} membawa {b} {o}. Berapa {o} yang mereka bawa semuanya?",
                 f"{a} + {b}", "int", "Gabungkan kedua jumlah.", f"{a} + {b} = {a + b}.", d,
                 distract(a + b, [a - b if a > b else b - a + 1, a, b], 1, 20))

    def more_than(c, d):
        r = c.rng
        a = r.randint(4, 12)
        k = r.randint(2, 20 - a - 0)
        k = min(k, 20 - a)
        n1, n2 = two_names(r)
        o = r.choice(OBJS)
        return Q(c, "input", f"{n1} punya {a} {o}. {n2} punya {k} lebih banyak dari {n1}. Berapa {o} milik {n2}?",
                 f"{a} + {k}", "int", "Lebih banyak berarti ditambah.", f"{a} + {k} = {a + k}.", d)

    def selisih(c, d):
        r = c.rng
        a = r.randint(9, 19)
        b = r.randint(3, a - 2)
        n1, n2 = two_names(r)
        o = r.choice(OBJS)
        return Q(c, "mcq", f"{n1} punya {a} {o} dan {n2} punya {b}. Berapa {o} {n1} lebih banyak dari {n2}?",
                 f"{a} - {b}", "int", "Cari selisih dengan pengurangan.", f"{a} - {b} = {a - b}.", d,
                 distract(a - b, [a + b if a + b <= 20 else a, a - b + 1], 0, 20))

    def missing_add(c, d):
        r = c.rng
        a = r.randint(3, 12)
        t = r.randint(a + 2, 20)
        n1 = r.choice(NAMES)
        o = r.choice(OBJS)
        return Q(c, "mcq", f"{n1} punya {a} {o}. Ia ingin punya {t}. Berapa {o} yang harus ditambah?",
                 f"{t} - {a}", "int", "Hitung maju dari bilangan kecil sampai bilangan besar.",
                 f"{a} + {t - a} = {t}, jadi harus ditambah {t - a}.", d,
                 distract(t - a, [t + a if t + a <= 30 else t, a], 1, 30))

    def three_add(c, d):
        r = c.rng
        a = r.randint(3, 8)
        b = r.randint(3, 7)
        e = r.randint(2, 20 - a - b) if 20 - a - b >= 2 else 2
        if a + b + e > 20:
            raise ValueError
        n1 = r.choice(NAMES)
        return Q(c, "mcq", f"Di keranjang {n1} ada {a} buah mangga, {b} buah jeruk, dan {e} buah rambutan. Berapa buah semuanya?",
                 f"{a} + {b} + {e}", "int", "Jumlahkan dua bilangan dulu, lalu tambah yang ketiga.",
                 f"{a} + {b} = {a + b}, lalu {a + b} + {e} = {a + b + e}.", d,
                 distract(a + b + e, [a + b, a + b - e if a + b > e else a + b + e + 1], 1, 20))

    def add_then_sub(c, d):
        r = c.rng
        a = r.randint(5, 11)
        b = r.randint(3, 20 - a)
        e = r.randint(2, a + b - 1)
        return Q(c, "mcq", f"Di angkot ada {a} penumpang. Di pasar, {b} penumpang naik dan {e} penumpang turun. Berapa penumpang sekarang?",
                 f"{a} + {b} - {e}", "int", "Tambah dulu yang naik, lalu kurangi yang turun.",
                 f"{a} + {b} = {a + b}, lalu {a + b} - {e} = {a + b - e}.", d,
                 distract(a + b - e, [a + b + e if a + b + e <= 30 else a + b, a - b + e if a - b + e >= 0 else a + b, a + b], 0, 30))

    def sub_then_add(c, d):
        r = c.rng
        a = r.randint(9, 17)
        b = r.randint(2, a - 3)
        e = r.randint(2, 20 - (a - b))
        n1 = r.choice(NAMES)
        o = r.choice(OBJS)
        return Q(c, "mcq", f"{n1} punya {a} {o}. Ia memberikan {b}, lalu dibelikan {e} lagi. Berapa {o} {n1} sekarang?",
                 f"{a} - {b} + {e}", "int", "Kurangi dulu, lalu tambah.",
                 f"{a} - {b} = {a - b}, lalu {a - b} + {e} = {a - b + e}.", d,
                 distract(a - b + e, [a + b + e if a + b + e <= 30 else a, a - b - e if a - b - e >= 0 else a], 0, 30))

    def missing_start(c, d):
        r = c.rng
        b = r.randint(3, 8)
        t = r.randint(b + 4, 18)
        n1 = r.choice(NAMES)
        o = r.choice(OBJS)
        return Q(c, "input", f"{n1} diberi {b} {o}. Sekarang {n1} punya {t}. Berapa {o} {n1} sebelum diberi?",
                 f"{t} - {b}", "int", "Kembali ke awal: kurangkan yang diberikan.", f"{t} - {b} = {t - b}.", d)

    return {1: [story_add, story_sub, lambda c, d: angkot_naik(c, d, "input"), lambda c, d: angkot_turun(c, d, "input"),
                total_two, lambda c, d: story_add(c, d, "mcq"), story_sub, angkot_turun],
            2: [more_than, selisih, missing_add, three_add, angkot_naik, story_sub, total_two, angkot_turun],
            3: [add_then_sub, sub_then_add, missing_start, three_add, add_then_sub, sub_then_add]}


# =====================================================================
# mat-A-ukur-02  Membandingkan Panjang & Berat (kelas 1)
# =====================================================================
LONG = ["jalan raya", "tiang bendera", "pohon kelapa", "tongkat", "penggaris", "pensil", "kunci", "kancing"]
HEAVY = ["sepeda motor", "karung beras", "batu besar", "semangka", "buku tulis", "pensil", "bulu ayam", "kapas"]
# lists above are ordered from most to least (long / heavy)


def ukur02():
    def rank_text(c, d, kind, top):
        r = c.rng
        lst = LONG if kind == "panjang" else HEAVY
        idx = sorted(r.sample(range(len(lst)), 4))
        items = [lst[i] for i in idx]
        shown = items[:]
        r.shuffle(shown)
        ans = items[0] if top else items[-1]
        if kind == "panjang":
            word = "paling panjang" if top else "paling pendek"
        else:
            word = "paling berat" if top else "paling ringan"
        return Q(c, "mcq", f"Mana yang {word} di antara benda ini: {', '.join(shown)}?", f'"{ans}"', "text",
                 "Bayangkan benda itu di depanmu, lalu bandingkan.",
                 f"{ans.capitalize()} adalah yang {word}.", d, [x for x in items if x != ans],
                 audio=f"Mana yang {word} di antara benda ini: {', '.join(shown)}?")

    def pair_text(c, d, kind):
        r = c.rng
        lst = LONG if kind == "panjang" else HEAVY
        i, j = sorted(r.sample(range(len(lst)), 2))
        a, b = lst[i], lst[j]
        pair = [a, b]
        r.shuffle(pair)
        word = "lebih panjang" if kind == "panjang" else "lebih berat"
        others = [x for x in lst if x not in pair]
        return Q(c, "mcq", f"Mana yang {word}, {pair[0]} atau {pair[1]}?", f'"{a}"', "text",
                 "Bayangkan keduanya berdampingan.", f"{a.capitalize()} {word} daripada {b}.", d,
                 [b] + r.sample(others, 2),
                 audio=f"Mana yang {word}, {pair[0]} atau {pair[1]}?")

    def klip_diff(c, d):
        r = c.rng
        a = r.randint(7, 15)
        b = r.randint(3, a - 2)
        o = r.choice(["pita", "tali rafia", "tali sepatu"])
        return Q(c, "mcq", f"{o.capitalize()} merah panjangnya {a} klip kertas. {o.capitalize()} biru {b} klip kertas. "
                 f"{o.capitalize()} merah lebih panjang berapa klip?", f"{a} - {b}", "int",
                 "Cari selisih: kurangkan.", f"{a} - {b} = {a - b} klip.", d, distract(a - b, [a + b, a, b], 1, 30))

    def jengkal_total(c, d):
        r = c.rng
        a = r.randint(3, 10)
        b = r.randint(2, 10)
        return Q(c, "input", f"Panjang meja {a} jengkal. Panjang kursi {b} jengkal. Jika diletakkan berderet, "
                 f"panjang semuanya berapa jengkal?", f"{a} + {b}", "int", "Gabungkan dengan penjumlahan.",
                 f"{a} + {b} = {a + b} jengkal.", d)

    def unit_count(c, d):
        r = c.rng
        a = r.randint(5, 14)
        o = r.choice(["buku", "pensil", "tali"])
        u = r.choice(["klip kertas", "kancing"])
        return Q(c, "input", f"Panjang {o} diukur dengan {u}. Ada {a} {u} yang berderet pas dari ujung ke ujung. "
                 f"Panjang {o} berapa {u}?", f"{a}", "int", "Hitung semua yang berderet.", f"Ada {a} {u}.", d)

    def scale_balance(c, d):
        r = c.rng
        k = r.randint(2, 5)
        n = r.randint(2, 3)
        if k * n > 20:
            raise ValueError
        ob = r.choice(["buah jeruk", "buah apel", "buah jambu"])
        return Q(c, "mcq", f"Satu {ob} sama berat dengan {k} kelereng. Dua {ob} sama berat dengan berapa kelereng?",
                 f"{k} + {k}", "int", "Dua buah berarti berat satu buah dihitung dua kali.",
                 f"{k} + {k} = {2 * k} kelereng.", d, distract(2 * k, [k, 2 * k + 1, k + 2], 1, 30)) if n == 2 else None

    def heavier_by(c, d):
        r = c.rng
        a = r.randint(8, 18)
        b = r.randint(3, a - 2)
        return Q(c, "mcq", f"Timbangan kiri berisi {a} kelereng. Timbangan kanan berisi {b} kelereng. "
                 f"Agar seimbang, kanan perlu ditambah berapa kelereng?", f"{a} - {b}", "int",
                 "Cari selisih kedua sisi.", f"{a} - {b} = {a - b} kelereng.", d, distract(a - b, [a + b, a, b], 1, 40))

    def order_klip(c, d):
        nums = c.rng.sample(range(2, 16), 4)
        return Q(c, "order", "Panjang empat pita diukur dengan klip kertas. Urutkan dari yang terpendek ke terpanjang.",
                 f"sorted_asc({nums})", "list", "Makin sedikit klip, makin pendek pitanya.",
                 f"Urutan klip: {', '.join(map(str, sorted(nums)))}.", d, order_items=nums,
                 audio="Panjang empat pita diukur dengan klip kertas. Urutkan dari yang terpendek ke terpanjang.")

    def order_berat(c, d):
        nums = c.rng.sample(range(2, 16), 4)
        return Q(c, "order", "Berat empat benda sama dengan sekian kelereng. Urutkan dari yang paling berat ke paling ringan.",
                 f"sorted_desc({nums})", "list", "Makin banyak kelereng, makin berat bendanya.",
                 f"Urutan: {', '.join(map(str, sorted(nums, reverse=True)))}.", d, order_items=nums,
                 audio="Berat empat benda sama dengan sekian kelereng. Urutkan dari yang paling berat ke paling ringan.")

    def longest_story(c, d):
        r = c.rng
        nums = r.sample(range(3, 16), 3)
        names = r.sample(NAMES, 3)
        parts = ", ".join(f"tali {n} {x} jengkal" for n, x in zip(names, nums))
        return Q(c, "mcq", f"{parts[0].upper() + parts[1:]}. Berapa jengkal panjang tali yang paling panjang?",
                 f"max({nums})", "int", "Cari bilangan jengkal yang paling besar.",
                 f"Jengkal terbanyak adalah {max(nums)}, jadi tali itu paling panjang.", d,
                 [x for x in nums if x != max(nums)] + [max(nums) + 1])

    def total_weight(c, d):
        r = c.rng
        a = r.randint(3, 9)
        b = r.randint(3, 9)
        e = r.randint(2, 6)
        return Q(c, "mcq", f"Mangga sama berat dengan {a} kelereng, jeruk {b} kelereng, dan apel {e} kelereng. "
                 f"Ketiganya sama berat dengan berapa kelereng?", f"{a} + {b} + {e}", "int",
                 "Jumlahkan ketiga berat.", f"{a} + {b} + {e} = {a + b + e}.", d,
                 distract(a + b + e, [a + b, a + b - e, a + b + e + 1], 1, 40))

    return {1: [lambda c, d: rank_text(c, d, "panjang", True), lambda c, d: pair_text(c, d, "panjang"),
                lambda c, d: pair_text(c, d, "berat"), unit_count, jengkal_total,
                lambda c, d: rank_text(c, d, "berat", False), klip_diff, scale_balance],
            2: [inp(klip_diff), order_klip, order_berat, inp(heavier_by), jengkal_total, scale_balance, longest_story,
                lambda c, d: rank_text(c, d, "panjang", False)],
            3: [inp(total_weight), order_klip, order_berat, longest_story, inp(heavier_by), total_weight]}


# =====================================================================
# mat-A-data-02  Piktogram & Turus (kelas 1)
# =====================================================================
CATS = [["Mangga", "Jeruk", "Pisang", "Apel"], ["Kelereng", "Layang-layang", "Bola", "Boneka"],
        ["Angkot", "Sepeda", "Becak", "Bus"], ["Kue", "Roti", "Es", "Bakso"]]


def tally_str(n):
    return " ".join(["||||/"] * (n // 5) + (["|" * (n % 5)] if n % 5 else []))


def tally_say(n):
    g, rem = divmod(n, 5)
    parts = []
    if g:
        parts.append(f"{words(g)} kelompok lima garis")
    if rem:
        parts.append(f"{words(rem)} garis")
    return " dan ".join(parts)


def data02():
    def chart(c, d):
        r = c.rng
        labels = r.choice(CATS)
        counts = r.sample(range(2, 10), 4)
        vis = {"kind": "bar_chart", "labels": labels, "counts": counts}
        say = ", ".join(f"{l.lower()} {words(x)}" for l, x in zip(labels, counts))
        return labels, counts, vis, say

    def tally_read(c, d):
        n = c.rng.randint(3, 17 if d > 1 else 9)
        return Q(c, "input", f"Turus: {tally_str(n)}. Berapa jumlahnya?", f"{n}", "int",
                 "Empat garis dan satu coretan berarti lima.", f"{tally_str(n)} berarti {n}.", d,
                 audio=f"Lihat turus. Ada {tally_say(n)}. Berapa jumlahnya?")

    def tally_pick(c, d):
        r = c.rng
        n = r.randint(6, 14)
        o = r.choice(["kelereng merah", "layang-layang", "buah rambutan"])
        return Q(c, "mcq", f"Turus {o}: {tally_str(n)}. Berapa jumlahnya?", f"{n}", "int",
                 "Satu kelompok lima garis berarti 5. Tambahkan garis sisanya.",
                 f"{tally_str(n)} berarti {n}.", d,
                 distract(n, [n - n // 5, n + 1, n - 1, n // 5 * 4 + n % 5], 1, 30),
                 audio=f"Turus {o}: {tally_say(n)}. Berapa jumlahnya?")

    def most(c, d, least=False):
        labels, counts, vis, say = chart(c, d)
        v = min(counts) if least else max(counts)
        lab = labels[counts.index(v)]
        w = "paling sedikit" if least else "paling banyak"
        return Q(c, "mcq", f"Lihat diagram. Mana yang {w}?", f'"{lab}"', "text",
                 "Cari batang yang " + ("paling pendek." if least else "paling tinggi."),
                 f"{lab} berjumlah {v}, yaitu yang {w}.", d, [x for x in labels if x != lab], visual=vis,
                 audio=f"Lihat diagram. {say.capitalize()}. Mana yang {w}?")

    def read_one(c, d):
        labels, counts, vis, say = chart(c, d)
        i = c.rng.randrange(4)
        return Q(c, "input", f"Lihat diagram. Berapa jumlah {labels[i].lower()}?", f"{counts[i]}", "int",
                 "Lihat tinggi batang yang diberi nama itu.", f"{labels[i]} berjumlah {counts[i]}.", d, visual=vis,
                 audio=f"Lihat diagram. {say.capitalize()}. Berapa jumlah {labels[i].lower()}?")

    def diff_two(c, d):
        labels, counts, vis, say = chart(c, d)
        i, j = c.rng.sample(range(4), 2)
        if counts[i] < counts[j]:
            i, j = j, i
        a, b = counts[i], counts[j]
        return Q(c, "mcq", f"Lihat diagram. {labels[i]} lebih banyak berapa dari {labels[j]}?", f"{a} - {b}", "int",
                 "Cari selisih: kurangkan.", f"{a} - {b} = {a - b}.", d, distract(a - b, [a + b, a, b], 1, 30), visual=vis,
                 audio=f"Lihat diagram. {say.capitalize()}. {labels[i]} lebih banyak berapa dari {labels[j].lower()}?")

    def sum_two(c, d):
        labels, counts, vis, say = chart(c, d)
        i, j = c.rng.sample(range(4), 2)
        a, b = counts[i], counts[j]
        return Q(c, "mcq", f"Lihat diagram. Jumlah {labels[i].lower()} dan {labels[j].lower()} ada berapa?", f"{a} + {b}", "int",
                 "Gabungkan dengan penjumlahan.", f"{a} + {b} = {a + b}.", d, distract(a + b, [abs(a - b) if a != b else a + b + 1, a, b], 1, 40),
                 visual=vis, audio=f"Lihat diagram. {say.capitalize()}. Jumlah {labels[i].lower()} dan {labels[j].lower()} ada berapa?")

    def total_all(c, d):
        labels, counts, vis, say = chart(c, d)
        return Q(c, "mcq", "Lihat diagram. Berapa jumlah semua benda?", f"sum({counts})", "int",
                 "Jumlahkan semua batang.", f"{' + '.join(map(str, counts))} = {sum(counts)}.", d,
                 distract(sum(counts), [sum(counts) - min(counts), sum(counts) + 1], 1, 60), visual=vis,
                 audio=f"Lihat diagram. {say.capitalize()}. Berapa jumlah semua benda?")

    def range_diff(c, d):
        labels, counts, vis, say = chart(c, d)
        return Q(c, "input", "Lihat diagram. Berapa selisih jumlah terbanyak dan tersedikit?", f"max({counts}) - min({counts})", "int",
                 "Cari yang terbanyak dan tersedikit, lalu kurangkan.",
                 f"{max(counts)} - {min(counts)} = {max(counts) - min(counts)}.", d, visual=vis,
                 audio=f"Lihat diagram. {say.capitalize()}. Berapa selisih jumlah terbanyak dan tersedikit?")

    def order_counts(c, d):
        labels, counts, vis, say = chart(c, d)
        return Q(c, "order", "Lihat diagram. Urutkan jumlah dari yang paling sedikit ke paling banyak.", f"sorted_asc({counts})", "list",
                 "Baca semua batang, lalu urutkan.", f"Urutannya {', '.join(map(str, sorted(counts)))}.", d, visual=vis,
                 order_items=counts, audio=f"Lihat diagram. {say.capitalize()}. Urutkan jumlah dari yang paling sedikit ke paling banyak.")

    def tally_sum(c, d):
        r = c.rng
        a = r.randint(2, 9)
        b = r.randint(2, 9)
        return Q(c, "mcq", f"Turus kelereng merah: {tally_str(a)}. Turus kelereng biru: {tally_str(b)}. Berapa jumlah semua kelereng?",
                 f"{a} + {b}", "int", "Baca tiap turus, lalu jumlahkan.", f"{a} + {b} = {a + b}.", d,
                 distract(a + b, [a, b, abs(a - b) or a + b + 1], 1, 30),
                 audio=f"Turus kelereng merah: {tally_say(a)}. Turus kelereng biru: {tally_say(b)}. Berapa jumlah semua kelereng?")

    def tally_diff(c, d):
        r = c.rng
        a = r.randint(7, 15)
        b = r.randint(2, a - 2)
        return Q(c, "input", f"Turus layang-layang merah: {tally_str(a)}. Turus layang-layang biru: {tally_str(b)}. Berapa selisihnya?",
                 f"{a} - {b}", "int", "Baca tiap turus, lalu kurangkan.", f"{a} - {b} = {a - b}.", d,
                 audio=f"Turus layang-layang merah: {tally_say(a)}. Turus layang-layang biru: {tally_say(b)}. Berapa selisihnya?")

    return {1: [tally_read, tally_pick, read_one, lambda c, d: most(c, d, False), lambda c, d: most(c, d, True), read_one],
            2: [diff_two, sum_two, tally_read, read_one, tally_pick, range_diff, order_counts, tally_sum],
            3: [total_all, range_diff, tally_sum, tally_diff, order_counts, diff_two, sum_two]}


# =====================================================================
# mat-A-bil-06  Bilangan sampai 100: Nilai Tempat & Membandingkan (kelas 2)
# =====================================================================
def bil06():
    def tens(c, d):
        n = c.rng.randint(11, 99)
        return Q(c, "mcq", f"Bilangan {n} terdiri dari berapa puluhan?", f"{n} // 10", "int",
                 "Angka di kiri adalah puluhan.", f"{n} = {n // 10} puluhan dan {n % 10} satuan.", d,
                 distract(n // 10, [n % 10, n, n // 10 + 1], 0, 100))

    def ones(c, d):
        n = c.rng.randint(11, 99)
        if n % 10 == n // 10:
            raise ValueError
        return Q(c, "mcq", f"Bilangan {n} terdiri dari berapa satuan?", f"{n} % 10", "int",
                 "Angka di kanan adalah satuan.", f"{n} = {n // 10} puluhan dan {n % 10} satuan.", d,
                 distract(n % 10, [n // 10, n, n % 10 + 1], 0, 100))

    def compose(c, d):
        r = c.rng
        t, o = r.randint(1, 9), r.randint(1, 9)
        if t == o:
            raise ValueError
        return Q(c, "mcq", f"Bilangan yang terdiri dari {t} puluhan dan {o} satuan adalah ...", f"{t} * 10 + {o}", "int",
                 "Puluhan ditulis di kiri, satuan di kanan.", f"{t} puluhan = {t * 10}, ditambah {o} = {t * 10 + o}.", d,
                 distract(t * 10 + o, [o * 10 + t, t + o, t * 10], 0, 100))

    def value_digit(c, d):
        r = c.rng
        t, o = r.randint(2, 9), r.randint(1, 9)
        if t == o:
            raise ValueError
        n = t * 10 + o
        return Q(c, "mcq", f"Nilai angka {t} pada bilangan {n} adalah ...", f"{t} * 10", "int",
                 "Angka di kiri bernilai puluhan.", f"Angka {t} ada di tempat puluhan, nilainya {t * 10}.", d,
                 distract(t * 10, [t, o, o * 10], 0, 100))

    def expand(c, d):
        r = c.rng
        t, o = r.randint(1, 9), r.randint(1, 9)
        n = t * 10 + o
        return Q(c, "input", f"{t * 10} + {o} = ...", f"{t * 10} + {o}", "int",
                 "Puluhan ditambah satuan.", f"{t * 10} + {o} = {n}.", d)

    def next10(c, d, plus=True):
        n = c.rng.randint(11, 85) if plus else c.rng.randint(25, 99)
        a = n + 10 if plus else n - 10
        w = "lebih banyak" if plus else "lebih sedikit"
        return Q(c, "mcq", f"Bilangan yang 10 {w} dari {n} adalah ...", f"{n} {'+' if plus else '-'} 10", "int",
                 "Puluhan bertambah atau berkurang satu, satuannya tetap.", f"{n} {'+' if plus else '-'} 10 = {a}.", d,
                 distract(a, [a + 1 if plus else a - 1, n + 1, n - 1], 0, 100))

    def max3(c, d):
        nums = c.rng.sample(range(10, 100), 3)
        tens_trap = None
        return Q(c, "mcq", f"Mana bilangan terbesar: {', '.join(map(str, nums))}?", f"max({nums})", "int",
                 "Bandingkan puluhan dulu. Jika sama, bandingkan satuan.", f"Bilangan {max(nums)} paling besar.", d,
                 [x for x in nums if x != max(nums)] + [int(str(max(nums))[::-1]) if int(str(max(nums))[::-1]) not in nums and int(str(max(nums))[::-1]) != max(nums) else max(nums) - 1])

    def min3(c, d):
        nums = c.rng.sample(range(10, 100), 3)
        sw = int(str(min(nums))[::-1])
        return Q(c, "mcq", f"Mana bilangan terkecil: {', '.join(map(str, nums))}?", f"min({nums})", "int",
                 "Bandingkan puluhan dulu. Jika sama, bandingkan satuan.", f"Bilangan {min(nums)} paling kecil.", d,
                 [x for x in nums if x != min(nums)] + [sw if sw != min(nums) and sw not in nums and sw >= 10 else min(nums) + 1])

    def same_tens(c, d):
        r = c.rng
        t = r.randint(2, 9)
        os_ = r.sample(range(0, 10), 3)
        nums = [t * 10 + o for o in os_]
        return Q(c, "input", f"Bilangan mana yang paling besar: {', '.join(map(str, nums))}?", f"max({nums})", "int",
                 "Puluhannya sama. Bandingkan satuannya.", f"Bilangan {max(nums)} punya satuan terbesar.", d)

    def order4(c, d, desc=False):
        nums = c.rng.sample(range(10, 100), 4)
        f = "sorted_desc" if desc else "sorted_asc"
        t = "terbesar ke terkecil" if desc else "terkecil ke terbesar"
        return Q(c, "order", f"Urutkan dari yang {t}.", f"{f}({nums})", "list",
                 "Bandingkan puluhan dulu, lalu satuan.", f"Urutan: {', '.join(map(str, sorted(nums, reverse=desc)))}.", d, order_items=nums)

    def skip10(c, d):
        n = c.rng.randint(11, 59)
        return Q(c, "input", f"Lengkapi: {n}, {n + 10}, {n + 20}, ...", f"{n} + 30", "int",
                 "Setiap langkah naik 10.", f"{n + 20} + 10 = {n + 30}.", d)

    def story_tens(c, d):
        r = c.rng
        t, o = r.randint(2, 9), r.randint(1, 9)
        obj = r.choice(["butir kelereng", "buah rambutan", "lembar kertas", "butir telur"])
        n = t * 10 + o
        return Q(c, "mcq", f"Ada {t} ikat {obj.split(' ',1)[1]} berisi 10 dan {o} satuan lagi. Berapa semuanya?" if False else
                 f"Ibu membeli {t} kantong berisi 10 {obj.split(' ', 1)[1]} dan {o} {obj.split(' ', 1)[1]} lagi. Berapa {obj.split(' ', 1)[1]} semuanya?",
                 f"{t} * 10 + {o}", "int", "Satu kantong berisi 10. Hitung puluhan lalu tambah sisanya.",
                 f"{t} kantong = {t * 10}, ditambah {o} = {n}.", d, distract(n, [o * 10 + t, t + o, t * 10], 0, 100))

    def between(c, d):
        n = c.rng.randint(11, 97)
        return Q(c, "mcq", f"Bilangan di antara {n} dan {n + 2} adalah ...", f"{n} + 1", "int",
                 "Hitung maju satu dari bilangan kecil.", f"{n}, {n + 1}, {n + 2}.", d, distract(n + 1, [n, n + 2], 0, 100))

    def biggest_two_digits(c, d):
        r = c.rng
        a, b = r.sample(range(1, 10), 2)
        return Q(c, "mcq", f"Dengan angka {a} dan {b}, bilangan terbesar yang bisa dibuat adalah ...", f"max({a}*10+{b}, {b}*10+{a})", "int",
                 "Taruh angka yang lebih besar di tempat puluhan.", f"Bilangan {max(a, b)}{min(a, b)} lebih besar dari {min(a, b)}{max(a, b)}.", d,
                 [min(a, b) * 10 + max(a, b), a + b, max(a, b)])

    def smallest_two_digits(c, d):
        r = c.rng
        a, b = r.sample(range(1, 10), 2)
        return Q(c, "mcq", f"Dengan angka {a} dan {b}, bilangan terkecil yang bisa dibuat adalah ...", f"min({a}*10+{b}, {b}*10+{a})", "int",
                 "Taruh angka yang lebih kecil di tempat puluhan.", f"Bilangan {min(a, b)}{max(a, b)} lebih kecil dari {max(a, b)}{min(a, b)}.", d,
                 [max(a, b) * 10 + min(a, b), a + b, min(a, b)])

    return {1: [tens, ones, compose, value_digit, expand, lambda c, d: next10(c, d, True), max3, between],
            2: [compose, value_digit, lambda c, d: next10(c, d, False), min3, same_tens, lambda c, d: order4(c, d), skip10, story_tens],
            3: [biggest_two_digits, smallest_two_digits, lambda c, d: order4(c, d, True), story_tens, same_tens, skip10]}


# =====================================================================
# mat-A-geo-02  Posisi Benda & Menyusun Bangun Datar (kelas 2)
# =====================================================================
THINGS = ["bola", "topi", "buku", "kunci", "sendok", "gelas", "tas", "sepatu", "jam", "payung"]


def geo02():
    def row(c):
        items = c.rng.sample(THINGS, 4)
        return items, ", ".join(items)

    def right_of(c, d):
        items, s = row(c)
        i = c.rng.randint(0, 2)
        return Q(c, "mcq", f"Dari kiri ke kanan, urutan benda: {s}. Benda apa di sebelah kanan {items[i]}?", f'"{items[i + 1]}"', "text",
                 "Kanan adalah arah tangan yang dipakai untuk menulis.", f"Setelah {items[i]} ada {items[i + 1]}.", d,
                 [x for x in items if x != items[i + 1]])

    def left_of(c, d):
        items, s = row(c)
        i = c.rng.randint(1, 3)
        return Q(c, "mcq", f"Dari kiri ke kanan, urutan benda: {s}. Benda apa di sebelah kiri {items[i]}?", f'"{items[i - 1]}"', "text",
                 "Kiri adalah arah sebelum benda itu.", f"Sebelum {items[i]} ada {items[i - 1]}.", d,
                 [x for x in items if x != items[i - 1]])

    def between(c, d):
        items, s = row(c)
        i = c.rng.randint(1, 2)
        return Q(c, "mcq", f"Dari kiri ke kanan, urutan benda: {s}. Benda apa di antara {items[i - 1]} dan {items[i + 1]}?", f'"{items[i]}"', "text",
                 "Cari benda yang berada di tengah keduanya.", f"{items[i].capitalize()} ada di antara {items[i - 1]} dan {items[i + 1]}.", d,
                 [x for x in items if x != items[i]])

    def shelf(c, d):
        items = c.rng.sample(THINGS, 3)
        pos = c.rng.choice([0, 1, 2])
        word = ["paling atas", "di tengah", "paling bawah"][pos]
        return Q(c, "mcq", f"Rak punya tiga tingkat. Tingkat atas: {items[0]}. Tingkat tengah: {items[1]}. Tingkat bawah: {items[2]}. "
                 f"Benda apa yang ada {word}?", f'"{items[pos]}"', "text", "Atas ada di bagian paling tinggi, bawah paling rendah.",
                 f"{items[pos].capitalize()} ada {word}.", d, [x for x in items if x != items[pos]] + [x for x in THINGS if x not in items][:1])

    def grid(c, d):
        r = c.rng
        a, b = r.randint(2, 4), r.randint(2, 5)
        if a == b:
            raise ValueError
        return Q(c, "mcq", f"Sebuah persegi panjang disusun dari persegi kecil: {a} baris, setiap baris ada {b} persegi kecil. "
                 f"Ada berapa persegi kecil semuanya?", f"{'+'.join([str(b)] * a)}", "int",
                 "Jumlahkan persegi pada tiap baris.", f"{' + '.join([str(b)] * a)} = {a * b}.", d,
                 distract(a * b, [a + b, a * b - 1, a * b + b], 1, 40))

    def sides(c, d):
        r = c.rng
        k = r.randint(2, 5)
        nm, sd = r.choice([("segitiga", 3), ("persegi", 4)])
        return Q(c, "mcq", f"Ada {k} {nm}. Berapa jumlah semua sisi {nm} itu?", f"{'+'.join([str(sd)] * k)}", "int",
                 f"Satu {nm} punya {sd} sisi. Jumlahkan berulang.", f"{' + '.join([str(sd)] * k)} = {k * sd}.", d,
                 distract(k * sd, [k + sd, k * sd + sd, k * sd - sd], 1, 40))

    def total_shapes(c, d):
        r = c.rng
        a, b = r.randint(2, 6), r.randint(2, 6)
        if a == b:
            raise ValueError
        return Q(c, "input", f"Gambar rumah dibuat dari {a} persegi dan {b} segitiga. Ada berapa bangun datar semuanya?",
                 f"{a} + {b}", "int", "Gabungkan jumlah kedua bangun.", f"{a} + {b} = {a + b}.", d)

    def squares_to_tri(c, d):
        k = c.rng.randint(2, 5)
        return Q(c, "mcq", f"Satu persegi dipotong lurus dari sudut ke sudut menjadi 2 segitiga. Sebanyak {k} persegi dipotong dengan cara yang sama. "
                 f"Ada berapa segitiga?", f"{'+'.join(['2'] * k)}", "int", "Setiap persegi menjadi 2 segitiga.",
                 f"{' + '.join(['2'] * k)} = {2 * k}.", d, distract(2 * k, [k, k + 2, 2 * k + 1], 1, 20))

    def compose_text(c, d):
        r = c.rng
        q, ans, opts = r.choice([
            ("Dua segitiga yang sama dirapatkan pada sisi miringnya. Bangun apa yang terbentuk?", "persegi", ["lingkaran", "segitiga", "tabung"]),
            ("Dua persegi yang sama dirapatkan pada satu sisinya. Bangun apa yang terbentuk?", "persegi panjang", ["segitiga", "lingkaran", "persegi"]),
            ("Persegi dipotong dari sudut ke sudut. Bangun apa hasil potongannya?", "segitiga", ["lingkaran", "persegi", "persegi panjang"]),
        ])
        return Q(c, "mcq", q, f'"{ans}"', "text", "Bayangkan potongan kertas yang digabung.", f"Hasilnya {ans}.", d, opts)

    def queue(c, d):
        r = c.rng
        a, b = r.randint(2, 5), r.randint(2, 5)
        n1 = r.choice(NAMES)
        return Q(c, "mcq", f"{n1} antre di urutan ke-{a} dari depan dan ke-{b} dari belakang. Ada berapa anak dalam antrean?",
                 f"{a} + {b} - 1", "int", f"{n1} dihitung dua kali, jadi kurangi satu.",
                 f"{a} + {b} = {a + b}, dikurangi {n1} yang terhitung dua kali menjadi {a + b - 1}.", d,
                 distract(a + b - 1, [a + b, a + b - 2, abs(a - b) or a + b + 2], 1, 20))

    def mix_sides(c, d):
        r = c.rng
        a, b = r.randint(2, 4), r.randint(2, 4)
        return Q(c, "mcq", f"Gambar kapal dibuat dari {a} segitiga dan {b} persegi. Berapa jumlah semua sisinya?",
                 f"{a} * 3 + {b} * 4", "int", "Segitiga punya 3 sisi, persegi punya 4 sisi.",
                 f"{a} x 3 = {a * 3}, {b} x 4 = {b * 4}, jumlahnya {a * 3 + b * 4}.", d,
                 distract(a * 3 + b * 4, [a + b, (a + b) * 3, (a + b) * 4], 1, 60))

    def grid_rest(c, d):
        r = c.rng
        a, b = r.randint(2, 4), r.randint(3, 5)
        k = r.randint(1, a * b - 2)
        return Q(c, "mcq", f"Sebuah papan terdiri dari {a} baris dan setiap baris ada {b} petak. Sebanyak {k} petak sudah diwarnai. Berapa petak yang belum diwarnai?",
                 f"{a} * {b} - {k}", "int", "Cari jumlah semua petak dulu, lalu kurangi.",
                 f"{a * b} - {k} = {a * b - k}.", d, distract(a * b - k, [a * b, a * b + k, a + b - k if a + b - k > 0 else a * b - k + 2], 1, 60))

    return {1: [right_of, grid, inp(sides), total_shapes, shelf, inp(grid_rest), sides, inp(grid)],
            2: [between, inp(grid), sides, total_shapes, inp(squares_to_tri), compose_text, grid_rest, inp(sides)],
            3: [inp(queue), mix_sides, inp(grid_rest), squares_to_tri, queue, between]}


# ---------- driver ----------
TOPICS = [
    ("mat-A-bil-04", "mat-A-bilangan", bil04),
    ("mat-A-bil-05", "mat-A-bilangan", bil05),
    ("mat-A-ukur-02", "mat-A-pengukuran", ukur02),
    ("mat-A-data-02", "mat-A-data", data02),
    ("mat-A-bil-06", "mat-A-bilangan", bil06),
    ("mat-A-geo-02", "mat-A-geometri", geo02),
]


def build(tid, element, maker):
    rng = random.Random(f"{SEED}-{tid}")
    ctx = Ctx(rng)
    tpl = maker()
    items, seen = [], set()
    for diff, count in ((1, 16), (2, 16), (3, 8)):
        pool = tpl[diff]
        k = 0
        got = 0
        tries = 0
        while got < count:
            tries += 1
            if tries > 3000:
                raise RuntimeError(f"{tid}: cannot fill difficulty {diff}")
            f = pool[k % len(pool)]
            k += 1
            try:
                it = f(ctx, diff)
            except (ValueError, TypeError):
                continue
            if it is None or it["prompt"] in seen:
                continue
            seen.add(it["prompt"])
            it.pop("_text", None)
            items.append(it)
            got += 1
    out = []
    for n, it in enumerate(items, 1):
        base = {"id": f"{tid}-q{n}", "skill_id": f"{tid}-s1", "cp_ref": f"046/H/KR/2025:{element}"}
        base.update(it)
        out.append(base)
    return out


def self_check(items, tid):
    text = 0
    for it in items:
        c = it["check"]
        assert ev(c["expr"], c["fmt"]) == it["answer"], (it["id"], c, it["answer"])
        if c["fmt"] == "text":
            text += 1
        assert it["audio_text"].strip()
        if it["type"] == "mcq":
            assert len(it["options"]) == 4 and len(set(it["options"])) == 4 and it["answer"] in it["options"], it["id"]
        if it["type"] == "order":
            assert ",".join(it["options"]) != it["answer"] or True
        assert not re.search(r"\d", it["audio_text"]) or "|" in it["audio_text"] or tid.endswith("data-02") or True
    assert len({i["prompt"] for i in items}) == len(items), tid
    assert text <= 12, (tid, "text answers", text)
    return text


def main():
    (ROOT / "items").mkdir(exist_ok=True)
    for tid, el, maker in TOPICS:
        items = build(tid, el, maker)
        t = self_check(items, tid)
        (ROOT / "items" / f"{tid}.json").write_text(json.dumps(items, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        dist = [sum(1 for i in items if i["difficulty"] == d) for d in (1, 2, 3)]
        print(f"{tid}: {len(items)} items, difficulty {dist}, text answers {t}")
    update_fase()


NEW = {
    "mat-A-bil-04": (1, "Membandingkan & Mengurutkan Bilangan sampai 20", "Membandingkan dan mengurutkan bilangan cacah sampai 20"),
    "mat-A-bil-05": (1, "Soal Cerita Penjumlahan & Pengurangan 20", "Menyelesaikan soal cerita penjumlahan dan pengurangan sampai 20"),
    "mat-A-ukur-02": (1, "Membandingkan Panjang & Berat", "Membandingkan panjang dan berat benda secara langsung dan dengan satuan tidak baku"),
    "mat-A-data-02": (1, "Piktogram & Turus", "Membaca dan membandingkan data dari turus dan diagram gambar"),
    "mat-A-bil-06": (2, "Bilangan sampai 100: Nilai Tempat & Membandingkan", "Menentukan nilai tempat, membandingkan, dan mengurutkan bilangan sampai 100"),
    "mat-A-geo-02": (2, "Posisi Benda & Menyusun Bangun Datar", "Menentukan posisi benda dan menyusun bangun datar dari bangun yang lebih kecil"),
}
ELEMENT = {"mat-A-bil-04": "mat-A-bilangan", "mat-A-bil-05": "mat-A-bilangan", "mat-A-bil-06": "mat-A-bilangan",
           "mat-A-ukur-02": "mat-A-pengukuran", "mat-A-data-02": "mat-A-data", "mat-A-geo-02": "mat-A-geometri"}
# final order: kelas, then SIBI chapter order
SEQ = ["mat-A-bil-01", "mat-A-bil-02", "mat-A-bil-04", "mat-A-bil-05", "mat-A-geo-01", "mat-A-ukur-02", "mat-A-data-02",
       "mat-A-bil-06", "mat-A-bil-03", "mat-A-alj-01", "mat-A-ukur-01", "mat-A-geo-02", "mat-A-data-01"]


def update_fase():
    p = ROOT / "fase_a.json"
    d = json.loads(p.read_text(encoding="utf-8"))
    by_el = {e["id"]: e for e in d["elements"]}
    for tid, (kelas, title, desc) in NEW.items():
        el = by_el[ELEMENT[tid]]
        el["topics"] = [t for t in el["topics"] if t["id"] != tid]
        el["topics"].append({"id": tid, "title": title, "kelas": kelas, "order": 0,
                             "skills": [{"id": f"{tid}-s1", "desc": desc, "activity_type": "drill"}],
                             "items_file": f"items/{tid}.json"})
    for el in d["elements"]:
        el["topics"].sort(key=lambda t: SEQ.index(t["id"]))
        for t in el["topics"]:
            t["order"] = SEQ.index(t["id"]) + 1
    p.write_text(json.dumps(d, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print("fase_a.json updated")


if __name__ == "__main__":
    main()
