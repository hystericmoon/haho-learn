# -*- coding: utf-8 -*-
import json, random, re, os, sys
from data import POOLS, ORDERS, TRICKS
OUT = "/Users/hosnirachmani/Documents/Claude/haho-learn/app/src/main/assets/content/barab"
SRC = "9941/2025"
FA, FB, FC = 0x64E, 0x64F, 0x650
SHORT = [chr(0x64E), chr(0x64F), chr(0x650)]
LOOK = {"ب":"ت","ت":"ث","ث":"ب","ح":"خ","خ":"ج","ج":"ح","د":"ذ","ذ":"د","ر":"ز","ز":"ر","س":"ش","ش":"س","ص":"ض","ض":"ص","ع":"غ","غ":"ع","ف":"ق","ق":"ف"}
LOOK2 = {"ب":"ث","ت":"ب","ث":"ت","ح":"ج","خ":"ح","ج":"خ"}
AR = re.compile(r'[؀-ۿ][؀-ۿ\s]*')

def arabic_runs(t):
    return [m.group().strip() for m in AR.finditer(t) if m.group().strip()]

def harakat_variants(w, rnd, n=3):
    idx = [i for i,c in enumerate(w) if c in SHORT]
    cands = []
    for i in idx:
        for r in SHORT:
            if r != w[i]:
                cands.append(w[:i]+r+w[i+1:])
    rnd.shuffle(cands)
    out = []
    for c in cands:
        if c != w and c not in out: out.append(c)
        if len(out) == n: break
    return out if len(out) == n else None

def letter_variants(w, rnd, n=3):
    idx = [i for i,c in enumerate(w) if c in LOOK]
    cands = []
    for i in idx:
        for m in (LOOK, LOOK2):
            if w[i] in m:
                cands.append(w[:i]+m[w[i]]+w[i+1:])
    rnd.shuffle(cands)
    out = []
    for c in cands:
        if c != w and c not in out: out.append(c)
        if len(out) == n: break
    return out if len(out) == n else None

def pick_opts(ans, pool, rnd, key):
    others = [p for p in pool if p[key] != ans]
    rnd.shuffle(others)
    seen = {ans}; o = []
    for p in others:
        if p[key] not in seen:
            seen.add(p[key]); o.append(p[key])
        if len(o) == 3: break
    opts = o + [ans]
    rnd.shuffle(opts)
    return opts

def mk(tid, n, typ, prompt, audio, options, answer, hint, expl, d, latin, fase, force_ar_only=None):
    it = {
      "id": f"{tid}-q{n}", "skill_id": f"{tid}-s1",
      "cp_ref": f"{SRC}:arb-{fase}-{'komponen' if '-kom-' in tid else 'keterampilan'}",
      "type": typ, "prompt": prompt, "audio_text": audio, "audio_lang": "ar",
    }
    runs = arabic_runs(audio)
    it["audio_ar"] = " ، ".join(runs) if runs else ""
    it["latin"] = latin
    it.update({"options": options, "answer": answer, "hint": hint, "explanation": expl, "difficulty": d})
    return it

def join_opts(opts):
    return ", ".join(opts[:-1]) + ", atau " + opts[-1]

