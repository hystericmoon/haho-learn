"""Every set, camera and pop-out of the film. Usage: film.py plate|sea|pop|test <names...>"""
import sys, json; sys.path.insert(0, '.')
from set import *
import random
DAYS = 'kloofendal_48d_partly_cloudy_puresky'; ART, UI = P('art') + '/', P('ui') + '/'
import os as _o
LIGHT = {'day': dict(hdr=DAYS, rot=130, strength=1.25, view=200, vs=1.0), 'day2': dict(hdr=DAYS, rot=130, strength=1.25, view=292, vs=1.15), 'dusk': dict(json.loads(_o.environ.get('DUSK', '{}')) or dict(hdr='belfast_sunset_puresky', rot=235, strength=.45, view=235, vs=.24))}
g = lambda x, y: float(ground(np.array([x * 1.]), np.array([y * 1.]))[0]); R = math.radians

def hue(h, rough=.42):
    n = 'clay' + h
    if n in bpy.data.materials: return bpy.data.materials[n]
    m = clay().copy(); m.name = n; b = m.node_tree.nodes['Principled BSDF']; [m.node_tree.links.remove(l) for l in list(b.inputs['Base Color'].links)]; b.inputs['Base Color'].default_value = (*srgb(h), 1); b.inputs['Roughness'].default_value = rough; return m
C = dict(coral='#f0644f', sun='#ffd23c', mint='#79d9b0', blue='#5f7be0', pink='#ff9fa6', aqua='#5cc7c9', cream='#fff3dc', wood='#d79a5e', tang='#ff8a42', navy='#2a2850')
def prim(kind, loc, scale, col, rot=(0, 0, 0), bev=0, parent=None):
    if kind == 'box': bpy.ops.mesh.primitive_cube_add(size=1)
    if kind == 'ball': bpy.ops.mesh.primitive_uv_sphere_add(segments=32, ring_count=20, radius=.5)
    if kind == 'rod': bpy.ops.mesh.primitive_cylinder_add(vertices=32, radius=.5, depth=1)
    o = bpy.context.object; o.scale = scale; bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    if bev: b = o.modifiers.new('b', 'BEVEL'); b.width = bev; b.segments = 5
    bpy.ops.object.shade_smooth(); o.location = loc; o.rotation_euler = [R(a) for a in rot]; o.data.materials.append(hue(C.get(col, col))); o.parent = parent; return o
def empty(loc=(0, 0, 0), rot=(0, 0, 0), s=1):
    e = bpy.data.objects.new('e', None); bpy.context.collection.objects.link(e); e.location = loc; e.rotation_euler = [R(a) for a in rot]; e.scale = (s,) * 3; return e
def block(ch, col, x, y, rz, s=2.3, up=0):
    e = empty((x, y, g(x, y) + s / 2 - .12 + up), (0, 0, rz)); prim('box', (0, 0, 0), (s,) * 3, col, bev=s * .13, parent=e)
    for r, off in ((0, (0, -s / 2, 0)), (90, (s / 2, 0, 0)), (-90, (-s / 2, 0, 0))):
        cu = bpy.data.curves.new('t', 'FONT'); cu.body = ch; cu.font = bpy.data.fonts.load(P('font', 'sour_gummy_bold.ttf'), check_existing=True); cu.size = s * .95; cu.extrude = .06; cu.bevel_depth = .05; cu.bevel_resolution = 3; cu.align_x = 'CENTER'; cu.align_y = 'CENTER'; t = bpy.data.objects.new('t', cu); bpy.context.collection.objects.link(t); t.data.materials.append(hue(C['cream'])); t.location = off; t.rotation_euler = (R(90), 0, R(r)); t.parent = e
    return e
def abacus(x, y, rz, s=1.0):
    e = empty((x, y, g(x, y) - .15), (-8, 0, rz), s)
    for px in (-2.6, 2.6): prim('box', (px, 0, 2.6), (.5, .7, 5.4), 'wood', bev=.18, parent=e)
    for pz in (.25, 5.1): prim('box', (0, 0, pz), (5.7, .7, .5), 'wood', bev=.18, parent=e)
    for i, c in enumerate(('coral', 'sun', 'mint', 'blue')):
        z = 1.15 + i * 1.02; prim('rod', (0, 0, z), (.12, .12, 5.2), 'cream', (0, 90, 0), parent=e); k = 2 + i % 3
        for j in range(6): prim('ball', ((-2.05 + j * .62) if j < k else 2.05 - (5 - j) * .62, 0, z), (.56, .92, .92), c, parent=e)
    return e
