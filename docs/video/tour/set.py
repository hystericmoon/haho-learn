"""Haho Learn film set: a real phone standing in beach sand with clay toys around it. 1 unit = 1 cm. Camera looks along +y."""
import bpy, math, os, sys, time, numpy as np
from mathutils import Vector, Euler
HERE = os.path.dirname(os.path.abspath(__file__)); P = lambda *a: os.path.join(HERE, *a)
SW, SH = 7.1, 7.1 * 2340 / 1080

def reset(w=1080, h=1920, spp=32, dusk=False):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    s = bpy.context.scene; s.render.engine = 'CYCLES'; c = s.cycles; c.device = 'CPU'; c.samples = spp; c.use_adaptive_sampling = True; c.adaptive_threshold = .04
    c.use_denoising = True; c.denoiser = 'OPENIMAGEDENOISE'; c.max_bounces = 5; c.diffuse_bounces = 2; c.glossy_bounces = 3; c.transmission_bounces = 4; c.transparent_max_bounces = 6; c.caustics_reflective = c.caustics_refractive = False; c.sample_clamp_indirect = 4
    s.render.use_persistent_data = True; s.render.resolution_x, s.render.resolution_y = w, h; s.view_settings.view_transform = 'Khronos PBR Neutral'; s.view_settings.look = 'None'
    s.render.image_settings.file_format = 'PNG'
    return s

def nodes(m): return m.node_tree.nodes, m.node_tree.links
def principled(name, color=None, **k):
    m = bpy.data.materials.new(name); m.use_nodes = True; b = m.node_tree.nodes['Principled BSDF']
    if color: b.inputs['Base Color'].default_value = (*color, 1)
    for a, v in k.items(): b.inputs[a].default_value = v
    return m, b
def srgb(h): h = h.lstrip('#'); return tuple(((int(h[i:i+2], 16) / 255 + .055) / 1.055) ** 2.4 if int(h[i:i+2], 16) > 10 else int(h[i:i+2], 16) / 3294.6 for i in (0, 2, 4))

def sky(hdr, rot, strength=1.0, view=None, vs=1.0, vhdr=None):
    """light from the photo turned by rot; the camera may see the same sky turned another way"""
    w = bpy.data.worlds.new('w'); bpy.context.scene.world = w; w.use_nodes = True; n, l = w.node_tree.nodes, w.node_tree.links; bg = n['Background']; t = n.new('ShaderNodeTexCoord')
    def env(h, r):
        e = n.new('ShaderNodeTexEnvironment'); e.image = bpy.data.images.load(P('hdri', h + '.hdr'), check_existing=True); m = n.new('ShaderNodeMapping'); m.inputs['Rotation'].default_value[2] = math.radians(r); l.new(t.outputs['Generated'], m.inputs[0]); l.new(m.outputs[0], e.inputs[0]); return e
    l.new(env(hdr, rot).outputs[0], bg.inputs[0]); bg.inputs[1].default_value = strength; w.cycles.sampling_method = 'MANUAL'; w.cycles.sample_map_resolution = 1024
    if view is not None:
        b2 = n.new('ShaderNodeBackground'); b2.inputs[1].default_value = vs; l.new(env(vhdr or hdr, view).outputs[0], b2.inputs[0]); lp = n.new('ShaderNodeLightPath'); mx = n.new('ShaderNodeMixShader'); mt = n.new('ShaderNodeMath'); mt.operation = 'MAXIMUM'; l.new(lp.outputs['Is Camera Ray'], mt.inputs[0]); l.new(lp.outputs['Is Transmission Ray'], mt.inputs[1]); l.new(mt.outputs[0], mx.inputs[0]); l.new(bg.outputs[0], mx.inputs[1]); l.new(b2.outputs[0], mx.inputs[2]); l.new(mx.outputs[0], n['World Output'].inputs[0])

