"""The story of the film: writes film.resolved.json from the app's own boxes and the rendered pop-outs."""
import json, re, math, os, sys
import numpy as np
H = os.path.dirname(os.path.abspath(__file__)); P = lambda *a: os.path.join(H, *a)
SW = 7.1; SH = SW * 2340 / 1080; PH = SH / 2 + .25
SC = json.load(open(P('scenes.json'))); YAW = dict(beach=-9, learn=9, studio=-8, ngaji=7, stiker=-8, ortu=8, end=None); LI = dict(beach='day', learn='day', studio='day2', ngaji='dusk', stiker='day', ortu='day2', end='day')
def nodes(s): return [(list(map(int, m.group(1).split(','))), m.group(2)) for m in (re.match(r'\[([-\d,]+)\] ?(.*)', l) for l in open(P('nodes411', s + '.txt'))) if m]
def B(shot, key): # a box by tag, text or label
    for b, t in nodes(shot):
        if key in [x.strip().removeprefix('tag=').removeprefix('cd=') for x in t.split('|')]: return b
    raise SystemExit(f'no {key!r} in {shot}')
def mid(b): return [b[0] + b[2] / 2, b[1] + b[3] / 2]
def Rm(rx, rz): rx, rz = map(math.radians, (rx, rz)); return np.array([[math.cos(rz), -math.sin(rz), 0], [math.sin(rz), math.cos(rz), 0], [0, 0, 1]]) @ np.array([[1, 0, 0], [0, math.cos(rx), -math.sin(rx)], [0, math.sin(rx), math.cos(rx)]])
def on(scene, x, y, out=0): return np.array([0, 0, PH]) + Rm(-5, YAW[SC[scene]['set']]) @ np.array([(x / 1080 - .5) * SW, -.46 - out, (.5 - y / 2340) * SH])
def J(i): p = P('out', f'pop_{i}.json'); return json.load(open(p)) if os.path.exists(p) else None
S = []; cur = None
def scene(i, n, cap): global cur; cur = dict(id=i, set=SC[i]['set'], light=LI[SC[i]['set']], len=n, cap=cap, ui=[], taps=[], pops=[], sfx=[]); S.append(cur)
def ui(t, img=None, **k): cur['ui'].append(dict(t=t, **({'img': img} if img else {}), **k))
def tap(t, b, press=True): x, y = mid(b) if len(b) == 4 else b; cur['taps'].append(dict(t=t, x=x, y=y)); (press and len(b) == 4) and ui(t, press=b)
def pop(i, t, frm, **k): cur['pops'].append(dict(id=k.pop('id', i), src=i, t=t, **{'from': mid(frm) if len(frm) == 4 else frm}, **k))
def put(i, t, frm, px, py, lift, **k): pop(i, t, frm, at=list(on(cur['id'], px, py, lift)), **k)
def sfx(t, name, gain=1): cur['sfx'].append(dict(t=t, name=name, gain=gain))
def follow(i, t, strokes, lift=.25, tipoff=(0, 0), after=.5): # pencil or brush whose tip runs along the strokes
    j = J(i); rows = []
    if not j: return
    if i == 'brush': tipoff = (.48 * j['w'], .44 * j['h'])
    r, u, a = (np.array(j[k]) for k in ('right', 'up', 'anchor')); f = np.cross(r, u)
    def row(tt, x, y, l, s=1): d = on(cur['id'], x, y, l) - a; rows.append([round(tt, 3), *(round(float(d @ e), 4) for e in (r, u, f)), s, 0]); rows[-1][1] += tipoff[0]; rows[-1][2] += tipoff[1]
    x, y = strokes[0]['pts'][0]; row(t + strokes[0]['t0'] - .7, x + 300, y + 250, 5, .4); row(t + strokes[0]['t0'] - .15, x, y, 1.0)
    for s in strokes:
        p = np.array(s['pts'], float); L = np.r_[0, np.cumsum(np.hypot(*np.diff(p, axis=0).T))]; n = max(3, int(s['d'] / .08)); row(t + s['t0'] - .06, *p[0], .5) if s is not strokes[0] else None
        for q in range(n + 1): v = q / n; row(t + s['t0'] + s['d'] * v, np.interp(v * L[-1], L, p[:, 0]), np.interp(v * L[-1], L, p[:, 1]), lift)
        row(t + s['t0'] + s['d'] + .05, *p[-1], .7)
    x, y = strokes[-1]['pts'][-1]; row(t + strokes[-1]['t0'] + strokes[-1]['d'] + after, x + 230, y + 160, 3.0)
    k = 0
    while k < len(rows) - 1: # quick strokes: no lift between them, time must never run backwards
        if rows[k + 1][0] <= rows[k][0]: del rows[k:k + 2]; k = max(0, k - 1)
        else: k += 1
    cur['pops'].append(dict(id=i, src=i, t=rows[0][0], **{'from': [x, y]}, path=rows))
