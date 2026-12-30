"""Outlines of the logo letters and their cushion, no sharp corners -> title.json. Needs shapely and fonttools."""
import json
from fontTools.ttLib import TTFont
from fontTools.pens.recordingPen import DecomposingRecordingPen
from shapely.geometry import Polygon
from shapely.affinity import affine_transform
from shapely.ops import unary_union
# letter boxes measured on docs/promo/clay_haho_logo.webp, enlarged 3 times: left, right, top, bottom
T = [('H', 385, 617, 150, 437), ('a', 643, 845, 228, 440), ('h', 873, 1072, 140, 437), ('o', 1095, 1305, 226, 441), ('L', 332, 526, 470, 757), ('e', 540, 738, 547, 761), ('a', 754, 954, 547, 759), ('r', 984, 1132, 547, 757), ('n', 1151, 1352, 547, 757)]
K, FAT, CUSH = 6.6 / 750, .13, .3   # units per pixel, round edge of the letters, of the cushion
f = TTFont('font/fredoka.ttf'); gs, cm = f.getGlyphSet(), f.getBestCmap()
def glyph(ch):
    pen = DecomposingRecordingPen(gs); gs[cm[ord(ch)]].draw(pen); rings, cur, p = [], [], None
    for op, a in pen.value:
        if op == 'moveTo': cur = [a[0]]; p = a[0]
        elif op == 'lineTo': cur.append(a[0]); p = a[0]
        elif op in ('qCurveTo', 'curveTo'):
            pts = list(a)
            if op == 'qCurveTo':
                segs = [(pts[i], pts[i + 1] if i + 2 == len(pts) else ((pts[i][0] + pts[i + 1][0]) / 2, (pts[i][1] + pts[i + 1][1]) / 2)) for i in range(len(pts) - 1)]
                for c, e in segs:
                    for j in range(1, 13): t = j / 12; cur.append(tuple((1 - t) ** 2 * p[q] + 2 * t * (1 - t) * c[q] + t * t * e[q] for q in (0, 1)))
                    p = e
            else:
                b, c, e = pts
                for j in range(1, 17): t = j / 16; cur.append(tuple((1 - t) ** 3 * p[q] + 3 * t * (1 - t) ** 2 * b[q] + 3 * t * t * (1 - t) * c[q] + t ** 3 * e[q] for q in (0, 1)))
                p = e
        elif op in ('closePath', 'endPath'): rings.append(cur)
    g = Polygon()
    for r in sorted((Polygon(r).buffer(0) for r in rings), key=lambda r: -r.area): g = g.symmetric_difference(r) if g.contains(r.representative_point()) else g.union(r)
    return g
rnd = lambda g, r: g.buffer(r, 24).buffer(-2 * r, 24).buffer(r, 24)          # closing + opening: no corner tighter than r
def out(g):
    g = g.simplify(.0015); g = max(g.geoms, key=lambda x: x.area) if g.geom_type != 'Polygon' else g
    even = lambda r: [list(r.interpolate(i / n, True).coords[0]) for n in [max(24, int(r.length / .03))] for i in range(n)]
    return [even(g.exterior)] + [even(i) for i in g.interiors if Polygon(i).area > .004]
letters = []
for ch, x0, x1, z0, z1 in T:
    g = glyph(ch); a, b, c, d = g.bounds; w, h = (x1 - x0) * K - 2 * FAT, (z1 - z0) * K - 2 * FAT; sx, sy = w / (c - a), h / (d - b)
    letters.append(affine_transform(g, [sx, 0, 0, sy, (x0 - 840) * K + FAT - a * sx, (450 - z1) * K + FAT - b * sy]))
pad = unary_union([g.buffer(FAT + .53, 32) for g in letters]); pad = Polygon(pad.buffer(.35, 32).buffer(-.35, 32).exterior).buffer(-CUSH, 32).buffer(-.12, 32).buffer(.12, 32)
json.dump(dict(fat=FAT, cush=CUSH, letters=[out(rnd(g, .035)) for g in letters], pad=out(pad)), open('title.json', 'w'))
print([len(out(rnd(g, .035))) for g in letters], pad.bounds, len(out(pad)))