def noise2(x, y, seed, n=5, f=1.0):
    r = np.random.default_rng(seed); z = np.zeros_like(x); a = 1.0
    for i in range(n):
        for _ in range(4):
            t = r.uniform(0, 6.283); p = r.uniform(0, 6.283); z += a * np.sin(f * (x * np.cos(t) + y * np.sin(t)) + p + .6 * np.sin(f * .7 * (y * np.cos(t) - x * np.sin(t)) + p * 2))
        a *= .5; f *= 1.93
    return z / 6

SHORE = 46
def ground(x, y):
    z = (.5 * noise2(x, y, 3, 4, .11) + .13 * noise2(x, y, 8, 3, .8)) * (1 - .75 * np.exp(-(x / 7) ** 2 - ((y + 3) / 6) ** 2))
    d = np.sqrt((x / 5.2) ** 2 + ((y) / 1.9) ** 2); z += .38 * np.exp(-np.abs(d - 1.0) ** 2 * 5) - .1 * np.exp(-d * d)
    s = np.clip((y - 18) / 40, 0, 4); return z - 1.7 * s ** 1.5
def sand(tex='sand_03', tile=15, tint='#f6dfb6', near=False):
    from PIL import Image
    n = 700; u = np.linspace(-1, 1, n); gx = np.sign(u) * np.abs(u) ** 1.8 * 170; gy = -34 + (np.linspace(0, 1, n) ** 1.7) * 330
    X, Y = np.meshgrid(gx, gy); Z = ground(X, Y); D = np.asarray(Image.open(P('tex', tex + '_disp.jpg')).convert('L')).astype(float) / 255
    i = ((X / tile) % 1 * D.shape[1]).astype(int) % D.shape[1]; j = (((-Y) / tile) % 1 * D.shape[0]).astype(int) % D.shape[0]; Z += (D[j, i] - .5) * .35
    v = np.stack([X, Y, Z], -1).reshape(-1, 3); k = np.arange(n * n).reshape(n, n); f = np.stack([k[:-1, :-1], k[:-1, 1:], k[1:, 1:], k[1:, :-1]], -1).reshape(-1, 4)
    me = bpy.data.meshes.new('sand'); me.from_pydata(v.tolist(), [], f.tolist()); o = bpy.data.objects.new('sand', me); bpy.context.collection.objects.link(o)
    uv = me.uv_layers.new(name='UVMap'); li = np.zeros(len(me.loops), int); me.loops.foreach_get('vertex_index', li); uv.data.foreach_set('uv', (v[li, :2] / tile).astype(np.float32).ravel()); me.polygons.foreach_set('use_smooth', [True] * len(me.polygons))
    m, b = principled('sand', Roughness=.9); N, L = nodes(m)
    def img(k, cs): t = N.new('ShaderNodeTexImage'); t.image = bpy.data.images.load(P('tex', f'{tex}_{k}.jpg')); t.image.colorspace_settings.name = cs; return t
    d = img('diff', 'sRGB'); r = img('nor_gl', 'Non-Color'); q = N.new('ShaderNodeNormalMap'); q.inputs['Strength'].default_value = 1.3; L.new(r.outputs[0], q.inputs['Color']); L.new(q.outputs[0], b.inputs['Normal'])
    mean = np.asarray(Image.open(P('tex', tex + '_diff.jpg')).convert('RGB').resize((64, 64))).astype(float).mean((0, 1)) / 255; mean = ((mean + .055) / 1.055) ** 2.4; tc = srgb(tint)
    h = N.new('ShaderNodeMix'); h.data_type = 'RGBA'; h.blend_type = 'MULTIPLY'; h.inputs[0].default_value = 1; h.clamp_result = False; h.inputs[7].default_value = (*[a / b for a, b in zip(tc, mean)], 1); L.new(d.outputs[0], h.inputs[6])
    sp = N.new('ShaderNodeTexNoise'); sp.inputs['Scale'].default_value = 9; sp.inputs['Detail'].default_value = 2; gc = N.new('ShaderNodeNewGeometry'); L.new(gc.outputs['Position'], sp.inputs['Vector']); sr = N.new('ShaderNodeMapRange'); sr.inputs[1].default_value = .3; sr.inputs[2].default_value = .7; sr.inputs[3].default_value = .72; sr.inputs[4].default_value = 1.12; L.new(sp.outputs[0], sr.inputs[0]); h2 = N.new('ShaderNodeVectorMath'); h2.operation = 'SCALE'; L.new(h.outputs[2], h2.inputs[0]); L.new(sr.outputs[0], h2.inputs['Scale']); h = h2
    gb = N.new('ShaderNodeBump'); gb.inputs['Strength'].default_value = .5; gb.inputs['Distance'].default_value = .06; L.new(sp.outputs[0], gb.inputs['Height']); L.new(q.outputs[0], gb.inputs['Normal']); L.new(gb.outputs[0], b.inputs['Normal'])
    g = N.new('ShaderNodeNewGeometry'); s = N.new('ShaderNodeSeparateXYZ'); L.new(g.outputs['Position'], s.inputs[0]) # wet near the water, then tinted by depth
    w = N.new('ShaderNodeMapRange'); w.inputs[1].default_value = -.9; w.inputs[2].default_value = -2.3; L.new(s.outputs['Z'], w.inputs[0])
    dk = N.new('ShaderNodeMix'); dk.data_type = 'RGBA'; dk.blend_type = 'MULTIPLY'; dk.inputs[7].default_value = (.52, .45, .4, 1); L.new(w.outputs[0], dk.inputs[0]); L.new(h.outputs[0], dk.inputs[6])
    dep = N.new('ShaderNodeMapRange'); dep.inputs[1].default_value = -2.5; dep.inputs[2].default_value = -16; L.new(s.outputs['Z'], dep.inputs[0]); cr = N.new('ShaderNodeValToRGB'); e = cr.color_ramp.elements; e[0].color = (*srgb('#8fe3d6'), 1); e[1].color = (*srgb('#0b6fa8'), 1); x = e.new(.35); x.color = (*srgb('#27b5c4'), 1); L.new(dep.outputs[0], cr.inputs[0])
    ins = N.new('ShaderNodeMapRange'); ins.inputs[1].default_value = -2.4; ins.inputs[2].default_value = -4.5; ins.inputs[4].default_value = .93; L.new(s.outputs['Z'], ins.inputs[0]); mx = N.new('ShaderNodeMix'); mx.data_type = 'RGBA'; L.new(ins.outputs[0], mx.inputs[0]); L.new(dk.outputs[2], mx.inputs[6]); L.new(cr.outputs[0], mx.inputs[7]); L.new(mx.outputs[2], b.inputs['Base Color'])
    rr = N.new('ShaderNodeMapRange'); rr.inputs[3].default_value = .92; rr.inputs[4].default_value = .18; L.new(w.outputs[0], rr.inputs[0]); L.new(rr.outputs[0], b.inputs['Roughness'])
    me.materials.append(m); o['fade'] = 1
    if near: # only for the camera: fade from y=20 to y=30
        out = N['Material Output']; ts = N.new('ShaderNodeBsdfTransparent'); fm = N.new('ShaderNodeMixShader'); fr = N.new('ShaderNodeMapRange'); fr.inputs[1].default_value = 20; fr.inputs[2].default_value = 30; L.new(s.outputs['Y'], fr.inputs[0]); lp = N.new('ShaderNodeLightPath'); mu = N.new('ShaderNodeMath'); mu.operation = 'MULTIPLY'; L.new(fr.outputs[0], mu.inputs[0]); L.new(lp.outputs['Is Camera Ray'], mu.inputs[1]); L.new(mu.outputs[0], fm.inputs[0]); L.new(b.outputs[0], fm.inputs[1]); L.new(ts.outputs[0], fm.inputs[2]); L.new(fm.outputs[0], out.inputs[0])
    return o