def pencil(x, y, col, tilt, rz, L=6, up=0):
    e = empty((x, y, g(x, y) + up), (tilt, 0, rz)); prim('rod', (0, 0, L / 2 + .5), (.85, .85, L), col, bev=.08, parent=e); bpy.ops.mesh.primitive_cone_add(vertices=32, radius1=.42, radius2=.06, depth=1.2); c = bpy.context.object; bpy.ops.object.shade_smooth(); c.data.materials.append(hue(C['cream'])); c.location = (0, 0, L + 1.05); c.parent = e; prim('ball', (0, 0, L + 1.6), (.3, .3, .5), col, parent=e); return e
def stuck(name, x, y, h, rz=0, lean=-8, up=0): o = puffy(ART + name + '.webp', h); o.location = (x, y, g(x, y) + h / 2 - .35 + up); o.rotation_euler = Euler((R(lean), R(random.Random(name).uniform(-7, 7)), R(rz))); return o
def lamp(x, y, s, rz, lit):
    t = toy('lantern', (x, y, g(x, y) - .05), s, rz)
    if lit:
        for m in bpy.data.materials:
            if m.name.startswith('flame'): m.node_tree.nodes['Principled BSDF'].inputs['Emission Strength'].default_value = 6
        l = bpy.data.lights.new('l', 'POINT'); l.energy = 420 * s * s; l.color = (1, .55, .2); l.shadow_soft_size = .3 * s; o = bpy.data.objects.new('l', l); bpy.context.collection.objects.link(o); o.location = (x, y, g(x, y) + .85 * s); [setattr(c, 'visible_shadow', False) for c in t.children_recursive if c.type == 'MESH' and c.data.materials and c.data.materials[0].name.startswith(('glassy', 'flame'))]
    return t
def star(x, y, s, rz, rx=-70): return toy('star', (x, y, g(x, y) + .36 * s), s, rz, (rx, 0))

def title(): # the logo as real clay letters on a navy cushion, sharp at any size; outlines from title_shape.py
    from mathutils import Matrix
    J = json.load(open(P('title.json'))); e = empty()
    def shape(rings, fat, ext, y, col):
        c = bpy.data.curves.new('t', 'CURVE'); c.dimensions = '2D'; c.fill_mode = 'BOTH'; c.bevel_depth = fat; c.bevel_resolution = 10; c.extrude = ext
        for r in rings:
            sp = c.splines.new('POLY'); sp.points.add(len(r) - 1); sp.use_cyclic_u = True
            for q, (a, b) in zip(sp.points, r): q.co = (a, b, 0, 1)
        o = bpy.data.objects.new('t', c); bpy.context.collection.objects.link(o); bpy.ops.object.select_all(action='DESELECT'); o.select_set(True); bpy.context.view_layer.objects.active = o; bpy.ops.object.convert(target='MESH')
        o.data.transform(Matrix.Rotation(R(90), 4, 'X')); bpy.ops.object.shade_auto_smooth(angle=R(35)); o.data.materials.clear(); o.data.materials.append(hue(*col)); o.location.y = y; o.parent = e
    shape(J['pad'], J['cush'], .12, 0, ('#2f2a66', .36))
    for i, r in enumerate(J['letters']): shape(r, J['fat'], .12, -.5, ('#fff6e6' if i < 4 else '#ffcf3f', .34))
    return e

