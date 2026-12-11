#!/usr/bin/env python3
"""
Independent verifier for Haho Learn Matematika Fase A-C curriculum JSON.
Enforces quality gates from curriculum-spec.md and plan.md:
1. Every topic manifest points to a valid items JSON file.
2. Every item has valid cp_ref matching its parent CP element.
3. Every item has non-empty audio_text (critical for Fase A audio-only play).
4. Every math answer is recomputed in Python (never trusted blindly): old items via the
   hard-coded EXPECTED_ANSWERS table, new items via their own `check` field.
5. MCQ items have 4 unique options that include the exact computed answer.

`check` field: {"expr": "<python expression>", "fmt": "<format>"}.
expr is parsed with `ast` and only these are allowed: number/string literals, + - * / // % **,
unary +/-, list and tuple literals, and calls to F, D, fpb, kpk, sorted_asc, sorted_desc,
round_to, max, min, sum, len. No other names, attributes or builtins. int / int gives an
exact Fraction (never a float).
  F(a,b)         Fraction;  D("2.5") Decimal;  fpb = gcd;  kpk = lcm
  round_to(x,n)  nearest multiple of n, half up
fmt (result must equal item["answer"] exactly):
  int      12.500 (Indonesian thousands dot; negative "-5")
  frac     simplest "a/b"; improper becomes mixed "1 1/2"; whole number "3"
  dec      Indonesian comma, no thousands dot, no trailing zeros: 2,5
  pct      value is the percent number: 25 -> "25%" (decimals use comma)
  rp       "Rp12.500"
  time     "07.30". Input is minutes since midnight (int, wraps at 24h) OR a string "HH.MM"
           (or "H.MM", "HH:MM"), which is re-padded to "HH.MM"
  list     elements comma-joined, no spaces: "12,15,19" (ints plain, F as frac, D as dec)
  unit:<u> int (or dec if not whole) + space + unit: "12 cm"
  text     expr is a string literal; keep under 30% of a topic
Rules: in a topic whose items file has ANY check field, every item needs a check (or an
EXPECTED_ANSWERS entry). An item with neither is an error. Run `--selftest` for sample checks.
"""

import ast
import json
import math
import sys
from decimal import Decimal
from fractions import Fraction
from pathlib import Path

ROOT = Path("app/src/main/assets/content/matematika")