def water(z=-2.35):
    bpy.ops.mesh.primitive_grid_add(x_subdivisions=260, y_subdivisions=260, size=1); o = bpy.context.object; o.name = 'water'; o.scale = (360, 280, 1); o.location = (0, 165, z); bpy.ops.object.transform_apply(scale=True)
    t = bpy.data.materials.new('water'); t.use_nodes = True; N, L = nodes(t); N.clear(); out = N.new('ShaderNodeOutputMaterial')
    gl = N.new('ShaderNodeBsdfGlass'); gl.inputs['IOR'].default_value = 1.33; gl.inputs['Roughness'].default_value = .03; tr = N.new('ShaderNodeBsdfTransparent'); lp = N.new('ShaderNodeLightPath'); mx = N.new('ShaderNodeMixShader'); L.new(lp.outputs['Is Shadow Ray'], mx.inputs[0]); L.new(gl.outputs[0], mx.inputs[1]); L.new(tr.outputs[0], mx.inputs[2])
    c = N.new('ShaderNodeTexCoord'); no = N.new('ShaderNodeTexNoise'); no.noise_dimensions = '4D'; no.inputs['Scale'].default_value = .16; no.inputs['Detail'].default_value = 5; L.new(c.outputs['Object'], no.inputs['Vector']); bp = N.new('ShaderNodeBump'); bp.inputs['Strength'].default_value = .55; bp.inputs['Distance'].default_value = 2.2; L.new(no.outputs[0], bp.inputs['Height']); L.new(bp.outputs[0], gl.inputs['Normal'])
    # foam where the water is thin
    g = N.new('ShaderNodeNewGeometry'); s = N.new('ShaderNodeSeparateXYZ'); L.new(g.outputs['Position'], s.inputs[0]); fn = N.new('ShaderNodeTexNoise'); fn.noise_dimensions = '4D'; fn.inputs['Scale'].default_value = .22; fn.inputs['Detail'].default_value = 8; L.new(c.outputs['Object'], fn.inputs['Vector'])
    a = N.new('ShaderNodeMath'); a.operation = 'MULTIPLY_ADD'; a.inputs[1].default_value = 22; L.new(fn.outputs[0], a.inputs[0]); L.new(s.outputs['Y'], a.inputs[2]); fr = N.new('ShaderNodeValToRGB'); mr = N.new('ShaderNodeMapRange'); mr.inputs[1].default_value = 46; mr.inputs[2].default_value = 78; L.new(a.outputs[0], mr.inputs[0]); L.new(mr.outputs[0], fr.inputs[0]); e = fr.color_ramp.elements; e[0].color = (.9, .9, .9, 1); e[0].position = .28; e[1].color = (0, 0, 0, 1); e[1].position = .42; q = e.new(.62); q.color = (0, 0, 0, 1); q = e.new(.68); q.color = (.6, .6, .6, 1); q = e.new(.74); q.color = (0, 0, 0, 1)
    f = N.new('ShaderNodeBsdfDiffuse'); f.inputs[0].default_value = (.9, .95, .97, 1); m2 = N.new('ShaderNodeMixShader'); L.new(fr.outputs[0], m2.inputs[0]); L.new(mx.outputs[0], m2.inputs[1]); L.new(f.outputs[0], m2.inputs[2]); L.new(m2.outputs[0], out.inputs[0]); o.data.materials.append(t); o['w'] = 1
    def at(t): no.inputs['W'].default_value = t * .55; fn.inputs['W'].default_value = t * .25; a.inputs[1].default_value = 22 + 2.5 * math.sin(t * 1.1)
    return o, at