def build(tid):
    fase = tid.split("-")[1]
    rnd = random.Random(tid)
    pool = [dict(zip(("ar","lat","id"), l.split("|"))) for l in POOLS[tid].split("\n")]
    cands = {1: [], 2: [], 3: []}
    # T1 ar -> indo
    t1 = []
    for p in pool:
        opts = pick_opts(p["id"], pool, rnd, "id")
        pr = f"Apa arti tulisan Arab ini: {p['ar']}"
        au = f"Apa arti tulisan Arab ini: {p['ar']}. Pilih: {join_opts(opts)}."
        t1.append(("T1", pr, au, "mcq", opts, p["id"], f"Bacalah: {p['lat']}.", f"{p['ar']} ({p['lat']}) artinya {p['id']}.", 1, p["lat"]))
    # T2 indo -> ar
    t2 = []
    for p in pool:
        opts = pick_opts(p["ar"], pool, rnd, "ar")
        pr = f"Mana tulisan Arab untuk \"{p['id']}\"?"
        au = f"Mana tulisan Arab untuk {p['id']}? Pilih: {join_opts(opts)}."
        t2.append(("T2", pr, au, "mcq", opts, p["ar"], f"Dibaca: {p['lat']}.", f"{p['id']} dalam bahasa Arab: {p['ar']} ({p['lat']}).", 2, p["lat"]))
    # T3 match (single words only, up to 3 per set)
    short = [p for p in pool if len(p["ar"].split()) <= 2 and "؟" not in p["ar"]]
    rnd.shuffle(short)
    t3 = []
    for i in range(0, len(short)-2, 3):
        g = short[i:i+3]
        opts = [f"{p['ar']}={p['id']}" for p in g]
        pr = "Pasangkan tulisan Arab dengan artinya!"
        au = "Pasangkan tulisan Arab dengan artinya: " + ", ".join(p["ar"] for p in g) + "."
        t3.append(("T3", pr, au, "match", opts, "|".join(opts), "Cocokkan satu per satu. Dibaca: " + ", ".join(p["lat"] for p in g) + ".", "; ".join(f"{p['ar']} = {p['id']}" for p in g) + ".", 1, ", ".join(p["lat"] for p in g)))
    # T4 harakat / T5 letters
    t4 = []; t5 = []
    for p in pool:
        w = p["ar"]
        if len(w.split()) > 2: continue
        v = harakat_variants(w, rnd)
        if v:
            opts = v + [w]; rnd.shuffle(opts)
            pr = f"Mana tulisan Arab yang benar untuk \"{p['id']}\"? (dibaca: {p['lat']})"
            au = f"Mana tulisan Arab yang benar untuk {p['id']}? Dibaca {p['lat']}. Pilih: {join_opts(opts)}."
            t4.append(("T4", pr, au, "mcq", opts, w, "Perhatikan tanda baca (harakat) di atas dan di bawah huruf.", f"Tulisan yang benar: {w} ({p['lat']}). Harakat yang salah mengubah bunyi kata.", 3, p["lat"]))
        v = letter_variants(w, rnd)
        if v:
            opts = v + [w]; rnd.shuffle(opts)
            pr = f"Mana tulisan Arab yang benar untuk \"{p['id']}\"? Hati-hati huruf yang mirip."
            au = f"Mana tulisan Arab yang benar untuk {p['id']}? Hati-hati huruf yang mirip. Pilih: {join_opts(opts)}."
            t5.append(("T5", pr, au, "mcq", opts, w, "Hitung titik di atas dan di bawah huruf.", f"Tulisan yang benar: {w} ({p['lat']}). Jumlah dan letak titik membedakan huruf.", 3, p["lat"]))
    # orders
    to = []
    for toks, lat, ind in ORDERS.get(tid, []):
        if not lat: continue
        sh = toks[:]
        while sh == toks:
            rnd.shuffle(sh)
        pr = f"Susun kata-kata ini menjadi kalimat yang berarti: \"{ind}\""
        au = f"Susun kata menjadi kalimat yang berarti: {ind}. Kata-katanya: " + ", ".join(sh) + "."
        to.append(("TO", pr, au, "order", sh, ",".join(toks), f"Dibaca: {lat}.", f"Kalimat yang benar: {' '.join(toks)} ({lat}).", 3, lat))
    # hand tricks
    th = []
    for (p, ans, wr, lat, hint, expl, d) in TRICKS.get(tid, []):
        opts = wr + [ans]; rnd.shuffle(opts)
        au = p + " Pilih: " + join_opts(opts) + "."
        th.append(("TH", p, au, "mcq", opts, ans, hint, expl, d, lat))
    # selection: 12/12/6
    quota = {1: 12, 2: 12, 3: 6}
    chosen = []
    def take(lst, level):
        for c in lst:
            if quota[level] > 0 and c[8] == level and c not in chosen and not any(x[1] == c[1] for x in chosen):
                chosen.append(c); quota[level] -= 1
    for lv in (1,2,3): take(th, lv)
    for lv in (1,2,3): take(to, lv)
    # d1: T1 + T3 interleaved
    r1 = [x for pair in zip(t3 + [None]*20, t1) for x in pair if x]
    take(r1 + t1, 1)
    take(t2, 2)
    rest3 = []
    for a, b in zip(t4, t5): rest3 += [a, b]
    rest3 += t4[len(t5):] + t5[len(t4):]
    take(rest3, 3)
    # fill any shortage from leftover
    allc = t1 + t2 + t4 + t5 + t3
    for lv in (2, 1, 3):
        take([c for c in allc], lv)
    total = sum(1 for _ in chosen)
    if total < 30:
        for c in allc + rest3:
            if total >= 30: break
            if c not in chosen and not any(x[1] == c[1] for x in chosen):
                chosen.append(c); total += 1
    rnd.shuffle(chosen)
    chosen = chosen[:30]
    items = []
    for n, c in enumerate(chosen, 1):
        _, pr, au, typ, opts, ans, hint, expl, d, lat = c
        items.append(mk(tid, n, typ, pr, au, opts, ans, hint, expl, d, lat, fase))
    return items