def wave(y, up): return [[150, y], [190, y + 18], [235, y + 5], [290, y - 72], [328, y - 100], [370, y - 72], [430, y + 5], [470, y + 18], [512, y + 5], [570, y - 72], [610, y - 100], [650, y - 72], [710, y + 5], [752, y + 18], [795, y + 5], [850, y - 72], [893, y - 100], [930, y - 82], [962, y - 45]]
def dia(cx, cy): return [[cx, cy - 78], [cx + 58, cy], [cx, cy + 78], [cx - 58, cy], [cx, cy - 78]]
def star(t, frm, px, py, k=1, lift=3, i=0): put('star', t, frm, px, py, lift, k=k, fps=13 + 2 * i, id=f'{cur["id"]}_star{i}')

scene('logo', 4.8, 'Belajar seru setiap hari'); ui(0, 'pembuka'); pop('ball', .7, [250, 1270]); pop('boat', 1.05, [540, 1270], float=.18); pop('candy', 1.4, [820, 1270]); sfx(1.05, 'splash', .6)
scene('kelas', 4.6, 'Pilih kelasmu, 1–6'); ui(0, 'kelas-0', slide=.45); b = B('kelas-0', 'grade_tile_3'); tap(1.7, b); ui(1.75, 'kelas-3'); pop('tile3', 1.95, b); pop('books', 2.3, b); sfx(1.8, 'star', .6)
scene('misi', 5.2, 'Misi baru tiap hari'); ui(0, 'home', slide=.45); pop('cloud1', .7, [200, 900]); pop('cloud2', .9, [860, 940]); pop('plane', 1.2, [650, 700]); b = B('home', 'daily_mission_cta'); tap(2.0, b); cur['pops'].append(dict(id='misi_boat', src='boat', t=2.2, **{'from': [540, 1250]}, at=list(on('misi', 540, 1250, 0)), path=[[2.2, 0, 0, .3, .12, 0], [2.7, .1, .9, 2.5, .7, -4], [3.3, -.4, .2, 4.5, 1.05, 3], [4.0, .3, -.6, 6, 1.2, -3], [4.7, 2.6, -.9, 7.5, 1.35, 2], [5.2, 7.5, -1.0, 9, 1.5, 0]], out=9)); sfx(2.3, 'splash')
scene('peta', 5.0, 'Jelajahi peta Nusantara'); ui(0, 'peta', slide=.45); pop('map', .8, [160, 270])
for i, (k, x, y, t) in enumerate((('adventure_stop_1', 90, 1120, 1.6), ('adventure_stop_1', 960, 1250, 1.85), ('adventure_stop_2', 60, 1600, 2.4), ('adventure_stop_2', 990, 1720, 2.65))): star(t, [122, B('peta', k)[1] + 100], x, y, .62, 2.6, i)
sfx(1.6, 'star', .7); sfx(2.4, 'star', .7)
scene('pelajaran', 6.2, 'Banyak pelajaran seru'); ui(0, 'pelajaran-semua')
for n, (i, k) in enumerate((('s_math', 'Matematika'), ('s_bindo', 'B. Indonesia'), ('s_ipas', 'IPAS'), ('s_panca', 'Pancasila'), ('s_seni', 'Seni Rupa'), ('s_eng', 'B. Inggris'))): b = B('pelajaran-semua', k); pop(i, .6 + n * .3, [b[0] + b[2] / 2, b[1] - 130], out=2.7 + n * .05)
ui(2.6, 'pelajaran-semua-2', fade=.35)
for n, (i, k) in enumerate((('s_arab', 'Bahasa Arab'), ('s_pai', 'PAI'), ('s_jepang', 'B. Jepang'))): b = B('pelajaran-semua-2', k); pop(i, 3.0 + n * .3, [b[0] + b[2] / 2, b[1] - 130])
scene('quiz', 6.6, 'Jawab, langsung tahu'); ui(0, 'quiz-0', slide=.45); b = B('quiz-0', 'mcq_option_0'); tap(1.7, b); ui(1.76, 'quiz-1', fade=.12); b2 = B('quiz-1', 'check_answer_button'); tap(3.1, b2); ui(3.2, 'quiz-2', fade=.18); sfx(3.2, 'correct')
for i, (x, y, k) in enumerate(((60, 820, .95), (1010, 700, 1.1), (330, 420, .7), (760, 330, .8), (1040, 1450, .8), (40, 1500, .7))): star(3.35 + i * .09, b, x, y, k, 3 + i % 3, i)
sfx(3.5, 'star')
scene('cerita', 5.4, 'Dengar cerita, lalu jawab'); ui(0, 'cerita-0', slide=.45); pop('book', .8, [540, 520]); b = B('cerita-0', 'Dengarkan'); pop('dengar', 1.3, b, out=3.0); sfx(1.5, 'ting', .6); q = [i for i in ('mcq_option_0', 'Mainan') if any(i in t for _, t in nodes('cerita-0'))]; b = B('cerita-0', q[0]); tap(3.5, b); ui(3.56, 'cerita-1', fade=.12)
scene('pancasila', 5.4, 'Belajar memilih yang baik'); ui(0, 'pancasila-atas', slide=.45); pop('shield', .8, [540, 600]); ui(1.7, 'pancasila-0', fade=.35); tap(3.0, mid(B('pancasila-0', 'Pilihan 1')) and [540, mid(B('pancasila-0', 'Pilihan 1'))[1]]); ui(3.08, 'pancasila-1', fade=.25); sfx(3.1, 'correct', .7)
scene('seni', 6.0, 'Gambar pola batik'); ui(0, 'seni-0', slide=.45); pop('palette', .7, [700, 2000])
W = [dict(pts=wave(858, 1), t0=0, d=1.0)] + [dict(pts=dia(186 + 177 * i, 1150), t0=1.2 + i * .3, d=.26) for i in range(5)] + [dict(pts=wave(1826, 1), t0=2.95, d=1.0)]
ui(1.2, 'seni-1', trace=dict(strokes=W, width=52)); follow('brush', 1.2, W, .35, after=.6); sfx(5.2, 'star', .6)
scene('kartu', 5.2, 'Balik kartu hafalan'); ui(0, 'kartu-0'); pop('cards', .7, [540, 600]); tap(2.2, B('kartu-0', 'flashcard_flip_btn')); ui(2.3, 'kartu-1', flip=dict(box=B('kartu-0', 'flashcard_card'), d=.7)); star(3.2, [540, 1270], 90, 700, .8, 3, 0); star(3.35, [540, 1270], 990, 1830, .8, 3.4, 1); sfx(3.2, 'correct', .7)
scene('tulis', 6.4, 'Tulis huruf dengan jari'); ui(0, 'tulis-0', slide=.45)
A = [dict(pts=[[400, 1355], [341, 1523]], t0=0, d=.55), dict(pts=[[433, 1355], [463, 1395], [492, 1523]], t0=.75, d=.55), dict(pts=[[411, 1476], [480, 1480]], t0=1.5, d=.35)] # these follow the strokes drawn in tulis-1/2.png
a = [dict(pts=[[682, 1366], [656, 1364], [610, 1382], [577, 1415], [570, 1445], [580, 1485], [615, 1515], [657, 1524], [700, 1514], [735, 1485], [747, 1440]], t0=2.1, d=1.0), dict(pts=[[717, 1388], [740, 1412], [748, 1450], [746, 1521]], t0=3.3, d=.5)]
ui(1.2, 'tulis-1', trace=dict(strokes=A, width=46)); ui(3.2, 'tulis-2', trace=dict(strokes=[{**s, 't0': s['t0'] - 2.0} for s in a], width=46)); follow('pencil', 1.2, A + a, .1); sfx(5.1, 'correct', .7)
scene('eja', 5.2, 'Dengar, lalu rekam'); ui(0, 'eja-0', slide=.45); tap(1.3, B('eja-0', 'speaking_listen_btn')); sfx(1.5, 'ting', .6); tap(2.7, B('eja-0', 'speaking_record_btn')); pop('mic', 2.8, B('eja-0', 'speaking_record_btn'), float=.2)
scene('bareng', 4.6, 'Main bareng Ayah Bunda'); ui(0, 'bareng', slide=.45); pop('puzzle', .9, [540, 900]); star(1.4, [540, 900], 110, 1560, .8, 3, 0)
scene('qaidah', 6.2, 'Mengaji, pelan-pelan'); ui(0, 'qaidah-0'); b = B('qaidah-0', 'mengaji_tile_0_0'); pop('quran', .9, [300, 250]); tap(2.4, b); ui(2.5, 'qaidah-1', fade=.3); pop('alif', 2.8, b)
scene('juz', 6.6, 'Susun ayat Juz 30'); ui(0, 'juz-0', slide=.6); b = B('juz-0', 'juz30_word_block_2'); tap(2.0, b, False); to = B('juz-0', 'juz30_blank_slot_2'); ui(2.1, 'juz-1', move=dict(box=[b[0], b[1], b[2], 160], to=[to[0], to[1] + 6, to[2], to[3] - 12], d=1.1)); pop('moon', 3.7, mid(to), fps=6); sfx(3.4, 'correct', .7)
scene('stiker', 5.2, 'Kumpulkan stiker'); ui(0, 'stiker')
for n, i in enumerate(('k_pinisi', 'k_istiqlal', 'k_monas', 'k_klepon', 'k_gadang', 'k_batik')): pop(i, .7 + n * .28, [[300, 1250], [780, 1250], [300, 1700], [780, 1700], [780, 1250], [300, 1700]][n]); sfx(.75 + n * .28, 'sticker', .5)
scene('papan', 5.2, 'Hias papan stikermu'); ui(0, 'papan-0', slide=.45); cur['pops'].append(dict(id='p_pinisi', src='p_pinisi', t=1.3, **{'from': [220, 2150]}, path=[[1.3, -2.1, -5.6, -2.2, .3, 0], [1.8, -1.2, -3.0, .8, 1.0, -10], [2.5, .3, .5, 1.2, 1.12, 8], [3.0, 0, 0, .3, 1.0, 0], [3.25, 0, 0, -2.2, .62, 0], [3.4, 0, 0, -2.35, .55, 0]], out=3.4)); tap(1.3, [220, 2150]); ui(3.35, 'papan-1', fade=.1); sfx(3.3, 'sticker')
scene('pin', 4.4, 'Area orang tua, pakai PIN'); ui(0, 'pin-0'); pop('lock', .6, [540, 560])
for n, k in enumerate((2, 5, 8, 0)): tap(1.2 + n * .55, B('pin-0', f'pin_key_{k}'))
ui(1.85, 'pin-2'); ui(2.35, 'pin-3')
scene('pantau', 5.8, 'Ayah Bunda ikut pantau'); ui(0, 'ortu-ringkasan-1', slide=.45); ui(2.3, 'ortu-ringkasan-2', fade=.35); pop('report', 2.7, [540, 900], out=9); pop('cert', 3.4, B('ortu-ringkasan-2', 'Sertifikat'), out=9)
scene('kurikulum', 5.6, 'Pilih pelajaran tambahan'); ui(0, 'ortu-kurikulum-1', slide=.45); ba = B('ortu-kurikulum-1', 'Bahasa Arab SD (KMA)'); bj = B('ortu-kurikulum-1', 'Bahasa Jepang Dasar SD'); cur['_sw'] = [ba, bj]
scene('latihan', 5.0, 'Atur jumlah soal'); ui(0, 'ortu-atur-latihan-a', slide=.45); b = B('ortu-atur-latihan-a', '10 soal'); tap(1.7, b); ui(1.76, 'ortu-atur-latihan-b', fade=.12); pop('soal', 2.1, [540, 750], out=9)
scene('profil', 4.8, 'Atur profil kakak-adik'); ui(0, 'ortu-atur-2', slide=.45); tap(1.6, B('ortu-atur-2', 'Kelola Profil Anak'), False); pop('row1', 1.8, B('ortu-atur-2', 'Kelola Profil Anak'), out=9); pop('row2', 2.15, B('ortu-atur-2', 'Ubah Kelas Belajar'), out=9); pop('row3', 2.5, B('ortu-atur-2', 'Ubah PIN Orang Tua'), out=9)
scene('end', 6.4, 'Gratis, bisa tanpa internet'); cur['pops'].append(dict(id='boatsea', src='boatsea', t=0, **{'from': [0, 0]}, path=[[0, -20, 8.6, 0, .55, 0], [6.4, 13, 8.6, 0, .55, 0]], out=9, behind=1)); sfx(.6, 'splash', .5)
for i, (x, z, t) in enumerate(((-4.2, 10.2, 1.2), (4.4, 9.6, 1.45), (-3.0, 7.2, 1.7), (4.9, 6.2, 1.95))): pop('star2', t, [540, 1170], at=[x, -3, z], k=.75, fps=1.7 + .15 * i, swing=50, id=f'end_star{i}', out=9)
sfx(1.2, 'star')

c = next(s for s in S if s['id'] == 'kurikulum'); (ba, bj) = c.pop('_sw'); cur = c # two switches flip on, one after the other
sx = 940; tap(1.6, [sx, ba[1] + 60]); tap(2.9, [sx, bj[1] + 60])
split = bj[1] - 40; ui(1.68, 'ortu-kurikulum-2', wipe=dict(box=[0, 0, 1080, split], dir='y', d=.12)); ui(2.98, 'ortu-kurikulum-2', fade=.15); pop('o_arab', 1.85, [120, ba[1] + 60]); pop('o_jepang', 3.15, [120, bj[1] + 60]); sfx(1.7, 'pop', .7); sfx(3.0, 'pop', .7)
for s in S: s['ui'].sort(key=lambda o: o['t'])
miss = sorted({p['src'] for s in S for p in s['pops'] if not J(p['src'])})
json.dump(dict(scenes=S), open(P('film.resolved.json'), 'w'), ensure_ascii=False, indent=1); print(len(S), 'scenes', round(sum(s['len'] for s in S), 1), 's; pictures still missing:', miss)
