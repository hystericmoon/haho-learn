"""Shared spoken-text converter for the Matematika generators (audio_text).

Turns a written prompt into natural spoken Indonesian: no symbols, numbers as words.
"""
import re

_S = ["nol", "satu", "dua", "tiga", "empat", "lima", "enam", "tujuh", "delapan", "sembilan"]


def words(n):
    n = int(n)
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
    if n < 1000:
        h, rest = divmod(n, 100)
        head = "seratus" if h == 1 else _S[h] + " ratus"
        return head + (" " + words(rest) if rest else "")
    if n < 1_000_000:
        k, rest = divmod(n, 1000)
        head = "seribu" if k == 1 else words(k) + " ribu"
        return head + (" " + words(rest) if rest else "")
    if n < 1_000_000_000:
        m, rest = divmod(n, 1_000_000)
        return words(m) + " juta" + (" " + words(rest) if rest else "")
    raise ValueError(n)


_UNITS = [("cm²", "sentimeter persegi"), ("cm³", "sentimeter kubik"), ("dm³", "desimeter kubik"),
          ("m²", "meter persegi"), ("m³", "meter kubik"), ("cm", "sentimeter"), ("dm", "desimeter"),
          ("km", "kilometer"), ("kg", "kilogram"), ("mg", "miligram"), ("ha", "hektare"),
          ("ml", "mililiter"), ("g", "gram"), ("m", "meter")]
_NUM = r"\d{1,3}(?:\.\d{3})+|\d+"


def _num(m):
    return words(m.group(0).replace(".", ""))


def _dec(m):
    whole, frac = m.group(1), m.group(2)
    return words(whole.replace(".", "")) + " koma " + " ".join(_S[int(c)] for c in frac)


def _time(m):
    h, mi = int(m.group(1)), int(m.group(2))
    return words(h) + (" " + words(mi) if mi else "")


def say(p):
    s = p
    s = re.sub(r"Rp(\d[\d.]*\d|\d)", lambda m: m.group(1) + " rupiah", s)
    s = re.sub(r"\b([01]?\d|2[0-3])\.([0-5]\d)\b(?!\.\d)", _time, s)
    s = re.sub(r"(?:\?|\.\.\.)/(\d+)", r"titik-titik per \1", s)
    s = re.sub(r"(\d+)/(?:\?|\.\.\.)", r"\1 per titik-titik", s)
    s = re.sub(r"(\d+) (\d+)/(\d+)", lambda m: f"{m.group(1)} dan {m.group(2)} per {m.group(3)}", s)
    s = re.sub(r"(\d+)/(\d+)", r"\1 per \2", s)
    s = re.sub(r"(?<=\d) : (?=\d)", " banding ", s)
    for a, b in (("+", " ditambah "), ("−", " dikurangi "), (" - ", " dikurangi "), ("×", " dikali "),
                 ("÷", " dibagi "), (" : ", " dibagi "), ("=", " sama dengan "), ("≈", " kira-kira "),
                 ("<", " lebih kecil dari "), (">", " lebih besar dari "), ("→", " ke "),
                 ("%", " persen"), ("°", " derajat"), ("[?]", " titik-titik "), ("...", " titik-titik ")):
        s = s.replace(a, b)
    for a, b in _UNITS[:5]:
        s = s.replace(a, " " + b)
    for a, b in _UNITS:
        s = re.sub(r"(?<=\d) ?" + re.escape(a) + r"(?![\w²³])", " " + b, s)
        s = re.sub(r"(titik-titik|satuan:|dalam)\s+" + re.escape(a) + r"(?![\w²³])", lambda m, b=b: m.group(1) + " " + b, s)
    s = re.sub(r"(\d+(?:\.\d{3})*),(\d+)", _dec, s)
    s = re.sub(r"(?<![\w,])(?:" + _NUM + r")(?![\w])", _num, s)
    s = re.sub(r"\s+", " ", s).strip()
    s = s.replace(" x ", " dikali ")
    s = re.sub(r"\s+([,.?!:;)])", r"\1", s)
    s = re.sub(r"\(\s+", "(", s)
    return re.sub(r"(^|[.?!] )([a-z])", lambda m: m.group(1) + m.group(2).upper(), s)