# ---------------- structure ----------------
TOPICS = {
 "A": {
  "komponen": ("Komponen Bahasa", "Mengenali bunyi dan kosakata tentang perkenalan, keluargaku, rumahku, madrasahku, dengan pola kalimat di antaranya: مَا اسْمُكَ؟ ، اِسْمِيْ ... ، مَنْ هُوَ؟ ، مَنْ هِيَ؟ ، هٰذَا بَيْتٌ ، هٰذِهِ مَدْرَسَةٌ; serta mengenali bunyi dan kosakata tentang hobiku, nama-nama buah, warna-warna, alat transportasi, pemandangan alam, dengan pola kalimat di antaranya: مَا هِوَايَتُكَ؟ ، مَا ذٰلِكَ؟ ، مَا تِلْكَ؟ ، سَيَّارَةٌ تِلْكَ ، بَحْرٌ ذٰلِكَ.", [
    ("arb-A-kom-01","Salam dan Perkenalan",1,"Mengenali sapaan, kata ganti, dan pertanyaan nama (مَا اسْمُكَ؟ / مَنْ هُوَ؟)"),
    ("arb-A-kom-02","Keluargaku",1,"Mengenali nama anggota keluarga dan pola مَنْ هُوَ؟ / مَنْ هِيَ؟"),
    ("arb-A-kom-03","Rumahku dan Madrasahku",1,"Mengenali benda di rumah dan di kelas dengan هٰذَا / هٰذِهِ"),
    ("arb-A-kom-04","Hobi, Buah, dan Warna",2,"Mengenali hobi, nama buah, dan warna dalam bahasa Arab"),
    ("arb-A-kom-05","Alat Transportasi dan Alam",2,"Mengenali alat transportasi dan pemandangan alam dengan ذٰلِكَ / تِلْكَ"),
  ]),
  "keterampilan": ("Keterampilan Bahasa", "Menerapkan keterampilan berbahasa yang meliputi kegiatan menyimak, berbicara, membaca, memirsa, menulis, dan mempresentasikan.", [
    ("arb-A-ket-01","Dengar dan Baca Kalimat Sederhana",2,"Menyimak dan membaca kalimat Arab yang sangat sederhana"),
  ]),
 },
 "B": {
  "komponen": ("Komponen Bahasa", "Mengidentifikasi kalimat sapaan dan pertanyaan tentang materi pelajaran, nama-nama binatang, penyakit, olahraga, teman-temanku, taman, dengan pola kalimat di antaranya: مَا دَرْسُنَا الْآنَ؟ ، مَا ذٰلِكَ؟ ، مَا تِلْكَ؟ ، مَا الَّذِيْ أَصَابَكَ؟ ، مَاذَا تُحِبُّ؟; serta mengidentifikasi kalimat sapaan dan pertanyaan tentang alamat, profesi, cita-citaku, di rumah, anggota keluarga, cinta Indonesia, dengan pola kalimat di antaranya: مِنْ أَيْنَ أَنْتَ؟ ، مَا مِهْنَتُكَ؟ ، أُرِيْدُ أَنْ أَكُوْنَ ... ، هَلْ أَنْتَ إِنْدُوْنِيْسِيٌّ؟", [
    ("arb-B-kom-01","Pelajaran dan Binatang",3,"Mengidentifikasi nama pelajaran dan binatang dengan ذٰلِكَ / تِلْكَ"),
    ("arb-B-kom-02","Sakit dan Olahraga",3,"Mengidentifikasi nama penyakit ringan dan olahraga serta pola أُحِبُّ / أَصَابَنِي"),
    ("arb-B-kom-03","Alamat dan Pekerjaan",4,"Mengidentifikasi pertanyaan tentang asal, alamat, pekerjaan, dan cita-cita"),
  ]),
  "keterampilan": ("Keterampilan Bahasa", "Menerapkan keterampilan berbahasa yang meliputi kegiatan menyimak, berbicara, membaca, memirsa, menulis, mempresentasikan.", [
    ("arb-B-ket-01","Teman, Keluarga, dan Taman",4,"Menyimak dan berbicara tentang teman, taman, dan pertanyaan ya atau tidak"),
  ]),
 },
 "C": {
  "komponen": ("Komponen Bahasa", "Mengidentifikasi informasi dan bacaan sederhana tentang anggota tubuh, kebun binatang, di ruang tamu dan di ruang belajar, di perpustakaan, di kantin, dengan pola kalimat di antaranya: هٰذَا أُذُنٌ ، أَنَا أَسْمَعُ بِالْأُذُنِ ، هَلْ أَنْتَ جَوْعَانُ؟; serta mengidentifikasi informasi dan bacaan sederhana tentang jam, saya suka bahasa Arab, saya suka kegiatan liburan, piknik, dengan pola kalimat di antaranya: كَمِ السَّاعَةُ الْآنَ؟ ، أَذْهَبُ إِلَى الْمَدْرَسَةِ ، كَيْفَ قَضَيْتِ الْعُطْلَةَ؟", [
    ("arb-C-kom-01","Anggota Tubuh dan Kebun Binatang",5,"Mengidentifikasi anggota tubuh, hewan kebun binatang, dan fungsi indra"),
    ("arb-C-kom-02","Jam dan Kegiatan Sehari-hari",6,"Mengidentifikasi cara menyebut jam dan kata kerja kegiatan sehari-hari"),
  ]),
  "keterampilan": ("Keterampilan Bahasa", "Menerapkan keterampilan berbahasa yang meliputi kegiatan menyimak, berbicara, membaca, memirsa, menulis, dan mempresentasikan.", [
    ("arb-C-ket-01","Hiwar: Di Perpustakaan dan Kantin",5,"Membaca dan memahami hiwar (percakapan) pendek tentang perpustakaan dan kantin"),
    ("arb-C-ket-02","Hiwar: Cerita Liburan",6,"Membaca dan memahami hiwar (percakapan) pendek tentang liburan"),
  ]),
 },
}
READ = {"arb-C-ket-01", "arb-C-ket-02"}

