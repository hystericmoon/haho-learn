#!/usr/bin/env python3
"""Generator for Matematika Fase B growth topics (seeded, deterministic).

Writes app/src/main/assets/content/matematika/items/mat-B-<new topics>.json
and adds the topics to fase_b.json (existing topics are never touched).
Every item carries a `check` field; each expr is evaluated here with the
same restricted namespace the verifier uses and must equal the answer.
"""
import json
import random
import sys
from decimal import Decimal
from fractions import Fraction
from math import gcd
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "app/src/main/assets/content/matematika"
sys.path.insert(0, str(Path(__file__).resolve().parent))
from speech import say  # noqa: E402

CP = "046/H/KR/2025"
SEED = 20261210

# ---------- check namespace (mirrors brief) ----------
def fpb(a, b): return gcd(a, b)
def kpk(a, b): return a * b // gcd(a, b)
def sorted_asc(x): return sorted(x)
def sorted_desc(x): return sorted(x, reverse=True)
def round_to(x, n):
    return int((Fraction(x) / n + Fraction(1, 2)) // 1) * n
NS = dict(F=Fraction, D=Decimal, fpb=fpb, kpk=kpk, sorted_asc=sorted_asc,
          sorted_desc=sorted_desc, round_to=round_to, max=max, min=min, sum=sum, len=len)

def ev(expr):
    return eval(expr, {"__builtins__": {}}, dict(NS))

def fi(n):
    return f"{n:,}".replace(",", ".")

def ffrac(x):
    x = Fraction(x)
    if x.denominator == 1:
        return str(x.numerator)
    if x.numerator > x.denominator:
        w, rem = divmod(x.numerator, x.denominator)
        return f"{w} {rem}/{x.denominator}"
    return f"{x.numerator}/{x.denominator}"

def fdec(x):
    s = format(Decimal(x), "f")
    if "." in s:
        s = s.rstrip("0").rstrip(".")
    return s.replace(".", ",")

def fmt_val(v, fmt):
    if fmt == "int": return fi(int(v))
    if fmt == "frac": return ffrac(v)
    if fmt == "dec": return fdec(v)
    if fmt == "rp": return "Rp" + fi(int(v))
    if fmt.startswith("unit:"): return fi(int(v)) + " " + fmt[5:]
    if fmt == "text": return str(v)
    if fmt == "list":
        return ",".join(fmt_el(e) for e in v)
    raise ValueError(fmt)

def fmt_el(e):
    if isinstance(e, Fraction): return ffrac(e)
    if isinstance(e, Decimal): return fdec(e)
    return str(int(e))

NAMES = ["Budi", "Sari", "Wayan", "Siti", "Yohanes", "Maria", "Andi", "Dewi", "Rina", "Joko",
         "Putu", "Nia", "Ahmad", "Lani", "Markus", "Fatma", "Ucok", "Made", "Rahmat", "Aisyah",
         "Dian", "Tika", "Bayu", "Intan", "Kadek", "Salma", "Ongen", "Yuli"]

# ---------- builder ----------
class Topic:
    def __init__(self, tid, element, rng):
        self.tid, self.element, self.r = tid, element, rng
        self.items, self.seen = [], set()
        self.same_den = False
        self.input_pct = 0.4

    def finish(self, spec, diff):
        r = self.r
        kind = spec["kind"]
        fmt = spec.get("fmt", "int")
        expr = spec["expr"]
        val = ev(expr)
        assert val == spec["val"], (self.tid, spec["p"], val, spec["val"])
        it = {"id": f"{self.tid}-q{len(self.items)+1}", "skill_id": f"{self.tid}-s1",
              "cp_ref": f"{CP}:{self.element}"}
        if kind == "order":
            els = list(spec["els"])
            asc = spec["val"]
            opts = els[:]
            for _ in range(20):
                r.shuffle(opts)
                if opts != list(asc) and opts != list(reversed(asc)):
                    break
            it["type"] = "order"
            it["options"] = [fmt_el(e) for e in opts]
            ans = fmt_val(val, "list")
            fmt = "list"
        else:
            ans = fmt_val(val, fmt)
            typ = "mcq"
            capable = fmt in ("int", "dec", "frac") or fmt.startswith("unit:")
            if capable and r.random() < self.input_pct:
                typ = "input"
                if fmt.startswith("unit:"):
                    u = fmt[5:]
                    fmt = "int"
                    ans = fmt_val(val, fmt)
                    spec["p"] += f" Tulis angkanya saja (satuan: {u})."
                    spec["audio"] = spec["p"]
            it["type"] = typ
            if typ == "mcq":
                ds = []
                for d in spec["dis"]:
                    if isinstance(val, Fraction) and val < 1 and (d >= 1 or (self.same_den and Fraction(d).denominator != val.denominator)):
                        continue
                    s = fmt_val(d, fmt)
                    if s != ans and s not in ds:
                        ds.append(s)
                if len(ds) < 3:
                    if isinstance(val, Fraction):
                        den = val.denominator
                        cands = [Fraction(k, den) for k in range(1, den)] + [Fraction(k, den + 1) for k in range(1, den + 1)]
                        same = [c for c in cands if c.denominator == den]; oth = [c for c in cands if c.denominator != den and c < 1]
                        r.shuffle(same); r.shuffle(oth)
                        cands = same + oth
                    elif isinstance(val, Decimal):
                        cands = [val + Decimal(x) for x in ("0.1", "-0.1", "0.01", "-0.01", "1", "0.2")]
                        cands = [c for c in cands if c > 0]
                    else:
                        cands = [max(val + k, 0) for k in (1, -1, 10, -10, 100, -100)]
                    for c in cands:
                        if len(ds) >= 3: break
                        s = fmt_val(c, fmt)
                        if s != ans and s not in ds: ds.append(s)
                assert len(ds) >= 3, (self.tid, spec["p"], ds)
                opts = [ans] + ds[:3]
                r.shuffle(opts)
                it["options"] = opts
            else:
                it["options"] = []
        it.update({"prompt": spec["p"], "audio_text": say(spec.get("audio") or spec["p"]),
                   "answer": ans, "hint": spec["hint"], "explanation": spec["ex"],
                   "difficulty": diff})
        if "visual" in spec: it["visual"] = spec["visual"]
        it["check"] = {"expr": expr, "fmt": fmt}
        return it

    def run(self, templates):
        diffs = [1] * 16 + [2] * 16 + [3] * 8
        r = self.r
        r.shuffle(diffs)
        diffs.sort(key=lambda x: 0)  # keep shuffled order
        i = 0
        while len(self.items) < 40:
            d = diffs[len(self.items)]
            for _ in range(300):
                t = templates[i % len(templates)]
                i += 1
                spec = t(r, d)
                if spec is None or spec["p"] in self.seen:
                    continue
                self.seen.add(spec["p"])
                self.items.append(self.finish(spec, d))
                break
            else:
                raise RuntimeError(f"no unique item for {self.tid} d={d}")
        return self.items

def L(vals):  # python list -> expr literal
    return "[" + ", ".join(str(v) for v in vals) + "]"

def FE(f):  # Fraction -> expr
    return f"F({f.numerator},{f.denominator})"

def DE(d):
    return f'D("{d}")'

# =====================================================================
# kelas 3: mat-B-bil-05 Bilangan sampai 10.000
# =====================================================================
def b05_compose(r, d):
    A = r.randint(1, 9); B = r.randint(0, 9); C = r.randint(0, 9); Dd = r.randint(0, 9)
    if d == 1: B = r.randint(1, 9); C = r.randint(1, 9); Dd = r.randint(1, 9)
    if d == 3: B = 0 if r.random() < .5 else B; C = 0 if B else C
    v = 1000*A + 100*B + 10*C + Dd
    dis = [1000*A+100*B+10*Dd+C, 1000*B+100*A+10*C+Dd, int(f"{A}{B}{C}{Dd}"[:3]) if (A*100+B*10+C) else 1, v*10 if v < 1000 else A*100+B*10+C*10+Dd]
    dis[2] = A*100 + B*10 + C + Dd
    return dict(kind="num", fmt="int", type="input", val=v,
        p=f"Bilangan yang terdiri dari {A} ribuan, {B} ratusan, {C} puluhan, dan {Dd} satuan adalah ...",
        expr=f"{A}*1000 + {B}*100 + {C}*10 + {Dd}", dis=dis,
        hint="Tulis angka ribuan, ratusan, puluhan, lalu satuan dari kiri ke kanan.",
        ex=f"{A}.000 + {B*100} + {C*10} + {Dd} = {fi(v)}.")

def b05_place(r, d):
    n = r.randint(1000, 9999)
    k = r.randint(0, 3)
    digit = (n // 10**k) % 10
    if digit == 0: return None
    v = digit * 10**k
    names = ["satuan", "puluhan", "ratusan", "ribuan"]
    dis = [digit, digit * 10**((k+1) % 4), digit * 10**((k+3) % 4), digit * 10**((k+2) % 4), digit*10**k*10]
    return dict(kind="num", fmt="int", val=v,
        p=f"Pada bilangan {fi(n)}, angka {digit} berada di tempat {names[k]}. Berapa nilai angka {digit} itu?",
        expr=f"({n} // 10**{k}) % 10 * 10**{k}", dis=dis,
        hint="Nilai angka = angka itu dikali nilai tempatnya.",
        ex=f"Angka {digit} di tempat {names[k]}, nilainya {digit} x {fi(10**k)} = {fi(v)}.")

def b05_max(r, d):
    base = r.randint(1000, 9000)
    if d == 1: nums = r.sample(range(1000, 9999, 37), 4)
    else:
        nums = [base, base + r.randint(1, 9)*r.choice([1, 10, 100]), int(str(base)[:2] + str(base)[3] + str(base)[2]) , base - r.randint(1, 9)*10]
        nums = list(dict.fromkeys(nums))
        if len(nums) < 4: return None
    big = r.random() < .5
    ctx = r.choice(["Banyak pengunjung pasar pada empat hari adalah", "Hasil panen padi empat petak sawah (kg) adalah", "Jumlah buku empat perpustakaan adalah"])
    s = ", ".join(fi(x) for x in nums)
    f = "max" if big else "min"
    return dict(kind="num", fmt="int", val=(max(nums) if big else min(nums)),
        p=f"{ctx} {s}. Manakah bilangan yang paling {'besar' if big else 'kecil'}?",
        expr=f"{f}({L(nums)})", dis=[x for x in nums],
        hint="Bandingkan ribuan dulu, lalu ratusan, puluhan, dan satuan.",
        ex=f"Setelah dibandingkan dari ribuan, bilangan terbesar {fi(max(nums))} dan terkecil {fi(min(nums))}.")

def b05_order(r, d):
    nums = r.sample(range(1000, 9999, 13), 4)
    if d >= 2:
        b = r.randint(10, 80) * 100
        nums = list(dict.fromkeys([b, b + r.randint(1, 9), b + r.randint(10, 90), b - r.randint(1, 90)]))
        if len(nums) < 4: return None
    asc = r.random() < .5
    f = "sorted_asc" if asc else "sorted_desc"
    return dict(kind="order", fmt="list", els=nums, val=sorted(nums, reverse=not asc),
        p=f"Urutkan bilangan berikut dari yang {'TERKECIL ke TERBESAR' if asc else 'TERBESAR ke TERKECIL'}!",
        expr=f"{f}({L(nums)})",
        hint="Lihat angka ribuan dulu. Jika sama, lihat ratusan.",
        ex="Urutannya: " + ", ".join(fi(x) for x in sorted(nums, reverse=not asc)) + ".")

def b05_round(r, d):
    n = r.randint(1000, 9999)
    unit = r.choice([10, 100, 1000]) if d >= 2 else 100
    if n % unit == 0: return None
    v = round_to(n, unit)
    lo = n // unit * unit
    hi = lo + unit
    word = {10: "puluhan", 100: "ratusan", 1000: "ribuan"}[unit]
    other = round_to(n, 100 if unit != 100 else 1000)
    dis = [lo, hi, other, n // 10 * 10]
    return dict(kind="num", fmt="int", val=v,
        p=f"Bulatkan {fi(n)} ke {word} terdekat. Hasilnya ...",
        expr=f"round_to({n}, {unit})", dis=dis,
        hint=f"Lihat angka di sebelah kanan tempat {word}. Jika 5 atau lebih, naik.",
        ex=f"Bilangan {fi(n)} berada di antara {fi(lo)} dan {fi(hi)}. Yang terdekat adalah {fi(v)}.")

def b05_story_round(r, d):
    n = r.randint(1000, 9999)
    unit = r.choice([100, 1000])
    if n % unit == 0: return None
    v = round_to(n, unit)
    lo = n // unit * unit
    ctx = r.choice([
        (f"Koperasi sekolah menjual {fi(n)} buku tulis dalam setahun. Dibulatkan ke {'ratusan' if unit==100 else 'ribuan'} terdekat, banyaknya kira-kira ...", False),
        (f"Pak Made memanen {fi(n)} butir kelapa. Jika dibulatkan ke {'ratusan' if unit==100 else 'ribuan'} terdekat, hasil panennya kira-kira ...", False)])
    return dict(kind="num", fmt="int", val=v, p=ctx[0],
        expr=f"round_to({n}, {unit})", dis=[lo, lo + unit, n // 10 * 10, round_to(n, 10)],
        hint="Bulatkan: angka kanan 5 atau lebih, naik. Kurang dari 5, turun.",
        ex=f"Bilangan {fi(n)} dibulatkan menjadi {fi(v)}.")

def b05_plus(r, d):
    n = r.randint(1100, 8900)
    k = r.choice([10, 100, 1000])
    up = r.random() < .5
    v = n + k if up else n - k
    w = {10: "10", 100: "100", 1000: "1.000"}[k]
    return dict(kind="num", fmt="int", val=v,
        p=f"Bilangan yang {w} {'lebih besar' if up else 'lebih kecil'} dari {fi(n)} adalah ...",
        expr=f"{n} {'+' if up else '-'} {k}",
        dis=[n + (k*10 if up else -k*10), n + (k//10 if up else -(k//10)), n + (-k if up else k)],
        hint="Hanya satu angka yang berubah, yaitu angka di tempat yang sesuai.",
        ex=f"{fi(n)} {'+' if up else '-'} {w} = {fi(v)}.")

def b05_before(r, d):
    n = r.choice([1000, 2000, 3000, 4000, 5000, 6000, 7000, 8000, 9000, 1100, 2500 , 4010, 6100, 7001])
    n = n + r.choice([0, 0, 100, 10]) if n % 1000 == 0 else n
    before = r.random() < .5
    v = n - 1 if before else n + 1
    s = str(n - 1)
    dis = [n + 1 if before else n - 1, int(s[:-1] + "0") if False else (n - 10 if before else n + 10), n - 100 if before else n + 100,
           int(str(n)[0] + "999") if before else n + 1000]
    return dict(kind="num", fmt="int", val=v,
        p=f"Bilangan tepat {'sebelum' if before else 'sesudah'} {fi(n)} adalah ...",
        expr=f"{n} {'-' if before else '+'} 1", dis=dis,
        hint="Hitung mundur 1 jika sebelum, maju 1 jika sesudah. Perhatikan angka nol.",
        ex=f"{fi(n)} {'-' if before else '+'} 1 = {fi(v)}.")

def b05_skip(r, d):
    step = r.choice([100, 250, 500, 1000])
    start = r.randint(10, 60) * 100
    seq = [start + step*i for i in range(4)]
    v = start + step * 4
    return dict(kind="num", fmt="int", val=v,
        p=f"Lengkapi pola bilangan: {', '.join(fi(x) for x in seq)}, ...",
        expr=f"{start} + {step}*4", dis=[v - step, v + step, v + step//2 if step > 100 else v + 10, seq[-1] + step*10],
        hint=f"Cari selisih tiap dua bilangan berurutan. Selisihnya {fi(step)}.",
        ex=f"Pola bertambah {fi(step)}. Setelah {fi(seq[-1])} adalah {fi(v)}.")

B05 = [b05_compose, b05_place, b05_max, b05_order, b05_round, b05_story_round, b05_plus, b05_before, b05_skip]

# =====================================================================
# kelas 3: mat-B-bil-06 Mengenal pecahan (penyebut sama)
# =====================================================================
def proper(r, den):
    n = r.randint(1, den - 1)
    return Fraction(n, den)

def b06_bar(r, d):
    den = r.choice([2, 3, 4, 5, 6, 8, 10])
    n = r.randint(1, den - 1)
    f = Fraction(n, den)
    if f.denominator != den: return None
    return dict(kind="num", fmt="frac", val=f, type="mcq",
        p="Lihat gambar pita. Pecahan yang menyatakan bagian berwarna adalah ...",
        audio="Lihat gambar pita. Pecahan yang menyatakan bagian berwarna adalah ...",
        expr=FE(f), dis=[Fraction(den - n, den) if den - n != n else Fraction(1, den), Fraction(n, den + 1) if gcd(n, den+1) == 1 else Fraction(1, den+1), Fraction(den, n) if n else 1, Fraction(1, den)] ,
        visual={"kind": "fraction_bar", "numerator": n, "denominator": den},
        hint="Penyebut = jumlah semua bagian. Pembilang = bagian yang berwarna.",
        ex=f"Pita dibagi {den} sama besar, {n} bagian berwarna, jadi {n}/{den}.")

def b06_story(r, d):
    den = r.choice([4, 5, 6, 8, 10])
    n = r.randint(1, den - 1)
    f = Fraction(n, den)
    if f.denominator != den: return None
    nm = r.choice(NAMES)
    ctx = r.choice([("roti", "potong", "memakan"), ("kue lapis", "potong", "memakan"), ("semangka", "bagian", "membawa pulang"), ("sawah", "petak", "menanami padi pada")])
    obj, unit, verb = ctx
    if obj == "sawah":
        p = f"Sawah Pak {nm} dibagi menjadi {den} petak sama besar. Sebanyak {n} petak ditanami padi. Pecahan petak yang ditanami padi adalah ..."
    else:
        p = f"{obj.capitalize()} dipotong menjadi {den} {unit} sama besar. {nm} {verb} {n} {unit}. Pecahan {obj} yang diambil {nm} adalah ..."
    return dict(kind="num", fmt="frac", val=f, p=p, expr=FE(f),
        dis=[Fraction(den - n, den) if den - n != n else Fraction(1, den), Fraction(den, n) if n else 1, Fraction(n, den+1) if gcd(n, den+1) == 1 else Fraction(1, den+2)],
        hint="Pembilang: bagian yang diambil. Penyebut: semua bagian.",
        ex=f"{n} dari {den} bagian ditulis {n}/{den}.")

def b06_compare(r, d):
    den = r.choice([5, 6, 7, 8, 9, 10, 12])
    a, b = r.sample(range(1, den), 2)
    fa, fb = Fraction(a, den), Fraction(b, den)
    big = r.random() < .5
    f = max(fa, fb) if big else min(fa, fb)
    if f.denominator != den: return None
    return dict(kind="num", fmt="frac", val=f,
        p=f"Manakah pecahan yang lebih {'besar' if big else 'kecil'}: {a}/{den} atau {b}/{den}?",
        expr=f"{'max' if big else 'min'}({FE(fa)}, {FE(fb)})",
        dis=[min(fa, fb) if big else max(fa, fb), Fraction(1, den), Fraction(den - 1, den) if den - 1 not in (a, b) else Fraction(1, den + 1)],
        hint="Jika penyebut sama, bandingkan pembilangnya.",
        ex=f"Penyebut sama, jadi pembilang yang menentukan. Bandingkan {a} dan {b}: yang lebih {'besar' if big else 'kecil'} adalah {f.numerator}.")

def b06_rest(r, d):
    den = r.choice([4, 5, 6, 8, 10])
    n = r.randint(1, den - 1)
    f = Fraction(den - n, den)
    if f.denominator != den: return None
    nm = r.choice(NAMES)
    obj = r.choice(["kue", "pita", "tanah kebun", "air dalam ember"])
    return dict(kind="num", fmt="frac", val=f,
        p=f"{nm} memiliki {obj} yang dibagi {den} bagian sama besar. Sebanyak {n} bagian sudah dipakai. Pecahan yang masih tersisa adalah ...",
        expr=f"F({den},{den}) - {FE(Fraction(n, den))}".replace("F(%d,%d) - " % (den, den), "1 - ") if False else f"1 - F({n},{den})",
        dis=[Fraction(n, den), Fraction(den - n, den + 1) if gcd(den-n, den+1) == 1 else Fraction(1, den), Fraction(den, n)],
        hint="Satu utuh sama dengan semua bagian. Kurangi bagian yang dipakai.",
        ex=f"{den}/{den} - {n}/{den} = {den-n}/{den}.")

def b06_order(r, d):
    den = r.choice([6, 7, 8, 9, 10, 12])
    ns = r.sample(range(1, den), 4)
    fs = [Fraction(n, den) for n in ns]
    if any(f.denominator != den for f in fs): return None
    asc = r.random() < .5
    f = "sorted_asc" if asc else "sorted_desc"
    return dict(kind="order", els=fs, val=sorted(fs, reverse=not asc),
        p=f"Urutkan pecahan berikut dari yang {'TERKECIL ke TERBESAR' if asc else 'TERBESAR ke TERKECIL'}!",
        expr=f"{f}({L([FE(x) for x in fs])})",
        hint="Penyebutnya sama. Urutkan berdasarkan pembilang.",
        ex="Urutannya: " + ", ".join(ffrac(x) for x in sorted(fs, reverse=not asc)) + ".")

def b06_of_number(r, d):
    den = r.choice([2, 3, 4, 5])
    k = r.randint(1, 4)
    n_, = [1]
    num = r.randint(1, den - 1)
    whole = den * k * r.randint(1, 3)
    v = whole // den * num
    obj = r.choice([("butir telur", "Ibu membeli"), ("buah mangga", "Pak Joko memetik"), ("ikat sayur", "Bu Tika menjual"), ("kelereng", "Dani memiliki")])
    return dict(kind="num", fmt="int", val=v, type="input",
        p=f"{obj[1]} {whole} {obj[0]}. Sebanyak {num}/{den} bagian di antaranya diberikan kepada tetangga. Berapa banyak yang diberikan?",
        expr=f"{whole} // {den} * {num}", dis=[whole // den, whole - v, whole * num // 1 if whole*num < 1000 else whole + num, v + num],
        hint=f"Bagi {whole} dengan {den}, lalu kalikan dengan {num}.",
        ex=f"{whole} : {den} = {whole//den}. {whole//den} x {num} = {v}.")

def b06_bar2(r, d):
    den = r.choice([3, 4, 5, 6, 8])
    a, b = r.sample(range(1, den), 2)
    fa, fb = Fraction(a, den), Fraction(b, den)
    if fa.denominator != den or fb.denominator != den: return None
    big = r.random() < .5
    f = max(fa, fb) if big else min(fa, fb)
    return dict(kind="num", fmt="frac", val=f,
        p=f"Lihat dua pita di gambar ({a}/{den} dan {b}/{den}). Pecahan yang lebih {'besar' if big else 'kecil'} adalah ...",
        expr=f"{'max' if big else 'min'}({FE(fa)}, {FE(fb)})",
        dis=[min(fa, fb) if big else max(fa, fb), Fraction(1, den), Fraction(den - 1, den) if den - 1 not in (a, b) else Fraction(1, den + 1)],
        visual={"kind": "fraction_bar", "numerator": a, "denominator": den, "second_numerator": b, "second_denominator": den},
        hint="Bagian berwarna yang lebih panjang menunjukkan pecahan yang lebih besar.",
        ex=f"Pembilang {a} dan {b} dengan penyebut sama. Yang {'terbesar' if big else 'terkecil'} {f.numerator}/{den}.")

B06 = [b06_bar, b06_story, b06_compare, b06_rest, b06_order, b06_of_number, b06_bar2]

# =====================================================================
# kelas 3: mat-B-ukur-02 Satuan baku berat & panjang
# =====================================================================
def u02_kg_to_g(r, d):
    kg = r.randint(1, 9); g = r.choice([0, 250, 500, 750]) if d >= 2 else 0
    v = kg * 1000 + g
    txt = f"{kg} kg" + (f" {g} g" if g else "")
    return dict(kind="num", fmt="unit:g", val=v,
        p=f"Berat sekarung gula {txt}. Berapa gram beratnya?",
        expr=f"{kg}*1000 + {g}", dis=[kg*100 + g, kg*10 + g, kg*1000 + g*10 if g else kg*10000, kg + g],
        hint="1 kg = 1.000 g. Kalikan kilogram dengan 1.000.",
        ex=f"{kg} x 1.000 = {fi(kg*1000)}" + (f", ditambah {g} = {fi(v)}." if g else ".") + " Jadi " + fi(v) + " g.")

def u02_g_to_kg(r, d):
    kg = r.randint(1, 9)
    v = kg
    return dict(kind="num", fmt="unit:kg", val=v,
        p=f"Pak Ucok menimbang jagung {fi(kg*1000)} gram. Berapa kilogram jagung itu?",
        expr=f"{kg*1000} // 1000", dis=[kg * 10, kg * 100, kg + 1, max(kg - 1, 1) if kg > 1 else 10],
        hint="1.000 g = 1 kg. Bagi gram dengan 1.000.",
        ex=f"{fi(kg*1000)} : 1.000 = {kg} kg.")

def u02_m_to_cm(r, d):
    m = r.randint(2, 9); cm = r.choice([0, 25, 50, 75]) if d >= 2 else 0
    v = m * 100 + cm
    txt = f"{m} m" + (f" {cm} cm" if cm else "")
    obj = r.choice(["kain batik", "tali rafia", "pita", "kayu"])
    return dict(kind="num", fmt="unit:cm", val=v,
        p=f"Panjang {obj} adalah {txt}. Berapa sentimeter panjangnya?",
        expr=f"{m}*100 + {cm}", dis=[m*10 + cm, m*1000 + cm, m + cm, m*100 + cm*10 if cm else m*10],
        hint="1 m = 100 cm. Kalikan meter dengan 100, bukan 10.",
        ex=f"{m} x 100 = {m*100}" + (f", ditambah {cm} = {v}." if cm else ".") + f" Jadi {fi(v)} cm.")

def u02_cm_to_m(r, d):
    m = r.randint(2, 9)
    return dict(kind="num", fmt="unit:m", val=m,
        p=f"Tali panjangnya {fi(m*100)} cm. Berapa meter panjang tali itu?",
        expr=f"{m*100} // 100", dis=[m*10, m*1000, m + 1, m*100],
        hint="100 cm = 1 m. Bagi sentimeter dengan 100.",
        ex=f"{fi(m*100)} : 100 = {m} m.")

def u02_total_g(r, d):
    a = r.choice([1, 2, 3]); b = r.choice([250, 500, 750])
    c = r.choice([100, 200, 300, 400, 500, 600])
    nm = r.choice(NAMES)
    t1, t2 = r.choice([("beras", "gula"), ("jagung", "tepung"), ("cabai", "bawang")])
    v = a * 1000 + b + c
    return dict(kind="num", fmt="unit:g", val=v,
        p=f"Di pasar, {nm} membeli {t1} {a} kg {b} g dan {t2} {c} g. Berapa gram berat seluruh belanjaan?",
        expr=f"{a}*1000 + {b} + {c}", dis=[a*100 + b + c, a + b + c, a*1000 + b*10 + c if False else a*1000 + b - c, (a*1000 + b) * 10 + c if False else a*1000 + b + c + 1000],
        hint="Ubah kg ke g dulu, lalu jumlahkan.",
        ex=f"{a} kg = {fi(a*1000)} g. {fi(a*1000)} + {b} + {c} = {fi(v)} g.")

def u02_diff_g(r, d):
    a = r.randint(2, 8); c = r.choice([100, 200, 300, 400, 500])
    nm = r.choice(NAMES)
    v = a * 1000 - c
    return dict(kind="num", fmt="unit:g", val=v,
        p=f"Sekarung kentang beratnya {a} kg. {nm} mengambil {c} g untuk dimasak. Berapa gram kentang yang tersisa?",
        expr=f"{a}*1000 - {c}", dis=[a*100 - c, a*1000 + c, a*10000 - c, a - c if a > c else a*1000 - c*10],
        hint="Ubah kilogram ke gram dulu, lalu kurangkan.",
        ex=f"{a} kg = {fi(a*1000)} g. {fi(a*1000)} - {c} = {fi(v)} g.")

def u02_length_sum(r, d):
    a = r.randint(1, 5); b = r.choice([20, 40, 50, 60, 75])
    c = r.randint(30, 90)
    nm = r.choice(NAMES)
    v = a * 100 + b + c
    return dict(kind="num", fmt="unit:cm", val=v,
        p=f"{nm} menyambung dua pita. Pita pertama {a} m {b} cm dan pita kedua {c} cm. Berapa cm panjang sambungan pita?",
        expr=f"{a}*100 + {b} + {c}", dis=[a*10 + b + c, a*1000 + b + c, a + b + c, a*100 + b*10 + c],
        hint="Ubah meter ke sentimeter dulu: 1 m = 100 cm.",
        ex=f"{a} m = {a*100} cm. {a*100} + {b} + {c} = {v} cm.")

def u02_which_unit(r, d):
    items = [("panjang pensil", "cm", ["m", "kg", "g"]),
             ("berat seekor ayam", "kg", ["cm", "m", "ml"]),
             ("panjang jalan desa", "m", ["g", "kg", "mm"]),
             ("berat sebutir telur", "g", ["m", "cm", "kg"]),
             ("tinggi tiang bendera", "m", ["g", "kg", "ml"]),
             ("berat sekarung beras", "kg", ["cm", "m", "ml"]),
             ("lebar buku tulis", "cm", ["kg", "g", "m"])]
    n, u, ds = r.choice(items)
    return dict(kind="num", fmt="text", val=u, type="mcq",
        p=f"Satuan baku yang paling tepat untuk mengukur {n} adalah ...",
        expr=f'"{u}"', dis=ds, hint="Benda kecil dan ringan memakai satuan kecil (cm, g). Benda besar dan berat memakai m dan kg.",
        ex=f"{n.capitalize()} paling tepat diukur dengan satuan {u}.")

def u02_more(r, d):
    a = r.randint(2, 6); b = r.randint(2, 9) * 100
    if b >= 1000: return None
    nm = r.choice(NAMES)
    v = a * 1000 - b
    # which is heavier: a kg vs b g -> difference
    return dict(kind="num", fmt="unit:g", val=v,
        p=f"{nm} membawa jeruk {a} kg dan adiknya membawa jeruk {b} g. Berapa gram selisih berat jeruk mereka?",
        expr=f"{a}*1000 - {b}", dis=[a*100 - b if a*100 > b else b - a*100 + 50, a*1000 + b, a*10000 - b, abs(a - b)],
        hint="Samakan satuannya dulu, ubah kg menjadi g.",
        ex=f"{a} kg = {fi(a*1000)} g. {fi(a*1000)} - {b} = {fi(v)} g.")

U02 = [u02_kg_to_g, u02_g_to_kg, u02_m_to_cm, u02_cm_to_m, u02_total_g, u02_diff_g, u02_length_sum, u02_which_unit, u02_more]

# =====================================================================
# kelas 3: mat-B-data-02 Piktogram & diagram batang
# =====================================================================
LABELS = [["Apel", "Jeruk", "Mangga", "Pisang"], ["Sapi", "Kambing", "Ayam", "Bebek"],
          ["Padi", "Jagung", "Kedelai", "Singkong"], ["Senin", "Selasa", "Rabu", "Kamis"],
          ["Bola", "Layangan", "Congklak", "Gasing"], ["Roti", "Nasi", "Bakso", "Soto"]]
UNITS = ["buah", "ekor", "karung", "buku", "mainan", "porsi"]

def d02_pict_total(r, d):
    leg = r.choice([2, 5, 10])
    li = r.randrange(len(LABELS)); lab = LABELS[li]; un = UNITS[li]
    n = [r.randint(1, 8) for _ in range(4)]
    v = sum(n) * leg
    s = ", ".join(f"{l} {k} gambar" for l, k in zip(lab, n))
    return dict(kind="num", fmt="int", val=v, type="input",
        p=f"Piktogram: 1 gambar mewakili {leg} {un}. {s}. Berapa jumlah seluruhnya ({un})?",
        expr=f"({'+'.join(map(str,n))}) * {leg}", dis=[sum(n), sum(n)*leg + leg, sum(n)*leg - leg, sum(n)+leg],
        hint=f"Jumlahkan semua gambar, lalu kalikan {leg}.",
        ex=f"{'+'.join(map(str,n))} = {sum(n)} gambar. {sum(n)} x {leg} = {v}.")

def d02_pict_one(r, d):
    leg = r.choice([2, 3, 4, 5, 10]); k = r.randint(2, 9)
    lab = r.choice(["siswa", "buku", "kg beras", "butir telur", "kantong"])
    return dict(kind="num", fmt="int", val=k * leg, type="input",
        p=f"Pada piktogram, 1 gambar mewakili {leg} {lab}. Ada {k} gambar. Berapa {lab} yang diwakili?",
        expr=f"{k}*{leg}", dis=[k + leg, k, k * leg + leg, k * leg - leg],
        hint=f"Kalikan banyak gambar dengan {leg}.",
        ex=f"{k} x {leg} = {k*leg}.")

def d02_pict_inverse(r, d):
    leg = r.choice([2, 5, 10]); k = r.randint(3, 9)
    tot = k * leg
    return dict(kind="num", fmt="int", val=k, type="input",
        p=f"Sebuah kelas mengumpulkan {tot} botol bekas. Pada piktogram, 1 gambar mewakili {leg} botol. Berapa gambar yang harus dibuat?",
        expr=f"{tot} // {leg}", dis=[tot - leg, tot * leg if tot*leg < 1000 else tot + leg, k + 1, k - 1],
        hint=f"Bagi jumlah botol dengan {leg}.",
        ex=f"{tot} : {leg} = {k} gambar.")

def d02_bar_total(r, d):
    lab = r.choice(LABELS)
    c = [r.randint(2, 15) for _ in range(4)]
    v = sum(c)
    return dict(kind="num", fmt="int", val=v, type="input",
        p=f"Lihat diagram batang di atas ({', '.join(f'{l} {x}' for l,x in zip(lab,c))}). Berapa jumlah seluruhnya?",
        expr=f"{'+'.join(map(str,c))}", dis=[v - 10, v + 10, v + 1, max(c)],
        visual={"kind": "bar_chart", "labels": lab, "counts": c},
        hint="Jumlahkan tinggi semua batang.",
        ex=f"{' + '.join(map(str,c))} = {v}.")

def d02_bar_diff(r, d):
    lab = r.choice(LABELS)
    c = r.sample(range(2, 16), 4)
    big = r.randint(0, 3); small = r.choice([i for i in range(4) if i != big])
    v = abs(c[big] - c[small])
    return dict(kind="num", fmt="int", val=v, type="input",
        p=f"Lihat diagram batang di atas. {lab[big]} ada {c[big]} dan {lab[small]} ada {c[small]}. Berapa selisihnya?",
        expr=f"abs({c[big]} - {c[small]})" if False else f"max({c[big]}, {c[small]}) - min({c[big]}, {c[small]})",
        dis=[c[big] + c[small], v + 1, max(v - 1, 0), v + 10],
        visual={"kind": "bar_chart", "labels": lab, "counts": c},
        hint="Kurangi batang yang tinggi dengan batang yang rendah.",
        ex=f"{max(c[big],c[small])} - {min(c[big],c[small])} = {v}.")

def d02_bar_max(r, d):
    lab = r.choice(LABELS)
    c = r.sample(range(2, 16), 4)
    big = r.random() < .5
    pick = max(c) if big else min(c)
    nm = lab[c.index(pick)]
    return dict(kind="num", fmt="text", val=nm,
        p=f"Lihat diagram batang di atas. Data yang {'paling banyak' if big else 'paling sedikit'} adalah ...",
        expr=f'"{nm}"', dis=[l for l in lab if l != nm],
        visual={"kind": "bar_chart", "labels": lab, "counts": c},
        hint=f"Cari batang yang paling {'tinggi' if big else 'pendek'}.",
        ex=f"Batang {'tertinggi' if big else 'terpendek'} adalah {nm} ({pick}).")

def d02_table(r, d):
    nm = r.choice(NAMES)
    prod = r.choice([("Koperasi sekolah menjual", ["pensil", "buku", "penghapus"]), ("Kantin sekolah menjual", ["nasi", "bakso", "es teh"])])
    c = [r.randint(10, 60) for _ in range(3)]
    a, b = r.sample(range(3), 2)
    names = prod[1]
    v = c[a] + c[b]
    return dict(kind="num", fmt="int", val=v, type="input",
        p=f"{prod[0]} {names[0]} {c[0]}, {names[1]} {c[1]}, dan {names[2]} {c[2]} buah. Berapa jumlah {names[a]} dan {names[b]} yang terjual?",
        expr=f"{c[a]} + {c[b]}", dis=[sum(c), c[a] - c[b] if c[a] > c[b] else c[b] - c[a], v + 10, v - 10],
        hint="Pilih dua data yang ditanyakan, lalu jumlahkan.",
        ex=f"{c[a]} + {c[b]} = {v}.")

def d02_pict_diff(r, d):
    leg = r.choice([2, 5, 10]); a, b = r.sample(range(2, 10), 2)
    nm1, nm2 = r.sample(["Kelas 3A", "Kelas 3B", "Kelas 3C", "Kelas 3D"], 2)
    v = abs(a - b) * leg
    return dict(kind="num", fmt="int", val=v, type="input",
        p=f"Piktogram: 1 gambar mewakili {leg} buku. {nm1} punya {a} gambar dan {nm2} punya {b} gambar. Berapa selisih buku mereka?",
        expr=f"(max({a}, {b}) - min({a}, {b})) * {leg}", dis=[abs(a-b), (a+b)*leg, v + leg, v - leg if v > leg else v + 2*leg],
        hint=f"Cari selisih gambar, lalu kalikan {leg}.",
        ex=f"{max(a,b)} - {min(a,b)} = {abs(a-b)} gambar. {abs(a-b)} x {leg} = {v}.")

D02 = [d02_pict_total, d02_pict_one, d02_pict_inverse, d02_bar_total, d02_bar_diff, d02_bar_max, d02_table, d02_pict_diff]

# =====================================================================
# kelas 4: mat-B-bil-07 Desimal persepuluhan & perseratusan
# =====================================================================
def b07_frac_dec(r, d):
    den = 10 if d == 1 else r.choice([10, 100])
    n = r.randint(1, den - 1)
    if den == 100 and n % 10 == 0: return None
    v = Decimal(n) / Decimal(den)
    dis = [Decimal(n) / Decimal(den * 10) if True else 0, Decimal(n), Decimal(n) / Decimal(10 if den == 100 else 100), Decimal(n)/Decimal(den) + Decimal(1)]
    return dict(kind="num", fmt="dec", val=v, input_ok=True,
        p=f"Pecahan {n}/{den} ditulis dalam bentuk desimal menjadi ...",
        expr=f"D({n}) / D({den})", dis=dis,
        hint=f"Penyebut {den} berarti {'satu' if den==10 else 'dua'} angka di belakang koma.",
        ex=f"{n}/{den} dibaca {n} per {den}, ditulis {fdec(v)}.")

def b07_dec_frac(r, d):
    den = 10 if d == 1 else r.choice([10, 100])
    n = r.randint(1, den - 1)
    f = Fraction(n, den)
    v = Decimal(n) / Decimal(den)
    dd = fdec(v)
    dis = [Fraction(n, den * 10), Fraction(den, n), Fraction(n, 100 if den == 10 else 10) if True else 0, Fraction(1, n+1)]
    return dict(kind="num", fmt="frac", val=f,
        p=f"Bentuk pecahan paling sederhana dari {dd} adalah ...",
        expr=f"D(\"{v}\") * 1 == 0 or F({n},{den})" if False else f"F({n},{den})",
        dis=dis,
        hint="Baca desimal sebagai pecahan persepuluhan atau perseratusan, lalu sederhanakan.",
        ex=f"{dd} = {n}/{den}" + (f" = {ffrac(f)}." if f.denominator != den else "."))

def b07_compare(r, d):
    if d == 1:
        a, b = r.sample(range(1, 10), 2)
        da, db = Decimal(a) / 10, Decimal(b) / 10
    else:
        a, b = r.sample(range(11, 99), 2)
        da, db = Decimal(a) / 100, Decimal(b) / 100
        if r.random() < .5:
            db = Decimal(a % 10) / 10 if a % 10 else Decimal(r.randint(1, 9)) / 10
        if da == db or da.as_tuple().exponent != -2 and db.as_tuple().exponent != -2 and False: return None
    big = r.random() < .5
    f = max(da, db) if big else min(da, db)
    ctx = r.choice(["Panjang tali merah", "Tinggi tanaman jagung", "Berat jeruk"])
    unit = {"Panjang tali merah": "m", "Tinggi tanaman jagung": "m", "Berat jeruk": "kg"}[ctx]
    other = min(da, db) if big else max(da, db)
    return dict(kind="num", fmt="dec", val=f,
        p=f"{ctx} adalah {fdec(da)} {unit} dan yang lainnya {fdec(db)} {unit}. Mana yang lebih {'besar' if big else 'kecil'}?",
        expr=f"{'max' if big else 'min'}({DE(da)}, {DE(db)})",
        dis=[other, Decimal(str(int(da * 100))) / Decimal(1000) if False else da + db, (da + Decimal("0.1")) if (da + Decimal("0.1")) not in (da, db) else da + Decimal("0.2"), (db * 10) if db * 10 < 100 else db / 10],
        hint="Samakan jumlah angka di belakang koma, lalu bandingkan.",
        ex=f"Bandingkan {fdec(da)} dan {fdec(db)}: yang lebih {'besar' if big else 'kecil'} adalah {fdec(f)}.")

def b07_order(r, d):
    if d == 1:
        vals = [Decimal(x) / 10 for x in r.sample(range(1, 20), 4)]
    else:
        vals = [Decimal(x) / 100 for x in r.sample(range(5, 99), 3)] + [Decimal(r.randint(1, 9)) / 10]
        vals = list(dict.fromkeys(vals))
        if len(vals) < 4: return None
    if any(fdec(v).endswith("0") for v in vals): return None
    asc = r.random() < .5
    f = "sorted_asc" if asc else "sorted_desc"
    return dict(kind="order", els=vals, val=sorted(vals, reverse=not asc),
        p=f"Urutkan bilangan desimal berikut dari yang {'TERKECIL ke TERBESAR' if asc else 'TERBESAR ke TERKECIL'}!",
        expr=f"{f}({L([DE(x) for x in vals])})",
        hint="Bandingkan bagian bulat dulu, lalu angka di belakang koma.",
        ex="Urutannya: " + ", ".join(fdec(x) for x in sorted(vals, reverse=not asc)) + ".")

def b07_max3(r, d):
    if d == 1:
        vals = [Decimal(x) / 10 for x in r.sample(range(1, 20), 3)]
    else:
        vals = [Decimal(x) / 100 for x in r.sample(range(11, 99), 2)] + [Decimal(r.randint(1, 9)) / 10]
    if any(fdec(v).endswith("0") for v in vals) or len(set(vals)) < 3: return None
    big = r.random() < .5
    f = max(vals) if big else min(vals)
    nm = r.choice(NAMES)
    return dict(kind="num", fmt="dec", val=f,
        p=f"{nm} mencatat tinggi tiga tanaman cabai: " + ", ".join(fdec(v) for v in vals) + f" m. Tanaman yang paling {'tinggi' if big else 'pendek'} adalah ... m.",
        expr=f"{'max' if big else 'min'}({L([DE(x) for x in vals])})", dis=[v for v in vals],
        hint="Bandingkan bagian bulat dulu, lalu angka di belakang koma.",
        ex=f"Yang paling {'besar' if big else 'kecil'} adalah {fdec(f)}.")

def b07_bar(r, d):
    n = r.randint(1, 9)
    v = Decimal(n) / 10
    return dict(kind="num", fmt="dec", val=v,
        p="Lihat gambar pita. Bagian berwarna jika ditulis dalam desimal adalah ...",
        expr=f"D({n}) / D(10)", dis=[Decimal(n), Decimal(n) / 100, Decimal(10 - n) / 10 if 10 - n != n else Decimal(n) + Decimal("0.5"), Decimal(n)/10 + 1],
        visual={"kind": "fraction_bar", "numerator": n, "denominator": 10},
        hint="Pita dibagi 10 bagian. Bagian berwarna adalah persepuluhan.",
        ex=f"{n}/10 = {fdec(v)}.")

def b07_money(r, d):
    n = r.choice([25, 50, 75, 20, 40, 60, 80, 10, 30, 90])
    amt = r.choice([1000, 2000, 5000, 10000])
    v = Decimal(n) / 100
    got = amt * n // 100
    nm = r.choice(NAMES)
    if v.as_tuple().exponent == -2 and n % 10 == 0: pass
    return dict(kind="num", fmt="rp", val=got,
        p=f"Koperasi sekolah memberi potongan harga {fdec(v)} dari harga Rp{fi(amt)}. Berapa rupiah potongan harganya?",
        expr=f"{amt} * {n} // 100", dis=[amt * n // 10, amt * n // 1000 if amt*n//1000 else amt // 10, amt - got, amt + got],
        hint="Desimal sama dengan pecahan per seratus. Kalikan harga dengan pecahan itu.",
        ex=f"{fdec(v)} = {n}/100. Rp{fi(amt)} x {n}/100 = Rp{fi(got)}.")

def b07_meter(r, d):
    cm = r.choice([5, 10, 25, 30, 45, 50, 60, 75, 80, 95, 20, 15, 35, 40])
    return dict(kind="num", fmt="dec", val=Decimal(cm) / 100,
        p=f"Panjang {cm} cm sama dengan ... meter.",
        expr=f"D({cm}) / D(100)", dis=[Decimal(cm) / 10, Decimal(cm), Decimal(cm) / 1000, Decimal(cm) / 100 + Decimal(1)],
        hint="1 cm = 1/100 m. Bagi dengan 100, bukan 10.",
        ex=f"{cm} cm = {cm}/100 m = {fdec(Decimal(cm)/100)} m.")

B07 = [b07_frac_dec, b07_dec_frac, b07_compare, b07_max3, b07_bar, b07_money, b07_meter]

# =====================================================================
# kelas 4: mat-B-bil-08 Menyederhanakan & mengurutkan pecahan
# =====================================================================
def b08_equiv_num(r, d):
    a = r.choice([(1, 2), (1, 3), (2, 3), (3, 4), (1, 4), (2, 5), (3, 5), (1, 5)])
    k = r.randint(2, 5)
    f = Fraction(*a)
    nd = a[1] * k
    return dict(kind="num", fmt="int", val=a[0] * k, type="input",
        p=f"{a[0]}/{a[1]} = ?/{nd}. Angka yang menggantikan tanda tanya adalah ...",
        expr=f"{a[0]} * {k}", dis=[a[0] + k, a[0] + (nd - a[1]), nd, a[0] * k + 1],
        hint=f"Penyebut dikali {k}, maka pembilang juga dikali {k}.",
        ex=f"{a[1]} x {k} = {nd}, jadi {a[0]} x {k} = {a[0]*k}.")

def b08_simplify(r, d):
    base = r.choice([(1, 2), (1, 3), (2, 3), (3, 4), (1, 4), (3, 5), (2, 5), (5, 6), (3, 8), (5, 8), (7, 10), (1, 5)])
    k = r.randint(2, 6)
    n, dd = base[0] * k, base[1] * k
    f = Fraction(n, dd)
    return dict(kind="num", fmt="frac", val=f,
        p=f"Bentuk paling sederhana dari {n}/{dd} adalah ...",
        expr=f"F({n},{dd})",
        dis=[Fraction(n // 2, dd // 2) if n % 2 == 0 and dd % 2 == 0 and Fraction(n//2, dd//2) != f else Fraction(base[0], base[1] + 1) if gcd(base[0], base[1]+1)==1 else Fraction(1, base[1]+2),
             Fraction(base[1], base[0]) if base[0] != base[1] else Fraction(1, 2), Fraction(base[0] + 1, base[1]) if gcd(base[0]+1, base[1]) == 1 and base[0]+1 < base[1] else Fraction(1, base[1] + 3), Fraction(n - 1, dd - 1) if gcd(n-1, dd-1) == 1 else Fraction(1, dd)],
        hint="Bagi pembilang dan penyebut dengan FPB-nya.",
        ex=f"FPB {n} dan {dd} adalah {k}. {n}:{k} = {base[0]}, {dd}:{k} = {base[1]}. Jadi {ffrac(f)}.")

def b08_compare(r, d):
    pairs = r.choice([(2, 3, 3, 4), (1, 2, 3, 5), (3, 4, 4, 5), (2, 5, 1, 3), (5, 6, 7, 8), (1, 2, 2, 5), (3, 5, 2, 3), (4, 5, 3, 4), (1, 3, 2, 7), (3, 8, 1, 3)])
    a, b, c, e = pairs
    fa, fb = Fraction(a, b), Fraction(c, e)
    big = r.random() < .5
    f = max(fa, fb) if big else min(fa, fb)
    nm = r.choice(NAMES)
    obj = r.choice(["roti", "kebun", "air", "kain"])
    other = min(fa, fb) if big else max(fa, fb)
    return dict(kind="num", fmt="frac", val=f,
        p=f"{nm} memakai {a}/{b} bagian {obj} dan {r.choice(['Dewi','Putu','Ucok'])} memakai {c}/{e} bagian. Siapa yang memakai {'lebih banyak' if big else 'lebih sedikit'}? Pecahannya adalah ...",
        expr=f"{'max' if big else 'min'}({FE(fa)}, {FE(fb)})",
        dis=[other, Fraction(a + c, b + e) if gcd(a + c, b + e) == 1 else Fraction(1, b + e), Fraction(b, a) if a != b else Fraction(1, 2), Fraction(c, e + 1) if gcd(c, e+1)==1 else Fraction(1, e+1)],
        hint="Samakan penyebutnya dulu, lalu bandingkan pembilang.",
        ex=f"{a}/{b} dan {c}/{e} disamakan penyebutnya. Yang {'lebih besar' if big else 'lebih kecil'} adalah {ffrac(f)}.")

def b08_order(r, d):
    dens = r.choice([(2, 4, 8), (3, 6, 12), (2, 5, 10), (4, 8, 2), (3, 6, 9), (5, 10, 2)])
    fs = []
    for dn in dens:
        fs.append(Fraction(r.randint(1, dn - 1), dn))
    fs.append(Fraction(r.randint(1, 5), 6))
    fs = list(dict.fromkeys(fs))
    if len(fs) < 4: return None
    fs = fs[:4]
    if len(set(fs)) < 4: return None
    asc = r.random() < .5
    f = "sorted_asc" if asc else "sorted_desc"
    return dict(kind="order", els=fs, val=sorted(fs, reverse=not asc),
        p=f"Urutkan pecahan berikut dari yang {'TERKECIL ke TERBESAR' if asc else 'TERBESAR ke TERKECIL'}!",
        expr=f"{f}({L([FE(x) for x in fs])})",
        hint="Samakan penyebut semua pecahan, lalu urutkan pembilangnya.",
        ex="Urutannya: " + ", ".join(ffrac(x) for x in sorted(fs, reverse=not asc)) + ".")

def b08_bars(r, d):
    a = r.choice([(1, 2, 2, 4), (1, 2, 3, 6), (2, 3, 4, 6), (1, 3, 2, 6), (3, 4, 6, 8), (1, 4, 2, 8), (2, 5, 4, 10), (1, 5, 2, 10)])
    f = Fraction(a[0], a[1])
    return dict(kind="num", fmt="frac", val=Fraction(a[2], a[3]) if False else f,
        p=f"Lihat dua pita di gambar. Pecahan {a[2]}/{a[3]} senilai dengan pecahan paling sederhana ...",
        expr=f"F({a[2]},{a[3]})",
        dis=[Fraction(a[3], a[2]), Fraction(a[2], a[3] + 1) if gcd(a[2], a[3]+1)==1 else Fraction(1, a[3]+2), Fraction(a[1], a[0] + 1) if gcd(a[1], a[0]+1) == 1 and a[1] < a[0]+1 else Fraction(a[0], a[1] + 1) if gcd(a[0], a[1]+1)==1 else Fraction(1, 7)],
        visual={"kind": "fraction_bar", "numerator": a[0], "denominator": a[1], "second_numerator": a[2], "second_denominator": a[3]},
        hint="Dua pita sama panjang berwarna berarti pecahannya senilai.",
        ex=f"{a[2]}/{a[3]} = {a[0]}/{a[1]}.")

def b08_story(r, d):
    t, u = r.choice([(2, 4), (3, 6), (4, 8), (2, 6), (5, 10), (3, 9), (4, 12), (6, 8)])
    f = Fraction(t, u)
    ob = r.choice(["sawah", "kebun sayur", "kue", "pita"])
    nm = r.choice(NAMES)
    return dict(kind="num", fmt="frac", val=f,
        p=f"{nm} menghabiskan {t}/{u} bagian {ob}. Tulis pecahan itu dalam bentuk paling sederhana.",
        expr=f"F({t},{u})",
        dis=[Fraction(u, t), Fraction(t, u + 1) if gcd(t, u+1) == 1 else Fraction(1, u+1), Fraction(1, 2) if f != Fraction(1, 2) else Fraction(1, 3), Fraction(t + 1, u + 1) if gcd(t+1, u+1) == 1 and Fraction(t+1,u+1)!=f else Fraction(2, 7)],
        hint="Bagi pembilang dan penyebut dengan bilangan yang sama.",
        ex=f"{t}/{u} = {ffrac(f)} setelah dibagi {gcd(t,u)}.")

B08 = [b08_equiv_num, b08_simplify, b08_compare, b08_order, b08_bars, b08_story]

# =====================================================================
# kelas 4: mat-B-alj-02 Kalimat matematika & pola
# =====================================================================
def a02_missing_add(r, d):
    a = r.randint(120, 640); b = r.randint(100, 350)
    v = b; tot = a + b
    pos = r.random() < .5
    p = f"{a} + ... = {tot}. Bilangan yang hilang adalah ..." if pos else f"... + {a} = {tot}. Bilangan yang hilang adalah ..."
    return dict(kind="num", fmt="int", val=v, type="input", p=p,
        expr=f"{tot} - {a}", dis=[tot + a if tot + a < 1000 else tot + a, v + 10, v - 10, a - b if a > b else a + b - 100],
        hint="Bilangan hilang = jumlah dikurangi bilangan yang diketahui.",
        ex=f"{tot} - {a} = {v}.")

def a02_missing_sub(r, d):
    a = r.randint(500, 990); b = r.randint(100, 480)
    v = a - b
    form = r.choice([0, 1])
    p = f"{a} - ... = {v}. Bilangan yang hilang adalah ..." if form == 0 else f"... - {b} = {v}. Bilangan yang hilang adalah ..."
    ans = b if form == 0 else a
    expr = f"{a} - {v}" if form == 0 else f"{v} + {b}"
    return dict(kind="num", fmt="int", val=ans, type="input", p=p, expr=expr,
        dis=[(a + v) if form == 0 else (v - b if v > b else b - v), ans + 10, ans - 10, ans + 100],
        hint="Pikirkan operasi kebalikannya: " + ("pengurangan." if form == 0 else "penjumlahan."),
        ex=(f"{a} - {v} = {b}." if form == 0 else f"{v} + {b} = {a}."))

def a02_story(r, d):
    nm = r.choice(NAMES)
    a = r.randint(250, 700); b = r.randint(100, 300)
    ctx = r.choice([
        (f"{nm} punya uang Rp{fi(a*10)}. Setelah membeli buku, uangnya tersisa Rp{fi((a-b)*10)}. Berapa rupiah harga buku itu?", f"{a*10} - {(a-b)*10}", b * 10, "rp", [a * 10 + (a - b) * 10, b * 100, (a-b)*10, b*10 + 1000]),
        (f"Di kebun ada pohon pepaya. Setelah {nm} menanam {b} pohon lagi, jumlahnya menjadi {a}. Berapa pohon semula?", f"{a} - {b}", a - b, "int", [a + b, a - b + 10, a - b - 10, b]),
        (f"Pak {nm} memanen padi {a} kg. Sebagian dijual, sisanya {a-b} kg. Berapa kg padi yang dijual?", f"{a} - {a-b}", b, "int", [a + (a-b), b + 10, b - 10, b * 10])])
    p, expr, v, fm, dis = ctx
    return dict(kind="num", fmt=fm, val=v, p=p, expr=expr, dis=dis,
        type="input" if fm == "int" and v < 1000 else "mcq",
        hint="Tulis kalimat matematika dengan tanda tanya, lalu cari bilangan yang hilang.",
        ex=f"Hasilnya {fmt_val(v, fm)}.")

def a02_pola_next(r, d):
    s = r.randint(5, 120); step = r.choice([3, 4, 5, 6, 7, 8, 9, 12, 15, 25, 50])
    up = r.random() < .6
    if not up: s = s + step * 6
    seq = [s + (step if up else -step) * i for i in range(5)]
    v = s + (step if up else -step) * 5
    if v < 0: return None
    return dict(kind="num", fmt="int", val=v, type="input",
        p=f"Pola bilangan {'membesar' if up else 'mengecil'}: {', '.join(map(str,seq))}, ... Bilangan berikutnya adalah ...",
        expr=f"{seq[-1]} {'+' if up else '-'} {step}", dis=[seq[-1] + (step if up else -step) * 2, v + (1 if up else -1), seq[-1] + (-step if up else step) if True else 0, v + 10],
        hint=f"Cari selisih dua bilangan berurutan: {step}.",
        ex=f"Pola {'bertambah' if up else 'berkurang'} {step}. {seq[-1]} {'+' if up else '-'} {step} = {v}.")

def a02_pola_mid(r, d):
    s = r.randint(10, 200); step = r.choice([4, 6, 8, 9, 12, 25, 30])
    seq = [s + step * i for i in range(6)]
    k = r.randint(1, 4)
    shown = [("...") if i == k else str(x) for i, x in enumerate(seq)]
    return dict(kind="num", fmt="int", val=seq[k], type="input",
        p=f"Lengkapi pola bilangan: {', '.join(shown)}.",
        expr=f"{s} + {step}*{k}", dis=[seq[k] + step, seq[k] - step, seq[k] + 1, seq[k] - 10],
        hint="Cari selisih tetap antara bilangan yang berdekatan.",
        ex=f"Selisihnya {step}. Bilangan yang hilang {seq[k]}.")

def a02_two_step(r, d):
    a = r.randint(100, 400); b = r.randint(100, 300); c = r.randint(100, 400)
    v = a + b - c
    if v <= 0: return None
    return dict(kind="num", fmt="int", val=c, type="input",
        p=f"{a} + {b} - ... = {v}. Bilangan yang hilang adalah ...",
        expr=f"{a} + {b} - {v}", dis=[a + b + v, c + 10, c - 10, a - b + v if a - b + v > 0 and a-b+v != c else c + 100],
        hint="Hitung dulu a + b, lalu cari pengurangnya.",
        ex=f"{a} + {b} = {a+b}. {a+b} - {v} = {c}.")

def a02_compare_eq(r, d):
    a = r.randint(200, 500); b = r.randint(100, 300); c = r.randint(100, 400)
    v = a + b - c
    if v <= 0: return None
    return dict(kind="num", fmt="int", val=v, type="input",
        p=f"{a} + {b} = {c} + ... Bilangan yang hilang adalah ...",
        expr=f"{a} + {b} - {c}", dis=[a + b + c if a+b+c < 2000 else a + b, v + 100, v - 100 if v > 100 else v + 1000, abs(a - c) if abs(a-c) != v else v + 10],
        hint="Kedua sisi harus sama nilainya. Hitung sisi kiri dulu.",
        ex=f"{a} + {b} = {a+b}. {a+b} - {c} = {v}.")

A02 = [a02_missing_add, a02_missing_sub, a02_story, a02_pola_next, a02_pola_mid, a02_two_step, a02_compare_eq]

# =====================================================================
# kelas 4: mat-B-ukur-03 Luas persegi & persegi panjang
# =====================================================================
def m03_rect(r, d):
    p = r.randint(4, 15 if d < 3 else 25); l = r.randint(2, 9 if d < 3 else 14)
    if p == l: return None
    v = p * l
    return dict(kind="num", fmt="unit:cm²", val=v, p=f"Sebuah persegi panjang memiliki panjang {p} cm dan lebar {l} cm. Berapa luasnya?",
        expr=f"{p}*{l}", dis=[2 * (p + l), p + l, 2 * p * l if 2*p*l != v else v + p, p * p],
        hint="Luas persegi panjang = panjang x lebar.",
        ex=f"{p} x {l} = {v} cm².")

def m03_square(r, d):
    s = r.randint(3, 12 if d < 3 else 25)
    v = s * s
    return dict(kind="num", fmt="unit:cm²", val=v, p=f"Sebuah persegi memiliki sisi {s} cm. Berapa luasnya?",
        expr=f"{s}*{s}", dis=[4 * s, 2 * s, s + s + 1 if False else s * 2 * s, s * s + s],
        hint="Luas persegi = sisi x sisi.",
        ex=f"{s} x {s} = {v} cm².")

def m03_story(r, d):
    p = r.randint(5, 20); l = r.randint(3, 12)
    if p == l: return None
    nm = r.choice(NAMES)
    place = r.choice([("kebun sayur", "m"), ("petak sawah", "m"), ("lantai kelas", "m"), ("halaman sekolah", "m")])
    v = p * l
    return dict(kind="num", fmt="unit:m²", val=v, p=f"{nm} mengukur {place[0]} berbentuk persegi panjang. Panjangnya {p} m dan lebarnya {l} m. Berapa luas {place[0]} itu?",
        expr=f"{p}*{l}", dis=[2 * (p + l), p + l, p * l * 2, p * p],
        hint="Luas = panjang x lebar. Satuannya meter persegi (m²).",
        ex=f"{p} x {l} = {v} m².")

def m03_missing(r, d):
    l = r.randint(3, 12); p = r.randint(l + 1, 20)
    v = p
    return dict(kind="num", fmt="unit:cm", val=p, p=f"Luas sebuah persegi panjang {p*l} cm². Lebarnya {l} cm. Berapa panjangnya?",
        expr=f"{p*l} // {l}", dis=[p * l - l, p * l * l if p*l*l < 3000 else p + l, p + l, p - l if p - l else p + 1],
        hint="Panjang = luas : lebar.",
        ex=f"{p*l} : {l} = {p} cm.")

def m03_tiles(r, d):
    t = r.choice([2, 3, 4, 5])
    n1 = r.randint(2, 6); n2 = r.randint(2, 5)
    P, Lb = t * n1, t * n2
    if P == Lb: return None
    v = n1 * n2
    return dict(kind="num", fmt="int", val=v, p=f"Lantai berukuran {P} m x {Lb} m akan dipasangi ubin persegi dengan sisi {t} m. Berapa ubin yang dibutuhkan?",
        expr=f"({P}*{Lb}) // ({t}*{t})", dis=[P * Lb, P + Lb, (P + Lb) // t if (P+Lb) % t == 0 else n1 + n2 + 1, v + n1],
        type="input" if v < 1000 else "mcq",
        hint="Hitung luas lantai dan luas satu ubin, lalu bagi.",
        ex=f"Luas lantai {P*Lb} m², luas ubin {t*t} m². {P*Lb} : {t*t} = {v}.")

def m03_compound(r, d):
    a = r.randint(3, 9); b = r.randint(2, 6); c = r.randint(2, 8); e = r.randint(2, 6)
    v = a * b + c * e
    return dict(kind="num", fmt="unit:cm²", val=v, p=f"Sebuah bangun terdiri dari dua persegi panjang. Ukuran pertama {a} cm x {b} cm dan ukuran kedua {c} cm x {e} cm. Berapa luas seluruh bangun?",
        expr=f"{a}*{b} + {c}*{e}", dis=[2 * (a + b) + 2 * (c + e), (a + c) * (b + e), a * b * c * e if a*b*c*e < 5000 else v + 10, a * b - c * e if a*b > c*e else v + 5],
        hint="Hitung luas tiap persegi panjang, lalu jumlahkan.",
        ex=f"{a} x {b} = {a*b}; {c} x {e} = {c*e}. Jumlah: {v} cm².")

def m03_compare(r, d):
    p1 = r.randint(5, 15); l1 = r.randint(3, 9); s = r.randint(5, 12)
    a1, a2 = p1 * l1, s * s
    if a1 == a2: return None
    diff = abs(a1 - a2)
    return dict(kind="num", fmt="unit:cm²", val=diff, p=f"Bu Guru membuat dua kertas lipat. Kertas A persegi panjang {p1} cm x {l1} cm. Kertas B persegi dengan sisi {s} cm. Berapa selisih luasnya?",
        expr=f"max({p1}*{l1}, {s}*{s}) - min({p1}*{l1}, {s}*{s})", dis=[a1 + a2, abs(2*(p1+l1) - 4*s) + 1, diff + 10, diff + 1],
        hint="Hitung luas masing-masing, lalu kurangkan.",
        ex=f"Luas A = {a1} cm², luas B = {a2} cm². Selisih = {diff} cm².")

def m03_unit_sq(r, d):
    p = r.randint(3, 9); l = r.randint(2, 6)
    if p == l: return None
    v = p * l
    return dict(kind="num", fmt="int", val=v, p=f"Sebuah persegi panjang tersusun dari kotak satuan. Ada {l} baris dan setiap baris berisi {p} kotak. Berapa banyak kotak satuan seluruhnya (luasnya)?",
        expr=f"{p}*{l}", dis=[p + l, 2 * (p + l), v + p, v - l], type="input",
        hint="Banyak kotak = banyak baris x kotak tiap baris.",
        ex=f"{l} x {p} = {v} kotak.")

U03 = [m03_rect, m03_square, m03_story, m03_missing, m03_tiles, m03_compound, m03_compare, m03_unit_sq]

# =====================================================================
TOPICS = [
    # id, element, kelas, title, desc, templates
    ("mat-B-bil-05", "mat-B-bilangan", 3, "Bilangan sampai 10.000: Membaca, Membandingkan & Membulatkan",
     "Membaca nilai tempat, membandingkan, mengurutkan, dan membulatkan bilangan sampai 10.000", B05),
    ("mat-B-bil-06", "mat-B-bilangan", 3, "Mengenal Pecahan",
     "Menyatakan bagian utuh sebagai pecahan dan membandingkan pecahan berpenyebut sama", B06),
    ("mat-B-ukur-02", "mat-B-pengukuran", 3, "Satuan Baku Berat & Panjang",
     "Menggunakan kg, g, m, dan cm serta mengubah satuan dengan benar", U02),
    ("mat-B-data-02", "mat-B-data", 3, "Piktogram & Diagram Batang Sederhana",
     "Membaca piktogram dan diagram batang, lalu menghitung jumlah dan selisih data", D02),
    ("mat-B-bil-07", "mat-B-bilangan", 4, "Desimal Persepuluhan & Perseratusan",
     "Menulis, membandingkan, dan mengurutkan desimal persepuluhan dan perseratusan", B07),
    ("mat-B-bil-08", "mat-B-bilangan", 4, "Menyederhanakan & Mengurutkan Pecahan",
     "Mencari pecahan senilai, menyederhanakan, dan membandingkan pecahan berbeda penyebut", B08),
    ("mat-B-alj-02", "mat-B-aljabar", 4, "Mencari Bilangan Hilang & Pola",
     "Mengisi bilangan yang hilang pada kalimat matematika dan melanjutkan pola bilangan", A02),
    ("mat-B-ukur-03", "mat-B-pengukuran", 4, "Luas Persegi & Persegi Panjang",
     "Menghitung luas persegi dan persegi panjang dengan satuan baku", U03),
]

INPUT_PCT = {'mat-B-bil-05': .4, 'mat-B-bil-06': .3, 'mat-B-ukur-02': .45, 'mat-B-data-02': .5,
             'mat-B-bil-07': .4, 'mat-B-bil-08': .3, 'mat-B-alj-02': .55, 'mat-B-ukur-03': .4}

def main():
    rng_master = random.Random(SEED)
    fase_path = ROOT / "fase_b.json"
    fase = json.loads(fase_path.read_text(encoding="utf-8"))
    by_el = {e["id"]: e for e in fase["elements"]}
    existing = {t["id"] for e in fase["elements"] for t in e["topics"]}
    (ROOT / "items").mkdir(exist_ok=True)

    # order: kelas 3 topics first, then kelas 4; renumber all topics by (kelas, SIBI chapter)
    for tid, el, kelas, title, desc, tpls in TOPICS:
        rng = random.Random(f"{SEED}-{tid}")
        tp = Topic(tid, el, rng)
        tp.same_den = tid == 'mat-B-bil-06'
        tp.input_pct = INPUT_PCT[tid]
        items = tp.run(tpls)
        assert len({i["prompt"] for i in items}) == 40
        (ROOT / "items" / f"{tid}.json").write_text(
            json.dumps(items, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        if tid not in existing:
            by_el[el]["topics"].append({
                "id": tid, "title": title, "kelas": kelas, "order": 0,
                "skills": [{"id": f"{tid}-s1", "desc": desc, "activity_type": "drill"}],
                "items_file": f"items/{tid}.json"})
        print(tid, len(items))

    # existing topics keep fields untouched except `order`; sort by kelas then keep prior relative order
    all_t = [t for e in fase["elements"] for t in e["topics"]]
    all_t.sort(key=lambda t: (t["kelas"], t["order"] or 999, t["id"]))
    # SIBI chapter order within kelas: bilangan, aljabar, pengukuran, geometri, data
    rank = {"bil": 0, "alj": 1, "ukur": 2, "geo": 3, "data": 4}
    all_t.sort(key=lambda t: (t["kelas"], rank[t["id"].split("-")[2]], t["id"]))
    for i, t in enumerate(all_t, 1):
        t["order"] = i
    fase_path.write_text(json.dumps(fase, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

if __name__ == "__main__":
    main()