SETS = {'beach': ('day', -9), 'learn': ('day', 9), 'studio': ('day2', -8), 'ngaji': ('dusk', 7), 'stiker': ('day', -8), 'ortu': ('day2', 8), 'end': ('day', None)}
PH = SH / 2 + .25; SEA = (.36, .56)
def dress(name):
    if name == 'beach': lamp(5.1, -.7, 1.2, 20, 0); toy('ball', (-6.0, 4, g(-6.0, 4) + 1.7), 1.9, 30); star(4.4, -5.6, 1.4, 10); star(-4.9, -4.6, 1.05, 40); frond((-17, -24, 34), (0, 18, 20)); frond((-20, -16, 38), (0, 10, -14))
    if name == 'learn': block('A', 'coral', -5.2, .4, 16); block('B', 'sun', -3.9, -4.4, -14, 1.7); block('C', 'mint', -5.1, .5, -8, 1.9, up=2.2); abacus(6.6, 3.4, -16, 1.05); star(3.6, -5.6, 1.1, 0); pencil(4.7, -2.6, 'blue', 84, 62, 3.4, .3)
    if name == 'studio': pencil(-4.7, .2, 'coral', -8, 0, 4.4, -.5); pencil(-5.9, 1.6, 'mint', -4, 0, 5.8, -.6); pencil(-5.0, 2.6, 'sun', 6, 30, 7.2, -.6); stuck('clay_nav_studio', 5.4, .4, 4.0, -14); toy('ball', (7.3, 9, g(7.3, 9) + 1.7), 1.9, 80); star(-4.2, -5.2, 1.2, 20); block('Z', 'pink', 3.8, -4.6, 18, 1.8); frond((-17, -24, 34), (0, 18, 26)); frond((-21, -14, 38), (0, 10, -6))
    if name == 'ngaji': lamp(-5.0, -.6, 1.3, 10, 1); lamp(4.8, -1.6, 1.1, 40, 1); lamp(6.8, 6, 1.3, 0, 1); lamp(-7.4, 9, 1.2, 70, 1); star(3.9, -5.4, 1.1, 10); star(-3.4, -5.6, .9, 50)
    if name == 'stiker': stuck('st_monas', -5.0, 1.0, 5.2, 12); stuck('st_pinisi', 5.7, .8, 3.8, -14); stuck('st_klepon', -4.0, -4.2, 1.8, 8, -30); stuck('st_kelapa', 6.9, 8, 7.0, -10); stuck('st_istiqlal', -8.8, 9, 5.4, 10); star(4.3, -5.2, 1.3, 20)
    if name == 'ortu': lamp(-5.0, -.6, 1.2, 0, 0); stuck('clay_studio_coplay', 5.6, .8, 3.4, -14); block('1', 'aqua', 3.9, -4.5, 14, 1.7); star(-4.4, -5.0, 1.2, 24); toy('ball', (-8.8, 9, g(-8.8, 9) + 1.7), 1.9, 200); frond((-16, -25, 34), (0, 18, 22)); frond((-22, -15, 38), (0, 8, -12))
    if name == 'end':
        o = title(); o.location = (0, 0, 2.95); o.rotation_euler = (R(-5), 0, R(-6)); toy('ball', (-5.1, 4.6, g(-5.1, 4.6) + 1.7), 1.7, 30); lamp(5.4, 1.6, 1.1, 20, 0); star(-3.9, -4.6, 1.3, 10); star(1.5, -5.5, 1.0, 40); block('A', 'mint', 4.2, -4.9, -18, 1.35); stuck('st_kelapa', 8.2, 9, 9.5, -8); frond((-17, -24, 34), (0, 18, 20)); frond((-20, -16, 38), (0, 10, -14))

# scene: set, camera start, camera end. camera = (point on the screen in px x, y), distance, yaw, pitch
SC = json.load(open(P('scenes.json')))
def phone_m(yaw): return Euler((R(-5), 0, R(yaw))).to_matrix().to_4x4() if yaw is not None else Euler((R(-5), 0, 0)).to_matrix().to_4x4()
def on_phone(yaw, px, py, out=0): from mathutils import Matrix; return Matrix.Translation((0, 0, PH)) @ phone_m(yaw) @ Vector(((px / 1080 - .5) * SW, -.46 - out, (.5 - py / 2340) * SH))
def pose(st, c): px, py, d, az, el = c; t = on_phone(SETS[st][1] or 0, px, py); a, e = R(az), R(el); return t + Vector((math.sin(a) * math.cos(e), -math.cos(a) * math.cos(e), math.sin(e))) * d, t
def meta(cam): return dict(cam=[list(r) for r in cam.matrix_world], fov=math.degrees(2 * math.atan(18 / cam.data.lens)))
def depth(cam, w, h, W, H, path, miss):
    dg = bpy.context.evaluated_depsgraph_get(); sc = bpy.context.scene; m = cam.matrix_world; o = m.translation; q = m.to_3x3(); th = 18 / cam.data.lens; D = np.zeros((h, w), np.float32); inv = m.inverted()
    for j in range(h):
        for i in range(w):
            d = (q @ Vector((((i / (w - 1)) * 2 - 1) * th * W / H, (1 - j / (h - 1) * 2) * th, -1))).normalized(); p = o; ok = False
            for _ in range(4):
                ok, hit, n, idx, ob, _m = sc.ray_cast(dg, p, d)
                if ok and (ob.name.startswith(('frond', 'water')) and miss is None or ob.name.startswith('frond')): p = hit + d * .01; continue
                break
            z = -(inv @ hit).z if ok else 0; D[j, i] = 0 if (miss is None and ok and hit.y > 32) else z
    if miss is None: # empty pixels take the depth of the nearest thing in front
        for _ in range(400):
            z = D == 0
            if not z.any(): break
            n = np.stack([np.roll(D, a, x) for a in (1, -1) for x in (0, 1)]); D = np.where(z, n.max(0), D)
    else: D[D == 0] = miss
    D.tofile(path)