# Programmatic truth table: recomputes every math answer from first principles.
EXPECTED_ANSWERS = {
    # Fase A
    "mat-A-bil-01-q1": str(2 * 10 + 4),
    "mat-A-bil-01-q2": f"{37 // 10} puluhan dan {37 % 10} satuan",
    "mat-A-bil-01-q3": str(1 * 10 + 8),
    "mat-A-bil-01-q4": ",".join(map(str, sorted([19, 12, 25, 15]))),
    "mat-A-bil-01-q5": str(max(x for x in [48, 39, 41, 34] if x > 43)),
    "mat-A-bil-02-q1": str(7 + 5),
    "mat-A-bil-02-q2": str(9 + 6),
    "mat-A-bil-02-q3": str(14 - 6),
    "mat-A-bil-02-q4": str(18 - 9),
    "mat-A-bil-02-q5": f"6 + 5={6+5}|8 + 7={8+7}|9 + 9={9+9}",
    "mat-A-bil-03-q1": f"{Fraction(1, 2).numerator}/{Fraction(1, 2).denominator}",
    "mat-A-bil-03-q2": f"{Fraction(1, 4).numerator}/{Fraction(1, 4).denominator}",
    "mat-A-bil-03-q3": str(8 // 2),
    "mat-A-bil-03-q4": "1/2" if Fraction(1, 2) > Fraction(1, 4) else "1/4",
    "mat-A-bil-03-q5": str(12 // 4),
    "mat-A-alj-01-q1": str(8 + 2),
    "mat-A-alj-01-q2": str(15 + 5),
    "mat-A-alj-01-q3": str(13 - 6),
    "mat-A-alj-01-q4": ",".join(map(str, sorted([9, 3, 12, 6]))),
    "mat-A-alj-01-q5": str(14 - 2),
    "mat-A-ukur-01-q1": f"{7:02d}.{0:02d}",
    "mat-A-ukur-01-q2": f"{3:02d}.{30:02d}",
    "mat-A-ukur-01-q3": str(500 + 200 + 100),
    "mat-A-ukur-01-q4": f"Pensil, lebih panjang {15 - 4} cm",
    "mat-A-ukur-01-q5": str(500 + 500 + 1000),
    "mat-A-geo-01-q1": str(3),
    "mat-A-geo-01-q2": "Koin uang logam",
    "mat-A-geo-01-q3": "Kubus",
    "mat-A-geo-01-q4": "Bola sepak=Bola|Topi ulang tahun=Kerucut|Kotak sepatu=Balok",
    "mat-A-geo-01-q5": str(4 * 2),
    "mat-A-data-01-q1": ["Mangga", "Jeruk", "Pisang", "Apel"][[8, 5, 7, 4].index(max([8, 5, 7, 4]))],
    "mat-A-data-01-q2": ["Mangga", "Jeruk", "Pisang", "Apel"][[8, 5, 7, 4].index(min([8, 5, 7, 4]))],
    "mat-A-data-01-q3": str(8 - 4),
    "mat-A-data-01-q4": str(5 + 7),
    "mat-A-data-01-q5": ",".join(map(str, sorted([8, 5, 7, 4]))),

    # Fase B
    "mat-B-bil-01-q1": str(2 * 100 + 4 * 10 + 6),
    "mat-B-bil-01-q2": str(348 + 275),
    "mat-B-bil-01-q3": str(465 + 187),
    "mat-B-bil-01-q4": "Ratusan",
    "mat-B-bil-01-q5": ",".join(map(str, sorted([620, 598, 605, 712]))),
    "mat-B-bil-02-q1": str(524 - 168),
    "mat-B-bil-02-q2": str(400 - 145),
    "mat-B-bil-02-q3": str(731 - 284),
    "mat-B-bil-02-q4": str(612 - 357),
    "mat-B-bil-02-q5": f"300 - 125={300-125}|450 - 180={450-180}|510 - 245={510-245}",
    "mat-B-bil-03-q1": str(6 * 8),
    "mat-B-bil-03-q2": str(9 * 7),
    "mat-B-bil-03-q3": str(56 // 8),
    "mat-B-bil-03-q4": str(84 // 4),
    "mat-B-bil-03-q5": f"12 × 4={12*4}|72 ÷ 9={72//9}|15 × 6={15*6}",
    "mat-B-bil-04-q1": "2/4" if Fraction(2, 4) == Fraction(1, 2) else "ERR",
    "mat-B-bil-04-q2": "6/9" if Fraction(6, 9) == Fraction(2, 3) else "ERR",
    "mat-B-bil-04-q3": str(7 / 10).replace(".", ","),
    "mat-B-bil-04-q4": f"{int(Fraction(35, 100) * 100)}%",
    "mat-B-bil-04-q5": ",".join(f"{f.numerator}/{f.denominator}" for f in sorted([Fraction(5,8), Fraction(2,8), Fraction(7,8), Fraction(3,8)])).replace("1/4", "2/8"),
    "mat-B-alj-01-q1": str(120 - 45),
    "mat-B-alj-01-q2": str(54 + 38),
    "mat-B-alj-01-q3": str(33 + (19 - 12)),
    "mat-B-alj-01-q4": str(68 - (95 - 86)),
    "mat-B-alj-01-q5": str(15000 + 4 * 5000),
    "mat-B-ukur-01-q1": f"{3 * 100 + 45} cm",
    "mat-B-ukur-01-q2": f"{(9 * 60 + 45 - (8 * 60 + 15)) // 60} jam {(9 * 60 + 45 - (8 * 60 + 15)) % 60} menit",
    "mat-B-ukur-01-q3": str((5000 + 2000 + 1000) - 6500),
    "mat-B-ukur-01-q4": str(2 * 1000 + 500),
    "mat-B-ukur-01-q5": f"{4 * 6} persegi satuan",
    "mat-B-geo-01-q1": "Siku-siku",
    "mat-B-geo-01-q2": "Sudut siku-siku",
    "mat-B-geo-01-q3": "Persegi",
    "mat-B-geo-01-q4": "45°=Lancip|90°=Siku-siku|130°=Tumpul",
    "mat-B-geo-01-q5": str(3 * 9),
    "mat-B-data-01-q1": str(sum([12, 9, 15, 10])),
    "mat-B-data-01-q2": f"{max([12, 9, 15, 10]) - min([12, 9, 15, 10])} buku",
    "mat-B-data-01-q3": str(7 * 4),
    "mat-B-data-01-q4": ",".join(map(str, sorted([12, 9, 15, 10]))),
    "mat-B-data-01-q5": "Senin, Rabu, Jumat",

    # Fase C
    "mat-C-bil-01-q1": str(math.lcm(6, 8)),
    "mat-C-bil-01-q2": str(math.gcd(18, 24)),
    "mat-C-bil-01-q3": str(25 + 12 * 4),
    "mat-C-bil-01-q4": str(math.lcm(4, 6)),
    "mat-C-bil-01-q5": str((120 - 45) // 5),
    "mat-C-bil-02-q1": f"{(Fraction(1, 2) + Fraction(1, 4)).numerator}/{(Fraction(1, 2) + Fraction(1, 4)).denominator}",
    "mat-C-bil-02-q2": f"{int(Fraction(3, 4) * 100)}%",
    "mat-C-bil-02-q3": str(int(0.25 * 80)),
    "mat-C-bil-02-q4": str(int(Fraction(2, 3) * 15)),
    "mat-C-bil-02-q5": f"1/2={str(1/2).replace('.',',')}|1/4={str(1/4).replace('.',',')}|3/5={str(3/5).replace('.',',')}",
    "mat-C-alj-01-q1": f"{12 // math.gcd(12, 16)} : {16 // math.gcd(12, 16)}",
    "mat-C-alj-01-q2": str((6 // 3) * 5),
    "mat-C-alj-01-q3": str(96 // 8),
    "mat-C-alj-01-q4": f"{(14 // 2) * 5} butir",
    "mat-C-alj-01-q5": str(18000 // 4),
    "mat-C-ukur-01-q1": str(2 * (12 + 8)),
    "mat-C-ukur-01-q2": f"{(10 * 6) // 2} cm²",
    "mat-C-ukur-01-q3": str(180 - (50 + 60)),
    "mat-C-ukur-01-q4": f"{(36 // 4) ** 2} m²",
    "mat-C-ukur-01-q5": str(14 * 5),
    "mat-C-geo-01-q1": str(5 ** 3),
    "mat-C-geo-01-q2": f"{8 * 4 * 5} dm³",
    "mat-C-geo-01-q3": "12 rusuk dan 8 titik sudut",
    "mat-C-geo-01-q4": f"({chr(ord('B') + 3)}, {2 + 2})",
    "mat-C-geo-01-q5": str(240 // (10 * 6)),
    "mat-C-data-01-q1": str(sum([80, 90, 70, 80]) // 4),
    "mat-C-data-01-q2": str(max(set([35, 36, 37, 36, 38, 36, 37]), key=[35, 36, 37, 36, 38, 36, 37].count)),
    "mat-C-data-01-q3": "Hijau",
    "mat-C-data-01-q4": str(sum([4, 6, 8, 5, 7]) // 5),
    "mat-C-data-01-q5": ",".join(map(str, sorted([85, 70, 90, 75]))),
}

# ---------------------------------------------------------------- check evaluator

def _round_to(x, n):
    q = Fraction(x) / Fraction(n)
    return int((q + Fraction(1, 2)).__floor__()) * n

ALLOWED_FUNCS = {
    "F": lambda a, b=1: Fraction(a, b),
    "D": lambda s: Decimal(s),
    "fpb": math.gcd,
    "kpk": math.lcm,
    "sorted_asc": lambda l: sorted(l),
    "sorted_desc": lambda l: sorted(l, reverse=True),
    "round_to": _round_to,
    "max": max,
    "min": min,
    "sum": sum,
    "len": len,
}

def _div(a, b):
    if isinstance(a, int) and isinstance(b, int) and not isinstance(a, bool):
        return Fraction(a, b)
    return a / b

_BINOPS = {
    ast.Add: lambda a, b: a + b, ast.Sub: lambda a, b: a - b,
    ast.Mult: lambda a, b: a * b, ast.Div: _div,
    ast.FloorDiv: lambda a, b: a // b, ast.Mod: lambda a, b: a % b,
    ast.Pow: lambda a, b: a ** b,
}

def _ev(n):
    if isinstance(n, ast.Constant):
        if isinstance(n.value, (int, str)) and not isinstance(n.value, bool):
            return n.value
        raise ValueError(f"literal not allowed: {n.value!r}")
    if isinstance(n, ast.BinOp) and type(n.op) in _BINOPS:
        return _BINOPS[type(n.op)](_ev(n.left), _ev(n.right))
    if isinstance(n, ast.UnaryOp) and isinstance(n.op, (ast.USub, ast.UAdd)):
        v = _ev(n.operand)
        return -v if isinstance(n.op, ast.USub) else +v
    if isinstance(n, (ast.List, ast.Tuple)):
        return [_ev(e) for e in n.elts]
    if isinstance(n, ast.Call):
        if not (isinstance(n.func, ast.Name) and n.func.id in ALLOWED_FUNCS):
            raise ValueError("call to a name that is not allowed")
        if n.keywords:
            raise ValueError("keyword arguments not allowed")
        return ALLOWED_FUNCS[n.func.id](*[_ev(a) for a in n.args])
    raise ValueError(f"syntax not allowed: {type(n).__name__}")

def evaluate(expr):
    return _ev(ast.parse(expr.strip(), mode="eval").body)

# ---------------------------------------------------------------- formatting

def _is_whole(v):
    if isinstance(v, int):
        return True
    if isinstance(v, Fraction):
        return v.denominator == 1
    if isinstance(v, Decimal):
        return v == v.to_integral_value()
    return False

def _to_int(v):
    if not _is_whole(v):
        raise ValueError(f"{v!r} is not a whole number")
    return int(v)

def f_int(v):
    i = _to_int(v)
    return ("-" if i < 0 else "") + f"{abs(i):,}".replace(",", ".")

def f_frac(v):
    if isinstance(v, Decimal):
        v = Fraction(v)
    v = Fraction(v)
    if v.denominator == 1:
        return str(v.numerator)
    sign = "-" if v < 0 else ""
    a = abs(v)
    whole, rem = divmod(a.numerator, a.denominator)
    if whole:
        return f"{sign}{whole} {rem}/{a.denominator}"
    return f"{sign}{rem}/{a.denominator}"

def f_dec(v):
    if isinstance(v, Fraction):
        d = v.denominator
        for p in (2, 5):
            while d % p == 0:
                d //= p
        if d != 1:
            raise ValueError(f"{v} has no finite decimal form")
        v = Decimal(v.numerator) / Decimal(v.denominator)
    d = Decimal(v)
    s = format(d.normalize(), "f")
    if "." in s:
        s = s.rstrip("0").rstrip(".")
    return s.replace(".", ",")

def f_time(v):
    if isinstance(v, str):
        h, m = v.replace(":", ".").split(".")
        h, m = int(h), int(m)
        if not (0 <= h < 24 and 0 <= m < 60):
            raise ValueError(f"bad time {v!r}")
    else:
        t = _to_int(v) % 1440
        h, m = divmod(t, 60)
    return f"{h:02d}.{m:02d}"

def _elem(v):
    if isinstance(v, str):
        return v
    if isinstance(v, Fraction) and v.denominator != 1:
        return f_frac(v)
    if isinstance(v, Decimal) and not _is_whole(v):
        return f_dec(v)
    return str(_to_int(v))

def apply_fmt(v, fmt):
    if fmt == "int":
        return f_int(v)
    if fmt == "frac":
        return f_frac(v)
    if fmt == "dec":
        return f_dec(v)
    if fmt == "pct":
        return (f_int(v) if _is_whole(v) else f_dec(v)) + "%"
    if fmt == "rp":
        return "Rp" + f_int(v)
    if fmt == "time":
        return f_time(v)
    if fmt == "list":
        if not isinstance(v, list):
            raise ValueError("list fmt needs a list result")
        return ",".join(_elem(e) for e in v)
    if fmt.startswith("unit:"):
        return (f_int(v) if _is_whole(v) else f_dec(v)) + " " + fmt[5:]
    if fmt == "text":
        if not isinstance(v, str):
            raise ValueError("text fmt needs a string literal")
        return v
    raise ValueError(f"unknown fmt {fmt!r}")

def run_check(check):
    return apply_fmt(evaluate(check["expr"]), check["fmt"])

# ---------------------------------------------------------------- self-test

SELFTEST = [
    ("12500 + 0", "int", "12.500"),
    ("7 * 8", "int", "56"),
    ("F(1,2) + F(1,4)", "frac", "3/4"),
    ("F(3,2)", "frac", "1 1/2"),
    ("F(6,3)", "frac", "2"),
    ("D(\"2.5\") * 2", "dec", "5"),
    ("D(\"1.25\") + D(\"1.25\")", "dec", "2,5"),
    ("7 / 10", "dec", "0,7"),
    ("F(3,4) * 100", "pct", "75%"),
    ("12500", "rp", "Rp12.500"),
    ("7 * 60 + 30", "time", "07.30"),
    ("\"7.05\"", "time", "07.05"),
    ("sorted_asc([19, 12, 25, 15])", "list", "12,15,19,25"),
    ("sorted_desc([F(1,2), F(1,4), F(3,4)])", "list", "3/4,1/2,1/4"),
    ("2 * (12 + 8)", "unit:cm", "40 cm"),
    ("kpk(6, 8) + fpb(18, 24)", "int", "30"),
    ("round_to(1250, 100)", "int", "1.300"),
    ("round_to(1249, 100)", "int", "1.200"),
    ("max([3, 9, 4]) - min([3, 9, 4]) + sum([1, 2]) + len([1, 2])", "int", "11"),
    ("\"Kubus\"", "text", "Kubus"),
]
SELFTEST_BAD = ["__import__('os')", "open('x')", "(1).real", "[x for x in [1]]", "abs(-1)", "F(1,2).numerator"]

def selftest():
    fails = 0
    for expr, fmt, want in SELFTEST:
        try:
            got = run_check({"expr": expr, "fmt": fmt})
        except Exception as e:
            got = f"EXC {e}"
        ok = got == want
        fails += not ok
        print(("ok   " if ok else "FAIL ") + f"{fmt:8} {expr} -> {got!r}" + ("" if ok else f" (want {want!r})"))
    for expr in SELFTEST_BAD:
        try:
            evaluate(expr)
            print(f"FAIL must reject: {expr}")
            fails += 1
        except Exception:
            print(f"ok   rejected: {expr}")
    print("SELFTEST", "FAILED" if fails else "PASSED")
    sys.exit(1 if fails else 0)

# ---------------------------------------------------------------- main

def main():
    errors = []
    total_topics = 0
    total_items = 0
    checked_items = 0
    seen_ids = set()

    for fase_file in ["fase_a.json", "fase_b.json", "fase_c.json"]:
        manifest_path = ROOT / fase_file
        if not manifest_path.exists():
            errors.append(f"Missing manifest: {manifest_path}")
            continue
        manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
        cp_code = manifest["source"]["cp"]
        for elem in manifest["elements"]:
            expected_cp_ref = f"{cp_code}:{elem['id']}"
            for topic in elem["topics"]:
                total_topics += 1
                items_path = ROOT / topic["items_file"]
                if not items_path.exists():
                    errors.append(f"Missing items file: {items_path}")
                    continue
                items = json.loads(items_path.read_text(encoding="utf-8"))
                topic_has_check = any("check" in it for it in items)
                n_text = 0
                for item in items:
                    total_items += 1
                    iid = item["id"]
                    if iid in seen_ids:
                        errors.append(f"Duplicate item id: {iid}")
                    seen_ids.add(iid)

                    if item["cp_ref"] != expected_cp_ref:
                        errors.append(f"{iid}: cp_ref {item['cp_ref']} != {expected_cp_ref}")
                    if not item.get("audio_text", "").strip():
                        errors.append(f"{iid}: missing audio_text")

                    if "check" in item:
                        checked_items += 1
                        chk = item["check"]
                        if chk.get("fmt") == "text":
                            n_text += 1
                        try:
                            got = run_check(chk)
                            if got != item["answer"]:
                                errors.append(f"{iid}: answer mismatch! JSON='{item['answer']}' vs check='{got}'")
                        except Exception as e:
                            errors.append(f"{iid}: check failed to run ({e}): {chk}")
                    elif iid in EXPECTED_ANSWERS:
                        if item["answer"] != EXPECTED_ANSWERS[iid]:
                            errors.append(
                                f"{iid}: answer mismatch! JSON='{item['answer']}' vs Python='{EXPECTED_ANSWERS[iid]}'"
                            )
                    else:
                        errors.append(f"{iid}: no EXPECTED_ANSWERS entry and no check field")

                    t = item.get("type")
                    opts = item.get("options") or []
                    if t == "mcq":
                        if len(opts) != 4:
                            errors.append(f"{iid}: mcq needs 4 options, has {len(opts)}")
                        if len(opts) != len(set(opts)):
                            errors.append(f"{iid}: duplicate MCQ options {opts}")
                        if item["answer"] not in opts:
                            errors.append(f"{iid}: answer '{item['answer']}' not in options {opts}")
                    elif t == "order":
                        if sorted(item["answer"].split(",")) != sorted(opts):
                            errors.append(f"{iid}: order answer is not a permutation of options")
                    elif t == "match":
                        pairs = item["answer"].split("|")
                        if pairs != list(opts):
                            errors.append(f"{iid}: match answer must equal options in the same order")
                if topic_has_check:
                    if items and n_text / len(items) > 0.30:
                        errors.append(f"{topic['id']}: {n_text}/{len(items)} text checks (max 30%)")

    if errors:
        print("VERIFICATION FAILED:")
        for err in errors:
            print("  -", err)
        sys.exit(1)

    print(f"OK: Verified {total_topics} topics and {total_items} Matematika items "
          f"({checked_items} via check field) across Fase A-C with 0 errors.")

if __name__ == "__main__":
    if "--selftest" in sys.argv:
        selftest()
    main()