def rbox(name, w, h, d, r, bev, seg=10): # rounded slab standing in the xz plane
    me = bpy.data.meshes.new(name); pts = []
    for cx, cz, a0 in ((w/2-r, h/2-r, 0), (-w/2+r, h/2-r, 90), (-w/2+r, -h/2+r, 180), (w/2-r, -h/2+r, 270)):
        for i in range(seg + 1): a = math.radians(a0 + 90 * i / seg); pts.append((cx + r * math.cos(a), cz + r * math.sin(a)))
    n = len(pts); v = [(x, -d/2, z) for x, z in pts] + [(x, d/2, z) for x, z in pts]; f = [list(range(n)), list(range(2*n-1, n-1, -1))] + [[i, i+n, (i+1) % n + n, (i+1) % n] for i in range(n)]
    me.from_pydata(v, [], f); me.update(); o = bpy.data.objects.new(name, me); bpy.context.collection.objects.link(o)
    if bev: b = o.modifiers.new('b', 'BEVEL'); b.width = bev; b.segments = 5; b.limit_method = 'ANGLE'; me.polygons.foreach_set('use_smooth', [True] * len(me.polygons)); o.modifiers.new('n', 'WEIGHTED_NORMAL')
    return o

def neutral_inv(a): # undo the Khronos neutral view, so the app's colours come out exactly as on a real phone
    F, S, Dd = .04, .8 - .04, .15; c = a.copy(); pk = c.max(-1); hi = pk >= S; d = 1 - S
    if hi.any(): p = np.minimum(pk[hi], .985); q = d * d / (1 - p) - d + S; g = 1 - 1 / (Dd * (q - p) + 1); c[hi] = np.clip((c[hi] - g[:, None] * p[:, None]) / (1 - g[:, None]), 0, None) * (q / p)[:, None]
    mn = c.min(-1); off = np.where(mn <= .04, np.sqrt(np.maximum(mn, 0) * .04 / 1) if 0 else mn, .04); x = np.where(mn < .04, np.sqrt(np.maximum(mn, 0) / 6.25), mn + .04); return c + (x - mn)[..., None]