def build(st, near=True, dressed=True):
    s = reset(1080, 1920, 20); li, yaw = SETS[st]; sky(**LIGHT[li]); sand(near=near)
    if dressed: dress(st)
    return s, li, yaw

if __name__ == '__main__':
    what, names = sys.argv[1], sys.argv[2:]; os.makedirs(P('out'), exist_ok=True); t0 = time.time()
    if what in ('plate', 'test'):
        cur = None
        for n in names: # scene.a or scene.b
            sc, ab = n.split('.'); fp = P('out', ('t_' + _o.environ.get('TAG', '') if what == 'test' else '') + n)
            if what == 'plate' and os.path.exists(fp + '.json'): continue
            st = SC[sc]['set']
            if st != cur:
                s, li, yaw = build(st, what == 'plate'); cur = st
                if yaw is not None:
                    im = bpy.data.images.new('glow', 8, 8); im.pixels = [0, 0, 0, 1] * 64; ph, tx = phone(im); ph.location = (0, 0, PH); ph.rotation_euler = phone_m(yaw).to_euler()
                w, wat = water(); wat(1); w.visible_camera = what == 'test'; cam, at = camera((0, -50, 10), (0, 0, 9), fstop=.11); s.render.film_transparent = what == 'plate'; s.cycles.transparent_max_bounces = 64; s.cycles.adaptive_threshold = .06
            if what == 'test': s.render.resolution_percentage = 30; s.cycles.samples = 10; 
            if what == 'test' and yaw is not None: bpy.data.materials['screen'].node_tree.nodes['Image Texture'].image = screen_image(UI + SC[sc]['ui'] + '.png')
            p, t = pose(st, SC[sc][ab]); at(p, t); bpy.context.view_layer.update(); s.render.filepath = fp + '.png'; t1 = time.time(); bpy.ops.render.render(write_still=True)
            if what == 'plate': depth(cam, 162, 288, 1080, 1920, fp + '.bin', None); j = meta(cam); j['phone'] = [list(r) for r in ph.matrix_world] if yaw is not None else None; json.dump(j, open(fp + '.json', 'w'))
            print('DONE', n, round(time.time() - t1, 1), flush=True)

    if what == 'back': # sky, sea and far sand, wider than any shot. names: day day2 dusk, or day:0-71 for sea frames
        for n in names:
            li, _, fr = n.partition(':'); st = {'day': 'end', 'day2': 'ortu', 'dusk': 'ngaji'}[li]; s, _, _ = build(st, False, False); w, wat = water(); s.render.resolution_x, s.render.resolution_y = 1296, 1728; cam, at = camera((0, -46, 11.4), (0, 0, 9.6), fstop=.078, lens=60); at((0, -46, 11.4), (0, 0, 9.6), 46); bpy.context.view_layer.update()
            if not fr:
                wat(0); s.render.filepath = P('out', 'back_' + li + '.png'); bpy.ops.render.render(write_still=True); depth(cam, 162, 216, 1296, 1728, P('out', 'back_' + li + '.bin'), 3000); json.dump(meta(cam), open(P('out', 'back_' + li + '.json'), 'w')); print('DONE', n, round(time.time() - t0, 1), flush=True); continue
            a, b = map(int, fr.split('-')); os.makedirs(P('out', 'sea_' + li), exist_ok=True); s.render.use_border = True; s.render.use_crop_to_border = True; s.render.border_min_x, s.render.border_max_x = 0, 1; s.render.border_min_y, s.render.border_max_y = SEA[0], SEA[1]; s.cycles.samples = 12; s.cycles.adaptive_threshold = .08
            for i in range(a, b + 1):
                fp = P('out', 'sea_' + li, f'{i:03d}.png')
                if os.path.exists(fp): continue
                wat(i / 12); s.render.filepath = fp; t1 = time.time(); bpy.ops.render.render(write_still=True); print('DONE', n, i, round(time.time() - t1, 1), flush=True)

    if what == 'pop': # one picture per pop-out, lit like its scene, seen from the middle of that scene's camera move
        from mathutils import Matrix
        PO = json.load(open(P('pops.json')))
        def node_box(shot, text): # [x,y,w,h] of the first node whose text is this
            import re
            L = [(list(map(int, m.group(1).split(','))), m.group(2).strip()) for m in (re.match(r'\[([-\d,]+)\] ?(.*)', l) for l in open(P('nodes411', shot + '.txt'))) if m]
            i = next(i for i, (b, t) in enumerate(L) if text in [x.strip().removeprefix('tag=') for x in t.split('|')]); b = L[i][0]; cx, cy = b[0] + b[2] / 2, b[1] + b[3] / 2
            return b, sorted([q for q, _ in L if q[2] * q[3] > b[2] * b[3] * 1.3 and q[0] <= b[0] and q[1] <= b[1] and q[0] + q[2] >= b[0] + b[2] and q[1] + q[3] >= b[1] + b[3]], key=lambda q: q[2] * q[3])
        def slab(q):
            from PIL import Image
            x, y, w, h = q['px']; im = Image.open(P('ui411', q['ui'] + '.png')).convert('RGB').crop((x, y, x + w, y + h)); fp = P('tmp', q['id'] + '.png'); os.makedirs(P('tmp'), exist_ok=True); im.resize((w * 2, h * 2), Image.LANCZOS).save(fp); k = SW / 1080 * q['k']; W, H, r = w * k, h * k, min(q.get('r', 48), h / 2 - 1) * k
            e = empty(); edge = im.getpixel((w // 2, min(h - 1, h - 14))); o = rbox('slab', W, H, .5, r, .12, 14); o.data.materials.append(hue('#%02x%02x%02x' % edge)); o.parent = e; f = rbox('face', W - .1, H - .1, .02, max(.02, r - .05), 0, 14); f.location.y = -.262; f.parent = e; uv = f.data.uv_layers.new(name='UVMap')
            for lp in f.data.loops: a, _, c = f.data.vertices[lp.vertex_index].co; uv.data[lp.index].uv = (a / W + .5, c / H + .5)
            m, b = principled('face', Roughness=.35); N, L = nodes(m); t = N.new('ShaderNodeTexImage'); t.image = bpy.data.images.load(fp); L.new(t.outputs[0], b.inputs['Base Color']); b.inputs['Coat Weight'].default_value = .3
            if SETS[SC[q['scene']]['set']][0] == 'dusk': L.new(t.outputs[0], b.inputs['Emission Color']); b.inputs['Emission Strength'].default_value = .8 # a white tile must stay cream at sunset
            f.data.materials.append(m); return e
        for n in names:
            q = PO[n]; q['id'] = n; J = P('out', f'pop_{n}.json')
            if os.path.exists(J): continue
            if 'ui' in q:
                b, up = node_box(q['ui'], q['box']); q['px'] = up[q.get('up', 1) - 1] if 'up' in q else b
            sc = SC[q['scene']]; li, yaw = SETS[sc['set']]; s = reset(1080, 1920, 32); L = dict(LIGHT[li]); L.pop('view'); L.pop('vs'); sky(**L); s.render.film_transparent = True
            bpy.ops.mesh.primitive_plane_add(size=200); gp = bpy.context.object; gp.visible_camera = False; gp.location.z = -30 if q.get('world', [0, 0])[1] > 0 else 0; gp.data.materials.append(principled('gp', srgb('#e8cf9f'), Roughness=.9)[0])
            root = empty(); inner = empty(); inner.parent = root
            if 'glb' in q: o = toy(q['glb'], (0, 0, 0), 1)
            if 'art' in q: o = puffy(ART + q['art'] + '.webp', q['h'])
            if 'ui' in q: o = slab(q)
            if 'pencil' in q:
                gx = globals()['ground']; globals()['ground'] = lambda x, y: np.zeros(1); o = pencil(0, 0, q['pencil'], 0, 0, q['L'], 0); globals()['ground'] = gx; o.rotation_euler = (R(180), 0, 0); o.location = (0, 0, q['L'] + 1.75)
            o.parent = inner; bpy.context.view_layer.update()
            pts = [o2.matrix_world @ Vector(c) for o2 in [o, *o.children_recursive] if o2.type == 'MESH' for c in o2.bound_box]
            if 'glb' in q: c = sum(pts, Vector()) / len(pts); o.location = -c
            a, t1 = pose(sc['set'], sc['a']); b, t2 = pose(sc['set'], sc['b']); cam, at = camera(a, t1); at((a + b) / 2, (t1 + t2) / 2); cam.data.dof.use_dof = False
            pos = Vector(q['world']) if 'world' in q else on_phone(yaw, *q['at']); s_ = q.get('s', 1); root.scale = (s_,) * 3; root.location = pos
            base = (R(-5) if 'ui' in q else R(-3), R(q.get('roll', 0) if 'glb' not in q else 0), R(q.get('yaw', 0) + (yaw or 0 if 'ui' in q else 0)))
            if 'pencil' in q: base = (R(-28), R(32), 0)
            N = q.get('n', 1); frames = []
            def put_at(i):
                u = i / N * 2 * math.pi
                root.rotation_euler = base
                if q.get('rock'): root.rotation_euler = (R(-5 + 3 * math.sin(u + 1)), R(6 * math.sin(u)), R(q['yaw'] + 7 * math.sin(u + 2)))
                if q.get('turn'): root.rotation_euler = (0, 0, R(180 * i / N))
                if q.get('roll') and 'glb' in q: root.rotation_euler = (.4, u, .5)
                bpy.context.view_layer.update()
            from bpy_extras.object_utils import world_to_camera_view as w2c
            bb = [1, 1, 0, 0]
            for i in range(N):
                put_at(i)
                for o2 in [o, *o.children_recursive]:
                    if o2.type != 'MESH': continue
                    for c in o2.bound_box: v = w2c(s, cam, o2.matrix_world @ Vector(c)); bb = [min(bb[0], v.x), min(bb[1], v.y), max(bb[2], v.x), max(bb[3], v.y)]
            # centre the object in frame by shifting the lens so nothing is cut off
            cx, cy = (bb[0] + bb[2]) / 2, (bb[1] + bb[3]) / 2; w_, h_ = bb[2] - bb[0], bb[3] - bb[1]; cam.data.shift_x = (cx - .5) * 9 / 16; cam.data.shift_y = cy - .5; w_, h_ = min(1, w_ + .02), min(1, h_ + .012)
            r = s.render; r.use_border = True; r.use_crop_to_border = True; r.border_min_x, r.border_max_x, r.border_min_y, r.border_max_y = .5 - w_ / 2, .5 + w_ / 2, .5 - h_ / 2, .5 + h_ / 2
            big = (1.1 if N > 1 else 1.4) if 'world' not in q or q['world'][1] < 0 else .7; r.resolution_percentage = int(100 * big)
            s.cycles.samples = 12 if N > 1 else 24; s.cycles.adaptive_threshold = .05
            t3 = time.time()
            for i in range(N): put_at(i); r.filepath = P('out', f'pop_{n}' + (f'_{i:02d}' if N > 1 else '') + '.png'); bpy.ops.render.render(write_still=True)
            m = cam.matrix_world; z = -(m.inverted() @ pos).z; th = 18 / cam.data.lens; f = lambda x, y: m @ Vector(((x - .5) * 2 * th * 9 / 16 * z, (y - .5) * 2 * th * z, -z)); cc = f(cx, cy); right = (m.to_3x3() @ Vector((1, 0, 0))); up = (m.to_3x3() @ Vector((0, 1, 0)))
            j = dict(center=list(cc), right=list(right), up=list(up), w=w_ * 2 * th * 9 / 16 * z, h=h_ * 2 * th * z, frames=N, anchor=list(pos), px=q.get('px'))
            if 'gain' in q: __import__('gain').gain(n, q['gain'][0], q['gain'][1:]) # sunset light alone leaves it dull
            json.dump(j, open(J, 'w')); print('DONE', n, N, round(time.time() - t3, 1), flush=True)