def main():
    os.makedirs(OUT + "/items", exist_ok=True)
    counts = {}
    for fase, els in TOPICS.items():
        elements = []; order = 0
        for ek, (ename, cp, topics) in els.items():
            tl = []
            for tid, title, kelas, desc in topics:
                order += 1
                act = "read" if tid in READ else "drill"
                tl.append({"id": tid, "title": title, "kelas": kelas, "order": order,
                           "skills": [{"id": f"{tid}-s1", "desc": desc, "activity_type": act}],
                           "items_file": f"items/{tid}.json"})
                if tid not in READ:
                    items = build(tid)
                    counts[tid] = len(items)
                    json.dump(items, open(f"{OUT}/items/{tid}.json", "w", encoding="utf8"), ensure_ascii=False, indent=2)
            elements.append({"id": f"arb-{fase}-{ek}", "name": ename, "cp_text": cp, "topics": tl})
        doc = {"subject": "barab", "fase": fase,
               "source": {"cp": SRC, "book": "Bahasa Arab MI: CP Kemenag (Kepdirjen Pendis 9941/2025), bahan disusun sendiri untuk Haho Learn"},
               "elements": elements}
        json.dump(doc, open(f"{OUT}/fase_{fase.lower()}.json", "w", encoding="utf8"), ensure_ascii=False, indent=2)
    print(counts)
main()