def screen_image(path):
    from PIL import Image
    a = np.asarray(Image.open(path).convert('RGB').resize((1080, 2340), Image.LANCZOS)).astype(np.float32) / 255; a = np.where(a <= .04045, a / 12.92, ((a + .055) / 1.055) ** 2.4); a = neutral_inv(a)
    im = bpy.data.images.new(os.path.basename(path), 1080, 2340, float_buffer=True); im.colorspace_settings.name = 'Linear Rec.709'; b = np.ones((2340, 1080, 4), np.float32); b[..., :3] = a[::-1]; im.pixels.foreach_set(b.ravel()); im.update(); return im

def phone(img):
    root = bpy.data.objects.new('phone', None); bpy.context.collection.objects.link(root); W, H, D = SW + .46, SH + .46, .82
    fr, _ = principled('frame', srgb('#d9dde4'), Metallic=1.0, Roughness=.24); body = rbox('body', W, H, D, 1.12, .2); body.data.materials.append(fr)
    bk, _ = principled('bezel', (.004, .004, .006), Roughness=.08); bk.node_tree.nodes['Principled BSDF'].inputs['IOR'].default_value = 1.5; gl = rbox('glass', W - .16, H - .16, .06, 1.05, .02); gl.location.y = -D/2 - .012; gl.data.materials.append(bk)
    s = rbox('screen', SW, SH, .001, .84, 0, 14); s.location.y = -D/2 - .046; me = s.data; uv = me.uv_layers.new(name='UVMap')
    for lp in me.loops: x, _, z = me.vertices[lp.vertex_index].co; uv.data[lp.index].uv = (x / SW + .5, z / SH + .5)
    m = bpy.data.materials.new('screen'); m.use_nodes = True; N, L = nodes(m); b = N['Principled BSDF']; b.inputs['Base Color'].default_value = (0, 0, 0, 1); b.inputs['Roughness'].default_value = .06; b.inputs['IOR'].default_value = 1.33; t = N.new('ShaderNodeTexImage'); t.image = img; t.extension = 'EXTEND'; L.new(t.outputs[0], b.inputs['Emission Color']); b.inputs['Emission Strength'].default_value = 1; me.materials.append(m)
    for z, h in ((3.4, 1.0), (1.6, 2.0)): k = rbox('key', .1, h, .22, .05, .02); k.location = (W/2 + .02, 0, z + 1); k.data.materials.append(fr); k.parent = root
    for o in (body, gl, s): o.parent = root
    return root, t

CLAY = None
def clay():
    global CLAY
    if 'clay' in bpy.data.materials: return bpy.data.materials['clay']
    m, b = principled('clay', Roughness=.42); N, L = nodes(m); a = N.new('ShaderNodeVertexColor'); L.new(a.outputs[0], b.inputs['Base Color']); b.inputs['Subsurface Weight'].default_value = .12; b.inputs['Subsurface Radius'].default_value = (.5, .25, .15); b.inputs['Coat Weight'].default_value = .25; b.inputs['Coat Roughness'].default_value = .2
    c = N.new('ShaderNodeTexCoord'); n1 = N.new('ShaderNodeTexNoise'); n1.inputs['Scale'].default_value = 1.6; n1.inputs['Detail'].default_value = 3; n2 = N.new('ShaderNodeTexNoise'); n2.inputs['Scale'].default_value = 26; n2.inputs['Detail'].default_value = 4; w = N.new('ShaderNodeTexWave'); w.wave_type = 'RINGS'; w.inputs['Scale'].default_value = 5; w.inputs['Distortion'].default_value = 5
    for q in (n1, n2, w): L.new(c.outputs['Object'], q.inputs['Vector'])
    ad = N.new('ShaderNodeMath'); ad.operation = 'MULTIPLY_ADD'; ad.inputs[1].default_value = .1; L.new(n2.outputs[0], ad.inputs[0]); L.new(n1.outputs[0], ad.inputs[2]); a2 = N.new('ShaderNodeMath'); a2.operation = 'MULTIPLY_ADD'; a2.inputs[1].default_value = .035; L.new(w.outputs[1], a2.inputs[0]); L.new(ad.outputs[0], a2.inputs[2]); bp = N.new('ShaderNodeBump'); bp.inputs['Strength'].default_value = .5; bp.inputs['Distance'].default_value = .22; L.new(a2.outputs[0], bp.inputs['Height']); L.new(bp.outputs[0], b.inputs['Normal']); CLAY = m; return m
def toy(name, loc, scale=1.0, rot=0, tilt=(0, 0)):
    before = set(bpy.data.objects); bpy.ops.import_scene.gltf(filepath=P('glb', name + '.glb')); new = [o for o in bpy.data.objects if o not in before]; root = bpy.data.objects.new(name, None); bpy.context.collection.objects.link(root)
    for o in new:
        if o.parent is None: o.parent = root
        if o.type == 'MESH':
            k = o.data.materials[0].name if o.data.materials else ''
            if k.startswith('CLAY'): o.data.materials[0] = clay()
            elif k.startswith('GLASS'): g, b = principled('glassy', (1, .97, .9), Roughness=.05); b.inputs['Transmission Weight'].default_value = 1; b.inputs['Alpha'].default_value = .35; o.data.materials[0] = g
            elif k.startswith('FLAME'): g, b = principled('flame', (1, .8, .4)); b.inputs['Emission Color'].default_value = (1, .55, .15, 1); b.inputs['Emission Strength'].default_value = 1.5; o.data.materials[0] = g
    root.location = loc; root.scale = (scale,) * 3; root.rotation_euler = (math.radians(tilt[0]), math.radians(tilt[1]), math.radians(rot)); return root

def camera(loc, look, frame_h=21.5, fstop=5.6, lens=85):
    cd = bpy.data.cameras.new('cam'); c = bpy.data.objects.new('cam', cd); bpy.context.collection.objects.link(c); bpy.context.scene.camera = c; cd.sensor_fit = 'VERTICAL'; cd.sensor_height = 36; cd.lens = lens; cd.clip_end = 5000; cd.dof.use_dof = True; cd.dof.aperture_fstop = fstop
    def at(loc, look, focus=None): c.location = loc; d = Vector(look) - Vector(loc); c.rotation_euler = d.to_track_quat('-Z', 'Y').to_euler(); cd.dof.focus_distance = focus or d.length
    at(loc, look); return c, at

def frond(loc, rot, L=34, n=30):
    v, f = [], []
    for i in range(n):
        u = i / n; x = u * L; dz = -.012 * x * x
        for sg in (-1, 1):
            l = L * .42 * math.sin(math.pi * (.12 + .85 * u)) ** .8; k = len(v); w = .55
            v += [(x, 0, dz), (x + w, 0, dz), (x + l * .55 + w, sg * l * .8, dz - l * .12), (x + l * .75, sg * l, dz - l * .28)]; f.append((k, k+1, k+2, k+3))
    me = bpy.data.meshes.new('frond'); me.from_pydata(v, [], f); o = bpy.data.objects.new('frond', me); bpy.context.collection.objects.link(o); o.location = loc; o.rotation_euler = [math.radians(a) for a in rot]; m, b = principled('leaf', srgb('#4aa35c'), Roughness=.5); me.materials.append(m); o.visible_camera = False; return o

def clean(im, holes, strict=False): # keep only the biggest piece (drops leftover outlines); holes: pure white fillings become see-through
    a = np.array(im); H, W = a.shape[:2]
    def pieces(M):
        L = np.zeros(M.shape, int); out = []
        for y, x in zip(*np.nonzero(M)):
            if L[y, x]: continue
            n = len(out) + 1; L[y, x] = n; st = [(y, x)]; c = []
            while st:
                p, q = st.pop(); c.append((p, q))
                for u, v in ((p + 1, q), (p - 1, q), (p, q + 1), (p, q - 1)):
                    if 0 <= u < H and 0 <= v < W and M[u, v] and not L[u, v]: L[u, v] = n; st.append((u, v))
            out.append(np.array(c))
        return out
    ps = pieces(a[..., 3] > 40); big = max(map(len, ps))
    for c in ps:
        if len(c) < big * .12: k = np.zeros((H, W), bool); k[c[:, 0], c[:, 1]] = 1; ext = np.ptp(c, 0) + 1; (strict or len(c) < .25 * ext[0] * ext[1] or len(c) < 12) and a.__setitem__((k, 3), 0)
    if holes:
        for c in pieces((a[..., :3].min(-1) >= 246) & (a[..., 3] > 200)):
            if len(c) > H * W * .002:
                k = np.zeros((H, W), bool); k[c[:, 0], c[:, 1]] = 1; k |= np.roll(k, 1, 0) | np.roll(k, -1, 0) | np.roll(k, 1, 1) | np.roll(k, -1, 1); a[k, 3] = 0
    return __import__('PIL.Image').Image.fromarray(a)
def puffy(path, height, depth=.55, px=420): # art from the app, blown up into a thick clay sticker; returns object lying in the xz plane, facing -y
    from PIL import Image, ImageFilter
    im = clean(Image.open(path).convert('RGBA'), os.path.basename(path)[:-5] in ('clay_ic_lock', 'st_pinisi'), os.path.basename(path)[:3] == 'st_'); im = im.crop(im.getchannel('A').point(lambda a: 255 * (a > 40)).getbbox()); W, H = im.size; k = px / max(W, H); w, h = max(8, int(W * k)), max(8, int(H * k)); A = np.asarray(im.getchannel('A').resize((w, h), Image.LANCZOS)).astype(float) / 255
    M = np.pad(A > .5, 1); D = np.zeros(M.shape); cur = M.copy(); r = 0
    from math import inf
    ys, xs = np.nonzero(M); R = max(6, int(px * .11)); e = M.copy()
    for r in range(R): D += e; e = e & np.roll(e, 1, 0) & np.roll(e, -1, 0) & np.roll(e, 1, 1) & np.roll(e, -1, 1) if r % 2 else e & np.roll(e, 1, 0) & np.roll(e, -1, 0) & np.roll(e, 1, 1) & np.roll(e, -1, 1) & np.roll(np.roll(e, 1, 0), 1, 1) & np.roll(np.roll(e, -1, 0), -1, 1) & np.roll(np.roll(e, 1, 0), -1, 1) & np.roll(np.roll(e, -1, 0), 1, 1)
    Zt = np.sqrt(np.clip(1 - (1 - D / R) ** 2, 0, 1)) * M
    for _ in range(4): Zt = (Zt * 2 + np.roll(Zt, 1, 0) + np.roll(Zt, -1, 0) + np.roll(Zt, 1, 1) + np.roll(Zt, -1, 1)) / 6 * M
    s = height / h; hh, ww = M.shape; idx = -np.ones(M.shape, int); idx[M] = np.arange(M.sum()); n = M.sum(); j, i = np.nonzero(M); X = (i - ww / 2) * s; Z = (hh / 2 - j) * s; Y = Zt[M] * depth * height / 4
    v = np.concatenate([np.stack([X, -Y, Z], 1), np.stack([X, Y * .6, Z], 1)]); q = M[:-1, :-1] & M[1:, :-1] & M[:-1, 1:] & M[1:, 1:]; a, b, c, d = idx[:-1, :-1][q], idx[1:, :-1][q], idx[1:, 1:][q], idx[:-1, 1:][q]; rim = (M & ~(np.roll(M, 1, 0) & np.roll(M, -1, 0) & np.roll(M, 1, 1) & np.roll(M, -1, 1)))[M]; bk = np.where(rim, np.arange(n), np.arange(n) + n); v[:n, 1][rim] = 0; f = np.concatenate([np.stack([a, b, c, d], 1), bk[np.stack([d, c, b, a], 1)]])
    me = bpy.data.meshes.new('puffy'); me.from_pydata(v.tolist(), [], f.tolist()); me.update(); uv = me.uv_layers.new(name='UVMap'); li = np.zeros(len(me.loops), int); me.loops.foreach_get('vertex_index', li); t = np.stack([(np.concatenate([i, i]) - .5) / w, 1 - (np.concatenate([j, j]) - .5) / h], 1).astype(np.float32); uv.data.foreach_set('uv', t[li].ravel()); me.polygons.foreach_set('use_smooth', [True] * len(me.polygons))
    # bleed the colour outward so no dark fringe shows at the rim
    a = np.asarray(im).astype(float); al = np.clip((a[..., 3:] / 255 - .9) * 10, 0, 1); a[..., 3:] = al * 255; rgb = a[..., :3] * al; big = Image.fromarray(np.uint8(np.concatenate([rgb, a[..., 3:]], -1))); acc = rgb.copy(); wt = al.copy()
    for rr in (3, 8, 20): bl = np.asarray(big.filter(ImageFilter.GaussianBlur(rr))).astype(float); acc += bl[..., :3] * .02 / rr; wt += bl[..., 3:] / 255 * .02 / rr
    out = np.clip(acc / np.maximum(wt, 1e-4), 0, 255); fp = P('tmp', os.path.basename(path) + '.png'); os.makedirs(P('tmp'), exist_ok=True); Image.fromarray(np.uint8(out)).save(fp)
    m, bs = principled('puffy', Roughness=.38); N, L = nodes(m); tx = N.new('ShaderNodeTexImage'); tx.image = bpy.data.images.load(fp); L.new(tx.outputs[0], bs.inputs['Base Color']); bs.inputs['Coat Weight'].default_value = .4; bs.inputs['Coat Roughness'].default_value = .15; bs.inputs['Subsurface Weight'].default_value = .1; bs.inputs['Subsurface Radius'].default_value = (.4, .25, .2)
    no = N.new('ShaderNodeTexNoise'); no.inputs['Scale'].default_value = 3; bp = N.new('ShaderNodeBump'); bp.inputs['Strength'].default_value = .25; bp.inputs['Distance'].default_value = .1; c = N.new('ShaderNodeTexCoord'); L.new(c.outputs['Object'], no.inputs['Vector']); L.new(no.outputs[0], bp.inputs['Height']); L.new(bp.outputs[0], bs.inputs['Normal']); me.materials.append(m)
    o = bpy.data.objects.new('puffy', me); bpy.context.collection.objects.link(o); sm = o.modifiers.new('s', 'SMOOTH'); sm.factor = .5; sm.iterations = 14; return o
